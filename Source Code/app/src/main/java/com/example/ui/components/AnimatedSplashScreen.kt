package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.tr
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class SplashCharmSpec(
    val kind: Int, // 0=orange, 1=flower, 2=heart, 3=droplet, 4=crescent, 5=sparkle, 6=clock, 7=diamond, 8=leaf, 9=cloud
    val angleDeg: Float,
    val distFrac: Float, // fraction of minDimension from Capi center
    val sizeDp: Float,
    val color: Color,
    val accent: Color,
    val phaseOffset: Float
)

private val SPLASH_CHARMS = listOf(
    SplashCharmSpec(0, -148f, 0.37f, 28f, Color(0xFFFB923C), Color(0xFF22C55E), 0.0f), // Capi Yuzu Orange
    SplashCharmSpec(1, -104f, 0.40f, 30f, Color(0xFF818CF8), Color(0xFFE0E7FF), 0.7f), // Lavender Flower
    SplashCharmSpec(5, -62f, 0.36f, 24f, Color(0xFFFACC15), Color(0xFFFFFBEB), 1.4f),  // Golden Sparkle
    SplashCharmSpec(4, -22f, 0.41f, 28f, Color(0xFF6366F1), Color(0xFFC7D2FE), 2.1f),  // Crescent Moon
    SplashCharmSpec(3, 20f, 0.39f, 26f, Color(0xFF38BDF8), Color(0xFFE0F2FE), 2.8f),   // Hydration Drop
    SplashCharmSpec(2, 160f, 0.38f, 26f, Color(0xFFFB7185), Color(0xFFFFE4E6), 3.5f),  // Coral Heart
    SplashCharmSpec(6, 128f, 0.34f, 28f, Color(0xFF4F46E5), Color(0xFFFFFFFF), 4.2f),  // Pomodoro Clock
    SplashCharmSpec(8, -176f, 0.42f, 26f, Color(0xFF34D399), Color(0xFFD1FAE5), 4.9f), // Mint Leaf
    SplashCharmSpec(7, 48f, 0.34f, 24f, Color(0xFFA855F7), Color(0xFFF3E8FF), 5.6f),   // Violet Diamond
    SplashCharmSpec(9, -124f, 0.28f, 24f, Color(0xFF60A5FA), Color(0xFFFFFFFF), 1.1f)  // Mini Cloud
)

/**
 * 60fps Playful Kinetic Splash Screen inspired by radial sticker-burst motion design,
 * tailored to Capydence's signature Chibi Capi mascot & productivity charm universe.
 *
 * Stage 1 (0–320ms): 3 glowing tokens drop & bounce into center
 * Stage 2 (260–960ms): Chibi Capi springs into center while 10 productivity charms burst radially outward
 * Stage 3 (620–1200ms): Editorial wordmark & smart personal greeting reveal cleanly below
 */
