package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.i18n.CMRLang
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.ui.screens.CalendarCombinedItem
import com.example.ui.theme.*
import com.example.util.RhythmEngine

data class FreeTimeSlot(
    val startTime: String,
    val endTime: String,
    val durationMinutes: Int
)

object DayTimelineHelper {

    fun formatDurationIndonesian(minutes: Int): String {
        val safe = minutes.coerceAtLeast(0)
        val h = safe / 60
        val m = safe % 60
        return when {
            h > 0 && m > 0 -> "${h}j ${m}m"
            h > 0 -> "${h}j"
            else -> "${m}m"
        }
    }

    fun computeEventDurationLabel(item: CalendarCombinedItem): String? {
        if (item.isTask) return null
        val start = RhythmEngine.parseMinutesOfDay(item.time) ?: return null
        val end = RhythmEngine.parseMinutesOfDay(item.end) ?: return null
        val diff = end - start
        return if (diff > 0) formatDurationIndonesian(diff) else null
    }

    /**
     * Returns progress fraction (0f..1f) if an event is actively ongoing right now on today's date.
     */
    fun computeOngoingProgress(
        item: CalendarCombinedItem,
        isToday: Boolean,
        nowMinutes: Int
    ): Float? {
        if (!isToday || item.isTask) return null
        val start = RhythmEngine.parseMinutesOfDay(item.time) ?: return null
        val end = RhythmEngine.parseMinutesOfDay(item.end) ?: return null
        if (end <= start) return null
        if (nowMinutes !in start until end) return null
        return ((nowMinutes - start).toFloat() / (end - start).toFloat()).coerceIn(0.02f, 1f)
    }

    /**
     * Computes free gaps (>= minGapMinutes) strictly between non-task time-blocked Events,
     * ignoring point-in-time Tasks so deadlines never distort actual free time windows.
     * Returned map key is the index in [sortedDayItems] immediately preceding the free gap.
     */
    fun computeFreeSlots(
        sortedDayItems: List<CalendarCombinedItem>,
        minGapMinutes: Int = 45
    ): Map<Int, FreeTimeSlot> {
        val result = mutableMapOf<Int, FreeTimeSlot>()
        if (sortedDayItems.size < 2) return result

        var lastEventIdx = -1
        var runningEndMin = -1
        var runningEndStr = ""

        sortedDayItems.forEachIndexed { idx, item ->
            if (item.isTask) return@forEachIndexed
            val startMin = RhythmEngine.parseMinutesOfDay(item.time) ?: return@forEachIndexed
            val parsedEnd = RhythmEngine.parseMinutesOfDay(item.end) ?: startMin
            if (parsedEnd <= startMin) return@forEachIndexed // skip overnight / sleep

            if (lastEventIdx >= 0 && runningEndMin in 0 until startMin) {
                val gap = startMin - runningEndMin
                if (gap >= minGapMinutes) {
                    result[lastEventIdx] = FreeTimeSlot(
                        startTime = runningEndStr,
                        endTime = item.time,
                        durationMinutes = gap
                    )
                }
            }

            if (parsedEnd > runningEndMin) {
                runningEndMin = parsedEnd
                runningEndStr = item.end
            }
            lastEventIdx = idx
        }
        return result
    }
}

