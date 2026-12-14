package com.example.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.CMRLang
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private data class PrayerAlertTheme(
    val skyTop: Color,
    val skyMid: Color,
    val skyBot: Color,
    val silhouette: Color,
    val accent: Color,
    val isNight: Boolean
)

/**
 * Full-screen animated Prayer Time Arrival Reminder Overlay.
 * Features living prayer atmosphere, concentric celestial ripples, gentle single vibration,
 * and an interactive animated Slide-to-Dismiss track.
 */
@Composable
fun PrayerTimeAlertOverlay(
    prayerName: String,
    timeHHmm: String,
    cityName: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    val palette = remember(prayerName) {
        when (prayerName) {
            "Subuh" -> PrayerAlertTheme(
                skyTop = Color(0xFF100E36),
                skyMid = Color(0xFF2B2770),
                skyBot = Color(0xFF6B59B5),
                silhouette = Color(0xFF120F2E),
                accent = Color(0xFFC4B5FD),
                isNight = true
            )
            "Dzuhur" -> PrayerAlertTheme(
                skyTop = Color(0xFF0E7DC2),
                skyMid = Color(0xFF3BB5EB),
                skyBot = Color(0xFFA7E3FF),
                silhouette = Color(0xFF1F425E),
                accent = Color(0xFFFFF5B8),
                isNight = false
            )
            "Ashar" -> PrayerAlertTheme(
                skyTop = Color(0xFFD94832),
                skyMid = Color(0xFFF58255),
                skyBot = Color(0xFFFED8A9),
                silhouette = Color(0xFF5A2E36),
                accent = Color(0xFFFFEEA8),
                isNight = false
            )
            "Maghrib" -> PrayerAlertTheme(
                skyTop = Color(0xFF47288C),
                skyMid = Color(0xFF8C5AB8),
                skyBot = Color(0xFFEEAFCB),
                silhouette = Color(0xFF2D2552),
                accent = Color(0xFFFCE7F3),
                isNight = true
            )
            else -> PrayerAlertTheme(
                skyTop = Color(0xFF170A33),
                skyMid = Color(0xFF431861),
                skyBot = Color(0xFF28124A),
                silhouette = Color(0xFF120726),
                accent = Color(0xFFF5D0FE),
                isNight = true
            )
        }
    }

    // Single gentle vibration once when the prayer alert appears
    LaunchedEffect(prayerName, timeHHmm) {
        triggerSinglePrayerVibration(context)
    }

    val enterAlpha = remember { Animatable(0f) }
    val enterScale = remember { Animatable(0.92f) }
    var dismissed by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        launch { enterAlpha.animateTo(1f, tween(360, easing = FastOutSlowInEasing)) }
        launch {
            enterScale.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
            )
        }
    }

    val inf = rememberInfiniteTransition(label = "prayer_alert_ambient")
    val ripplePhase = inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2800, easing = LinearEasing), RepeatMode.Restart),
        label = "alert_ripple"
    )
    val shimmerPhase = inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(3400, easing = LinearEasing), RepeatMode.Restart),
        label = "alert_shimmer"
    )
    val driftPhase = inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(18_000, easing = LinearEasing), RepeatMode.Restart),
        label = "alert_drift"
    )

    val mosquePath = remember { Path() }
    val cloudPath = remember { Path() }
    val rayPath = remember { Path() }
    val moonOuter = remember { Path() }
    val moonCut = remember { Path() }
    val moonCrescent = remember { Path() }
    val starPath = remember { Path() }
    val birdPath = remember { Path() }

    val handleDismissSuccess: () -> Unit = {
        if (!dismissed) {
            dismissed = true
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            scope.launch {
                launch { enterScale.animateTo(1.06f, tween(240, easing = FastOutSlowInEasing)) }
                enterAlpha.animateTo(0f, tween(260, easing = FastOutSlowInEasing))
                onDismiss()
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = enterAlpha.value }
            .background(Brush.verticalGradient(listOf(palette.skyTop, palette.skyMid, palette.skyBot)))
            .testTag("prayer_time_alert_overlay")
    ) {
        // 5-Time Unique Artistic Celestial Atmosphere + Painterly Clouds + Mosque Horizon (0-alloc)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = when (prayerName) {
                "Dzuhur" -> h * 0.28f
                "Ashar" -> h * 0.34f
                "Maghrib" -> h * 0.38f
                else -> h * 0.31f
            }
            val pulse = 0.94f + 0.08f * sin(shimmerPhase.value)
            val drift = driftPhase.value
            val twinkle = shimmerPhase.value

            // 1. Unique Horizon Glows for Subuh, Ashar, Maghrib
            when (prayerName) {
                "Subuh" -> drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFDE68A).copy(alpha = 0.25f * pulse), Color(0xFFC4B5FD).copy(alpha = 0.20f), Color.Transparent),
                        center = Offset(cx, h * 0.88f),
                        radius = w * 0.85f
                    ),
                    radius = w * 0.85f,
                    center = Offset(cx, h * 0.88f)
                )
                "Ashar" -> drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFDE68A).copy(alpha = 0.30f * pulse), Color(0xFFFB923C).copy(alpha = 0.14f), Color.Transparent),
                        center = Offset(w * 0.72f, h * 0.82f),
                        radius = w * 0.80f
                    ),
                    radius = w * 0.80f,
                    center = Offset(w * 0.72f, h * 0.82f)
                )
                "Maghrib" -> drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFFDBA74).copy(alpha = 0.44f * pulse), Color(0xFFF472B6).copy(alpha = 0.24f), Color.Transparent),
                        center = Offset(cx, h * 0.86f),
                        radius = w * 0.84f
                    ),
                    radius = w * 0.84f,
                    center = Offset(cx, h * 0.86f)
                )
            }

            // 2. Diamond 4-Point Stars, Constellations (Isya) & Shooting Star (Subuh/Isya)
            if (palette.isNight) {
                if (prayerName == "Isya") {
                    val cPts = listOf(
                        Offset(w * 0.14f, h * 0.16f),
                        Offset(w * 0.28f, h * 0.11f),
                        Offset(w * 0.40f, h * 0.19f),
                        Offset(w * 0.74f, h * 0.13f),
                        Offset(w * 0.88f, h * 0.22f)
                    )
                    drawLine(Color.White.copy(alpha = 0.16f), cPts[0], cPts[1], strokeWidth = 1.dp.toPx())
                    drawLine(Color.White.copy(alpha = 0.16f), cPts[1], cPts[2], strokeWidth = 1.dp.toPx())
                    drawLine(Color.White.copy(alpha = 0.14f), cPts[3], cPts[4], strokeWidth = 1.dp.toPx())
                }
                val starPts = arrayOf(
                    0.12f to 0.11f, 0.28f to 0.18f, 0.72f to 0.13f, 0.86f to 0.20f,
                    0.18f to 0.29f, 0.82f to 0.33f, 0.42f to 0.09f, 0.62f to 0.22f,
                    0.10f to 0.39f, 0.90f to 0.39f
                )
                for (i in starPts.indices) {
                    val (fx, fy) = starPts[i]
                    val wave = 0.32f + 0.65f * ((sin(twinkle + i * 1.1f) + 1f) * 0.5f)
                    val pt = Offset(w * fx, h * fy)
                    if (i % 3 == 0) {
                        drawAlertDiamondStar(pt, 4.2.dp.toPx() * (0.85f + 0.25f * wave), Color.White.copy(alpha = wave), starPath)
                    } else {
                        drawCircle(Color.White.copy(alpha = wave), 1.8.dp.toPx(), pt)
                    }
                }
                if (prayerName == "Subuh") {
                    // Bright Morning Star (Venus)
                    val venus = Offset(w * 0.20f, h * 0.23f)
                    drawCircle(
                        brush = Brush.radialGradient(listOf(Color(0xFFE0F2FE).copy(alpha = 0.44f), Color.Transparent), venus, 16.dp.toPx()),
                        radius = 16.dp.toPx(),
                        center = venus
                    )
                    drawAlertDiamondStar(venus, 5.5.dp.toPx(), Color.White.copy(alpha = 0.95f), starPath)
                }
                if (prayerName == "Subuh" || prayerName == "Isya") {
                    val mPhase = ripplePhase.value
                    if (mPhase < 0.28f) {
                        val mt = mPhase / 0.28f
                        val ma = sin(mt * PI).toFloat().coerceIn(0f, 1f)
                        val sx = w * 0.84f - mt * w * 0.34f
                        val sy = h * 0.12f + mt * h * 0.14f
                        drawLine(
                            brush = Brush.linearGradient(listOf(Color.White.copy(alpha = 0.9f * ma), Color.Transparent), Offset(sx, sy), Offset(sx + w * 0.14f, sy - h * 0.06f)),
                            start = Offset(sx, sy),
                            end = Offset(sx + w * 0.14f, sy - h * 0.06f),
                            strokeWidth = 2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }
            }

            // 3. Three peaceful expanding concentric celestial ripple waves
            for (i in 0 until 3) {
                val p = (ripplePhase.value + i * 0.333f) % 1f
                val r = w * (0.14f + p * 0.32f)
                val alpha = (1f - p) * 0.30f
                drawCircle(
                    color = palette.accent.copy(alpha = alpha),
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }

            // 4. Artistic Celestial Body: Radiant Sun (Dzuhur/Ashar) OR True Geometric Crescent Moon (Subuh/Maghrib/Isya)
            if (palette.isNight) {
                val moonR = w * 0.105f
                val moonCenter = Offset(cx, cy)
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to palette.accent.copy(alpha = 0.38f * pulse),
                            0.45f to palette.accent.copy(alpha = 0.12f * pulse),
                            1.0f to Color.Transparent
                        ),
                        center = moonCenter,
                        radius = w * 0.32f * pulse
                    ),
                    radius = w * 0.32f * pulse,
                    center = moonCenter
                )
                drawCircle(palette.accent.copy(alpha = 0.08f), moonR * 0.96f, moonCenter)
                // Fast 2-curve Bezier Crescent Moon (zero per-frame PathOperation.Difference overhead!)
                val innerBowlX = moonCenter.x + moonR * (if (prayerName == "Isya") 0.30f else 0.44f)
                moonCrescent.reset()
                moonCrescent.moveTo(moonCenter.x + moonR * 0.24f, moonCenter.y - moonR * 0.96f)
                moonCrescent.cubicTo(
                    moonCenter.x + moonR * 1.18f, moonCenter.y - moonR * 0.52f,
                    moonCenter.x + moonR * 1.12f, moonCenter.y + moonR * 0.72f,
                    moonCenter.x + moonR * 0.14f, moonCenter.y + moonR * 0.98f
                )
                moonCrescent.cubicTo(
                    innerBowlX, moonCenter.y + moonR * 0.44f,
                    innerBowlX + moonR * 0.08f, moonCenter.y - moonR * 0.42f,
                    moonCenter.x + moonR * 0.24f, moonCenter.y - moonR * 0.96f
                )
                moonCrescent.close()
                drawPath(
                    path = moonCrescent,
                    brush = Brush.linearGradient(
                        colors = listOf(Color.White, palette.accent),
                        start = Offset(moonCenter.x, moonCenter.y - moonR),
                        end = Offset(moonCenter.x, moonCenter.y + moonR)
                    )
                )
                drawAlertDiamondStar(Offset(moonCenter.x - moonR * 1.15f, moonCenter.y - moonR * 0.50f), 4.5.dp.toPx() * pulse, Color.White.copy(alpha = 0.88f), starPath)
            } else {
                val sunCenter = Offset(cx, cy)
                val isDzuhur = prayerName == "Dzuhur"
                val sunCore = if (isDzuhur) Color(0xFFFFFDF0) else Color(0xFFFFE4A0)
                val sunLimb = if (isDzuhur) Color(0xFFFDE047) else Color(0xFFFB923C)
                // Tapered crepuscular sunbeams
                val rayCount = 8
                val baseAngle = drift * 180f
                val innerR = w * 0.10f
                val outerR = w * (0.36f + 0.03f * sin(twinkle))
                for (i in 0 until rayCount) {
                    val deg = baseAngle + i * (360f / rayCount)
                    val spread = if (i % 2 == 0) 9.5 else 6.0
                    val radL = (deg - spread) * (PI / 180.0)
                    val radR = (deg + spread) * (PI / 180.0)
                    rayPath.reset()
                    rayPath.moveTo(sunCenter.x + (cos(radL) * innerR).toFloat(), sunCenter.y + (sin(radL) * innerR).toFloat())
                    rayPath.lineTo(sunCenter.x + (cos(radL) * outerR).toFloat(), sunCenter.y + (sin(radL) * outerR).toFloat())
                    rayPath.lineTo(sunCenter.x + (cos(radR) * outerR).toFloat(), sunCenter.y + (sin(radR) * outerR).toFloat())
                    rayPath.lineTo(sunCenter.x + (cos(radR) * innerR).toFloat(), sunCenter.y + (sin(radR) * innerR).toFloat())
                    rayPath.close()
                    drawPath(
                        path = rayPath,
                        brush = Brush.radialGradient(
                            colors = listOf(sunCore.copy(alpha = if (isDzuhur) 0.26f else 0.18f), Color.Transparent),
                            center = sunCenter,
                            radius = outerR
                        )
                    )
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colorStops = arrayOf(
                            0.0f to sunCore.copy(alpha = 0.56f),
                            0.35f to sunLimb.copy(alpha = 0.26f),
                            1.0f to Color.Transparent
                        ),
                        center = sunCenter,
                        radius = w * 0.34f * pulse
                    ),
                    radius = w * 0.34f * pulse,
                    center = sunCenter
                )
                val discR = w * 0.11f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White, sunCore, sunLimb),
                        center = Offset(sunCenter.x - discR * 0.2f, sunCenter.y - discR * 0.2f),
                        radius = discR * 1.15f
                    ),
                    radius = discR,
                    center = sunCenter
                )
            }

            // 5. Painterly Volumetric Clouds tailored to each of the 5 Prayer Times
            val (cTop, cBot) = when (prayerName) {
                "Subuh" -> Color(0xFFE9D5FF).copy(alpha = 0.26f) to Color(0xFF6366F1).copy(alpha = 0.14f)
                "Dzuhur" -> Color.White.copy(alpha = 0.72f) to Color(0xFFBAE6FD).copy(alpha = 0.42f)
                "Ashar" -> Color(0xFFFEF3C7).copy(alpha = 0.62f) to Color(0xFFFB923C).copy(alpha = 0.28f)
                "Maghrib" -> Color(0xFFFDBA74).copy(alpha = 0.48f) to Color(0xFF6B21A8).copy(alpha = 0.32f)
                else -> Color(0xFFC7D2FE).copy(alpha = 0.16f) to Color(0xFF1E1B4B).copy(alpha = 0.22f)
            }
            drawAlertPainterlyCloud(w, h * 0.22f, drift, 1.05f, cTop, cBot, cloudPath)
            drawAlertPainterlyCloud(w, h * 0.44f, (drift + 0.52f) % 1f, 0.86f, cTop, cBot, cloudPath)

            // Gliding birds & warm golden motes unique to Ashar
            if (prayerName == "Ashar") {
                for (b in 0 until 4) {
                    val bx = ((drift * 1.4f + b * 0.11f) % 1.24f - 0.12f) * w
                    val by = h * (0.24f + b * 0.045f) + sin(twinkle * 2f + b).toFloat() * 5.dp.toPx()
                    val flap = sin(twinkle * 3.2f + b * 1.4f).toFloat() * 4.dp.toPx()
                    birdPath.reset()
                    birdPath.moveTo(bx - 10.dp.toPx(), by + flap)
                    birdPath.quadraticTo(bx - 4.dp.toPx(), by - 5.dp.toPx(), bx, by)
                    birdPath.quadraticTo(bx + 4.dp.toPx(), by - 5.dp.toPx(), bx + 10.dp.toPx(), by + flap)
                    drawPath(birdPath, Color(0xFF5A2E36).copy(alpha = 0.62f), style = Stroke(1.7.dp.toPx(), cap = StrokeCap.Round))
                }
            }

            // 6. Mosque silhouette framing the bottom horizon + glowing night windows
            val base = h
            val rim = h - h * 0.13f
            mosquePath.reset()
            mosquePath.moveTo(0f, base)
            mosquePath.lineTo(0f, rim)
            mosquePath.lineTo(w * 0.16f, rim)
            mosquePath.lineTo(w * 0.16f, rim - h * 0.11f)
            mosquePath.lineTo(w * 0.19f, rim - h * 0.16f)
            mosquePath.lineTo(w * 0.22f, rim - h * 0.11f)
            mosquePath.lineTo(w * 0.22f, rim)
            mosquePath.lineTo(w * 0.36f, rim)
            mosquePath.cubicTo(w * 0.40f, rim - h * 0.13f, w * 0.60f, rim - h * 0.13f, w * 0.64f, rim)
            mosquePath.lineTo(w * 0.78f, rim)
            mosquePath.lineTo(w * 0.78f, rim - h * 0.11f)
            mosquePath.lineTo(w * 0.81f, rim - h * 0.16f)
            mosquePath.lineTo(w * 0.84f, rim - h * 0.11f)
            mosquePath.lineTo(w * 0.84f, rim)
            mosquePath.lineTo(w, rim)
            mosquePath.lineTo(w, base)
            mosquePath.close()
            drawPath(mosquePath, palette.silhouette.copy(alpha = 0.90f))

            if (palette.isNight) {
                val winCol = Color(0xFFFDE68A).copy(alpha = 0.72f * pulse)
                listOf(w * 0.19f to rim - h * 0.07f, w * 0.46f to rim - h * 0.03f, w * 0.54f to rim - h * 0.03f, w * 0.81f to rim - h * 0.07f).forEach { (wx, wy) ->
                    drawRoundRect(winCol, Offset(wx - 3.dp.toPx(), wy - 5.dp.toPx()), Size(6.dp.toPx(), 10.dp.toPx()), CornerRadius(3.dp.toPx(), 3.dp.toPx()))
                }
            }
        }

        // Foreground Content + Slide-to-Dismiss Pill
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 28.dp)
                .graphicsLayer {
                    scaleX = enterScale.value
                    scaleY = enterScale.value
                },
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Reminder Pill
            Surface(
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.20f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = tr("PENGINGAT WAKTU SHOLAT", "PRAYER TIME REMINDER"),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.4.sp,
                        color = Color.White
                    )
                }
            }

            // Center Prayer Title, Exact Time & Calm Reflection
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 110.dp)
            ) {
                Text(
                    text = tr("Waktunya Sholat", "It's Time for Prayer"),
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.90f)
                )
                Text(
                    text = CMRLang.prayerName(prayerName, lang),
                    fontSize = 44.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    letterSpacing = (-0.5).sp
                )
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.22f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = timeHHmm,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        if (cityName.isNotBlank()) {
                            Text("·", color = Color.White.copy(alpha = 0.7f), fontWeight = FontWeight.Bold)
                            Icon(
                                imageVector = Icons.Default.LocationOn,
                                contentDescription = null,
                                tint = Color.White.copy(alpha = 0.9f),
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = cityName,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = tr(
                        "Rehat sejenak dari aktivitasmu dan tunaikan sholat dengan tenang.",
                        "Take a calm pause from your routine and observe your prayer."
                    ),
                    fontSize = 13.5.sp,
                    lineHeight = 20.sp,
                    color = Color.White.copy(alpha = 0.86f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = 12.dp)
                )
            }

            // Bottom Interactive Slide-to-Dismiss Track
            SlideToDismissPrayerBar(
                accentColor = palette.accent,
                onDismissComplete = handleDismissSuccess,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 10.dp)
            )
        }
    }
}

