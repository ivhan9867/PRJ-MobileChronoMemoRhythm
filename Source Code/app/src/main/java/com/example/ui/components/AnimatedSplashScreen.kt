package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.tr
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Creative, hardware-accelerated animated Splash Screen with drifting pastel/twilight aurora,
 * expanding rhythm rings, orbiting stardust, and spring-animated 3D Capi entrance.
 */
@Composable
fun AnimatedSplashScreen(
    userName: String,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background == DarkBg

    // Staggered spring entrance animations
    val mascotScale = remember { Animatable(0.35f) }
    val mascotAlpha = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }
    val textOffsetY = remember { Animatable(24f) }
    val progressFill = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            mascotAlpha.animateTo(1f, animationSpec = tween(360, easing = FastOutSlowInEasing))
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
        launch {
            delay(260L)
            launch { textAlpha.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing)) }
            launch { textOffsetY.animateTo(0f, animationSpec = tween(420, easing = FastOutSlowInEasing)) }
        }
        launch {
            delay(180L)
            progressFill.animateTo(1f, animationSpec = tween(1550, easing = FastOutSlowInEasing))
        }
        delay(1850L)
        onFinished()
    }

    // Continuous smooth orbital & ripple motion
    val inf = rememberInfiniteTransition(label = "splash_motion")
    val orbitDeg by inf.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_orbit"
    )
    val ripplePhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "splash_ripple"
    )
    val floatY by inf.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "splash_float"
    )

    val bgBrush = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(Color(0xFF141830), Color(0xFF231D47), Color(0xFF16223F))
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(Color(0xFFFFF6EE), Color(0xFFFCEEE9), Color(0xFFEEE8FF))
        )
    }

    val titleInk = if (isDark) Color(0xFFF8FAFF) else Color(0xFF161A2C)
    val subtitleInk = if (isDark) Color(0xFFBDC6E4) else Color(0xFF646C84)
    val ringColor = if (isDark) CMRPrimaryLight else CMRPrimary
    val accentPeach = if (isDark) Color(0xFFF59E0B) else Color(0xFFFFA87D)
    val accentMint = if (isDark) DarkMint else CMRMint

    val cleanFirstName = remember(userName) {
        userName.trim().split("\\s+".toRegex()).firstOrNull()?.takeIf { it.isNotBlank() && it != "Pengguna" }
    }
    val reusableStarPath = remember { Path() }
    val sparkles = remember {
        listOf(
            Triple(0.18f, 0.22f, 7f),
            Triple(0.84f, 0.20f, 8f),
            Triple(0.14f, 0.58f, 6f),
            Triple(0.86f, 0.56f, 7f),
            Triple(0.30f, 0.14f, 5f),
            Triple(0.74f, 0.66f, 6f)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
            .testTag("animated_splash_screen"),
        contentAlignment = Alignment.Center
    ) {
        // Animated Ambient Aurora, Expanding Rhythm Waves, Orbiting Planets & Twinkling Stars
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h * 0.44f
            val rad = orbitDeg * (PI / 180.0)

            // Soft aurora glows drifting gently
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (isDark) CMRPrimaryPurple else AuroraLavender).copy(alpha = if (isDark) 0.30f else 0.56f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.20f + (cos(rad) * 26f).toFloat(), h * 0.24f),
                    radius = w * 0.52f
                ),
                radius = w * 0.52f,
                center = Offset(w * 0.20f + (cos(rad) * 26f).toFloat(), h * 0.24f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (isDark) DarkSky else AuroraPeach).copy(alpha = if (isDark) 0.22f else 0.54f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.82f - (sin(rad) * 24f).toFloat(), h * 0.30f),
                    radius = w * 0.48f
                ),
                radius = w * 0.48f,
                center = Offset(w * 0.82f - (sin(rad) * 24f).toFloat(), h * 0.30f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (isDark) DarkMint else AuroraSky).copy(alpha = if (isDark) 0.16f else 0.40f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.50f, h * 0.78f),
                    radius = w * 0.54f
                ),
                radius = w * 0.54f,
                center = Offset(w * 0.50f, h * 0.78f)
            )

            // 2 concentric expanding rhythm wave rings
            val baseR = 76.dp.toPx()
            for (k in 0..1) {
                val p = (ripplePhase + k * 0.5f) % 1f
                val r = baseR + p * 92.dp.toPx()
                val alpha = (1f - p) * (if (isDark) 0.32f else 0.26f)
                drawCircle(
                    color = ringColor.copy(alpha = alpha),
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = (2.2f - p * 1.2f).dp.toPx())
                )
            }

            // Orbiting pastel ring + 3 glowing rhythm beads (Focus, Hydration, Rest)
            val orbitR = 104.dp.toPx()
            drawCircle(
                color = ringColor.copy(alpha = if (isDark) 0.20f else 0.14f),
                radius = orbitR,
                center = Offset(cx, cy),
                style = Stroke(width = 1.2.dp.toPx())
            )
            for (bIdx in 0..2) {
                val offsetAngle = bIdx * (2.0 * PI / 3.0)
                val col = when (bIdx) {
                    0 -> ringColor
                    1 -> accentPeach
                    else -> accentMint
                }
                val rDp = if (bIdx == 0) 5.5f else 4.8f
                val a = rad + offsetAngle
                val bx = cx + (cos(a) * orbitR).toFloat()
                val by = cy + (sin(a) * orbitR).toFloat()
                drawCircle(color = col.copy(alpha = 0.28f), radius = (rDp * 2.2f).dp.toPx(), center = Offset(bx, by))
                drawCircle(color = col, radius = rDp.dp.toPx(), center = Offset(bx, by))
            }

            // Sparkle 4-point stars (zero per-frame Path allocation)
            sparkles.forEachIndexed { idx, (sx, sy, sz) ->
                val tw = 0.35f + 0.65f * ((sin((ripplePhase * 2f * PI + idx * 1.1).toFloat()) + 1f) / 2f)
                val px = w * sx
                val py = h * sy
                val sr = (sz * (0.75f + 0.35f * tw)).dp.toPx()
                reusableStarPath.reset()
                reusableStarPath.moveTo(px, py - sr)
                reusableStarPath.quadraticTo(px, py, px + sr, py)
                reusableStarPath.quadraticTo(px, py, px, py + sr)
                reusableStarPath.quadraticTo(px, py, px - sr, py)
                reusableStarPath.quadraticTo(px, py, px, py - sr)
                reusableStarPath.close()
                val starCol = if (idx % 2 == 0) accentPeach else if (isDark) Color(0xFFE0E7FF) else CMRPrimaryLight
                drawPath(path = reusableStarPath, color = starCol.copy(alpha = tw * 0.78f))
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 32.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Centerpiece Medallion + 3D Animated Capi + Welcome Greeting
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(172.dp)
                        .graphicsLayer {
                            scaleX = mascotScale.value
                            scaleY = mascotScale.value
                            alpha = mascotAlpha.value
                            translationY = floatY
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // Glowing inner cushion behind Capi
                    Box(
                        modifier = Modifier
                            .size(164.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        (if (isDark) CMRPrimaryLight else Color.White).copy(alpha = if (isDark) 0.36f else 0.92f),
                                        (if (isDark) CMRPrimaryPurple else Color(0xFFE6DCFF)).copy(alpha = if (isDark) 0.14f else 0.45f),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Surface(
                        shape = CircleShape,
                        color = if (isDark) Color(0xFF232A4D) else Color.White,
                        border = BorderStroke(
                            2.dp,
                            if (isDark) CMRPrimaryLight.copy(alpha = 0.45f) else Color(0xFFECE4FF)
                        ),
                        modifier = Modifier.size(144.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            CapybaraMascot(
                                mood = CapybaraMood.HERO_WAVE,
                                size = 132.dp,
                                animated = true
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.graphicsLayer {
                        alpha = textAlpha.value
                        translationY = textOffsetY.value
                    },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (cleanFirstName != null) {
                            tr("Hai, $cleanFirstName!", "Hi, $cleanFirstName!")
                        } else {
                            tr("Mulai Harimu dengan Tenang", "Start Your Day Calmly")
                        },
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = titleInk,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = tr(
                            "Ritme belajar, ibadah, dan hidrasi dalam satu alur.",
                            "Study rhythm, prayer times, and hydration in one flow."
                        ),
                        fontSize = 13.sp,
                        color = subtitleInk,
                        textAlign = TextAlign.Center,
                        lineHeight = 19.sp
                    )
                }
            }

            // Sleek animated rhythm loading bar at bottom
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.graphicsLayer { alpha = textAlpha.value }
            ) {
                Box(
                    modifier = Modifier
                        .width(132.dp)
                        .height(5.dp)
                        .clip(CircleShape)
                        .background(if (isDark) Color.White.copy(alpha = 0.12f) else CMRObsidian.copy(alpha = 0.08f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(progressFill.value.coerceIn(0.08f, 1f))
                            .clip(CircleShape)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(CMRPrimary, CMRPrimaryPurple, accentMint)
                                )
                            )
                    )
                }
                Text(
                    text = tr("Menyiapkan ruang fokusmu...", "Preparing your calm space..."),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Medium,
                    color = subtitleInk
                )
            }
        }
    }
}
