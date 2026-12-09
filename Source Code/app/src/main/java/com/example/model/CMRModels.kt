package com.example.model

import androidx.compose.runtime.Immutable

enum class MainTab(val title: String) {
    Beranda("Hari Ini"),
    Kalender("Kalender"),
    Fokus("Fokus"),
    Kelas("Kelas"),
    Lainnya("Lainnya")
}

enum class FocusHubTab(val title: String) {
    TUGAS("Tugas"),
    POMODORO("Pomodoro")
}

enum class SubRoute(val title: String) {
    Catatan("Catatan"),
    Tugas("Tugas"),
    Musik("Musik"),
    JamTidur("Jam Tidur"),
    JamBelajar("Jam Belajar"),
    AsistenAI("Capi AI"),
    Profil("Profil & Pengaturan"),
    Hidrasi("Hidrasi"),
    Ibadah("Jadwal Ibadah")
}

sealed class ScreenDestination {
    data class Tab(val tab: MainTab) : ScreenDestination()
    data class Sub(val route: SubRoute) : ScreenDestination()
}

enum class PomodoroPhase {
    FOCUS,
    BREAK
}

enum class SheetType {
    Quick,
    Note,
    Task,
    Event,
    Player,
    SleepSchedule,
    SleepQuality,
    FocusSchedule,
    StudySummary,
    Notifications,
    ClassSheet,
    AddClassAssignmentSheet,
    AddClassScheduleSheet
}

@Immutable
data class TaskSubtaskItem(
    val id: String,
    val title: String,
    val done: Boolean = false
)

@Immutable
data class TaskItem(
    val id: Long,
    val title: String,
    val description: String = "",
    val label: String = "Pribadi",
    val time: String = "17:00",
    val done: Boolean = false,
    val priority: String = "Sedang", // Tinggi, Sedang, Rendah
    val date: String,
    val createdFromNoteId: Long? = null,
    val imageUri: String? = null,
    val reminderMinutesBefore: Int? = 0,
    val subtasks: List<TaskSubtaskItem> = emptyList(),
    val estimatedMinutes: Int = 25,
    val submissionUrl: String? = null,
    val repeatRule: String = "NONE" // NONE, DAILY, WEEKLY
)

enum class RecurrenceUnit(val label: String) {
    NONE("Tidak berulang"),
    DAY("Hari"),
    WEEK("Minggu"),
    MONTH("Bulan"),
    YEAR("Tahun")
}

enum class EventEditScope {
    SINGLE,
    ALL
}

@Immutable
data class CalendarEventItem(
    val id: Long,
    val title: String,
    val time: String,
    val end: String,
    val location: String = "",
    val type: String = "Pribadi", // Pribadi, Kelas, Belajar, Tidur
    val date: String,
    val source: String? = null, // study-schedule, sleep-schedule, class-schedule
    val isOnline: Boolean = false,
    val mapsUrl: String? = null,
    val onlineMeetingUrl: String? = null,
    val imageUri: String? = null,
    val reminderMinutesBefore: Int? = 0,
    val repeatInterval: Int = 0, // 0 = tidak berulang, >=1 = setiap N unit
    val repeatUnit: String = "NONE", // NONE, DAY, WEEK, MONTH, YEAR
    val recurrenceGroupId: String? = null,
    val remoteClassId: String? = null,
    val remoteScheduleId: String? = null,
    val replacesEventId: Long? = null
)

@Immutable
data class CourseItem(
    val id: Long,
    val name: String,
    val teacher: String,
    val color: String, // teal, indigo, amber
    val code: String,
    val remoteId: String? = null,
    val creatorUid: String? = null,
    val memberUids: List<String> = emptyList(),
    val memberNames: Map<String, String> = emptyMap(),
    val adminUids: List<String> = emptyList(),
    val memberPhotos: Map<String, String> = emptyMap(),
    val memberBanners: Map<String, String> = emptyMap(),
    val pinnedNotice: String = "",
    val activeFocusUids: Map<String, Long> = emptyMap(),
    val activeFocusTopic: String = "",
    val classCheersCount: Int = 0,
    val cardThemeId: String = "class_aurora"
) {
    fun isUserAdmin(uid: String?): Boolean {
        if (remoteId.isNullOrBlank() || creatorUid.isNullOrBlank()) return true
        if (uid.isNullOrBlank()) return false
        return uid == creatorUid || uid in adminUids
    }
}

