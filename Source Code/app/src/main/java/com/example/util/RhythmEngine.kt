package com.example.util

import androidx.compose.runtime.Immutable
import com.example.data.CMRDefaults
import com.example.model.CMRState
import com.example.model.CalendarEventItem
import com.example.model.StudySessionRecord
import java.util.Calendar
import java.util.Date
import kotlin.math.roundToInt

@Immutable
data class ScheduleConflict(
    val first: CalendarEventItem,
    val second: CalendarEventItem
)

@Immutable
data class DailyRhythmPoint(
    val dateKey: String,
    val dayShort: String,
    val focusMinutes: Int,
    val sleepQuality: Int?,
    val isToday: Boolean
)

@Immutable
data class DailyRhythmSnapshot(
    val overallScore: Int,
    val sleepScore: Int,
    val focusScore: Int,
    val taskScore: Int,
    val scheduleScore: Int,
    val statusLabel: String,
    val insight: String,
    val focusStreakDays: Int,
    val todayFocusMinutes: Int,
    val weeklyFocusMinutes: Int,
    val averageSleepQuality: Double?,
    val weeklyPoints: List<DailyRhythmPoint>,
    val todayConflicts: List<ScheduleConflict>,
    val hasActivityData: Boolean
)

object RhythmEngine {

    private val indonesianDayShort = mapOf(
        Calendar.MONDAY to "Sen",
        Calendar.TUESDAY to "Sel",
        Calendar.WEDNESDAY to "Rab",
        Calendar.THURSDAY to "Kam",
        Calendar.FRIDAY to "Jum",
        Calendar.SATURDAY to "Sab",
        Calendar.SUNDAY to "Min"
    )

    fun parseMinutesOfDay(hhmm: String): Int? {
        val cleaned = hhmm.trim().replace(".", ":")
        val parts = cleaned.split(":")
        if (parts.size < 2) return null
        val h = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        if (h !in 0..23 || m !in 0..59) return null
        return h * 60 + m
    }

    private fun isOvernightOrSleep(event: CalendarEventItem): Boolean {
        if (event.type.equals("Tidur", ignoreCase = true) || event.source == "sleep-schedule") {
            return true
        }
        val start = parseMinutesOfDay(event.time) ?: return true
        val end = parseMinutesOfDay(event.end) ?: return true
        return end <= start
    }

    fun intervalsOverlap(startA: Int, endA: Int, startB: Int, endB: Int): Boolean {
        return startA < endB && startB < endA
    }

    fun findConflicts(
        events: List<CalendarEventItem>,
        dateKey: String
    ): List<ScheduleConflict> {
        val dayEvents = events
            .filter { it.date == dateKey && !isOvernightOrSleep(it) }
            .sortedBy { parseMinutesOfDay(it.time) ?: 0 }

        val conflicts = mutableListOf<ScheduleConflict>()
        for (i in dayEvents.indices) {
            val a = dayEvents[i]
            val startA = parseMinutesOfDay(a.time) ?: continue
            val endA = parseMinutesOfDay(a.end) ?: continue
            for (j in i + 1 until dayEvents.size) {
                val b = dayEvents[j]
                val startB = parseMinutesOfDay(b.time) ?: continue
                val endB = parseMinutesOfDay(b.end) ?: continue
                if (intervalsOverlap(startA, endA, startB, endB)) {
                    conflicts.add(ScheduleConflict(a, b))
                }
            }
        }
        return conflicts
    }

    fun findConflictsAgainstExisting(
        candidate: CalendarEventItem,
        existingEvents: List<CalendarEventItem>
    ): List<CalendarEventItem> {
        if (isOvernightOrSleep(candidate)) return emptyList()
        val startC = parseMinutesOfDay(candidate.time) ?: return emptyList()
        val endC = parseMinutesOfDay(candidate.end) ?: return emptyList()

        return existingEvents.filter { ev ->
            if (ev.id == candidate.id || ev.date != candidate.date || isOvernightOrSleep(ev)) {
                false
            } else {
                val startE = parseMinutesOfDay(ev.time) ?: return@filter false
                val endE = parseMinutesOfDay(ev.end) ?: return@filter false
                intervalsOverlap(startC, endC, startE, endE)
            }
        }
    }

    fun computeFocusStreak(
        studySessions: List<StudySessionRecord>,
        today: Date = Date()
    ): Int {
        val activeDates = studySessions
            .filter { it.minutes > 0 }
            .map { it.date }
            .toSet()
        if (activeDates.isEmpty()) return 0

        val todayKey = CMRDefaults.toDateKey(today)
        val yesterdayKey = CMRDefaults.toDateKey(CMRDefaults.addDays(today, -1))
        var offset = when {
            todayKey in activeDates -> 0
            yesterdayKey in activeDates -> -1
            else -> return 0
        }

        var streak = 0
        while (true) {
            val key = CMRDefaults.toDateKey(CMRDefaults.addDays(today, offset))
            if (key in activeDates) {
                streak++
                offset--
            } else {
                break
            }
        }
        return streak
    }

