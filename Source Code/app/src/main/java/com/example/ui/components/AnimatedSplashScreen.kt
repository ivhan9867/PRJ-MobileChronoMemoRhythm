package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import kotlin.math.sin

/**
 * Editorial Minimalist Kinetic Splash Screen.
 * Choreographed 3-stage entrance:
 * 1. Soft luminous mesh bloom + squircle portal spring-in
 * 2. Precision sweeping orbital rhythm arc + Capi rising from inside the portal
 * 3. Masked editorial typography reveal + subtle 3-dot breathing signature
 */
@Composable
fun AnimatedSplashScreen(
    userName: String,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background == DarkBg

    // Choreographed entrance animatables
    val bloomAlpha = remember { Animatable(0f) }
    val portalScale = remember { Animatable(0.72f) }
    val portalAlpha = remember { Animatable(0f) }
    val arcSweep = remember { Animatable(0f) }
    val mascotRisePx = remember { Animatable(48f) }
    val mascotScale = remember { Animatable(0.82f) }
    val textAlpha = remember { Animatable(0f) }
    val textSlideY = remember { Animatable(22f) }

    LaunchedEffect(Unit) {
        // Stage 1: Bloom & Squircle Portal spring entrance
        launch { bloomAlpha.animateTo(1f, tween(650, easing = FastOutSlowInEasing)) }
        launch { portalAlpha.animateTo(1f, tween(340, easing = FastOutSlowInEasing)) }
        launch {
            portalScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        // Stage 2: Precision sweeping rhythm arc & Capi rise
        launch {
            delay(140L)
            launch {
                arcSweep.animateTo(
                    targetValue = 360f,
                    animationSpec = tween(920, easing = FastOutSlowInEasing)
                )
            }
            launch {
                mascotRisePx.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioLowBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                )
            }
            launch {
                mascotScale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessLow
                    )
                )
            }
        }
        // Stage 3: Editorial typography reveal
        launch {
            delay(460L)
            launch { textAlpha.animateTo(1f, tween(480, easing = FastOutSlowInEasing)) }
            launch { textSlideY.animateTo(0f, tween(480, easing = FastOutSlowInEasing)) }
        }

        delay(1920L)
        onFinished()
    }

    // Subtle continuous shimmer & breathing pulse (read in graphicsLayer only -> 0 recompositions/sec)
    val inf = rememberInfiniteTransition(label = "editorial_splash_pulse")
    val dotPhaseState = inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "dot_phase"
    )
    val floatYState = inf.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "portal_float"
    )

    val bgColor = if (isDark) Color(0xFF101324) else Color(0xFFFAF8F4)
    val portalFillTop = if (isDark) Color(0xFF1E2442) else Color.White
    val portalFillBot = if (isDark) Color(0xFF171B34) else Color(0xFFF6F3FF)
    val portalBorder = if (isDark) Color.White.copy(alpha = 0.14f) else Color(0xFFE7E2F6)
    val titleInk = if (isDark) Color(0xFFF8FAFF) else Color(0xFF151828)
    val accentDot = if (isDark) DarkPrimary else CMRPrimary
    val captionInk = if (isDark) Color(0xFF9AA5C9) else Color(0xFF7B8198)
    val arcStart = if (isDark) Color(0xFF818CF8) else CMRPrimary
    val arcMid = if (isDark) Color(0xFFC084FC) else CMRPrimaryPurple
    val arcEnd = if (isDark) Color(0xFF34D399) else CMRMint

    val cleanFirstName = remember(userName) {
        userName.trim()
            .split("\\s+".toRegex())
            .firstOrNull()
            ?.takeIf { it.isNotBlank() && it != "Pengguna" && it != "User" }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
            .testTag("animated_splash_screen")
    ) {
        // Refined Single-Center Ambient Mesh Bloom (clean, zero clutter)
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = bloomAlpha.value }
        ) {
            val cx = size.width / 2f
            val cy = size.height * 0.44f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (isDark) Color(0xFF4F46E5) else Color(0xFFD8CEFF)).copy(alpha = if (isDark) 0.28f else 0.48f),
                        (if (isDark) Color(0xFF7C3AED) else Color(0xFFFFDEC9)).copy(alpha = if (isDark) 0.12f else 0.24f),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = size.minDimension * 0.64f
                ),
                radius = size.minDimension * 0.64f,
                center = Offset(cx, cy)
            )
        }

        // Golden-Ratio Vertical Balance Layout
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 32.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.weight(0.92f))

            // Centerpiece: Precision Kinetic Squircle Portal + Sweeping Arc + Rising Capi
            Box(
                modifier = Modifier
                    .size(164.dp)
                    .graphicsLayer {
                        scaleX = portalScale.value
                        scaleY = portalScale.value
                        alpha = portalAlpha.value
                        translationY = floatYState.value
                    },
                contentAlignment = Alignment.Center
            ) {
                // Outer precision sweeping arc ring
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 2.6.dp.toPx()
                    val pad = 4.dp.toPx()
                    val ringSize = Size(size.width - pad * 2, size.height - pad * 2)
                    val topLeft = Offset(pad, pad)

                    // Faint hairline guide circle
                    drawArc(
                        color = portalBorder.copy(alpha = 0.7f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = ringSize,
                        style = Stroke(width = 1.dp.toPx())
                    )
                    // Sweeping luminous rhythm arc
                    if (arcSweep.value > 1f) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(arcStart, arcMid, arcEnd, arcStart)
                            ),
                            startAngle = -90f,
                            sweepAngle = arcSweep.value,
                            useCenter = false,
                            topLeft = topLeft,
                            size = ringSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                    }
                }

                // Inner Frosted Squircle Portal framing Capi cleanly
                Box(
                    modifier = Modifier
                        .size(134.dp)
                        .clip(RoundedCornerShape(38.dp))
                        .background(Brush.verticalGradient(listOf(portalFillTop, portalFillBot))),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cr = 38.dp.toPx()
                        drawRoundRect(
                            color = portalBorder,
                            cornerRadius = CornerRadius(cr, cr),
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                    }
                    Box(
                        modifier = Modifier
                            .offset(y = 4.dp)
                            .graphicsLayer {
                                translationY = mascotRisePx.value
                                scaleX = mascotScale.value
                                scaleY = mascotScale.value
                            }
                    ) {
                        CapybaraMascot(
                            mood = CapybaraMood.HERO_WAVE,
                            size = 120.dp,
                            animated = true
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            // Clean Editorial Typography Reveal
            Column(
                modifier = Modifier.graphicsLayer {
                    alpha = textAlpha.value
                    translationY = textSlideY.value
                },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                color = titleInk,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.6).sp
                            )
                        ) {
                            append(
                                if (cleanFirstName != null) {
                                    tr("Hai, $cleanFirstName", "Hi, $cleanFirstName")
                                } else {
                                    "Capydence"
                                }
                            )
                        }
                        withStyle(
                            SpanStyle(
                                color = accentDot,
                                fontWeight = FontWeight.Black
                            )
                        ) {
                            append(".")
                        }
                    },
                    fontSize = 28.sp,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = tr("FOKUS  ·  RITME  ·  TENANG", "FOCUS  ·  RHYTHM  ·  CALM"),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 2.6.sp,
                    color = captionInk,
                    textAlign = TextAlign.Center
                )
            }

            Spacer(modifier = Modifier.weight(1.08f))

            // Quiet 3-Dot Breathing Signature at Bottom
            Row(
                modifier = Modifier.graphicsLayer { alpha = textAlpha.value },
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val dotColors = remember(arcStart, arcEnd) { listOf(arcStart, Color(0xFFF59E0B), arcEnd) }
                dotColors.forEachIndexed { idx, col ->
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .graphicsLayer {
                                val wave = ((sin((dotPhaseState.value * 2f * PI - idx * 0.9).toFloat()) + 1f) / 2f)
                                val s = 0.72f + 0.42f * wave
                                scaleX = s
                                scaleY = s
                                alpha = 0.38f + 0.62f * wave
                            }
                            .clip(CircleShape)
                            .background(col)
                    )
                }
            }
        }
    }
}