@Immutable
data class ClassAssignmentItem(
    val id: Long,
    val courseId: Long,
    val title: String,
    val description: String = "",
    val dueDate: String,
    val dueTime: String = "23:59",
    val completed: Boolean = false,
    val sharedBy: String = "Saya",
    val priority: String = "Sedang",
    val label: String = "Kelas",
    val imageUri: String? = null,
    val reminderMinutesBefore: Int? = 0,
    val remoteId: String? = null,
    val remoteClassId: String? = null,
    val createdByUid: String? = null,
    val completedByUids: List<String> = emptyList()
)

@Immutable
data class ClassScheduleItem(
    val id: Long,
    val courseId: Long,
    val title: String,
    val dayOrDate: String, // e.g. "2026-11-13" or "Senin & Rabu"
    val startTime: String,
    val endTime: String,
    val room: String = "",
    val sharedBy: String = "Saya",
    val type: String = "Kelas",
    val isOnline: Boolean = false,
    val mapsUrl: String? = null,
    val onlineMeetingUrl: String? = null,
    val imageUri: String? = null,
    val reminderMinutesBefore: Int? = 0,
    val repeatInterval: Int = 0,
    val repeatUnit: String = "NONE",
    val linkedEventId: Long? = null,
    val recurrenceGroupId: String? = null,
    val remoteId: String? = null,
    val remoteClassId: String? = null,
    val createdByUid: String? = null
)

@Immutable
data class NoteItem(
    val id: Long,
    val title: String,
    val body: String,
    val label: String = "Pribadi", // Pribadi, Kelas, Belajar, Ide
    val color: String = "lavender", // lavender, mint, peach, sky, sand
    val pinned: Boolean = false,
    val courseId: Long? = null,
    val createdAt: String,
    val updatedAt: String,
    val noteTime: String? = null,
    val reminderEnabled: Boolean = false,
    val images: List<String> = emptyList(),
    val videos: List<String> = emptyList(),
    val audios: List<String> = emptyList(),
    val links: List<String> = emptyList(),
    val remoteId: String? = null,
    val remoteClassId: String? = null,
    val sharedBy: String? = null,
    val createdByUid: String? = null
)

@Immutable
data class TrackItem(
    val id: Long = System.currentTimeMillis(),
    val title: String,
    val artist: String,
    val color: String = "sage", // sage, peach, lilac, blue
    val duration: Int = 180, // seconds
    val uriString: String? = null,
    val isLocal: Boolean = false
)

@Immutable
data class StudyScheduleConfig(
    val subject: String = "Fokus Belajar",
    val startTime: String = "16:00",
    val focusMinutes: Int = 25,
    val breakMinutes: Int = 5,
    val dailyGoalMinutes: Int = 120,
    val linkedTaskTitle: String? = null,
    val days: List<String> = listOf("Sen", "Rab", "Jum")
)

@Immutable
data class StudySessionRecord(
    val id: Long,
    val date: String,
    val minutes: Int,
    val subject: String
)

@Immutable
data class SleepScheduleConfig(
    val bedtime: String = "22:00",
    val wakeTime: String = "06:00",
    val days: List<String> = listOf("Sen", "Sel", "Rab", "Kam", "Jum"),
    val updatedAtMillis: Long = 0L
)

@Immutable
data class SleepLogRecord(
    val id: Long,
    val date: String,
    val quality: Int,
    val durationHours: Float = 0f,
    val trackedLive: Boolean = false
)

@Immutable
data class WaterLogRecord(
    val date: String,
    val totalMl: Int
)

@Immutable
data class MusicPlayerState(
    val trackIndex: Int = 0,
    val isPlaying: Boolean = false,
    val isStarted: Boolean = false,
    val seekSeconds: Int = 0,
    val shuffle: Boolean = false,
    val repeat: Boolean = false
)

