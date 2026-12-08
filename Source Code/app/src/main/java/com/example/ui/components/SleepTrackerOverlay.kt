package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CMRDefaults
import com.example.ui.i18n.tr
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

/**
 * Ultra-dim OLED-friendly Night Sleep Tracker Overlay where Capi watches gently over the user's sleep.
 * Features an adjustable dimness veil, live elapsed sleep timer, twinkling stars, and wake-up confirmation.
 */
@Composable
fun SleepTrackerOverlay(
    startMillis: Long,
    targetWakeTime: String,
    onStopAndSave: (hours: Float) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    var elapsedSeconds by remember(startMillis) { mutableIntStateOf(0) }
    var nowClockText by remember { mutableStateOf("") }
    var dimLevel by remember { mutableFloatStateOf(0.58f) } // Super dim by default for comfy night viewing
    var showWakeConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(startMillis) {
        val fmt = SimpleDateFormat("HH:mm", Locale.US)
        while (true) {
            val now = System.currentTimeMillis()
            elapsedSeconds = ((now - startMillis).coerceAtLeast(0L) / 1000L).toInt()
            nowClockText = fmt.format(Date(now))
            delay(1000L)
        }
    }

    val inf = rememberInfiniteTransition(label = "sleep_tracker_night")
    val starPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "night_stars"
    )
    val zzzLift by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "zzz_lift"
    )

    val elapsedHours = (elapsedSeconds / 3600f).let { h ->
        if (h < 0.5f) 0.5f else (kotlin.math.round(h * 10f) / 10f)
    }

    if (showWakeConfirm) {
        var adjustHours by remember { mutableFloatStateOf(elapsedHours) }
        AlertDialog(
            onDismissRequest = { showWakeConfirm = false },
            shape = RoundedCornerShape(26.dp),
            title = { Text(tr("Selamat Bangun!", "Good Morning!"), fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = tr(
                            "Capi mencatat kamu tidur selama ${CMRDefaults.formatSecondsToTime(elapsedSeconds)}. Apakah durasi jam di bawah sudah sesuai?",
                            "Capi tracked ${CMRDefaults.formatSecondsToTime(elapsedSeconds)} of sleep. Does the hour total below look right?"
                        ),
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = cmrTintedCardColor(CMRCardTone.LAVENDER),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1f %s", adjustHours, tr("jam", "hours")),
                                fontSize = 26.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = cmrPrimaryAccent()
                            )
                            Slider(
                                value = adjustHours,
                                onValueChange = { adjustHours = (kotlin.math.round(it * 2f) / 2f).coerceIn(0.5f, 14f) },
                                valueRange = 0.5f..14f
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showWakeConfirm = false
                        onStopAndSave(adjustHours)
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = cmrActivePillContainerColor(), contentColor = Color.White)
                ) {
                    Text(tr("Ya, Sudah Sesuai", "Yes, Save Sleep"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showWakeConfirm = false
                        onCancel()
                    }
                ) {
                    Text(tr("Buang Sesi", "Discard"), color = cmrDangerAccent())
                }
            }
        )
    }

    val starCoords = remember {
        listOf(
            Triple(0.14f, 0.14f, 2.0f),
            Triple(0.82f, 0.16f, 2.4f),
            Triple(0.28f, 0.24f, 1.6f),
            Triple(0.72f, 0.26f, 1.9f),
            Triple(0.12f, 0.44f, 1.5f),
            Triple(0.88f, 0.40f, 1.8f),
            Triple(0.22f, 0.60f, 1.5f),
            Triple(0.80f, 0.58f, 1.7f)
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF04060F))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                // Gentle tap lightly brightens dim veil for easy reading, tap again dims back
                dimLevel = if (dimLevel > 0.35f) 0.15f else 0.58f
            }
            .testTag("sleep_tracker_overlay")
    ) {
        // Ultra-calm dim night sky & twinkling stars
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF312E81).copy(alpha = 0.28f), Color.Transparent),
                    center = Offset(w * 0.5f, h * 0.36f),
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(w * 0.5f, h * 0.36f)
            )
            // Soft crescent moon above Capi
            val moonC = Offset(w * 0.74f, h * 0.22f)
            drawCircle(Color(0xFFFDE68A).copy(alpha = 0.14f), 34.dp.toPx(), moonC)
            drawCircle(Color(0xFFFEF3C7).copy(alpha = 0.78f), 16.dp.toPx(), moonC)
            drawCircle(Color(0xFF060918), 14.dp.toPx(), Offset(moonC.x - 6.dp.toPx(), moonC.y - 3.dp.toPx()))

            starCoords.forEachIndexed { idx, (sx, sy, sr) ->
                val tw = 0.25f + 0.75f * ((sin(starPhase + idx * 1.1f) + 1f) / 2f)
                drawCircle(
                    color = Color(0xFFE0E7FF).copy(alpha = tw * 0.55f),
                    radius = sr.dp.toPx(),
                    center = Offset(w * sx, h * sy)
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Quiet Status Pill + Current Real Clock
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.NightsStay, contentDescription = null, tint = Color(0xFFA5B4FC), modifier = Modifier.size(15.dp))
                        Text(
                            text = tr("MODE TIDUR · CAPI MENJAGA", "SLEEP TRACKER · CAPI GUARDING"),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = Color(0xFFC7D2FE)
                        )
                    }
                }
                Text(
                    text = nowClockText,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.65f),
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum")
                )
            }

            // Centerpiece: Guarding Capi under moon glow + floating Zzz + Live Sleep Elapsed Timer
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier.size(210.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(182.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(Color(0xFF4F46E5).copy(alpha = 0.24f), Color.Transparent)
                                )
                            )
                    )
                    CapybaraMascot(
                        mood = CapybaraMood.CHILL_FLOAT,
                        size = 148.dp,
                        animated = true
                    )
                    // Floating quiet Zzz particles
                    Text(
                        text = "z z Z",
                        color = Color(0xFFA5B4FC).copy(alpha = (1f - zzzLift) * 0.85f),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 18.dp, end = 22.dp)
                            .graphicsLayer {
                                translationY = -zzzLift * 26f
                            }
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = CMRDefaults.formatSecondsToTime(elapsedSeconds),
                        fontSize = 48.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color(0xFFE0E7FF),
                        style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum")
                    )
                    Text(
                        text = tr(
                            "Capi mengawasi tidurmu · Target bangun $targetWakeTime",
                            "Capi is watching over your rest · Wake target $targetWakeTime"
                        ),
                        fontSize = 12.sp,
                        color = Color.White.copy(alpha = 0.58f),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Bottom Dimness Control + Wake Up CTA
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Night Dimness Slider
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.BrightnessLow, contentDescription = null, tint = Color.White.copy(alpha = 0.55f), modifier = Modifier.size(18.dp))
                    Slider(
                        value = dimLevel,
                        onValueChange = { dimLevel = it },
                        valueRange = 0f..0.82f,
                        modifier = Modifier.weight(1f),
                        colors = SliderDefaults.colors(
                            thumbColor = Color(0xFF818CF8),
                            activeTrackColor = Color(0xFF6366F1),
                            inactiveTrackColor = Color.White.copy(alpha = 0.14f)
                        )
                    )
                    Text(
                        text = tr("Redup", "Dim"),
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.55f)
                    )
                }

                Button(
                    onClick = { showWakeConfirm = true },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF312E81),
                        contentColor = Color(0xFFE0E7FF)
                    ),
                    border = BorderStroke(1.dp, Color(0xFF818CF8).copy(alpha = 0.45f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("sleep_tracker_wake_button")
                ) {
                    Icon(Icons.Default.WbSunny, contentDescription = null, tint = Color(0xFFFDE68A), modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(tr("Bangun & Simpan Tidur", "Wake Up & Save Sleep"), fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                }
            }
        }

        // Adjustable Ultra-Dim OLED Night Veil (lets user sleep with super-dim screen!)
        if (dimLevel > 0.02f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = dimLevel))
            )
        }
    }
}
