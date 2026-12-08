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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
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
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "alert_ripple"
    )
    val shimmerPhase = inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
        label = "alert_shimmer"
    )

    val mosquePath = remember { Path() }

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
        // Living Celestial Ripple + Mosque Horizon Canvas (0-alloc)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.34f
            val pulse = 0.94f + 0.08f * sin(shimmerPhase.value)

            // Gentle twinkling stars for Subuh / Maghrib / Isya
            if (palette.isNight) {
                val starPts = arrayOf(
                    0.12f to 0.12f, 0.28f to 0.19f, 0.72f to 0.14f, 0.86f to 0.22f,
                    0.18f to 0.32f, 0.82f to 0.36f, 0.42f to 0.10f, 0.62f to 0.24f
                )
                for (i in starPts.indices) {
                    val (fx, fy) = starPts[i]
                    val a = 0.30f + 0.60f * ((sin(shimmerPhase.value + i * 1.1f) + 1f) * 0.5f)
                    drawCircle(Color.White.copy(alpha = a), 2.2.dp.toPx(), Offset(w * fx, h * fy))
                }
            }

            // 3 expanding peaceful concentric ripple waves
            for (i in 0 until 3) {
                val p = (ripplePhase.value + i * 0.333f) % 1f
                val r = w * (0.14f + p * 0.34f)
                val alpha = (1f - p) * 0.34f
                drawCircle(
                    color = palette.accent.copy(alpha = alpha),
                    radius = r,
                    center = Offset(cx, cy),
                    style = Stroke(width = 2.dp.toPx())
                )
            }

            // Soft celestial glow + Sun or Crescent Moon
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.accent.copy(alpha = 0.42f * pulse), Color.Transparent),
                    center = Offset(cx, cy),
                    radius = w * 0.28f * pulse
                ),
                radius = w * 0.28f * pulse,
                center = Offset(cx, cy)
            )
            if (palette.isNight) {
                val moonR = w * 0.105f
                drawCircle(palette.accent, moonR, Offset(cx, cy))
                drawCircle(palette.skyMid, moonR * 0.88f, Offset(cx - moonR * 0.36f, cy - moonR * 0.20f))
            } else {
                drawCircle(palette.accent, w * 0.115f, Offset(cx, cy))
            }

            // Mosque silhouette framing the bottom horizon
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
            drawPath(mosquePath, palette.silhouette.copy(alpha = 0.86f))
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