@Immutable
data class AgentMessageItem(
    val id: String = java.util.UUID.randomUUID().toString(),
    val role: String, // "user", "model"
    val text: String,
    val imageUri: String? = null,
    val suggestedEvents: List<CalendarEventItem> = emptyList(),
    val suggestedTasks: List<TaskItem> = emptyList(),
    val applied: Boolean = false,
    val isOfflineFallback: Boolean = false,
    val modelUsed: String? = null,
    val fallbackReason: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Immutable
data class AgentChatSession(
    val id: String = java.util.UUID.randomUUID().toString(),
    val title: String,
    val updatedAt: Long = System.currentTimeMillis(),
    val messages: List<AgentMessageItem> = emptyList()
)

@Immutable
data class NotificationItem(
    val id: Long,
    val title: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
    val type: String = "reminder", // "event", "task", "reminder", "system"
    val targetId: Long? = null,
    val dateKey: String = ""
)

@Immutable
data class ClassPollOption(
    val id: String,
    val text: String,
    val voterUids: List<String> = emptyList()
)

@Immutable
data class ClassPollItem(
    val id: Long,
    val courseId: Long,
    val question: String,
    val options: List<ClassPollOption> = emptyList(),
    val createdByName: String = "",
    val createdByUid: String? = null,
    val isClosed: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Immutable
data class ClassResourceItem(
    val id: Long,
    val courseId: Long,
    val title: String,
    val url: String,
    val category: String = "Drive", // Slide, Drive, LMS, Video, Lainnya
    val addedByName: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

@Immutable
data class CMRState(
    val tasks: List<TaskItem> = emptyList(),
    val events: List<CalendarEventItem> = emptyList(),
    val courses: List<CourseItem> = emptyList(),
    val classAssignments: List<ClassAssignmentItem> = emptyList(),
    val classSchedules: List<ClassScheduleItem> = emptyList(),
    val classPolls: List<ClassPollItem> = emptyList(),
    val classResources: List<ClassResourceItem> = emptyList(),
    val notes: List<NoteItem> = emptyList(),
    val tracks: List<TrackItem> = emptyList(),
    val role: String = "Siswa",
    val userName: String = "Pengguna",
    val userEmail: String? = null,
    val userPhotoUrl: String? = null,
    val profileBannerId: String = "anim_aurora",
    val isLoggedIn: Boolean = false,
    val authCompleted: Boolean = false,
    val authProvider: String = "guest", // "guest", "manual", "google"
    val darkTheme: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val unreadNotifications: Int = 0,
    val notifications: List<NotificationItem> = emptyList(),
    val introSeen: Boolean = false,
    val timezone: String = "WIB", // WIB, WITA, WIT
    val sleepSchedule: SleepScheduleConfig = SleepScheduleConfig(),
    val sleepLogs: List<SleepLogRecord> = emptyList(),
    val studySchedule: StudyScheduleConfig = StudyScheduleConfig(),
    val studySessions: List<StudySessionRecord> = emptyList(),
    val music: MusicPlayerState = MusicPlayerState(),
    val agentMessages: List<AgentMessageItem> = emptyList(),
    val agentSessions: List<AgentChatSession> = emptyList(),
    val activeAgentSessionId: String? = null,
    val seenTutorials: List<String> = emptyList(),
    val dismissedReminderKeys: List<String> = emptyList(),
    val dailyMood: String = "Stabil", // Segar, Stabil, Lelah
    val dailyMoodDate: String = "",
    val waterGlassesToday: Int = 0,
    val waterGoalGlasses: Int = 8,
    val waterDate: String = "",
    val waterMlToday: Int = 0,
    val waterGoalMl: Int = 2000,
    val waterLogs: List<WaterLogRecord> = emptyList(),
    val prayerReminderEnabled: Boolean = true,
    val prayerCity: String = "",
    val prayerLatitude: Double? = null,
    val prayerLongitude: Double? = null,
    val prayerUtcOffset: Double? = null,
    val prayerAutoLocation: Boolean = true,
    val language: String = "id", // "id" = Bahasa Indonesia, "en" = English
    val languageManuallySet: Boolean = false
)
