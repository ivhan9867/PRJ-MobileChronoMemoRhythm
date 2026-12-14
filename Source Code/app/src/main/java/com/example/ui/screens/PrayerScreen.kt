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
import androidx.compose.ui.graphics.lerp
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
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private data class PrayerAtmosphere(
    val skyTop: Color,
    val skyMid: Color,
    val skyBot: Color,
    val farDomeColor: Color,
    val nearDomeColor: Color,
    val panelColor: Color,
    val celestialColor: Color
)

private val PRAYER_PALETTES = arrayOf(
    // 0: Subuh (Deep indigo-violet dawn)
    PrayerAtmosphere(
        skyTop = Color(0xFF13113A),
        skyMid = Color(0xFF2B2770),
        skyBot = Color(0xFF6B59B5),
        farDomeColor = Color(0xFF2B2563),
        nearDomeColor = Color(0xFF141133),
        panelColor = Color(0xFF141133),
        celestialColor = Color(0xFFEDE9FE)
    ),
    // 1: Dzuhur (Luminous azure midday)
    PrayerAtmosphere(
        skyTop = Color(0xFF1494DB),
        skyMid = Color(0xFF4CC1F2),
        skyBot = Color(0xFFBCEBFF),
        farDomeColor = Color(0xFF5FAFD1),
        nearDomeColor = Color(0xFF335570),
        panelColor = Color(0xFF2B4A63),
        celestialColor = Color(0xFFFFF8C4)
    ),
    // 2: Ashar (Warm golden-coral afternoon)
    PrayerAtmosphere(
        skyTop = Color(0xFFE8523A),
        skyMid = Color(0xFFFA8E60),
        skyBot = Color(0xFFFEDFB4),
        farDomeColor = Color(0xFFD17764),
        nearDomeColor = Color(0xFF693B42),
        panelColor = Color(0xFF5A3138),
        celestialColor = Color(0xFFFFF2BC)
    ),
    // 3: Maghrib (Velvet violet-rose dusk)
    PrayerAtmosphere(
        skyTop = Color(0xFF53339C),
        skyMid = Color(0xFF9363C2),
        skyBot = Color(0xFFF0B4CF),
        farDomeColor = Color(0xFF72549C),
        nearDomeColor = Color(0xFF393261),
        panelColor = Color(0xFF322C57),
        celestialColor = Color(0xFFFDF8FF)
    ),
    // 4: Isya (Deep amethyst night sky)
    PrayerAtmosphere(
        skyTop = Color(0xFF1D0E3B),
        skyMid = Color(0xFF4C1C69),
        skyBot = Color(0xFF2E1752),
        farDomeColor = Color(0xFF431A5C),
        nearDomeColor = Color(0xFF1A0B30),
        panelColor = Color(0xFF17092B),
        celestialColor = Color(0xFFFCE7F3)
    )
)

private val STAR_COORDS = arrayOf(
    0.09f to 0.14f, 0.22f to 0.24f, 0.34f to 0.12f, 0.46f to 0.34f,
    0.64f to 0.14f, 0.76f to 0.24f, 0.88f to 0.16f, 0.92f to 0.38f,
    0.14f to 0.44f, 0.28f to 0.40f, 0.68f to 0.42f, 0.82f to 0.34f,
    0.07f to 0.30f, 0.56f to 0.22f, 0.38f to 0.28f, 0.72f to 0.10f,
    0.20f to 0.52f, 0.85f to 0.50f
)

private fun prayerNameToIndex(name: String): Float = when (name) {
    "Subuh" -> 0f
    "Dzuhur" -> 1f
    "Ashar" -> 2f
    "Maghrib" -> 3f
    else -> 4f
}

