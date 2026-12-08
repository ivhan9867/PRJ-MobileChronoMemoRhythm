package com.example.ui.screens

import android.Manifest
import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.auth.AuthManager
import com.example.ui.components.CapybaraMascot
import com.example.ui.components.CapybaraMood
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.ui.theme.*
import com.example.util.LocationHelper
import com.example.viewmodel.CMRViewModel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

private data class WaveOnboardingSlide(
    val badge: String,
    val title: String,
    val subtitle: String,
    val mood: CapybaraMood,
    val accentColor: Color,
    val chips: List<String>
)

private data class StagePalette(
    val start: Color,
    val mid: Color,
    val end: Color,
    val ribbon: Color
)

private fun lerpPalette(a: StagePalette, b: StagePalette, t: Float): StagePalette {
    val f = t.coerceIn(0f, 1f)
    return StagePalette(
        start = lerp(a.start, b.start, f),
        mid = lerp(a.mid, b.mid, f),
        end = lerp(a.end, b.end, f),
        ribbon = lerp(a.ribbon, b.ribbon, f)
    )
}

enum class OnboardingMode {
    INTRO_SLIDES,
    FINGERPRINT_PORTAL
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullScreenOnboarding(
    viewModel: CMRViewModel,
    mode: OnboardingMode = OnboardingMode.INTRO_SLIDES,
    onIntroSlidesComplete: () -> Unit = {},
    canDismiss: Boolean = false,
    onDismissReopened: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isSigningIn by remember { mutableStateOf(false) }

    val lang = LocalAppLanguage.current
    val isEn = lang == "en"
    val waveSlides = remember(isEn) {
        if (isEn) {
            listOf(
                WaveOnboardingSlide(
                    badge = "Daily Rhythm",
                    title = "Stay Balanced, Zero Stress",
                    subtitle = "Classes, sleep, hydration, and daily prayer times in one calm rhythm with Capi.",
                    mood = CapybaraMood.CHILL_FLOAT,
                    accentColor = CMRPrimary,
                    chips = listOf("Rhythm Score", "Drink & Prayer")
                ),
                WaveOnboardingSlide(
                    badge = "Calendar & Circles",
                    title = "Classes & Tasks in Sync",
                    subtitle = "Keep personal tasks, class circles, and conflict alerts organized without clutter.",
                    mood = CapybaraMood.ORGANIZER,
                    accentColor = CMRTeal,
                    chips = listOf("Smart Agenda", "Class Circles")
                ),
                WaveOnboardingSlide(
                    badge = "Focus & Music",
                    title = "Calm Focus, Real Progress",
                    subtitle = "Run gentle Pomodoro blocks with Capi and your own study soundtrack.",
                    mood = CapybaraMood.FOCUS_MUSIC,
                    accentColor = CMRPrimaryPurple,
                    chips = listOf("Soft Pomodoro", "Local Music")
                )
            )
        } else {
            listOf(
                WaveOnboardingSlide(
                    badge = "Ritme Harian",
                    title = "Atur Hari Tanpa Stres",
                    subtitle = "Kuliah, tidur, minum air, dan jadwal ibadah dalam satu ritme tenang bareng Capi.",
                    mood = CapybaraMood.CHILL_FLOAT,
                    accentColor = CMRPrimary,
                    chips = listOf("Skor Ritme", "Air & Ibadah")
                ),
                WaveOnboardingSlide(
                    badge = "Agenda & Kelas",
                    title = "Jadwal & Kelas Serba Rapi",
                    subtitle = "Kelola tugas, circle kelas bareng teman, dan deteksi jam bentrok otomatis.",
                    mood = CapybaraMood.ORGANIZER,
                    accentColor = CMRTeal,
                    chips = listOf("Agenda Pintar", "Circle Kelas")
                ),
                WaveOnboardingSlide(
                    badge = "Fokus & Musik",
                    title = "Fokus Tenang, Target Tuntas",
                    subtitle = "Mulai sesi Pomodoro santai ditemani Capi dan musik lokal favoritmu.",
                    mood = CapybaraMood.FOCUS_MUSIC,
                    accentColor = CMRPrimaryPurple,
                    chips = listOf("Pomodoro Tenang", "Musik Lokal")
                )
            )
        }
    }

    val stagePalettes = remember {
        listOf(
            StagePalette(Color(0xFF3F37C9), CMRPrimary, CMRSky, Color(0xFF60A5FA)),
            StagePalette(Color(0xFF0F766E), CMRTeal, Color(0xFF2563EB), Color(0xFF34D399)),
            StagePalette(Color(0xFF4F46E5), CMRPrimaryPurple, CMRRose, Color(0xFFC084FC)),
            StagePalette(Color(0xFF242878), CMRPrimary, Color(0xFF6D28D9), Color(0xFF818CF8))
        )
    }

    val isPortalOnly = mode == OnboardingMode.FINGERPRINT_PORTAL
    val totalPages = if (isPortalOnly) 1 else waveSlides.size
    val pagerState = rememberPagerState(pageCount = { totalPages })
    val isFinalPage = isPortalOnly
    val isDark = MaterialTheme.colorScheme.background == DarkBg
    val bgColor = MaterialTheme.colorScheme.background

    // Continuous scroll progress for seamless wave & color morphing
    val scrollProgress by remember(isPortalOnly) {
        derivedStateOf {
            if (isPortalOnly) {
                3f
            } else {
                (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                    .coerceIn(0f, (waveSlides.size - 1).toFloat())
            }
        }
    }
    val portalBlend = if (isPortalOnly) 1f else 0f

    val activeAccent by animateColorAsState(
        targetValue = if (isPortalOnly) CMRPrimary else waveSlides[pagerState.currentPage.coerceIn(0, waveSlides.lastIndex)].accentColor,
        animationSpec = tween(320),
        label = "onboarding_accent"
    )

    // Continuous living wave drift shared across slides (read only inside Canvas for 0 recompositions/sec!)
    val infinite = rememberInfiniteTransition(label = "continuous_onboarding_backdrop")
    val waveDriftState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_drift"
    )

    val executeGoogleSignIn: () -> Unit = {
        if (!isSigningIn && context is Activity) {
            isSigningIn = true
            AuthManager.signInWithGoogle(
                activity = context,
                credentialManager = credentialManager,
                scope = coroutineScope,
                onSuccess = { user ->
                    isSigningIn = false
                    viewModel.detectAndApplyUserLocation(silent = true)
                    viewModel.handleGoogleSignInSuccess(user, isSilent = false)
                    if (canDismiss) onDismissReopened()
                },
                onError = { errorMsg ->
                    isSigningIn = false
                    viewModel.showToast(errorMsg)
                },
                onCancelled = {
                    isSigningIn = false
                }
            )
        }
    }

    val executeGuestEntry: () -> Unit = {
        viewModel.detectAndApplyUserLocation(silent = true)
        if (canDismiss) {
            onDismissReopened()
        } else {
            viewModel.completeOnboarding(showWelcomeAnimation = true)
        }
    }

    // Request location permission right before entering the app so prayer times immediately match user's real location
    var pendingEntryAction by remember { mutableStateOf<String?>(null) }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.detectAndApplyUserLocation(silent = true)
        val next = pendingEntryAction
        pendingEntryAction = null
        when (next) {
            "google" -> executeGoogleSignIn()
            "guest" -> executeGuestEntry()
        }
    }