@Composable
private fun SlideToDismissPrayerBar(
    accentColor: Color,
    onDismissComplete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val thumbSizeDp = 56.dp
    val trackPaddingDp = 5.dp

    var trackWidthPx by remember { mutableFloatStateOf(0f) }
    val thumbSizePx = with(density) { thumbSizeDp.toPx() }
    val padPx = with(density) { trackPaddingDp.toPx() }
    val maxDragPx = (trackWidthPx - thumbSizePx - padPx * 2f).coerceAtLeast(1f)

    val dragOffset = remember { Animatable(0f) }
    var completed by remember { mutableStateOf(false) }

    val inf = rememberInfiniteTransition(label = "slide_chevron_shimmer")
    val chevronPhase = inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Restart),
        label = "chevron_wave"
    )

    val progress = (dragOffset.value / maxDragPx).coerceIn(0f, 1f)

    Surface(
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.20f),
        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.34f)),
        modifier = modifier
            .height(66.dp)
            .onSizeChanged { trackWidthPx = it.width.toFloat() }
            .testTag("prayer_slide_to_dismiss")
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(trackPaddingDp),
            contentAlignment = Alignment.CenterStart
        ) {
            // Sliding fill shimmer behind thumb
            Box(
                modifier = Modifier
                    .fillMaxHeight()
                    .fillMaxWidth((0.18f + progress * 0.82f).coerceIn(0f, 1f))
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.22f * progress))
            )

            // Center label + animated chevrons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = (1f - progress * 1.35f).coerceIn(0f, 1f) },
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Spacer(modifier = Modifier.width(34.dp))
                Text(
                    text = tr("Geser untuk tutup", "Slide to dismiss"),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.94f)
                )
                Spacer(modifier = Modifier.width(6.dp))
                for (i in 0 until 3) {
                    val alpha = (0.30f + 0.70f * ((sin((chevronPhase.value * 2f * PI - i * 0.8).toDouble()).toFloat() + 1f) * 0.5f))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = Color.White.copy(alpha = alpha),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            // Draggable Circular Thumb
            Surface(
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .offset { IntOffset(dragOffset.value.roundToInt(), 0) }
                    .size(thumbSizeDp)
                    .draggable(
                        orientation = Orientation.Horizontal,
                        enabled = !completed,
                        state = rememberDraggableState { delta ->
                            scope.launch {
                                val next = (dragOffset.value + delta).coerceIn(0f, maxDragPx)
                                dragOffset.snapTo(next)
                            }
                        },
                        onDragStopped = {
                            scope.launch {
                                if (dragOffset.value >= maxDragPx * 0.72f) {
                                    completed = true
                                    dragOffset.animateTo(maxDragPx, tween(160, easing = FastOutSlowInEasing))
                                    onDismissComplete()
                                } else {
                                    dragOffset.animateTo(
                                        0f,
                                        spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
                                    )
                                }
                            }
                        }
                    )
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (progress > 0.72f || completed) Icons.Default.Check else Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = Color(0xFF1F2442),
                        modifier = Modifier.size(26.dp)
                    )
                }
            }
        }
    }
}

