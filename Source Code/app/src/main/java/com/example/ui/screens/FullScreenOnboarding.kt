package com.example.ui.screens

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.auth.AuthManager
import com.example.ui.components.CMRAppLogo
import com.example.ui.components.CapybaraMascot
import com.example.ui.components.CapybaraMood
import com.example.ui.theme.*
import com.example.viewmodel.CMRViewModel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

private data class WaveOnboardingSlide(
    val badge: String,
    val title: String,
    val subtitle: String,
    val mood: CapybaraMood,
    val accentColor: Color,
    val waveColors: List<Color>,
    val secondaryWaveColor: Color,
    val chips: List<String>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullScreenOnboarding(
    viewModel: CMRViewModel,
    canDismiss: Boolean = false,
    onDismissReopened: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isSigningIn by remember { mutableStateOf(false) }

    val waveSlides = remember {
        listOf(
            WaveOnboardingSlide(
                badge = "Ritme Harian",
                title = "Atur Ritme Tanpa Stres",
                subtitle = "Satukan jadwal kuliah, target tidur sehat, dan energi harianmu bersama Capi si kapibara santai.",
                mood = CapybaraMood.CHILL_FLOAT,
                accentColor = CMRPrimary,
                waveColors = listOf(Color(0xFF4338CA), CMRPrimary, CMRSky),
                secondaryWaveColor = Color(0xFF60A5FA),
                chips = listOf("Skor Ritme 0–100", "Cek Energi Harian")
            ),
            WaveOnboardingSlide(
                badge = "Agenda & Kelas",
                title = "Jadwal & Kelas Terpadu",
                subtitle = "Pantau tugas pribadi, kelas bersama real-time, dan deteksi bentrok jadwal otomatis tanpa ribet.",
                mood = CapybaraMood.ORGANIZER,
                accentColor = CMRTeal,
                waveColors = listOf(Color(0xFF0F766E), CMRTeal, Color(0xFF2563EB)),
                secondaryWaveColor = Color(0xFF34D399),
                chips = listOf("Deteksi Bentrok", "Kelas Real-time")
            ),
            WaveOnboardingSlide(
                badge = "Fokus & Musik",
                title = "Fokus Mengalir, Target Tuntas",
                subtitle = "Nyalakan Mode Zen Pomodoro ditemani playlist musik lokal dari perangkatmu agar belajar makin nyaman.",
                mood = CapybaraMood.FOCUS_MUSIC,
                accentColor = CMRPrimaryPurple,
                waveColors = listOf(Color(0xFF4F46E5), CMRPrimaryPurple, CMRRose),
                secondaryWaveColor = Color(0xFFA855F7),
                chips = listOf("Mode Zen Pomodoro", "Musik Lokal")
            )
        )
    }

    val totalPages = waveSlides.size + 1 // 3 Editorial Wave slides (Concept 2) + 1 Hero Portal slide (Concept 1)
    val pagerState = rememberPagerState(pageCount = { totalPages })
    val isFinalPage = pagerState.currentPage == totalPages - 1

    val triggerGoogleSignIn: () -> Unit = {
        if (!isSigningIn && context is Activity) {
            isSigningIn = true
            AuthManager.signInWithGoogle(
                activity = context,
                credentialManager = credentialManager,
                scope = coroutineScope,
                onSuccess = { user ->
                    isSigningIn = false
                    viewModel.handleGoogleSignInSuccess(user)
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

    val activeAccent by animateColorAsState(
        targetValue = if (isFinalPage) CMRPrimary else waveSlides[pagerState.currentPage].accentColor,
        animationSpec = tween(350),
        label = "onboarding_accent"
    )

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("fullscreen_onboarding"),
        color = MaterialTheme.colorScheme.background
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize()
            ) { page ->
                if (page < waveSlides.size) {
                    EditorialWaveSlideContent(
                        slide = waveSlides[page],
                        pageIndex = page,
                        totalPages = totalPages,
                        activeAccent = activeAccent,
                        onSkip = {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(totalPages - 1)
                            }
                        },
                        onNext = {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(page + 1)
                            }
                        }
                    )
                } else {
                    HeroPortalFinalSlide(
                        isSigningIn = isSigningIn,
                        onGoogleSignIn = triggerGoogleSignIn,
                        onContinueAsGuest = { viewModel.completeOnboarding() }
                    )
                }
            }

            // Floating Minimal Top Brand Pill & Optional Dismiss Action
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = if (isFinalPage) 0.90f else 0.88f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CMRAppLogo(size = 24.dp, shape = CircleShape, elevation = 0.dp)
                        Text(
                            text = "ChronoMemo",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                if (canDismiss) {
                    Surface(
                        onClick = onDismissReopened,
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = "Tutup",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Concept 2 (Editorial Illustrated Wave Stage + Clean Surface Sheet + Slim Progress Bar).
 */
@Composable
private fun EditorialWaveSlideContent(
    slide: WaveOnboardingSlide,
    pageIndex: Int,
    totalPages: Int,
    activeAccent: Color,
    onSkip: () -> Unit,
    onNext: () -> Unit
) {
    val bgColor = MaterialTheme.colorScheme.background
    val infinite = rememberInfiniteTransition(label = "wave_stage_$pageIndex")
    val waveDrift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_drift"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
    ) {
        // Top 56% Dynamic Organic Wave Art Stage
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.56f),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val driftPx = sin(waveDrift) * h * 0.025f

                // Soft tinted upper-left backdrop
                drawRect(color = bgColor)

                // Main sweeping diagonal organic ribbon (inspired by Reference Image 2)
                val primaryRibbon = Path().apply {
                    moveTo(0f, h * 0.14f + driftPx)
                    quadraticTo(w * 0.35f, h * 0.03f - driftPx, w, h * 0.18f + driftPx * 0.6f)
                    lineTo(w, h * 0.84f - driftPx * 0.5f)
                    quadraticTo(w * 0.55f, h * 0.99f + driftPx, 0f, h * 0.86f - driftPx)
                    close()
                }
                drawPath(
                    path = primaryRibbon,
                    brush = Brush.linearGradient(
                        colors = slide.waveColors,
                        start = Offset(0f, 0f),
                        end = Offset(w, h)
                    )
                )

                // Layered translucent inner wave for editorial depth
                val innerWave = Path().apply {
                    moveTo(0f, h * 0.27f - driftPx * 0.8f)
                    quadraticTo(w * 0.48f, h * 0.14f + driftPx, w, h * 0.30f - driftPx * 0.5f)
                    lineTo(w, h * 0.74f + driftPx * 0.5f)
                    quadraticTo(w * 0.42f, h * 0.88f - driftPx, 0f, h * 0.76f + driftPx * 0.7f)
                    close()
                }
                drawPath(
                    path = innerWave,
                    color = slide.secondaryWaveColor.copy(alpha = 0.26f)
                )

                // Subtle floating ambient circles
                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = w * 0.16f,
                    center = Offset(w * 0.84f, h * 0.28f - driftPx)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.10f),
                    radius = w * 0.11f,
                    center = Offset(w * 0.16f, h * 0.72f + driftPx)
                )

                // Crisp curved organic surface edge cutting cleanly at the bottom
                val bottomCut = Path().apply {
                    moveTo(0f, h * 0.91f)
                    quadraticTo(w * 0.50f, h * 0.81f, w, h * 0.92f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(path = bottomCut, color = bgColor)
            }

            // Animated Capybara Mascot centered on the wave stage
            CapybaraMascot(
                mood = slide.mood,
                size = 225.dp,
                modifier = Modifier.padding(top = 28.dp)
            )
        }

        // Bottom 44% Crisp Editorial Typography + Slim Progress + Skip/Next Row
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .weight(0.44f)
                .padding(horizontal = 26.dp)
                .padding(bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Subtle category pill
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = slide.accentColor.copy(alpha = 0.12f)
                ) {
                    Text(
                        text = slide.badge.uppercase(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.sp,
                        color = slide.accentColor,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }

                Text(
                    text = slide.title,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onBackground
                )

                Text(
                    text = slide.subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    lineHeight = 21.sp,
                    modifier = Modifier.padding(horizontal = 6.dp)
                )

                // Compact 2-chip highlights (clean, airy, zero clutter)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    slide.chips.forEach { chip ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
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
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Sleek Horizontal Segmented Progress Bar + Skip / Next (Reference Image 2 Footer)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(0.56f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(totalPages) { idx ->
                        val isActive = idx == pageIndex
                        val isPassed = idx < pageIndex
                        val targetWeight = if (isActive) 2.2f else 1f
                        val barColor by animateColorAsState(
                            targetValue = when {
                                isActive -> activeAccent
                                isPassed -> activeAccent.copy(alpha = 0.45f)
                                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.28f)
                            },
                            animationSpec = tween(300),
                            label = "bar_color_$idx"
                        )
                        Box(
                            modifier = Modifier
                                .weight(targetWeight)
                                .height(4.dp)
                                .clip(CircleShape)
                                .background(barColor)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onSkip) {
                        Text(
                            text = "Lewati",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Button(
                        onClick = onNext,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = activeAccent),
                        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                        modifier = Modifier.testTag("onboarding_next_button")
                    ) {
                        Text(
                            text = "Lanjutkan",
                            fontWeight = FontWeight.Bold,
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
            }
        }
    }
}

/**
 * Concept 1 (Dynamic Tilted Layered Cards + Hero Capybara Popping Out + Glowing Portal Ring).
 */
@Composable
private fun HeroPortalFinalSlide(
    isSigningIn: Boolean,
    onGoogleSignIn: () -> Unit,
    onContinueAsGuest: () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background == DarkBg
    val infinite = rememberInfiniteTransition(label = "portal_hero")

    val ringRotation by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring_rotation"
    )
    val pulseScale by infinite.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val cardFloat by infinite.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "card_float"
    )

    val ambientBackdrop = if (isDark) {
        Brush.verticalGradient(listOf(Color(0xFF10162C), Color(0xFF1A1F4B), Color(0xFF10162C)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFEEF1FF), Color(0xFFDDE3FF), Color(0xFFF6F7FF)))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ambientBackdrop)
            .navigationBarsPadding()
    ) {
        // Peeking Decorative Mini Floating Cards on Left & Right (Reference Image 1 depth vibe)
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = CMRPrimary.copy(alpha = if (isDark) 0.35f else 0.22f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = (-34).dp, y = (-70).dp)
                .size(width = 84.dp, height = 112.dp)
                .graphicsLayer {
                    rotationZ = -12f
                    translationY = cardFloat
                }
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.Bottom
            ) {
                Text("09:00", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.9f))
                Text("Kuliah", fontSize = 9.sp, color = Color.White.copy(alpha = 0.7f))
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = CMRPrimaryPurple.copy(alpha = if (isDark) 0.35f else 0.22f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .offset(x = 32.dp, y = 40.dp)
                .size(width = 86.dp, height = 116.dp)
                .graphicsLayer {
                    rotationZ = 11f
                    translationY = -cardFloat
                }
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.Bottom
            ) {
                Text("Fokus", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White.copy(alpha = 0.9f))
                Text("25 mnt", fontSize = 9.sp, color = Color.White.copy(alpha = 0.7f))
            }
        }

        // Scrollable Main Composition so it fits gracefully on every Android screen size
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(top = 56.dp, bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Layered Dynamic Tilted Hero Stage (Image 1 Signature Layout)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(430.dp),
                contentAlignment = Alignment.TopCenter
            ) {
                // Back Tall Tilted Gradient Card
                Surface(
                    shape = RoundedCornerShape(32.dp),
                    color = Color.Transparent,
                    modifier = Modifier
                        .fillMaxWidth(0.88f)
                        .height(315.dp)
                        .padding(top = 18.dp)
                        .graphicsLayer {
                            rotationZ = -4.2f
                            translationY = cardFloat * 0.7f
                        }
                        .shadow(16.dp, RoundedCornerShape(32.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF5B6DF6),
                                        CMRPrimary,
                                        CMRPrimaryPurple
                                    )
                                )
                            )
                    )
                }

                // Animated Hero Capybara Popping Boldly Out Over the Tilted Card!
                CapybaraMascot(
                    mood = CapybaraMood.HERO_WAVE,
                    size = 215.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .offset(y = (-6).dp)
                )

                // Overlapping Foreground Deep-Indigo Glass Card ("Masuk ke ChronoMemo" + Glowing Ring)
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = Color.Transparent,
                    border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.30f)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(0.94f)
                        .graphicsLayer {
                            rotationZ = 1.6f
                        }
                        .shadow(20.dp, RoundedCornerShape(30.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        Color(0xFF1E2A8A).copy(alpha = 0.94f),
                                        CMRPrimary.copy(alpha = 0.96f),
                                        Color(0xFF6D28D9).copy(alpha = 0.95f)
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
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color.White.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = Color(0xFFFDE68A),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Ditenagai Taurus AI · Gemini",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "Masuk ke",
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White,
                                    letterSpacing = 0.4.sp
                                )
                                Text(
                                    text = "ChronoMemo",
                                    fontSize = 27.sp,
                                    fontWeight = FontWeight.Light,
                                    color = Color(0xFFE0E7FF),
                                    letterSpacing = 2.6.sp
                                )
                            }

                            Text(
                                text = "Sinkronkan agenda, kelas, dan ritme belajar lintas perangkat bersama Capi & Taurus AI.",
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.84f),
                                textAlign = TextAlign.Center,
                                lineHeight = 17.sp
                            )

                            // Signature Animated Glowing Portal Ring Button (Inspired by Image 1)
                            Box(
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .clickable(enabled = !isSigningIn, onClick = onGoogleSignIn),
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .graphicsLayer {
                                            scaleX = pulseScale
                                            scaleY = pulseScale
                                        }
                                ) {
                                    val strokeW = 3.dp.toPx()
                                    val inset = strokeW
                                    drawCircle(
                                        color = Color.White.copy(alpha = 0.14f),
                                        radius = size.minDimension * 0.46f
                                    )
                                    drawCircle(
                                        color = Color.White.copy(alpha = 0.25f),
                                        radius = size.minDimension * 0.46f,
                                        style = Stroke(width = 1.5.dp.toPx())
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
                                        startAngle = ringRotation,
                                        sweepAngle = 220f,
                                        useCenter = false,
                                        topLeft = Offset(inset, inset),
                                        size = Size(size.width - inset * 2, size.height - inset * 2),
                                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                                    )
                                }

                                if (isSigningIn) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(26.dp),
                                        strokeWidth = 2.4.dp,
                                        color = Color.White
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.Fingerprint,
                                        contentDescription = "Masuk ke ChronoMemo",
                                        tint = Color.White,
                                        modifier = Modifier.size(30.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Primary Auth Actions (Clear IMK Affordance + Existing Test Tags Preserved)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onGoogleSignIn,
                    enabled = !isSigningIn,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CMRPrimary,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("google_signin_button")
                ) {
                    if (isSigningIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.2.dp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Menghubungkan ke Google...", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Masuk dengan Akun Google",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                }

                OutlinedButton(
                    onClick = onContinueAsGuest,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("skip_signin_button"),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.72f),
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                ) {
                    Text("Mulai Tanpa Akun", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                }
            }
        }
    }
}
