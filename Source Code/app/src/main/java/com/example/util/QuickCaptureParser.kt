package com.example.util

import com.example.data.CMRDefaults
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class QuickCaptureType(val label: String) {
    EVENT("Acara"),
    TASK("Tugas")
}

data class ParsedQuickCapture(
    val title: String,
    val type: QuickCaptureType,
    val dateKey: String,
    val startTime: String,
    val endTime: String,
    val priority: String,
    val category: String
)

object QuickCaptureParser {

    private val timeRangeRegex = Regex(
        """(?i)(?:jam\s+|pukul\s+)?(\d{1,2}[:.]\d{2})\s*(?:[-–]|sampai|hingga|s\.d\.?)\s*(\d{1,2}[:.]\d{2})"""
    )
    private val singleClockRegex = Regex(
        """(?i)(?:jam\s+|pukul\s+)?(\d{1,2}[:.]\d{2})(?:\s*(pagi|siang|sore|malam))?"""
    )
    private val jamHourRegex = Regex(
        """(?i)(?:jam|pukul)\s*(\d{1,2})(?:\s*(pagi|siang|sore|malam))?\b"""
    )
    private val priorityRegex = Regex(
        """(?i)\b(?:prioritas\s+)?(tinggi|penting|urgent|darurat|rendah|santai|sedang)\b"""
    )

    private val weekdayMap = mapOf(
        "senin" to Calendar.MONDAY,
        "selasa" to Calendar.TUESDAY,
        "rabu" to Calendar.WEDNESDAY,
        "kamis" to Calendar.THURSDAY,
        "jumat" to Calendar.FRIDAY,
        "jum'at" to Calendar.FRIDAY,
        "sabtu" to Calendar.SATURDAY,
        "minggu" to Calendar.SUNDAY
    )

    fun parse(
        rawInput: String,
        now: Date = Date(),
        overrideType: QuickCaptureType? = null
    ): ParsedQuickCapture? {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return null

        val lower = trimmed.lowercase(Locale.forLanguageTag("id-ID"))
        var cleaned = trimmed

        // 1. Date resolution
        val dateResult = resolveDate(lower, now)
        val dateKey = dateResult.first
        dateResult.second?.let { token ->
            cleaned = cleaned.replace(Regex("""(?i)\b${Regex.escape(token)}\b"""), " ")
        }

        // 2. Time resolution
        var hasExplicitRange = false
        var hasExplicitTime = false
        var startTime: String? = null
        var endTime: String? = null

        val rangeMatch = timeRangeRegex.find(cleaned)
        if (rangeMatch != null) {
            hasExplicitRange = true
            hasExplicitTime = true
            startTime = CMRDefaults.normalizeHHmm(rangeMatch.groupValues[1], "09:00")
            endTime = CMRDefaults.normalizeHHmm(rangeMatch.groupValues[2], addMinutes(startTime, 60))
            cleaned = cleaned.removeRange(rangeMatch.range)
        } else {
            val clockMatch = singleClockRegex.find(cleaned)
            if (clockMatch != null) {
                hasExplicitTime = true
                val base = CMRDefaults.normalizeHHmm(clockMatch.groupValues[1], "09:00")
                val period = clockMatch.groupValues.getOrNull(2)?.lowercase(Locale.US).orEmpty()
                startTime = adjustForPeriod(base, period)
                endTime = addMinutes(startTime, 60)
                cleaned = cleaned.removeRange(clockMatch.range)
            } else {
                val jamMatch = jamHourRegex.find(cleaned)
                if (jamMatch != null) {
                    val h = jamMatch.groupValues[1].toIntOrNull()
                    if (h != null && h in 0..23) {
                        hasExplicitTime = true
                        val period = jamMatch.groupValues.getOrNull(2)?.lowercase(Locale.US).orEmpty()
                        val rawClock = String.format(Locale.US, "%02d:00", h)
                        startTime = adjustForPeriod(rawClock, period)
                        endTime = addMinutes(startTime, 60)
                        cleaned = cleaned.removeRange(jamMatch.range)
                    }
                }
            }
        }

        // Period-only fallback
        if (startTime == null) {
            val periodFallback = when {
                Regex("""(?i)\bpagi\b""").containsMatchIn(lower) -> "08:00" to "pagi"
                Regex("""(?i)\bsiang\b""").containsMatchIn(lower) -> "13:00" to "siang"
                Regex("""(?i)\bsore\b""").containsMatchIn(lower) -> "16:00" to "sore"
                Regex("""(?i)\bmalam\b""").containsMatchIn(lower) -> "19:30" to "malam"
                else -> null
            }
            if (periodFallback != null) {
                hasExplicitTime = true
                startTime = periodFallback.first
                endTime = addMinutes(startTime, 60)
                cleaned = cleaned.replace(Regex("""(?i)\b${periodFallback.second}\b"""), " ")
            }
        }

        // 3. Priority detection
        var priority = "Sedang"
        val prioMatch = priorityRegex.find(cleaned)
        if (prioMatch != null) {
            priority = when (prioMatch.groupValues[1].lowercase(Locale.US)) {
                "tinggi", "penting", "urgent", "darurat" -> "Tinggi"
                "rendah", "santai" -> "Rendah"
                else -> "Sedang"
            }
            cleaned = cleaned.removeRange(prioMatch.range)
        }

        // 4. Intent (Event vs Task) & category detection
        val isTaskKeyword = Regex("""(?i)\b(tugas|pr|deadline|kumpul|kumpulkan|submit|kerjakan|selesaikan|beli|bayar|cek)\b""")
            .containsMatchIn(lower)
        val isClassKeyword = Regex("""(?i)\b(kuliah|kelas|praktikum|ujian|uts|uas|presentasi|seminar|dosen)\b""")
            .containsMatchIn(lower)
        val isStudyKeyword = Regex("""(?i)\b(belajar|review|latihan|baca|materi)\b""")
            .containsMatchIn(lower)
        val isEventKeyword = Regex("""(?i)\b(rapat|meeting|diskusi|olahraga|gym|jogging|acara|jadwal|janji)\b""")
            .containsMatchIn(lower)

        val inferredType = overrideType ?: when {
            isTaskKeyword && !hasExplicitRange -> QuickCaptureType.TASK
            hasExplicitRange || isClassKeyword || isEventKeyword -> QuickCaptureType.EVENT
            hasExplicitTime -> QuickCaptureType.EVENT
            else -> QuickCaptureType.TASK
        }

        val category = when {
            isClassKeyword -> "Kelas"
            isStudyKeyword -> "Belajar"
            else -> "Pribadi"
        }

        val resolvedStart = startTime ?: if (inferredType == QuickCaptureType.EVENT) "09:00" else "17:00"
        val resolvedEnd = endTime ?: addMinutes(resolvedStart, 60)

        // 5. Polish title
        val cleanTitle = cleaned
            .replace(Regex("""\s+"""), " ")
            .trim(' ', '-', ',', '.', ':', ';')
            .ifBlank { trimmed }
            .replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase(Locale.forLanguageTag("id-ID")) else ch.toString() }