@Suppress("DEPRECATION")
private fun triggerSinglePrayerVibration(context: Context) {
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vm?.defaultVibrator?.vibrate(
                VibrationEffect.createOneShot(320L, VibrationEffect.DEFAULT_AMPLITUDE)
            )
        } else {
            val v = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v?.vibrate(VibrationEffect.createOneShot(320L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                v?.vibrate(320L)
            }
        }
    } catch (_: Exception) {
        // Ignore if vibrator hardware or permission is unavailable
    }
}

private fun DrawScope.drawAlertDiamondStar(
    center: Offset,
    radius: Float,
    color: Color,
    path: Path
) {
    val inner = radius * 0.26f
    path.reset()
    path.moveTo(center.x, center.y - radius)
    path.quadraticTo(center.x + inner, center.y - inner, center.x + radius, center.y)
    path.quadraticTo(center.x + inner, center.y + inner, center.x, center.y + radius)
    path.quadraticTo(center.x - inner, center.y + inner, center.x - radius, center.y)
    path.quadraticTo(center.x - inner, center.y - inner, center.x, center.y - radius)
    path.close()
    drawPath(path, color = color)
}

private fun DrawScope.drawAlertPainterlyCloud(
    w: Float,
    cy: Float,
    phase: Float,
    scale: Float,
    topColor: Color,
    bottomColor: Color,
    cloudPath: Path
) {
    val span = w + 220.dp.toPx()
    val cx = (phase % 1f) * span - 110.dp.toPx()
    val unit = 32.dp.toPx() * scale
    val baseY = cy + unit * 0.42f
    val topY = cy - unit * 0.85f

    cloudPath.reset()
    cloudPath.moveTo(cx - unit * 1.65f, baseY)
    cloudPath.cubicTo(cx - unit * 1.92f, baseY, cx - unit * 1.90f, cy - unit * 0.10f, cx - unit * 1.32f, cy - unit * 0.16f)
    cloudPath.cubicTo(cx - unit * 1.24f, cy - unit * 0.68f, cx - unit * 0.56f, cy - unit * 0.86f, cx - unit * 0.14f, cy - unit * 0.56f)
    cloudPath.cubicTo(cx + unit * 0.18f, cy - unit * 0.94f, cx + unit * 0.96f, cy - unit * 0.78f, cx + unit * 1.06f, cy - unit * 0.22f)
    cloudPath.cubicTo(cx + unit * 1.62f, cy - unit * 0.20f, cx + unit * 1.84f, baseY, cx + unit * 1.50f, baseY)
    cloudPath.close()

    drawPath(
        path = cloudPath,
        brush = Brush.verticalGradient(colors = listOf(topColor, bottomColor), startY = topY, endY = baseY)
    )
}
