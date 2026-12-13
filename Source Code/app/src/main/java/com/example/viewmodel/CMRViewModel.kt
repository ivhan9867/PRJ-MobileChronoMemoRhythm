package com.example.viewmodel

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import androidx.core.net.toUri
import androidx.credentials.CredentialManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.alarm.ReminderScheduler
import com.example.ai.AgendaAgentService
import com.example.auth.AuthManager
import com.example.data.CMRDefaults
import com.example.data.CMRRepository
import com.example.data.ClassFirestoreRepository
import com.example.data.ClassInviteLinkHelper
import com.example.data.RemoteClassAssignment
import com.example.data.RemoteClassNote
import com.example.data.RemoteClassRoom
import com.example.data.RemoteClassSchedule
import com.example.data.UserFirestoreRepository
import com.example.model.*
import com.example.util.AppCheckDiagnostics
import com.example.util.AppCheckStatus
import com.example.util.MusicScanner
import com.example.util.ParsedQuickCapture
import com.example.util.QuickCaptureType
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.*
import kotlin.math.abs

data class EventDraftPrefill(
    val dateKey: String,
    val startTime: String? = null,
    val endTime: String? = null
)

data class FirebaseDiagnosticsInfo(
    val isFirebaseInitialized: Boolean,
    val isSignedIn: Boolean,
    val appCheckStatus: AppCheckStatus,
    val firestoreDatabaseId: String,
    val primaryAiModel: String,
    val fallbackAiModel: String,
    val isDirectApiKeyActive: Boolean
)

data class WelcomeTransitionState(
    val userName: String,
    val isGoogleAccount: Boolean,
    val authProvider: String = if (isGoogleAccount) "google" else "guest"
)

data class PrayerAlertState(
    val prayerName: String,
    val timeHHmm: String,
    val cityName: String
)

class CMRViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CMRRepository(application)
    private val classRepository by lazy { ClassFirestoreRepository(application) }
    private val userRepository by lazy { UserFirestoreRepository(application) }

    private val _state = MutableStateFlow(repository.loadState())
    val state: StateFlow<CMRState> = _state.asStateFlow()

    private val _currentDestination = MutableStateFlow<ScreenDestination>(ScreenDestination.Tab(MainTab.Beranda))
    val currentDestination: StateFlow<ScreenDestination> = _currentDestination.asStateFlow()

    private val _activeSheet = MutableStateFlow<SheetType?>(null)
    val activeSheet: StateFlow<SheetType?> = _activeSheet.asStateFlow()

    private val _editingId = MutableStateFlow<Long?>(null)
    val editingId: StateFlow<Long?> = _editingId.asStateFlow()

    private val _eventDraftPrefill = MutableStateFlow<EventDraftPrefill?>(null)
    val eventDraftPrefill: StateFlow<EventDraftPrefill?> = _eventDraftPrefill.asStateFlow()

    private val _selectedCourseId = MutableStateFlow<Long?>(null)
    val selectedCourseId: StateFlow<Long?> = _selectedCourseId.asStateFlow()

    private val _calendarDate = MutableStateFlow(Date())
    val calendarDate: StateFlow<Date> = _calendarDate.asStateFlow()

    private val _calendarView = MutableStateFlow("Hari") // Hari, Minggu, Bulan, Agenda
    val calendarView: StateFlow<String> = _calendarView.asStateFlow()

    private val _noteSearch = MutableStateFlow("")
    val noteSearch: StateFlow<String> = _noteSearch.asStateFlow()

    private val _noteFilter = MutableStateFlow("Semua")
    val noteFilter: StateFlow<String> = _noteFilter.asStateFlow()

    private val _toast = MutableStateFlow<Pair<String, (() -> Unit)?>?>(null)
    val toast: StateFlow<Pair<String, (() -> Unit)?>?> = _toast.asStateFlow()

    // Multi-user Class Sync State
    private val _classActionLoading = MutableStateFlow(false)
    val classActionLoading: StateFlow<Boolean> = _classActionLoading.asStateFlow()

    private val _classError = MutableStateFlow<String?>(null)
    val classError: StateFlow<String?> = _classError.asStateFlow()

    private val _pendingInviteCode = MutableStateFlow<String?>(null)
    val pendingInviteCode: StateFlow<String?> = _pendingInviteCode.asStateFlow()

    private val _focusHubTab = MutableStateFlow(FocusHubTab.TUGAS)
    val focusHubTab: StateFlow<FocusHubTab> = _focusHubTab.asStateFlow()

    private val _zenFocusMode = MutableStateFlow(false)
    val zenFocusMode: StateFlow<Boolean> = _zenFocusMode.asStateFlow()

    private val _sleepTrackerActive = MutableStateFlow(false)
    val sleepTrackerActive: StateFlow<Boolean> = _sleepTrackerActive.asStateFlow()

    private val _sleepTrackerStartMillis = MutableStateFlow(0L)
    val sleepTrackerStartMillis: StateFlow<Long> = _sleepTrackerStartMillis.asStateFlow()

    private val _activePrayerAlert = MutableStateFlow<PrayerAlertState?>(null)
    val activePrayerAlert: StateFlow<PrayerAlertState?> = _activePrayerAlert.asStateFlow()
    private var lastAlertedPrayerKey: String? = null

    // Focus Timer
    private val _focusSecondsLeft = MutableStateFlow(25 * 60)
    val focusSecondsLeft: StateFlow<Int> = _focusSecondsLeft.asStateFlow()

    private val _focusRunning = MutableStateFlow(false)
    val focusRunning: StateFlow<Boolean> = _focusRunning.asStateFlow()

    private val _pomodoroPhase = MutableStateFlow(PomodoroPhase.FOCUS)
    val pomodoroPhase: StateFlow<PomodoroPhase> = _pomodoroPhase.asStateFlow()

    private val _lastCompletedFocusMinutes = MutableStateFlow(25)
    val lastCompletedFocusMinutes: StateFlow<Int> = _lastCompletedFocusMinutes.asStateFlow()

    private val _isReopeningIntro = MutableStateFlow(false)
    val isReopeningIntro: StateFlow<Boolean> = _isReopeningIntro.asStateFlow()

    private val _welcomeTransition = MutableStateFlow<WelcomeTransitionState?>(null)
    val welcomeTransition: StateFlow<WelcomeTransitionState?> = _welcomeTransition.asStateFlow()

    private val _agentGenerating = MutableStateFlow(false)
    val agentGenerating: StateFlow<Boolean> = _agentGenerating.asStateFlow()

    private val agentService = AgendaAgentService.fromContext(application)

    private val _customGeminiApiKeyActive = MutableStateFlow(agentService.isDirectApiKeyConfigured())
    val customGeminiApiKeyActive: StateFlow<Boolean> = _customGeminiApiKeyActive.asStateFlow()

    private val navHistory = ArrayDeque<ScreenDestination>()

    private val pendingGuestEventIds = Collections.synchronizedSet(mutableSetOf<Long>())
    private val pendingGuestTaskIds = Collections.synchronizedSet(mutableSetOf<Long>())
    private val pendingGuestNoteIds = Collections.synchronizedSet(mutableSetOf<Long>())

    private var musicJob: Job? = null
    private var focusJob: Job? = null
    private var toastJob: Job? = null
    private var hasAttemptedAutoSignIn: Boolean = false
    private var mediaPlayer: MediaPlayer? = null
    private var isMediaPrepared: Boolean = false
    private var audioFocusRequest: AudioFocusRequest? = null
    private var classesListenerJob: Job? = null
    private val classSubItemJobs = mutableMapOf<String, Job>()
    private var activeObservedUid: String? = null
    private var userAgentMessagesJob: Job? = null
    private var userEventsJob: Job? = null
    private var userTasksJob: Job? = null
    private var userNotesJob: Job? = null
    private var userRhythmJob: Job? = null
    private var activeUserSyncUid: String? = null

    private val audioFocusChangeListener = AudioManager.OnAudioFocusChangeListener { focusChange ->
        when (focusChange) {
            AudioManager.AUDIOFOCUS_LOSS,
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                if (_state.value.music.isPlaying) {
                    try {
                        mediaPlayer?.pause()
                    } catch (_: Exception) {}
                    stopMusicTicker()
                    _state.update { it.copy(music = it.music.copy(isPlaying = false)) }
                }
            }
            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                try {
                    mediaPlayer?.setVolume(0.25f, 0.25f)
                } catch (_: Exception) {}
            }
            AudioManager.AUDIOFOCUS_GAIN -> {
                try {
                    mediaPlayer?.setVolume(1.0f, 1.0f)
                } catch (_: Exception) {}
            }
        }
    }

    init {
        _focusSecondsLeft.value = _state.value.studySchedule.focusMinutes * 60
        val firebaseInitialized = runCatching {
            com.google.firebase.FirebaseApp.getApps(application).isNotEmpty()
        }.getOrDefault(false)
        val currentUser = try {
            Firebase.auth.currentUser
        } catch (_: Exception) {
            null
        }
        val localCompletedFlow = _state.value.authCompleted && _state.value.introSeen
        if (currentUser != null && localCompletedFlow) {
            val safeName = currentUser.displayName?.trim()?.ifBlank { _state.value.userName } ?: _state.value.userName
            _state.update {
                it.copy(
                    userName = safeName,
                    userEmail = currentUser.email,
                    userPhotoUrl = currentUser.photoUrl?.toString(),
                    isLoggedIn = true,
                    authCompleted = true,
                    introSeen = true
                )
            }
            startClassSync(currentUser.uid)
            startUserDataSync(currentUser.uid)
        } else if (currentUser != null && !localCompletedFlow) {
            // Fresh install or incomplete onboarding: never skip onboarding/login due to cached Firebase auth!
            runCatching { Firebase.auth.signOut() }
            _state.update {
                it.copy(
                    isLoggedIn = false,
                    authCompleted = false,
                    introSeen = false,
                    authProvider = "guest",
                    userEmail = null,
                    userPhotoUrl = null
                )
            }
            persist()
        } else if (firebaseInitialized && _state.value.isLoggedIn && _state.value.authProvider == "google") {
            // Reconcile stale Google logged-in flag (e.g. revoked token)
            _state.update {
                it.copy(
                    isLoggedIn = false,
                    userEmail = null,
                    userPhotoUrl = null
                )
            }
            persist()
        }
        ReminderScheduler.createNotificationChannel(getApplication())
        syncDueReminders()
        ReminderScheduler.rescheduleAll(getApplication(), _state.value)
    }

    private fun persist() {
        repository.saveState(_state.value)
    }

    fun shouldAttemptAutoSignIn(): Boolean {
        if (hasAttemptedAutoSignIn) return false
        hasAttemptedAutoSignIn = true
        // Never prompt Google account picker for new users or guests who haven't signed in with Google
        val snap = _state.value
        return snap.authCompleted && snap.introSeen && snap.isLoggedIn && snap.authProvider == "google"
    }

    fun triggerPrayerAlert(prayerName: String, timeHHmm: String, cityName: String = "") {
        val resolvedCity = cityName.ifBlank {
            com.example.util.PrayerTimesCalculator.calculateForState(_state.value).cityName
        }
        _activePrayerAlert.value = PrayerAlertState(
            prayerName = prayerName,
            timeHHmm = timeHHmm,
            cityName = resolvedCity
        )
    }

    fun dismissPrayerAlert() {
        _activePrayerAlert.value = null
    }

    fun checkLivePrayerArrival() {
        val snap = _state.value
        if (!snap.prayerReminderEnabled || !snap.introSeen || !snap.authCompleted) return
        if (_activePrayerAlert.value != null) return
        val now = Date()
        val cal = Calendar.getInstance().apply { time = now }
        val nowMinutes = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val todayKey = CMRDefaults.toDateKey(now)
        val schedule = com.example.util.PrayerTimesCalculator.calculateForState(snap, now)
        val matched = schedule.allSlots.firstOrNull { it.minutesOfDay == nowMinutes } ?: return
        val uniqueKey = "${todayKey}_${matched.name}"
        if (lastAlertedPrayerKey == uniqueKey) return
        lastAlertedPrayerKey = uniqueKey
        _activePrayerAlert.value = PrayerAlertState(
            prayerName = matched.name,
            timeHHmm = matched.timeHHmm,
            cityName = schedule.cityName
        )
    }

    fun showToast(message: String, undo: (() -> Unit)? = null) {
        toastJob?.cancel()
        _toast.value = Pair(message, undo)
        toastJob = viewModelScope.launch {
            delay(4000)
            if (_toast.value?.first == message) {
                _toast.value = null
            }
        }
    }

    fun clearToast() {
        toastJob?.cancel()
        toastJob = null
        _toast.value = null
    }

    fun navigateToTab(tab: MainTab) {
        navHistory.clear()
        _currentDestination.value = ScreenDestination.Tab(tab)
        _selectedCourseId.value = null
    }

    fun setFocusHubTab(tab: FocusHubTab) {
        _focusHubTab.value = tab
    }

    fun startFocusForTask(taskTitle: String, durationMinutes: Int? = null) {
        val cleaned = taskTitle.trim().take(120)
        if (cleaned.isNotBlank()) {
            val targetMins = durationMinutes?.coerceIn(5, 180)
            _state.update { s ->
                s.copy(
                    studySchedule = s.studySchedule.copy(
                        linkedTaskTitle = cleaned,
                        focusMinutes = targetMins ?: s.studySchedule.focusMinutes
                    )
                )
            }
            if (!_focusRunning.value) {
                _pomodoroPhase.value = PomodoroPhase.FOCUS
                val mins = targetMins ?: _state.value.studySchedule.focusMinutes.coerceAtLeast(1)
                _focusSecondsLeft.value = mins * 60
            }
            persist()
        }
        _focusHubTab.value = FocusHubTab.POMODORO
        navigateToTab(MainTab.Fokus)
    }

    fun clearLinkedFocusTask() {
        _state.update { s ->
            s.copy(studySchedule = s.studySchedule.copy(linkedTaskTitle = null))
        }
        persist()
    }

    fun setZenFocusMode(enabled: Boolean) {
        _zenFocusMode.value = enabled
    }

    fun setDailyMood(mood: String) {
        val safeMood = mood.takeIf { it in listOf("Segar", "Stabil", "Lelah") } ?: "Stabil"
        val today = CMRDefaults.toDateKey()
        _state.update { s ->
            s.copy(dailyMood = safeMood, dailyMoodDate = today)
        }
        persist()
    }

    fun addWaterGlass() {
        addWaterMl(250)
    }

    fun removeWaterGlass() {
        removeWaterMl(250)
    }

    fun addWaterMl(ml: Int, targetDateKey: String = CMRDefaults.toDateKey()) {
        val amount = ml.coerceIn(50, 2000)
        val today = CMRDefaults.toDateKey()
        var reachedGoal = false
        var newTotal = 0
        var goalMl = 2000
        _state.update { s ->
            goalMl = s.waterGoalMl.coerceIn(1000, 5000)
            val existingForDate = if (targetDateKey == today) {
                if (s.waterDate == today) s.waterMlToday else 0
            } else {
                s.waterLogs.find { it.date == targetDateKey }?.totalMl ?: 0
            }
            newTotal = (existingForDate + amount).coerceAtMost(8000)
            reachedGoal = existingForDate < goalMl && newTotal >= goalMl && targetDateKey == today
            val updatedLogs = upsertWaterLog(s.waterLogs, targetDateKey, newTotal)
            if (targetDateKey == today) {
                s.copy(
                    waterMlToday = newTotal,
                    waterGlassesToday = (newTotal / 250).coerceAtLeast(if (newTotal > 0) 1 else 0),
                    waterDate = today,
                    waterLogs = updatedLogs
                )
            } else {
                s.copy(waterLogs = updatedLogs)
            }
        }
        persist()
        if (reachedGoal) {
            val isEn = _state.value.language == "en"
            showToast(
                if (isEn) "Daily hydration goal reached ($newTotal ml)!"
                else "Target minum air tercapai ($newTotal ml)!"
            )
        }
    }

    fun removeWaterMl(ml: Int, targetDateKey: String = CMRDefaults.toDateKey()) {
        val amount = ml.coerceIn(50, 2000)
        val today = CMRDefaults.toDateKey()
        _state.update { s ->
            val existingForDate = if (targetDateKey == today) {
                if (s.waterDate == today) s.waterMlToday else 0
            } else {
                s.waterLogs.find { it.date == targetDateKey }?.totalMl ?: 0
            }
            val newTotal = (existingForDate - amount).coerceAtLeast(0)
            val updatedLogs = upsertWaterLog(s.waterLogs, targetDateKey, newTotal)
            if (targetDateKey == today) {
                s.copy(
                    waterMlToday = newTotal,
                    waterGlassesToday = newTotal / 250,
                    waterDate = today,
                    waterLogs = updatedLogs
                )
            } else {
                s.copy(waterLogs = updatedLogs)
            }
        }
        persist()
    }

    private fun upsertWaterLog(logs: List<WaterLogRecord>, dateKey: String, totalMl: Int): List<WaterLogRecord> {
        val filtered = logs.filterNot { it.date == dateKey }
        return (filtered + WaterLogRecord(dateKey, totalMl)).sortedBy { it.date }.takeLast(30)
    }

    fun setWaterGoal(goalGlasses: Int) {
        setWaterGoalMl(goalGlasses.coerceIn(4, 16) * 250)
    }

    fun setWaterGoalMl(goalMl: Int) {
        val safeMl = goalMl.coerceIn(1000, 5000)
        val safeGlasses = (safeMl / 250).coerceIn(4, 20)
        _state.update { it.copy(waterGoalMl = safeMl, waterGoalGlasses = safeGlasses) }
        persist()
        val isEn = _state.value.language == "en"
        showToast(
            if (isEn) "Daily water target set to $safeMl ml"
            else "Target minum air diatur ke $safeMl ml"
        )
    }

    fun togglePrayerReminder() {
        val next = !_state.value.prayerReminderEnabled
        _state.update { it.copy(prayerReminderEnabled = next) }
        persist()
        val isEn = _state.value.language == "en"
        showToast(
            if (next) {
                if (isEn) "Daily prayer schedule enabled" else "Jadwal sholat harian aktif"
            } else {
                if (isEn) "Daily prayer schedule hidden" else "Jadwal sholat harian disembunyikan"
            }
        )
    }

    fun setPrayerCity(cityName: String) {
        val city = com.example.util.PrayerTimesCalculator.resolveCity(cityName, _state.value.timezone)
        _state.update {
            it.copy(
                prayerCity = city.name,
                prayerLatitude = city.latitude,
                prayerLongitude = city.longitude,
                prayerUtcOffset = city.utcOffsetHours,
                prayerAutoLocation = false,
                timezone = city.timezoneLabel
            )
        }
        persist()
        val isEn = _state.value.language == "en"
        showToast(
            if (isEn) "Prayer city set to ${city.name} (${city.timezoneLabel})"
            else "Kota jadwal sholat diatur ke ${city.name} (${city.timezoneLabel})"
        )
    }

    fun detectAndApplyUserLocation(silent: Boolean = false) {
        viewModelScope.launch(Dispatchers.IO) {
            val detected = com.example.util.LocationHelper.resolveBestLocationAsync(getApplication())
            _state.update {
                it.copy(
                    prayerCity = detected.cityName,
                    prayerLatitude = detected.latitude,
                    prayerLongitude = detected.longitude,
                    prayerUtcOffset = detected.utcOffsetHours,
                    prayerAutoLocation = true,
                    timezone = detected.timezoneLabel
                )
            }
            persist()
            if (!silent) {
                val isEn = _state.value.language == "en"
                showToast(
                    if (detected.isFromGps) {
                        if (isEn) "Prayer times synced to ${detected.cityName}"
                        else "Jadwal ibadah disesuaikan ke ${detected.cityName}"
                    } else {
                        if (isEn) "Using timezone region: ${detected.cityName}"
                        else "Menggunakan wilayah zona waktu: ${detected.cityName}"
                    }
                )
            }
        }
    }

    fun syncAutoLocaleAndLocationIfNeeded() {
        val current = _state.value
        if (!current.languageManuallySet) {
            val autoLang = com.example.util.LocationHelper.detectDefaultLanguageFromRegion()
            if (autoLang != current.language) {
                _state.update { it.copy(language = autoLang) }
                persist()
            }
        }
        if (current.prayerAutoLocation) {
            detectAndApplyUserLocation(silent = true)
        }
    }

    fun setLanguage(lang: String) {
        val safeLang = if (lang.equals("en", ignoreCase = true)) "en" else "id"
        _state.update { it.copy(language = safeLang, languageManuallySet = true) }
        persist()
        showToast(
            if (safeLang == "en") "Language switched to English"
            else "Bahasa aplikasi diatur ke Bahasa Indonesia"
        )
    }

    fun triggerInstantEventReminder(event: CalendarEventItem) {
        val current = _state.value
        val isEn = current.language == "en"
        val todayKey = CMRDefaults.toDateKey()
        val waterToday = if (current.waterDate == todayKey) current.waterGlassesToday else 0
        val waterGoal = current.waterGoalGlasses.coerceIn(4, 16)

        val wellnessHint = buildString {
            if (waterToday < waterGoal) {
                append(
                    if (isEn) " · Stay hydrated ($waterToday/$waterGoal glasses)"
                    else " · Jangan lupa minum air ($waterToday/$waterGoal gelas)"
                )
            }
            if (current.prayerReminderEnabled) {
                val schedule = com.example.util.PrayerTimesCalculator.calculateForState(current)
                val nextPrayer = com.example.util.PrayerTimesCalculator.getNextPrayer(schedule)
                val prayerLabel = com.example.ui.i18n.CMRLang.prayerName(nextPrayer.name, current.language)
                append(
                    if (isEn) " · Next prayer: $prayerLabel ${nextPrayer.timeHHmm}"
                    else " · Sholat berikutnya: $prayerLabel ${nextPrayer.timeHHmm}"
                )
            }
        }

        val loc = event.location.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""
        val notifTitle = if (isEn) "Agenda Reminder · ${event.title}" else "Pengingat Agenda · ${event.title}"
        val notifMsg = "${event.date} (${event.time}–${event.end})$loc$wellnessHint"

        // Fire real Android system push notification immediately
        ReminderScheduler.showSystemNotification(
            context = getApplication(),
            notificationId = ReminderScheduler.requestCodeFor("event", event.id),
            title = notifTitle,
            message = notifMsg
        )
        // Also ensure timed alarm is scheduled if notifications are enabled
        if (current.notificationsEnabled) {
            ReminderScheduler.scheduleEventReminder(getApplication(), event)
        }

        val nowMs = System.currentTimeMillis()
        val uniqueNotifId = maxOf(nowMs, (current.notifications.maxOfOrNull { it.id } ?: 0L) + 1L)
        val item = NotificationItem(
            id = uniqueNotifId,
            title = notifTitle,
            message = notifMsg,
            timestamp = nowMs,
            isRead = false,
            type = "event",
            targetId = event.id,
            dateKey = event.date
        )
        _state.update { s ->
            val updated = listOf(item) + s.notifications
            s.copy(
                notifications = updated,
                unreadNotifications = updated.count { !it.isRead }
            )
        }
        persist()
        showToast(
            if (isEn) "Push reminder sent for \"${event.title}\""
            else "Notifikasi pengingat dikirim untuk \"${event.title}\""
        )
    }

    fun startFocusFromEvent(event: CalendarEventItem) {
        val current = _state.value
        val isEn = current.language == "en"
        val startMin = com.example.util.RhythmEngine.parseMinutesOfDay(event.time)
        val endMin = com.example.util.RhythmEngine.parseMinutesOfDay(event.end)
        val eventDuration = if (startMin != null && endMin != null && endMin > startMin) {
            (endMin - startMin).coerceIn(15, 60)
        } else {
            current.studySchedule.focusMinutes.coerceIn(15, 60)
        }

        _focusRunning.value = false
        focusJob?.cancel()
        _pomodoroPhase.value = PomodoroPhase.FOCUS
        _state.update { s ->
            s.copy(
                studySchedule = s.studySchedule.copy(
                    subject = event.title,
                    linkedTaskTitle = event.title,
                    focusMinutes = eventDuration
                )
            )
        }
        _focusSecondsLeft.value = eventDuration * 60
        persist()
        _focusHubTab.value = FocusHubTab.POMODORO
        navigateToTab(MainTab.Fokus)
        showToast(
            if (isEn) "Pomodoro ready for \"${event.title}\" (${eventDuration}m). Remember to drink water!"
            else "Pomodoro siap untuk \"${event.title}\" (${eventDuration}m). Jangan lupa minum air!"
        )
    }

    fun updateCoursePinnedNotice(courseId: Long, notice: String) {
        val cleaned = notice.trim().take(200)
        val targetCourse = _state.value.courses.find { it.id == courseId } ?: return
        _state.update { s ->
            s.copy(
                courses = s.courses.map { c ->
                    if (c.id == courseId) c.copy(pinnedNotice = cleaned) else c
                }
            )
        }
        persist()
        val remoteClassId = targetCourse.remoteId
        if (!remoteClassId.isNullOrBlank() && currentFirebaseUser() != null) {
            viewModelScope.launch {
                classRepository.updatePinnedNotice(remoteClassId, cleaned)
            }
        }
        showToast(if (cleaned.isNotBlank()) "Papan info kelas diperbarui" else "Papan info kelas dihapus")
    }

    fun applyAdaptivePomodoroPreset(focusMinutes: Int, breakMinutes: Int) {
        val safeFocus = focusMinutes.coerceIn(5, 180)
        val safeBreak = breakMinutes.coerceIn(0, 60)
        _state.update { s ->
            s.copy(
                studySchedule = s.studySchedule.copy(
                    focusMinutes = safeFocus,
                    breakMinutes = safeBreak
                )
            )
        }
        _focusRunning.value = false
        focusJob?.cancel()
        _pomodoroPhase.value = PomodoroPhase.FOCUS
        _focusSecondsLeft.value = safeFocus * 60
        persist()
        syncPersonalRhythmToCloud()
        showToast("Preset Pomodoro diatur ke ${safeFocus}m fokus / ${safeBreak}m jeda")
    }

    fun openAgentWithPrompt(prompt: String) {
        navigateToSub(SubRoute.AsistenAI)
        if (prompt.isNotBlank() && !_agentGenerating.value) {
            sendAgentPrompt(prompt)
        }
    }

    fun saveQuickCapture(parsed: ParsedQuickCapture) {
        _editingId.value = null
        when (parsed.type) {
            QuickCaptureType.EVENT -> {
                saveEvent(
                    title = parsed.title,
                    date = parsed.dateKey,
                    time = parsed.startTime,
                    end = parsed.endTime,
                    location = "",
                    type = parsed.category
                )
            }
            QuickCaptureType.TASK -> {
                saveTask(
                    title = parsed.title,
                    description = "",
                    label = parsed.category,
                    time = parsed.startTime,
                    priority = parsed.priority,
                    date = parsed.dateKey
                )
            }
        }
    }

    fun navigateToSub(route: SubRoute) {
        when (route) {
            SubRoute.Tugas -> {
                _focusHubTab.value = FocusHubTab.TUGAS
                navigateToTab(MainTab.Fokus)
                return
            }
            SubRoute.JamBelajar -> {
                _focusHubTab.value = FocusHubTab.POMODORO
                navigateToTab(MainTab.Fokus)
                return
            }
            else -> Unit
        }
        val current = _currentDestination.value
        val target = ScreenDestination.Sub(route)
        if (current != target) {
            if (navHistory.size >= 10) {
                navHistory.removeFirst()
            }
            navHistory.addLast(current)
            _currentDestination.value = target
        }
    }

    fun navigateBack() {
        when (val current = _currentDestination.value) {
            is ScreenDestination.Sub -> {
                _currentDestination.value = if (navHistory.isNotEmpty()) {
                    navHistory.removeLast()
                } else {
                    ScreenDestination.Tab(MainTab.Lainnya)
                }
            }
            is ScreenDestination.Tab -> {
                if (_selectedCourseId.value != null) {
                    _selectedCourseId.value = null
                } else if (current.tab != MainTab.Beranda) {
                    _currentDestination.value = ScreenDestination.Tab(MainTab.Beranda)
                }
            }
        }
    }

    fun openSheet(type: SheetType, id: Long? = null) {
        if (type == SheetType.Notifications) {
            syncNotificationsFromStorageAndDue()
        }
        if (type != SheetType.Event || id != null) {
            _eventDraftPrefill.value = null
        }
        _editingId.value = id
        _activeSheet.value = type
    }

    fun openEventSheetWithPrefill(
        dateKey: String,
        startTime: String? = null,
        endTime: String? = null
    ) {
        _eventDraftPrefill.value = EventDraftPrefill(
            dateKey = dateKey,
            startTime = startTime,
            endTime = endTime
        )
        _editingId.value = null
        _activeSheet.value = SheetType.Event
    }

    fun closeSheet() {
        _activeSheet.value = null
        _editingId.value = null
        _eventDraftPrefill.value = null
    }

    fun setSelectedCourse(courseId: Long?) {
        _selectedCourseId.value = courseId
    }

    fun setCalendarDate(date: Date) {
        _calendarDate.value = date
    }

    fun changeMonth(amount: Int) {
        val cal = Calendar.getInstance()
        cal.time = _calendarDate.value
        cal.add(Calendar.MONTH, amount)
        cal.set(Calendar.DAY_OF_MONTH, 1)
        _calendarDate.value = cal.time
    }

    fun setCalendarView(view: String) {
        _calendarView.value = view
    }

    fun setNoteSearch(query: String) {
        _noteSearch.value = query
    }

    fun setNoteFilter(filter: String) {
        _noteFilter.value = filter
    }

    // Music Player controls
    private fun requestAudioFocus(): Boolean {
        val am = getApplication<Application>().getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return true
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(attrs)
                    .setOnAudioFocusChangeListener(audioFocusChangeListener)
                    .build()
                audioFocusRequest = req
                am.requestAudioFocus(req) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    audioFocusChangeListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN
                ) == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            }
        } catch (_: Exception) {
            true
        }
    }

    private fun abandonAudioFocus() {
        val am = getApplication<Application>().getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { am.abandonAudioFocusRequest(it) }
                audioFocusRequest = null
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(audioFocusChangeListener)
            }
        } catch (_: Exception) {}
    }

    private fun playLocalMedia(uriString: String) {
        try {
            val wasPrepared = isMediaPrepared
            isMediaPrepared = false
            if (wasPrepared) {
                runCatching { mediaPlayer?.stop() }
            }
            mediaPlayer?.reset()
            if (mediaPlayer == null) {
                mediaPlayer = MediaPlayer()
            }
            requestAudioFocus()
            val isHttpStream = uriString.startsWith("http://", ignoreCase = true) ||
                uriString.startsWith("https://", ignoreCase = true)
            mediaPlayer?.apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                if (isHttpStream) {
                    setDataSource(uriString)
                } else {
                    setDataSource(getApplication(), uriString.toUri())
                }
                setOnPreparedListener { mp ->
                    isMediaPrepared = true
                    val realDurSec = (mp.duration / 1000).takeIf { it in 10..21600 }
                    if (realDurSec != null) {
                        _state.update { cur ->
                            val idx = cur.music.trackIndex
                            val updated = cur.tracks.mapIndexed { i, t ->
                                if (i == idx && t.uriString == uriString) t.copy(duration = realDurSec) else t
                            }
                            cur.copy(tracks = updated)
                        }
                    }
                    if (_state.value.music.isPlaying) {
                        mp.start()
                    }
                }
                setOnCompletionListener {
                    val m = _state.value.music
                    if (m.repeat) {
                        seekTo(0)
                        start()
                    } else {
                        nextTrack(1)
                    }
                }
                setOnErrorListener { _, _, _ ->
                    isMediaPrepared = false
                    _state.update { it.copy(music = it.music.copy(isPlaying = false)) }
                    showToast("Gagal memutar berkas audio")
                    true
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            isMediaPrepared = false
            _state.update { it.copy(music = it.music.copy(isPlaying = false)) }
            android.util.Log.w("CMRViewModel", "Tidak dapat memutar audio lokal", e)
            showToast("Tidak dapat memutar audio: ${e.localizedMessage ?: "Format tidak didukung"}")
        }
    }

    private fun stopLocalMedia() {
        val wasPrepared = isMediaPrepared
        isMediaPrepared = false
        if (wasPrepared) {
            runCatching { mediaPlayer?.stop() }
        }
        runCatching { mediaPlayer?.reset() }
        abandonAudioFocus()
    }

    private fun stopMusicTicker() {
        musicJob?.cancel()
        musicJob = null
    }

    private fun startMusicTicker() {
        musicJob?.cancel()
        musicJob = viewModelScope.launch {
            while (isActive && _state.value.music.isPlaying) {
                delay(1000)
                val m = _state.value.music
                if (!m.isPlaying) break
                val tracks = _state.value.tracks
                if (tracks.isEmpty()) {
                    _state.update { it.copy(music = it.music.copy(isPlaying = false, isStarted = false)) }
                    break
                }
                val currentTrack = tracks.getOrNull(m.trackIndex) ?: tracks[0]
                if (currentTrack.uriString != null && mediaPlayer != null) {
                    try {
                        if (mediaPlayer?.isPlaying == true) {
                            val currentSec = (mediaPlayer?.currentPosition ?: 0) / 1000
                            _state.update { it.copy(music = it.music.copy(seekSeconds = currentSec)) }
                        }
                    } catch (_: Exception) {}
                } else {
                    if (m.seekSeconds >= currentTrack.duration) {
                        if (m.repeat) {
                            _state.update { it.copy(music = it.music.copy(seekSeconds = 0)) }
                        } else {
                            nextTrack(1)
                        }
                    } else {
                        _state.update { it.copy(music = it.music.copy(seekSeconds = it.music.seekSeconds + 1)) }
                    }
                }
            }
            musicJob = null
        }
    }

    fun playTrack(index: Int) {
        val tracks = _state.value.tracks
        if (tracks.isEmpty()) return
        val validIndex = index.coerceIn(0, tracks.lastIndex)
        val track = tracks[validIndex]

        _state.update {
            it.copy(
                music = it.music.copy(
                    trackIndex = validIndex,
                    isPlaying = true,
                    isStarted = true,
                    seekSeconds = 0
                )
            )
        }

        if (track.uriString != null) {
            playLocalMedia(track.uriString)
        } else {
            stopLocalMedia()
        }
        startMusicTicker()
    }

    fun togglePlayPause() {
        val tracks = _state.value.tracks
        if (tracks.isEmpty()) return
        val currentTrack = tracks.getOrNull(_state.value.music.trackIndex) ?: tracks[0]
        val willPlay = !_state.value.music.isPlaying

        if (currentTrack.uriString != null) {
            if (willPlay) {
                if (mediaPlayer == null || !isMediaPrepared) {
                    _state.update { it.copy(music = it.music.copy(isPlaying = true, isStarted = true)) }
                    playLocalMedia(currentTrack.uriString)
                    startMusicTicker()
                    return
                } else {
                    try {
                        requestAudioFocus()
                        mediaPlayer?.start()
                    } catch (_: Exception) {
                        _state.update { it.copy(music = it.music.copy(isPlaying = true, isStarted = true)) }
                        playLocalMedia(currentTrack.uriString)
                        startMusicTicker()
                        return
                    }
                }
            } else {
                try {
                    mediaPlayer?.pause()
                } catch (_: Exception) {}
            }
        }

        _state.update {
            it.copy(
                music = it.music.copy(
                    isPlaying = willPlay,
                    isStarted = true
                )
            )
        }
        if (willPlay) {
            startMusicTicker()
        } else {
            stopMusicTicker()
        }
    }

    fun nextTrack(direction: Int = 1) {
        val tracks = _state.value.tracks
        if (tracks.isEmpty()) return
        val tracksCount = tracks.size
        val m = _state.value.music
        val nextIndex = if (m.shuffle && tracksCount > 1) {
            val candidates = (0 until tracksCount).filter { it != m.trackIndex }
            candidates.random()
        } else {
            (m.trackIndex + direction + tracksCount) % tracksCount
        }
        playTrack(nextIndex)
    }

    fun setMusicSeek(seek: Int) {
        val tracks = _state.value.tracks
        val currentTrack = tracks.getOrNull(_state.value.music.trackIndex)
        val maxDuration = (currentTrack?.duration ?: seek).coerceAtLeast(0)
        val safeSeek = seek.coerceIn(0, maxDuration)
        if (currentTrack?.uriString != null && mediaPlayer != null && isMediaPrepared) {
            try {
                mediaPlayer?.seekTo(safeSeek * 1000)
            } catch (_: Exception) {}
        }
        _state.update { it.copy(music = it.music.copy(seekSeconds = safeSeek)) }
    }

    fun toggleShuffle() {
        _state.update { it.copy(music = it.music.copy(shuffle = !it.music.shuffle)) }
    }

    fun toggleRepeat() {
        _state.update { it.copy(music = it.music.copy(repeat = !it.music.repeat)) }
    }

    fun playOnlineStreamTrack(
        title: String,
        artist: String,
        streamUrl: String,
        color: String = "lilac",
        durationSec: Int = 3600
    ) {
        val cleanUrl = streamUrl.trim()
        if (cleanUrl.isBlank()) return
        val existingIdx = _state.value.tracks.indexOfFirst { it.uriString == cleanUrl }
        if (existingIdx >= 0) {
            playTrack(existingIdx)
            return
        }
        val newTrack = TrackItem(
            id = System.currentTimeMillis(),
            title = title.trim().ifBlank { "Online Focus Stream" },
            artist = artist.trim().ifBlank { "Online Radio" },
            color = color,
            duration = durationSec.coerceAtLeast(60),
            uriString = cleanUrl,
            isLocal = false
        )
        var targetIdx = 0
        _state.update { s ->
            val updated = s.tracks + newTrack
            targetIdx = updated.lastIndex
            s.copy(tracks = updated)
        }
        persist()
        playTrack(targetIdx)
        showToast("Memutar stream: ${newTrack.title}")
    }

    fun removeTrackAt(index: Int) {
        val currentTracks = _state.value.tracks
        if (index !in currentTracks.indices) return
        val wasPlayingThis = _state.value.music.trackIndex == index
        if (wasPlayingThis) {
            stopMusicTicker()
            stopLocalMedia()
        }
        _state.update { s ->
            val updated = s.tracks.filterIndexed { i, _ -> i != index }
            val nextIdx = when {
                updated.isEmpty() -> 0
                s.music.trackIndex > index -> s.music.trackIndex - 1
                s.music.trackIndex >= updated.size -> updated.lastIndex
                else -> s.music.trackIndex
            }
            s.copy(
                tracks = updated,
                music = s.music.copy(
                    trackIndex = nextIdx,
                    isPlaying = if (wasPlayingThis || updated.isEmpty()) false else s.music.isPlaying,
                    isStarted = if (updated.isEmpty()) false else s.music.isStarted,
                    seekSeconds = if (wasPlayingThis) 0 else s.music.seekSeconds
                )
            )
        }
        persist()
    }

    fun dismissPlayer() {
        stopMusicTicker()
        stopLocalMedia()
        _state.update { it.copy(music = it.music.copy(isPlaying = false, isStarted = false, seekSeconds = 0)) }
    }

    fun scanFolderForMusic(treeUri: Uri) {
        viewModelScope.launch {
            try {
                val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                getApplication<Application>().contentResolver.takePersistableUriPermission(treeUri, flags)
            } catch (_: Exception) {}

            showToast("Sedang memindai folder...")
            val scanned = withContext(Dispatchers.IO) {
                MusicScanner.scanFolder(getApplication(), treeUri)
            }

            if (scanned.isEmpty()) {
                showToast("Tidak ditemukan file audio di folder ini")
            } else {
                val currentUris = _state.value.tracks.mapNotNull { it.uriString }.toSet()
                val baseTrackId = maxOf(
                    System.currentTimeMillis(),
                    (_state.value.tracks.maxOfOrNull { it.id } ?: 0L) + 1L
                )
                val newTracks = scanned
                    .filter { it.uriString !in currentUris }
                    .mapIndexed { idx, track -> track.copy(id = baseTrackId + idx) }
                if (newTracks.isEmpty()) {
                    showToast("Semua lagu dalam folder sudah ada di playlist")
                } else {
                    _state.update { it.copy(tracks = it.tracks + newTracks) }
                    persist()
                    showToast("Berhasil menambahkan ${newTracks.size} lagu baru")
                }
            }
        }
    }

    fun addAudioFiles(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            for (uri in uris) {
                try {
                    val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION
                    getApplication<Application>().contentResolver.takePersistableUriPermission(uri, flags)
                } catch (_: Exception) {}
            }

            val scanned = withContext(Dispatchers.IO) {
                MusicScanner.scanMultipleFiles(getApplication(), uris)
            }

            if (scanned.isNotEmpty()) {
                val currentUris = _state.value.tracks.mapNotNull { it.uriString }.toSet()
                val baseTrackId = maxOf(
                    System.currentTimeMillis(),
                    (_state.value.tracks.maxOfOrNull { it.id } ?: 0L) + 1L
                )
                val newTracks = scanned
                    .filter { it.uriString !in currentUris }
                    .mapIndexed { idx, track -> track.copy(id = baseTrackId + idx) }
                if (newTracks.isEmpty()) {
                    showToast("Lagu yang dipilih sudah ada di playlist")
                } else {
                    _state.update { it.copy(tracks = it.tracks + newTracks) }
                    persist()
                    showToast("Berhasil menambahkan ${newTracks.size} lagu")
                }
            }
        }
    }

    fun removeTrack(trackId: Long) {
        val currentTracks = _state.value.tracks
        val removedIndex = currentTracks.indexOfFirst { it.id == trackId }
        if (removedIndex < 0) return
        val trackToRemove = currentTracks[removedIndex]
        val currentTrackIndex = _state.value.music.trackIndex
        val isCurrentPlaying = removedIndex == currentTrackIndex

        if (isCurrentPlaying) {
            stopMusicTicker()
            stopLocalMedia()
        }

        val updated = currentTracks.filter { it.id != trackId }
        val newIndex = when {
            updated.isEmpty() -> 0
            removedIndex < currentTrackIndex -> (currentTrackIndex - 1).coerceIn(0, updated.lastIndex)
            else -> currentTrackIndex.coerceAtMost(updated.lastIndex)
        }

        _state.update {
            it.copy(
                tracks = updated,
                music = it.music.copy(
                    trackIndex = newIndex,
                    isPlaying = if (isCurrentPlaying || updated.isEmpty()) false else it.music.isPlaying,
                    isStarted = if (updated.isEmpty()) false else it.music.isStarted,
                    seekSeconds = if (isCurrentPlaying || updated.isEmpty()) 0 else it.music.seekSeconds
                )
            )
        }
        persist()
        showToast("\"${trackToRemove.title}\" dihapus dari playlist")
    }

    fun clearPlaylist() {
        stopMusicTicker()
        stopLocalMedia()
        _state.update {
            it.copy(
                tracks = emptyList(),
                music = MusicPlayerState(trackIndex = 0, isPlaying = false, isStarted = false, seekSeconds = 0)
            )
        }
        persist()
        showToast("Daftar lagu telah dikosongkan")
    }

    // Focus Timer controls
    fun switchPomodoroPhase(phase: PomodoroPhase) {
        _focusRunning.value = false
        focusJob?.cancel()
        _pomodoroPhase.value = phase
        val minutes = when (phase) {
            PomodoroPhase.FOCUS -> _state.value.studySchedule.focusMinutes.coerceAtLeast(1)
            PomodoroPhase.BREAK -> _state.value.studySchedule.breakMinutes.coerceAtLeast(1)
        }
        _focusSecondsLeft.value = minutes * 60
    }

    fun enableStandardPomodoroMode() {
        _focusRunning.value = false
        focusJob?.cancel()
        _state.update { s ->
            s.copy(
                studySchedule = s.studySchedule.copy(
                    focusMinutes = 25,
                    breakMinutes = 5
                )
            )
        }
        _pomodoroPhase.value = PomodoroPhase.FOCUS
        _focusSecondsLeft.value = 25 * 60
        persist()
        syncPersonalRhythmToCloud()
    }

    fun enableFreeTimerZeroMode() {
        _focusRunning.value = false
        focusJob?.cancel()
        _state.update { s ->
            s.copy(
                studySchedule = s.studySchedule.copy(
                    breakMinutes = 0
                )
            )
        }
        _pomodoroPhase.value = PomodoroPhase.FOCUS
        _focusSecondsLeft.value = 0
        persist()
        syncPersonalRhythmToCloud()
    }

    fun setFreeTimerDuration(hours: Int, minutes: Int) {
        val totalMinutes = (hours.coerceIn(0, 12) * 60 + minutes.coerceIn(0, 59)).coerceIn(0, 720)
        _focusRunning.value = false
        focusJob?.cancel()
        _state.update { s ->
            s.copy(
                studySchedule = s.studySchedule.copy(
                    focusMinutes = totalMinutes.coerceAtLeast(1),
                    breakMinutes = 0
                )
            )
        }
        _pomodoroPhase.value = PomodoroPhase.FOCUS
        _focusSecondsLeft.value = totalMinutes * 60
        persist()
        syncPersonalRhythmToCloud()
    }

    fun toggleFocusRunning() {
        if (!_focusRunning.value && _focusSecondsLeft.value <= 0) {
            showToast("Ketuk 00:00 untuk mengatur jam & menit belajar")
            return
        }
        val willRun = !_focusRunning.value
        _focusRunning.value = willRun
        if (willRun) {
            startFocusTicker()
        } else {
            focusJob?.cancel()
        }
    }

    private fun startFocusTicker() {
        focusJob?.cancel()
        focusJob = viewModelScope.launch {
            while (isActive && _focusRunning.value) {
                delay(1000)
                if (_focusSecondsLeft.value <= 1) {
                    _focusRunning.value = false
                    finishFocusSession(completedNaturally = true)
                    break
                } else {
                    _focusSecondsLeft.value -= 1
                }
            }
        }
    }

    fun finishFocusSession(completedNaturally: Boolean = false) {
        _focusRunning.value = false
        focusJob?.cancel()
        val cfg = _state.value.studySchedule
        val focusMins = cfg.focusMinutes.coerceAtLeast(1)
        val breakMins = cfg.breakMinutes.coerceAtLeast(0)

        if (_pomodoroPhase.value == PomodoroPhase.BREAK) {
            _pomodoroPhase.value = PomodoroPhase.FOCUS
            _focusSecondsLeft.value = focusMins * 60
            showToast("Waktu istirahat selesai! Siap fokus lagi.")
            return
        }

        val totalSec = focusMins * 60
        val elapsedSec = (totalSec - _focusSecondsLeft.value).coerceIn(0, totalSec)
        val recordedMinutes = when {
            completedNaturally -> focusMins
            elapsedSec >= 60 -> ((elapsedSec + 30) / 60).coerceIn(1, focusMins)
            elapsedSec >= 15 -> 1
            else -> 0
        }

        if (recordedMinutes <= 0) {
            _focusSecondsLeft.value = focusMins * 60
            showToast("Mulai fokus minimal 15 detik agar sesi tercatat")
            return
        }

        val today = CMRDefaults.toDateKey()
        val subject = cfg.linkedTaskTitle?.takeIf { it.isNotBlank() } ?: cfg.subject
        _lastCompletedFocusMinutes.value = recordedMinutes
            _state.update {
                it.copy(
                    studySessions = it.studySessions + StudySessionRecord(
                        id = System.currentTimeMillis(),
                        date = today,
                        minutes = recordedMinutes,
                        subject = subject
                    )
                )
            }
            syncPersonalRhythmToCloud()
        if (breakMins > 0) {
            _pomodoroPhase.value = PomodoroPhase.BREAK
            _focusSecondsLeft.value = breakMins * 60
        } else {
            _pomodoroPhase.value = PomodoroPhase.FOCUS
            _focusSecondsLeft.value = focusMins * 60
        }
        persist()
        openSheet(SheetType.StudySummary)
        showToast("Sesi fokus selesai ($recordedMinutes menit)! Jangan lupa minum air bareng Capi")
    }

    // CRUD Tasks
    fun toggleTask(id: Long) {
        var toggledTask: TaskItem? = null
        _state.update { s ->
            s.copy(tasks = s.tasks.map {
                if (it.id == id) {
                    val updated = it.copy(done = !it.done)
                    toggledTask = updated
                    updated
                } else it
            })
        }
        persist()
        toggledTask?.let { t ->
            if (t.done || !_state.value.notificationsEnabled) {
                ReminderScheduler.cancelTaskReminder(getApplication(), t.id)
            } else {
                ReminderScheduler.scheduleTaskReminder(getApplication(), t)
            }
            currentFirebaseUser()?.let { user ->
                viewModelScope.launch {
                    userRepository.savePersonalTask(user.uid, t)
                }
            }
        }
    }

    fun saveTask(
        title: String,
        description: String,
        date: String,
        time: String,
        priority: String,
        label: String,
        imageUri: String? = null,
        reminderMinutesBefore: Int? = 0,
        subtasks: List<TaskSubtaskItem> = emptyList(),
        estimatedMinutes: Int = 25,
        submissionUrl: String? = null,
        repeatRule: String = "NONE"
    ) {
        val cleanUrl = submissionUrl?.trim()?.takeIf { it.isNotBlank() }?.let { u ->
            if (!u.startsWith("http://", true) && !u.startsWith("https://", true)) "https://$u" else u
        }
        val cleanMins = estimatedMinutes.coerceIn(5, 240)
        val id = _editingId.value
        val savedTask: TaskItem
        if (id != null) {
            var updatedItem: TaskItem? = null
            _state.update { s ->
                s.copy(tasks = s.tasks.map {
                    if (it.id == id) {
                        val next = it.copy(
                            title = title,
                            description = description,
                            date = date,
                            time = time,
                            priority = priority,
                            label = label,
                            imageUri = imageUri,
                            reminderMinutesBefore = reminderMinutesBefore,
                            subtasks = subtasks,
                            estimatedMinutes = cleanMins,
                            submissionUrl = cleanUrl,
                            repeatRule = repeatRule
                        )
                        updatedItem = next
                        next
                    } else it
                })
            }
            savedTask = updatedItem ?: TaskItem(
                id = id,
                title = title,
                description = description,
                label = label.ifBlank { "Pribadi" },
                time = time,
                done = false,
                priority = priority,
                date = date,
                imageUri = imageUri,
                reminderMinutesBefore = reminderMinutesBefore,
                subtasks = subtasks,
                estimatedMinutes = cleanMins,
                submissionUrl = cleanUrl,
                repeatRule = repeatRule
            )
            showToast(
                if (reminderMinutesBefore != null && _state.value.notificationsEnabled) "Tugas & pengingat diperbarui"
                else "Tugas diperbarui"
            )
        } else {
            val newTask = TaskItem(
                id = System.currentTimeMillis(),
                title = title,
                description = description,
                date = date,
                time = time,
                priority = priority,
                label = label.ifBlank { "Pribadi" },
                done = false,
                imageUri = imageUri,
                reminderMinutesBefore = reminderMinutesBefore,
                subtasks = subtasks,
                estimatedMinutes = cleanMins,
                submissionUrl = cleanUrl,
                repeatRule = repeatRule
            )
            savedTask = newTask
            _state.update { it.copy(tasks = it.tasks + newTask) }
            showToast(
                if (reminderMinutesBefore != null && _state.value.notificationsEnabled) "Tugas & pengingat dijadwalkan"
                else "Tugas ditambahkan"
            )
        }
        persist()
        currentFirebaseUser()?.let { user ->
            viewModelScope.launch {
                userRepository.savePersonalTask(user.uid, savedTask)
            }
        }
        if (_state.value.notificationsEnabled) {
            ReminderScheduler.scheduleTaskReminder(getApplication(), savedTask)
            syncDueReminders()
        } else {
            ReminderScheduler.cancelTaskReminder(getApplication(), savedTask.id)
        }
        closeSheet()
    }

    fun deleteTask(id: Long) {
        val previous = _state.value.tasks
        val removedTask = previous.find { it.id == id }
        _state.update { s -> s.copy(tasks = s.tasks.filter { it.id != id }) }
        ReminderScheduler.cancelTaskReminder(getApplication(), id)
        persist()
        currentFirebaseUser()?.let { user ->
            viewModelScope.launch {
                userRepository.deletePersonalTask(user.uid, id)
            }
        }
        closeSheet()
        showToast("Tugas dihapus") {
            _state.update { it.copy(tasks = previous) }
            if (_state.value.notificationsEnabled) {
                removedTask?.let { ReminderScheduler.scheduleTaskReminder(getApplication(), it) }
            }
            persist()
            if (removedTask != null) {
                currentFirebaseUser()?.let { user ->
                    viewModelScope.launch {
                        userRepository.savePersonalTask(user.uid, removedTask)
                    }
                }
            }
        }
    }

    // CRUD Notes
    fun saveNote(
        title: String,
        body: String,
        label: String,
        color: String,
        pinned: Boolean,
        courseId: Long?,
        images: List<String> = emptyList(),
        videos: List<String> = emptyList(),
        audios: List<String> = emptyList(),
        links: List<String> = emptyList(),
        noteDate: String? = null,
        noteTime: String? = null,
        reminderEnabled: Boolean = false
    ) {
        val id = _editingId.value
        val effectiveDate = noteDate?.trim()?.takeIf { it.isNotBlank() } ?: CMRDefaults.toDateKey()
        val normalizedTime = noteTime?.trim()?.takeIf { it.isNotBlank() }
        val effectiveReminder = reminderEnabled && normalizedTime != null
        val currentUser = currentFirebaseUser()
        val targetCourse = courseId?.let { cId -> _state.value.courses.find { it.id == cId } }
        val targetRemoteClassId = targetCourse?.remoteId

        if (id != null) {
            val existing = _state.value.notes.find { it.id == id }
            val updatedNote = existing?.copy(
                title = title,
                body = body,
                label = label,
                color = color,
                pinned = pinned,
                courseId = courseId,
                updatedAt = effectiveDate,
                noteTime = normalizedTime,
                reminderEnabled = effectiveReminder,
                images = images,
                videos = videos,
                audios = audios,
                links = links,
                remoteClassId = targetRemoteClassId
            )
            _state.update { s ->
                s.copy(notes = s.notes.map {
                    if (it.id == id && updatedNote != null) updatedNote else it
                })
            }
            persist()
            if (updatedNote != null && _state.value.notificationsEnabled && updatedNote.reminderEnabled) {
                ReminderScheduler.scheduleNoteReminder(getApplication(), updatedNote)
                syncDueReminders()
            } else {
                ReminderScheduler.cancelNoteReminder(getApplication(), id)
            }
            closeSheet()
            showToast("Catatan disimpan")

            if (existing != null && currentUser != null) {
                val oldRemoteClassId = existing.remoteClassId
                val existingRemoteId = existing.remoteId
                viewModelScope.launch {
                    when {
                        // Still in same remote class -> update remote note
                        existingRemoteId != null && oldRemoteClassId != null && oldRemoteClassId == targetRemoteClassId -> {
                            classRepository.updateClassNote(
                                classId = oldRemoteClassId,
                                itemId = existingRemoteId,
                                title = title,
                                body = body,
                                label = label,
                                color = color,
                                pinned = pinned,
                                links = links,
                                updatedAtDate = effectiveDate
                            ).onFailure { err ->
                                showToast("Gagal menyinkronkan catatan kelas: ${friendlyClassError(err)}")
                            }
                        }
                        // Moved out of a remote class (or into another remote class)
                        else -> {
                            if (existingRemoteId != null && oldRemoteClassId != null) {
                                classRepository.deleteClassNote(oldRemoteClassId, existingRemoteId)
                            }
                            if (targetRemoteClassId != null) {
                                classRepository.createClassNote(
                                    classId = targetRemoteClassId,
                                    uid = currentUser.uid,
                                    sharedBy = _state.value.userName,
                                    localId = existing.id,
                                    title = title,
                                    body = body,
                                    label = label,
                                    color = color,
                                    pinned = pinned,
                                    links = links,
                                    dateStr = effectiveDate
                                ).onSuccess { newRemoteId ->
                                    _state.update { s ->
                                        s.copy(notes = s.notes.map { n ->
                                            if (n.id == existing.id) {
                                                n.copy(
                                                    remoteId = newRemoteId,
                                                    remoteClassId = targetRemoteClassId,
                                                    sharedBy = _state.value.userName,
                                                    createdByUid = currentUser.uid
                                                )
                                            } else n
                                        })
                                    }
                                    persist()
                                }.onFailure { err ->
                                    showToast("Catatan disimpan lokal, gagal unggah ke kelas: ${friendlyClassError(err)}")
                                }
                            } else if (updatedNote != null) {
                                userRepository.savePersonalNote(currentUser.uid, updatedNote)
                            }
                        }
                    }
                }
            }
        } else {
            val newId = maxOf(
                System.currentTimeMillis(),
                (_state.value.notes.maxOfOrNull { it.id } ?: 0L) + 1L
            )
            val newNote = NoteItem(
                id = newId,
                title = title,
                body = body,
                label = label,
                color = color,
                pinned = pinned,
                courseId = courseId,
                createdAt = effectiveDate,
                updatedAt = effectiveDate,
                noteTime = normalizedTime,
                reminderEnabled = effectiveReminder,
                images = images,
                videos = videos,
                audios = audios,
                links = links,
                remoteClassId = targetRemoteClassId,
                sharedBy = if (targetRemoteClassId != null) _state.value.userName else null,
                createdByUid = if (targetRemoteClassId != null) currentUser?.uid else null
            )
            _state.update { it.copy(notes = listOf(newNote) + it.notes) }
            persist()
            if (_state.value.notificationsEnabled && newNote.reminderEnabled) {
                ReminderScheduler.scheduleNoteReminder(getApplication(), newNote)
                syncDueReminders()
            }
            closeSheet()
            showToast("Catatan disimpan")

            if (targetRemoteClassId != null && currentUser != null) {
                viewModelScope.launch {
                    classRepository.createClassNote(
                        classId = targetRemoteClassId,
                        uid = currentUser.uid,
                        sharedBy = _state.value.userName,
                        localId = newId,
                        title = title,
                        body = body,
                        label = label,
                        color = color,
                        pinned = pinned,
                        links = links,
                        dateStr = effectiveDate
                    ).onSuccess { remoteItemId ->
                        _state.update { s ->
                            s.copy(notes = s.notes.map { n ->
                                if (n.id == newId) n.copy(remoteId = remoteItemId) else n
                            })
                        }
                        persist()
                    }.onFailure { err ->
                        showToast("Gagal membagikan catatan ke kelas: ${friendlyClassError(err)}")
                    }
                }
            } else if (targetRemoteClassId == null && currentUser != null) {
                viewModelScope.launch {
                    userRepository.savePersonalNote(currentUser.uid, newNote)
                }
            }
        }
    }

    fun convertNoteToTask(note: NoteItem) {
        val newTask = TaskItem(
            id = maxOf(System.currentTimeMillis(), (_state.value.tasks.maxOfOrNull { it.id } ?: 0L) + 1L),
            title = note.title.ifBlank { "Tugas dari catatan" },
            description = note.body,
            label = note.label,
            time = note.noteTime ?: "17:00",
            done = false,
            priority = "Sedang",
            date = CMRDefaults.toDateKey(),
            createdFromNoteId = note.id,
            imageUri = note.images.firstOrNull(),
            reminderMinutesBefore = if (note.reminderEnabled) 0 else null
        )
        _state.update { it.copy(tasks = it.tasks + newTask) }
        persist()
        currentFirebaseUser()?.let { user ->
            viewModelScope.launch {
                userRepository.savePersonalTask(user.uid, newTask)
            }
        }
        if (_state.value.notificationsEnabled && newTask.reminderMinutesBefore != null) {
            ReminderScheduler.scheduleTaskReminder(getApplication(), newTask)
        }
        closeSheet()
        navigateToSub(SubRoute.Tugas)
        showToast("Catatan dijadikan tugas")
    }

    fun deleteNote(id: Long) {
        val previous = _state.value.notes
        val target = previous.find { it.id == id }
        _state.update { s -> s.copy(notes = s.notes.filter { it.id != id }) }
        ReminderScheduler.cancelNoteReminder(getApplication(), id)
        persist()
        closeSheet()

        val remoteClassId = target?.remoteClassId
        val remoteId = target?.remoteId
        if (remoteClassId != null && remoteId != null && currentFirebaseUser() != null) {
            showToast("Catatan kelas dihapus")
            viewModelScope.launch {
                classRepository.deleteClassNote(remoteClassId, remoteId).onFailure { err ->
                    showToast("Gagal menghapus catatan dari kelas: ${friendlyClassError(err)}")
                }
            }
        } else {
            val signedInUid = currentFirebaseUser()?.uid
            if (signedInUid != null && target != null) {
                viewModelScope.launch {
                    userRepository.deletePersonalNote(signedInUid, target.id)
                }
            }
            showToast("Catatan dihapus") {
                _state.update { it.copy(notes = previous) }
                if (_state.value.notificationsEnabled && target != null && target.reminderEnabled) {
                    ReminderScheduler.scheduleNoteReminder(getApplication(), target)
                }
                persist()
                if (signedInUid != null && target != null) {
                    viewModelScope.launch {
                        userRepository.savePersonalNote(signedInUid, target)
                    }
                }
            }
        }
    }

    // CRUD Events
    fun saveEvent(
        title: String,
        date: String,
        time: String,
        end: String,
        location: String,
        type: String,
        isOnline: Boolean = false,
        mapsUrl: String? = null,
        onlineMeetingUrl: String? = null,
        imageUri: String? = null,
        reminderMinutesBefore: Int? = 0,
        repeatInterval: Int = 0,
        repeatUnit: String = "NONE",
        editScope: EventEditScope = EventEditScope.SINGLE
    ) {
        val safeUnit = if (repeatInterval <= 0) "NONE" else repeatUnit.uppercase(Locale.US)
        val safeInterval = if (safeUnit == "NONE") 0 else repeatInterval.coerceIn(1, 99)
        val id = _editingId.value
        val currentEvents = _state.value.events
        val existing = if (id != null) currentEvents.find { it.id == id } else null

        if (id != null && existing != null) {
            val groupId = existing.recurrenceGroupId
            if (editScope == EventEditScope.ALL && groupId != null) {
                val ruleOrStartChanged = existing.repeatUnit != safeUnit ||
                    existing.repeatInterval != safeInterval ||
                    existing.date != date

                if (!ruleOrStartChanged && safeUnit != "NONE") {
                    _state.update { s ->
                        s.copy(
                            events = s.events.map {
                                if (it.recurrenceGroupId == groupId) {
                                    it.copy(
                                        title = title,
                                        time = time,
                                        end = end,
                                        location = location,
                                        type = type,
                                        isOnline = isOnline,
                                        mapsUrl = mapsUrl,
                                        onlineMeetingUrl = onlineMeetingUrl,
                                        imageUri = imageUri,
                                        reminderMinutesBefore = reminderMinutesBefore
                                    )
                                } else it
                            }
                        )
                    }
                    showToast("Semua acara dalam rangkaian diperbarui")
                } else {
                    val removedIds = currentEvents.filter { it.recurrenceGroupId == groupId }.map { it.id }
                    removedIds.forEach { ReminderScheduler.cancelEventReminder(getApplication(), it) }
                    val remaining = currentEvents.filter { it.recurrenceGroupId != groupId }

                    val rebuiltEvents = if (safeUnit == "NONE") {
                        listOf(
                            existing.copy(
                                title = title,
                                date = date,
                                time = time,
                                end = end,
                                location = location,
                                type = type,
                                isOnline = isOnline,
                                mapsUrl = mapsUrl,
                                onlineMeetingUrl = onlineMeetingUrl,
                                imageUri = imageUri,
                                reminderMinutesBefore = reminderMinutesBefore,
                                repeatInterval = 0,
                                repeatUnit = "NONE",
                                recurrenceGroupId = null
                            )
                        )
                    } else {
                        val baseId = maxOf(
                            System.currentTimeMillis(),
                            (remaining.maxOfOrNull { it.id } ?: 0L) + 1L
                        )
                        val generatedDates = CMRDefaults.generateRecurringDates(date, safeInterval, safeUnit)
                        generatedDates.mapIndexed { idx, occDate ->
                            CalendarEventItem(
                                id = baseId + idx,
                                title = title,
                                date = occDate,
                                time = time,
                                end = end,
                                location = location,
                                type = type,
                                isOnline = isOnline,
                                mapsUrl = mapsUrl,
                                onlineMeetingUrl = onlineMeetingUrl,
                                imageUri = imageUri,
                                reminderMinutesBefore = reminderMinutesBefore,
                                repeatInterval = safeInterval,
                                repeatUnit = safeUnit,
                                recurrenceGroupId = groupId
                            )
                        }
                    }

                    _state.update { it.copy(events = remaining + rebuiltEvents) }
                    showToast(
                        if (safeUnit == "NONE") "Rangkaian diubah menjadi acara tunggal"
                        else "Rangkaian agenda (${rebuiltEvents.size} jadwal) diperbarui"
                    )
                }
            } else if (existing.recurrenceGroupId == null && safeUnit != "NONE") {
                // Single non-recurring event converted into a recurring series
                ReminderScheduler.cancelEventReminder(getApplication(), existing.id)
                val remaining = currentEvents.filter { it.id != existing.id }
                val newGroupId = UUID.randomUUID().toString()
                val baseId = maxOf(
                    System.currentTimeMillis(),
                    (remaining.maxOfOrNull { it.id } ?: 0L) + 1L
                )
                val generatedDates = CMRDefaults.generateRecurringDates(date, safeInterval, safeUnit)
                val seriesEvents = generatedDates.mapIndexed { idx, occDate ->
                    CalendarEventItem(
                        id = if (idx == 0) existing.id else baseId + idx,
                        title = title,
                        date = occDate,
                        time = time,
                        end = end,
                        location = location,
                        type = type,
                        isOnline = isOnline,
                        mapsUrl = mapsUrl,
                        onlineMeetingUrl = onlineMeetingUrl,
                        imageUri = imageUri,
                        reminderMinutesBefore = reminderMinutesBefore,
                        repeatInterval = safeInterval,
                        repeatUnit = safeUnit,
                        recurrenceGroupId = newGroupId
                    )
                }
                _state.update { it.copy(events = remaining + seriesEvents) }
                showToast("Agenda berulang (${seriesEvents.size} jadwal) dibuat")
            } else {
                // EventEditScope.SINGLE (normal single event or single instance of a series)
                val keepSeriesMeta = safeUnit == existing.repeatUnit && safeInterval == existing.repeatInterval
                _state.update { s ->
                    s.copy(
                        events = s.events.map {
                            if (it.id == id) {
                                it.copy(
                                    title = title,
                                    date = date,
                                    time = time,
                                    end = end,
                                    location = location,
                                    type = type,
                                    isOnline = isOnline,
                                    mapsUrl = mapsUrl,
                                    onlineMeetingUrl = onlineMeetingUrl,
                                    imageUri = imageUri,
                                    reminderMinutesBefore = reminderMinutesBefore,
                                    repeatInterval = if (keepSeriesMeta) existing.repeatInterval else 0,
                                    repeatUnit = if (keepSeriesMeta) existing.repeatUnit else "NONE",
                                    recurrenceGroupId = if (keepSeriesMeta) existing.recurrenceGroupId else null
                                )
                            } else it
                        }
                    )
                }
                showToast(
                    if (reminderMinutesBefore != null && _state.value.notificationsEnabled) "Acara & pengingat diperbarui"
                    else "Acara diperbarui"
                )
            }
        } else {
            val baseId = maxOf(
                System.currentTimeMillis(),
                (currentEvents.maxOfOrNull { it.id } ?: 0L) + 1L
            )
            if (safeUnit == "NONE") {
                val newEvent = CalendarEventItem(
                    id = baseId,
                    title = title,
                    date = date,
                    time = time,
                    end = end,
                    location = location,
                    type = type,
                    isOnline = isOnline,
                    mapsUrl = mapsUrl,
                    onlineMeetingUrl = onlineMeetingUrl,
                    imageUri = imageUri,
                    reminderMinutesBefore = reminderMinutesBefore,
                    repeatInterval = 0,
                    repeatUnit = "NONE",
                    recurrenceGroupId = null
                )
                _state.update { it.copy(events = it.events + newEvent) }
                showToast(
                    if (reminderMinutesBefore != null && _state.value.notificationsEnabled) "Acara & pengingat dijadwalkan"
                    else "Acara ditambahkan"
                )
            } else {
                val newGroupId = UUID.randomUUID().toString()
                val generatedDates = CMRDefaults.generateRecurringDates(date, safeInterval, safeUnit)
                val seriesEvents = generatedDates.mapIndexed { idx, occDate ->
                    CalendarEventItem(
                        id = baseId + idx,
                        title = title,
                        date = occDate,
                        time = time,
                        end = end,
                        location = location,
                        type = type,
                        isOnline = isOnline,
                        mapsUrl = mapsUrl,
                        onlineMeetingUrl = onlineMeetingUrl,
                        imageUri = imageUri,
                        reminderMinutesBefore = reminderMinutesBefore,
                        repeatInterval = safeInterval,
                        repeatUnit = safeUnit,
                        recurrenceGroupId = newGroupId
                    )
                }
                _state.update { it.copy(events = it.events + seriesEvents) }
                showToast("Agenda berulang (${seriesEvents.size} jadwal) ditambahkan")
            }
        }
        persist()
        syncPersonalEventDiffToCloud(
            beforeEvents = currentEvents,
            afterEvents = _state.value.events
        )
        ReminderScheduler.rescheduleAll(getApplication(), _state.value)
        if (_state.value.notificationsEnabled) {
            syncDueReminders()
        }
        closeSheet()
    }

    fun deleteEvent(id: Long, scope: EventEditScope = EventEditScope.SINGLE) {
        val previous = _state.value.events
        val target = previous.find { it.id == id }
        val groupId = target?.recurrenceGroupId
        if (scope == EventEditScope.ALL && groupId != null) {
            val removedEvents = previous.filter { it.recurrenceGroupId == groupId }
            val removedIds = removedEvents.map { it.id }
            _state.update { s -> s.copy(events = s.events.filter { it.recurrenceGroupId != groupId }) }
            removedIds.forEach { ReminderScheduler.cancelEventReminder(getApplication(), it) }
            persist()
            syncPersonalEventDiffToCloud(beforeEvents = previous, afterEvents = _state.value.events)
            closeSheet()
            showToast("Semua acara dalam rangkaian dihapus") {
                val beforeUndo = _state.value.events
                _state.update { it.copy(events = previous) }
                ReminderScheduler.rescheduleAll(getApplication(), _state.value)
                persist()
                syncPersonalEventDiffToCloud(beforeEvents = beforeUndo, afterEvents = _state.value.events)
            }
        } else {
            _state.update { s -> s.copy(events = s.events.filter { it.id != id }) }
            ReminderScheduler.cancelEventReminder(getApplication(), id)
            persist()
            syncPersonalEventDiffToCloud(beforeEvents = previous, afterEvents = _state.value.events)
            closeSheet()
            showToast("Acara dihapus") {
                val beforeUndo = _state.value.events
                _state.update { it.copy(events = previous) }
                if (_state.value.notificationsEnabled) {
                    previous.find { it.id == id }?.let { ReminderScheduler.scheduleEventReminder(getApplication(), it) }
                }
                persist()
                syncPersonalEventDiffToCloud(beforeEvents = beforeUndo, afterEvents = _state.value.events)
            }
        }
    }

    private fun isCloudSyncedPersonalEvent(event: CalendarEventItem): Boolean {
        return event.remoteClassId == null &&
            event.source != "sleep-schedule" &&
            event.source != "study-schedule"
    }

    private fun syncPersonalEventDiffToCloud(
        beforeEvents: List<CalendarEventItem>,
        afterEvents: List<CalendarEventItem>
    ) {
        val user = currentFirebaseUser() ?: return
        val beforeMap = beforeEvents.filter(::isCloudSyncedPersonalEvent).associateBy { it.id }
        val afterMap = afterEvents.filter(::isCloudSyncedPersonalEvent).associateBy { it.id }
        val deletedIds = beforeMap.keys - afterMap.keys
        val upserted = afterMap.values.filter { beforeMap[it.id] != it }
        if (deletedIds.isEmpty() && upserted.isEmpty()) return

        viewModelScope.launch {
            deletedIds.forEach { evId ->
                userRepository.deletePersonalEvent(user.uid, evId)
            }
            upserted.forEach { ev ->
                userRepository.savePersonalEvent(user.uid, ev)
            }
        }
    }

    // Reset Jam Belajar & Jam Tidur
    fun resetStudySessions() {
        _state.update { it.copy(studySessions = emptyList()) }
        _focusSecondsLeft.value = _state.value.studySchedule.focusMinutes * 60
        _focusRunning.value = false
        focusJob?.cancel()
        persist()
        syncPersonalRhythmToCloud()
        showToast("Riwayat Jam Belajar telah direset (0 menit)")
    }

    fun resetSleepLogs() {
        _state.update { it.copy(sleepLogs = emptyList()) }
        persist()
        syncPersonalRhythmToCloud()
        showToast("Riwayat Jam Tidur telah direset")
    }

    // Class & Assignment & Schedule actions
    fun clearClassError() {
        _classError.value = null
    }

    fun handleIncomingClassInviteUri(rawUriOrCode: String) {
        val code = ClassInviteLinkHelper.extractInviteCode(rawUriOrCode)
        if (!ClassInviteLinkHelper.isValidCode(code)) {
            showToast("Link undangan kelas tidak valid")
            return
        }
        _currentDestination.value = ScreenDestination.Tab(MainTab.Kelas)
        val user = currentFirebaseUser()
        if (user == null) {
            _pendingInviteCode.value = code
            _classError.value = "Masuk dengan akun Google untuk bergabung ke kelas ($code)."
            openSheet(SheetType.ClassSheet)
            showToast("Masuk dengan Google untuk gabung ke kelas $code")
            return
        }
        val alreadyJoined = _state.value.courses.find {
            it.code.equals(code, ignoreCase = true) && it.remoteId != null
        }
        if (alreadyJoined != null) {
            _selectedCourseId.value = alreadyJoined.id
            _pendingInviteCode.value = null
            closeSheet()
            showToast("Anda sudah bergabung di kelas ${alreadyJoined.name}")
            return
        }
        _pendingInviteCode.value = code
        joinOrCreateClass(name = "", code = code)
    }

    fun toggleClassAssignment(id: Long) {
        val currentUser = currentFirebaseUser()
        var toggled: ClassAssignmentItem? = null
        _state.update { s ->
            s.copy(classAssignments = s.classAssignments.map {
                if (it.id == id) {
                    val nextCompleted = !it.completed
                    val nextCompletedBy = if (currentUser != null) {
                        if (nextCompleted) (it.completedByUids + currentUser.uid).distinct()
                        else it.completedByUids.filterNot { u -> u == currentUser.uid }
                    } else it.completedByUids
                    val updated = it.copy(completed = nextCompleted, completedByUids = nextCompletedBy)
                    toggled = updated
                    updated
                } else it
            })
        }
        persist()
        toggled?.let { a ->
            if (a.completed || !_state.value.notificationsEnabled) {
                ReminderScheduler.cancelClassAssignmentReminder(getApplication(), a.id)
            } else {
                ReminderScheduler.scheduleClassAssignmentReminder(getApplication(), a)
            }
            showToast(if (a.completed) "Tugas ditandai sudah diselesaikan" else "Tugas ditandai belum selesai")

            val rClassId = a.remoteClassId
            val rItemId = a.remoteId
            if (currentUser != null && rClassId != null && rItemId != null) {
                viewModelScope.launch {
                    classRepository.toggleAssignmentCompletion(rClassId, rItemId, currentUser.uid, a.completed)
                        .onFailure { err ->
                            showToast("Gagal memperbarui status tugas: ${friendlyClassError(err)}")
                        }
                }
            }
        }
    }

    fun addClassAssignment(
        courseId: Long,
        title: String,
        description: String,
        dueDate: String,
        dueTime: String,
        priority: String = "Sedang",
        label: String = "Kelas",
        imageUri: String? = null,
        reminderMinutesBefore: Int? = 0
    ) {
        saveClassAssignment(
            courseId = courseId,
            title = title,
            description = description,
            dueDate = dueDate,
            dueTime = dueTime,
            priority = priority,
            label = label,
            imageUri = imageUri,
            reminderMinutesBefore = reminderMinutesBefore,
            forceCreate = true
        )
    }

    fun saveClassAssignment(
        courseId: Long,
        title: String,
        description: String,
        dueDate: String,
        dueTime: String,
        priority: String = "Sedang",
        label: String = "Kelas",
        imageUri: String? = null,
        reminderMinutesBefore: Int? = 0,
        forceCreate: Boolean = false
    ) {
        val currentUser = currentFirebaseUser()
        val targetCourse = _state.value.courses.find { it.id == courseId }
        val remoteClassId = targetCourse?.remoteId
        val id = if (forceCreate) null else _editingId.value
        val existing = if (id != null) _state.value.classAssignments.find { it.id == id } else null
        val savedItem: ClassAssignmentItem
        val resolvedLabel = label.ifBlank { "Kelas" }

        if (existing != null) {
            val updated = existing.copy(
                courseId = courseId,
                title = title,
                description = description,
                dueDate = dueDate,
                dueTime = dueTime,
                priority = priority,
                label = resolvedLabel,
                imageUri = imageUri,
                reminderMinutesBefore = reminderMinutesBefore
            )
            savedItem = updated
            _state.update { s ->
                s.copy(classAssignments = s.classAssignments.map { if (it.id == existing.id) updated else it })
            }
            showToast("Tugas kelas diperbarui")

            val rClassId = existing.remoteClassId ?: remoteClassId
            val rItemId = existing.remoteId
            if (currentUser != null && rClassId != null && rItemId != null) {
                viewModelScope.launch {
                    classRepository.updateAssignment(
                        classId = rClassId,
                        itemId = rItemId,
                        title = title,
                        description = description,
                        dueDate = dueDate,
                        dueTime = dueTime,
                        priority = priority,
                        label = resolvedLabel,
                        reminderMinutesBefore = reminderMinutesBefore
                    ).onFailure { err ->
                        showToast("Gagal memperbarui tugas di server: ${friendlyClassError(err)}")
                    }
                }
            }
        } else {
            val newId = maxOf(
                System.currentTimeMillis(),
                (_state.value.classAssignments.maxOfOrNull { it.id } ?: 0L) + 1L
            )
            val newAssignment = ClassAssignmentItem(
                id = newId,
                courseId = courseId,
                title = title,
                description = description,
                dueDate = dueDate,
                dueTime = dueTime,
                completed = false,
                sharedBy = _state.value.userName,
                priority = priority,
                label = resolvedLabel,
                imageUri = imageUri,
                reminderMinutesBefore = reminderMinutesBefore,
                remoteClassId = remoteClassId,
                createdByUid = currentUser?.uid
            )
            savedItem = newAssignment
            _state.update { it.copy(classAssignments = it.classAssignments + newAssignment) }
            showToast("Tugas kelas berhasil dibagikan")

            if (currentUser != null && remoteClassId != null) {
                viewModelScope.launch {
                    classRepository.createAssignment(
                        classId = remoteClassId,
                        uid = currentUser.uid,
                        sharedBy = _state.value.userName,
                        localId = newId,
                        title = title,
                        description = description,
                        dueDate = dueDate,
                        dueTime = dueTime,
                        priority = priority,
                        label = resolvedLabel,
                        reminderMinutesBefore = reminderMinutesBefore
                    ).onSuccess { remoteItemId ->
                        _state.update { s ->
                            s.copy(classAssignments = s.classAssignments.map { item ->
                                if (item.id == newId) item.copy(remoteId = remoteItemId) else item
                            })
                        }
                        persist()
                    }.onFailure { err ->
                        showToast("Gagal membagikan tugas ke kelas: ${friendlyClassError(err)}")
                    }
                }
            }
        }
        persist()
        if (_state.value.notificationsEnabled) {
            ReminderScheduler.scheduleClassAssignmentReminder(getApplication(), savedItem)
            syncDueReminders()
        } else {
            ReminderScheduler.cancelClassAssignmentReminder(getApplication(), savedItem.id)
        }
        closeSheet()
    }

    fun deleteClassAssignment(id: Long) {
        val previous = _state.value.classAssignments
        val target = previous.find { it.id == id }
        _state.update { s -> s.copy(classAssignments = s.classAssignments.filter { it.id != id }) }
        ReminderScheduler.cancelClassAssignmentReminder(getApplication(), id)
        persist()
        closeSheet()

        val rClassId = target?.remoteClassId
        val rItemId = target?.remoteId
        if (rClassId != null && rItemId != null && currentFirebaseUser() != null) {
            showToast("Tugas kelas dihapus")
            viewModelScope.launch {
                classRepository.deleteAssignment(rClassId, rItemId).onFailure { err ->
                    showToast("Gagal menghapus tugas di server: ${friendlyClassError(err)}")
                }
            }
        } else {
            showToast("Tugas kelas dihapus") {
                _state.update { it.copy(classAssignments = previous) }
                if (_state.value.notificationsEnabled) {
                    previous.find { it.id == id }?.let {
                        ReminderScheduler.scheduleClassAssignmentReminder(getApplication(), it)
                    }
                }
                persist()
            }
        }
    }

    fun addClassSchedule(
        courseId: Long,
        title: String,
        dayOrDate: String,
        startTime: String,
        endTime: String,
        room: String,
        type: String = "Kelas",
        isOnline: Boolean = false,
        mapsUrl: String? = null,
        onlineMeetingUrl: String? = null,
        imageUri: String? = null,
        reminderMinutesBefore: Int? = 0,
        repeatInterval: Int = 0,
        repeatUnit: String = "NONE"
    ) {
        saveClassSchedule(
            courseId = courseId,
            title = title,
            date = dayOrDate,
            startTime = startTime,
            endTime = endTime,
            location = room,
            type = type,
            isOnline = isOnline,
            mapsUrl = mapsUrl,
            onlineMeetingUrl = onlineMeetingUrl,
            imageUri = imageUri,
            reminderMinutesBefore = reminderMinutesBefore,
            repeatInterval = repeatInterval,
            repeatUnit = repeatUnit,
            forceCreate = true
        )
    }

    fun saveClassSchedule(
        courseId: Long,
        title: String,
        date: String,
        startTime: String,
        endTime: String,
        location: String,
        type: String = "Kelas",
        isOnline: Boolean = false,
        mapsUrl: String? = null,
        onlineMeetingUrl: String? = null,
        imageUri: String? = null,
        reminderMinutesBefore: Int? = 0,
        repeatInterval: Int = 0,
        repeatUnit: String = "NONE",
        forceCreate: Boolean = false
    ) {
        val safeUnit = if (repeatInterval <= 0) "NONE" else repeatUnit.uppercase(Locale.US)
        val safeInterval = if (safeUnit == "NONE") 0 else repeatInterval.coerceIn(1, 99)
        val currentState = _state.value
        val course = currentState.courses.find { it.id == courseId }
        val remoteClassId = course?.remoteId
        val currentUser = currentFirebaseUser()
        val eventTitle = "${course?.name ?: "Kelas"} · $title"
        val resolvedEventDate = if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(date.trim())) {
            date.trim()
        } else {
            CMRDefaults.toDateKey()
        }
        val eventLocation = location.ifBlank { course?.name ?: "Ruang Kelas" }

        val id = if (forceCreate) null else _editingId.value
        val existing = if (id != null) currentState.classSchedules.find { it.id == id } else null

        if (existing != null) {
            val removedEventIds = currentState.events.filter { ev ->
                (existing.remoteId != null && ev.remoteScheduleId == existing.remoteId) ||
                    (existing.recurrenceGroupId != null && ev.recurrenceGroupId == existing.recurrenceGroupId) ||
                    (existing.linkedEventId != null && ev.id == existing.linkedEventId)
            }.map { it.id }.toSet()
            removedEventIds.forEach { ReminderScheduler.cancelEventReminder(getApplication(), it) }
            val remainingEvents = currentState.events.filter { it.id !in removedEventIds }

            val baseEventId = maxOf(
                System.currentTimeMillis() + 1L,
                (remainingEvents.maxOfOrNull { it.id } ?: 0L) + 1L
            )
            val newGroupId = if (safeUnit != "NONE") (existing.recurrenceGroupId ?: UUID.randomUUID().toString()) else null
            val generatedDates = if (safeUnit != "NONE") {
                CMRDefaults.generateRecurringDates(resolvedEventDate, safeInterval, safeUnit)
            } else {
                listOf(resolvedEventDate)
            }
            val newEvents = generatedDates.mapIndexed { idx, occDate ->
                CalendarEventItem(
                    id = baseEventId + idx,
                    title = eventTitle,
                    date = occDate,
                    time = startTime,
                    end = endTime,
                    location = eventLocation,
                    type = type,
                    source = "class-schedule",
                    isOnline = isOnline,
                    mapsUrl = mapsUrl,
                    onlineMeetingUrl = onlineMeetingUrl,
                    imageUri = imageUri,
                    reminderMinutesBefore = reminderMinutesBefore,
                    repeatInterval = safeInterval,
                    repeatUnit = safeUnit,
                    recurrenceGroupId = newGroupId,
                    remoteClassId = existing.remoteClassId ?: remoteClassId,
                    remoteScheduleId = existing.remoteId
                )
            }
            val updatedSchedule = existing.copy(
                courseId = courseId,
                title = title,
                dayOrDate = date,
                startTime = startTime,
                endTime = endTime,
                room = location,
                type = type,
                isOnline = isOnline,
                mapsUrl = mapsUrl,
                onlineMeetingUrl = onlineMeetingUrl,
                imageUri = imageUri,
                reminderMinutesBefore = reminderMinutesBefore,
                repeatInterval = safeInterval,
                repeatUnit = safeUnit,
                linkedEventId = newEvents.firstOrNull()?.id,
                recurrenceGroupId = newGroupId
            )
            _state.update { s ->
                s.copy(
                    classSchedules = s.classSchedules.map { if (it.id == existing.id) updatedSchedule else it },
                    events = remainingEvents + newEvents
                )
            }
            showToast("Jadwal kelas diperbarui")

            val rClassId = existing.remoteClassId ?: remoteClassId
            val rItemId = existing.remoteId
            if (currentUser != null && rClassId != null && rItemId != null) {
                viewModelScope.launch {
                    classRepository.updateSchedule(
                        classId = rClassId,
                        itemId = rItemId,
                        title = title,
                        dayOrDate = date,
                        startTime = startTime,
                        endTime = endTime,
                        room = location,
                        type = type,
                        isOnline = isOnline,
                        mapsUrl = mapsUrl,
                        onlineMeetingUrl = onlineMeetingUrl,
                        reminderMinutesBefore = reminderMinutesBefore,
                        repeatInterval = safeInterval,
                        repeatUnit = safeUnit,
                        recurrenceGroupId = newGroupId
                    ).onFailure { err ->
                        showToast("Gagal memperbarui jadwal di server: ${friendlyClassError(err)}")
                    }
                }
            }
        } else {
            val baseScheduleId = maxOf(
                System.currentTimeMillis(),
                (currentState.classSchedules.maxOfOrNull { it.id } ?: 0L) + 1L
            )
            val baseEventId = maxOf(
                baseScheduleId + 1L,
                (currentState.events.maxOfOrNull { it.id } ?: 0L) + 1L
            )
            val newGroupId = if (safeUnit != "NONE") UUID.randomUUID().toString() else null
            val generatedDates = if (safeUnit != "NONE") {
                CMRDefaults.generateRecurringDates(resolvedEventDate, safeInterval, safeUnit)
            } else {
                listOf(resolvedEventDate)
            }
            val newEvents = generatedDates.mapIndexed { idx, occDate ->
                CalendarEventItem(
                    id = baseEventId + idx,
                    title = eventTitle,
                    date = occDate,
                    time = startTime,
                    end = endTime,
                    location = eventLocation,
                    type = type,
                    source = "class-schedule",
                    isOnline = isOnline,
                    mapsUrl = mapsUrl,
                    onlineMeetingUrl = onlineMeetingUrl,
                    imageUri = imageUri,
                    reminderMinutesBefore = reminderMinutesBefore,
                    repeatInterval = safeInterval,
                    repeatUnit = safeUnit,
                    recurrenceGroupId = newGroupId,
                    remoteClassId = remoteClassId
                )
            }
            val newSchedule = ClassScheduleItem(
                id = baseScheduleId,
                courseId = courseId,
                title = title,
                dayOrDate = date,
                startTime = startTime,
                endTime = endTime,
                room = location,
                sharedBy = currentState.userName,
                type = type,
                isOnline = isOnline,
                mapsUrl = mapsUrl,
                onlineMeetingUrl = onlineMeetingUrl,
                imageUri = imageUri,
                reminderMinutesBefore = reminderMinutesBefore,
                repeatInterval = safeInterval,
                repeatUnit = safeUnit,
                linkedEventId = newEvents.firstOrNull()?.id,
                recurrenceGroupId = newGroupId,
                remoteClassId = remoteClassId,
                createdByUid = currentUser?.uid
            )
            _state.update {
                it.copy(
                    classSchedules = it.classSchedules + newSchedule,
                    events = it.events + newEvents
                )
            }
            showToast(
                if (newEvents.size > 1) "Jadwal kelas berulang (${newEvents.size} sesi) dibagikan"
                else "Jadwal kelas berhasil dibagikan"
            )

            if (currentUser != null && remoteClassId != null) {
                viewModelScope.launch {
                    classRepository.createSchedule(
                        classId = remoteClassId,
                        uid = currentUser.uid,
                        sharedBy = currentState.userName,
                        localId = baseScheduleId,
                        title = title,
                        dayOrDate = date,
                        startTime = startTime,
                        endTime = endTime,
                        room = location,
                        type = type,
                        isOnline = isOnline,
                        mapsUrl = mapsUrl,
                        onlineMeetingUrl = onlineMeetingUrl,
                        reminderMinutesBefore = reminderMinutesBefore,
                        repeatInterval = safeInterval,
                        repeatUnit = safeUnit,
                        recurrenceGroupId = newGroupId
                    ).onSuccess { remoteItemId ->
                        _state.update { s ->
                            s.copy(
                                classSchedules = s.classSchedules.map { sc ->
                                    if (sc.id == baseScheduleId) sc.copy(remoteId = remoteItemId) else sc
                                },
                                events = s.events.map { ev ->
                                    if (ev.id in newEvents.map { it.id }.toSet()) {
                                        ev.copy(remoteScheduleId = remoteItemId)
                                    } else ev
                                }
                            )
                        }
                        persist()
                    }.onFailure { err ->
                        showToast("Gagal membagikan jadwal ke kelas: ${friendlyClassError(err)}")
                    }
                }
            }
        }
        persist()
        ReminderScheduler.rescheduleAll(getApplication(), _state.value)
        if (_state.value.notificationsEnabled) {
            syncDueReminders()
        }
        closeSheet()
    }

    fun deleteClassSchedule(id: Long) {
        val prevSchedules = _state.value.classSchedules
        val prevEvents = _state.value.events
        val target = prevSchedules.find { it.id == id } ?: return

        val linkedIds = prevEvents.filter { ev ->
            (target.remoteId != null && ev.remoteScheduleId == target.remoteId) ||
                (target.recurrenceGroupId != null && ev.recurrenceGroupId == target.recurrenceGroupId) ||
                (target.linkedEventId != null && ev.id == target.linkedEventId)
        }.map { it.id }.toSet()
        linkedIds.forEach { ReminderScheduler.cancelEventReminder(getApplication(), it) }

        _state.update { s ->
            s.copy(
                classSchedules = s.classSchedules.filter { it.id != id },
                events = s.events.filter { it.id !in linkedIds }
            )
        }
        persist()
        closeSheet()

        val rClassId = target.remoteClassId
        val rItemId = target.remoteId
        if (rClassId != null && rItemId != null && currentFirebaseUser() != null) {
            showToast("Jadwal kelas dihapus")
            viewModelScope.launch {
                classRepository.deleteSchedule(rClassId, rItemId).onFailure { err ->
                    showToast("Gagal menghapus jadwal dari server: ${friendlyClassError(err)}")
                }
            }
        } else {
            showToast("Jadwal kelas dihapus") {
                _state.update { it.copy(classSchedules = prevSchedules, events = prevEvents) }
                ReminderScheduler.rescheduleAll(getApplication(), _state.value)
                persist()
            }
        }
    }

    fun joinOrCreateClass(name: String, code: String) {
        val currentUser = currentFirebaseUser()
        if (currentUser == null) {
            _classError.value = "Masuk dengan akun Google terlebih dahulu untuk membuat atau bergabung ke kelas."
            showToast("Silakan masuk dengan Google terlebih dahulu")
            return
        }

        val trimmedName = name.trim()
        val displayName = _state.value.userName.ifBlank { currentUser.displayName ?: "Pengguna" }

        if (trimmedName.isBlank()) {
            val extracted = ClassInviteLinkHelper.extractInviteCode(code)
            if (!ClassInviteLinkHelper.isValidCode(extracted)) {
                _classError.value = "Masukkan kode kelas atau tempel tautan undangan yang valid."
                return
            }
            val alreadyJoined = _state.value.courses.find {
                it.code.equals(extracted, ignoreCase = true) && it.remoteId != null
            }
            if (alreadyJoined != null) {
                _selectedCourseId.value = alreadyJoined.id
                _pendingInviteCode.value = null
                _classError.value = null
                closeSheet()
                showToast("Kamu sudah bergabung di kelas ${alreadyJoined.name}")
                return
            }
        }

        _classActionLoading.value = true
        _classError.value = null

        viewModelScope.launch {
            val result = if (trimmedName.isNotBlank()) {
                val colors = listOf("indigo", "teal", "amber")
                val pickedColor = colors[_state.value.courses.size % colors.size]
                classRepository.createClass(
                    uid = currentUser.uid,
                    displayName = displayName,
                    name = trimmedName,
                    rawCode = code,
                    color = pickedColor
                )
            } else {
                classRepository.joinClassByCodeOrLink(
                    uid = currentUser.uid,
                    displayName = displayName,
                    rawCodeOrLink = code
                )
            }

            result.onSuccess { room ->
                val resolvedCourse = upsertRemoteCourseIntoState(room)
                _selectedCourseId.value = resolvedCourse.id
                _pendingInviteCode.value = null
                _classError.value = null
                closeSheet()
                startClassSync(currentUser.uid)
                showToast(
                    if (trimmedName.isNotBlank()) "Kelas \"${room.name}\" dibuat · Kode ${room.code}"
                    else "Berhasil bergabung ke ${room.name}"
                )
            }.onFailure { err ->
                val msg = friendlyClassError(err)
                _classError.value = msg
                showToast(msg)
            }

            _classActionLoading.value = false
        }
    }

    fun leaveClass(courseId: Long) {
        val prevState = _state.value
        val targetCourse = prevState.courses.find { it.id == courseId } ?: return
        val removedAssignments = prevState.classAssignments.filter { it.courseId == courseId }
        val removedSchedules = prevState.classSchedules.filter { it.courseId == courseId }
        val linkedEventIds = removedSchedules.flatMap { sched ->
            prevState.events.filter { ev ->
                (targetCourse.remoteId != null && ev.remoteClassId == targetCourse.remoteId) ||
                    (sched.recurrenceGroupId != null && ev.recurrenceGroupId == sched.recurrenceGroupId) ||
                    (sched.linkedEventId != null && ev.id == sched.linkedEventId)
            }.map { it.id }
        }.toSet()
        removedAssignments.forEach { ReminderScheduler.cancelClassAssignmentReminder(getApplication(), it.id) }
        linkedEventIds.forEach { ReminderScheduler.cancelEventReminder(getApplication(), it) }

        val rClassId = targetCourse.remoteId
        if (rClassId != null) {
            classSubItemJobs.remove(rClassId)?.cancel()
        }

        _state.update { s ->
            s.copy(
                courses = s.courses.filter { it.id != courseId },
                classAssignments = s.classAssignments.filter { it.courseId != courseId },
                classSchedules = s.classSchedules.filter { it.courseId != courseId },
                events = s.events.filter { it.id !in linkedEventIds },
                notes = if (rClassId != null) {
                    s.notes.filter { it.remoteClassId != rClassId }
                } else {
                    s.notes.map { n -> if (n.courseId == courseId) n.copy(courseId = null) else n }
                }
            )
        }
        if (_selectedCourseId.value == courseId) {
            _selectedCourseId.value = null
        }
        persist()

        val currentUser = currentFirebaseUser()
        if (rClassId != null && currentUser != null) {
            showToast("Keluar dari kelas ${targetCourse.name}")
            viewModelScope.launch {
                classRepository.leaveClass(currentUser.uid, rClassId).onFailure { err ->
                    showToast("Gagal keluar kelas di server: ${friendlyClassError(err)}")
                }
            }
        } else {
            showToast("Keluar dari kelas ${targetCourse.name}") {
                _state.value = prevState
                ReminderScheduler.rescheduleAll(getApplication(), _state.value)
                persist()
            }
        }
    }

    private fun buildWeeklyScheduleEvents(
        source: String,
        title: String,
        startTime: String,
        endTime: String,
        type: String,
        days: List<String>,
        existingEvents: List<CalendarEventItem>
    ): List<CalendarEventItem> {
        val remaining = existingEvents.filter { it.source != source }
        val baseId = maxOf(
            System.currentTimeMillis(),
            (remaining.maxOfOrNull { it.id } ?: 0L) + 1L
        )
        val today = Calendar.getInstance()
        val matchedDates = (0 until 7).mapNotNull { offset ->
            val cal = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, offset) }
            val dayName = when (cal.get(Calendar.DAY_OF_WEEK)) {
                Calendar.SUNDAY -> "Min"
                Calendar.MONDAY -> "Sen"
                Calendar.TUESDAY -> "Sel"
                Calendar.WEDNESDAY -> "Rab"
                Calendar.THURSDAY -> "Kam"
                Calendar.FRIDAY -> "Jum"
                Calendar.SATURDAY -> "Sab"
                else -> ""
            }
            if (days.isEmpty() || days.contains(dayName)) CMRDefaults.toDateKey(cal.time) else null
        }
        val generated = matchedDates.mapIndexed { idx, dateKey ->
            CalendarEventItem(
                id = baseId + idx,
                title = title,
                time = startTime,
                end = endTime,
                location = if (type == "Tidur") "Istirahat Malam" else "Ruang Fokus",
                type = type,
                date = dateKey,
                source = source,
                reminderMinutesBefore = null
            )
        }
        return remaining + generated
    }

    // Sleep Schedule & Logs
    fun saveSleepSchedule(
        bedtime: String,
        wakeTime: String,
        days: List<String> = _state.value.sleepSchedule.days
    ) {
        val now = System.currentTimeMillis()
        val safeDays = days.ifEmpty { listOf("Sen", "Sel", "Rab", "Kam", "Jum") }
        _state.update { s ->
            s.copy(
                sleepSchedule = s.sleepSchedule.copy(
                    bedtime = bedtime,
                    wakeTime = wakeTime,
                    days = safeDays,
                    updatedAtMillis = now
                ),
                events = buildWeeklyScheduleEvents(
                    source = "sleep-schedule",
                    title = "Jadwal Tidur",
                    startTime = bedtime,
                    endTime = wakeTime,
                    type = "Tidur",
                    days = safeDays,
                    existingEvents = s.events
                )
            )
        }
        persist()
        syncPersonalRhythmToCloud()
        ReminderScheduler.scheduleSleepReminders(getApplication(), _state.value)
        closeSheet()
        showToast("Jadwal tidur & pengingat notifikasi disimpan")
    }

    fun startSleepTracker() {
        _sleepTrackerStartMillis.value = System.currentTimeMillis()
        _sleepTrackerActive.value = true
    }

    fun stopSleepTracker(saveLog: Boolean, confirmedHours: Float? = null, quality: Int? = null) {
        val started = _sleepTrackerStartMillis.value
        _sleepTrackerActive.value = false
        if (saveLog) {
            val elapsedHours = if (confirmedHours != null) {
                confirmedHours.coerceIn(0.5f, 16f)
            } else if (started > 0L) {
                val mins = ((System.currentTimeMillis() - started) / 60_000L).coerceAtLeast(1L)
                ((mins / 60f) * 10f).toInt() / 10f
            } else 7.0f
            val finalHours = elapsedHours.coerceIn(0.5f, 16f)
            val derivedQuality = quality ?: when {
                finalHours >= 7.5f -> 5
                finalHours >= 6.5f -> 4
                finalHours >= 5.5f -> 3
                finalHours >= 4.0f -> 2
                else -> 1
            }
            recordSleepDuration(hours = finalHours, quality = derivedQuality, trackedLive = true)
        }
    }

    fun recordSleepDuration(hours: Float, quality: Int, trackedLive: Boolean = false) {
        val safeHours = (kotlin.math.round(hours.coerceIn(0.5f, 16f) * 10f) / 10f)
        val safeQuality = quality.coerceIn(1, 5)
        val today = CMRDefaults.toDateKey()
        val newLog = SleepLogRecord(
            id = System.currentTimeMillis(),
            date = today,
            quality = safeQuality,
            durationHours = safeHours,
            trackedLive = trackedLive
        )
        _state.update { it.copy(sleepLogs = it.sleepLogs + newLog) }
        persist()
        syncPersonalRhythmToCloud()
        closeSheet()
        navigateToSub(SubRoute.JamTidur)
        showToast("Tidur ${String.format(Locale.US, "%.1f", safeHours)} jam berhasil dicatat!")
    }

    fun recordSleepQuality(quality: Int) {
        val today = CMRDefaults.toDateKey()
        val newLog = SleepLogRecord(System.currentTimeMillis(), today, quality)
        _state.update { it.copy(sleepLogs = it.sleepLogs + newLog) }
        persist()
        syncPersonalRhythmToCloud()
        closeSheet()
        navigateToSub(SubRoute.JamTidur)
        showToast("Kualitas tidur dicatat")
    }

    // Study Schedule
    fun saveStudySchedule(
        subject: String,
        startTime: String,
        focusMinutes: Int,
        breakMinutes: Int,
        days: List<String> = _state.value.studySchedule.days,
        dailyGoalMinutes: Int = _state.value.studySchedule.dailyGoalMinutes
    ) {
        val safeFocus = focusMinutes.coerceIn(1, 720)
        val safeBreak = breakMinutes.coerceIn(0, 60)
        val safeDailyGoal = dailyGoalMinutes.coerceIn(15, 720)
        val safeSubject = subject.trim().ifBlank { "Fokus Belajar" }
        val safeDays = days.ifEmpty { listOf("Sen", "Rab", "Jum") }
        val startH = startTime.substringBefore(":").toIntOrNull() ?: 16
        val startM = startTime.substringAfter(":").toIntOrNull() ?: 0
        val totalM = startM + safeFocus
        val endH = (startH + totalM / 60) % 24
        val endM = totalM % 60
        val end = String.format(Locale.US, "%02d:%02d", endH, endM)

        _state.update { s ->
            s.copy(
                studySchedule = s.studySchedule.copy(
                    subject = safeSubject,
                    startTime = startTime,
                    focusMinutes = safeFocus,
                    breakMinutes = safeBreak,
                    dailyGoalMinutes = safeDailyGoal,
                    days = safeDays
                ),
                events = buildWeeklyScheduleEvents(
                    source = "study-schedule",
                    title = "Fokus belajar · $safeSubject",
                    startTime = startTime,
                    endTime = end,
                    type = "Belajar",
                    days = safeDays,
                    existingEvents = s.events
                )
            )
        }
        if (!_focusRunning.value) {
            _pomodoroPhase.value = PomodoroPhase.FOCUS
            _focusSecondsLeft.value = safeFocus * 60
        }
        persist()
        syncPersonalRhythmToCloud()
        closeSheet()
        navigateToSub(SubRoute.JamBelajar)
        showToast("Pengaturan belajar disimpan & disinkronkan ke Kalender")
    }

    // User Profile & Settings
    fun updateUserName(name: String) {
        val safeName = name.trim().ifBlank { "Pengguna" }
        _state.update { it.copy(userName = safeName) }
        persist()
        currentFirebaseUser()?.let { user ->
            viewModelScope.launch {
                userRepository.upsertUserProfile(
                    uid = user.uid,
                    displayName = safeName,
                    email = _state.value.userEmail ?: user.email,
                    photoUrl = _state.value.userPhotoUrl ?: user.photoUrl?.toString()
                )
            }
        }
    }

    fun toggleDarkTheme() {
        _state.update { it.copy(darkTheme = !it.darkTheme) }
        persist()
    }

    fun setTimezone(tz: String) {
        _state.update { it.copy(timezone = tz) }
        persist()
    }

    fun toggleNotificationsEnabled() {
        val nextEnabled = !_state.value.notificationsEnabled
        _state.update { it.copy(notificationsEnabled = nextEnabled) }
        persist()
        ReminderScheduler.rescheduleAll(getApplication(), _state.value)
        showToast(if (nextEnabled) "Pengingat alarm & notifikasi aktif" else "Pengingat alarm & notifikasi dimatikan")
    }

    fun clearUnreadNotifications() {
        _state.update { current ->
            val updated = current.notifications.map { it.copy(isRead = true) }
            current.copy(notifications = updated, unreadNotifications = 0)
        }
        persist()
    }

    fun toggleNotificationRead(id: Long) {
        _state.update { current ->
            val updated = current.notifications.map {
                if (it.id == id) it.copy(isRead = !it.isRead) else it
            }
            current.copy(
                notifications = updated,
                unreadNotifications = updated.count { !it.isRead }
            )
        }
        persist()
    }

    fun markNotificationRead(id: Long) {
        _state.update { current ->
            val updated = current.notifications.map {
                if (it.id == id) it.copy(isRead = true) else it
            }
            current.copy(
                notifications = updated,
                unreadNotifications = updated.count { !it.isRead }
            )
        }
        persist()
    }

    fun deleteNotification(id: Long) {
        val prevList = _state.value.notifications
        val prevDismissed = _state.value.dismissedReminderKeys
        val removed = prevList.find { it.id == id }
        val newDismissedKey = removed?.let { CMRDefaults.reminderKey(it.type, it.targetId, it.dateKey) }
        _state.update { current ->
            val updated = current.notifications.filter { it.id != id }
            val nextDismissed = if (newDismissedKey != null) {
                (current.dismissedReminderKeys + newDismissedKey).distinct().takeLast(250)
            } else current.dismissedReminderKeys
            current.copy(
                notifications = updated,
                unreadNotifications = updated.count { !it.isRead },
                dismissedReminderKeys = nextDismissed
            )
        }
        persist()
        showToast("Notifikasi dihapus") {
            _state.update {
                it.copy(
                    notifications = prevList,
                    unreadNotifications = prevList.count { n -> !n.isRead },
                    dismissedReminderKeys = prevDismissed
                )
            }
            persist()
        }
    }

    fun deleteReadNotifications() {
        val prevList = _state.value.notifications
        val prevDismissed = _state.value.dismissedReminderKeys
        val removedItems = prevList.filter { it.isRead }
        val updated = prevList.filter { !it.isRead }
        if (updated.size == prevList.size) return
        val newKeys = removedItems.map { CMRDefaults.reminderKey(it.type, it.targetId, it.dateKey) }
        _state.update {
            it.copy(
                notifications = updated,
                unreadNotifications = updated.count { n -> !n.isRead },
                dismissedReminderKeys = (it.dismissedReminderKeys + newKeys).distinct().takeLast(250)
            )
        }
        persist()
        showToast("Notifikasi tercentang dihapus") {
            _state.update {
                it.copy(
                    notifications = prevList,
                    unreadNotifications = prevList.count { n -> !n.isRead },
                    dismissedReminderKeys = prevDismissed
                )
            }
            persist()
        }
    }

    fun deleteAllNotifications() {
        val prevList = _state.value.notifications
        val prevDismissed = _state.value.dismissedReminderKeys
        if (prevList.isEmpty()) return
        val newKeys = prevList.map { CMRDefaults.reminderKey(it.type, it.targetId, it.dateKey) }
        _state.update {
            it.copy(
                notifications = emptyList(),
                unreadNotifications = 0,
                dismissedReminderKeys = (it.dismissedReminderKeys + newKeys).distinct().takeLast(250)
            )
        }
        persist()
        showToast("Semua notifikasi dihapus") {
            _state.update {
                it.copy(
                    notifications = prevList,
                    unreadNotifications = prevList.count { n -> !n.isRead },
                    dismissedReminderKeys = prevDismissed
                )
            }
            persist()
        }
    }

    fun syncNotificationsFromStorageAndDue() {
        val diskState = repository.loadState()
        _state.update { current ->
            val mergedDismissed = (current.dismissedReminderKeys + diskState.dismissedReminderKeys)
                .distinct()
                .takeLast(250)
            val dismissedSet = mergedDismissed.toSet()
            val mergedMap = LinkedHashMap<Long, NotificationItem>()
            diskState.notifications.forEach { n ->
                if (CMRDefaults.reminderKey(n.type, n.targetId, n.dateKey) !in dismissedSet) {
                    mergedMap[n.id] = n
                }
            }
            current.notifications.forEach { mergedMap[it.id] = it }
            val mergedList = mergedMap.values.sortedByDescending { it.timestamp }
            current.copy(
                notifications = mergedList,
                unreadNotifications = mergedList.count { !it.isRead },
                dismissedReminderKeys = mergedDismissed
            )
        }
        syncDueReminders()
    }

    fun syncDueReminders(nowMillis: Long = System.currentTimeMillis()) {
        val current = _state.value
        if (!current.notificationsEnabled) return

        val dismissedSet = current.dismissedReminderKeys.toSet()
        val lookbackWindowMs = 24L * 60L * 60L * 1000L
        val newlyAdded = mutableListOf<NotificationItem>()
        var seed = System.currentTimeMillis()

        current.events.forEach { ev ->
            val lead = ev.reminderMinutesBefore ?: return@forEach
            val triggerAt = ReminderScheduler.computeTriggerAtMillis(ev.date, ev.time, lead) ?: return@forEach
            if (triggerAt in (nowMillis - lookbackWindowMs)..nowMillis) {
                val remKey = CMRDefaults.reminderKey("event", ev.id, ev.date)
                val exists = remKey in dismissedSet ||
                    current.notifications.any { it.type == "event" && it.targetId == ev.id && it.dateKey == ev.date } ||
                    newlyAdded.any { it.type == "event" && it.targetId == ev.id && it.dateKey == ev.date }
                if (!exists) {
                    val locSuffix = ev.location.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""
                    val notif = NotificationItem(
                        id = ++seed,
                        title = "Pengingat Agenda",
                        message = "${ev.title} (${ev.time}–${ev.end})$locSuffix",
                        timestamp = triggerAt,
                        isRead = false,
                        type = "event",
                        targetId = ev.id,
                        dateKey = ev.date
                    )
                    newlyAdded.add(notif)
                    ReminderScheduler.showSystemNotification(
                        getApplication(),
                        ReminderScheduler.requestCodeFor("event", ev.id),
                        notif.title,
                        notif.message
                    )
                }
            }
        }

        current.tasks.filter { !it.done }.forEach { task ->
            val lead = task.reminderMinutesBefore ?: return@forEach
            val triggerAt = ReminderScheduler.computeTriggerAtMillis(task.date, task.time, lead) ?: return@forEach
            if (triggerAt in (nowMillis - lookbackWindowMs)..nowMillis) {
                val remKey = CMRDefaults.reminderKey("task", task.id, task.date)
                val exists = remKey in dismissedSet ||
                    current.notifications.any { it.type == "task" && it.targetId == task.id && it.dateKey == task.date } ||
                    newlyAdded.any { it.type == "task" && it.targetId == task.id && it.dateKey == task.date }
                if (!exists) {
                    val descSuffix = task.description.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""
                    val notif = NotificationItem(
                        id = ++seed,
                        title = "Pengingat Tugas",
                        message = "${task.title} (${task.time})$descSuffix",
                        timestamp = triggerAt,
                        isRead = false,
                        type = "task",
                        targetId = task.id,
                        dateKey = task.date
                    )
                    newlyAdded.add(notif)
                    ReminderScheduler.showSystemNotification(
                        getApplication(),
                        ReminderScheduler.requestCodeFor("task", task.id),
                        notif.title,
                        notif.message
                    )
                }
            }
        }

        current.classAssignments.filter { !it.completed }.forEach { assignment ->
            val lead = assignment.reminderMinutesBefore ?: return@forEach
            val triggerAt = ReminderScheduler.computeTriggerAtMillis(assignment.dueDate, assignment.dueTime, lead) ?: return@forEach
            if (triggerAt in (nowMillis - lookbackWindowMs)..nowMillis) {
                val remKey = CMRDefaults.reminderKey("class_assignment", assignment.id, assignment.dueDate)
                val exists = remKey in dismissedSet ||
                    current.notifications.any { it.type == "class_assignment" && it.targetId == assignment.id && it.dateKey == assignment.dueDate } ||
                    newlyAdded.any { it.type == "class_assignment" && it.targetId == assignment.id && it.dateKey == assignment.dueDate }
                if (!exists) {
                    val descSuffix = assignment.description.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""
                    val notif = NotificationItem(
                        id = ++seed,
                        title = "Pengingat Tugas Kelas",
                        message = "${assignment.title} (${assignment.dueTime})$descSuffix",
                        timestamp = triggerAt,
                        isRead = false,
                        type = "class_assignment",
                        targetId = assignment.id,
                        dateKey = assignment.dueDate
                    )
                    newlyAdded.add(notif)
                    ReminderScheduler.showSystemNotification(
                        getApplication(),
                        ReminderScheduler.requestCodeFor("class_assignment", assignment.id),
                        notif.title,
                        notif.message
                    )
                }
            }
        }

        current.notes.filter { it.reminderEnabled && !it.noteTime.isNullOrBlank() }.forEach { note ->
            val noteDate = note.updatedAt.ifBlank { note.createdAt }
            val noteTime = note.noteTime ?: return@forEach
            val triggerAt = ReminderScheduler.computeTriggerAtMillis(noteDate, noteTime, 0) ?: return@forEach
            if (triggerAt in (nowMillis - lookbackWindowMs)..nowMillis) {
                val remKey = CMRDefaults.reminderKey("note", note.id, noteDate)
                val exists = remKey in dismissedSet ||
                    current.notifications.any { it.type == "note" && it.targetId == note.id && it.dateKey == noteDate } ||
                    newlyAdded.any { it.type == "note" && it.targetId == note.id && it.dateKey == noteDate }
                if (!exists) {
                    val noteTitle = note.title.ifBlank { "Catatan" }
                    val descSuffix = note.body.trim().takeIf { it.isNotBlank() }?.replace("\n", " ")?.take(80)?.let { " · $it" } ?: ""
                    val notif = NotificationItem(
                        id = ++seed,
                        title = "Pengingat Catatan",
                        message = "$noteTitle ($noteTime)$descSuffix",
                        timestamp = triggerAt,
                        isRead = false,
                        type = "note",
                        targetId = note.id,
                        dateKey = noteDate
                    )
                    newlyAdded.add(notif)
                    ReminderScheduler.showSystemNotification(
                        getApplication(),
                        ReminderScheduler.requestCodeFor("note", note.id),
                        notif.title,
                        notif.message
                    )
                }
            }
        }

        if (current.introSeen || current.sleepSchedule.updatedAtMillis > 0L) {
            val sleepCfg = current.sleepSchedule
            val todayKey = CMRDefaults.toDateKey(Date(nowMillis))
            val minAnchor = maxOf(nowMillis - lookbackWindowMs, sleepCfg.updatedAtMillis)

            ReminderScheduler.computeTodaySleepOccurrenceMillis(sleepCfg.bedtime, sleepCfg.days, nowMillis)?.let { bedMillis ->
                if (bedMillis in minAnchor..nowMillis) {
                    val remKey = CMRDefaults.reminderKey(ReminderScheduler.TYPE_SLEEP_BEDTIME, null, todayKey)
                    val exists = remKey in dismissedSet ||
                        current.notifications.any { it.type == ReminderScheduler.TYPE_SLEEP_BEDTIME && it.dateKey == todayKey } ||
                        newlyAdded.any { it.type == ReminderScheduler.TYPE_SLEEP_BEDTIME && it.dateKey == todayKey }
                    if (!exists) {
                        val notif = NotificationItem(
                            id = ++seed,
                            title = "Waktunya Tidur (${sleepCfg.bedtime})",
                            message = "Lepaskan hari ini dan istirahat cukup. Jadwal bangunmu pukul ${sleepCfg.wakeTime}.",
                            timestamp = bedMillis,
                            isRead = false,
                            type = ReminderScheduler.TYPE_SLEEP_BEDTIME,
                            targetId = null,
                            dateKey = todayKey
                        )
                        newlyAdded.add(notif)
                        ReminderScheduler.showSystemNotification(
                            context = getApplication(),
                            notificationId = ReminderScheduler.NOTIF_ID_SLEEP_BEDTIME,
                            title = notif.title,
                            message = notif.message,
                            openRoute = ReminderScheduler.ROUTE_JAM_TIDUR
                        )
                    }
                }
            }

            ReminderScheduler.computeTodaySleepOccurrenceMillis(sleepCfg.wakeTime, sleepCfg.days, nowMillis)?.let { wakeMillis ->
                if (wakeMillis in minAnchor..nowMillis) {
                    val remKey = CMRDefaults.reminderKey(ReminderScheduler.TYPE_SLEEP_WAKE, null, todayKey)
                    val exists = remKey in dismissedSet ||
                        current.notifications.any { it.type == ReminderScheduler.TYPE_SLEEP_WAKE && it.dateKey == todayKey } ||
                        newlyAdded.any { it.type == ReminderScheduler.TYPE_SLEEP_WAKE && it.dateKey == todayKey }
                    if (!exists) {
                        val notif = NotificationItem(
                            id = ++seed,
                            title = "Waktunya Bangun · Bagaimana tidurmu?",
                            message = "Sudah pukul ${sleepCfg.wakeTime}. Ketuk notifikasi ini untuk mencatat kualitas tidurmu.",
                            timestamp = wakeMillis,
                            isRead = false,
                            type = ReminderScheduler.TYPE_SLEEP_WAKE,
                            targetId = null,
                            dateKey = todayKey
                        )
                        newlyAdded.add(notif)
                        ReminderScheduler.showSystemNotification(
                            context = getApplication(),
                            notificationId = ReminderScheduler.NOTIF_ID_SLEEP_WAKE,
                            title = notif.title,
                            message = notif.message,
                            openSheet = ReminderScheduler.SHEET_SLEEP_QUALITY,
                            openRoute = ReminderScheduler.ROUTE_JAM_TIDUR
                        )
                    }
                }
            }
        }

        if (newlyAdded.isNotEmpty()) {
            _state.update { s ->
                val merged = (newlyAdded + s.notifications).sortedByDescending { it.timestamp }
                s.copy(
                    notifications = merged,
                    unreadNotifications = merged.count { !it.isRead }
                )
            }
            persist()
        }
    }

    fun openIntro() {
        _isReopeningIntro.value = _state.value.introSeen
        _state.update { it.copy(introSeen = false) }
    }

    fun dismissReopenedIntro() {
        _isReopeningIntro.value = false
        _state.update { it.copy(introSeen = true) }
    }

    fun dismissTutorial(sessionKey: String) {
        _state.update { current ->
            if (current.seenTutorials.contains(sessionKey)) current
            else current.copy(seenTutorials = current.seenTutorials + sessionKey)
        }
        persist()
    }

    fun resetTutorials() {
        _state.update { it.copy(seenTutorials = emptyList()) }
        persist()
        showToast("Petunjuk sesi akan ditampilkan kembali pada setiap layar")
    }

    fun clearWelcomeTransition() {
        _welcomeTransition.value = null
    }

    fun currentUserUid(): String? = currentFirebaseUser()?.uid

    fun updateProfileBanner(bannerId: String) {
        val uid = currentFirebaseUser()?.uid
        val snap = _state.value
        _state.update { s ->
            val updatedCourses = if (uid != null) {
                s.courses.map { c ->
                    val nextBanners = c.memberBanners + (uid to bannerId)
                    val nextPhotos = if (!s.userPhotoUrl.isNullOrBlank()) c.memberPhotos + (uid to s.userPhotoUrl) else c.memberPhotos
                    c.copy(memberBanners = nextBanners, memberPhotos = nextPhotos)
                }
            } else s.courses
            s.copy(profileBannerId = bannerId, courses = updatedCourses)
        }
        persist()
        if (uid != null) {
            val remoteClassIds = snap.courses.mapNotNull { it.remoteId }
            viewModelScope.launch {
                remoteClassIds.forEach { classId ->
                    classRepository.updateMemberProfileCard(
                        classId = classId,
                        uid = uid,
                        displayName = snap.userName,
                        photoUrl = snap.userPhotoUrl,
                        bannerId = bannerId
                    )
                }
            }
        }
        showToast(if (snap.language == "en") "Profile card banner updated!" else "Banner kartu profil diperbarui!")
    }

    fun toggleClassMemberAdmin(courseId: Long, targetUid: String, makeAdmin: Boolean) {
        val snap = _state.value
        val course = snap.courses.find { it.id == courseId } ?: return
        val myUid = currentFirebaseUser()?.uid
        if (!course.isUserAdmin(myUid)) {
            showToast(if (snap.language == "en") "Only class admins can manage roles" else "Hanya admin kelas yang dapat mengatur peran anggota")
            return
        }
        if (targetUid == course.creatorUid) {
            showToast(if (snap.language == "en") "Circle founder remains Admin Circle" else "Pembuat circle tetap menjadi Admin Circle")
            return
        }
        val nextAdmins = if (makeAdmin) {
            (course.adminUids + targetUid).distinct()
        } else {
            course.adminUids.filterNot { it == targetUid }
        }
        _state.update { s ->
            s.copy(courses = s.courses.map { if (it.id == courseId) it.copy(adminUids = nextAdmins) else it })
        }
        persist()
        val remoteId = course.remoteId
        if (!remoteId.isNullOrBlank()) {
            viewModelScope.launch {
                classRepository.updateMemberAdminRole(remoteId, targetUid, makeAdmin)
            }
        }
        val targetName = course.memberNames[targetUid] ?: "Member"
        showToast(
            if (makeAdmin) "$targetName diangkat menjadi Admin Circle"
            else "$targetName diubah menjadi Member"
        )
    }

    fun updateCourseCardTheme(courseId: Long, themeId: String) {
        val snap = _state.value
        val course = snap.courses.find { it.id == courseId } ?: return
        if (!course.isUserAdmin(currentUserUid())) {
            showToast(if (snap.language == "en") "Only Admin Circle can change class card theme" else "Hanya Admin Circle yang dapat mengganti tema kartu kelas")
            return
        }
        _state.update { s ->
            s.copy(courses = s.courses.map { if (it.id == courseId) it.copy(cardThemeId = themeId) else it })
        }
        persist()
        val remoteId = course.remoteId
        if (!remoteId.isNullOrBlank()) {
            viewModelScope.launch {
                classRepository.updateClassCardTheme(remoteId, themeId)
            }
        }
        showToast(if (snap.language == "en") "Class card theme updated!" else "Desain kartu kelas diperbarui!")
    }

    // ─── Circle Kelas Power Features: Polling, Brankas Materi, Fokus Bareng & Class Pulse ───

    fun addClassPoll(courseId: Long, question: String, optionTexts: List<String>) {
        val cleanQuestion = question.trim()
        val cleanOptions = optionTexts.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(4)
        if (cleanQuestion.isBlank() || cleanOptions.size < 2) {
            showToast("Isi pertanyaan & minimal 2 pilihan polling")
            return
        }
        val snap = _state.value
        val uid = currentUserUid()
        val pollId = System.currentTimeMillis()
        val newPoll = ClassPollItem(
            id = pollId,
            courseId = courseId,
            question = cleanQuestion,
            options = cleanOptions.mapIndexed { idx, txt ->
                ClassPollOption(id = "opt_${pollId}_$idx", text = txt, voterUids = emptyList())
            },
            createdByName = snap.userName.ifBlank { "Anggota" },
            createdByUid = uid,
            isClosed = false,
            createdAt = pollId
        )
        _state.update { s -> s.copy(classPolls = listOf(newPoll) + s.classPolls) }
        persist()
        showToast("Polling cepat kelas berhasil dibuat!")
    }

    fun voteClassPoll(pollId: Long, optionId: String) {
        val uid = currentUserUid() ?: "local_self"
        _state.update { s ->
            s.copy(
                classPolls = s.classPolls.map { poll ->
                    if (poll.id != pollId || poll.isClosed) poll
                    else {
                        val updatedOptions = poll.options.map { opt ->
                            val withoutMe = opt.voterUids.filterNot { it == uid }
                            if (opt.id == optionId) {
                                // Toggle off if already selected, else vote this option
                                val alreadyVotedThis = uid in opt.voterUids
                                opt.copy(voterUids = if (alreadyVotedThis) withoutMe else withoutMe + uid)
                            } else {
                                opt.copy(voterUids = withoutMe)
                            }
                        }
                        poll.copy(options = updatedOptions)
                    }
                }
            )
        }
        persist()
    }

    fun deleteClassPoll(pollId: Long) {
        val snap = _state.value
        val poll = snap.classPolls.find { it.id == pollId } ?: return
        val course = snap.courses.find { it.id == poll.courseId }
        if (course != null && !course.isUserAdmin(currentUserUid())) {
            showToast("Hanya Admin kelas yang dapat menghapus polling")
            return
        }
        _state.update { s -> s.copy(classPolls = s.classPolls.filterNot { it.id == pollId }) }
        persist()
        showToast("Polling kelas dihapus")
    }

    fun addClassResource(courseId: Long, title: String, rawUrl: String, category: String) {
        val cleanTitle = title.trim()
        val cleanUrl = rawUrl.trim().let { u ->
            if (u.isNotBlank() && !u.startsWith("http://", ignoreCase = true) && !u.startsWith("https://", ignoreCase = true)) {
                "https://$u"
            } else u
        }
        if (cleanTitle.isBlank() || cleanUrl.isBlank()) {
            showToast("Judul dan tautan materi wajib diisi")
            return
        }
        val snap = _state.value
        val newRes = ClassResourceItem(
            id = System.currentTimeMillis(),
            courseId = courseId,
            title = cleanTitle,
            url = cleanUrl,
            category = category.ifBlank { "Drive" },
            addedByName = snap.userName.ifBlank { "Anggota" },
            createdAt = System.currentTimeMillis()
        )
        _state.update { s -> s.copy(classResources = listOf(newRes) + s.classResources) }
        persist()
        showToast("Materi tersimpan ke Brankas Kelas!")
    }

    fun deleteClassResource(resourceId: Long) {
        val snap = _state.value
        val res = snap.classResources.find { it.id == resourceId } ?: return
        val course = snap.courses.find { it.id == res.courseId }
        if (course != null && !course.isUserAdmin(currentUserUid())) {
            showToast("Hanya Admin kelas yang dapat menghapus materi dari brankas")
            return
        }
        _state.update { s -> s.copy(classResources = s.classResources.filterNot { it.id == resourceId }) }
        persist()
        showToast("Materi dihapus dari Brankas")
    }

    fun joinOrToggleClassFocus(courseId: Long, topic: String, openFocusHub: Boolean = true) {
        val snap = _state.value
        val course = snap.courses.find { it.id == courseId } ?: return
        val uid = currentUserUid() ?: "local_self"
        val isCurrentlyIn = course.activeFocusUids.containsKey(uid)
        val cleanTopic = topic.trim().ifBlank { "Fokus Bareng · ${course.name}" }
        val nextActive = !isCurrentlyIn || openFocusHub

        _state.update { s ->
            s.copy(
                courses = s.courses.map { c ->
                    if (c.id != courseId) c
                    else {
                        val nextMap = if (nextActive) {
                            c.activeFocusUids + (uid to System.currentTimeMillis())
                        } else {
                            c.activeFocusUids - uid
                        }
                        c.copy(
                            activeFocusUids = nextMap,
                            activeFocusTopic = if (nextActive) cleanTopic else c.activeFocusTopic
                        )
                    }
                },
                studySchedule = if (nextActive) {
                    s.studySchedule.copy(subject = cleanTopic.take(48))
                } else s.studySchedule
            )
        }
        persist()
        val remoteId = course.remoteId
        if (!remoteId.isNullOrBlank() && uid != "local_self") {
            viewModelScope.launch {
                classRepository.toggleClassFocusPresence(remoteId, uid, nextActive, cleanTopic)
            }
        }
        if (nextActive && openFocusHub) {
            showToast("Bergabung di Sesi Fokus Bareng ${course.name}!")
            _focusHubTab.value = FocusHubTab.POMODORO
            navigateToTab(MainTab.Fokus)
        } else if (!nextActive) {
            showToast("Keluar dari sesi fokus bareng kelas")
        }
    }

    fun sendClassCheer(courseId: Long) {
        val snap = _state.value
        val course = snap.courses.find { it.id == courseId } ?: return
        _state.update { s ->
            s.copy(
                courses = s.courses.map { c ->
                    if (c.id == courseId) c.copy(classCheersCount = c.classCheersCount + 1) else c
                }
            )
        }
        persist()
        val remoteId = course.remoteId
        if (!remoteId.isNullOrBlank()) {
            viewModelScope.launch {
                classRepository.incrementClassCheer(remoteId)
            }
        }
        showToast("Semangat terkirim untuk seluruh anggota ${course.name}! ✨")
    }

    fun openLoginFromGuest() {
        _state.update { it.copy(authCompleted = false) }
        persist()
    }

    fun continueAsGuestFromLogin() {
        val prev = _state.value
        _state.update {
            it.copy(
                authCompleted = true,
                authProvider = "guest",
                isLoggedIn = false
            )
        }
        persist()
        if (prev.introSeen) {
            _welcomeTransition.value = WelcomeTransitionState(
                userName = prev.userName,
                isGoogleAccount = false,
                authProvider = "guest"
            )
        }
    }

    fun handleManualAuthSuccess(
        displayName: String,
        email: String,
        firebaseUid: String? = null
    ) {
        val prev = _state.value
        val safeName = displayName.trim().ifBlank { "Pengguna" }
        _state.update {
            it.copy(
                userName = safeName,
                userEmail = email.trim(),
                isLoggedIn = true,
                authCompleted = true,
                authProvider = "manual"
            )
        }
        persist()
        if (firebaseUid != null) {
            startClassSync(firebaseUid)
            startUserDataSync(firebaseUid)
            viewModelScope.launch {
                userRepository.upsertUserProfile(
                    uid = firebaseUid,
                    displayName = safeName,
                    email = email.trim(),
                    photoUrl = null
                )
            }
        }
        if (prev.introSeen) {
            _welcomeTransition.value = WelcomeTransitionState(
                userName = safeName,
                isGoogleAccount = false,
                authProvider = "manual"
            )
        }
    }

    fun completeOnboarding(showWelcomeAnimation: Boolean = false) {
        _isReopeningIntro.value = false
        val snap = _state.value
        _state.update { it.copy(introSeen = true, authCompleted = true) }
        persist()
        closeSheet()
        ReminderScheduler.rescheduleAll(getApplication(), _state.value)
        if (showWelcomeAnimation) {
            _welcomeTransition.value = WelcomeTransitionState(
                userName = snap.userName,
                isGoogleAccount = snap.authProvider == "google",
                authProvider = snap.authProvider
            )
        } else {
            showToast("Selamat datang di Capydence!")
        }
    }

    fun handleGoogleSignInSuccess(
        user: FirebaseUser,
        isSilent: Boolean = false,
        fromLoginGate: Boolean = false
    ) {
        _classError.value = null
        _isReopeningIntro.value = false
        val prevSnapshot = _state.value
        val wasGuest = !prevSnapshot.isLoggedIn
        val guestEvents = if (wasGuest) prevSnapshot.events.filter(::isCloudSyncedPersonalEvent) else emptyList()
        val guestTasks = if (wasGuest) prevSnapshot.tasks else emptyList()
        val guestNotes = if (wasGuest) prevSnapshot.notes.filter { it.remoteClassId == null && it.courseId == null } else emptyList()
        val hasGuestRhythm = wasGuest && (
            prevSnapshot.sleepLogs.isNotEmpty() ||
                prevSnapshot.studySessions.isNotEmpty() ||
                prevSnapshot.sleepSchedule.updatedAtMillis > 0L
            )
        if (guestEvents.isNotEmpty()) pendingGuestEventIds.addAll(guestEvents.map { it.id })
        if (guestTasks.isNotEmpty()) pendingGuestTaskIds.addAll(guestTasks.map { it.id })
        if (guestNotes.isNotEmpty()) pendingGuestNoteIds.addAll(guestNotes.map { it.id })

        val safeName = user.displayName?.trim()?.ifBlank { "Pengguna" } ?: "Pengguna"
        // If signing in from the Login Gate before seeing onboarding, keep introSeen = false
        // so the user goes smoothly to the fingerprint Onboarding screen first!
        val nextIntroSeen = if (fromLoginGate && !prevSnapshot.introSeen) false else true
        _state.update {
            it.copy(
                userName = safeName,
                userEmail = user.email,
                userPhotoUrl = user.photoUrl?.toString(),
                isLoggedIn = true,
                authCompleted = true,
                authProvider = "google",
                introSeen = nextIntroSeen
            )
        }
        persist()
        if (!isSilent && nextIntroSeen) {
            _welcomeTransition.value = WelcomeTransitionState(
                userName = safeName,
                isGoogleAccount = true,
                authProvider = "google"
            )
            val guestItemsCount = guestEvents.size + guestTasks.size + guestNotes.size
            if (guestItemsCount > 0) {
                showToast("Menyinkronkan $guestItemsCount data lokal ke akun Google")
            }
        }
        startClassSync(user.uid)
        startUserDataSync(user.uid)

        val pendingCode = _pendingInviteCode.value
        if (!pendingCode.isNullOrBlank()) {
            joinOrCreateClass(name = "", code = pendingCode)
        }

        viewModelScope.launch {
            userRepository.upsertUserProfile(
                uid = user.uid,
                displayName = safeName,
                email = user.email,
                photoUrl = user.photoUrl?.toString()
            )
            guestEvents.forEach { ev ->
                val res = userRepository.savePersonalEvent(user.uid, ev)
                if (res.isFailure) pendingGuestEventIds.remove(ev.id)
            }
            guestTasks.forEach { task ->
                val res = userRepository.savePersonalTask(user.uid, task)
                if (res.isFailure) pendingGuestTaskIds.remove(task.id)
            }
            guestNotes.forEach { note ->
                val res = userRepository.savePersonalNote(user.uid, note)
                if (res.isFailure) pendingGuestNoteIds.remove(note.id)
            }
            if (hasGuestRhythm) {
                userRepository.saveRhythmSummary(
                    uid = user.uid,
                    sleepSchedule = prevSnapshot.sleepSchedule,
                    studySchedule = prevSnapshot.studySchedule,
                    sleepLogs = prevSnapshot.sleepLogs,
                    studySessions = prevSnapshot.studySessions
                )
            }
        }
    }

    fun signOut(activity: Activity) {
        stopClassSync(clearRemoteData = true)
        stopUserDataSync(clearPersonalCloudData = true)
        val credentialManager = CredentialManager.create(activity)
        AuthManager.signOut(credentialManager, viewModelScope) {
            _state.update {
                it.copy(
                    userName = "Pengguna",
                    userEmail = null,
                    userPhotoUrl = null,
                    isLoggedIn = false,
                    authCompleted = false,
                    authProvider = "guest"
                )
            }
            persist()
            showToast("Berhasil keluar dari akun")
        }
    }

    private fun syncActiveSessionList(
        sessions: List<AgentChatSession>,
        sessionId: String,
        messages: List<AgentMessageItem>
    ): List<AgentChatSession> {
        if (messages.isEmpty()) return sessions
        val firstUserText = messages.firstOrNull { it.role == "user" }?.text?.trim().orEmpty()
        val autoTitle = firstUserText
            .replace("\n", " ")
            .take(42)
            .ifBlank { "Obrolan Jadwal Capi AI" }
        val nowMs = System.currentTimeMillis()
        val existingIdx = sessions.indexOfFirst { it.id == sessionId }
        val updatedSession = AgentChatSession(
            id = sessionId,
            title = if (existingIdx >= 0 && sessions[existingIdx].title.isNotBlank()) sessions[existingIdx].title else autoTitle,
            updatedAt = nowMs,
            messages = messages.takeLast(40)
        )
        val filtered = sessions.filterNot { it.id == sessionId }
        return (listOf(updatedSession) + filtered).take(25)
    }

    private var userModifiedAgentSessionsLocally = false

    fun startNewAgentSession() {
        userModifiedAgentSessionsLocally = true
        val snap = _state.value
        val updatedSessions = if (snap.agentMessages.isNotEmpty()) {
            val sid = snap.activeAgentSessionId ?: java.util.UUID.randomUUID().toString()
            syncActiveSessionList(snap.agentSessions, sid, snap.agentMessages)
        } else {
            snap.agentSessions
        }
        val newSessionId = java.util.UUID.randomUUID().toString()
        _state.update {
            it.copy(
                agentMessages = emptyList(),
                agentSessions = updatedSessions,
                activeAgentSessionId = newSessionId
            )
        }
        persist()
        currentFirebaseUser()?.let { user ->
            viewModelScope.launch { userRepository.clearAgentMessages(user.uid) }
        }
    }

    fun selectAgentSession(sessionId: String) {
        val snap = _state.value
        val synced = if (snap.agentMessages.isNotEmpty()) {
            val currentSid = snap.activeAgentSessionId ?: java.util.UUID.randomUUID().toString()
            syncActiveSessionList(snap.agentSessions, currentSid, snap.agentMessages)
        } else {
            snap.agentSessions
        }
        val target = synced.find { it.id == sessionId } ?: return
        _state.update {
            it.copy(
                agentMessages = target.messages,
                agentSessions = synced,
                activeAgentSessionId = target.id
            )
        }
        persist()
    }

    fun deleteAgentSession(sessionId: String) {
        userModifiedAgentSessionsLocally = true
        var deletedWasActive = false
        _state.update { snap ->
            val remaining = snap.agentSessions.filterNot { it.id == sessionId }
            val wasActive = snap.activeAgentSessionId == sessionId
            deletedWasActive = wasActive
            snap.copy(
                agentSessions = remaining,
                agentMessages = if (wasActive) emptyList() else snap.agentMessages,
                activeAgentSessionId = if (wasActive) java.util.UUID.randomUUID().toString() else snap.activeAgentSessionId
            )
        }
        persist()
        if (deletedWasActive) {
            currentFirebaseUser()?.let { user ->
                viewModelScope.launch { userRepository.clearAgentMessages(user.uid) }
            }
        }
    }

    private suspend fun compressImageUriToJpegBytes(uriString: String): ByteArray? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = getApplication<Application>().contentResolver
            val uri = uriString.toUri()
            val rawBytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching null
            val opts = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            android.graphics.BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, opts)
            var sampleSize = 1
            val maxDim = 1024
            while (opts.outWidth / sampleSize > maxDim || opts.outHeight / sampleSize > maxDim) {
                sampleSize *= 2
            }
            val decodeOpts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bmp = android.graphics.BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, decodeOpts)
                ?: return@runCatching null
            val out = java.io.ByteArrayOutputStream()
            bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 80, out)
            bmp.recycle()
            out.toByteArray()
        }.getOrNull()
    }

    fun sendAgentPrompt(userPrompt: String, imageUri: String? = null) {
        val cleanPrompt = userPrompt.trim()
        if (cleanPrompt.isBlank() && imageUri.isNullOrBlank()) return
        val effectivePrompt = cleanPrompt.ifBlank {
            if (_state.value.language == "en") {
                "Read this schedule/task image and organize it into my calendar."
            } else {
                "Baca gambar jadwal/tugas ini dan susun ke dalam agendaku."
            }
        }
        val historyBefore = _state.value.agentMessages
        val sessionId = _state.value.activeAgentSessionId ?: java.util.UUID.randomUUID().toString()
        val userMsg = AgentMessageItem(
            role = "user",
            text = effectivePrompt,
            imageUri = imageUri
        )
        _state.update { snap ->
            val nextMsgs = snap.agentMessages + userMsg
            snap.copy(
                agentMessages = nextMsgs,
                activeAgentSessionId = sessionId,
                agentSessions = syncActiveSessionList(snap.agentSessions, sessionId, nextMsgs)
            )
        }
        _agentGenerating.value = true
        persist()

        val signedInUid = currentFirebaseUser()?.uid
        if (signedInUid != null) {
            viewModelScope.launch {
                userRepository.saveAgentMessage(signedInUid, userMsg)
            }
        }

        viewModelScope.launch {
            val snapshot = _state.value
            val todayKey = CMRDefaults.toDateKey()
            val effectiveMood = if (snapshot.dailyMoodDate == todayKey) snapshot.dailyMood else "Stabil"
            val prayerContext = if (snapshot.prayerReminderEnabled) {
                com.example.util.PrayerTimesCalculator.calculateForState(snapshot).toPromptSummary()
            } else {
                ""
            }
            val imageBytes = if (!imageUri.isNullOrBlank()) {
                compressImageUriToJpegBytes(imageUri)
            } else null

            val result = agentService.planAgenda(
                userPrompt = effectivePrompt,
                currentEvents = snapshot.events,
                currentTasks = snapshot.tasks,
                conversationHistory = historyBefore,
                classAssignments = snapshot.classAssignments,
                sleepSchedule = snapshot.sleepSchedule,
                timezone = snapshot.timezone,
                dailyMood = effectiveMood,
                prayerTimesContext = prayerContext,
                language = snapshot.language,
                attachedImageBytes = imageBytes
            )
            val modelMsg = AgentMessageItem(
                role = "model",
                text = result.replyMessage,
                suggestedEvents = result.suggestedEvents,
                suggestedTasks = result.suggestedTasks,
                isOfflineFallback = result.isOfflineFallback,
                modelUsed = result.modelUsed,
                fallbackReason = result.fallbackReason
            )
            _state.update { snap ->
                val nextMsgs = snap.agentMessages + modelMsg
                snap.copy(
                    agentMessages = nextMsgs,
                    activeAgentSessionId = sessionId,
                    agentSessions = syncActiveSessionList(snap.agentSessions, sessionId, nextMsgs)
                )
            }
            _agentGenerating.value = false
            persist()
            currentFirebaseUser()?.let { user ->
                userRepository.saveAgentMessage(user.uid, modelMsg)
            }
        }
    }

    fun applyAgentAgenda(
        messageId: String,
        selectedEventIds: Set<Long>? = null,
        selectedTaskIds: Set<Long>? = null
    ) {
        val currentState = _state.value
        val msg = currentState.agentMessages.find { it.id == messageId } ?: return
        if (msg.applied) return

        val chosenEvents = if (selectedEventIds == null) {
            msg.suggestedEvents
        } else {
            msg.suggestedEvents.filter { it.id in selectedEventIds }
        }
        val chosenTasks = if (selectedTaskIds == null) {
            msg.suggestedTasks
        } else {
            msg.suggestedTasks.filter { it.id in selectedTaskIds }
        }
        if (chosenEvents.isEmpty() && chosenTasks.isEmpty()) {
            showToast("Pilih minimal 1 agenda atau tugas untuk diterapkan")
            return
        }

        val baseEventId = maxOf(
            System.currentTimeMillis(),
            (currentState.events.maxOfOrNull { it.id } ?: 0L) + 1L
        )
        val baseTaskId = maxOf(
            System.currentTimeMillis() + 1000L,
            (currentState.tasks.maxOfOrNull { it.id } ?: 0L) + 1L
        )
        val existingById = currentState.events.associateBy { it.id }
        val replacedUpdates = mutableMapOf<Long, CalendarEventItem>()
        val eventsToAddRaw = mutableListOf<CalendarEventItem>()

        chosenEvents.forEach { ev ->
            val targetId = ev.replacesEventId
            val existingTarget = targetId?.let { existingById[it] }
            if (existingTarget != null && existingTarget.remoteClassId == null) {
                replacedUpdates[existingTarget.id] = existingTarget.copy(
                    title = ev.title.ifBlank { existingTarget.title },
                    date = ev.date.ifBlank { existingTarget.date },
                    time = ev.time.ifBlank { existingTarget.time },
                    end = ev.end.ifBlank { existingTarget.end },
                    location = ev.location.ifBlank { existingTarget.location },
                    type = ev.type.ifBlank { existingTarget.type },
                    replacesEventId = null
                )
            } else {
                eventsToAddRaw.add(ev.copy(replacesEventId = null))
            }
        }

        val newEvents = eventsToAddRaw.mapIndexed { idx, ev ->
            ev.copy(id = baseEventId + idx)
        }
        val newTasks = chosenTasks.mapIndexed { idx, task ->
            task.copy(id = baseTaskId + idx)
        }

        _state.update { current ->
            val updatedMessages = current.agentMessages.map {
                if (it.id == messageId) it.copy(applied = true) else it
            }
            val updatedExistingEvents = current.events.map { existing ->
                replacedUpdates[existing.id] ?: existing
            }
            current.copy(
                events = updatedExistingEvents + newEvents,
                tasks = current.tasks + newTasks,
                agentMessages = updatedMessages
            )
        }
        persist()
        val allAffectedEvents = replacedUpdates.values.toList() + newEvents
        currentFirebaseUser()?.let { user ->
            viewModelScope.launch {
                userRepository.markAgentMessageApplied(user.uid, messageId)
                allAffectedEvents.forEach { userRepository.savePersonalEvent(user.uid, it) }
                newTasks.forEach { userRepository.savePersonalTask(user.uid, it) }
            }
        }
        if (_state.value.notificationsEnabled) {
            allAffectedEvents.forEach { ReminderScheduler.scheduleEventReminder(getApplication(), it) }
            newTasks.forEach { ReminderScheduler.scheduleTaskReminder(getApplication(), it) }
            syncDueReminders()
        }
        val toastText = if (replacedUpdates.isNotEmpty()) {
            "Agenda Capi AI diterapkan: ${replacedUpdates.size} digeser, +${newEvents.size} baru, +${newTasks.size} tugas"
        } else {
            "Agenda Capi AI diterapkan: +${newEvents.size} jadwal, +${newTasks.size} tugas"
        }
        showToast(toastText)
    }

    fun isCustomGeminiApiKeyActive(): Boolean {
        return _customGeminiApiKeyActive.value
    }

    fun getRuntimeGeminiApiKey(): String {
        return AgendaAgentService.getRuntimeApiKey(getApplication()).orEmpty()
    }

    fun saveRuntimeGeminiApiKey(apiKey: String) {
        val cleaned = apiKey.trim()
        AgendaAgentService.saveRuntimeApiKey(getApplication(), cleaned)
        _customGeminiApiKeyActive.value = agentService.isDirectApiKeyConfigured()
        if (cleaned.isNotBlank()) {
            showToast("Gemini API Key tersimpan. Capi AI menggunakan Direct API.")
        } else {
            showToast("Gemini API Key dihapus. Capi AI memakai fallback Firebase AI Logic.")
        }
    }

    fun getFirebaseDiagnostics(): FirebaseDiagnosticsInfo {
        val app = getApplication<Application>()
        val isInit = runCatching { FirebaseApp.getApps(app).isNotEmpty() }.getOrDefault(false)
        val dbId = runCatching { app.getString(R.string.firestore_database_id).trim() }
            .getOrDefault("(default)")
            .ifBlank { "(default)" }
        val primaryModel = runCatching { app.getString(R.string.taurus_primary_model).trim() }
            .getOrDefault("gemini-3.8-flash")
            .ifBlank { "gemini-3.8-flash" }
        val fallbackModel = runCatching { app.getString(R.string.taurus_fallback_model).trim() }
            .getOrDefault("gemini-3.5-flash-lite")
            .ifBlank { "gemini-3.5-flash-lite" }
        return FirebaseDiagnosticsInfo(
            isFirebaseInitialized = isInit,
            isSignedIn = currentFirebaseUser() != null || _state.value.isLoggedIn,
            appCheckStatus = AppCheckDiagnostics.lastStatus,
            firestoreDatabaseId = dbId,
            primaryAiModel = primaryModel,
            fallbackAiModel = fallbackModel,
            isDirectApiKeyActive = _customGeminiApiKeyActive.value
        )
    }

    fun clearAgentHistory() {
        userModifiedAgentSessionsLocally = true
        val freshSessionId = java.util.UUID.randomUUID().toString()
        _state.update {
            it.copy(
                agentMessages = emptyList(),
                agentSessions = emptyList(),
                activeAgentSessionId = freshSessionId
            )
        }
        persist()
        currentFirebaseUser()?.let { user ->
            viewModelScope.launch {
                userRepository.clearAgentMessages(user.uid)
            }
        }
        showToast("Riwayat Capi AI telah dibersihkan")
    }

    private fun currentFirebaseUser(): FirebaseUser? = try {
        Firebase.auth.currentUser
    } catch (_: Exception) {
        null
    }

    private fun friendlyClassError(err: Throwable): String {
        val msg = err.message.orEmpty()
        return when {
            err is IllegalArgumentException || err is NoSuchElementException || err is IllegalStateException ->
                msg.ifBlank { "Data kelas tidak valid." }
            msg.contains("PERMISSION_DENIED", ignoreCase = true) ->
                "Akses ditolak. Pastikan Anda sudah masuk akun Google yang benar."
            msg.contains("UNAVAILABLE", ignoreCase = true) || msg.contains("network", ignoreCase = true) ->
                "Koneksi bermasalah. Periksa internet Anda dan coba lagi."
            else -> msg.ifBlank { "Terjadi kesalahan saat menyinkronkan kelas." }
        }
    }

    private fun startClassSync(uid: String) {
        if (activeObservedUid == uid && classesListenerJob?.isActive == true) return
        stopClassSync(clearRemoteData = false)
        activeObservedUid = uid

        classesListenerJob = viewModelScope.launch {
            classRepository.observeUserClasses(uid)
                .catch { e ->
                    showToast("Sinkronisasi kelas terkendala: ${friendlyClassError(e)}")
                }
                .collect { rooms ->
                    reconcileRemoteClasses(rooms, uid)
                }
        }
    }

    private fun stopClassSync(clearRemoteData: Boolean) {
        classesListenerJob?.cancel()
        classesListenerJob = null
        classSubItemJobs.values.forEach { it.cancel() }
        classSubItemJobs.clear()
        activeObservedUid = null

        if (clearRemoteData) {
            val prev = _state.value
            val remoteClassIds = prev.courses.mapNotNull { it.remoteId }.toSet()
            val removedCourseLocalIds = prev.courses.filter { it.remoteId != null }.map { it.id }.toSet()
            val removedAssignmentIds = prev.classAssignments.filter {
                it.remoteClassId != null || it.courseId in removedCourseLocalIds
            }.map { it.id }.toSet()
            val removedEventIds = prev.events.filter { it.remoteClassId != null }.map { it.id }.toSet()

            removedAssignmentIds.forEach { ReminderScheduler.cancelClassAssignmentReminder(getApplication(), it) }
            removedEventIds.forEach { ReminderScheduler.cancelEventReminder(getApplication(), it) }

            _state.update { s ->
                s.copy(
                    courses = s.courses.filter { it.remoteId == null },
                    classAssignments = s.classAssignments.filter {
                        it.remoteClassId == null && it.courseId !in removedCourseLocalIds
                    },
                    classSchedules = s.classSchedules.filter {
                        it.remoteClassId == null && it.courseId !in removedCourseLocalIds
                    },
                    events = s.events.filter { it.remoteClassId == null },
                    notes = s.notes.filter { it.remoteClassId !in remoteClassIds && it.remoteClassId == null }
                )
            }
            if (_selectedCourseId.value in removedCourseLocalIds) {
                _selectedCourseId.value = null
            }
            persist()
        }
    }

    private fun upsertRemoteCourseIntoState(room: RemoteClassRoom): CourseItem {
        var resolved: CourseItem? = null
        _state.update { s ->
            val usedIds = s.courses.map { it.id }.toMutableSet()
            val existing = s.courses.find {
                it.remoteId == room.classId || (it.remoteId == null && it.code.equals(room.code, ignoreCase = true))
            }
            val stableId = existing?.id ?: generateUniqueId(room.localId, room.classId, usedIds)
            val course = room.toCourseItem().copy(id = stableId)
            resolved = course
            val filtered = s.courses.filterNot {
                it.id == stableId || it.remoteId == room.classId || (it.remoteId == null && it.code.equals(room.code, ignoreCase = true))
            }
            s.copy(courses = filtered + course)
        }
        persist()
        return resolved ?: room.toCourseItem()
    }

    private fun reconcileRemoteClasses(rooms: List<RemoteClassRoom>, uid: String) {
        val activeRemoteIds = rooms.map { it.classId }.toSet()

        // Cancel & remove listeners for classes user left or that were deleted
        val removedRemoteIds = classSubItemJobs.keys.filter { it !in activeRemoteIds }
        removedRemoteIds.forEach { rId ->
            classSubItemJobs.remove(rId)?.cancel()
        }

        _state.update { s ->
            val usedIds = mutableSetOf<Long>()
            val existingByRemoteId = s.courses.mapNotNull { c -> c.remoteId?.let { it to c } }.toMap()
            val remoteCourses = rooms.map { room ->
                val existing = existingByRemoteId[room.classId]
                    ?: s.courses.find { it.remoteId == null && it.code.equals(room.code, ignoreCase = true) }
                val stableId = existing?.id?.takeIf { it !in usedIds }
                    ?: generateUniqueId(room.localId, room.classId, usedIds)
                usedIds.add(stableId)
                val mapped = room.toCourseItem().copy(id = stableId)
                if (existing != null && mapped.cardThemeId == "class_blueprint" && existing.cardThemeId.isNotBlank() && existing.cardThemeId != "class_blueprint") {
                    mapped.copy(cardThemeId = existing.cardThemeId)
                } else mapped
            }
            val localOnlyCourses = s.courses.filter { c ->
                c.remoteId == null && rooms.none { r -> r.code.equals(c.code, ignoreCase = true) }
            }
            val mergedCourses = remoteCourses + localOnlyCourses
            val activeLocalCourseIds = mergedCourses.map { it.id }.toSet()

            val removedEventIds = s.events.filter {
                it.remoteClassId != null && it.remoteClassId !in activeRemoteIds
            }.map { it.id }.toSet()
            removedEventIds.forEach { ReminderScheduler.cancelEventReminder(getApplication(), it) }

            val removedAssignIds = s.classAssignments.filter {
                (it.remoteClassId != null && it.remoteClassId !in activeRemoteIds) ||
                    (it.remoteClassId == null && it.courseId !in activeLocalCourseIds)
            }.map { it.id }.toSet()
            removedAssignIds.forEach { ReminderScheduler.cancelClassAssignmentReminder(getApplication(), it) }

            if (_selectedCourseId.value != null && _selectedCourseId.value !in activeLocalCourseIds) {
                _selectedCourseId.value = null
            }

            s.copy(
                courses = mergedCourses,
                classAssignments = s.classAssignments.filter {
                    it.id !in removedAssignIds
                },
                classSchedules = s.classSchedules.filter {
                    (it.remoteClassId == null || it.remoteClassId in activeRemoteIds) &&
                        it.courseId in activeLocalCourseIds
                },
                events = s.events.filter { it.id !in removedEventIds },
                notes = s.notes.filter {
                    it.remoteClassId == null || it.remoteClassId in activeRemoteIds
                }
            )
        }
        persist()

        // Ensure sub-item listeners are running for each active class
        rooms.forEach { room ->
            if (room.classId !in classSubItemJobs) {
                classSubItemJobs[room.classId] = viewModelScope.launch {
                    launch {
                        classRepository.observeClassAssignments(room.classId, uid)
                            .catch { /* Ignore transient listener error while leaving/offline */ }
                            .collect { remoteList ->
                                reconcileRemoteAssignments(room.classId, uid, remoteList)
                            }
                    }
                    launch {
                        classRepository.observeClassSchedules(room.classId, uid)
                            .catch { /* Ignore transient listener error */ }
                            .collect { remoteList ->
                                reconcileRemoteSchedules(room.classId, remoteList)
                            }
                    }
                    launch {
                        classRepository.observeClassNotes(room.classId, uid)
                            .catch { /* Ignore transient listener error */ }
                            .collect { remoteList ->
                                reconcileRemoteNotes(room.classId, remoteList)
                            }
                    }
                }
            }
        }
    }

    private fun reconcileRemoteAssignments(
        classId: String,
        uid: String,
        remoteList: List<RemoteClassAssignment>
    ) {
        _state.update { s ->
            val course = s.courses.find { it.remoteId == classId } ?: return@update s
            val existingOther = s.classAssignments.filter {
                it.remoteClassId != classId && !(it.remoteClassId == null && it.courseId == course.id)
            }
            val existingSame = s.classAssignments.filter {
                it.remoteClassId == classId || (it.remoteClassId == null && it.courseId == course.id)
            }
            val usedIds = existingOther.map { it.id }.toMutableSet()

            val mapped = remoteList.map { remote ->
                val match = existingSame.find {
                    it.remoteId == remote.itemId || (it.remoteId == null && it.id == remote.localId)
                }
                val stableId = match?.id?.takeIf { it !in usedIds }
                    ?: generateUniqueId(remote.localId, remote.itemId, usedIds)
                usedIds.add(stableId)
                remote.toDomain(course.id, uid).copy(
                    id = stableId,
                    imageUri = match?.imageUri
                )
            }
            // Keep any unsent local pending items created just now without remoteId if not yet matched
            val pendingLocalOnly = existingSame.filter { local ->
                local.remoteId == null && remoteList.none { r -> r.localId == local.id }
            }

            s.copy(classAssignments = existingOther + mapped + pendingLocalOnly)
        }
        persist()
        if (_state.value.notificationsEnabled) {
            ReminderScheduler.rescheduleAll(getApplication(), _state.value)
        }
    }

    private fun reconcileRemoteSchedules(
        classId: String,
        remoteList: List<RemoteClassSchedule>
    ) {
        val cancelledEventIds = mutableListOf<Long>()
        _state.update { s ->
            val course = s.courses.find { it.remoteId == classId } ?: return@update s
            val existingOtherSchedules = s.classSchedules.filter {
                it.remoteClassId != classId && !(it.remoteClassId == null && it.courseId == course.id)
            }
            val existingSameSchedules = s.classSchedules.filter {
                it.remoteClassId == classId || (it.remoteClassId == null && it.courseId == course.id)
            }
            val usedSchedIds = existingOtherSchedules.map { it.id }.toMutableSet()

            val existingOtherEvents = s.events.filter { ev ->
                ev.remoteClassId != classId &&
                    existingSameSchedules.none { sc ->
                        sc.remoteId == null &&
                            ((sc.recurrenceGroupId != null && ev.recurrenceGroupId == sc.recurrenceGroupId) ||
                                (sc.linkedEventId != null && ev.id == sc.linkedEventId))
                    }
            }
            val oldClassEvents = s.events.filter { it !in existingOtherEvents }
            val usedEventIds = existingOtherEvents.map { it.id }.toMutableSet()

            val mappedSchedules = mutableListOf<ClassScheduleItem>()
            val mappedEvents = mutableListOf<CalendarEventItem>()

            remoteList.forEach { remote ->
                val matchSched = existingSameSchedules.find {
                    it.remoteId == remote.itemId || (it.remoteId == null && it.id == remote.localId)
                }
                val stableSchedId = matchSched?.id?.takeIf { it !in usedSchedIds }
                    ?: generateUniqueId(remote.localId, remote.itemId, usedSchedIds)
                usedSchedIds.add(stableSchedId)

                val domainSched = remote.toDomain(course.id).copy(
                    id = stableSchedId,
                    imageUri = matchSched?.imageUri
                )

                val safeUnit = if (domainSched.repeatInterval <= 0) "NONE" else domainSched.repeatUnit.uppercase(Locale.US)
                val safeInterval = if (safeUnit == "NONE") 0 else domainSched.repeatInterval.coerceIn(1, 99)
                val resolvedDate = if (Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(domainSched.dayOrDate.trim())) {
                    domainSched.dayOrDate.trim()
                } else {
                    CMRDefaults.toDateKey()
                }
                val generatedDates = if (safeUnit != "NONE") {
                    CMRDefaults.generateRecurringDates(resolvedDate, safeInterval, safeUnit)
                } else {
                    listOf(resolvedDate)
                }
                val eventTitle = "${course.name} · ${domainSched.title}"
                val eventLocation = domainSched.room.ifBlank { course.name }

                val schedEvents = generatedDates.mapIndexed { idx, occDate ->
                    val existingEv = oldClassEvents.find {
                        it.remoteScheduleId == remote.itemId && it.date == occDate
                    }
                    val evId = existingEv?.id?.takeIf { it !in usedEventIds }
                        ?: generateUniqueId(stableSchedId + idx + 1L, "${remote.itemId}_$occDate", usedEventIds)
                    usedEventIds.add(evId)
                    CalendarEventItem(
                        id = evId,
                        title = eventTitle,
                        date = occDate,
                        time = domainSched.startTime,
                        end = domainSched.endTime,
                        location = eventLocation,
                        type = domainSched.type,
                        source = "class-schedule",
                        isOnline = domainSched.isOnline,
                        mapsUrl = domainSched.mapsUrl,
                        onlineMeetingUrl = domainSched.onlineMeetingUrl,
                        imageUri = matchSched?.imageUri,
                        reminderMinutesBefore = domainSched.reminderMinutesBefore,
                        repeatInterval = safeInterval,
                        repeatUnit = safeUnit,
                        recurrenceGroupId = domainSched.recurrenceGroupId,
                        remoteClassId = classId,
                        remoteScheduleId = remote.itemId
                    )
                }
                mappedEvents.addAll(schedEvents)
                mappedSchedules.add(domainSched.copy(linkedEventId = schedEvents.firstOrNull()?.id))
            }

            val pendingLocalOnlySchedules = existingSameSchedules.filter { local ->
                local.remoteId == null && remoteList.none { r -> r.localId == local.id }
            }
            val pendingLocalOnlyEventIds = pendingLocalOnlySchedules.flatMap { sc ->
                oldClassEvents.filter { ev ->
                    (sc.recurrenceGroupId != null && ev.recurrenceGroupId == sc.recurrenceGroupId) ||
                        (sc.linkedEventId != null && ev.id == sc.linkedEventId)
                }
            }
            val newEventIdSet = (mappedEvents + pendingLocalOnlyEventIds).map { it.id }.toSet()
            oldClassEvents.filter { it.id !in newEventIdSet }.forEach { cancelledEventIds.add(it.id) }

            s.copy(
                classSchedules = existingOtherSchedules + mappedSchedules + pendingLocalOnlySchedules,
                events = existingOtherEvents + mappedEvents + pendingLocalOnlyEventIds
            )
        }
        cancelledEventIds.forEach { ReminderScheduler.cancelEventReminder(getApplication(), it) }
        persist()
        if (_state.value.notificationsEnabled) {
            ReminderScheduler.rescheduleAll(getApplication(), _state.value)
        }
    }

    private fun reconcileRemoteNotes(
        classId: String,
        remoteList: List<RemoteClassNote>
    ) {
        _state.update { s ->
            val course = s.courses.find { it.remoteId == classId } ?: return@update s
            val existingOther = s.notes.filter {
                it.remoteClassId != classId && !(it.remoteClassId == null && it.courseId == course.id)
            }
            val existingSame = s.notes.filter {
                it.remoteClassId == classId || (it.remoteClassId == null && it.courseId == course.id)
            }
            val usedIds = existingOther.map { it.id }.toMutableSet()

            val mapped = remoteList.map { remote ->
                val match = existingSame.find {
                    it.remoteId == remote.itemId || (it.remoteId == null && it.id == remote.localId)
                }
                val stableId = match?.id?.takeIf { it !in usedIds }
                    ?: generateUniqueId(remote.localId, remote.itemId, usedIds)
                usedIds.add(stableId)
                remote.toDomain(course.id).copy(
                    id = stableId,
                    images = match?.images.orEmpty(),
                    videos = match?.videos.orEmpty(),
                    audios = match?.audios.orEmpty()
                )
            }
            val pendingLocalOnly = existingSame.filter { local ->
                local.remoteId == null && remoteList.none { r -> r.localId == local.id }
            }

            s.copy(notes = mapped + pendingLocalOnly + existingOther)
        }
        persist()
    }

    private fun generateUniqueId(preferred: Long, remoteKey: String, usedIds: MutableSet<Long>): Long {
        if (preferred > 0L && preferred !in usedIds) return preferred
        var candidate = abs(remoteKey.hashCode().toLong()).coerceAtLeast(1000L)
        while (candidate in usedIds || candidate <= 0L) {
            candidate += 1L
        }
        return candidate
    }

    private fun syncPersonalRhythmToCloud() {
        val user = currentFirebaseUser() ?: return
        val snapshot = _state.value
        viewModelScope.launch {
            userRepository.saveRhythmSummary(
                uid = user.uid,
                sleepSchedule = snapshot.sleepSchedule,
                studySchedule = snapshot.studySchedule,
                sleepLogs = snapshot.sleepLogs,
                studySessions = snapshot.studySessions
            )
        }
    }

    private fun startUserDataSync(uid: String) {
        if (activeUserSyncUid == uid && userAgentMessagesJob?.isActive == true) return
        stopUserDataSync(clearPersonalCloudData = false)
        activeUserSyncUid = uid

        var hasSeenRemoteMessages = false
        userAgentMessagesJob = viewModelScope.launch {
            userRepository.observeAgentMessages(uid)
                .catch { /* Keep local state when offline or rules unavailable */ }
                .collect { remoteMessages ->
                    val current = _state.value
                    // Only hydrate from flat remote collection on clean fresh install when no local sessions exist
                    if (!userModifiedAgentSessionsLocally &&
                        !hasSeenRemoteMessages &&
                        current.agentMessages.isEmpty() &&
                        current.agentSessions.isEmpty() &&
                        remoteMessages.isNotEmpty()
                    ) {
                        hasSeenRemoteMessages = true
                        val hydratedId = current.activeAgentSessionId ?: java.util.UUID.randomUUID().toString()
                        _state.update {
                            it.copy(
                                agentMessages = remoteMessages,
                                activeAgentSessionId = hydratedId,
                                agentSessions = syncActiveSessionList(it.agentSessions, hydratedId, remoteMessages)
                            )
                        }
                        persist()
                    }
                }
        }

        var hasSeenRemoteEvents = false
        userEventsJob = viewModelScope.launch {
            userRepository.observePersonalEvents(uid)
                .catch { /* Keep local state when offline */ }
                .collect { remoteEvents ->
                    if (remoteEvents.isNotEmpty() || hasSeenRemoteEvents) {
                        if (remoteEvents.isNotEmpty()) hasSeenRemoteEvents = true
                        val remoteIds = remoteEvents.map { it.id }.toSet()
                        pendingGuestEventIds.removeAll(remoteIds)
                        _state.update { s ->
                            val existingById = s.events.associateBy { it.id }
                            val preservedNonPersonal = s.events.filterNot(::isCloudSyncedPersonalEvent)
                            val mergedPersonal = remoteEvents.map { remote ->
                                remote.copy(imageUri = existingById[remote.id]?.imageUri)
                            }
                            val stillPendingLocal = s.events.filter {
                                isCloudSyncedPersonalEvent(it) && it.id in pendingGuestEventIds && it.id !in remoteIds
                            }
                            s.copy(events = preservedNonPersonal + mergedPersonal + stillPendingLocal)
                        }
                        persist()
                        if (_state.value.notificationsEnabled) {
                            ReminderScheduler.rescheduleAll(getApplication(), _state.value)
                        }
                    }
                }
        }

        var hasSeenRemoteTasks = false
        userTasksJob = viewModelScope.launch {
            userRepository.observePersonalTasks(uid)
                .catch { /* Keep local state when offline */ }
                .collect { remoteTasks ->
                    if (remoteTasks.isNotEmpty() || hasSeenRemoteTasks) {
                        if (remoteTasks.isNotEmpty()) hasSeenRemoteTasks = true
                        val remoteIds = remoteTasks.map { it.id }.toSet()
                        pendingGuestTaskIds.removeAll(remoteIds)
                        _state.update { s ->
                            val existingById = s.tasks.associateBy { it.id }
                            val mergedTasks = remoteTasks.map { remote ->
                                remote.copy(imageUri = existingById[remote.id]?.imageUri)
                            }
                            val stillPendingLocal = s.tasks.filter {
                                it.id in pendingGuestTaskIds && it.id !in remoteIds
                            }
                            s.copy(tasks = mergedTasks + stillPendingLocal)
                        }
                        persist()
                        if (_state.value.notificationsEnabled) {
                            ReminderScheduler.rescheduleAll(getApplication(), _state.value)
                        }
                    }
                }
        }

        var hasSeenRemoteNotes = false
        userNotesJob = viewModelScope.launch {
            userRepository.observePersonalNotes(uid)
                .catch { /* Keep local state when offline */ }
                .collect { remoteNotes ->
                    if (remoteNotes.isNotEmpty() || hasSeenRemoteNotes) {
                        if (remoteNotes.isNotEmpty()) hasSeenRemoteNotes = true
                        val remoteIds = remoteNotes.map { it.id }.toSet()
                        pendingGuestNoteIds.removeAll(remoteIds)
                        _state.update { s ->
                            val existingById = s.notes.associateBy { it.id }
                            val classNotes = s.notes.filter { it.remoteClassId != null || it.courseId != null }
                            val mergedPersonal = remoteNotes.map { remote ->
                                val prev = existingById[remote.id]
                                remote.copy(
                                    images = prev?.images.orEmpty(),
                                    videos = prev?.videos.orEmpty(),
                                    audios = prev?.audios.orEmpty()
                                )
                            }
                            val stillPendingLocal = s.notes.filter {
                                it.remoteClassId == null && it.courseId == null && it.id in pendingGuestNoteIds && it.id !in remoteIds
                            }
                            s.copy(notes = mergedPersonal + stillPendingLocal + classNotes)
                        }
                        persist()
                    }
                }
        }

        userRhythmJob = viewModelScope.launch {
            userRepository.observeRhythmSummary(uid)
                .catch { /* Keep local state when offline */ }
                .collect { remote ->
                    if (remote != null) {
                        _state.update { s ->
                            s.copy(
                                sleepSchedule = remote.sleepSchedule.copy(updatedAtMillis = s.sleepSchedule.updatedAtMillis),
                                studySchedule = remote.studySchedule.copy(linkedTaskTitle = s.studySchedule.linkedTaskTitle),
                                sleepLogs = remote.sleepLogs,
                                studySessions = remote.studySessions
                            )
                        }
                        persist()
                    }
                }
        }
    }

    private fun stopUserDataSync(clearPersonalCloudData: Boolean) {
        userAgentMessagesJob?.cancel()
        userAgentMessagesJob = null
        userEventsJob?.cancel()
        userEventsJob = null
        userTasksJob?.cancel()
        userTasksJob = null
        userNotesJob?.cancel()
        userNotesJob = null
        userRhythmJob?.cancel()
        userRhythmJob = null
        activeUserSyncUid = null
        pendingGuestEventIds.clear()
        pendingGuestTaskIds.clear()
        pendingGuestNoteIds.clear()

        if (clearPersonalCloudData) {
            val prev = _state.value
            val removedEventIds = prev.events.filter(::isCloudSyncedPersonalEvent).map { it.id }
            val removedTaskIds = prev.tasks.map { it.id }
            removedEventIds.forEach { ReminderScheduler.cancelEventReminder(getApplication(), it) }
            removedTaskIds.forEach { ReminderScheduler.cancelTaskReminder(getApplication(), it) }

            _state.update { s ->
                s.copy(
                    agentMessages = emptyList(),
                    tasks = emptyList(),
                    events = s.events.filterNot(::isCloudSyncedPersonalEvent),
                    notes = s.notes.filter { it.remoteClassId != null }
                )
            }
            persist()
        }
    }

    override fun onCleared() {
        super.onCleared()
        try {
            mediaPlayer?.release()
            mediaPlayer = null
        } catch (_: Exception) {}
        abandonAudioFocus()
        musicJob?.cancel()
        focusJob?.cancel()
        toastJob?.cancel()
        stopClassSync(clearRemoteData = false)
        stopUserDataSync(clearPersonalCloudData = false)
    }
}
