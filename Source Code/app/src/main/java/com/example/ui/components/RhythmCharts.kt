package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*
import com.example.util.DailyRhythmSnapshot
import java.util.Locale
import kotlin.math.max

@Composable
fun RhythmRingGauge(
    score: Int,
    modifier: Modifier = Modifier,
    size: Dp = 82.dp,
    strokeWidth: Dp = 7.dp,
    onDarkSurface: Boolean = true
) {
    val clamped = score.coerceIn(0, 100)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped / 100f,
        animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing),
        label = "rhythm_ring_progress"
    )

    val arcColor = when {
        clamped >= 76 -> if (onDarkSurface) Color(0xFF34D399) else CMRMint
        clamped >= 55 -> if (onDarkSurface) Color(0xFFFBBF24) else CMRAmber
        else -> if (onDarkSurface) Color(0xFFFB7185) else CMRDanger
    }
    val trackColor = if (onDarkSurface) {
        Color.White.copy(alpha = 0.16f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val valueColor = if (onDarkSurface) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (onDarkSurface) Color.White.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)

            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            if (animatedProgress > 0.005f) {
                drawArc(
                    color = arcColor,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$clamped",
                color = valueColor,
                fontSize = 21.sp,
                fontWeight = FontWeight.ExtraBold,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum")
            )
            Text(
                text = "SKOR",
                color = subColor,
                fontSize = 8.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }
    }
}

