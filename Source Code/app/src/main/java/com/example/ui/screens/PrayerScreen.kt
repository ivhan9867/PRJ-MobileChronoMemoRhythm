package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CMRDefaults
import com.example.model.CMRState
import com.example.ui.components.cmrActivePillContainerColor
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

private data class PrayerAtmosphere(
    val skyColors: List<Color>,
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
    var showCityPicker by remember { mutableStateOf(false) }

    // Live 1-second countdown ticker (HH:MM:SS like reference!)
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
                    "Izin lokasi tidak aktif. Kamu tetap bisa memilih kota secara manual.",
                    "Location permission not granted. You can still pick your city manually."
                )
            )
            showCityPicker = true
        }
    }

    // Automatically refresh GPS location if permission is already granted and auto-location is enabled
    LaunchedEffect(state.prayerAutoLocation) {
        if (state.prayerAutoLocation && LocationHelper.hasLocationPermission(context)) {
            viewModel.detectAndApplyUserLocation(silent = true)
        }
    }

    val nowDate = remember(nowMillis) { Date(nowMillis) }
    val todayKey = remember(nowMillis / 60_000L) { CMRDefaults.toDateKey(nowDate) }
    val schedule = remember(state.prayerCity, state.prayerLatitude, state.prayerLongitude, state.prayerUtcOffset, state.timezone, todayKey) {
        PrayerTimesCalculator.calculateForState(state, nowDate)
    }
    val nextPrayer = remember(schedule, nowMillis / 10_000L) {
        PrayerTimesCalculator.getNextPrayer(schedule, nowDate)
    }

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

    // Dynamic atmospheric sky palette matching the reference's 5 time-of-day moods
    val atmosphere = remember(nextPrayer.name) {
        when (nextPrayer.name) {
            "Subuh" -> PrayerAtmosphere(
                skyColors = listOf(Color(0xFF151238), Color(0xFF28235D), Color(0xFF3F387E)),
                farDomeColor = Color(0xFF211C4C),
                nearDomeColor = Color(0xFF0E0B24),
                panelColor = Color(0xFF12102B),
                showMoon = true,
                celestialColor = Color(0xFFE9E6FF)
            )
            "Dzuhur" -> PrayerAtmosphere(
                skyColors = listOf(Color(0xFF27A7DF), Color(0xFF66CCF2), Color(0xFFBBEAFB)),
                farDomeColor = Color(0xFF4CA5C9),
                nearDomeColor = Color(0xFF4F667C),
                panelColor = Color(0xFF435D73),
                showMoon = false,
                celestialColor = Color(0xFFFFF4B8)
            )
            "Ashar" -> PrayerAtmosphere(
                skyColors = listOf(Color(0xFFF45C3E), Color(0xFFFA8E68), Color(0xFFFCD8B0)),
                farDomeColor = Color(0xFFD17A6A),
                nearDomeColor = Color(0xFF7B4947),
                panelColor = Color(0xFF6A3D3E),
                showMoon = false,
                celestialColor = Color(0xFFFFF2C2)
            )
            "Maghrib" -> PrayerAtmosphere(
                skyColors = listOf(Color(0xFF6A4AB8), Color(0xFF9477CF), Color(0xFFD6C9EE)),
                farDomeColor = Color(0xFF7D67AC),
                nearDomeColor = Color(0xFF4B4774),
                panelColor = Color(0xFF413D69),
                showMoon = true,
                celestialColor = Color(0xFFF5F3FF)
            )
            else -> PrayerAtmosphere(
                skyColors = listOf(Color(0xFF5D1D66), Color(0xFF932D7E), Color(0xFF3E1959)),
                farDomeColor = Color(0xFF682369),
                nearDomeColor = Color(0xFF270F38),
                panelColor = Color(0xFF220D32),
                showMoon = true,
                celestialColor = Color(0xFFFCE7F3)
            )
        }
    }

    if (showCityPicker) {
        AlertDialog(
            onDismissRequest = { showCityPicker = false },
            shape = RoundedCornerShape(26.dp),
            title = { Text(tr("Lokasi Jadwal Ibadah", "Prayer Location"), fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = {
                            showCityPicker = false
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
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cmrActivePillContainerColor(),
                            contentColor = Color.White
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(tr("Deteksi Lokasi Otomatis (GPS)", "Auto-Detect My Location"), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }

                    Text(
                        text = tr("Atau pilih kota manual:", "Or select a city manually:"),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PrayerTimesCalculator.PRESET_CITIES.forEach { city ->
                            val selected = schedule.cityName.equals(city.name, ignoreCase = true)
                            Surface(
                                onClick = {
                                    viewModel.setPrayerCity(city.name)
                                    showCityPicker = false
                                },
                                shape = CircleShape,
                                color = if (selected) cmrActivePillContainerColor() else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = city.name,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCityPicker = false }) {
                    Text(tr("Tutup", "Close"), fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(atmosphere.skyColors))
            .testTag("prayer_screen")
    ) {
        // Atmospheric Sky, Glowing Moon/Sun Halo, Twinkling Stars & Layered Mosque Silhouette Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val horizonY = h * 0.49f

            // Stars for night / dusk skies
            if (atmosphere.showMoon) {
                val starPoints = listOf(
                    Offset(w * 0.14f, h * 0.24f),
                    Offset(w * 0.26f, h * 0.19f),
                    Offset(w * 0.72f, h * 0.22f),
                    Offset(w * 0.85f, h * 0.27f),
                    Offset(w * 0.34f, h * 0.29f),
                    Offset(w * 0.64f, h * 0.17f)
                )
                starPoints.forEachIndexed { i, pt ->
                    drawCircle(
                        color = Color.White.copy(alpha = if (i % 2 == 0) 0.75f else 0.45f),
                        radius = if (i % 2 == 0) 3.5f else 2.2f,
                        center = pt
                    )
                }
            }

            // Concentric Glowing Celestial Halo (exact visual signature of reference!)
            val celestialCenter = Offset(w * 0.48f, horizonY - h * 0.11f)
            listOf(w * 0.30f to 0.08f, w * 0.22f to 0.14f, w * 0.15f to 0.22f).forEach { (r, alpha) ->
                drawCircle(
                    color = atmosphere.celestialColor.copy(alpha = alpha),
                    radius = r,
                    center = celestialCenter
                )
            }
            if (atmosphere.showMoon) {
                // Crescent Moon
                drawCircle(
                    color = atmosphere.celestialColor,
                    radius = w * 0.075f,
                    center = celestialCenter
                )
                drawCircle(
                    color = atmosphere.skyColors[1],
                    radius = w * 0.068f,
                    center = Offset(celestialCenter.x - w * 0.028f, celestialCenter.y - w * 0.018f)
                )
            } else {
                // Luminous Sun Orb
                drawCircle(
                    color = atmosphere.celestialColor,
                    radius = w * 0.095f,
                    center = celestialCenter
                )
            }

            // Far distant mosque silhouettes (soft atmospheric depth)
            val farDomePath = Path().apply {
                moveTo(0f, horizonY)
                lineTo(0f, horizonY - 40f)
                // Left distant dome
                quadraticTo(w * 0.16f, horizonY - 125f, w * 0.32f, horizonY - 40f)
                // Center spire
                lineTo(w * 0.56f, horizonY - 40f)
                quadraticTo(w * 0.68f, horizonY - 110f, w * 0.80f, horizonY - 40f)
                lineTo(w, horizonY - 40f)
                lineTo(w, horizonY + 40f)
                lineTo(0f, horizonY + 40f)
                close()
            }
            drawPath(farDomePath, color = atmosphere.farDomeColor.copy(alpha = 0.55f))

            // Foreground Mosque Dome + Minarets Silhouette
            val nearMosquePath = Path().apply {
                moveTo(0f, h)
                lineTo(0f, horizonY - 12f)
                // Left minaret
                lineTo(w * 0.20f, horizonY - 12f)
                lineTo(w * 0.20f, horizonY - 98f)
                lineTo(w * 0.23f, horizonY - 126f)
                lineTo(w * 0.26f, horizonY - 98f)
                lineTo(w * 0.26f, horizonY - 18f)
                // Small mid dome
                lineTo(w * 0.38f, horizonY - 18f)
                quadraticTo(w * 0.44f, horizonY - 68f, w * 0.50f, horizonY - 18f)
                // Grand right main dome
                lineTo(w * 0.62f, horizonY - 22f)
                quadraticTo(w * 0.62f, horizonY - 102f, w * 0.80f, horizonY - 134f)
                quadraticTo(w * 0.98f, horizonY - 102f, w * 0.98f, horizonY - 22f)
                lineTo(w, horizonY - 22f)
                lineTo(w, h)
                close()
            }
            drawPath(nearMosquePath, color = atmosphere.nearDomeColor)

            // Grand Dome Finial Spire
            drawLine(
                color = atmosphere.nearDomeColor,
                start = Offset(w * 0.80f, horizonY - 132f),
                end = Offset(w * 0.80f, horizonY - 166f),
                strokeWidth = 5f
            )
            drawCircle(
                color = atmosphere.nearDomeColor,
                radius = 7f,
                center = Offset(w * 0.80f, horizonY - 154f)
            )
        }

        // Foreground Content
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Controls (Back X | Label | Location GPS Button)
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
                    text = tr("Waktu sholat berikutnya", "Next prayer time"),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.92f)
                )

                Surface(
                    onClick = { showCityPicker = true },
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.20f),
                    modifier = Modifier
                        .size(38.dp)
                        .testTag("prayer_location_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = tr("Lokasi", "Location"),
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            // City Name + Live HH:MM:SS Countdown
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Surface(
                    onClick = { showCityPicker = true },
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.16f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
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
                            text = "${schedule.cityName} · ${schedule.timezoneLabel}",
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
                    color = Color.White.copy(alpha = 0.88f)
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // Horizon Date Label
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = tr("Hari Ini", "Today"),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Text(
                    text = CMRLang.formatDateKey(todayKey, lang),
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.72f)
                )
            }

            // Frosted Atmospheric 5-Prayer List Panel
            Surface(
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                color = atmosphere.panelColor.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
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
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isNext) Color.White.copy(alpha = 0.16f) else Color.Transparent,
                            border = if (isNext) BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)) else null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = CMRLang.prayerName(slot.name, lang),
                                    fontSize = 15.sp,
                                    fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isNext) Color.White else Color.White.copy(alpha = 0.68f)
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = slot.timeHHmm,
                                        fontSize = 15.sp,
                                        fontWeight = if (isNext) FontWeight.ExtraBold else FontWeight.SemiBold,
                                        color = if (isNext) Color.White else Color.White.copy(alpha = 0.78f),
                                        style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum")
                                    )
                                    Icon(
                                        imageVector = if (isNext) Icons.Default.NotificationsActive else Icons.Default.NotificationsNone,
                                        contentDescription = null,
                                        tint = if (isNext) CMRLimeMint else Color.White.copy(alpha = 0.45f),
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
                            onClick = {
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
                            },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Icon(Icons.Default.MyLocation, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Lokasi Saya", "My Location"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
