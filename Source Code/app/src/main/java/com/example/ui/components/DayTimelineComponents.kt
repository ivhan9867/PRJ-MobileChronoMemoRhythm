package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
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

    /**
     * Computes free gaps (>= minGapMinutes) between chronologically sorted day items.
     * Returned map key is the index of the item immediately preceding the free gap.
     */
    fun computeFreeSlots(
        sortedDayItems: List<CalendarCombinedItem>,
        minGapMinutes: Int = 45
    ): Map<Int, FreeTimeSlot> {
        val result = mutableMapOf<Int, FreeTimeSlot>()
        if (sortedDayItems.size < 2) return result

        var runningEndMin = -1
        var runningEndStr = ""
        sortedDayItems.forEachIndexed { idx, item ->
            val startMin = RhythmEngine.parseMinutesOfDay(item.time) ?: return@forEachIndexed
            val parsedEnd = RhythmEngine.parseMinutesOfDay(item.end) ?: startMin
            val effectiveEnd = if (!item.isTask && parsedEnd > startMin) parsedEnd else startMin

            if (idx > 0 && runningEndMin in 0 until startMin) {
                val gap = startMin - runningEndMin
                if (gap >= minGapMinutes) {
                    result[idx - 1] = FreeTimeSlot(
                        startTime = runningEndStr,
                        endTime = item.time,
                        durationMinutes = gap
                    )
                }
            }

            if (effectiveEnd > runningEndMin) {
                runningEndMin = effectiveEnd
                runningEndStr = if (effectiveEnd == parsedEnd && parsedEnd > startMin) item.end else item.time
            }
        }
        return result
    }
}

@Composable
fun TimelineNowIndicator(
    nowHHmm: String,
    modifier: Modifier = Modifier
) {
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
            text = "Sekarang",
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
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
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
                        text = "Luang ${DayTimelineHelper.formatDurationIndonesian(slot.durationMinutes)} (${slot.startTime}–${slot.endTime})",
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
                        Text("Fokus", fontSize = 11.sp, fontWeight = FontWeight.Bold)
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
    isFirst: Boolean,
    isLast: Boolean,
    onPreviewImage: (String) -> Unit,
    onError: (String) -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val nodeColor = when {
        hasConflict -> MaterialTheme.colorScheme.tertiary
        item.isTask -> MaterialTheme.colorScheme.secondary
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
        // Left Time Column
        Column(
            modifier = Modifier
                .width(54.dp)
                .padding(top = 10.dp),
            horizontalAlignment = Alignment.End
        ) {
            Text(
                text = item.time,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum")
            )
            if (!item.isTask && item.end.isNotBlank() && item.end != item.time) {
                Text(
                    text = item.end,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum")
                )
            }
        }

        // Center Timeline Rail & Node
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
                        .padding(top = 20.dp)
                        .width(1.5.dp)
                        .fillMaxHeight()
                        .background(MaterialTheme.colorScheme.outlineVariant)
                )
            }
            Box(
                modifier = Modifier
                    .padding(top = 12.dp)
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(nodeColor)
            )
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Event / Task Card
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(
                width = if (hasConflict) 1.3.dp else 1.dp,
                color = if (hasConflict) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f)
                else MaterialTheme.colorScheme.outlineVariant
            ),
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 4.dp)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = item.title,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (hasConflict) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = "Bentrok",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = "${item.type} · ${item.location.ifBlank { if (item.isOnline) "Daring" else "Tatap Muka" }}",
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
                            modifier = Modifier.padding(top = 4.dp)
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

                if (!item.imageUri.isNullOrBlank()) {
                    AsyncImage(
                        model = item.imageUri,
                        contentDescription = "Foto acara",
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onPreviewImage(item.imageUri) },
                        contentScale = ContentScale.Crop
                    )
                }
            }
        }
    }
}