@Composable
fun EnergyCheckInBar(
    selectedMood: String,
    currentFocusMinutes: Int,
    onSelectMood: (String) -> Unit,
    onApplyLightPreset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val options: List<Triple<String, String, ImageVector>> = listOf(
        Triple("Segar", "Segar", Icons.Outlined.WbSunny),
        Triple("Stabil", "Stabil", Icons.Outlined.Spa),
        Triple("Lelah", "Lelah", Icons.Outlined.Bedtime)
    )

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("energy_checkin_bar")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Kondisi energi hari ini",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "Konteks adaptif",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                options.forEach { (key, label, icon) ->
                    val isSelected = selectedMood == key
                    Surface(
                        onClick = { onSelectMood(key) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        },
                        border = BorderStroke(
                            width = if (isSelected) 1.2.dp else 0.8.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                            } else {
                                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                            }
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mood_option_${key.lowercase(Locale.US)}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = label,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = selectedMood == "Lelah" && currentFocusMinutes > 15) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.10f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Saran saat lelah: sesi ringan 15m fokus / 5m jeda.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = onApplyLightPreset,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("apply_light_pomodoro_button")
                        ) {
                            Text("Terapkan", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WeeklyRhythmChartCard(
    snapshot: DailyRhythmSnapshot,
    dailyGoalMinutes: Int,
    compact: Boolean,
    onCardClick: (() -> Unit)? = null,
    onShareDigest: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val barColor = MaterialTheme.colorScheme.primary
    val mutedBarColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.34f)
    val baselineColor = MaterialTheme.colorScheme.outlineVariant
    val sleepLineColor = if (MaterialTheme.colorScheme.background.red < 0.2f) DarkAmber else CMRAmber
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    val safeGoal = dailyGoalMinutes.coerceAtLeast(15)
    val maxFocusValue = max(
        safeGoal,
        snapshot.weeklyPoints.maxOfOrNull { it.focusMinutes } ?: 0
    ).coerceAtLeast(30)

    val clickableModifier = if (onCardClick != null) {
        Modifier.clickable(onClick = onCardClick)
    } else {
        Modifier
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .then(clickableModifier)
            .testTag(if (compact) "weekly_rhythm_compact_card" else "weekly_rhythm_detail_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = if (compact) "Tren Ritme 7 Hari" else "Analisis Ritme Pekan Ini",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${snapshot.weeklyFocusMinutes} mnt fokus" +
                            (snapshot.averageSleepQuality?.let {
                                String.format(Locale.US, " · Tidur %.1f/5", it)
                            } ?: " · Target ${safeGoal}m/hari"),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum")
                    )
                }

                if (compact && onCardClick != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Detail",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Lihat detail ritme",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (snapshot.focusStreakDays > 0) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = CMRMint.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "Streak ${snapshot.focusStreakDays}h",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CMRMint,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (onShareDigest != null) {
                            IconButton(
                                onClick = onShareDigest,
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("share_rhythm_digest_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = "Bagikan ringkasan ritme",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Legend
            Row(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ChartLegendItem(color = barColor, label = "Fokus (menit)")
                ChartLegendItem(color = sleepLineColor, label = "Kualitas tidur (1–5)")
            }

            // Custom Canvas Chart
            val chartHeight = if (compact) 96.dp else 132.dp
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(chartHeight)
            ) {
                val points = snapshot.weeklyPoints
                if (points.isEmpty()) return@Canvas

                val topPad = 8.dp.toPx()
                val bottomPad = 6.dp.toPx()
                val usableHeight = (size.height - topPad - bottomPad).coerceAtLeast(24f)
                val baseY = size.height - bottomPad
                val slotWidth = size.width / points.size
                val barWidth = (slotWidth * 0.42f).coerceIn(10.dp.toPx(), 24.dp.toPx())

                // Subtle horizontal baseline + dashed goal line
                drawLine(
                    color = gridColor,
                    start = Offset(0f, baseY),
                    end = Offset(size.width, baseY),
                    strokeWidth = 1.dp.toPx()
                )

                val goalFraction = (safeGoal.toFloat() / maxFocusValue.toFloat()).coerceIn(0.15f, 1f)
                val goalY = baseY - (usableHeight * goalFraction)
                drawLine(
                    color = barColor.copy(alpha = 0.25f),
                    start = Offset(0f, goalY),
                    end = Offset(size.width, goalY),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )

                val sleepOffsets = mutableListOf<Offset>()

                points.forEachIndexed { idx, pt ->
                    val centerX = slotWidth * idx + slotWidth / 2f
                    val focusFraction = (pt.focusMinutes.toFloat() / maxFocusValue.toFloat()).coerceIn(0f, 1f)
                    val barHeight = if (pt.focusMinutes > 0) {
                        (usableHeight * focusFraction).coerceAtLeast(6.dp.toPx())
                    } else {
                        4.dp.toPx()
                    }
                    val fill = when {
                        pt.focusMinutes == 0 -> baselineColor.copy(alpha = 0.65f)
                        pt.isToday -> barColor
                        else -> mutedBarColor
                    }

                    drawRoundRect(
                        color = fill,
                        topLeft = Offset(centerX - barWidth / 2f, baseY - barHeight),
                        size = Size(barWidth, barHeight),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                    )

                    if (pt.sleepQuality != null) {
                        val qFraction = (pt.sleepQuality.coerceIn(1, 5) / 5f)
                        val qY = baseY - (usableHeight * qFraction)
                        sleepOffsets.add(Offset(centerX, qY))
                    }
                }

                // Draw connected sleep quality trend line
                if (sleepOffsets.size >= 2) {
                    val path = Path().apply {
                        moveTo(sleepOffsets.first().x, sleepOffsets.first().y)
                        for (i in 1 until sleepOffsets.size) {
                            lineTo(sleepOffsets[i].x, sleepOffsets[i].y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = sleepLineColor.copy(alpha = 0.85f),
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Draw sleep nodes
                sleepOffsets.forEach { pt ->
                    drawCircle(
                        color = sleepLineColor,
                        radius = 3.5.dp.toPx(),
                        center = pt
                    )
                }
            }

            // Day labels
            Row(modifier = Modifier.fillMaxWidth()) {
                snapshot.weeklyPoints.forEach { pt ->
                    Text(
                        text = pt.dayShort,
                        fontSize = 10.sp,
                        fontWeight = if (pt.isToday) FontWeight.Bold else FontWeight.Medium,
                        color = if (pt.isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Empty gentle caption when no weekly data yet
            if (snapshot.weeklyFocusMinutes == 0 && snapshot.averageSleepQuality == null) {
                Text(
                    text = "Grafik akan terisi otomatis saat kamu menyelesaikan sesi fokus atau mencatat kualitas tidur.",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 15.sp
                )
            }

            // Detailed 4-pillar score breakdown in Focus tab
            if (!compact) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Text(
                    text = "Komponen Skor Ritme (${snapshot.overallScore}/100 · ${snapshot.statusLabel})",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RhythmSubScoreRow("Keteraturan Tidur", snapshot.sleepScore, MaterialTheme.colorScheme.primary)
                    RhythmSubScoreRow("Fokus Harian", snapshot.focusScore, CMRMint)
                    RhythmSubScoreRow("Kendali Tugas", snapshot.taskScore, MaterialTheme.colorScheme.secondary)
                    RhythmSubScoreRow("Keseimbangan Jadwal", snapshot.scheduleScore, sleepLineColor)
                }
            }
        }
    }
}

@Composable
private fun ChartLegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun RhythmSubScoreRow(
    label: String,
    score: Int,
    color: Color
) {
    val clamped = score.coerceIn(0, 100)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                text = "$clamped%",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum")
            )
        }
        LinearProgressIndicator(
            progress = { clamped / 100f },
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}
