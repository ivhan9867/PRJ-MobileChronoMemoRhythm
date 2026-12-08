package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CMRDefaults
import com.example.model.CMRState
import com.example.ui.i18n.CMRLang
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.ui.theme.*
import com.example.util.LocationHelper
import com.example.util.PrayerTimesCalculator
import com.example.viewmodel.CMRViewModel
import kotlinx.coroutines.delay
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class PrayerAtmosphere(
    val skyTop: Color,
    val skyMid: Color,
    val skyBot: Color,
    val farDomeColor: Color,
    val nearDomeColor: Color,
    val panelColor: Color,
    val showMoon: Boolean,
    val celestialColor: Color
)

@Composable
fun PrayerScreen(
    state: CMRState,
    viewModel: CMRViewModel,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    var previewPrayerName by remember { mutableStateOf<String?>(null) }

    // Live 1-second countdown ticker (HH:MM:SS)
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
        if (granted) {
            viewModel.detectAndApplyUserLocation(silent = false)
        } else {
            viewModel.showToast(
                CMRLang.tr(
                    lang,
                    "Izin lokasi diperlukan agar jadwal sholat tepat sesuai posisi Anda.",
                    "Location permission is needed to match prayer times to your exact position."
                )
            )
            viewModel.detectAndApplyUserLocation(silent = true)
        }
    }

    LaunchedEffect(Unit) {
        if (LocationHelper.hasLocationPermission(context)) {
            viewModel.detectAndApplyUserLocation(silent = true)
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        }
    }

    val nowDate = remember(nowMillis) { Date(nowMillis) }
    val todayKey = remember(nowMillis / 60_000L) { CMRDefaults.toDateKey(nowDate) }
    val schedule = remember(
        state.prayerCity,
        state.prayerLatitude,
        state.prayerLongitude,
        state.prayerUtcOffset,
        state.timezone,
        todayKey
    ) {
        PrayerTimesCalculator.calculateForState(state, nowDate)
    }
    val nextPrayer = remember(schedule, nowMillis / 10_000L) {
        PrayerTimesCalculator.getNextPrayer(schedule, nowDate)
    }
    val activeAtmosphereName = previewPrayerName ?: nextPrayer.name

    val countdownHHmmss = remember(schedule, nextPrayer, nowMillis) {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val nowSec = cal.get(Calendar.HOUR_OF_DAY) * 3600 + cal.get(Calendar.MINUTE) * 60 + cal.get(Calendar.SECOND)
        val targetMin = schedule.allSlots.find { it.name == nextPrayer.name }?.minutesOfDay ?: schedule.subuh.minutesOfDay
        val targetSec = if (nextPrayer.isTomorrow) (24 * 3600 + targetMin * 60) else targetMin * 60
        val diff = (targetSec - nowSec).coerceAtLeast(0)
        val h = diff / 3600
        val m = (diff % 3600) / 60
        val s = diff % 60
        String.format(Locale.US, "%02d:%02d:%02d", h, m, s)
    }

    // 5 Vivid Atmospheric Sky Palettes (Subuh / Dzuhur / Ashar / Maghrib / Isya)
    val targetAtmo = remember(activeAtmosphereName) {
        when (activeAtmosphereName) {
            "Subuh" -> PrayerAtmosphere(
                skyTop = Color(0xFF13113A),
                skyMid = Color(0xFF2B2770),
                skyBot = Color(0xFF6B59B5),
                farDomeColor = Color(0xFF2B2563),
                nearDomeColor = Color(0xFF141133),
                panelColor = Color(0xFF141133),
                showMoon = true,
                celestialColor = Color(0xFFEDE9FE)
            )
            "Dzuhur" -> PrayerAtmosphere(
                skyTop = Color(0xFF1494DB),
                skyMid = Color(0xFF4CC1F2),
                skyBot = Color(0xFFBCEBFF),
                farDomeColor = Color(0xFF5FAFD1),
                nearDomeColor = Color(0xFF335570),
                panelColor = Color(0xFF2B4A63),
                showMoon = false,
                celestialColor = Color(0xFFFFF8C4)
            )
            "Ashar" -> PrayerAtmosphere(
                skyTop = Color(0xFFE8523A),
                skyMid = Color(0xFFFA8E60),
                skyBot = Color(0xFFFEDFB4),
                farDomeColor = Color(0xFFD17764),
                nearDomeColor = Color(0xFF693B42),
                panelColor = Color(0xFF5A3138),
                showMoon = false,
                celestialColor = Color(0xFFFFF2BC)
            )
            "Maghrib" -> PrayerAtmosphere(
                skyTop = Color(0xFF53339C),
                skyMid = Color(0xFF9363C2),
                skyBot = Color(0xFFF0B4CF),
                farDomeColor = Color(0xFF72549C),
                nearDomeColor = Color(0xFF393261),
                panelColor = Color(0xFF322C57),
                showMoon = true,
                celestialColor = Color(0xFFFDF8FF)
            )
            else -> PrayerAtmosphere( // Isya
                skyTop = Color(0xFF1D0E3B),
                skyMid = Color(0xFF4C1C69),
                skyBot = Color(0xFF2E1752),
                farDomeColor = Color(0xFF431A5C),
                nearDomeColor = Color(0xFF1A0B30),
                panelColor = Color(0xFF17092B),
                showMoon = true,
                celestialColor = Color(0xFFFCE7F3)
            )
        }
    }

    val skyTop by animateColorAsState(targetAtmo.skyTop, tween(650), label = "sky_top")
    val skyMid by animateColorAsState(targetAtmo.skyMid, tween(650), label = "sky_mid")
    val skyBot by animateColorAsState(targetAtmo.skyBot, tween(650), label = "sky_bot")
    val farDome by animateColorAsState(targetAtmo.farDomeColor, tween(650), label = "far_dome")
    val nearDome by animateColorAsState(targetAtmo.nearDomeColor, tween(650), label = "near_dome")
    val panelColor by animateColorAsState(targetAtmo.panelColor, tween(650), label = "panel_bg")

    val infinite = rememberInfiniteTransition(label = "prayer_sky_atmosphere")
    val driftPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 13_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "drift_phase"
    )
    val twinklePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3_400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "twinkle_phase"
    )
    val meteorPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5_800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "meteor_phase"
    )

    val triggerGpsRefresh: () -> Unit = {
        if (LocationHelper.hasLocationPermission(context)) {
            viewModel.detectAndApplyUserLocation(silent = false)
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        }
    }

    // Two-zone vertical layout: Top Living Sky & Majestic Mosque Stage (weight 1f) + Bottom Frosted Prayer Panel.
    // Anchoring the mosque skyline flush to the bottom of the Top Stage guarantees it NEVER sinks behind the panel!
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(panelColor)
            .testTag("prayer_screen")
    ) {
        // 1. TOP ATMOSPHERIC SKY + MOSQUE HORIZON STAGE (100% unobstructed above the prayer list!)
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(skyTop, skyMid, skyBot)))
        ) {
            val reusableBirdPath = remember { Path() }
            val reusableFarPath = remember { Path() }
            val reusableNearPath = remember { Path() }
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val pulse = 0.94f + 0.08f * sin(twinklePhase)
                val celestialCenter = Offset(w * 0.50f, h * 0.62f)

                // A. 5-Time Unique Living Sky Animations
                when (activeAtmosphereName) {
                    "Subuh" -> {
                        // Rising violet-rose dawn horizon glow
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFC4B5FD).copy(alpha = 0.30f * pulse), Color.Transparent),
                                center = Offset(w * 0.50f, h * 0.92f),
                                radius = w * 0.78f
                            ),
                            radius = w * 0.78f,
                            center = Offset(w * 0.50f, h * 0.92f)
                        )
                        drawTwinklingStars(w, h, twinklePhase, count = 14, maxAlpha = 0.88f)
                        drawShootingStar(w, h, meteorPhase, startXFrac = 0.82f, startYFrac = 0.16f)
                    }
                    "Dzuhur" -> {
                        // Rotating luminous sunbeams + 3 gliding fluffy white clouds
                        val rayCount = 14
                        val baseAngle = driftPhase * 360f
                        for (i in 0 until rayCount) {
                            val deg = baseAngle + i * (360f / rayCount)
                            val rad = deg * (PI / 180.0)
                            val inner = w * 0.11f
                            val outer = w * (0.27f + 0.04f * sin(twinklePhase + i).toFloat())
                            drawLine(
                                color = Color(0xFFFFFCE0).copy(alpha = 0.30f),
                                start = Offset(
                                    celestialCenter.x + (cos(rad) * inner).toFloat(),
                                    celestialCenter.y + (sin(rad) * inner).toFloat()
                                ),
                                end = Offset(
                                    celestialCenter.x + (cos(rad) * outer).toFloat(),
                                    celestialCenter.y + (sin(rad) * outer).toFloat()
                                ),
                                strokeWidth = 3.dp.toPx(),
                                cap = StrokeCap.Round
                            )
                        }
                        drawDriftingCloud(w, h * 0.30f, driftPhase, scale = 1.0f, Color.White.copy(alpha = 0.42f))
                        drawDriftingCloud(w, h * 0.48f, (driftPhase + 0.42f) % 1f, scale = 0.82f, Color.White.copy(alpha = 0.32f))
                        drawDriftingCloud(w, h * 0.22f, (driftPhase + 0.76f) % 1f, scale = 0.68f, Color.White.copy(alpha = 0.28f))
                    }
                    "Ashar" -> {
                        // Warm rising golden sun-motes + graceful flock of gliding silhouette birds
                        for (i in 0 until 12) {
                            val progress = (driftPhase * 1.45f + i * 0.12f) % 1f
                            val mx = w * (0.08f + (i * 0.082f) % 0.84f) + sin(twinklePhase + i).toFloat() * 14f
                            val my = h * 0.90f - progress * (h * 0.62f)
                            val alpha = sin(progress * PI).toFloat().coerceIn(0f, 1f) * 0.68f
                            drawCircle(Color(0xFFFFF5BA).copy(alpha = alpha), (2.2f + (i % 3)).dp.toPx(), Offset(mx, my))
                        }
                        for (b in 0 until 4) {
                            val bx = ((driftPhase + b * 0.09f) % 1.24f - 0.12f) * w
                            val by = h * (0.36f + b * 0.055f) + sin(twinklePhase * 2f + b).toFloat() * 6.dp.toPx()
                            val flap = sin(twinklePhase * 3.2f + b * 1.4f).toFloat() * 4.5.dp.toPx()
                            reusableBirdPath.reset()
                            reusableBirdPath.moveTo(bx - 11.dp.toPx(), by + flap)
                            reusableBirdPath.quadraticTo(bx - 5.dp.toPx(), by - 5.dp.toPx(), bx, by)
                            reusableBirdPath.quadraticTo(bx + 5.dp.toPx(), by - 5.dp.toPx(), bx + 11.dp.toPx(), by + flap)
                            drawPath(reusableBirdPath, Color(0xFF693B42).copy(alpha = 0.62f), style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round))
                        }
                    }
                    "Maghrib" -> {
                        // Dreamy pastel twilight clouds + emerging evening stars + rosy horizon shimmer
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(Color(0xFFF9A8D4).copy(alpha = 0.30f * pulse), Color.Transparent),
                                center = Offset(w * 0.50f, h * 0.90f),
                                radius = w * 0.72f
                            ),
                            radius = w * 0.72f,
                            center = Offset(w * 0.50f, h * 0.90f)
                        )
                        drawTwinklingStars(w, h, twinklePhase, count = 10, maxAlpha = 0.68f)
                        drawDriftingCloud(w, h * 0.38f, driftPhase, scale = 0.96f, Color(0xFFFBCFE8).copy(alpha = 0.26f))
                        drawDriftingCloud(w, h * 0.54f, (driftPhase + 0.52f) % 1f, scale = 0.74f, Color(0xFFE9D5FF).copy(alpha = 0.24f))
                    }
                    else -> {
                        // Isya: Deep night sparkling constellation starfield + shooting star
                        drawTwinklingStars(w, h, twinklePhase, count = 18, maxAlpha = 0.94f)
                        drawShootingStar(w, h, (meteorPhase + 0.30f) % 1f, startXFrac = 0.28f, startYFrac = 0.22f)
                    }
                }

                // B. Breathing Concentric Celestial Halo (Crescent Moon or Radiant Sun)
                listOf(w * 0.28f to 0.10f, w * 0.20f to 0.16f, w * 0.13f to 0.26f).forEach { (r, alpha) ->
                    drawCircle(
                        color = targetAtmo.celestialColor.copy(alpha = alpha),
                        radius = r * pulse,
                        center = celestialCenter
                    )
                }
                if (targetAtmo.showMoon) {
                    drawCircle(targetAtmo.celestialColor, w * 0.068f, celestialCenter)
                    drawCircle(skyMid, w * 0.061f, Offset(celestialCenter.x - w * 0.024f, celestialCenter.y - w * 0.015f))
                } else {
                    drawCircle(targetAtmo.celestialColor, w * 0.082f, celestialCenter)
                }

                // C. Distant Layered Mosque Silhouette & Rolling Hills (anchored cleanly at bottom h)
                val base = h
                reusableFarPath.reset()
                reusableFarPath.moveTo(0f, base)
                reusableFarPath.lineTo(0f, base - h * 0.16f)
                reusableFarPath.quadraticTo(w * 0.14f, base - h * 0.34f, w * 0.28f, base - h * 0.16f)
                reusableFarPath.lineTo(w * 0.56f, base - h * 0.15f)
                reusableFarPath.quadraticTo(w * 0.67f, base - h * 0.30f, w * 0.78f, base - h * 0.15f)
                reusableFarPath.lineTo(w, base - h * 0.16f)
                reusableFarPath.lineTo(w, base)
                reusableFarPath.close()
                drawPath(reusableFarPath, color = farDome.copy(alpha = 0.52f))

                // D. Majestic Foreground Mosque Skyline (100% standing cleanly ABOVE the bottom edge!)
                val courtyardTop = base - h * 0.09f
                reusableNearPath.reset()
                reusableNearPath.moveTo(0f, base)
                reusableNearPath.lineTo(0f, courtyardTop)
                // Left tall slender minaret with balcony & pointed spire
                reusableNearPath.lineTo(w * 0.14f, courtyardTop)
                reusableNearPath.lineTo(w * 0.14f, base - h * 0.28f)
                reusableNearPath.lineTo(w * 0.125f, base - h * 0.28f)
                reusableNearPath.lineTo(w * 0.125f, base - h * 0.30f)
                reusableNearPath.lineTo(w * 0.145f, base - h * 0.30f)
                reusableNearPath.lineTo(w * 0.17f, base - h * 0.38f)
                reusableNearPath.lineTo(w * 0.195f, base - h * 0.30f)
                reusableNearPath.lineTo(w * 0.215f, base - h * 0.30f)
                reusableNearPath.lineTo(w * 0.215f, base - h * 0.28f)
                reusableNearPath.lineTo(w * 0.20f, base - h * 0.28f)
                reusableNearPath.lineTo(w * 0.20f, courtyardTop - h * 0.02f)
                // Small mid side dome
                reusableNearPath.lineTo(w * 0.34f, courtyardTop - h * 0.02f)
                reusableNearPath.quadraticTo(w * 0.42f, base - h * 0.23f, w * 0.50f, courtyardTop - h * 0.02f)
                // Grand main onion dome on right
                reusableNearPath.lineTo(w * 0.58f, courtyardTop - h * 0.03f)
                reusableNearPath.cubicTo(
                    w * 0.56f, base - h * 0.24f,
                    w * 0.68f, base - h * 0.35f,
                    w * 0.77f, base - h * 0.38f
                )
                reusableNearPath.cubicTo(
                    w * 0.86f, base - h * 0.35f,
                    w * 0.98f, base - h * 0.24f,
                    w * 0.96f, courtyardTop - h * 0.03f
                )
                reusableNearPath.lineTo(w, courtyardTop - h * 0.02f)
                reusableNearPath.lineTo(w, base)
                reusableNearPath.close()
                drawPath(reusableNearPath, color = nearDome)

                // Spire finials on grand dome & left minaret
                drawLine(nearDome, Offset(w * 0.77f, base - h * 0.375f), Offset(w * 0.77f, base - h * 0.45f), strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round)
                drawCircle(nearDome, 3.8.dp.toPx(), Offset(w * 0.77f, base - h * 0.425f))
                drawLine(nearDome, Offset(w * 0.17f, base - h * 0.375f), Offset(w * 0.17f, base - h * 0.425f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)

                // Warm glowing arched mosque windows (glow softly at night, subtle tint by day)
                val windowGlow = if (targetAtmo.showMoon) 0.58f + 0.36f * sin(twinklePhase) else 0.32f
                val windowColor = if (targetAtmo.showMoon) Color(0xFFFEF08A) else Color.White.copy(alpha = 0.65f)
                val windowPositions = listOf(
                    Offset(w * 0.17f, base - h * 0.21f),
                    Offset(w * 0.42f, base - h * 0.11f),
                    Offset(w * 0.71f, base - h * 0.14f),
                    Offset(w * 0.77f, base - h * 0.15f),
                    Offset(w * 0.83f, base - h * 0.14f)
                )
                windowPositions.forEach { wp ->
                    if (targetAtmo.showMoon) {
                        drawCircle(Color(0xFFFDE68A).copy(alpha = 0.22f * windowGlow), 11.dp.toPx(), wp)
                    }
                    drawRoundRect(
                        color = windowColor.copy(alpha = windowGlow),
                        topLeft = Offset(wp.x - 3.5.dp.toPx(), wp.y - 6.dp.toPx()),
                        size = Size(7.dp.toPx(), 12.dp.toPx()),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                }
            }

            // Foreground Sky Header + Countdown + Bottom-Left Date
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            onClick = { viewModel.navigateBack() },
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.22f),
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("prayer_back_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = tr("Tutup", "Close"),
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        Text(
                            text = if (previewPrayerName != null) {
                                "${tr("Suasana", "Mood")} · ${CMRLang.prayerName(activeAtmosphereName, lang)}"
                            } else {
                                tr("Waktu sholat berikutnya", "Next prayer time")
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.94f)
                        )

                        Surface(
                            onClick = triggerGpsRefresh,
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.22f),
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("prayer_location_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.MyLocation,
                                    contentDescription = tr("Perbarui Lokasi GPS", "Refresh GPS Location"),
                                    tint = Color.White,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Surface(
                        onClick = triggerGpsRefresh,
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.18f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Text(
                                text = "${schedule.cityName.ifBlank { tr("Lokasi Anda", "Your Location") }} · ${schedule.timezoneLabel}",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }

                    Text(
                        text = countdownHHmmss,
                        fontSize = 42.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White,
                        style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum")
                    )

                    Text(
                        text = "${CMRLang.prayerName(nextPrayer.name, lang)} · ${nextPrayer.timeHHmm}",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White.copy(alpha = 0.92f)
                    )

                    if (previewPrayerName != null) {
                        Surface(
                            onClick = { previewPrayerName = null },
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.24f)
                        ) {
                            Text(
                                text = tr("Kembali ke waktu sekarang", "Back to live sky"),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Bottom-left horizon date label right above the panel rim
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = tr("Hari Ini", "Today"),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White.copy(alpha = 0.90f)
                        )
                        Text(
                            text = CMRLang.formatDateKey(todayKey, lang),
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.80f)
                        )
                    }
                    Text(
                        text = tr("Ketuk waktu untuk animasi", "Tap slot to preview sky"),
                        fontSize = 10.sp,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }
            }
        }

        // 2. BOTTOM FROSTED 5-PRAYER SCHEDULE PANEL (compact & crisp, never covers mosque!)
        Surface(
            shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
            color = panelColor,
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                schedule.allSlots.forEach { slot ->
                    val isNext = !nextPrayer.isTomorrow && nextPrayer.name == slot.name
                    val isPreviewed = activeAtmosphereName == slot.name
                    Surface(
                        onClick = {
                            previewPrayerName = if (previewPrayerName == slot.name) null else slot.name
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = when {
                            isPreviewed -> Color.White.copy(alpha = 0.20f)
                            isNext -> Color.White.copy(alpha = 0.12f)
                            else -> Color.Transparent
                        },
                        border = if (isPreviewed || isNext) BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)) else null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = CMRLang.prayerName(slot.name, lang),
                                    fontSize = 14.sp,
                                    fontWeight = if (isNext || isPreviewed) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isNext || isPreviewed) Color.White else Color.White.copy(alpha = 0.75f)
                                )
                                if (isNext) {
                                    Surface(
                                        shape = CircleShape,
                                        color = CMRLimeMint.copy(alpha = 0.24f)
                                    ) {
                                        Text(
                                            text = tr("Berikutnya", "Next"),
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = CMRLimeMint,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = slot.timeHHmm,
                                    fontSize = 14.5.sp,
                                    fontWeight = if (isNext || isPreviewed) FontWeight.ExtraBold else FontWeight.SemiBold,
                                    color = if (isNext || isPreviewed) Color.White else Color.White.copy(alpha = 0.84f),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum")
                                )
                                Icon(
                                    imageVector = if (isNext) Icons.Default.NotificationsActive else Icons.Default.NotificationsNone,
                                    contentDescription = null,
                                    tint = if (isNext) CMRLimeMint else Color.White.copy(alpha = 0.50f),
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = triggerGpsRefresh,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.38f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                    ) {
                        Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Perbarui GPS", "Sync GPS"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = {
                            viewModel.openAgentWithPrompt(
                                CMRLang.tr(
                                    lang,
                                    "Susun jadwal belajar hari ini yang rapi tanpa bentrok dengan waktu sholat (${schedule.toPromptSummary()}).",
                                    "Plan a balanced study schedule today that respects my prayer times (${schedule.toPromptSummary()})."
                                )
                            )
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = CMRObsidian
                        ),
                        modifier = Modifier
                            .weight(1.2f)
                            .height(44.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Atur Jadwal", "Plan Day"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

private fun DrawScope.drawTwinklingStars(
    w: Float,
    h: Float,
    twinklePhase: Float,
    count: Int,
    maxAlpha: Float
) {
    val coords = listOf(
        0.09f to 0.14f, 0.22f to 0.24f, 0.34f to 0.12f, 0.46f to 0.34f,
        0.64f to 0.14f, 0.76f to 0.24f, 0.88f to 0.16f, 0.92f to 0.38f,
        0.14f to 0.44f, 0.28f to 0.40f, 0.68f to 0.42f, 0.82f to 0.34f,
        0.07f to 0.30f, 0.56f to 0.22f, 0.38f to 0.28f, 0.72f to 0.10f,
        0.20f to 0.52f, 0.85f to 0.50f
    )
    val n = count.coerceAtMost(coords.size)
    for (i in 0 until n) {
        val (fx, fy) = coords[i]
        val wave = 0.35f + 0.65f * ((sin(twinklePhase + i * 0.95f) + 1f) * 0.5f)
        val r = if (i % 3 == 0) 2.6.dp.toPx() else 1.7.dp.toPx()
        drawCircle(
            color = Color.White.copy(alpha = maxAlpha * wave),
            radius = r * (0.85f + 0.25f * wave),
            center = Offset(w * fx, h * fy)
        )
    }
}

private fun DrawScope.drawShootingStar(
    w: Float,
    h: Float,
    phase: Float,
    startXFrac: Float,
    startYFrac: Float
) {
    if (phase > 0.24f) return
    val t = phase / 0.24f
    val alpha = sin(t * PI).toFloat().coerceIn(0f, 1f)
    val sx = w * startXFrac - t * w * 0.36f
    val sy = h * startYFrac + t * h * 0.22f
    val tailX = sx + w * 0.14f
    val tailY = sy - h * 0.08f
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(Color.White.copy(alpha = 0.95f * alpha), Color.Transparent),
            start = Offset(sx, sy),
            end = Offset(tailX, tailY)
        ),
        start = Offset(sx, sy),
        end = Offset(tailX, tailY),
        strokeWidth = 2.2.dp.toPx(),
        cap = StrokeCap.Round
    )
    drawCircle(Color.White.copy(alpha = alpha), 2.5.dp.toPx(), Offset(sx, sy))
}

private fun DrawScope.drawDriftingCloud(
    w: Float,
    cy: Float,
    phase: Float,
    scale: Float,
    color: Color
) {
    val span = w + 180.dp.toPx()
    val cx = (phase % 1f) * span - 90.dp.toPx()
    val r = 24.dp.toPx() * scale
    drawCircle(color, r * 0.85f, Offset(cx - r * 0.9f, cy + r * 0.2f))
    drawCircle(color, r * 1.15f, Offset(cx, cy))
    drawCircle(color, r * 0.82f, Offset(cx + r * 0.95f, cy + r * 0.22f))
    drawRoundRect(
        color = color,
        topLeft = Offset(cx - r * 1.4f, cy + r * 0.1f),
        size = Size(r * 2.8f, r * 0.92f),
        cornerRadius = CornerRadius(r * 0.45f, r * 0.45f)
    )
}