@Composable
fun AnimatedSplashScreen(
    userName: String,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background == DarkBg

    // Choreographed entrance animatables
    val dropProgress = remember { Animatable(0f) }
    val burstProgress = remember { Animatable(0f) }
    val capiScale = remember { Animatable(0.22f) }
    val capiAlpha = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val textSlideY = remember { Animatable(24f) }

    LaunchedEffect(Unit) {
        // Wait 2 vsync frames so cold-start layout & GPU shaders settle before motion starts (eliminates frame-0 stutter!)
        withFrameNanos { }
        withFrameNanos { }

        // Stage 1: Playful token drop-in
        launch {
            dropProgress.animateTo(1f, tween(320, easing = FastOutSlowInEasing))
        }
        // Stage 2: Radial charm burst + bouncy Chibi Capi pop-in
        launch {
            delay(200L)
            launch { capiAlpha.animateTo(1f, tween(200)) }
            launch {
                capiScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.60f,
                        stiffness = Spring.StiffnessMediumLow
                    )
                )
            }
            launch {
                burstProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = 0.68f,
                        stiffness = Spring.StiffnessLow
                    )
                )
            }
        }
        // Stage 3: Crisp typography reveal
        launch {
            delay(560L)
            launch { textAlpha.animateTo(1f, tween(420, easing = FastOutSlowInEasing)) }
            launch { textSlideY.animateTo(0f, tween(420, easing = FastOutSlowInEasing)) }
        }

        delay(2050L)
        onFinished()
    }

    // Single lightweight draw-phase floating transition (0 recompositions/sec!)
    val inf = rememberInfiniteTransition(label = "kinetic_splash_float")
    val floatPhase = inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Restart),
        label = "charm_bob_phase"
    )

    val cleanFirstName = remember(userName) {
        userName.trim()
            .split(Regex("[\\s._-]+"))
            .firstOrNull { token ->
                token.length >= 2 &&
                    token.any { it.isLetter() } &&
                    !token.equals("Pengguna", ignoreCase = true) &&
                    !token.equals("User", ignoreCase = true) &&
                    !token.equals("Tamu", ignoreCase = true) &&
                    !token.equals("Guest", ignoreCase = true)
            }
            ?.replaceFirstChar { it.uppercase() }
    }

    val bgBrush = if (isDark) {
        Brush.verticalGradient(listOf(Color(0xFF101325), Color(0xFF171B34), Color(0xFF121528)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFFDFBFF), Color(0xFFF7F4FF), Color(0xFFFFFAF5)))
    }
    val inkPrimary = if (isDark) Color(0xFFF8FAFF) else Color(0xFF151828)
    val inkMuted = if (isDark) Color(0xFF9BA4C4) else Color(0xFF6B7280)

    val reusablePath1 = remember { Path() }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
            .drawWithCache {
                val cx = size.width * 0.5f
                val cy = size.height * 0.42f
                val bloomR = (size.minDimension * 0.48f).coerceAtLeast(1f)
                val cachedBloom = Brush.radialGradient(
                    colors = listOf(
                        (if (isDark) CMRPrimary else Color(0xFFDDD6FE)).copy(alpha = 0.34f),
                        (if (isDark) CMRTeal else Color(0xFFFDE68A)).copy(alpha = 0.13f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = bloomR
                )
                onDrawBehind {
                    drawCircle(brush = cachedBloom, radius = bloomR, center = Offset(cx, cy))
                }
            }
            .testTag("animated_splash_screen")
    ) {
        // Full-Screen 60fps Radial Charm Burst & Floating Sticker Canvas (0 per-frame allocations!)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.42f
            val minDim = size.minDimension
            val drop = dropProgress.value
            val burst = burstProgress.value
            val t = floatPhase.value

            // Stage 1: Dropping golden/indigo tokens before they burst into charms
            if (burst < 0.35f) {
                val dropAlpha = (1f - burst / 0.35f).coerceIn(0f, 1f)
                val y1 = -24.dp.toPx() + (cy + 24.dp.toPx()) * drop
                val y2 = -52.dp.toPx() + (cy + 32.dp.toPx()) * drop
                val y3 = -80.dp.toPx() + (cy + 40.dp.toPx()) * drop
                drawCircle(Color(0xFFFBBF24).copy(alpha = dropAlpha), 14.dp.toPx(), Offset(cx + 22.dp.toPx() * (1f - drop), y1))
                drawCircle(CMRPrimary.copy(alpha = dropAlpha), 11.dp.toPx(), Offset(cx - 28.dp.toPx() * (1f - drop), y2))
                drawCircle(CMRMint.copy(alpha = dropAlpha), 9.dp.toPx(), Offset(cx + 8.dp.toPx() * (1f - drop), y3))
            }

            // Stage 2: 10 Playful Productivity Charms bursting radially & bobbing gently around Chibi Capi
            if (burst > 0.01f) {
                SPLASH_CHARMS.forEach { charm ->
                    val rad = charm.angleDeg * (PI / 180.0)
                    val targetDist = minDim * charm.distFrac * burst
                    val bobY = sin(t + charm.phaseOffset) * 5.dp.toPx() * burst
                    val bobX = cos(t * 0.8f + charm.phaseOffset) * 3.dp.toPx() * burst
                    val px = cx + (cos(rad) * targetDist).toFloat() + bobX
                    val py = cy + (sin(rad) * targetDist).toFloat() + bobY
                    val r = (charm.sizeDp * 0.5f).dp.toPx() * burst.coerceIn(0.1f, 1.15f)
                    val rot = sin(t + charm.phaseOffset) * 9f

                    drawSplashCharm(
                        kind = charm.kind,
                        center = Offset(px, py),
                        r = r,
                        rotationDeg = rot,
                        color = charm.color,
                        accent = charm.accent,
                        p1 = reusablePath1
                    )
                }

                // Tiny confetti dots scattered lightly for 60fps kinetic joy
                for (i in 0..7) {
                    val a = (i * 45f + 18f) * (PI / 180.0)
                    val d = minDim * (0.26f + (i % 3) * 0.08f) * burst
                    val dotX = cx + (cos(a) * d).toFloat()
                    val dotY = cy + (sin(a) * d).toFloat() + sin(t * 1.3f + i) * 3.dp.toPx()
                    val dotCol = when (i % 4) {
                        0 -> CMRPrimary
                        1 -> Color(0xFFFB923C)
                        2 -> CMRMint
                        else -> Color(0xFF38BDF8)
                    }
                    drawCircle(dotCol.copy(alpha = 0.65f * burst.coerceIn(0f, 1f)), 3.2.dp.toPx(), Offset(dotX, dotY))
                }
            }
        }

        // Foreground: Chibi Capi Hero Centerpiece + Crisp Editorial Wordmark
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 32.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.weight(0.76f))

            // Chibi Capi springing right into the center of the radial charm halo
            Box(
                modifier = Modifier
                    .size(164.dp)
                    .graphicsLayer {
                        scaleX = capiScale.value
                        scaleY = capiScale.value
                        alpha = capiAlpha.value
                        translationY = sin(floatPhase.value) * 4.dp.toPx()
                    },
                contentAlignment = Alignment.Center
            ) {
                CapybaraMascot(
                    mood = CapybaraMood.HERO_WAVE,
                    size = 152.dp,
                    animated = false
                )
            }

            Spacer(modifier = Modifier.height(42.dp))

            // Crisp Editorial Typography matching the clean airy layout of the reference video
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.graphicsLayer {
                    alpha = textAlpha.value
                    translationY = textSlideY.value
                }
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                color = inkPrimary,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.9).sp
                            )
                        ) {
                            append("capydence")
                        }
                        withStyle(
                            SpanStyle(
                                color = CMRPrimary,
                                fontWeight = FontWeight.Black
                            )
                        ) {
                            append(".")
                        }
                    },
                    fontSize = 36.sp,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = if (cleanFirstName != null) {
                        tr("Halo, $cleanFirstName! Ritme harianmu siap.", "Hi, $cleanFirstName! Your daily rhythm is ready.")
                    } else {
                        tr("Ritme harianmu. Kendali di tanganmu.", "Your daily rhythm. In your control.")
                    },
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = inkMuted,
                    textAlign = TextAlign.Center,
                    lineHeight = 20.sp
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // Subtle 3-dot breathing indicator at the bottom
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.graphicsLayer { alpha = textAlpha.value }
            ) {
                val dotColors = listOf(CMRPrimary, Color(0xFFFB923C), CMRMint)
                dotColors.forEachIndexed { idx, col ->
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .graphicsLayer {
                                val wave = 0.65f + 0.45f * sin(floatPhase.value * 1.4f + idx * 1.2f)
                                scaleX = wave
                                scaleY = wave
                            }
                            .clip(CircleShape)
                            .background(col)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawSplashCharm(
    kind: Int,
    center: Offset,
    r: Float,
    rotationDeg: Float,
    color: Color,
    accent: Color,
    p1: Path
) {
    rotate(degrees = rotationDeg, pivot = center) {
        when (kind) {
            0 -> { // Capi Yuzu Orange
                drawCircle(color, r, center)
                drawCircle(Color.White.copy(alpha = 0.28f), r * 0.34f, Offset(center.x - r * 0.3f, center.y - r * 0.3f))
                drawOval(accent, Offset(center.x - r * 0.1f, center.y - r * 1.25f), Size(r * 0.7f, r * 0.42f))
            }
            1 -> { // 6-Petal Soft Flower
                for (i in 0 until 6) {
                    val a = i * (PI / 3.0)
                    drawCircle(
                        color,
                        r * 0.46f,
                        Offset(center.x + (cos(a) * r * 0.52f).toFloat(), center.y + (sin(a) * r * 0.52f).toFloat())
                    )
                }
                drawCircle(accent, r * 0.36f, center)
            }
            2 -> { // Coral Heart
                p1.reset()
                p1.moveTo(center.x, center.y + r * 0.85f)
                p1.cubicTo(center.x - r * 1.2f, center.y + r * 0.1f, center.x - r * 0.9f, center.y - r * 0.95f, center.x, center.y - r * 0.32f)
                p1.cubicTo(center.x + r * 0.9f, center.y - r * 0.95f, center.x + r * 1.2f, center.y + r * 0.1f, center.x, center.y + r * 0.85f)
                p1.close()
                drawPath(p1, color)
            }
            3 -> { // Hydration Droplet
                p1.reset()
                p1.moveTo(center.x, center.y - r)
                p1.cubicTo(center.x + r * 0.9f, center.y + r * 0.1f, center.x + r * 0.75f, center.y + r, center.x, center.y + r)
                p1.cubicTo(center.x - r * 0.75f, center.y + r, center.x - r * 0.9f, center.y + r * 0.1f, center.x, center.y - r)
                p1.close()
                drawPath(p1, color)
                drawCircle(accent.copy(alpha = 0.75f), r * 0.22f, Offset(center.x - r * 0.22f, center.y + r * 0.25f))
            }
            4 -> { // Fast 2-curve Bezier Crescent Moon (zero PathOperation.Difference overhead!)
                p1.reset()
                p1.moveTo(center.x + r * 0.28f, center.y - r * 0.96f)
                p1.cubicTo(
                    center.x + r * 1.15f, center.y - r * 0.55f,
                    center.x + r * 1.10f, center.y + r * 0.72f,
                    center.x + r * 0.16f, center.y + r * 0.98f
                )
                p1.cubicTo(
                    center.x + r * 0.62f, center.y + r * 0.45f,
                    center.x + r * 0.65f, center.y - r * 0.42f,
                    center.x + r * 0.28f, center.y - r * 0.96f
                )
                p1.close()
                drawPath(p1, color)
            }
            5 -> { // 4-Point Diamond Sparkle
                p1.reset()
                val inner = r * 0.28f
                p1.moveTo(center.x, center.y - r)
                p1.quadraticTo(center.x + inner, center.y - inner, center.x + r, center.y)
                p1.quadraticTo(center.x + inner, center.y + inner, center.x, center.y + r)
                p1.quadraticTo(center.x - inner, center.y + inner, center.x - r, center.y)
                p1.quadraticTo(center.x - inner, center.y - inner, center.x, center.y - r)
                p1.close()
                drawPath(p1, color)
            }
            6 -> { // Mini Pomodoro Clock
                drawCircle(color, r, center)
                drawLine(accent, center, Offset(center.x, center.y - r * 0.52f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
                drawLine(accent, center, Offset(center.x + r * 0.40f, center.y + r * 0.15f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)
            }
            7 -> { // Faceted Violet Diamond
                p1.reset()
                p1.moveTo(center.x, center.y - r)
                p1.lineTo(center.x + r * 0.78f, center.y)
                p1.lineTo(center.x, center.y + r)
                p1.lineTo(center.x - r * 0.78f, center.y)
                p1.close()
                drawPath(p1, color)
                drawCircle(accent.copy(alpha = 0.65f), r * 0.22f, Offset(center.x, center.y - r * 0.25f))
            }
            8 -> { // Mint Leaf
                p1.reset()
                p1.moveTo(center.x - r * 0.8f, center.y + r * 0.6f)
                p1.quadraticTo(center.x - r * 0.7f, center.y - r * 0.9f, center.x + r * 0.85f, center.y - r * 0.7f)
                p1.quadraticTo(center.x + r * 0.7f, center.y + r * 0.9f, center.x - r * 0.8f, center.y + r * 0.6f)
                p1.close()
                drawPath(p1, color)
                drawLine(accent, Offset(center.x - r * 0.65f, center.y + r * 0.45f), Offset(center.x + r * 0.55f, center.y - r * 0.45f), strokeWidth = 1.6.dp.toPx(), cap = StrokeCap.Round)
            }
            else -> { // Soft Mini Cloud
                drawRoundRect(color, Offset(center.x - r, center.y - r * 0.15f), Size(r * 2f, r * 0.95f), CornerRadius(r * 0.5f, r * 0.5f))
                drawCircle(color, r * 0.58f, Offset(center.x - r * 0.35f, center.y - r * 0.22f))
                drawCircle(color, r * 0.72f, Offset(center.x + r * 0.22f, center.y - r * 0.32f))
            }
        }
    }
}
