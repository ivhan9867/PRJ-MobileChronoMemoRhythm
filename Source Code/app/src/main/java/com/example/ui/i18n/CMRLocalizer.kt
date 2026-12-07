package com.example.ui.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.model.FocusHubTab
import com.example.model.MainTab
import com.example.model.SubRoute
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Global CompositionLocal holding the active app language ("id" for Indonesian, "en" for English).
 * Defaults to "id" for full backward compatibility with existing tests and saved state.
 */
val LocalAppLanguage = staticCompositionLocalOf { "id" }

@Composable
fun isEnglish(): Boolean = LocalAppLanguage.current == "en"

@Composable
fun tr(id: String, en: String): String = if (LocalAppLanguage.current == "en") en else id

object CMRLang {

    fun isEn(lang: String): Boolean = lang.equals("en", ignoreCase = true)

    fun tr(lang: String, id: String, en: String): String = if (isEn(lang)) en else id

    fun tabTitle(tab: MainTab, lang: String): String = if (isEn(lang)) {
        when (tab) {
            MainTab.Beranda -> "Today"
            MainTab.Kalender -> "Calendar"
            MainTab.Fokus -> "Focus"
            MainTab.Kelas -> "Classes"
            MainTab.Lainnya -> "More"
        }
    } else {
        tab.title
    }

    fun focusTabTitle(tab: FocusHubTab, lang: String): String = if (isEn(lang)) {
        when (tab) {
            FocusHubTab.TUGAS -> "Tasks"
            FocusHubTab.POMODORO -> "Pomodoro"
        }
    } else {
        tab.title
    }

    fun subRouteTitle(route: SubRoute, lang: String): String = if (isEn(lang)) {
        when (route) {
            SubRoute.Catatan -> "Notes"
            SubRoute.Tugas -> "Tasks"
            SubRoute.Musik -> "Focus Music"
            SubRoute.JamTidur -> "Sleep Rhythm"
            SubRoute.JamBelajar -> "Study Focus"
            SubRoute.AsistenAI -> "Capi AI"
            SubRoute.Profil -> "Profile & Settings"
            SubRoute.Hidrasi -> "Drink"
            SubRoute.Ibadah -> "Prayer Times"
        }
    } else {
        route.title
    }

    fun priorityLabel(priority: String, lang: String): String = if (isEn(lang)) {
        when (priority) {
            "Tinggi" -> "High"
            "Rendah" -> "Low"
            else -> "Medium"
        }
    } else {
        priority
    }

    fun eventTypeLabel(type: String, lang: String): String = if (isEn(lang)) {
        when (type) {
            "Kelas" -> "Class"
            "Belajar" -> "Study"
            "Tidur" -> "Sleep"
            "Pribadi" -> "Personal"
            else -> type
        }
    } else {
        type
    }

    fun moodLabel(mood: String, lang: String): String = if (isEn(lang)) {
        when (mood) {
            "Segar" -> "Fresh"
            "Lelah" -> "Tired"
            else -> "Steady"
        }
    } else {
        mood
    }

    fun dayShortNames(lang: String): List<String> = if (isEn(lang)) {
        listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    } else {
        listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
    }

    fun formatDateKey(
        dateKey: String,
        lang: String,
        patternId: String = "EEEE, d MMM yyyy",
        patternEn: String = "EEE, MMM d, yyyy"
    ): String {
        return try {
            val parser = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val parsed = parser.parse(dateKey) ?: return dateKey
            val locale = if (isEn(lang)) Locale.US else Locale.forLanguageTag("id-ID")
            val pattern = if (isEn(lang)) patternEn else patternId
            SimpleDateFormat(pattern, locale).format(parsed)
        } catch (_: Exception) {
            dateKey
        }
    }

    fun formatMonthYear(date: Date, lang: String): String {
        val locale = if (isEn(lang)) Locale.US else Locale.forLanguageTag("id-ID")
        return SimpleDateFormat("MMMM yyyy", locale).format(date)
    }

    fun prayerCountdown(minutesRemaining: Int, lang: String): String {
        val h = minutesRemaining / 60
        val m = minutesRemaining % 60
        return if (isEn(lang)) {
            when {
                minutesRemaining <= 1 -> "Starting soon"
                h > 0 && m > 0 -> "in ${h}h ${m}m"
                h > 0 -> "in ${h}h"
                else -> "in ${m}m"
            }
        } else {
            when {
                minutesRemaining <= 1 -> "Sebentar lagi"
                h > 0 && m > 0 -> "${h}j ${m}m lagi"
                h > 0 -> "${h} jam lagi"
                else -> "${m} mnt lagi"
            }
        }
    }

    fun prayerName(name: String, lang: String): String = if (isEn(lang)) {
        when (name) {
            "Subuh" -> "Fajr"
            "Dzuhur" -> "Dhuhr"
            "Ashar" -> "Asr"
            "Maghrib" -> "Maghrib"
            "Isya" -> "Isha"
            else -> name
        }
    } else {
        name
    }
}