private fun sampleAtmosphere(progress: Float): PrayerAtmosphere {
    val clamped = progress.coerceIn(0f, 4f)
    val idxA = clamped.toInt().coerceIn(0, 3)
    val idxB = (idxA + 1).coerceIn(0, 4)
    val f = (clamped - idxA).coerceIn(0f, 1f)
    val a = PRAYER_PALETTES[idxA]
    val b = PRAYER_PALETTES[idxB]
    return PrayerAtmosphere(
        skyTop = lerp(a.skyTop, b.skyTop, f),
        skyMid = lerp(a.skyMid, b.skyMid, f),
        skyBot = lerp(a.skyBot, b.skyBot, f),
        farDomeColor = lerp(a.farDomeColor, b.farDomeColor, f),
        nearDomeColor = lerp(a.nearDomeColor, b.nearDomeColor, f),
        panelColor = lerp(a.panelColor, b.panelColor, f),
        celestialColor = lerp(a.celestialColor, b.celestialColor, f)
    )
}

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
    val targetSlotIndex = remember(activeAtmosphereName) { prayerNameToIndex(activeAtmosphereName) }

    // Paced, connected celestial journey: brief 110ms beat on tap, then smooth continuous
    // travel along the 5-prayer timeline so sky, sun/moon arc, stars, clouds & birds flow seamlessly!
    val celestialProgress = remember { Animatable(targetSlotIndex) }
    var isShiftingSky by remember { mutableStateOf(false) }

    LaunchedEffect(targetSlotIndex) {
        val distance = abs(targetSlotIndex - celestialProgress.value)
        if (distance > 0.01f) {
            isShiftingSky = true
            delay(110L) // Intentional calm pause so user perceives the shift beginning
            val durationMs = (950 + (distance * 260f).toInt()).coerceIn(950, 1850)
            celestialProgress.animateTo(
                targetValue = targetSlotIndex,
                animationSpec = tween(
                    durationMillis = durationMs,
                    easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
                )
            )
            isShiftingSky = false
        }
    }

    val panelColor by animateColorAsState(
        targetValue = PRAYER_PALETTES[targetSlotIndex.toInt().coerceIn(0, 4)].panelColor,
        animationSpec = tween(durationMillis = 980, delayMillis = 110, easing = FastOutSlowInEasing),
        label = "prayer_panel_bg"
    )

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

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(panelColor)
            .testTag("prayer_screen")
    ) {
        // 1. TOP ATMOSPHERIC SKY + CONNECTED CELESTIAL ARC + MOSQUE HORIZON STAGE
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            // Isolated 60fps Canvas composable: infinite transitions NEVER recompose the outer screen!
            PrayerSkyAtmosphereCanvas(
                celestialProgress = celestialProgress,
                modifier = Modifier.fillMaxSize()
            )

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
                            text = when {
                                isShiftingSky -> "${tr("Berpindah ke", "Shifting to")} ${CMRLang.prayerName(activeAtmosphereName, lang)}…"
                                previewPrayerName != null -> "${tr("Suasana", "Mood")} · ${CMRLang.prayerName(activeAtmosphereName, lang)}"
                                else -> tr("Waktu sholat berikutnya", "Next prayer time")
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White.copy(alpha = 0.94f)
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Preview full-screen animated prayer alert button
                            Surface(
                                onClick = {
                                    val targetSlot = schedule.allSlots.find { it.name == activeAtmosphereName }
                                        ?: schedule.subuh
                                    viewModel.triggerPrayerAlert(
                                        prayerName = targetSlot.name,
                                        timeHHmm = targetSlot.timeHHmm,
                                        cityName = schedule.cityName
                                    )
                                },
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.22f),
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("prayer_test_alert_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.NotificationsActive,
                                        contentDescription = tr("Uji Layar Pengingat Sholat", "Preview Prayer Alert"),
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }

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
                        text = tr("Ketuk waktu untuk transisi langit", "Tap slot for sky transition"),
                        fontSize = 10.sp,
                        color = Color.White.copy(alpha = 0.82f)
                    )
                }
            }
        }

        // 2. BOTTOM FROSTED 5-PRAYER SCHEDULE PANEL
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

                // Live 5-second Full-Screen Push Prayer Alert Test Button (works outside app & on lockscreen)
                OutlinedButton(
                    onClick = {
                        if (!com.example.alarm.ReminderScheduler.canShowFullScreenPrayerAlert(context)) {
                            viewModel.showToast(
                                CMRLang.tr(
                                    lang,
                                    "Aktifkan izin Layar Penuh agar pengingat sholat muncul langsung di layar utama HP",
                                    "Enable Full-Screen Intent permission so Prayer Alerts appear over your screen"
                                )
                            )
                            com.example.alarm.ReminderScheduler.openFullScreenIntentSettings(context)
                        } else {
                            val activeSlot = schedule.allSlots.find { it.name == activeAtmosphereName } ?: nextPrayer
                            com.example.alarm.ReminderScheduler.scheduleTestPrayerAlert(
                                context = context,
                                prayerName = activeSlot.name,
                                prayerTime = activeSlot.timeHHmm,
                                cityName = state.prayerCity.ifBlank { "Indonesia" },
                                delaySeconds = 5
                            )
                            viewModel.showToast(
                                CMRLang.tr(
                                    lang,
                                    "Pengingat layar penuh ${activeSlot.name} muncul dalam 5 detik! Coba ke Home atau kunci layar HP.",
                                    "${activeSlot.name} full-screen alert fires in 5s! Try locking screen or going Home."
                                )
                            )
                        }
                    },
                    shape = CircleShape,
                    border = BorderStroke(1.dp, CMRLimeMint.copy(alpha = 0.55f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp)
                ) {
                    Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = CMRLimeMint, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = tr("Uji Notifikasi Layar Penuh (5 dtk)", "Test Full-Screen Alert (5s)"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Isolated 60fps Sky Canvas driven purely inside the Draw phase (zero recompositions/sec).
 * Continuously morphs sky gradients, sun/moon arc trajectory, stars, clouds, sunbeams,
 * golden motes, gliding birds, and mosque window glow across `celestialProgress` (0f..4f).
 */
@Composable
private fun PrayerSkyAtmosphereCanvas(
    celestialProgress: Animatable<Float, AnimationVector1D>,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "prayer_sky_atmosphere")
    val driftPhase = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 13_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "drift_phase"
    )
    val twinklePhase = infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3_400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "twinkle_phase"
    )
    val meteorPhase = infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5_800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "meteor_phase"
    )

    val reusableBirdPath = remember { Path() }
    val reusableFarPath = remember { Path() }
    val reusableNearPath = remember { Path() }
    val reusableCloudPath = remember { Path() }
    val reusableRayPath = remember { Path() }
    val reusableMoonOuter = remember { Path() }
    val reusableMoonCut = remember { Path() }
    val reusableMoonCrescent = remember { Path() }
    val reusableStarPath = remember { Path() }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val p = celestialProgress.value.coerceIn(0f, 4f)
        val atmo = sampleAtmosphere(p)
        val drift = driftPhase.value
        val twinkle = twinklePhase.value
        val meteor = meteorPhase.value
        val pulse = 0.94f + 0.08f * sin(twinkle)

        // Smooth proximity weights for each prayer's unique living atmosphere (never snaps!)
        val subuhW = (1f - abs(p - 0f)).coerceIn(0f, 1f)
        val dzuhurW = (1f - abs(p - 1f)).coerceIn(0f, 1f)
        val asharW = (1f - abs(p - 2f)).coerceIn(0f, 1f)
        val maghribW = (1f - abs(p - 3f)).coerceIn(0f, 1f)
        val isyaW = (1f - abs(p - 4f)).coerceIn(0f, 1f)
        val nightWeight = (subuhW * 0.88f + maghribW * 0.65f + isyaW).coerceIn(0f, 1f)

        // 0. Smooth Continuous 3-Stop Vertical Sky Gradient
        drawRect(
            brush = Brush.verticalGradient(listOf(atmo.skyTop, atmo.skyMid, atmo.skyBot)),
            size = size
        )

        // 1. Distinct Horizon Atmospheric Glows (Subuh dawn peach-lavender, Ashar warm amber, Maghrib dramatic coral-gold)
        if (subuhW > 0.02f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFDE68A).copy(alpha = 0.24f * pulse * subuhW),
                        Color(0xFFC4B5FD).copy(alpha = 0.22f * subuhW),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.50f, h * 0.96f),
                    radius = w * 0.85f
                ),
                radius = w * 0.85f,
                center = Offset(w * 0.50f, h * 0.96f)
            )
        }
        if (asharW > 0.02f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFDE68A).copy(alpha = 0.26f * asharW),
                        Color(0xFFFB923C).copy(alpha = 0.14f * asharW),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.72f, h * 0.85f),
                    radius = w * 0.78f
                ),
                radius = w * 0.78f,
                center = Offset(w * 0.72f, h * 0.85f)
            )
        }
        if (maghribW > 0.02f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFDBA74).copy(alpha = 0.42f * pulse * maghribW),
                        Color(0xFFF472B6).copy(alpha = 0.26f * maghribW),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.58f, h * 0.92f),
                    radius = w * 0.82f
                ),
                radius = w * 0.82f,
                center = Offset(w * 0.58f, h * 0.92f)
            )
        }

        // 2. Diamond 4-Point Stars, Subtle Isya Constellations & Shooting Star
        if (nightWeight > 0.03f) {
            if (isyaW > 0.08f) {
                // Delicate constellation hairlines unique to Isya night sky
                val cPts = listOf(
                    Offset(w * 0.14f, h * 0.22f),
                    Offset(w * 0.28f, h * 0.15f),
                    Offset(w * 0.42f, h * 0.26f),
                    Offset(w * 0.76f, h * 0.18f),
                    Offset(w * 0.88f, h * 0.30f)
                )
                drawLine(Color.White.copy(alpha = 0.14f * isyaW), cPts[0], cPts[1], strokeWidth = 0.9.dp.toPx())
                drawLine(Color.White.copy(alpha = 0.14f * isyaW), cPts[1], cPts[2], strokeWidth = 0.9.dp.toPx())
                drawLine(Color.White.copy(alpha = 0.12f * isyaW), cPts[3], cPts[4], strokeWidth = 0.9.dp.toPx())
            }
            drawTwinklingStars(w, h, twinkle, count = 20, maxAlpha = 0.94f * nightWeight, starPath = reusableStarPath)
            if (subuhW > 0.08f) {
                // Bright Morning Star (Venus) shimmering at Subuh
                val venus = Offset(w * 0.22f, h * 0.32f)
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFFE0F2FE).copy(alpha = 0.42f * subuhW), Color.Transparent), venus, 16.dp.toPx()),
                    radius = 16.dp.toPx(),
                    center = venus
                )
                drawDiamondStar(venus, 5.5.dp.toPx(), Color.White.copy(alpha = 0.95f * subuhW), reusableStarPath)
                drawShootingStar(w, h, meteor, startXFrac = 0.84f, startYFrac = 0.14f, alphaScale = subuhW)
            }
            if (isyaW > 0.08f) {
                drawShootingStar(w, h, (meteor + 0.32f) % 1f, startXFrac = 0.26f, startYFrac = 0.20f, alphaScale = isyaW)
            }
        }

        // 3. Connected Celestial Arc Trajectory for ARTISTIC SUN (rises after Subuh, peaks Dzuhur, warms Ashar, sets Maghrib)
        val sunPresence = (1f - abs(p - 1.55f) / 1.50f).coerceIn(0f, 1f)
        if (sunPresence > 0.02f) {
            val sunNorm = ((p - 0.15f) / 2.85f).coerceIn(0f, 1f)
            val sunX = w * (0.16f + sunNorm * 0.68f)
            val sunArcLift = sin(sunNorm * PI).toFloat().coerceIn(0f, 1f)
            val sunY = h * (0.94f - sunArcLift * 0.44f)
            val sunCenter = Offset(sunX, sunY)

            val sunCoreColor = lerp(Color(0xFFFFFDF0), Color(0xFFFFE4A0), asharW)
            val sunLimbColor = lerp(Color(0xFFFDE047), Color(0xFFFB923C), (asharW * 0.7f + maghribW).coerceIn(0f, 1f))

            // Smooth atmospheric tapered crepuscular sunbeams (Dzuhur radiant rays + Ashar soft warm rays)
            val rayStrength = (dzuhurW * 0.95f + asharW * 0.55f).coerceIn(0f, 1f)
            if (rayStrength > 0.03f) {
                val rayCount = 8
                val baseAngle = drift * 180f
                val innerR = w * 0.075f
                val outerR = w * (0.34f + 0.03f * sin(twinkle))
                for (i in 0 until rayCount) {
                    val deg = baseAngle + i * (360f / rayCount)
                    val halfSpread = if (i % 2 == 0) 9.5 else 6.0
                    val radL = (deg - halfSpread) * (PI / 180.0)
                    val radR = (deg + halfSpread) * (PI / 180.0)
                    reusableRayPath.reset()
                    reusableRayPath.moveTo(
                        sunCenter.x + (cos(radL) * innerR).toFloat(),
                        sunCenter.y + (sin(radL) * innerR).toFloat()
                    )
                    reusableRayPath.lineTo(
                        sunCenter.x + (cos(radL) * outerR).toFloat(),
                        sunCenter.y + (sin(radL) * outerR).toFloat()
                    )
                    reusableRayPath.lineTo(
                        sunCenter.x + (cos(radR) * outerR).toFloat(),
                        sunCenter.y + (sin(radR) * outerR).toFloat()
                    )
                    reusableRayPath.lineTo(
                        sunCenter.x + (cos(radR) * innerR).toFloat(),
                        sunCenter.y + (sin(radR) * innerR).toFloat()
                    )
                    reusableRayPath.close()
                    drawPath(
                        path = reusableRayPath,
                        brush = Brush.radialGradient(
                            colors = listOf(
                                sunCoreColor.copy(alpha = 0.24f * rayStrength),
                                sunLimbColor.copy(alpha = 0.07f * rayStrength),
                                Color.Transparent
                            ),
                            center = sunCenter,
                            radius = outerR
                        )
                    )
                }
            }

            // Smooth multi-stop volumetric solar corona (no harsh concentric steps!)
            val coronaR = w * 0.34f * pulse
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to sunCoreColor.copy(alpha = 0.55f * sunPresence),
                        0.32f to sunLimbColor.copy(alpha = 0.28f * sunPresence),
                        0.65f to sunLimbColor.copy(alpha = 0.09f * sunPresence),
                        1.0f to Color.Transparent
                    ),
                    center = sunCenter,
                    radius = coronaR
                ),
                radius = coronaR,
                center = sunCenter
            )
            // Luminous Solar Disc with soft gradient core-to-limb
            val discR = w * 0.082f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = sunPresence), sunCoreColor.copy(alpha = sunPresence), sunLimbColor.copy(alpha = 0.92f * sunPresence)),
                    center = Offset(sunCenter.x - discR * 0.2f, sunCenter.y - discR * 0.2f),
                    radius = discR * 1.15f
                ),
                radius = discR,
                center = sunCenter
            )
        }

        // 4. Connected Celestial Arc Trajectory for TRUE CRESCENT MOON (zero flat-circle smudge!)
        if (nightWeight > 0.02f) {
            val moonX: Float
            val moonY: Float
            if (p < 1.5f) {
                val t = (p / 1.1f).coerceIn(0f, 1f)
                moonX = w * (0.54f + t * 0.28f)
                moonY = h * (0.52f + t * 0.40f)
            } else {
                val t = ((p - 2.35f) / 1.65f).coerceIn(0f, 1f)
                val riseLift = sin(t * (PI / 2.0)).toFloat().coerceIn(0f, 1f)
                moonX = w * (0.24f + t * 0.30f)
                moonY = h * (0.90f - riseLift * 0.38f)
            }
            val moonCenter = Offset(moonX, moonY)
            val moonColor = lerp(Color(0xFFE0E7FF), Color(0xFFFEF3C7), isyaW * 0.65f + maghribW * 0.35f)
            val moonR = w * 0.072f

            // Soft Volumetric Moonlight Halo
            val haloR = w * 0.30f * pulse
            drawCircle(
                brush = Brush.radialGradient(
                    colorStops = arrayOf(
                        0.0f to moonColor.copy(alpha = 0.34f * nightWeight),
                        0.42f to moonColor.copy(alpha = 0.12f * nightWeight),
                        1.0f to Color.Transparent
                    ),
                    center = moonCenter,
                    radius = haloR
                ),
                radius = haloR,
                center = moonCenter
            )
            // Subtle earthshine glow on the shadow side of the moon
            drawCircle(
                color = moonColor.copy(alpha = 0.07f * nightWeight),
                radius = moonR * 0.96f,
                center = moonCenter
            )
            // Fast 2-curve Bezier Crescent Moon (zero per-frame PathOperation.Difference overhead!)
            val innerBowlX = moonCenter.x + moonR * (0.42f - isyaW * 0.14f)
            reusableMoonCrescent.reset()
            reusableMoonCrescent.moveTo(moonCenter.x + moonR * 0.24f, moonCenter.y - moonR * 0.96f)
            reusableMoonCrescent.cubicTo(
                moonCenter.x + moonR * 1.18f, moonCenter.y - moonR * 0.52f,
                moonCenter.x + moonR * 1.12f, moonCenter.y + moonR * 0.72f,
                moonCenter.x + moonR * 0.14f, moonCenter.y + moonR * 0.98f
            )
            reusableMoonCrescent.cubicTo(
                innerBowlX, moonCenter.y + moonR * 0.44f,
                innerBowlX + moonR * 0.08f, moonCenter.y - moonR * 0.42f,
                moonCenter.x + moonR * 0.24f, moonCenter.y - moonR * 0.96f
            )
            reusableMoonCrescent.close()
            drawPath(
                path = reusableMoonCrescent,
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = nightWeight), moonColor.copy(alpha = 0.92f * nightWeight)),
                    start = Offset(moonCenter.x, moonCenter.y - moonR),
                    end = Offset(moonCenter.x, moonCenter.y + moonR)
                )
            )
            // Nearby tiny companion diamond sparkle next to the crescent tip
            drawDiamondStar(
                center = Offset(moonCenter.x - moonR * 1.18f, moonCenter.y - moonR * 0.55f),
                radius = 4.dp.toPx() * pulse,
                color = Color.White.copy(alpha = 0.85f * nightWeight),
                path = reusableStarPath
            )
        }

        // 5. Painterly Volumetric Clouds Tailored to EVERY Prayer Time (zero overlapping-circle slop!)
        if (subuhW > 0.03f) {
            drawPainterlyCloud(
                w = w, cy = h * 0.56f, phase = (drift + 0.12f) % 1f, scale = 1.05f,
                topColor = Color(0xFFE9D5FF).copy(alpha = 0.26f * subuhW),
                bottomColor = Color(0xFF6366F1).copy(alpha = 0.14f * subuhW),
                cloudPath = reusableCloudPath
            )
            drawPainterlyCloud(
                w = w, cy = h * 0.42f, phase = (drift + 0.62f) % 1f, scale = 0.78f,
                topColor = Color(0xFFFDE68A).copy(alpha = 0.20f * subuhW),
                bottomColor = Color(0xFF818CF8).copy(alpha = 0.12f * subuhW),
                cloudPath = reusableCloudPath
            )
        }
        if (dzuhurW > 0.03f) {
            drawPainterlyCloud(
                w = w, cy = h * 0.28f, phase = drift, scale = 1.12f,
                topColor = Color.White.copy(alpha = 0.72f * dzuhurW),
                bottomColor = Color(0xFFBAE6FD).copy(alpha = 0.42f * dzuhurW),
                cloudPath = reusableCloudPath
            )
            drawPainterlyCloud(
                w = w, cy = h * 0.48f, phase = (drift + 0.44f) % 1f, scale = 0.88f,
                topColor = Color.White.copy(alpha = 0.60f * dzuhurW),
                bottomColor = Color(0xFF93C5FD).copy(alpha = 0.34f * dzuhurW),
                cloudPath = reusableCloudPath
            )
            drawPainterlyCloud(
                w = w, cy = h * 0.20f, phase = (drift + 0.78f) % 1f, scale = 0.68f,
                topColor = Color.White.copy(alpha = 0.50f * dzuhurW),
                bottomColor = Color(0xFFE0F2FE).copy(alpha = 0.28f * dzuhurW),
                cloudPath = reusableCloudPath
            )
        }
        if (asharW > 0.03f) {
            drawPainterlyCloud(
                w = w, cy = h * 0.34f, phase = (drift + 0.22f) % 1f, scale = 1.08f,
                topColor = Color(0xFFFEF3C7).copy(alpha = 0.62f * asharW),
                bottomColor = Color(0xFFFB923C).copy(alpha = 0.30f * asharW),
                cloudPath = reusableCloudPath
            )
            drawPainterlyCloud(
                w = w, cy = h * 0.52f, phase = (drift + 0.68f) % 1f, scale = 0.82f,
                topColor = Color(0xFFFDE68A).copy(alpha = 0.50f * asharW),
                bottomColor = Color(0xFFC084FC).copy(alpha = 0.22f * asharW),
                cloudPath = reusableCloudPath
            )
        }
        if (maghribW > 0.03f) {
            drawPainterlyCloud(
                w = w, cy = h * 0.38f, phase = drift, scale = 1.10f,
                topColor = Color(0xFFFDBA74).copy(alpha = 0.48f * maghribW),
                bottomColor = Color(0xFF6B21A8).copy(alpha = 0.32f * maghribW),
                cloudPath = reusableCloudPath
            )
            drawPainterlyCloud(
                w = w, cy = h * 0.56f, phase = (drift + 0.52f) % 1f, scale = 0.84f,
                topColor = Color(0xFFF9A8D4).copy(alpha = 0.40f * maghribW),
                bottomColor = Color(0xFF4C1D95).copy(alpha = 0.28f * maghribW),
                cloudPath = reusableCloudPath
            )
        }
        if (isyaW > 0.03f) {
            drawPainterlyCloud(
                w = w, cy = h * 0.54f, phase = (drift + 0.30f) % 1f, scale = 1.02f,
                topColor = Color(0xFF94A3B8).copy(alpha = 0.16f * isyaW),
                bottomColor = Color(0xFF1E1B4B).copy(alpha = 0.22f * isyaW),
                cloudPath = reusableCloudPath
            )
            drawPainterlyCloud(
                w = w, cy = h * 0.36f, phase = (drift + 0.78f) % 1f, scale = 0.74f,
                topColor = Color(0xFFC7D2FE).copy(alpha = 0.14f * isyaW),
                bottomColor = Color(0xFF0F172A).copy(alpha = 0.18f * isyaW),
                cloudPath = reusableCloudPath
            )
        }

        // 6. Ashar Golden Sun-Motes & Gliding Birds (smoothly fades in/out)
        if (asharW > 0.03f) {
            for (i in 0 until 12) {
                val progress = (drift * 1.45f + i * 0.12f) % 1f
                val mx = w * (0.08f + (i * 0.082f) % 0.84f) + sin(twinkle + i).toFloat() * 14f
                val my = h * 0.90f - progress * (h * 0.62f)
                val alpha = sin(progress * PI).toFloat().coerceIn(0f, 1f) * 0.68f * asharW
                drawCircle(Color(0xFFFFF5BA).copy(alpha = alpha), (2.2f + (i % 3)).dp.toPx(), Offset(mx, my))
            }
            for (b in 0 until 4) {
                val bx = ((drift + b * 0.09f) % 1.24f - 0.12f) * w
                val by = h * (0.36f + b * 0.055f) + sin(twinkle * 2f + b).toFloat() * 6.dp.toPx()
                val flap = sin(twinkle * 3.2f + b * 1.4f).toFloat() * 4.5.dp.toPx()
                reusableBirdPath.reset()
                reusableBirdPath.moveTo(bx - 11.dp.toPx(), by + flap)
                reusableBirdPath.quadraticTo(bx - 5.dp.toPx(), by - 5.dp.toPx(), bx, by)
                reusableBirdPath.quadraticTo(bx + 5.dp.toPx(), by - 5.dp.toPx(), bx + 11.dp.toPx(), by + flap)
                drawPath(
                    reusableBirdPath,
                    Color(0xFF693B42).copy(alpha = 0.64f * asharW),
                    style = Stroke(1.8.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        // 7. Distant Layered Mosque Silhouette & Rolling Hills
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
        drawPath(reusableFarPath, color = atmo.farDomeColor.copy(alpha = 0.52f))

        // 8. Majestic Foreground Mosque Skyline
        val courtyardTop = base - h * 0.09f
        reusableNearPath.reset()
        reusableNearPath.moveTo(0f, base)
        reusableNearPath.lineTo(0f, courtyardTop)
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
        reusableNearPath.lineTo(w * 0.34f, courtyardTop - h * 0.02f)
        reusableNearPath.quadraticTo(w * 0.42f, base - h * 0.23f, w * 0.50f, courtyardTop - h * 0.02f)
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
        drawPath(reusableNearPath, color = atmo.nearDomeColor)

        // Spire finials
        drawLine(atmo.nearDomeColor, Offset(w * 0.77f, base - h * 0.375f), Offset(w * 0.77f, base - h * 0.45f), strokeWidth = 2.6.dp.toPx(), cap = StrokeCap.Round)
        drawCircle(atmo.nearDomeColor, 3.8.dp.toPx(), Offset(w * 0.77f, base - h * 0.425f))
        drawLine(atmo.nearDomeColor, Offset(w * 0.17f, base - h * 0.375f), Offset(w * 0.17f, base - h * 0.425f), strokeWidth = 2.dp.toPx(), cap = StrokeCap.Round)

        // Smoothly glowing mosque windows (daylight glass -> warm golden lanterns at night)
        val nightGlow = 0.58f + 0.36f * sin(twinkle)
        val windowAlpha = 0.32f + (nightGlow - 0.32f) * nightWeight
        val windowColor = lerp(Color.White.copy(alpha = 0.65f), Color(0xFFFEF08A), nightWeight)
        val wx1 = w * 0.17f; val wy1 = base - h * 0.21f
        val wx2 = w * 0.42f; val wy2 = base - h * 0.11f
        val wx3 = w * 0.71f; val wy3 = base - h * 0.14f
        val wx4 = w * 0.77f; val wy4 = base - h * 0.15f
        val wx5 = w * 0.83f; val wy5 = base - h * 0.14f
        drawMosqueWindow(wx1, wy1, windowColor, windowAlpha, nightWeight)
        drawMosqueWindow(wx2, wy2, windowColor, windowAlpha, nightWeight)
        drawMosqueWindow(wx3, wy3, windowColor, windowAlpha, nightWeight)
        drawMosqueWindow(wx4, wy4, windowColor, windowAlpha, nightWeight)
        drawMosqueWindow(wx5, wy5, windowColor, windowAlpha, nightWeight)
    }
}

private fun DrawScope.drawMosqueWindow(
    x: Float,
    y: Float,
    color: Color,
    alpha: Float,
    nightWeight: Float
) {
    if (nightWeight > 0.05f) {
        drawCircle(Color(0xFFFDE68A).copy(alpha = 0.22f * alpha * nightWeight), 11.dp.toPx(), Offset(x, y))
    }
    drawRoundRect(
        color = color.copy(alpha = alpha),
        topLeft = Offset(x - 3.5.dp.toPx(), y - 6.dp.toPx()),
        size = Size(7.dp.toPx(), 12.dp.toPx()),
        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
    )
}

private fun DrawScope.drawDiamondStar(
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

private fun DrawScope.drawTwinklingStars(
    w: Float,
    h: Float,
    twinklePhase: Float,
    count: Int,
    maxAlpha: Float,
    starPath: Path
) {
    val n = count.coerceAtMost(STAR_COORDS.size)
    for (i in 0 until n) {
        val (fx, fy) = STAR_COORDS[i]
        val wave = 0.35f + 0.65f * ((sin(twinklePhase + i * 0.95f) + 1f) * 0.5f)
        val center = Offset(w * fx, h * fy)
        if (i % 4 == 0) {
            val r = 4.2.dp.toPx() * (0.82f + 0.28f * wave)
            drawDiamondStar(center, r, Color.White.copy(alpha = maxAlpha * wave), starPath)
        } else {
            val r = if (i % 3 == 0) 2.0.dp.toPx() else 1.3.dp.toPx()
            drawCircle(
                color = Color.White.copy(alpha = maxAlpha * wave),
                radius = r * (0.85f + 0.22f * wave),
                center = center
            )
        }
    }
}

private fun DrawScope.drawShootingStar(
    w: Float,
    h: Float,
    phase: Float,
    startXFrac: Float,
    startYFrac: Float,
    alphaScale: Float = 1f
) {
    if (phase > 0.24f || alphaScale <= 0.02f) return
    val t = phase / 0.24f
    val alpha = sin(t * PI).toFloat().coerceIn(0f, 1f) * alphaScale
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

/**
 * Single unified flat-bottom painterly cumulus cloud silhouette with vertical lighting gradient
 * (zero overlapping-circle alpha seams, 0-alloc per frame!).
 */
private fun DrawScope.drawPainterlyCloud(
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
    // Start at bottom-left rounded base
    cloudPath.moveTo(cx - unit * 1.65f, baseY)
    // Left gentle billow
    cloudPath.cubicTo(
        cx - unit * 1.92f, baseY,
        cx - unit * 1.90f, cy - unit * 0.10f,
        cx - unit * 1.32f, cy - unit * 0.16f
    )
    // Mid-left tall billow
    cloudPath.cubicTo(
        cx - unit * 1.24f, cy - unit * 0.68f,
        cx - unit * 0.56f, cy - unit * 0.86f,
        cx - unit * 0.14f, cy - unit * 0.56f
    )
    // Center-right peak crown
    cloudPath.cubicTo(
        cx + unit * 0.18f, cy - unit * 0.94f,
        cx + unit * 0.96f, cy - unit * 0.78f,
        cx + unit * 1.06f, cy - unit * 0.22f
    )
    // Right trailing billow down to flat soft base
    cloudPath.cubicTo(
        cx + unit * 1.62f, cy - unit * 0.20f,
        cx + unit * 1.84f, baseY,
        cx + unit * 1.50f, baseY
    )
    cloudPath.close()

    drawPath(
        path = cloudPath,
        brush = Brush.verticalGradient(
            colors = listOf(topColor, bottomColor),
            startY = topY,
            endY = baseY
        )
    )
}
