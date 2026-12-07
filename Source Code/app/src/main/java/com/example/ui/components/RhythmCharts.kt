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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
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
import com.example.ui.i18n.CMRLang
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.ui.theme.*
import com.example.util.DailyRhythmSnapshot
import java.util.Locale
import kotlin.math.max

/**
 * High-contrast thick ring gauge inspired by Reference 1's obsidian progress ring.
 */
@Composable
fun RhythmRingGauge(
    score: Int,
    modifier: Modifier = Modifier,
    size: Dp = 92.dp,
    strokeWidth: Dp = 9.dp,
    onDarkSurface: Boolean = true
) {
    val clamped = score.coerceIn(0, 100)
    val animatedProgress by animateFloatAsState(
        targetValue = clamped / 100f,
        animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing),
        label = "rhythm_ring_progress"
    )

    val arcColor = when {
        clamped >= 76 -> if (onDarkSurface) CMRLimeMint else CMRMint
        clamped >= 55 -> if (onDarkSurface) Color(0xFFFBBF24) else CMRAmber
        else -> if (onDarkSurface) Color(0xFFFB7185) else CMRDanger
    }
    val trackColor = if (onDarkSurface) {
        Color.White.copy(alpha = 0.14f)
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }
    val valueColor = if (onDarkSurface) Color.White else MaterialTheme.colorScheme.onSurface
    val subColor = if (onDarkSurface) Color.White.copy(alpha = 0.65f) else MaterialTheme.colorScheme.onSurfaceVariant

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
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$clamped%",
                color = valueColor,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp,
                style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum")
            )
            Text(
                text = tr("ritme", "rhythm"),
                color = subColor,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

/**
 * 3-Column Bento Mini Ring Cards (Reference 2 signature!) displaying Sleep, Focus, and Task sub-scores.
 */
@Composable
fun RhythmMiniPillarsRow(
    snapshot: DailyRhythmSnapshot,
    dailyGoalMinutes: Int,
    onSleepClick: () -> Unit,
    onFocusClick: () -> Unit,
    onTaskClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MiniPillarRingCard(
            title = tr("Tidur", "Sleep"),
            valueLabel = "${snapshot.sleepScore}%",
            subLabel = snapshot.averageSleepQuality?.let { String.format(Locale.US, "%.1f/5 ★", it) } ?: tr("Terjadwal", "Scheduled"),
            progress = snapshot.sleepScore / 100f,
            accentColor = cmrAmberAccent(),
            cardTone = CMRCardTone.SUNNY,
            onClick = onSleepClick,
            modifier = Modifier.weight(1f)
        )
        MiniPillarRingCard(
            title = tr("Fokus", "Focus"),
            valueLabel = "${snapshot.todayFocusMinutes}m",
            subLabel = "${tr("dari", "of")} ${dailyGoalMinutes}m",
            progress = snapshot.focusScore / 100f,
            accentColor = cmrPrimaryAccent(),
            cardTone = CMRCardTone.LAVENDER,
            onClick = onFocusClick,
            modifier = Modifier.weight(1f)
        )
        MiniPillarRingCard(
            title = tr("Tugas", "Tasks"),
            valueLabel = "${snapshot.taskScore}%",
            subLabel = tr("Terkendali", "On track"),
            progress = snapshot.taskScore / 100f,
            accentColor = cmrMintAccent(),
            cardTone = CMRCardTone.MINT,
            onClick = onTaskClick,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun MiniPillarRingCard(
    title: String,
    valueLabel: String,
    subLabel: String,
    progress: Float,
    accentColor: Color,
    cardTone: CMRCardTone = CMRCardTone.SURFACE,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val animProg by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "mini_pillar_$title"
    )

    CMRBentoCard(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        containerColor = cmrTintedCardColor(cardTone),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = valueLabel,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum")
            )
            Text(
                text = "$title · $subLabel",
                fontSize = 9.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Box(
                modifier = Modifier.size(44.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokePx = 5.dp.toPx()
                    val inset = strokePx / 2f
                    val arcSize = Size(size.width - strokePx, size.height - strokePx)
                    drawArc(
                        color = accentColor.copy(alpha = 0.16f),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = accentColor,
                        startAngle = -90f,
                        sweepAngle = 360f * animProg.coerceAtLeast(0.06f),
                        useCenter = false,
                        topLeft = Offset(inset, inset),
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = 0.25f))
                )
            }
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
    val lang = LocalAppLanguage.current
    val activePillBg = cmrActivePillContainerColor()
    val moods: List<Triple<String, String, ImageVector>> = listOf(
        Triple("Segar", CMRLang.moodLabel("Segar", lang), Icons.Outlined.WbSunny),
        Triple("Stabil", CMRLang.moodLabel("Stabil", lang), Icons.Outlined.Spa),
        Triple("Lelah", CMRLang.moodLabel("Lelah", lang), Icons.Outlined.Bedtime)
    )

    CMRBentoCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("energy_checkin_bar"),
        shape = RoundedCornerShape(22.dp),
        containerColor = cmrTintedCardColor(CMRCardTone.PEACH)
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
                    text = tr("Energi hari ini", "Today's energy"),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = when (selectedMood) {
                        "Lelah" -> "Ritme ringan disarankan"
                        "Segar" -> "Siap sesi fokus penuh"
                        else -> "Ritme harian seimbang"
                    },
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                moods.forEach { (key, label, icon) ->
                    val isSelected = selectedMood == key
                    Surface(
                        onClick = { onSelectMood(key) },
                        shape = RoundedCornerShape(20.dp),
                        color = if (isSelected) activePillBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(
                            width = if (isSelected) 0.dp else 1.dp,
                            color = if (isSelected) Color.Transparent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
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
                                tint = if (isSelected) CMRLimeMint else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = label,
                                fontSize = 11.5.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = selectedMood == "Lelah" && currentFocusMinutes > 15) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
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

/**
 * Smooth Area Spline Chart (Reference 2 inspired!) with soft Indigo-Violet gradient area fill,
 * crisp curve nodes, peak highlight badge, and sleep-quality overlay dots.
 */
@Composable
fun WeeklyRhythmChartCard(
    snapshot: DailyRhythmSnapshot,
    dailyGoalMinutes: Int,
    compact: Boolean,
    onCardClick: (() -> Unit)? = null,
    onShareDigest: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background == DarkBg
    val lineColor = MaterialTheme.colorScheme.primary
    val sleepColor = if (isDark) DarkAmber else CMRAmber
    val gridColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f)
    val surfaceColor = MaterialTheme.colorScheme.surface
    val safeGoal = dailyGoalMinutes.coerceAtLeast(15)
    val peakMinutes = snapshot.weeklyPoints.maxOfOrNull { it.focusMinutes } ?: 0
    val maxFocusValue = max(safeGoal, peakMinutes).coerceAtLeast(30)

    CMRBentoCard(
        onClick = onCardClick,
        shape = RoundedCornerShape(24.dp),
        containerColor = cmrTintedCardColor(CMRCardTone.LAVENDER),
        borderColor = if (isDark) CMRPrimary.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.92f),
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag(if (compact) "weekly_rhythm_compact_card" else "weekly_rhythm_detail_card")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Subtle decorative pastel corner halo behind chart
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = if (isDark) CMRPrimary.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.55f),
                    radius = size.width * 0.24f,
                    center = Offset(size.width * 0.92f, size.height * 0.14f)
                )
                drawCircle(
                    color = if (isDark) CMRSky.copy(alpha = 0.08f) else Color(0xFFDCEBFF).copy(alpha = 0.50f),
                    radius = size.width * 0.18f,
                    center = Offset(size.width * 0.08f, size.height * 0.88f)
                )
            }
        Column(
            modifier = Modifier.padding(18.dp),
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
                        text = if (compact) tr("Progres Ritme 7 Hari", "7-Day Rhythm Progress") else tr("Analisis Ritme Pekan Ini", "Weekly Rhythm Analytics"),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = "${snapshot.weeklyFocusMinutes} ${tr("mnt fokus", "min focus")}" +
                            (snapshot.averageSleepQuality?.let {
                                String.format(Locale.US, " · ${tr("Tidur", "Sleep")} %.1f/5", it)
                            } ?: " · ${tr("Target", "Goal")} ${safeGoal}m/${tr("hari", "day")}"),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum")
                    )
                }

                if (compact && onCardClick != null) {
                    Surface(
                        shape = CircleShape,
                        color = if (isDark) CMRPrimary.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.88f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr("Detail", "Details"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                contentDescription = tr("Lihat detail ritme", "View rhythm details"),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (snapshot.focusStreakDays > 0) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CMRMint.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "Streak ${snapshot.focusStreakDays}h",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CMRMint,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (onShareDigest != null) {
                            IconButton(
                                onClick = onShareDigest,
                                modifier = Modifier
                                    .size(34.dp)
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

            // Legend + Peak Pill (Ref 2 inspired!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChartLegendItem(color = lineColor, label = "Fokus (menit)")
                    ChartLegendItem(color = sleepColor, label = "Tidur (1–5)")
                }
                if (peakMinutes > 0) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CMRPrimary
                    ) {
                        Text(
                            text = "Puncak ${peakMinutes}m",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            // Smooth Area Spline Chart Canvas (Reference 2 inspired)
            val chartHeight = if (compact) 104.dp else 138.dp
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(chartHeight)
            ) {
                val points = snapshot.weeklyPoints
                if (points.isEmpty()) return@Canvas

                val topPad = 12.dp.toPx()
                val bottomPad = 8.dp.toPx()
                val usableHeight = (size.height - topPad - bottomPad).coerceAtLeast(28f)
                val baseY = size.height - bottomPad
                val slotWidth = size.width / points.size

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
                    color = lineColor.copy(alpha = 0.25f),
                    start = Offset(0f, goalY),
                    end = Offset(size.width, goalY),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                )

                val focusOffsets = points.mapIndexed { idx, pt ->
                    val cx = slotWidth * idx + slotWidth / 2f
                    val frac = (pt.focusMinutes.toFloat() / maxFocusValue.toFloat()).coerceIn(0f, 1f)
                    val y = baseY - (usableHeight * frac)
                    Offset(cx, y)
                }

                // Subtle rounded translucent vertical focus bars behind the spline for visual depth
                focusOffsets.forEachIndexed { idx, pt ->
                    val isToday = points[idx].isToday
                    val barW = (slotWidth * 0.42f).coerceIn(12f, 30f)
                    val barHeight = (baseY - pt.y).coerceAtLeast(if (isToday) 8.dp.toPx() else 4.dp.toPx())
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = if (isToday) {
                                listOf(lineColor.copy(alpha = 0.45f), CMRPrimaryPurple.copy(alpha = 0.16f))
                            } else {
                                listOf(lineColor.copy(alpha = 0.22f), lineColor.copy(alpha = 0.06f))
                            },
                            startY = baseY - barHeight,
                            endY = baseY
                        ),
                        topLeft = Offset(pt.x - barW / 2f, baseY - barHeight),
                        size = Size(barW, barHeight),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(barW / 2f, barW / 2f)
                    )
                }

                // Smooth Bezier spline + translucent lavender-indigo area gradient under curve
                if (focusOffsets.size >= 2) {
                    val splinePath = Path().apply {
                        moveTo(focusOffsets.first().x, focusOffsets.first().y)
                        for (i in 0 until focusOffsets.lastIndex) {
                            val p0 = focusOffsets[i]
                            val p1 = focusOffsets[i + 1]
                            val midX = (p0.x + p1.x) / 2f
                            cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                        }
                    }
                    val fillPath = Path().apply {
                        addPath(splinePath)
                        lineTo(focusOffsets.last().x, baseY)
                        lineTo(focusOffsets.first().x, baseY)
                        close()
                    }
                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                lineColor.copy(alpha = 0.30f),
                                CMRPrimaryPurple.copy(alpha = 0.12f),
                                Color.Transparent
                            ),
                            startY = topPad,
                            endY = baseY
                        )
                    )
                    drawPath(
                        path = splinePath,
                        color = lineColor,
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // Crisp circular nodes along the spline
                focusOffsets.forEachIndexed { idx, pt ->
                    val isToday = points[idx].isToday
                    val hasValue = points[idx].focusMinutes > 0
                    if (isToday || hasValue) {
                        drawCircle(
                            color = surfaceColor,
                            radius = if (isToday) 5.dp.toPx() else 3.8.dp.toPx(),
                            center = pt
                        )
                        drawCircle(
                            color = lineColor,
                            radius = if (isToday) 3.6.dp.toPx() else 2.6.dp.toPx(),
                            center = pt
                        )
                    }
                }

                // Sleep quality trend overlay dots
                val sleepOffsets = points.mapIndexedNotNull { idx, pt ->
                    val q = pt.sleepQuality ?: return@mapIndexedNotNull null
                    val cx = slotWidth * idx + slotWidth / 2f
                    val qY = baseY - (usableHeight * (q.coerceIn(1, 5) / 5f))
                    Offset(cx, qY)
                }
                if (sleepOffsets.size >= 2) {
                    val sleepPath = Path().apply {
                        moveTo(sleepOffsets.first().x, sleepOffsets.first().y)
                        for (i in 1 until sleepOffsets.size) {
                            lineTo(sleepOffsets[i].x, sleepOffsets[i].y)
                        }
                    }
                    drawPath(
                        path = sleepPath,
                        color = sleepColor.copy(alpha = 0.72f),
                        style = Stroke(
                            width = 1.8.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                        )
                    )
                }
                sleepOffsets.forEach { pt ->
                    drawCircle(color = sleepColor, radius = 3.2.dp.toPx(), center = pt)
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

            if (snapshot.weeklyFocusMinutes == 0 && snapshot.averageSleepQuality == null) {
                Text(
                    text = tr(
                        "Grafik terisi otomatis saat kamu menyelesaikan sesi fokus atau mencatat kualitas tidur.",
                        "This chart fills in automatically as you finish focus sessions or log sleep quality."
                    ),
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 16.sp
                )
            }

            // Detailed 4-pillar breakdown in Focus tab
            if (!compact) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                Text(
                    text = "${tr("Komponen Skor Ritme", "Rhythm Breakdown")} (${snapshot.overallScore}/100 · ${snapshot.statusLabel})",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    RhythmSubScoreRow(tr("Keteraturan Tidur", "Sleep Consistency"), snapshot.sleepScore, sleepColor)
                    RhythmSubScoreRow(tr("Fokus Harian", "Daily Focus"), snapshot.focusScore, cmrPrimaryAccent())
                    RhythmSubScoreRow(tr("Kendali Tugas", "Task Control"), snapshot.taskScore, cmrMintAccent())
                    RhythmSubScoreRow(tr("Keseimbangan Jadwal", "Schedule Balance"), snapshot.scheduleScore, cmrTealAccent())
                }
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
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp)),
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}
