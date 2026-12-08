package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CMRDefaults
import com.example.model.CMRState
import com.example.model.PomodoroPhase
import com.example.model.SubRoute
import com.example.ui.i18n.CMRLang
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.ui.theme.*
import com.example.util.PrayerTimesCalculator
import com.example.viewmodel.CMRViewModel
import kotlinx.coroutines.delay
import java.util.Date
import kotlin.math.PI
import kotlin.math.sin

/**
 * #SOFTDAY Breathing Space Zen Mode Overlay.
 * Supports both dreamy Pastel Light Mode and rich Velvety Twilight Dark Mode,
 * featuring a translucent 3D glass ring/dome cradling multi-expression animated Capi,
 * interactive hydration/prayer/posture reminder cards, and clean 2-pill controls.
 */
@Composable
fun ZenFocusOverlay(
    state: CMRState,
    viewModel: CMRViewModel,
    onExit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val secondsLeft by viewModel.focusSecondsLeft.collectAsState()
    val isRunning by viewModel.focusRunning.collectAsState()
    val pomodoroPhase by viewModel.pomodoroPhase.collectAsState()
    val haptic = LocalHapticFeedback.current
    val lang = LocalAppLanguage.current
    val isDark = MaterialTheme.colorScheme.background == DarkBg
    val isBreak = pomodoroPhase == PomodoroPhase.BREAK
    val today = CMRDefaults.toDateKey()

    val activeSubject = state.studySchedule.linkedTaskTitle?.takeIf { it.isNotBlank() }
        ?: state.studySchedule.subject
    val activeTrack = state.tracks.getOrNull(state.music.trackIndex) ?: state.tracks.firstOrNull()
    val waterMlToday = if (state.waterDate == today) state.waterMlToday else 0
    val waterGoalMl = state.waterGoalMl.coerceIn(500, 6000)

    val nextPrayerLabel = remember(
        state.prayerReminderEnabled,
        state.prayerCity,
        state.prayerLatitude,
        state.prayerLongitude,
        state.prayerUtcOffset,
        state.timezone,
        lang
    ) {
        if (!state.prayerReminderEnabled) null
        else {
            val sched = PrayerTimesCalculator.calculateForState(state, Date())
            val np = PrayerTimesCalculator.getNextPrayer(sched)
            "${CMRLang.prayerName(np.name, lang)} · ${np.timeHHmm}"
        }
    }

    val maxSec = ((if (isBreak) state.studySchedule.breakMinutes else state.studySchedule.focusMinutes).coerceAtLeast(1) * 60).toFloat()
    val progress = if (maxSec > 0f) ((maxSec - secondsLeft) / maxSec).coerceIn(0f, 1f) else 0f

    // Living Studying Capi expression cycle: ONE consistent studying Capi model that shifts
    // expressions naturally every ~6 seconds as the timer ticks (or immediately on tap!)
    val studyExpressions = remember {
        listOf(
            StudyCapiExpression.WRITING_DEEP,
            StudyCapiExpression.THINKING_AHA,
            StudyCapiExpression.BLINK_CHEER,
            StudyCapiExpression.MUSIC_VIBE
        )
    }
    var tapMoodOffset by remember { mutableIntStateOf(0) }
    val activeStudyExpression = when {
        isBreak -> StudyCapiExpression.BREAK_TEA
        !isRunning -> StudyCapiExpression.PAUSED_WAIT
        else -> {
            val autoIdx = ((secondsLeft / 6) + tapMoodOffset) % studyExpressions.size
            studyExpressions[autoIdx.coerceIn(0, studyExpressions.lastIndex)]
        }
    }
    val studyMoodCaption = when (activeStudyExpression) {
        StudyCapiExpression.WRITING_DEEP -> tr("Capi lagi mencatat bersamamu...", "Capi is taking notes with you...")
        StudyCapiExpression.THINKING_AHA -> tr("Aha! Ketemu alurnya!", "Aha! Finding the flow!")
        StudyCapiExpression.BLINK_CHEER -> tr("Keren, lanjutkan pelan-pelan!", "Doing great, keep going!")
        StudyCapiExpression.MUSIC_VIBE -> tr("Menikmati ritme fokus tenang", "Vibing in calm focus flow")
        StudyCapiExpression.BREAK_TEA -> tr("Rehat dulu sambil minum hangat", "Sipping a warm break cup")
        StudyCapiExpression.PAUSED_WAIT -> tr("Capi menunggu kamu mulai...", "Capi is waiting for you to start...")
    }

    // Cycling interactive Reminder Cards (0 = Posture/Breath, 1 = Hydration +250ml, 2 = Prayer if enabled)
    val reminderCount = if (nextPrayerLabel != null) 3 else 2
    var activeReminderIdx by remember { mutableIntStateOf(0) }
    LaunchedEffect(reminderCount) {
        while (true) {
            delay(14000L)
            activeReminderIdx = (activeReminderIdx + 1) % reminderCount
        }
    }

    // Smooth infinite breathing + drifting clouds animation
    val inf = rememberInfiniteTransition(label = "softday_zen_env")
    val breathFraction by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "zen_breath"
    )
    val cloudPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "zen_clouds"
    )

    // Adaptive SoftDay Light & Velvety Twilight Dark palettes
    val bgBrush = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(Color(0xFF171B36), Color(0xFF251F49), Color(0xFF1A2544))
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(Color(0xFFFFF6EE), Color(0xFFFDECE5), Color(0xFFF3ECFF))
        )
    }
    val primaryInk = if (isDark) Color(0xFFF8FAFF) else Color(0xFF191B26)
    val secondaryInk = if (isDark) Color(0xFFBDC6E4) else Color(0xFF6B7088)
    val topCircleBg = if (isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.86f)
    val badgeBg = if (isDark) CMRPrimaryLight.copy(alpha = 0.25f) else Color(0xFFEBE2FF)
    val badgeFg = if (isDark) Color(0xFFE0D9FF) else Color(0xFF5D46B8)
    val cardBg = if (isDark) Color(0xFF242B4D).copy(alpha = 0.88f) else Color.White.copy(alpha = 0.84f)
    val cardBorder = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
            .testTag("zen_focus_overlay")
    ) {
        // Dreamy Drifting SoftDay Clouds (Pastel Cream/Lavender in Light, Luminous Twilight Clouds + Stars in Dark)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val drift1 = sin(cloudPhase * 2f * PI.toFloat()) * w * 0.045f
            val drift2 = sin((cloudPhase + 0.35f) * 2f * PI.toFloat()) * w * 0.035f

            val cloudPeach = if (isDark) Color(0xFF6B46C1).copy(alpha = 0.22f) else Color(0xFFFFD6BF).copy(alpha = 0.56f)
            val cloudLav = if (isDark) Color(0xFF4F46E5).copy(alpha = 0.24f) else Color(0xFFE4D8FF).copy(alpha = 0.62f)
            val cloudPearl = if (isDark) Color(0xFF38BDF8).copy(alpha = 0.12f) else Color.White.copy(alpha = 0.72f)

            // Upper-left billowing cloud cluster
            drawCircle(cloudLav, radius = w * 0.34f, center = Offset(w * 0.12f + drift1, h * 0.28f))
            drawCircle(cloudPeach, radius = w * 0.26f, center = Offset(w * 0.26f - drift2, h * 0.21f))
            // Upper-right billowing cloud cluster
            drawCircle(cloudPeach, radius = w * 0.32f, center = Offset(w * 0.88f - drift1, h * 0.26f))
            drawCircle(cloudLav, radius = w * 0.24f, center = Offset(w * 0.78f + drift2, h * 0.36f))
            // Lower soft horizon cloud puffs framing the timer
            drawCircle(cloudPearl, radius = w * 0.38f, center = Offset(w * 0.18f + drift2, h * 0.62f))
            drawCircle(cloudPearl, radius = w * 0.36f, center = Offset(w * 0.84f - drift2, h * 0.60f))
            drawCircle(cloudLav, radius = w * 0.30f, center = Offset(w * 0.50f + drift1 * 0.5f, h * 0.74f))

            if (isDark) {
                // Soft twinkling twilight stars
                val stars = listOf(
                    Triple(0.14f, 0.12f, 2.2f),
                    Triple(0.84f, 0.14f, 2.5f),
                    Triple(0.28f, 0.18f, 1.8f),
                    Triple(0.72f, 0.19f, 2.0f),
                    Triple(0.10f, 0.44f, 1.7f),
                    Triple(0.91f, 0.42f, 2.1f),
                    Triple(0.22f, 0.52f, 1.6f),
                    Triple(0.80f, 0.50f, 1.8f)
                )
                stars.forEachIndexed { i, (sx, sy, sr) ->
                    val tw = 0.35f + 0.65f * ((sin((cloudPhase * 2f + i * 0.27f) * 2f * PI.toFloat()) + 1f) / 2f)
                    drawCircle(
                        color = Color(0xFFE0E7FF).copy(alpha = tw * 0.75f),
                        radius = sr.dp.toPx(),
                        center = Offset(w * sx, h * sy)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Header: Circular Back | Title + Duration Pill | Circular Sound Toggle
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onExit,
                        shape = CircleShape,
                        color = topCircleBg,
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier
                            .size(42.dp)
                            .testTag("zen_exit_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = tr("Kembali", "Back"),
                                tint = primaryInk,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Text(
                        text = if (isBreak) tr("Ruang Rehat", "Breathing Space") else activeSubject,
                        color = primaryInk,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 12.dp)
                    )

                    Surface(
                        onClick = {
                            if (activeTrack != null) {
                                viewModel.togglePlayPause()
                            } else {
                                onExit()
                                viewModel.navigateToSub(SubRoute.Musik)
                            }
                        },
                        shape = CircleShape,
                        color = topCircleBg,
                        border = BorderStroke(1.dp, cardBorder),
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when {
                                    activeTrack == null -> Icons.Default.Headphones
                                    state.music.isPlaying -> Icons.AutoMirrored.Filled.VolumeUp
                                    else -> Icons.AutoMirrored.Filled.VolumeOff
                                },
                                contentDescription = tr("Audio fokus", "Focus audio"),
                                tint = if (state.music.isPlaying) cmrPrimaryAccent() else primaryInk,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Soft Lavender Duration Pill Badge
                Surface(
                    shape = CircleShape,
                    color = badgeBg
                ) {
                    val mins = if (isBreak) state.studySchedule.breakMinutes else state.studySchedule.focusMinutes
                    Text(
                        text = if (isBreak) {
                            tr("Rehat $mins menit", "$mins-minute reset")
                        } else {
                            tr("Fokus $mins menit", "$mins-minute focus")
                        },
                        color = badgeFg,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                    )
                }
            }

            // Centerpiece: Translucent 3D Glass Ring / Dome Cradling Multi-Expression Animated Capi
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val domeScale = 0.96f + 0.06f * breathFraction
                val floatY = -5f * breathFraction

                Box(
                    modifier = Modifier
                        .size(236.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            tapMoodOffset = (tapMoodOffset + 1) % studyExpressions.size
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // Back translucent glowing glass dome & progress halo
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = domeScale
                                scaleY = domeScale
                            }
                    ) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val domeR = size.minDimension * 0.37f

                        // Outer dreamy breathing glow
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    (if (isDark) CMRPrimaryLight else Color(0xFFFFCBA8)).copy(alpha = 0.36f),
                                    (if (isDark) CMRPrimaryPurple else Color(0xFFD5C2FF)).copy(alpha = 0.18f),
                                    Color.Transparent
                                ),
                                center = Offset(cx, cy),
                                radius = size.minDimension * 0.50f
                            ),
                            radius = size.minDimension * 0.50f,
                            center = Offset(cx, cy)
                        )

                        // Back translucent crystal sphere dome behind Capi
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (isDark) 0.14f else 0.55f),
                                    (if (isDark) Color(0xFF9F7AEA) else Color(0xFFF3E4FF)).copy(alpha = if (isDark) 0.18f else 0.32f),
                                    Color.White.copy(alpha = if (isDark) 0.06f else 0.12f)
                                ),
                                center = Offset(cx - domeR * 0.22f, cy - domeR * 0.28f),
                                radius = domeR * 1.15f
                            ),
                            radius = domeR,
                            center = Offset(cx, cy - 6.dp.toPx())
                        )
                        // Subtle dome rim stroke
                        drawCircle(
                            color = Color.White.copy(alpha = if (isDark) 0.28f else 0.78f),
                            radius = domeR,
                            center = Offset(cx, cy - 6.dp.toPx()),
                            style = Stroke(width = 1.6.dp.toPx())
                        )

                        // Warm glowing peach-gold cushion pool under Capi
                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    (if (isDark) Color(0xFFFBBF24) else Color(0xFFFFD89C)).copy(alpha = if (isDark) 0.35f else 0.65f),
                                    (if (isDark) Color(0xFFA78BFA) else Color(0xFFFFC5B5)).copy(alpha = if (isDark) 0.16f else 0.32f),
                                    Color.Transparent
                                ),
                                center = Offset(cx, cy + domeR * 0.42f),
                                radius = domeR * 0.95f
                            ),
                            topLeft = Offset(cx - domeR * 0.92f, cy + domeR * 0.10f),
                            size = Size(domeR * 1.84f, domeR * 0.68f)
                        )
                    }

                    // Living Animated Studying Capi Floating Inside Glass Dome
                    Box(
                        modifier = Modifier
                            .offset(y = (-6).dp)
                            .graphicsLayer { translationY = floatY },
                        contentAlignment = Alignment.Center
                    ) {
                        CapybaraStudyMascot(
                            expression = activeStudyExpression,
                            isRunning = isRunning,
                            size = 152.dp
                        )
                    }

                    // Front Concentric Luminous Progress Ring (100% aligned with the crystal glass dome!)
                    val progressStartColor = if (isBreak) cmrAmberAccent() else cmrPrimaryAccent()
                    val progressEndColor = if (isBreak) Color(0xFFFB7185) else CMRPrimaryPurple
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = domeScale
                                scaleY = domeScale
                            }
                    ) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f - 6.dp.toPx()
                        val domeR = size.minDimension * 0.37f
                        val ringTopLeft = Offset(cx - domeR, cy - domeR)
                        val ringSize = Size(domeR * 2f, domeR * 2f)
                        val strokePx = 5.dp.toPx()

                        // Subtle translucent track hugging the exact dome rim
                        drawArc(
                            color = (if (isDark) Color.White else progressStartColor).copy(alpha = if (isDark) 0.16f else 0.14f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = ringTopLeft,
                            size = ringSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )

                        // Live progress arc sweeping smoothly around the crystal dome
                        val clampedProgress = progress.coerceIn(0f, 1f)
                        if (clampedProgress > 0.005f) {
                            val sweep = 360f * clampedProgress
                            drawArc(
                                brush = Brush.sweepGradient(
                                    colors = listOf(progressStartColor, progressEndColor, progressStartColor),
                                    center = Offset(cx, cy)
                                ),
                                startAngle = -90f,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = ringTopLeft,
                                size = ringSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )

                            // Luminous tip orb riding the leading edge of the progress ring
                            val tipAngleRad = (-90f + sweep) * (PI / 180.0)
                            val tipX = cx + (kotlin.math.cos(tipAngleRad) * domeR).toFloat()
                            val tipY = cy + (sin(tipAngleRad) * domeR).toFloat()
                            drawCircle(
                                color = progressStartColor.copy(alpha = 0.34f),
                                radius = 7.5.dp.toPx(),
                                center = Offset(tipX, tipY)
                            )
                            drawCircle(
                                color = Color.White,
                                radius = 3.8.dp.toPx(),
                                center = Offset(tipX, tipY)
                            )
                        }
                    }
                }

                // Live Study Capi Micro-Caption Pill + Giant Crisp Timer
                Surface(
                    shape = CircleShape,
                    color = topCircleBg,
                    border = BorderStroke(1.dp, cardBorder)
                ) {
                    Text(
                        text = studyMoodCaption,
                        color = secondaryInk,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 5.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = when {
                            !isRunning && progress > 0.02f -> tr("Sesi dijeda sejenak", "Session paused")
                            !isRunning -> tr("Siap mulai fokus tenang", "Ready for calm focus")
                            isBreak && breathFraction < 0.5f -> tr("Tarik napas pelan", "Breathe in slowly")
                            isBreak -> tr("Hembuskan dengan tenang", "Exhale gently")
                            breathFraction < 0.5f -> tr("Fokus satu langkah kecil", "Stay gently in flow")
                            else -> tr("Tarik napas pelan", "Breathe in slowly")
                        },
                        color = primaryInk,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = CMRDefaults.formatSecondsToTime(secondsLeft),
                        color = primaryInk,
                        fontSize = 58.sp,
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum")
                    )
                    Text(
                        text = tr("Waktu tersisa", "Time remaining"),
                        color = secondaryInk,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }

                // Quick Adaptive Duration Presets (shown cleanly when paused before start)
                if (!isRunning && !isBreak) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            Triple(tr("Ringan 15m", "Light 15m"), 15, 5),
                            Triple(tr("Standar 25m", "Classic 25m"), 25, 5),
                            Triple(tr("Deep 45m", "Deep 45m"), 45, 10)
                        ).forEach { (label, fMin, bMin) ->
                            val selected = state.studySchedule.focusMinutes == fMin
                            Surface(
                                onClick = { viewModel.applyAdaptivePomodoroPreset(fMin, bMin) },
                                shape = CircleShape,
                                color = if (selected) cmrActivePillContainerColor() else topCircleBg,
                                border = if (selected) null else BorderStroke(1.dp, cardBorder)
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) Color.White else primaryInk,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Bottom Section: Interactive SoftDay Reminder Card + 2-Pill Action Controls
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // SoftDay Frosted Reminder Card (Posture / Hydration +250ml / Next Prayer)
                Surface(
                    onClick = { activeReminderIdx = (activeReminderIdx + 1) % reminderCount },
                    shape = RoundedCornerShape(24.dp),
                    color = cardBg,
                    border = BorderStroke(1.dp, cardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AnimatedContent(
                            targetState = activeReminderIdx % reminderCount,
                            transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(200)) },
                            label = "zen_reminder_card"
                        ) { cardIdx ->
                            when (cardIdx) {
                                1 -> {
                                    // Hydration Reminder with 1-tap +250ml action
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = cmrSkyAccent().copy(alpha = 0.16f),
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.WaterDrop,
                                                    contentDescription = null,
                                                    tint = cmrSkyAccent(),
                                                    modifier = Modifier.size(21.dp)
                                                )
                                            }
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = tr("Jaga cairan tubuhmu.", "Stay hydrated."),
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = primaryInk
                                            )
                                            Text(
                                                text = tr(
                                                    "Air hari ini $waterMlToday / $waterGoalMl ml",
                                                    "Today's water $waterMlToday / $waterGoalMl ml"
                                                ),
                                                fontSize = 12.sp,
                                                color = secondaryInk
                                            )
                                        }
                                        Surface(
                                            onClick = {
                                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                viewModel.addWaterMl(250)
                                            },
                                            shape = CircleShape,
                                            color = cmrSkyAccent().copy(alpha = 0.20f)
                                        ) {
                                            Text(
                                                text = "+250ml",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = cmrSkyAccent(),
                                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                                2 -> {
                                    // Prayer Reminder Card
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = cmrMintAccent().copy(alpha = 0.16f),
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.NotificationsActive,
                                                    contentDescription = null,
                                                    tint = cmrMintAccent(),
                                                    modifier = Modifier.size(21.dp)
                                                )
                                            }
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = tr("Pengingat Waktu Sholat", "Next Prayer Reminder"),
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = primaryInk
                                            )
                                            Text(
                                                text = nextPrayerLabel ?: tr("Jadwal sholat aktif", "Prayer schedule active"),
                                                fontSize = 12.sp,
                                                color = secondaryInk
                                            )
                                        }
                                    }
                                }
                                else -> {
                                    // Classic SoftDay Calm Posture & Breathing Reminder
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = cmrPrimaryAccent().copy(alpha = 0.15f),
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.Air,
                                                    contentDescription = null,
                                                    tint = cmrPrimaryAccent(),
                                                    modifier = Modifier.size(21.dp)
                                                )
                                            }
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = tr("Rilekskan bahumu.", "Let your shoulders drop."),
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = primaryInk
                                            )
                                            Text(
                                                text = tr(
                                                    "Temukan ritme yang nyaman, fokus perlahan.",
                                                    "Find a rhythm that feels easy."
                                                ),
                                                fontSize = 12.sp,
                                                color = secondaryInk
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Subtle reminder page dots + tap hint
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(reminderCount) { i ->
                                val active = (activeReminderIdx % reminderCount) == i
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 3.dp)
                                        .width(if (active) 16.dp else 5.dp)
                                        .height(5.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (active) cmrPrimaryAccent()
                                            else secondaryInk.copy(alpha = 0.28f)
                                        )
                                )
                            }
                        }
                    }
                }

                // SoftDay Signature 2-Pill Action Bar: Pause/Start + End Session
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.toggleFocusRunning()
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isDark) CMRPrimaryLight else Color(0xFF141724),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("zen_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isRunning) tr("Jeda", "Pause") else tr("Mulai", "Start"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }

                    OutlinedButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            viewModel.finishFocusSession()
                        },
                        shape = CircleShape,
                        border = BorderStroke(
                            1.2.dp,
                            if (isDark) Color.White.copy(alpha = 0.28f) else Color(0xFF191B26).copy(alpha = 0.28f)
                        ),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isDark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.65f),
                            contentColor = primaryInk
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                    ) {
                        Text(
                            text = if (isBreak) tr("Lewati jeda", "Skip reset") else tr("Akhiri sesi", "End session"),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 14.5.sp
                        )
                    }
                }
            }
        }
    }
}
