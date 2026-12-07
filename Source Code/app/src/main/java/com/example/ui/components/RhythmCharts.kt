package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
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
 * #SOFTDAY-inspired Weekly Rhythm & Focus Insights Card with interactive glossy pill columns,
 * color-coded achievement tiers (Full Mint / Okay Sunny / Light Lavender / Dashed Empty),
 * tap-to-inspect day breakdown, summary stat tiles, and 2x2 visual pillar cards.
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
    val points = snapshot.weeklyPoints
    val safeGoal = dailyGoalMinutes.coerceAtLeast(15)
    val peakMinutes = points.maxOfOrNull { it.focusMinutes } ?: 0
    val maxFocusValue = max(safeGoal, peakMinutes).coerceAtLeast(30)

    val defaultTodayIdx = remember(points) {
        points.indexOfFirst { it.isToday }.takeIf { it >= 0 } ?: points.lastIndex.coerceAtLeast(0)
    }
    var selectedDayIdx by remember(points.size) { mutableIntStateOf(defaultTodayIdx) }
    val safeSelectedIdx = selectedDayIdx.coerceIn(0, (points.size - 1).coerceAtLeast(0))
    val selectedPoint = points.getOrNull(safeSelectedIdx)

    // SoftDay vivid 3-tier pill colors (luminous in both Light and Dark mode)
    val fullTop = if (isDark) Color(0xFF6EE7B7) else Color(0xFF7BE8A6)
    val fullBottom = if (isDark) Color(0xFF10B981) else Color(0xFF34C77B)
    val okayTop = if (isDark) Color(0xFFFDE047) else Color(0xFFFFE577)
    val okayBottom = if (isDark) Color(0xFFF59E0B) else Color(0xFFF6B93B)
    val lightTop = if (isDark) Color(0xFFC4B5FD) else Color(0xFFBFA2FF)
    val lightBottom = if (isDark) Color(0xFF8B5CF6) else Color(0xFF8C6EF8)
    val dashedEmptyColor = if (isDark) Color.White.copy(alpha = 0.24f) else CMRObsidian.copy(alpha = 0.22f)

    val cardBg = if (isDark) DarkTintLavender else Color(0xFFFFF8F2)
    val innerTileBg = if (isDark) DarkSurface.copy(alpha = 0.86f) else Color.White.copy(alpha = 0.92f)
    val activeDaysCount = points.count { it.focusMinutes > 0 }

    CMRBentoCard(
        onClick = onCardClick,
        shape = RoundedCornerShape(26.dp),
        containerColor = cardBg,
        borderColor = if (isDark) CMRPrimaryLight.copy(alpha = 0.28f) else Color.White,
        shadowElevation = 5.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag(if (compact) "weekly_rhythm_compact_card" else "weekly_rhythm_detail_card")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Soft warm ambient glow orbs inside the card
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = if (isDark) CMRPrimaryPurple.copy(alpha = 0.14f) else Color(0xFFFFE4D2).copy(alpha = 0.55f),
                    radius = size.width * 0.30f,
                    center = Offset(size.width * 0.90f, size.height * 0.12f)
                )
                drawCircle(
                    color = if (isDark) DarkSky.copy(alpha = 0.10f) else Color(0xFFE7DEFF).copy(alpha = 0.50f),
                    radius = size.width * 0.24f,
                    center = Offset(size.width * 0.10f, size.height * 0.85f)
                )
            }

            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = if (compact) tr("Pekan Ini", "Your Week") else tr("Analisis Ritme Pekan Ini", "Weekly Rhythm Insights"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = tr(
                                "Ketuk batang hari untuk detail fokus & tidur",
                                "Tap any day bar to inspect focus & sleep"
                            ),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (compact && onCardClick != null) {
                        Surface(
                            shape = CircleShape,
                            color = if (isDark) CMRPrimaryLight.copy(alpha = 0.24f) else Color.White,
                            border = BorderStroke(1.dp, if (isDark) CMRPrimaryLight.copy(alpha = 0.4f) else Color(0xFFECE6F8))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = tr("Detail", "Details"),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cmrPrimaryAccent()
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = tr("Lihat detail ritme", "View rhythm details"),
                                    tint = cmrPrimaryAccent(),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    } else if (onShareDigest != null) {
                        Surface(
                            onClick = onShareDigest,
                            shape = CircleShape,
                            color = if (isDark) Color.White.copy(alpha = 0.10f) else Color.White,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.testTag("share_rhythm_digest_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Share,
                                    contentDescription = tr("Bagikan ringkasan ritme", "Share rhythm summary"),
                                    tint = cmrPrimaryAccent(),
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = tr("Bagikan", "Share"),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cmrPrimaryAccent()
                                )
                            }
                        }
                    }
                }

                // Inner White/Velvet Chart Panel (SoftDay Energy Check-ins Style)
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = innerTileBg,
                    border = BorderStroke(
                        1.dp,
                        if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFFF3ECE6)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Legend Header
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr("Ritme Fokus", "Focus Check-ins"),
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                ChartLegendItem(color = lightBottom, label = tr("Ringan", "Light"))
                                ChartLegendItem(color = okayBottom, label = tr("Cukup", "Okay"))
                                ChartLegendItem(color = fullBottom, label = tr("Penuh", "Full"))
                            }
                        }

                        // Interactive Selected Day Detail Pill
                        if (selectedPoint != null) {
                            val sleepPart = selectedPoint.sleepQuality?.let {
                                " · ${tr("Tidur", "Sleep")} $it/5 ★"
                            } ?: ""
                            val dayTag = if (selectedPoint.isToday) "${selectedPoint.dayShort} (${tr("Hari ini", "Today")})" else selectedPoint.dayShort
                            val focusPart = if (selectedPoint.focusMinutes > 0) {
                                "${selectedPoint.focusMinutes} ${tr("mnt fokus", "min focus")}"
                            } else {
                                tr("Belum ada sesi fokus", "No focus session yet")
                            }
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFFF7F4FF),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "$dayTag · $focusPart$sleepPart",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${tr("Target", "Goal")} ${safeGoal}m",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = cmrPrimaryAccent()
                                    )
                                }
                            }
                        }

                        // Pixel-Perfect Aligned 7-Day Glossy Capsule Chart (Single Unified Canvas!)
                        val barCanvasHeight = if (compact) 110.dp else 132.dp
                        val animatedRatios = points.mapIndexed { idx, pt ->
                            val targetRatio = if (pt.focusMinutes > 0) {
                                (pt.focusMinutes.toFloat() / maxFocusValue.toFloat()).coerceIn(0.24f, 1f)
                            } else {
                                0.28f
                            }
                            animateFloatAsState(
                                targetValue = targetRatio,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioNoBouncy,
                                    stiffness = Spring.StiffnessLow
                                ),
                                label = "aligned_bar_$idx"
                            ).value
                        }

                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            // 1. Fixed-height Top Value / Sleep Star Row (exact 1/7 slot alignment)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(18.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                points.forEachIndexed { idx, pt ->
                                    val isSelected = idx == safeSelectedIdx
                                    val valueColor = when {
                                        pt.focusMinutes >= safeGoal -> fullBottom
                                        pt.focusMinutes >= (safeGoal / 2) -> okayBottom
                                        else -> lightBottom
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (pt.focusMinutes > 0 && (isSelected || pt.focusMinutes == peakMinutes)) {
                                            Text(
                                                text = "${pt.focusMinutes}m",
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = valueColor,
                                                maxLines = 1,
                                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
                                            )
                                        } else if (pt.sleepQuality != null) {
                                            Icon(
                                                imageVector = Icons.Default.Star,
                                                contentDescription = null,
                                                tint = cmrAmberAccent().copy(alpha = 0.85f),
                                                modifier = Modifier.size(11.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // 2. Single Unified Canvas: all 7 capsules share the EXACT same baseline & spacing
                            val goalRatio = (safeGoal.toFloat() / maxFocusValue.toFloat()).coerceIn(0.22f, 0.96f)
                            val guideLineColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = if (isDark) 0.35f else 0.55f)
                            val selectionRingColor = if (isDark) Color.White.copy(alpha = 0.85f) else CMRObsidian.copy(alpha = 0.60f)
                            val emptyFillColor = if (isDark) Color.White.copy(alpha = 0.04f) else Color(0xFFF6F2EE)

                            Canvas(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(barCanvasHeight)
                                    .pointerInput(points.size) {
                                        detectTapGestures { offset ->
                                            if (points.isNotEmpty() && size.width > 0) {
                                                val slotW = size.width.toFloat() / points.size
                                                val tappedIdx = (offset.x / slotW).toInt().coerceIn(0, points.lastIndex)
                                                selectedDayIdx = tappedIdx
                                            }
                                        }
                                    }
                            ) {
                                if (points.isEmpty()) return@Canvas
                                val count = points.size
                                val topPad = 6.dp.toPx()
                                val baseY = size.height - 4.dp.toPx()
                                val usableH = (baseY - topPad).coerceAtLeast(24f)
                                val slotW = size.width / count
                                val barW = (slotW * 0.54f).coerceIn(18.dp.toPx(), 28.dp.toPx())

                                // Subtle horizontal grid lines (baseline + mid guide + dashed goal line)
                                drawLine(
                                    color = guideLineColor,
                                    start = Offset(0f, baseY),
                                    end = Offset(size.width, baseY),
                                    strokeWidth = 1.dp.toPx()
                                )
                                drawLine(
                                    color = guideLineColor.copy(alpha = 0.45f),
                                    start = Offset(0f, baseY - usableH * 0.5f),
                                    end = Offset(size.width, baseY - usableH * 0.5f),
                                    strokeWidth = 0.8.dp.toPx()
                                )
                                val goalY = baseY - usableH * goalRatio
                                drawLine(
                                    color = fullBottom.copy(alpha = if (isDark) 0.36f else 0.32f),
                                    start = Offset(0f, goalY),
                                    end = Offset(size.width, goalY),
                                    strokeWidth = 1.2.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                                )

                                // Draw all 7 capsule bars perfectly flush on baseY
                                points.forEachIndexed { idx, pt ->
                                    val cx = slotW * idx + slotW / 2f
                                    val ratio = animatedRatios.getOrElse(idx) { 0.28f }
                                    val barH = (usableH * ratio).coerceAtLeast(barW * 0.95f)
                                    val left = cx - barW / 2f
                                    val top = baseY - barH
                                    val corner = CornerRadius(barW / 2f, barW / 2f)
                                    val isSelected = idx == safeSelectedIdx

                                    if (pt.focusMinutes <= 0) {
                                        drawRoundRect(
                                            color = emptyFillColor,
                                            topLeft = Offset(left, top),
                                            size = Size(barW, barH),
                                            cornerRadius = corner
                                        )
                                        drawRoundRect(
                                            color = if (isSelected) selectionRingColor else dashedEmptyColor,
                                            topLeft = Offset(left, top),
                                            size = Size(barW, barH),
                                            cornerRadius = corner,
                                            style = Stroke(
                                                width = if (isSelected) 1.8.dp.toPx() else 1.4.dp.toPx(),
                                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                                            )
                                        )
                                    } else {
                                        val (barTop, barBot) = when {
                                            pt.focusMinutes >= safeGoal -> fullTop to fullBottom
                                            pt.focusMinutes >= (safeGoal / 2) -> okayTop to okayBottom
                                            else -> lightTop to lightBottom
                                        }
                                        drawRoundRect(
                                            brush = Brush.verticalGradient(
                                                colors = listOf(barTop, barBot),
                                                startY = top,
                                                endY = baseY
                                            ),
                                            topLeft = Offset(left, top),
                                            size = Size(barW, barH),
                                            cornerRadius = corner
                                        )
                                        // Crisp specular highlight strip inside capsule
                                        val glossW = barW * 0.22f
                                        val glossH = (barH * 0.42f).coerceAtLeast(6.dp.toPx())
                                        drawRoundRect(
                                            color = Color.White.copy(alpha = 0.34f),
                                            topLeft = Offset(left + barW * 0.18f, top + barW * 0.22f),
                                            size = Size(glossW, glossH),
                                            cornerRadius = CornerRadius(glossW / 2f, glossW / 2f)
                                        )
                                        if (isSelected) {
                                            drawRoundRect(
                                                color = selectionRingColor,
                                                topLeft = Offset(left - 1.5.dp.toPx(), top - 1.5.dp.toPx()),
                                                size = Size(barW + 3.dp.toPx(), barH + 3.dp.toPx()),
                                                cornerRadius = CornerRadius((barW + 3.dp.toPx()) / 2f, (barW + 3.dp.toPx()) / 2f),
                                                style = Stroke(width = 1.8.dp.toPx())
                                            )
                                        }
                                    }
                                }
                            }

                            // 3. Fixed-height Bottom Day Labels Row (exact 1/7 centered alignment)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(26.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                points.forEachIndexed { idx, pt ->
                                    val isSelected = idx == safeSelectedIdx
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .fillMaxHeight()
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null
                                            ) { selectedDayIdx = idx },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = when {
                                                isSelected -> cmrActivePillContainerColor()
                                                pt.isToday -> cmrPrimaryAccent().copy(alpha = 0.14f)
                                                else -> Color.Transparent
                                            }
                                        ) {
                                            Text(
                                                text = pt.dayShort,
                                                fontSize = 10.sp,
                                                fontWeight = if (isSelected || pt.isToday) FontWeight.Bold else FontWeight.Medium,
                                                color = when {
                                                    isSelected -> Color.White
                                                    pt.isToday -> cmrPrimaryAccent()
                                                    else -> MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                                textAlign = TextAlign.Center,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2 Side-by-Side SoftDay Summary Stat Tiles ("Active Days" & "Total Focus")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = innerTileBg,
                        border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFFF3ECE6)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = if (snapshot.focusStreakDays > 0) "${snapshot.focusStreakDays} ${tr("hari", "days")}" else "$activeDaysCount / 7",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum")
                                )
                                Text(
                                    text = if (snapshot.focusStreakDays > 0) tr("Streak aktif", "Active streak") else tr("Hari produktif", "Active days"),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = cmrPrimaryAccent().copy(alpha = 0.15f),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.LocalFireDepartment,
                                        contentDescription = null,
                                        tint = cmrPrimaryAccent(),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = innerTileBg,
                        border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFFF3ECE6)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${snapshot.weeklyFocusMinutes} ${tr("mnt", "min")}",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum")
                                )
                                Text(
                                    text = tr("Waktu fokusmu", "Time for focus"),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = cmrAmberAccent().copy(alpha = 0.16f),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Schedule,
                                        contentDescription = null,
                                        tint = cmrAmberAccent(),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Detailed 2x2 Visual Pillar Grid in Focus Tab
                if (!compact) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr("4 Pilar Ritme", "4 Rhythm Pillars"),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = CircleShape,
                                color = cmrMintAccent().copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "${snapshot.overallScore}/100 · ${snapshot.statusLabel}",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cmrMintAccent(),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            RhythmPillarTile(
                                title = tr("Tidur", "Sleep"),
                                score = snapshot.sleepScore,
                                icon = Icons.Outlined.Bedtime,
                                accentColor = cmrAmberAccent(),
                                tileBg = cmrTintedCardColor(CMRCardTone.SUNNY),
                                modifier = Modifier.weight(1f)
                            )
                            RhythmPillarTile(
                                title = tr("Fokus", "Focus"),
                                score = snapshot.focusScore,
                                icon = Icons.Default.Bolt,
                                accentColor = cmrPrimaryAccent(),
                                tileBg = cmrTintedCardColor(CMRCardTone.LAVENDER),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            RhythmPillarTile(
                                title = tr("Tugas", "Tasks"),
                                score = snapshot.taskScore,
                                icon = Icons.Default.TaskAlt,
                                accentColor = cmrMintAccent(),
                                tileBg = cmrTintedCardColor(CMRCardTone.MINT),
                                modifier = Modifier.weight(1f)
                            )
                            RhythmPillarTile(
                                title = tr("Jadwal", "Schedule"),
                                score = snapshot.scheduleScore,
                                icon = Icons.Default.EventAvailable,
                                accentColor = cmrSkyAccent(),
                                tileBg = cmrTintedCardColor(CMRCardTone.SKY),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // SoftDay Cheer Banner with Mini Capi
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = innerTileBg,
                            border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFFF3ECE6)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = if (snapshot.weeklyFocusMinutes == 0) {
                                            tr("Mulai dari 15 menit hari ini.", "Start with 15 calm minutes today.")
                                        } else {
                                            tr("Sesi kecil tetap sangat berarti.", "Small focus sessions still count.")
                                        },
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = snapshot.insight,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                CapybaraMascot(
                                    mood = if (snapshot.overallScore >= 70) CapybaraMood.HAPPY_SPARKLE else CapybaraMood.PEEK_HI,
                                    size = 46.dp,
                                    animated = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RhythmPillarTile(
    title: String,
    score: Int,
    icon: ImageVector,
    accentColor: Color,
    tileBg: Color,
    modifier: Modifier = Modifier
) {
    val clamped = score.coerceIn(0, 100)
    val animProgress by animateFloatAsState(
        targetValue = clamped / 100f,
        animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing),
        label = "pillar_$title"
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = tileBg,
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.22f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = title,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Text(
                    text = "$clamped%",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = accentColor,
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum")
                )
            }
            LinearProgressIndicator(
                progress = { animProgress.coerceAtLeast(0.05f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(CircleShape),
                color = accentColor,
                trackColor = accentColor.copy(alpha = 0.18f)
            )
        }
    }
}

@Composable
private fun ChartLegendItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