    val triggerGoogleSignIn: () -> Unit = {
        if (LocationHelper.hasLocationPermission(context)) {
            executeGoogleSignIn()
        } else {
            pendingEntryAction = "google"
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        }
    }

    val triggerGuestEntry: () -> Unit = {
        if (LocationHelper.hasLocationPermission(context)) {
            executeGuestEntry()
        } else {
            pendingEntryAction = "guest"
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        }
    }

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("fullscreen_onboarding"),
        color = bgColor
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // 1. CONTINUOUS SEAMLESS PANORAMIC BACKGROUND (Morphs smoothly from Concept 2 Waves -> Concept 1 Portal)
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                val idxA = scrollProgress.toInt().coerceIn(0, stagePalettes.lastIndex)
                val idxB = (idxA + 1).coerceIn(0, stagePalettes.lastIndex)
                val frac = scrollProgress - idxA
                val palette = lerpPalette(stagePalettes[idxA], stagePalettes[idxB], frac)

                val phaseShift = waveDriftState.value + scrollProgress * 1.35f
                val driftY = sin(phaseShift) * h * 0.016f
                val waveAlpha = (1f - portalBlend * 0.92f).coerceIn(0f, 1f)

                // Ambient base backdrop (morphs softly toward soft indigo-lavender on final page)
                val portalBgTop = if (isDark) Color(0xFF10162C) else Color(0xFFEAEEFF)
                val portalBgMid = if (isDark) Color(0xFF1A2050) else Color(0xFFDCE3FF)
                val portalBgBot = if (isDark) Color(0xFF10162C) else Color(0xFFF6F7FF)

                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            lerp(bgColor, portalBgTop, portalBlend),
                            lerp(bgColor, portalBgMid, portalBlend),
                            lerp(bgColor, portalBgBot, portalBlend)
                        )
                    )
                )

                // Sweeping continuous panoramic diagonal wave (Slides 1-3, smoothly receding into Slide 4)
                if (waveAlpha > 0.01f) {
                    val stageBottom = h * (0.55f + portalBlend * 0.14f)
                    val topSlopeLeft = h * (0.08f + 0.04f * sin(scrollProgress * 1.6f)) + driftY
                    val topSlopeRight = h * (0.14f - 0.03f * sin(scrollProgress * 1.6f)) - driftY * 0.6f

                    val primaryRibbon = Path().apply {
                        moveTo(0f, topSlopeLeft)
                        quadraticTo(w * 0.42f, topSlopeLeft - h * 0.06f - driftY, w, topSlopeRight)
                        lineTo(w, stageBottom - h * 0.03f - driftY * 0.5f)
                        quadraticTo(w * 0.50f, stageBottom + h * 0.08f + driftY, 0f, stageBottom - h * 0.01f - driftY)
                        close()
                    }
                    drawPath(
                        path = primaryRibbon,
                        brush = Brush.linearGradient(
                            colors = listOf(
                                palette.start.copy(alpha = waveAlpha),
                                palette.mid.copy(alpha = waveAlpha),
                                palette.end.copy(alpha = waveAlpha)
                            ),
                            start = Offset(0f, topSlopeLeft),
                            end = Offset(w, stageBottom)
                        )
                    )

                    // Flowing secondary translucent inner wave ribbon
                    val innerRibbon = Path().apply {
                        moveTo(0f, topSlopeLeft + h * 0.09f - driftY * 0.8f)
                        quadraticTo(w * 0.52f, topSlopeLeft + h * 0.01f + driftY, w, topSlopeRight + h * 0.09f - driftY * 0.4f)
                        lineTo(w, stageBottom - h * 0.09f + driftY * 0.5f)
                        quadraticTo(w * 0.42f, stageBottom + h * 0.01f - driftY, 0f, stageBottom - h * 0.08f + driftY * 0.7f)
                        close()
                    }
                    drawPath(
                        path = innerRibbon,
                        color = palette.ribbon.copy(alpha = 0.25f * waveAlpha)
                    )

                    // Soft floating decorative spheres with horizontal parallax
                    val orbShiftX = (scrollProgress * w * 0.12f)
                    drawCircle(
                        color = Color.White.copy(alpha = 0.13f * waveAlpha),
                        radius = w * 0.16f,
                        center = Offset((w * 0.86f - orbShiftX).coerceIn(w * 0.1f, w * 0.95f), h * 0.18f - driftY)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.09f * waveAlpha),
                        radius = w * 0.11f,
                        center = Offset((w * 0.14f + orbShiftX * 0.6f).coerceIn(w * 0.08f, w * 0.9f), h * 0.42f + driftY)
                    )

                    // Crisp curved organic edge separating wave art from editorial bottom area
                    val cutY = h * (0.52f + portalBlend * 0.48f)
                    val bottomCut = Path().apply {
                        moveTo(0f, cutY + h * 0.03f)
                        quadraticTo(w * 0.50f, cutY - h * 0.055f, w, cutY + h * 0.035f)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }
                    drawPath(path = bottomCut, color = bgColor.copy(alpha = waveAlpha))
                }

                // Soft luminous ambient glow on Final Portal Slide (Concept 1)
                if (portalBlend > 0.01f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                CMRPrimary.copy(alpha = 0.20f * portalBlend),
                                CMRPrimaryPurple.copy(alpha = 0.08f * portalBlend),
                                Color.Transparent
                            ),
                            center = Offset(w * 0.5f, h * 0.34f),
                            radius = w * 0.62f
                        ),
                        radius = w * 0.62f,
                        center = Offset(w * 0.5f, h * 0.34f)
                    )
                }
            }

            // 2. FOREGROUND LAYOUT: TOP BAR + SEAMLESS PAGER + PERSISTENT MORPHING FOOTER
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Clean uncluttered top area (only shows Close button when reopened from Settings)
                if (canDismiss) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            onClick = onDismissReopened,
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                        ) {
                            Text(
                                text = tr("Tutup", "Close"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // Seamless Horizontal Pager with Smooth Page-Offset Parallax
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { page ->
                    val relOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                    val absOffset = abs(relOffset).coerceIn(0f, 1f)

                    if (!isPortalOnly) {
                        EditorialWaveSlideBody(
                            slide = waveSlides[page.coerceIn(0, waveSlides.lastIndex)],
                            relOffset = relOffset,
                            absOffset = absOffset
                        )
                    } else {
                        HeroPortalFinalSlideBody(
                            relOffset = relOffset,
                            absOffset = absOffset,
                            isDark = isDark,
                            isSigningIn = isSigningIn,
                            onEnterPortal = triggerGuestEntry
                        )
                    }
                }

                // Persistent Smoothly Morphing Footer (Never jumps or cuts between slides)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp)
                        .padding(top = 6.dp, bottom = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Continuous Animated Segmented Pill Progress Bar (only on 3 intro slides)
                    if (!isPortalOnly) {
                        Row(
                            modifier = Modifier.fillMaxWidth(0.46f),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            repeat(totalPages) { idx ->
                                val isActive = pagerState.currentPage == idx
                                val isPassed = idx < pagerState.currentPage
                                val barWeight by animateFloatAsState(
                                    targetValue = if (isActive) 2.3f else 1f,
                                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                    label = "bar_weight_$idx"
                                )
                                val barColor by animateColorAsState(
                                    targetValue = when {
                                        isActive -> activeAccent
                                        isPassed -> activeAccent.copy(alpha = 0.45f)
                                        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.30f)
                                    },
                                    animationSpec = tween(280),
                                    label = "bar_color_$idx"
                                )
                                Box(
                                    modifier = Modifier
                                        .weight(barWeight)
                                        .height(4.dp)
                                        .clip(CircleShape)
                                        .background(barColor)
                                )
                            }
                        }
                    }

                    // Morphing Bottom Controls (Intro Slides 1-3: Lewati / Lanjutkan -> Login; Fingerprint Portal: Enter)
                    AnimatedContent(
                        targetState = isFinalPage,
                        transitionSpec = {
                            (fadeIn(tween(260)) + slideInVertically(tween(260)) { it / 4 })
                                .togetherWith(fadeOut(tween(180)))
                        },
                        label = "onboarding_footer_actions"
                    ) { onFinal ->
                        if (!onFinal) {
                            val isLastIntroSlide = pagerState.currentPage == totalPages - 1
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = {
                                        if (canDismiss) onDismissReopened() else onIntroSlidesComplete()
                                    }
                                ) {
                                    Text(
                                        text = tr("Lewati", "Skip"),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                Button(
                                    onClick = {
                                        if (isLastIntroSlide) {
                                            if (canDismiss) onDismissReopened() else onIntroSlidesComplete()
                                        } else {
                                            coroutineScope.launch {
                                                pagerState.animateScrollToPage(
                                                    (pagerState.currentPage + 1).coerceAtMost(totalPages - 1)
                                                )
                                            }
                                        }
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = activeAccent),
                                    contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                                    modifier = Modifier.testTag("onboarding_next_button")
                                ) {
                                    Text(
                                        text = if (isLastIntroSlide) {
                                            if (canDismiss) tr("Selesai", "Done") else tr("Masuk", "Continue")
                                        } else {
                                            tr("Lanjutkan", "Next")
                                        },
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 14.sp,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = triggerGuestEntry,
                                    enabled = !isSigningIn,
                                    shape = RoundedCornerShape(18.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = CMRPrimary,
                                        contentColor = Color.White
                                    ),
                                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 4.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .testTag("onboarding_enter_portal_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Fingerprint,
                                        contentDescription = null,
                                        modifier = Modifier.size(21.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = tr("Mulai Masuk ke Capydence", "Enter Capydence"),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp
                                    )
                                }

                                Text(
                                    text = tr(
                                        "Ketuk tombol di atas atau ikon sidik jari untuk memulai",
                                        "Tap the button above or the fingerprint portal to begin"
                                    ),
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Slides 1-3 Body (Concept 2): Floating animated Capybara over the continuous panoramic wave
 * + clean Poppins editorial copy below with silky parallax choreography.
 */
@Composable
private fun EditorialWaveSlideBody(
    slide: WaveOnboardingSlide,
    relOffset: Float,
    absOffset: Float
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Upper 3D studio stage framing 3D Capi cleanly over the continuous wave ribbon
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.57f),
            contentAlignment = Alignment.Center
        ) {
            // Soft 3D halo ring & glass pedestal spotlight behind 3D Capi
            Canvas(
                modifier = Modifier
                    .size(236.dp)
                    .graphicsLayer {
                        val s = 1f - absOffset * 0.10f
                        scaleX = s
                        scaleY = s
                        alpha = (1f - absOffset * 0.45f).coerceIn(0.15f, 1f)
                    }
            ) {
                val c = Offset(size.width / 2f, size.height / 2f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.34f),
                            Color.White.copy(alpha = 0.12f),
                            Color.Transparent
                        ),
                        center = c,
                        radius = size.minDimension * 0.50f
                    ),
                    radius = size.minDimension * 0.50f,
                    center = c
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.24f),
                    radius = size.minDimension * 0.39f,
                    center = c,
                    style = Stroke(width = 1.6.dp.toPx())
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = size.minDimension * 0.46f,
                    center = c,
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            CapybaraMascot(
                mood = slide.mood,
                size = 224.dp,
                modifier = Modifier.graphicsLayer {
                    val s = 1f - absOffset * 0.14f
                    scaleX = s
                    scaleY = s
                    translationX = relOffset * -44f
                    rotationZ = relOffset * -5f
                    alpha = (1f - absOffset * 0.35f).coerceIn(0.25f, 1f)
                }
            )
        }

        // Lower crisp editorial typography area
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.43f)
                .graphicsLayer {
                    translationX = relOffset * -18f
                    alpha = (1f - absOffset * 0.75f).coerceIn(0f, 1f)
                }
                .padding(top = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = slide.accentColor.copy(alpha = 0.12f)
            ) {
                Text(
                    text = slide.badge.uppercase(),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp,
                    color = slide.accentColor,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = slide.title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = slide.subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                lineHeight = 21.sp,
                modifier = Modifier.padding(horizontal = 8.dp)
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                slide.chips.forEach { chip ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.24f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = slide.accentColor,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = chip,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Slide 4 Body (Concept 1): Dynamic tilted layered glass cards + Hero Capybara popping out
 * + glowing animated launch ring, balanced cleanly above the persistent auth footer.
 */
@Composable
private fun HeroPortalFinalSlideBody(
    relOffset: Float,
    absOffset: Float,
    isDark: Boolean,
    isSigningIn: Boolean,
    onEnterPortal: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "portal_hero_body")

    val ringRotationState = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_rotation"
    )
    val pulseScaleState = infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val cardFloatState = infinite.animateFloat(
        initialValue = -3.5f,
        targetValue = 3.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "card_float"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 22.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        // Subtle peeking side mini cards (Reference Image 1 depth)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CMRPrimary.copy(alpha = if (isDark) 0.32f else 0.20f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = (-30).dp, y = (-54).dp)
                .size(width = 76.dp, height = 98.dp)
                .graphicsLayer {
                    rotationZ = -12f
                    translationY = cardFloatState.value
                    alpha = (1f - absOffset).coerceIn(0f, 1f)
                }
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.Bottom
            ) {
                Text("09:00", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.9f))
                Text(tr("Kuliah", "Class"), fontSize = 9.sp, color = Color.White.copy(alpha = 0.72f))
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = CMRPrimaryPurple.copy(alpha = if (isDark) 0.32f else 0.20f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = 28.dp, y = 44.dp)
                .size(width = 78.dp, height = 102.dp)
                .graphicsLayer {
                    rotationZ = 11f
                    translationY = -cardFloatState.value
                    alpha = (1f - absOffset).coerceIn(0f, 1f)
                }
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.Bottom
            ) {
                Text(tr("Fokus", "Focus"), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.9f))
                Text(tr("25 mnt", "25 min"), fontSize = 9.sp, color = Color.White.copy(alpha = 0.72f))
            }
        }

        // Centered Layered Tilted Hero Composition with 3D Spotlight
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(412.dp)
                .graphicsLayer {
                    val s = 1f - absOffset * 0.08f
                    scaleX = s
                    scaleY = s
                    translationX = relOffset * -28f
                    alpha = (1f - absOffset * 0.45f).coerceIn(0.15f, 1f)
                },
            contentAlignment = Alignment.TopCenter
        ) {
            // Back Tall Tilted Gradient Card with 3D spotlight halo
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .height(290.dp)
                    .padding(top = 20.dp)
                    .graphicsLayer {
                        rotationZ = -3.8f
                        translationY = cardFloatState.value * 0.6f
                    }
                    .shadow(16.dp, RoundedCornerShape(30.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    Color(0xFF6376FF),
                                    CMRPrimary,
                                    CMRPrimaryPurple
                                )
                            )
                        )
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.34f),
                                    Color.White.copy(alpha = 0.06f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.5f, size.height * 0.36f),
                                radius = size.width * 0.52f
                            ),
                            radius = size.width * 0.52f,
                            center = Offset(size.width * 0.5f, size.height * 0.36f)
                        )
                    }
                }
            }

            // 3D Hero Capybara popping cheerfully out over the tilted card!
            CapybaraMascot(
                mood = CapybaraMood.HERO_WAVE,
                size = 210.dp,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = (-8).dp)
            )

            // Foreground Deep-Indigo Glass Card ("Masuk ke ChronoMemo" + Glowing Ring)
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.30f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(0.94f)
                    .graphicsLayer {
                        rotationZ = 1.2f
                    }
                    .shadow(18.dp, RoundedCornerShape(28.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF2837A8).copy(alpha = 0.94f),
                                    CMRPrimary.copy(alpha = 0.96f),
                                    Color(0xFF7C3AED).copy(alpha = 0.95f)
                                )
                            )
                        )
                        .padding(horizontal = 22.dp, vertical = 20.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = tr("Mulai Harimu", "Start Your Day"),
                                fontSize = 23.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White,
                                letterSpacing = 0.3.sp
                            )
                            Text(
                                text = tr("Bersama Capi", "With Capi"),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Light,
                                color = Color(0xFFE0E7FF),
                                letterSpacing = 1.8.sp
                            )
                        }

                        Text(
                            text = tr(
                                "Simpan jadwal kuliah, target minum, waktu ibadah, dan ritme belajarmu di satu tempat.",
                                "Keep classes, hydration, prayer times, and study sessions synced in one place."
                            ),
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.88f),
                            textAlign = TextAlign.Center,
                            lineHeight = 17.sp
                        )

                        // Glowing Animated Portal Launch Ring (Reference Image 1 Signature)
                        Box(
                            modifier = Modifier
                                .padding(top = 4.dp)
                                .size(66.dp)
                                .clip(CircleShape)
                                .clickable(enabled = !isSigningIn, onClick = onEnterPortal),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        scaleX = pulseScaleState.value
                                        scaleY = pulseScaleState.value
                                    }
                            ) {
                                val strokeW = 2.8.dp.toPx()
                                val inset = strokeW
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.14f),
                                    radius = size.minDimension * 0.46f
                                )
                                drawCircle(
                                    color = Color.White.copy(alpha = 0.26f),
                                    radius = size.minDimension * 0.46f,
                                    style = Stroke(width = 1.4.dp.toPx())
                                )
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            Color(0xFF93C5FD),
                                            Color.White,
                                            Color.Transparent
                                        )
                                    ),
                                    startAngle = ringRotationState.value,
                                    sweepAngle = 220f,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = Size(size.width - inset * 2, size.height - inset * 2),
                                    style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                )
                            }

                            if (isSigningIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    strokeWidth = 2.2.dp,
                                    color = Color.White
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Fingerprint,
                                    contentDescription = "Masuk ke Capydence",
                                    tint = Color.White,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