        return ParsedQuickCapture(
            title = cleanTitle.take(160),
            type = inferredType,
            dateKey = dateKey,
            startTime = resolvedStart,
            endTime = resolvedEnd,
            priority = priority,
            category = category
        )
    }

    private fun resolveDate(lower: String, now: Date): Pair<String, String?> {
        if (lower.contains("minggu depan")) {
            return CMRDefaults.toDateKey(CMRDefaults.addDays(now, 7)) to "minggu depan"
        }
        if (Regex("""\bbesok\b""").containsMatchIn(lower)) {
            return CMRDefaults.toDateKey(CMRDefaults.addDays(now, 1)) to "besok"
        }
        if (Regex("""\blusa\b""").containsMatchIn(lower)) {
            return CMRDefaults.toDateKey(CMRDefaults.addDays(now, 2)) to "lusa"
        }
        if (lower.contains("hari ini")) {
            return CMRDefaults.toDateKey(now) to "hari ini"
        }

        for ((name, targetDayOfWeek) in weekdayMap) {
            if (Regex("""\b${Regex.escape(name)}\b""").containsMatchIn(lower)) {
                val cal = Calendar.getInstance().apply { time = now }
                val currentDow = cal.get(Calendar.DAY_OF_WEEK)
                var diff = (targetDayOfWeek - currentDow + 7) % 7
                if (diff == 0) diff = 0 // same day if explicitly named today
                return CMRDefaults.toDateKey(CMRDefaults.addDays(now, diff)) to name
            }
        }
        return CMRDefaults.toDateKey(now) to null
    }

    private fun adjustForPeriod(hhmm: String, period: String): String {
        val parts = hhmm.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: return hhmm
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        val adjustedH = when (period) {
            "siang" -> if (h in 1..4) h + 12 else h
            "sore" -> if (h in 1..7) h + 12 else h
            "malam" -> if (h in 1..11) h + 12 else h
            else -> h
        }.coerceIn(0, 23)
        return String.format(Locale.US, "%02d:%02d", adjustedH, m)
    }

    private fun addMinutes(hhmm: String, minutesToAdd: Int): String {
        val parts = hhmm.split(":")
        val h = parts.getOrNull(0)?.toIntOrNull() ?: 9
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
        val total = (h * 60 + m + minutesToAdd).coerceAtMost(23 * 60 + 55)
        return String.format(Locale.US, "%02d:%02d", total / 60, total % 60)
    }
}