@Composable
fun TimelineNowIndicator(
    nowHHmm: String,
    modifier: Modifier = Modifier
) {
    val pulseTransition = rememberInfiniteTransition(label = "now_dot_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "now_dot_scale"
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .testTag("timeline_now_indicator"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = CMRDanger.copy(alpha = 0.14f)
        ) {
            Text(
                text = nowHHmm,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                color = CMRDanger,
                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
        Box(
            modifier = Modifier
                .size(8.dp)
                .scale(pulseScale)
                .clip(CircleShape)
                .background(CMRDanger)
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .height(1.5.dp)
                .background(CMRDanger.copy(alpha = 0.65f))
        )
        Text(
            text = tr("Sekarang", "Now"),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = CMRDanger
        )
    }
}

@Composable
fun TimelineFreeSlotRow(
    slot: FreeTimeSlot,
    onFillWithFocus: () -> Unit,
    onAddEvent: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .testTag("timeline_free_slot"),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(modifier = Modifier.width(54.dp))
        Box(
            modifier = Modifier
                .width(18.dp)
                .height(34.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .width(1.5.dp)
                    .fillMaxHeight()
                    .background(MaterialTheme.colorScheme.outlineVariant)
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)),
            modifier = Modifier.weight(1f)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "${tr("Luang", "Free")} ${DayTimelineHelper.formatDurationIndonesian(slot.durationMinutes)} (${slot.startTime}–${slot.endTime})",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        onClick = onFillWithFocus,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                        modifier = Modifier.height(28.dp)
                    ) {
                        Text(tr("Fokus", "Focus"), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    IconButton(
                        onClick = onAddEvent,
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Tambah acara di celah luang",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TimelineEventRow(
    item: CalendarCombinedItem,
    hasConflict: Boolean,
    ongoingProgress: Float?,
    isFirst: Boolean,
    isLast: Boolean,
    onToggleTask: (() -> Unit)? = null,
    onStartFocus: (() -> Unit)? = null,
    onPreviewImage: (String) -> Unit,
    onError: (String) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val nodeColor = when {
        hasConflict -> MaterialTheme.colorScheme.tertiary
        ongoingProgress != null -> CMRMint
        item.isClassAssignment -> MaterialTheme.colorScheme.primary
        item.isTask -> if (item.isDone) MaterialTheme.colorScheme.outline else CMRAmber
        item.type.equals("Kelas", ignoreCase = true) -> MaterialTheme.colorScheme.primary
        item.type.equals("Belajar", ignoreCase = true) -> CMRMint
        else -> CMRTeal
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        verticalAlignment = Alignment.Top
    ) {
        // Left Time Gutter
        Column(
            modifier = Modifier
                .width(54.dp)
                .padding(top = 12.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = item.time,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = if (item.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum")
            )
            if (!item.isTask && item.end.isNotBlank() && item.end != item.time) {
                Text(
                    text = item.end,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
                )
            } else if (item.isTask) {
                Text(
                    text = tr("Tenggat", "Due"),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }
        }

        // Center Timeline Rail & Distinct Node Shape (Square/Rounded for Tasks, Circle for Events)
        Box(
            modifier = Modifier
                .width(18.dp)
                .fillMaxHeight(),
            contentAlignment = Alignment.TopCenter
        ) {
            if (!isFirst) {
                Box(
                    modifier = Modifier
                        .width(1.5.dp)
                        .height(14.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
            }
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .padding(top = 22.dp)
                        .width(1.5.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
            }
            Box(
                modifier = Modifier
                    .padding(top = 13.dp)
                    .size(if (ongoingProgress != null) 12.dp else 10.dp)
                    .clip(if (item.isTask) RoundedCornerShape(3.dp) else CircleShape)
                    .background(nodeColor)
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        CalendarDistinctCard(
            item = item,
            timezone = null,
            hasConflict = hasConflict,
            ongoingProgress = ongoingProgress,
            onToggleTask = onToggleTask,
            onStartFocus = onStartFocus,
            onPreviewImage = onPreviewImage,
            onError = onError,
            onClick = onClick,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 4.dp)
        )
    }
}

/**
 * Unified, visually distinct & animated Calendar card differentiating:
 * 1. Time-blocked Events (left color bar, duration pill, live ongoing pulse + progress strip, conflict pulse)
 * 2. Personal Tasks (tinted action card, interactive bounce checkbox, priority pill, 1-tap Focus)
 * 3. Collaborative Class Assignments (indigo academic badge, School icon, interactive bounce checkbox)
 */
@Composable
fun CalendarDistinctCard(
    item: CalendarCombinedItem,
    timezone: String? = null,
    hasConflict: Boolean = false,
    ongoingProgress: Float? = null,
    onToggleTask: (() -> Unit)? = null,
    onStartFocus: (() -> Unit)? = null,
    onPreviewImage: (String) -> Unit = {},
    onError: (String) -> Unit = {},
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    val accentColor = when {
        hasConflict -> MaterialTheme.colorScheme.tertiary
        ongoingProgress != null -> CMRMint
        item.isClassAssignment -> MaterialTheme.colorScheme.primary
        item.isTask -> when (item.priority) {
            "Tinggi" -> MaterialTheme.colorScheme.error
            "Rendah" -> MaterialTheme.colorScheme.secondary
            else -> CMRAmber
        }
        item.type.equals("Kelas", ignoreCase = true) -> MaterialTheme.colorScheme.primary
        item.type.equals("Belajar", ignoreCase = true) -> CMRMint
        item.type.equals("Tidur", ignoreCase = true) -> Color(0xFF6366F1)
        else -> CMRTeal
    }

    // Subtle infinite pulse ONLY when card is actively ongoing or has a conflict (zero idle frame cost)
    val livePulseAlpha: Float
    val conflictBorderAlpha: Float
    if (ongoingProgress != null || hasConflict) {
        val infiniteTransition = rememberInfiniteTransition(label = "calendar_card_motion")
        livePulseAlpha = infiniteTransition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(1050, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "live_pulse_alpha"
        ).value
        conflictBorderAlpha = infiniteTransition.animateFloat(
            initialValue = 0.45f,
            targetValue = 0.9f,
            animationSpec = infiniteRepeatable(
                animation = tween(1300, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "conflict_pulse_alpha"
        ).value
    } else {
        livePulseAlpha = 1f
        conflictBorderAlpha = 0.7f
    }

    val isDark = MaterialTheme.colorScheme.background == DarkBg
    val isCompletedTask = item.isTask && item.isDone
    val checkScale by animateFloatAsState(
        targetValue = if (isCompletedTask) 1.12f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "task_check_bounce"
    )
    val lang = LocalAppLanguage.current
    val baseEventToneBg = cmrTintedCardColor(cmrEventTone(item.type))
    val taskTintBg = cmrTintedCardColor(if (item.isClassAssignment) CMRCardTone.LAVENDER else CMRCardTone.SUNNY)
    val completedCardBg = if (isDark) DarkSoft else Color(0xFFF3F4F8)
    val cardContainerColor by animateColorAsState(
        targetValue = when {
            ongoingProgress != null -> cmrTintedCardColor(CMRCardTone.MINT)
            isCompletedTask -> completedCardBg
            item.isTask -> taskTintBg
            else -> baseEventToneBg
        },
        animationSpec = tween(250),
        label = "card_container_color"
    )

    val borderStroke = when {
        hasConflict -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = conflictBorderAlpha))
        ongoingProgress != null -> BorderStroke(1.5.dp, cmrMintAccent().copy(alpha = 0.72f))
        isCompletedTask -> BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        item.isTask -> BorderStroke(1.2.dp, accentColor.copy(alpha = if (isDark) 0.40f else 0.30f))
        else -> BorderStroke(1.dp, accentColor.copy(alpha = if (isDark) 0.28f else 0.20f))
    }

    val durationLabel = remember(item.time, item.end, item.isTask) {
        DayTimelineHelper.computeEventDurationLabel(item)
    }

    val surfaceBrush = if (isCompletedTask) {
        Brush.linearGradient(
            if (isDark) listOf(Color(0xFF1A1E30), Color(0xFF1F2438))
            else listOf(Color(0xFFFFFFFF), Color(0xFFF4F6FA))
        )
    } else {
        Brush.linearGradient(
            if (isDark) listOf(DarkSurface, accentColor.copy(alpha = 0.16f))
            else listOf(Color.White, cardContainerColor)
        )
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = borderStroke,
        shadowElevation = if (isCompletedTask || isDark) 0.dp else 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow)
            )
            .testTag(if (item.isTask) "calendar_task_card_${item.id}" else "calendar_event_card_${item.id}")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(surfaceBrush)
        ) {
            // Crafted draw-phase ornaments: left gradient ribbon + subtle orbital corner arc
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val barCol = if (isCompletedTask) CMRMint else accentColor
                drawRoundRect(
                    brush = Brush.verticalGradient(listOf(barCol.copy(alpha = 0.92f), barCol.copy(alpha = 0.45f))),
                    topLeft = Offset(0f, 12.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(4.5.dp.toPx(), (h - 24.dp.toPx()).coerceAtLeast(16.dp.toPx())),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                if (!isCompletedTask) {
                    val corner = Offset(w - 10.dp.toPx(), 10.dp.toPx())
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accentColor.copy(alpha = if (isDark) 0.14f else 0.09f), Color.Transparent),
                            center = corner,
                            radius = h * 0.85f
                        ),
                        radius = h * 0.85f,
                        center = corner
                    )
                    drawCircle(
                        color = accentColor.copy(alpha = if (isDark) 0.16f else 0.12f),
                        radius = 28.dp.toPx(),
                        center = corner,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                    )
                }
            }
            Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Distinct Leading Visual Anchor:
                // - Tasks -> Tactile Filled/Bordered Check Circle
                // - Events -> Clean Category Icon Badge
                if (item.isTask) {
                    Surface(
                        onClick = {
                            if (onToggleTask != null) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onToggleTask()
                            }
                        },
                        shape = CircleShape,
                        color = if (item.isDone) CMRMint else Color.Transparent,
                        border = BorderStroke(
                            width = if (item.isDone) 0.dp else 1.8.dp,
                            color = if (item.isDone) CMRMint else accentColor
                        ),
                        modifier = Modifier
                            .size(24.dp)
                            .scale(checkScale)
                            .testTag("calendar_task_toggle_${item.id}")
                    ) {
                        if (item.isDone) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = "Tugas selesai",
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(11.dp),
                        color = accentColor.copy(alpha = if (isDark) 0.20f else 0.13f),
                        modifier = Modifier.size(34.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when {
                                    item.isOnline -> Icons.Default.Videocam
                                    item.type.equals("Kelas", true) -> Icons.Default.School
                                    item.type.equals("Belajar", true) -> Icons.Default.MenuBook
                                    item.type.equals("Tidur", true) -> Icons.Default.Bedtime
                                    else -> Icons.Default.Event
                                },
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Optional Time Block (shown in Minggu & Agenda views where there's no left timeline gutter)
                if (timezone != null) {
                    Column(
                        modifier = Modifier.width(54.dp),
                        horizontalAlignment = Alignment.Start
                    ) {
                        Text(
                            text = item.time,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum")
                        )
                        Text(
                            text = if (!item.isTask && item.end != item.time) item.end else timezone,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
                        )
                    }
                }

                // Main Content
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Top Micro-Header Badges (Clearly distinguishes Event vs Personal Task vs Class Task)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val badgeText = when {
                            item.isClassAssignment -> tr("Tugas Kelas", "Class Task")
                            item.isTask -> tr("Tugas", "Task")
                            else -> CMRLang.eventTypeLabel(item.type, lang)
                        }
                        val badgeIcon = when {
                            item.isClassAssignment -> Icons.Default.School
                            item.isTask -> Icons.Default.TaskAlt
                            item.type.equals("Belajar", ignoreCase = true) -> Icons.Default.MenuBook
                            item.type.equals("Kelas", ignoreCase = true) -> Icons.Default.Class
                            item.type.equals("Tidur", ignoreCase = true) -> Icons.Default.NightsStay
                            else -> Icons.Default.Event
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = accentColor.copy(alpha = 0.14f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = badgeIcon,
                                    contentDescription = null,
                                    tint = accentColor,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = badgeText,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = accentColor
                                )
                            }
                        }

                        if (!item.isTask && durationLabel != null) {
                            Text(
                                text = durationLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
                            )
                        }

                        if (item.isTask && !item.priority.isNullOrBlank()) {
                            Text(
                                text = "· ${item.priority}",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accentColor
                            )
                        }

                        if (ongoingProgress != null) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = CMRMint.copy(alpha = 0.18f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .alpha(livePulseAlpha)
                                            .clip(CircleShape)
                                            .background(CMRMint)
                                    )
                                    Text(
                                        text = "Berlangsung",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = CMRMint
                                    )
                                }
                            }
                        }

                        if (hasConflict) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.WarningAmber,
                                        contentDescription = "Bentrok",
                                        tint = MaterialTheme.colorScheme.tertiary,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = "Bentrok",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.tertiary
                                    )
                                }
                            }
                        }
                    }

                    // Title
                    Text(
                        text = item.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        textDecoration = if (item.isTask && item.isDone) TextDecoration.LineThrough else TextDecoration.None,
                        color = if (item.isTask && item.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    // Subtitle (Location / Description)
                    val subtitle = if (item.isTask) {
                        item.location.ifBlank { if (item.isDone) "Sudah diselesaikan" else "Ketuk centang untuk selesaikan" }
                    } else {
                        item.location.ifBlank { if (item.isOnline) "Daring (Online)" else "Tatap Muka" }
                    }
                    Text(
                        text = subtitle,
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    if (item.recurrenceLabel != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Repeat,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = item.recurrenceLabel,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    if (!item.onlineMeetingUrl.isNullOrBlank() || !item.mapsUrl.isNullOrBlank()) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(top = 3.dp)
                        ) {
                            item.onlineMeetingUrl?.takeIf { it.isNotBlank() }?.let { meetUrl ->
                                AssistChip(
                                    onClick = { openExternalUrl(context, meetUrl, onError) },
                                    label = { Text("Rapat", fontSize = 10.sp) },
                                    leadingIcon = { Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                )
                            }
                            item.mapsUrl?.takeIf { it.isNotBlank() }?.let { mapUrl ->
                                AssistChip(
                                    onClick = { openExternalUrl(context, mapUrl, onError) },
                                    label = { Text("Maps", fontSize = 10.sp) },
                                    leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(14.dp)) }
                                )
                            }
                        }
                    }
                }

                // Right Trailing Actions: Quick Focus button for active tasks, or Photo Thumbnail
                if (item.isTask && !item.isDone && onStartFocus != null) {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onStartFocus()
                        },
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Timer,
                            contentDescription = "Fokus pada tugas ini",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                if (!item.imageUri.isNullOrBlank()) {
                    AsyncImage(
                        model = item.imageUri,
                        contentDescription = "Foto lampiran",
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onPreviewImage(item.imageUri) },
                        contentScale = ContentScale.Crop
                    )
                }
            }

            // Live Event Ongoing Progress Strip at bottom edge
            if (ongoingProgress != null) {
                val animatedProgress by animateFloatAsState(
                    targetValue = ongoingProgress,
                    animationSpec = tween(500),
                    label = "ongoing_event_progress"
                )
                LinearProgressIndicator(
                    progress = { animatedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp),
                    color = CMRMint,
                    trackColor = CMRMint.copy(alpha = 0.16f)
                )
            }
        }
        }
    }
}
