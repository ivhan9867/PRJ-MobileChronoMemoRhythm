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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    // Optional preview override so users can tap any of the 5 prayer slots to experience its unique live animation!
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

    // Always sync live GPS location on screen entry (prompts if permission not yet granted)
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

    // Exact HH:MM:SS remaining until next prayer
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

    // 5 Dynamic Atmospheric Sky Palettes (Subuh / Dzuhur / Ashar / Maghrib / Isya)
    val targetAtmo = remember(activeAtmosphereName) {
        when (activeAtmosphereName) {
            "Subuh" -> PrayerAtmosphere(
                skyTop = Color(0xFF141136),
                skyMid = Color(0xFF2B2466),
                skyBot = Color(0xFF53479B),
                farDomeColor = Color(0xFF231D54),
                nearDomeColor = Color(0xFF0E0B26),
                panelColor = Color(0xFF12102C),
                showMoon = true,
                celestialColor = Color(0xFFEAE6FF)
            )
            "Dzuhur" -> PrayerAtmosphere(
                skyTop = Color(0xFF1B9EE0),
                skyMid = Color(0xFF5AC8F5),
                skyBot = Color(0xFFC2EEFF),
                farDomeColor = Color(0xFF4CA5C9),
                nearDomeColor = Color(0xFF3E5B73),
                panelColor = Color(0xFF2E4960),
                showMoon = false,
                celestialColor = Color(0xFFFFF6BF)
            )
            "Ashar" -> PrayerAtmosphere(
                skyTop = Color(0xFFEB543A),
                skyMid = Color(0xFFFA8D62),
                skyBot = Color(0xFFFEDBB0),
                farDomeColor = Color(0xFFC97362),
                nearDomeColor = Color(0xFF6B3E40),
                panelColor = Color(0xFF593236),
                showMoon = false,
                celestialColor = Color(0xFFFFF1BD)
            )
            "Maghrib" -> PrayerAtmosphere(
                skyTop = Color(0xFF5E3FA8),
                skyMid = Color(0xFF976EC7),
                skyBot = Color(0xFFE7B8D7),
                farDomeColor = Color(0xFF725B9E),
                nearDomeColor = Color(0xFF3F3B66),
                panelColor = Color(0xFF35325B),
                showMoon = true,
                celestialColor = Color(0xFFF8F4FF)
            )
            else -> PrayerAtmosphere( // Isya
                skyTop = Color(0xFF281042),
                skyMid = Color(0xFF5E1E6B),
                skyBot = Color(0xFF2E1448),
                farDomeColor = Color(0xFF4C1B59),
                nearDomeColor = Color(0xFF1C0A2C),
                panelColor = Color(0xFF180927),
                showMoon = true,
                celestialColor = Color(0xFFFCE7F3)
            )
        }
    }

    // Silky smooth cross-fade when switching between the 5 prayer atmospheres
    val skyTop by animateColorAsState(targetAtmo.skyTop, tween(650), label = "sky_top")
    val skyMid by animateColorAsState(targetAtmo.skyMid, tween(650), label = "sky_mid")
    val skyBot by animateColorAsState(targetAtmo.skyBot, tween(650), label = "sky_bot")
    val farDome by animateColorAsState(targetAtmo.farDomeColor, tween(650), label = "far_dome")
    val nearDome by animateColorAsState(targetAtmo.nearDomeColor, tween(650), label = "near_dome")
    val panelColor by animateColorAsState(targetAtmo.panelColor, tween(650), label = "panel_bg")

    // Lightweight 60fps atmospheric animation phases (clouds, sunbeams, birds, twinkling stars, meteors, lanterns)
    val infinite = rememberInfiniteTransition(label = "prayer_sky_atmosphere")
    val driftPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "drift_phase"
    )
    val twinklePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3_600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "twinkle_phase"
    )
    val meteorPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6_200, easing = LinearEasing),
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

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(skyTop, skyMid, skyBot)))
            .testTag("prayer_screen")
    ) {
        // 5-Time Living Animated Atmospheric Sky + Mosque Silhouette Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val horizonY = h * 0.49f
            val pulse = 0.94f + 0.08f * sin(twinklePhase)
            val celestialCenter = Offset(w * 0.48f, horizonY - h * 0.11f)

            // 1. Time-specific living sky animations!
            when (activeAtmosphereName) {
                "Subuh" -> {
                    // Dawn horizon soft violet mist glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFA78BFA).copy(alpha = 0.24f * pulse), Color.Transparent),
                            center = Offset(w * 0.5f, horizonY - h * 0.02f),
                            radius = w * 0.72f
                        ),
                        radius = w * 0.72f,
                        center = Offset(w * 0.5f, horizonY - h * 0.02f)
                    )
                    drawTwinklingStars(w, h, twinklePhase, count = 12, maxAlpha = 0.85f)
                    drawShootingStar(w, h, meteorPhase, startXFrac = 0.78f, startYFrac = 0.14f)
                }
                "Dzuhur" -> {
                    // Rotating luminous midday sunbeams radiating from the sun
                    val rayCount = 12
                    val baseAngle = driftPhase * 360f
                    for (i in 0 until rayCount) {
                        val deg = baseAngle + i * (360f / rayCount)
                        val rad = deg * (PI / 180.0)
                        val inner = w * 0.12f
                        val outer = w * (0.26f + 0.04f * sin(twinklePhase + i).toFloat())
                        drawLine(
                            color = Color(0xFFFFF9DB).copy(alpha = 0.24f),
                            start = Offset(
                                celestialCenter.x + (cos(rad) * inner).toFloat(),
                                celestialCenter.y + (sin(rad) * inner).toFloat()
                            ),
                            end = Offset(
                                celestialCenter.x + (cos(rad) * outer).toFloat(),
                                celestialCenter.y + (sin(rad) * outer).toFloat()
                            ),
                            strokeWidth = 3.2.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                    // 3 Soft gliding midday clouds
                    drawDriftingCloud(w, h * 0.22f, driftPhase, speed = 1f, scale = 1.0f, Color.White.copy(alpha = 0.34f))
                    drawDriftingCloud(w, h * 0.30f, (driftPhase + 0.45f) % 1f, speed = 1f, scale = 0.78f, Color.White.copy(alpha = 0.26f))
                    drawDriftingCloud(w, h * 0.16f, (driftPhase + 0.75f) % 1f, speed = 1f, scale = 0.65f, Color.White.copy(alpha = 0.22f))
                }
                "Ashar" -> {
                    // Floating golden afternoon sun-motes drifting upward
                    for (i in 0 until 10) {
                        val progress = (driftPhase * 1.4f + i * 0.13f) % 1f
                        val mx = w * (0.10f + (i * 0.088f) % 0.82f) + sin(twinklePhase + i).toFloat() * 14f
                        val my = horizonY - progress * (h * 0.34f)
                        val alpha = sin(progress * PI).toFloat().coerceIn(0f, 1f) * 0.58f
                        drawCircle(Color(0xFFFFF3B0).copy(alpha = alpha), (2.5f + (i % 3)).dp.toPx(), Offset(mx, my))
                    }
                    // Gliding V-shaped silhouette birds across golden sunset sky
                    for (b in 0 until 3) {
                        val bx = ((driftPhase + b * 0.11f) % 1.2f - 0.1f) * w
                        val by = h * (0.20f + b * 0.032f) + sin(twinklePhase * 2f + b).toFloat() * 6.dp.toPx()
                        val wingFlap = sin(twinklePhase * 3f + b * 1.3f).toFloat() * 4.dp.toPx()
                        val birdPath = Path().apply {
                            moveTo(bx - 11.dp.toPx(), by + wingFlap)
                            quadraticTo(bx - 5.dp.toPx(), by - 5.dp.toPx(), bx, by)
                            quadraticTo(bx + 5.dp.toPx(), by - 5.dp.toPx(), bx + 11.dp.toPx(), by + wingFlap)
                        }
                        drawPath(
                            path = birdPath,
                            color = Color(0xFF6B3E40).copy(alpha = 0.55f),
                            style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                }
                "Maghrib" -> {
                    // Dreamy twilight drifting pastel clouds + emerging early evening stars
                    drawTwinklingStars(w, h, twinklePhase, count = 8, maxAlpha = 0.60f)
                    drawDriftingCloud(w, h * 0.25f, driftPhase, speed = 1f, scale = 0.95f, Color(0xFFFBCFE8).copy(alpha = 0.22f))
                    drawDriftingCloud(w, h * 0.33f, (driftPhase + 0.52f) % 1f, speed = 1f, scale = 0.72f, Color(0xFFE9D5FF).copy(alpha = 0.20f))
                }
                else -> {
                    // Isya: Rich night starfield + shooting star
                    drawTwinklingStars(w, h, twinklePhase, count = 16, maxAlpha = 0.90f)
                    drawShootingStar(w, h, (meteorPhase + 0.35f) % 1f, startXFrac = 0.26f, startYFrac = 0.16f)
                }
            }

            // 2. Breathing Concentric Glowing Celestial Halo (Moon or Sun)
            listOf(w * 0.30f to 0.09f, w * 0.22f to 0.15f, w * 0.15f to 0.23f).forEach { (r, alpha) ->
                drawCircle(
                    color = targetAtmo.celestialColor.copy(alpha = alpha),
                    radius = r * pulse,
                    center = celestialCenter
                )
            }
            if (targetAtmo.showMoon) {
                drawCircle(
                    color = targetAtmo.celestialColor,
                    radius = w * 0.075f,
                    center = celestialCenter
                )
                drawCircle(
                    color = skyMid,
                    radius = w * 0.068f,
                    center = Offset(celestialCenter.x - w * 0.028f, celestialCenter.y - w * 0.018f)
                )
            } else {
                drawCircle(
                    color = targetAtmo.celestialColor,
                    radius = w * 0.095f,
                    center = celestialCenter
                )
            }

            // 3. Far distant mosque silhouettes
            val farDomePath = Path().apply {
                moveTo(0f, horizonY)
                lineTo(0f, horizonY - 40f)
                quadraticTo(w * 0.16f, horizonY - 125f, w * 0.32f, horizonY - 40f)
                lineTo(w * 0.56f, horizonY - 40f)
                quadraticTo(w * 0.68f, horizonY - 110f, w * 0.80f, horizonY - 40f)
                lineTo(w, horizonY - 40f)
                lineTo(w, horizonY + 40f)
                lineTo(0f, horizonY + 40f)
                close()
            }
            drawPath(farDomePath, color = farDome.copy(alpha = 0.55f))

            // 4. Foreground Mosque Dome + Minarets Silhouette
            val nearMosquePath = Path().apply {
                moveTo(0f, h)
                lineTo(0f, horizonY - 12f)
                lineTo(w * 0.20f, horizonY - 12f)
                lineTo(w * 0.20f, horizonY - 98f)
                lineTo(w * 0.23f, horizonY - 126f)
                lineTo(w * 0.26f, horizonY - 98f)
                lineTo(w * 0.26f, horizonY - 18f)
                lineTo(w * 0.38f, horizonY - 18f)
                quadraticTo(w * 0.44f, horizonY - 68f, w * 0.50f, horizonY - 18f)
                lineTo(w * 0.62f, horizonY - 22f)
                quadraticTo(w * 0.62f, horizonY - 102f, w * 0.80f, horizonY - 134f)
                quadraticTo(w * 0.98f, horizonY - 102f, w * 0.98f, horizonY - 22f)
                lineTo(w, horizonY - 22f)
                lineTo(w, h)
                close()
            }
            drawPath(nearMosquePath, color = nearDome)

            // Grand Dome Finial Spire
            drawLine(
                color = nearDome,
                start = Offset(w * 0.80f, horizonY - 132f),
                end = Offset(w * 0.80f, horizonY - 166f),
                strokeWidth = 5f
            )
            drawCircle(
                color = nearDome,
                radius = 7f,
                center = Offset(w * 0.80f, horizonY - 154f)
            )

            // Warm glowing mosque arched window lantern lights during night prayers (Isya / Maghrib / Subuh)
            if (targetAtmo.showMoon) {
                val lanternGlow = 0.55f + 0.35f * sin(twinklePhase)
                val windows = listOf(
                    Offset(w * 0.23f, horizonY - 64f),
                    Offset(w * 0.74f, horizonY - 46f),
                    Offset(w * 0.80f, horizonY - 46f),
                    Offset(w * 0.86f, horizonY - 46f)
                )
                windows.forEach { wp ->
                    drawCircle(
                        color = Color(0xFFFDE68A).copy(alpha = 0.26f * lanternGlow),
                        radius = 12.dp.toPx(),
                        center = wp
                    )
                    drawOval(
                        color = Color(0xFFFEF08A).copy(alpha = 0.82f * lanternGlow),
                        topLeft = Offset(wp.x - 3.5.dp.toPx(), wp.y - 5.dp.toPx()),
                        size = Size(7.dp.toPx(), 10.dp.toPx())
                    )
                }
            }
        }

        // Foreground Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Controls (Back X | Label | Live GPS Refresh Button)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    onClick = { viewModel.navigateBack() },
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.20f),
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
                    color = Color.White.copy(alpha = 0.20f),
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

            // Live GPS City Badge + HH:MM:SS Countdown
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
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
                        Icon(
                            imageVector = Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${schedule.cityName.ifBlank { tr("Lokasi Anda", "Your Location") }} · ${schedule.timezoneLabel}",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                Text(
                    text = countdownHHmmss,
                    fontSize = 44.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum")
                )

                Text(
                    text = "${CMRLang.prayerName(nextPrayer.name, lang)} · ${nextPrayer.timeHHmm}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.90f)
                )

                if (previewPrayerName != null) {
                    Surface(
                        onClick = { previewPrayerName = null },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.22f)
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

            Spacer(modifier = Modifier.weight(1f))

            // Horizon Date Label
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = tr("Hari Ini", "Today"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                    Text(
                        text = CMRLang.formatDateKey(todayKey, lang),
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }
                Text(
                    text = tr("Ketuk waktu untuk animasi", "Tap slot to preview sky"),
                    fontSize = 10.5.sp,
                    color = Color.White.copy(alpha = 0.72f)
                )
            }

            // Frosted Atmospheric 5-Prayer List Panel
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = panelColor.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    schedule.allSlots.forEach { slot ->
                        val isNext = !nextPrayer.isTomorrow && nextPrayer.name == slot.name
                        val isPreviewed = activeAtmosphereName == slot.name
                        Surface(
                            onClick = {
                                previewPrayerName = if (previewPrayerName == slot.name) null else slot.name
                            },
                            shape = RoundedCornerShape(16.dp),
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
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = CMRLang.prayerName(slot.name, lang),
                                        fontSize = 15.sp,
                                        fontWeight = if (isNext || isPreviewed) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isNext || isPreviewed) Color.White else Color.White.copy(alpha = 0.72f)
                                    )
                                    if (isNext) {
                                        Surface(
                                            shape = CircleShape,
                                            color = CMRLimeMint.copy(alpha = 0.24f)
                                        ) {
                                            Text(
                                                text = tr("Berikutnya", "Next"),
                                                fontSize = 9.5.sp,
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
                                        fontSize = 15.sp,
                                        fontWeight = if (isNext || isPreviewed) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = if (isNext || isPreviewed) Color.White else Color.White.copy(alpha = 0.80f),
                                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum")
                                    )
                                    Icon(
                                        imageVector = if (isNext) Icons.Default.NotificationsActive else Icons.Default.NotificationsNone,
                                        contentDescription = null,
                                        tint = if (isNext) CMRLimeMint else Color.White.copy(alpha = 0.48f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Action Row: GPS Refresh + Ask Capi AI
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
                                .height(46.dp)
                        ) {
                            Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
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
                                .height(46.dp)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Atur Jadwal", "Plan Day"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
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
        0.10f to 0.16f, 0.22f to 0.22f, 0.34f to 0.14f, 0.44f to 0.26f,
        0.62f to 0.15f, 0.74f to 0.21f, 0.86f to 0.17f, 0.91f to 0.28f,
        0.16f to 0.31f, 0.29f to 0.29f, 0.68f to 0.29f, 0.80f to 0.26f,
        0.07f to 0.24f, 0.54f to 0.19f, 0.39f to 0.20f, 0.71f to 0.12f
    )
    val n = count.coerceAtMost(coords.size)
    for (i in 0 until n) {
        val (fx, fy) = coords[i]
        val wave = 0.35f + 0.65f * ((sin(twinklePhase + i * 0.9f) + 1f) * 0.5f)
        val r = if (i % 3 == 0) 2.8.dp.toPx() else 1.8.dp.toPx()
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
    // Active briefly for 22% of the cycle for a magical, non-distracting shooting star!
    if (phase > 0.22f) return
    val t = phase / 0.22f
    val alpha = sin(t * PI).toFloat().coerceIn(0f, 1f)
    val sx = w * startXFrac - t * w * 0.34f
    val sy = h * startYFrac + t * h * 0.12f
    val tailX = sx + w * 0.14f
    val tailY = sy - h * 0.05f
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
    speed: Float,
    scale: Float,
    color: Color
) {
    val span = w + 180.dp.toPx()
    val cx = ((phase * speed) % 1f) * span - 90.dp.toPx()
    val r = 24.dp.toPx() * scale
    drawCircle(color, r * 0.85f, Offset(cx - r * 0.9f, cy + r * 0.2f))
    drawCircle(color, r * 1.15f, Offset(cx, cy))
    drawCircle(color, r * 0.82f, Offset(cx + r * 0.95f, cy + r * 0.22f))
    drawRoundRect(
        color = color,
        topLeft = Offset(cx - r * 1.4f, cy + r * 0.1f),
        size = Size(r * 2.8f, r * 0.92f),
        cornerRadius = androidx.compose.ui.geometry.CornerRadius(r * 0.45f, r * 0.45f)
    )
}
