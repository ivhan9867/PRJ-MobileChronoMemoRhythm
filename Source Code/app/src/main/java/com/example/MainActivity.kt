package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.example.alarm.ReminderScheduler
import com.example.auth.AuthManager
import com.example.model.MainTab
import com.example.model.ScreenDestination
import com.example.model.SheetType
import com.example.model.SubRoute
import com.example.ui.components.*
import com.example.ui.i18n.CMRLang
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.screens.*
import com.example.ui.theme.CMRTheme
import com.example.util.configureAppCheck
import com.example.viewmodel.CMRViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: CMRViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Immediately dismiss Android 12+ system splash so Capydence's kinetic Splash Screen renders directly
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            splashScreen.setOnExitAnimationListener { splashView ->
                splashView.remove()
            }
        }

        handleNotificationIntent(intent)
        handleClassDeepLinkIntent(intent)

        enableEdgeToEdge()

        // Defer non-UI startup work slightly so the first Splash Screen frames stay locked at 60fps
        lifecycleScope.launch {
            delay(180L)
            configureAppCheck(this@MainActivity, intent)
            viewModel.syncAutoLocaleAndLocationIfNeeded()
            if (viewModel.shouldAttemptAutoSignIn()) {
                val credentialManager = CredentialManager.create(this@MainActivity)
                AuthManager.attemptAutoSignIn(
                    context = this@MainActivity,
                    credentialManager = credentialManager,
                    scope = lifecycleScope,
                    onSuccess = { user -> viewModel.handleGoogleSignInSuccess(user, isSilent = true) },
                    onUnauthenticated = { /* Silently proceed as guest */ }
                )
            }
        }

        setContent {
            val state by viewModel.state.collectAsState()
            val destination by viewModel.currentDestination.collectAsState()
            val selectedCourseId by viewModel.selectedCourseId.collectAsState()
            val activeSheet by viewModel.activeSheet.collectAsState()
            val toast by viewModel.toast.collectAsState()
            val isReopeningIntro by viewModel.isReopeningIntro.collectAsState()
            val zenFocusMode by viewModel.zenFocusMode.collectAsState()
            val sleepTrackerActive by viewModel.sleepTrackerActive.collectAsState()
            val sleepTrackerStartMillis by viewModel.sleepTrackerStartMillis.collectAsState()
            val welcomeTransition by viewModel.welcomeTransition.collectAsState()
            val activePrayerAlert by viewModel.activePrayerAlert.collectAsState()

            // Show creative animated Splash Screen once on app launch
            var showSplash by rememberSaveable { mutableStateOf(true) }
            // Tracks whether a new user has finished the first 3 intro slides to enter the Login screen
            var passedIntroSlides by rememberSaveable { mutableStateOf(false) }

            // Live in-app prayer arrival watcher: triggers full-screen animated PrayerTimeAlertOverlay right on time
            LaunchedEffect(state.prayerReminderEnabled, state.introSeen, state.authCompleted) {
                if (state.prayerReminderEnabled && state.introSeen && state.authCompleted) {
                    while (true) {
                        viewModel.checkLivePrayerArrival()
                        delay(15_000L)
                    }
                }
            }

            // For returning users who already completed onboarding, prompt location permission once so prayer times match real GPS
            var promptedLocationOnEntry by rememberSaveable { mutableStateOf(false) }
            val entryLocationLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) {
                viewModel.detectAndApplyUserLocation(silent = true)
            }
            LaunchedEffect(state.introSeen, state.authCompleted, showSplash) {
                if (!showSplash && state.authCompleted && state.introSeen && !promptedLocationOnEntry && !com.example.util.LocationHelper.hasLocationPermission(this@MainActivity)) {
                    promptedLocationOnEntry = true
                    entryLocationLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                            Manifest.permission.ACCESS_FINE_LOCATION
                        )
                    )
                }
            }

            CompositionLocalProvider(LocalAppLanguage provides state.language) {
            CMRTheme(darkTheme = state.darkTheme) {
                val isFullScreenSub = state.authCompleted && state.introSeen && destination in listOf(
                    ScreenDestination.Sub(SubRoute.AsistenAI),
                    ScreenDestination.Sub(SubRoute.Hidrasi),
                    ScreenDestination.Sub(SubRoute.Ibadah)
                )

                Box(modifier = Modifier.fillMaxSize()) {
                    // Clean New-User Flow with silky AnimatedContent transitions:
                    // 1) Splash -> 2) 3 Intro Slides -> 3) Login (Log In / Sign Up / Google / Guest) -> 4) Fingerprint Portal -> 5) Welcome Transition -> 6) Home
                    val entryGateStage = when {
                        isReopeningIntro -> "reopen_intro"
                        !state.introSeen && !state.authCompleted && !passedIntroSlides -> "intro_slides"
                        !state.authCompleted -> "login"
                        !state.introSeen -> "fingerprint_portal"
                        else -> "main_app"
                    }

                    if (entryGateStage != "main_app") {
                        AnimatedContent(
                            targetState = entryGateStage,
                            transitionSpec = {
                                (fadeIn(tween(380, easing = androidx.compose.animation.core.FastOutSlowInEasing)) +
                                    slideInHorizontally(tween(400, easing = androidx.compose.animation.core.FastOutSlowInEasing)) { it / 6 } +
                                    scaleIn(initialScale = 0.97f, animationSpec = tween(380)))
                                    .togetherWith(
                                        fadeOut(tween(240)) + slideOutHorizontally(tween(280)) { -it / 8 }
                                    )
                            },
                            label = "entry_flow_transition",
                            modifier = Modifier.fillMaxSize()
                        ) { stage ->
                            when (stage) {
                                "reopen_intro" -> {
                                    BackHandler {
                                        viewModel.dismissReopenedIntro()
                                    }
                                    FullScreenOnboarding(
                                        viewModel = viewModel,
                                        mode = OnboardingMode.INTRO_SLIDES,
                                        canDismiss = true,
                                        onDismissReopened = { viewModel.dismissReopenedIntro() }
                                    )
                                }
                                "intro_slides" -> {
                                    FullScreenOnboarding(
                                        viewModel = viewModel,
                                        mode = OnboardingMode.INTRO_SLIDES,
                                        onIntroSlidesComplete = { passedIntroSlides = true }
                                    )
                                }
                                "login" -> {
                                    BackHandler(enabled = !state.introSeen && passedIntroSlides) {
                                        passedIntroSlides = false
                                    }
                                    CapydenceLoginScreen(
                                        viewModel = viewModel,
                                        onBackToIntro = if (!state.introSeen) {
                                            { passedIntroSlides = false }
                                        } else null,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                                else -> {
                                    FullScreenOnboarding(
                                        viewModel = viewModel,
                                        mode = OnboardingMode.FINGERPRINT_PORTAL
                                    )
                                }
                            }
                        }
                    } else if (zenFocusMode) {
                        BackHandler {
                            viewModel.setZenFocusMode(false)
                        }
                        ZenFocusOverlay(
                            state = state,
                            viewModel = viewModel,
                            onExit = { viewModel.setZenFocusMode(false) }
                        )
                    } else if (sleepTrackerActive) {
                        BackHandler {
                            // Keep user safe in sleep tracker until they explicitly tap Wake Up / Discard
                        }
                        SleepTrackerOverlay(
                            startMillis = sleepTrackerStartMillis,
                            targetWakeTime = state.sleepSchedule.wakeTime,
                            onStopAndSave = { hours -> viewModel.stopSleepTracker(saveLog = true, confirmedHours = hours) },
                            onCancel = { viewModel.stopSleepTracker(saveLog = false) }
                        )
                    } else {
                        // Back handler for sub-routes, class details & secondary tabs
                        val canGoBack = destination != ScreenDestination.Tab(MainTab.Beranda) || selectedCourseId != null
                        BackHandler(enabled = canGoBack) {
                            viewModel.navigateBack()
                        }

                        val activeTab = when (destination) {
                            is ScreenDestination.Tab -> (destination as ScreenDestination.Tab).tab
                            is ScreenDestination.Sub -> when ((destination as ScreenDestination.Sub).route) {
                                SubRoute.Tugas, SubRoute.JamBelajar -> MainTab.Fokus
                                else -> MainTab.Lainnya
                            }
                        }
                        val showContextualFab = when (destination) {
                            is ScreenDestination.Tab -> (destination as ScreenDestination.Tab).tab in listOf(
                                MainTab.Beranda,
                                MainTab.Kalender
                            )
                            is ScreenDestination.Sub -> (destination as ScreenDestination.Sub).route in listOf(
                                SubRoute.Catatan
                            )
                        }

                        if (isFullScreenSub) {
                            when ((destination as ScreenDestination.Sub).route) {
                                SubRoute.AsistenAI -> AgentScreen(
                                    state = state,
                                    viewModel = viewModel,
                                    modifier = Modifier.fillMaxSize()
                                )
                                SubRoute.Hidrasi -> HydrationScreen(
                                    state = state,
                                    viewModel = viewModel,
                                    modifier = Modifier.fillMaxSize()
                                )
                                SubRoute.Ibadah -> PrayerScreen(
                                    state = state,
                                    viewModel = viewModel,
                                    modifier = Modifier.fillMaxSize()
                                )
                                else -> Unit
                            }
                        } else {
                            CMRAuroraBackground(modifier = Modifier.fillMaxSize()) {
                                Scaffold(
                                    modifier = Modifier.fillMaxSize(),
                                    containerColor = Color.Transparent,
                                    contentColor = MaterialTheme.colorScheme.onBackground,
                                    topBar = {
                                    when (val dest = destination) {
                                        is ScreenDestination.Sub -> {
                                            val isEn = state.language == "en"
                                            val subtitle = when (dest.route) {
                                                SubRoute.Catatan -> if (isEn) "Save ideas, notes & attachments" else "Simpan ide, materi & lampiran"
                                                SubRoute.Musik -> if (isEn) "Local study focus soundtrack" else "Musik lokal pengiring fokus"
                                                SubRoute.JamTidur -> if (isEn) "Better rest, better days" else "Istirahat baik, hari lebih baik"
                                                SubRoute.Profil -> if (isEn) "Account, language, theme & AI" else "Akun, bahasa, tema & konfigurasi AI"
                                                else -> ""
                                            }
                                            CMRSubTopBar(
                                                title = CMRLang.subRouteTitle(dest.route, state.language),
                                                subtitle = subtitle,
                                                onBack = { viewModel.navigateBack() },
                                                onAgentClick = { viewModel.navigateToSub(SubRoute.AsistenAI) }
                                            )
                                        }
                                        is ScreenDestination.Tab -> {
                                            CMRTopBar(
                                                userName = state.userName,
                                                userPhotoUrl = state.userPhotoUrl,
                                                unreadNotifications = state.unreadNotifications,
                                                onBrandClick = { viewModel.navigateToTab(MainTab.Beranda) },
                                                onAgentClick = { viewModel.navigateToSub(SubRoute.AsistenAI) },
                                                onNotificationClick = { viewModel.openSheet(SheetType.Notifications) },
                                                onProfileClick = { viewModel.navigateToSub(SubRoute.Profil) }
                                            )
                                        }
                                    }
                                },
                                bottomBar = {
                                    Column {
                                        // Mini player docked directly above bottom nav
                                        if (state.music.isStarted && state.tracks.isNotEmpty()) {
                                            CMRMiniPlayer(
                                                music = state.music,
                                                tracks = state.tracks,
                                                onOpen = { viewModel.openSheet(SheetType.Player) },
                                                onToggle = { viewModel.togglePlayPause() },
                                                onNext = { viewModel.nextTrack(1) },
                                                onDismiss = { viewModel.dismissPlayer() }
                                            )
                                        }
                                        CMRBottomNav(
                                            activeTab = activeTab,
                                            onSelectTab = { tab -> viewModel.navigateToTab(tab) }
                                        )
                                    }
                                },
                                floatingActionButton = {
                                    // Replaced by full-screen InteractiveCapiSpeedDialOverlay layered above Scaffold
                                }
                            ) { innerPadding ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(innerPadding)
                                ) {
                                    AnimatedContent(
                                        targetState = destination,
                                        transitionSpec = {
                                            (fadeIn(animationSpec = tween(220)) +
                                                slideInVertically(animationSpec = tween(220)) { it / 28 })
                                                .togetherWith(fadeOut(animationSpec = tween(150)))
                                        },
                                        label = "screen_transition"
                                    ) { target ->
                                        when (target) {
                                            is ScreenDestination.Tab -> {
                                                when (target.tab) {
                                                    MainTab.Beranda -> HomeScreen(state = state, viewModel = viewModel)
                                                    MainTab.Kalender -> CalendarScreen(state = state, viewModel = viewModel)
                                                    MainTab.Fokus -> FocusHubScreen(state = state, viewModel = viewModel)
                                                    MainTab.Kelas -> ClassesScreen(state = state, viewModel = viewModel)
                                                    MainTab.Lainnya -> MoreScreen(state = state, viewModel = viewModel)
                                                }
                                            }
                                            is ScreenDestination.Sub -> {
                                                when (target.route) {
                                                    SubRoute.Catatan -> NotesScreen(state = state, viewModel = viewModel)
                                                    SubRoute.Tugas -> FocusHubScreen(state = state, viewModel = viewModel)
                                                    SubRoute.Musik -> MusicScreen(state = state, viewModel = viewModel)
                                                    SubRoute.JamTidur -> SleepScreen(state = state, viewModel = viewModel)
                                                    SubRoute.JamBelajar -> FocusHubScreen(state = state, viewModel = viewModel)
                                                    SubRoute.Profil -> ProfileScreen(state = state, viewModel = viewModel)
                                                    SubRoute.AsistenAI -> AgentScreen(state = state, viewModel = viewModel)
                                                    SubRoute.Hidrasi -> HydrationScreen(state = state, viewModel = viewModel)
                                                    SubRoute.Ibadah -> PrayerScreen(state = state, viewModel = viewModel)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            }
                        }

                        // Floating Interactive Capi Speed-Dial Menu (replaces old + FAB & Quick bottom sheet!)
                        InteractiveCapiSpeedDialOverlay(
                            visible = !isFullScreenSub && showContextualFab && activeSheet == null,
                            hasActivePlayer = state.music.isStarted && state.tracks.isNotEmpty(),
                            isGuest = !state.isLoggedIn || state.authProvider == "guest",
                            onAddEvent = { viewModel.openSheet(SheetType.Event) },
                            onAddTask = { viewModel.openSheet(SheetType.Task) },
                            onAddNote = { viewModel.openSheet(SheetType.Note) },
                            onStartFocus = {
                                viewModel.setFocusHubTab(com.example.model.FocusHubTab.POMODORO)
                                viewModel.navigateToTab(MainTab.Fokus)
                            },
                            onOpenCapiAi = { viewModel.navigateToSub(SubRoute.AsistenAI) },
                            modifier = Modifier.fillMaxSize()
                        )

                        // Modal Bottom Sheets & Full-screen Note Editor
                        CMRSheetContainer(
                            sheetType = activeSheet,
                            viewModel = viewModel,
                            state = state
                        )
                    }

                    // First-time Interactive Capi Spotlight Coach Overlay (once per screen for new users!)
                    val activeCoachKey = when (val dest = destination) {
                        is ScreenDestination.Tab -> when (dest.tab) {
                            MainTab.Beranda -> "home"
                            MainTab.Kalender -> "calendar"
                            MainTab.Fokus -> "focus"
                            MainTab.Kelas -> "classes"
                            MainTab.Lainnya -> "more"
                        }
                        is ScreenDestination.Sub -> when (dest.route) {
                            SubRoute.Hidrasi -> "hydration"
                            SubRoute.Ibadah -> "prayer"
                            SubRoute.JamTidur -> "sleep"
                            else -> null
                        }
                    }
                    val showInteractiveCoach = !showSplash &&
                        state.authCompleted &&
                        state.introSeen &&
                        welcomeTransition == null &&
                        activePrayerAlert == null &&
                        !zenFocusMode &&
                        !sleepTrackerActive &&
                        activeSheet == null &&
                        activeCoachKey != null &&
                        activeCoachKey !in state.seenTutorials

                    if (activeCoachKey != null) {
                        InteractiveCapiCoachOverlay(
                            screenKey = activeCoachKey,
                            visible = showInteractiveCoach,
                            onStepChanged = { key, stepIdx ->
                                if (key == "focus") {
                                    // Automatically switch Focus tab to Pomodoro when tutorial highlights Pomodoro Timer & Zen Mode!
                                    val targetTab = if (stepIdx >= 1) {
                                        com.example.model.FocusHubTab.POMODORO
                                    } else {
                                        com.example.model.FocusHubTab.TUGAS
                                    }
                                    viewModel.setFocusHubTab(targetTab)
                                }
                            },
                            onFinish = { viewModel.dismissTutorial(activeCoachKey) },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Animated Capybara welcome portal transition after onboarding / login
                    welcomeTransition?.let { transition ->
                        CapybaraWelcomeTransitionOverlay(
                            userName = transition.userName,
                            isGoogleAccount = transition.isGoogleAccount,
                            authProvider = transition.authProvider,
                            onFinished = { viewModel.clearWelcomeTransition() },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Full-screen animated Prayer Time Arrival Reminder (with Slide-to-Dismiss)
                    activePrayerAlert?.let { alert ->
                        BackHandler {
                            // Encourage intentional slide-to-dismiss gesture
                        }
                        PrayerTimeAlertOverlay(
                            prayerName = alert.prayerName,
                            timeHHmm = alert.timeHHmm,
                            cityName = alert.cityName,
                            onDismiss = { viewModel.dismissPrayerAlert() },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Creative Animated Splash Screen on launch
                    AnimatedVisibility(
                        visible = showSplash,
                        exit = fadeOut(animationSpec = tween(420)) + scaleOut(targetScale = 1.06f, animationSpec = tween(420)),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        AnimatedSplashScreen(
                            userName = state.userName,
                            onFinished = { showSplash = false },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Toast message overlay (visible across onboarding, main tabs, and overlays)
                    toast?.let { (msg, undo) ->
                        CMRToastBar(
                            message = msg,
                            undo = undo,
                            onDismiss = { viewModel.clearToast() },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .windowInsetsPadding(WindowInsets.navigationBars)
                                .padding(
                                    bottom = when {
                                        !state.introSeen -> 24.dp
                                        destination == ScreenDestination.Sub(SubRoute.AsistenAI) -> 120.dp
                                        isFullScreenSub -> 32.dp
                                        state.music.isStarted && state.tracks.isNotEmpty() && activeSheet == null -> 140.dp
                                        else -> 80.dp
                                    }
                                )
                        )
                    }
                }
            }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
        handleClassDeepLinkIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val targetRoute = intent?.getStringExtra(ReminderScheduler.EXTRA_OPEN_ROUTE)
        val targetSheet = intent?.getStringExtra(ReminderScheduler.EXTRA_OPEN_SHEET)
        if (targetRoute == ReminderScheduler.ROUTE_PRAYER_ALERT) {
            val prayerName = intent.getStringExtra(ReminderScheduler.EXTRA_PRAYER_NAME) ?: "Subuh"
            val prayerTime = intent.getStringExtra(ReminderScheduler.EXTRA_PRAYER_TIME) ?: ""
            val prayerCity = intent.getStringExtra(ReminderScheduler.EXTRA_PRAYER_CITY) ?: ""
            viewModel.triggerPrayerAlert(prayerName, prayerTime, prayerCity)
            intent.removeExtra(ReminderScheduler.EXTRA_OPEN_ROUTE)
            intent.removeExtra(ReminderScheduler.EXTRA_PRAYER_NAME)
            intent.removeExtra(ReminderScheduler.EXTRA_PRAYER_TIME)
            intent.removeExtra(ReminderScheduler.EXTRA_PRAYER_CITY)
        }
        if (targetRoute == ReminderScheduler.ROUTE_JAM_TIDUR) {
            viewModel.navigateToSub(SubRoute.JamTidur)
            intent.removeExtra(ReminderScheduler.EXTRA_OPEN_ROUTE)
        }
        if (targetSheet == ReminderScheduler.SHEET_SLEEP_QUALITY) {
            viewModel.navigateToSub(SubRoute.JamTidur)
            viewModel.openSheet(SheetType.SleepQuality)
            intent.removeExtra(ReminderScheduler.EXTRA_OPEN_SHEET)
        }
    }

    private fun handleClassDeepLinkIntent(intent: Intent?) {
        if (intent == null) return
        // 1. Handle Share -> Capydence (ACTION_SEND text/plain) from WhatsApp / Telegram!
        if (intent.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
            val extracted = com.example.data.ClassInviteLinkHelper.extractInviteCode(sharedText)
            if (com.example.data.ClassInviteLinkHelper.isValidCode(extracted)) {
                viewModel.handleIncomingClassInviteUri(sharedText)
                intent.removeExtra(Intent.EXTRA_TEXT)
                return
            }
        }
        // 2. Handle direct deep links (capydence://, chronomemo://, https://capydence.app/kelas/join)
        val dataUri = intent.data ?: return
        val uriString = dataUri.toString()
        val isClassJoin = ((dataUri.scheme.equals("capydence", ignoreCase = true) ||
            dataUri.scheme.equals("chronomemo", ignoreCase = true)) &&
            dataUri.host.equals("kelas", ignoreCase = true)) ||
            ((dataUri.host.equals("capydence.app", ignoreCase = true) ||
                dataUri.host.equals("chronomemo.app", ignoreCase = true)) &&
                dataUri.path?.startsWith("/kelas/join", ignoreCase = true) == true)
        if (isClassJoin) {
            viewModel.handleIncomingClassInviteUri(uriString)
            intent.data = null
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.syncNotificationsFromStorageAndDue()
    }
}