    fun computeSnapshot(
        state: CMRState,
        now: Date = Date()
    ): DailyRhythmSnapshot {
        val todayKey = CMRDefaults.toDateKey(now)
        val todayConflicts = findConflicts(state.events, todayKey)
        val dailyGoal = state.studySchedule.dailyGoalMinutes.coerceAtLeast(15)

        // 1. Sleep Score (duration target 7-9h + recent quality log)
        val sleepMins = CMRDefaults.calculateSleepDurationMinutes(
            state.sleepSchedule.bedtime,
            state.sleepSchedule.wakeTime
        )
        val durationScore = when {
            sleepMins in 420..540 -> 92
            sleepMins in 360..419 || sleepMins in 541..600 -> 74
            sleepMins in 300..359 -> 54
            else -> 38
        }
        val latestSleepQuality = state.sleepLogs.lastOrNull()?.quality
        val sleepScore = if (latestSleepQuality != null) {
            val qualityScore = (latestSleepQuality.coerceIn(1, 5) * 20)
            (durationScore * 0.45 + qualityScore * 0.55).roundToInt().coerceIn(0, 100)
        } else {
            durationScore
        }

        // 2. Focus Score
        val todayFocusMinutes = state.studySessions
            .filter { it.date == todayKey }
            .sumOf { it.minutes }
        val focusScore = ((todayFocusMinutes.toFloat() / dailyGoal.toFloat()) * 100f)
            .roundToInt()
            .coerceIn(0, 100)

        // 3. Task Control Score (Personal + Class assignments due today or overdue)
        val relevantPersonal = state.tasks.filter { it.date <= todayKey }
        val relevantClass = state.classAssignments.filter { it.dueDate <= todayKey }
        val totalRelevantTasks = relevantPersonal.size + relevantClass.size
        val completedRelevantTasks = relevantPersonal.count { it.done } + relevantClass.count { it.completed }
        val activeHighPriority = state.tasks.count { !it.done && it.priority == "Tinggi" } +
            state.classAssignments.count { !it.completed && it.priority == "Tinggi" }

        val taskScore = if (totalRelevantTasks == 0) {
            val upcomingPending = state.tasks.count { !it.done } + state.classAssignments.count { !it.completed }
            val completedAny = state.tasks.count { it.done } + state.classAssignments.count { it.completed }
            when {
                upcomingPending == 0 && completedAny == 0 -> 0
                upcomingPending == 0 -> 100
                else -> (82 - (activeHighPriority * 5)).coerceIn(50, 95)
            }
        } else {
            val completionRatio = completedRelevantTasks.toFloat() / totalRelevantTasks.toFloat()
            val raw = (completionRatio * 100f - (activeHighPriority * 4f).coerceAtMost(16f)).roundToInt()
            raw.coerceIn(0, 100)
        }

        // 4. Hydration Score (today's logged ml vs daily goal)
        val waterMlToday = if (state.waterDate == todayKey) state.waterMlToday else 0
        val waterGoalMl = state.waterGoalMl.coerceIn(500, 6000)
        val hydrationScore = ((waterMlToday.toFloat() / waterGoalMl.toFloat()) * 100f)
            .roundToInt()
            .coerceIn(0, 100)

        // 5. Schedule Balance Score (conflicts & density)
        val todayNonSleepEvents = state.events.filter { it.date == todayKey && !isOvernightOrSleep(it) }
        val scheduledMinutesToday = todayNonSleepEvents.sumOf { ev ->
            val s = parseMinutesOfDay(ev.time) ?: 0
            val e = parseMinutesOfDay(ev.end) ?: s
            (e - s).coerceAtLeast(0)
        }
        val densityPenalty = when {
            scheduledMinutesToday > 540 -> 24 // > 9 hours scheduled
            scheduledMinutesToday > 420 -> 12 // > 7 hours scheduled
            else -> 0
        }
        val conflictPenalty = todayConflicts.size * 24
        val scheduleScore = (100 - densityPenalty - conflictPenalty).coerceIn(15, 100)

        val hasActivityData = state.events.isNotEmpty() ||
            state.tasks.isNotEmpty() ||
            state.classAssignments.isNotEmpty() ||
            state.studySessions.isNotEmpty() ||
            state.sleepLogs.isNotEmpty() ||
            waterMlToday > 0

        val effectiveMood = if (state.dailyMoodDate == todayKey) state.dailyMood else "Stabil"
        val moodAdjustment = when (effectiveMood) {
            "Lelah" -> -5
            "Segar" -> 4
            else -> 0
        }

        // Honest Rhythm Score: starts at 0% before any daily activity is logged, then rises smoothly
        // as focus sessions, tasks, hydration, sleep, and conflict-free schedule progress.
        val overallScore = if (!hasActivityData) {
            0
        } else {
            val activeWeights = mutableListOf<Pair<Double, Int>>()
            activeWeights.add(0.28 to focusScore)
            activeWeights.add(0.20 to sleepScore)
            activeWeights.add(0.17 to hydrationScore)
            activeWeights.add(0.15 to scheduleScore)
            if (totalRelevantTasks > 0 || state.tasks.isNotEmpty() || state.classAssignments.isNotEmpty()) {
                activeWeights.add(0.20 to taskScore)
            }
            val weightSum = activeWeights.sumOf { it.first }.coerceAtLeast(0.01)
            val weightedAvg = activeWeights.sumOf { (w, s) -> w * s } / weightSum
            (weightedAvg + moodAdjustment).roundToInt().coerceIn(0, 100)
        }

        val statusLabel = when {
            !hasActivityData -> "Siap Dimulai"
            todayConflicts.isNotEmpty() || overallScore < 55 -> "Perlu Jeda"
            overallScore < 76 -> "Cukup Padat"
            else -> "Seimbang"
        }

        val insight = when {
            todayConflicts.isNotEmpty() ->
                "Terdeteksi ${todayConflicts.size} bentrok jadwal hari ini. Atur ulang agar tidak saling menabrak."
            !hasActivityData ->
                "Tambahkan agenda atau mulai satu sesi fokus untuk memetakan ritme harianmu."
            effectiveMood == "Lelah" && activeHighPriority > 0 ->
                "Energi sedang rendah dengan $activeHighPriority tugas prioritas tinggi. Coba sesi pendek 15 menit."
            sleepMins < 360 ->
                "Target tidur kurang dari 6 jam. Coba tidur lebih awal malam ini."
            todayFocusMinutes >= dailyGoal ->
                "Target fokus harian ${dailyGoal} menit sudah tercapai. Jaga waktu istirahatmu."
            totalRelevantTasks > 0 && completedRelevantTasks < totalRelevantTasks ->
                "${totalRelevantTasks - completedRelevantTasks} tugas tenggat hari ini menunggu. Mulai dari yang terpenting."
            else ->
                "Ritme jadwal, fokus, dan istirahatmu berada di jalur yang sehat."
        }

        // 7-day trend points (oldest -> today)
        val sessionsByDate = state.studySessions.groupBy { it.date }
        val sleepByDate = state.sleepLogs.groupBy { it.date }
        val weeklyPoints = (-6..0).map { offset ->
            val d = CMRDefaults.addDays(now, offset)
            val key = CMRDefaults.toDateKey(d)
            val cal = Calendar.getInstance().apply { time = d }
            val dayShort = indonesianDayShort[cal.get(Calendar.DAY_OF_WEEK)] ?: "-"
            val mins = sessionsByDate[key]?.sumOf { it.minutes } ?: 0
            val quality = sleepByDate[key]?.lastOrNull()?.quality
            DailyRhythmPoint(
                dateKey = key,
                dayShort = dayShort,
                focusMinutes = mins,
                sleepQuality = quality,
                isToday = offset == 0
            )
        }

        val weeklyFocusMinutes = weeklyPoints.sumOf { it.focusMinutes }
        val recentSleepQualities = state.sleepLogs.takeLast(7).map { it.quality }
        val avgSleepQuality = if (recentSleepQualities.isEmpty()) null else recentSleepQualities.average()

        return DailyRhythmSnapshot(
            overallScore = overallScore,
            sleepScore = sleepScore,
            focusScore = focusScore,
            taskScore = taskScore,
            scheduleScore = scheduleScore,
            statusLabel = statusLabel,
            insight = insight,
            focusStreakDays = computeFocusStreak(state.studySessions, now),
            todayFocusMinutes = todayFocusMinutes,
            weeklyFocusMinutes = weeklyFocusMinutes,
            averageSleepQuality = avgSleepQuality,
            weeklyPoints = weeklyPoints,
            todayConflicts = todayConflicts,
            hasActivityData = hasActivityData
        )
    }

    fun buildWeeklyDigestText(
        snapshot: DailyRhythmSnapshot,
        userName: String,
        dailyGoalMinutes: Int
    ): String = buildString {
        appendLine("Ringkasan Ritme Mingguan ChronoMemo ($userName)")
        appendLine("Skor Ritme Hari Ini: ${snapshot.overallScore}/100 (${snapshot.statusLabel})")
        appendLine("- Keteraturan Tidur: ${snapshot.sleepScore}%")
        appendLine("- Fokus Harian: ${snapshot.focusScore}% (${snapshot.todayFocusMinutes}/${dailyGoalMinutes} mnt)")
        appendLine("- Kendali Tugas: ${snapshot.taskScore}%")
        appendLine("- Keseimbangan Jadwal: ${snapshot.scheduleScore}%")
        appendLine("Total Fokus 7 Hari: ${snapshot.weeklyFocusMinutes} menit · Streak: ${snapshot.focusStreakDays} hari")
        snapshot.averageSleepQuality?.let {
            appendLine(String.format(java.util.Locale.US, "Rata-rata Kualitas Tidur: %.1f / 5", it))
        }
        append("Catatan Ritme: ${snapshot.insight}")
    }
}
