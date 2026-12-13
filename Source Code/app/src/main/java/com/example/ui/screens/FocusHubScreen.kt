package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.example.data.CMRDefaults
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.i18n.CMRLang
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.ui.theme.*
import com.example.util.PrayerTimesCalculator
import com.example.util.RhythmEngine
import com.example.viewmodel.CMRViewModel

private data class UnifiedTaskEntry(
    val key: String,
    val id: Long,
    val title: String,
    val description: String,
    val date: String,
    val time: String,
    val label: String,
    val priority: String,
    val done: Boolean,
    val isClassAssignment: Boolean,
    val courseId: Long? = null,
    val imageUri: String? = null,
    val subtasksDone: Int = 0,
    val subtasksTotal: Int = 0,
    val estimatedMinutes: Int = 25,
    val submissionUrl: String? = null,
    val repeatRule: String = "NONE"
)

@Composable
fun FocusHubScreen(
    state: CMRState,
    viewModel: CMRViewModel,
    modifier: Modifier = Modifier
) {
    val activeSegment by viewModel.focusHubTab.collectAsState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .testTag("focus_hub_screen"),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = tr("Fokus", "Focus"),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = tr("Satukan daftar tugas dan sesi Pomodoro dalam satu alur.", "Unite your tasks and calm Pomodoro sessions in one flow."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // High-contrast Capsule Segmented Switcher: Tugas | Pomodoro
        val activePillBg = cmrActivePillContainerColor()
        val lang = LocalAppLanguage.current
        CMRBentoCard(
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(5.dp)) {
                FocusHubTab.entries.forEach { tab ->
                    val selected = activeSegment == tab
                    val activeTasksCount = state.tasks.count { !it.done } + state.classAssignments.count { !it.completed }
                    val label = when (tab) {
                        FocusHubTab.TUGAS -> "${CMRLang.focusTabTitle(tab, lang)} ($activeTasksCount)"
                        FocusHubTab.POMODORO -> CMRLang.focusTabTitle(tab, lang)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                            .clip(CircleShape)
                            .background(if (selected) activePillBg else Color.Transparent)
                            .clickable { viewModel.setFocusHubTab(tab) }
                            .testTag("focus_segment_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        when (activeSegment) {
            FocusHubTab.TUGAS -> UnifiedTasksSegment(
                state = state,
                viewModel = viewModel,
                modifier = Modifier.weight(1f)
            )
            FocusHubTab.POMODORO -> IntegratedPomodoroSegment(
                state = state,
                viewModel = viewModel,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnifiedTasksSegment(
    state: CMRState,
    viewModel: CMRViewModel,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    var previewImageUri by remember { mutableStateOf<String?>(null) }
    var filterKey by remember { mutableStateOf("Semua") }

    val courseNameById = remember(state.courses) {
        state.courses.associate { it.id to it.name }
    }

    val allEntries = remember(state.tasks, state.classAssignments, courseNameById) {
        val personal = state.tasks.map { t ->
            UnifiedTaskEntry(
                key = "p_${t.id}",
                id = t.id,
                title = t.title,
                description = t.description,
                date = t.date,
                time = t.time,
                label = t.label,
                priority = t.priority,
                done = t.done,
                isClassAssignment = false,
                imageUri = t.imageUri,
                subtasksDone = t.subtasks.count { it.done },
                subtasksTotal = t.subtasks.size,
                estimatedMinutes = t.estimatedMinutes,
                submissionUrl = t.submissionUrl,
                repeatRule = t.repeatRule
            )
        }
        val classTasks = state.classAssignments.map { a ->
            UnifiedTaskEntry(
                key = "c_${a.id}",
                id = a.id,
                title = a.title,
                description = a.description,
                date = a.dueDate,
                time = a.dueTime,
                label = courseNameById[a.courseId] ?: "Kelas",
                priority = a.priority,
                done = a.completed,
                isClassAssignment = true,
                courseId = a.courseId,
                imageUri = a.imageUri
            )
        }
        personal + classTasks
    }

    val priorityRank = mapOf("Tinggi" to 0, "Sedang" to 1, "Rendah" to 2)
    val displayedTasks = remember(allEntries, filterKey) {
        val filtered = when (filterKey) {
            "Aktif" -> allEntries.filter { !it.done }
            "Selesai" -> allEntries.filter { it.done }
            "Pribadi" -> allEntries.filter { !it.isClassAssignment }
            "Kelas" -> allEntries.filter { it.isClassAssignment }
            else -> allEntries
        }
        filtered.sortedWith(
            compareBy<UnifiedTaskEntry> { it.done }
                .thenBy { it.date }
                .thenBy { it.time }
                .thenBy { priorityRank[it.priority] ?: 1 }
        )
    }

    previewImageUri?.let { uri ->
        FullScreenPhotoPreviewDialog(
            imageUri = uri,
            title = "Foto Tugas",
            onDismiss = { previewImageUri = null },
            onError = { viewModel.showToast(it) }
        )
    }

    val lang = LocalAppLanguage.current
    val todayKey = remember { CMRDefaults.toDateKey() }
    val hasPriorityActive = remember(displayedTasks) {
        displayedTasks.any { !it.done && (it.priority.equals("Tinggi", true) || it.priority.equals("Sedang", true)) }
    }
    // Single shared draw-phase transition for all active High/Medium task cards (60fps!)
    val sharedPriorityPulse = if (hasPriorityActive) {
        val inf = rememberInfiniteTransition(label = "tasks_shared_prio_pulse")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1300, easing = LinearEasing), RepeatMode.Reverse),
            label = "tasks_prio_beacon"
        )
    } else null

    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .testTag("tasks_screen_container"),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 96.dp)
    ) {
        item(key = "task_filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val activeCount = allEntries.count { !it.done }
                val classCount = allEntries.count { it.isClassAssignment }
                val personalCount = allEntries.count { !it.isClassAssignment }
                val doneCount = allEntries.count { it.done }
                val filterActiveBg = cmrActivePillContainerColor()
                listOf(
                    "Semua" to "${tr("Semua", "All")} (${allEntries.size})",
                    "Aktif" to "${tr("Aktif", "Active")} ($activeCount)",
                    "Pribadi" to "${tr("Pribadi", "Personal")} ($personalCount)",
                    "Kelas" to "${tr("Kelas", "Class")} ($classCount)",
                    "Selesai" to "${tr("Selesai", "Done")} ($doneCount)"
                ).forEach { (key, label) ->
                    val isSelected = filterKey == key
                    Surface(
                        onClick = { filterKey = key },
                        shape = CircleShape,
                        color = if (isSelected) filterActiveBg else MaterialTheme.colorScheme.surface,
                        border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }

        if (displayedTasks.isEmpty()) {
            item(key = "tasks_empty") {
                CMRBentoCard(
                    shape = RoundedCornerShape(24.dp),
                    containerColor = cmrTintedCardColor(CMRCardTone.LAVENDER),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 22.dp)
                    ) {
                        CapybaraMascot(
                            mood = CapybaraMood.PEEK_HI,
                            size = 76.dp
                        )
                        Text(
                            text = if (allEntries.isEmpty()) {
                                tr("Belum ada tugas tercatat", "No tasks listed yet")
                            } else {
                                tr("Filter ini masih kosong", "No tasks in this filter")
                            },
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (allEntries.isEmpty()) {
                                tr("Tambahkan tugas pribadi atau dari tab Kelas agar ritme belajarmu rapi.", "Add a personal task or check your Class tab to keep your study flow organized.")
                            } else {
                                tr("Coba pilih filter lain atau tambahkan tugas baru di bawah.", "Try another filter or add a new task below.")
                            },
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            lineHeight = 17.sp
                        )
                    }
                }
            }
        } else {
            items(displayedTasks, key = { it.key }) { task ->
                val dismissState = rememberSwipeToDismissBoxState(
                    confirmValueChange = { value ->
                        if (value == SwipeToDismissBoxValue.StartToEnd) {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            if (task.isClassAssignment) {
                                viewModel.toggleClassAssignment(task.id)
                            } else {
                                viewModel.toggleTask(task.id)
                            }
                        }
                        false
                    }
                )
                val (prioBg, prioFg) = cmrPriorityColors(task.priority)
                val isHigh = !task.done && task.priority.equals("Tinggi", ignoreCase = true)
                val isMed = !task.done && task.priority.equals("Sedang", ignoreCase = true)
                val urgencyTag = remember(task.date, task.done, todayKey, lang) {
                    when {
                        task.done || task.date.isBlank() -> null
                        task.date < todayKey -> CMRLang.tr(lang, "Terlewat", "Overdue")
                        task.date == todayKey -> CMRLang.tr(lang, "Hari ini", "Today")
                        else -> null
                    }
                }
                val cardBorderColor = when {
                    task.done -> CMRMint.copy(alpha = 0.45f)
                    isHigh -> prioFg.copy(alpha = 0.55f)
                    isMed -> prioFg.copy(alpha = 0.30f)
                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.78f)
                }

                CMRBentoCard(
                    shape = RoundedCornerShape(22.dp),
                    borderColor = cardBorderColor,
                    shadowElevation = if (isHigh) 3.dp else 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SwipeToDismissBox(
                        state = dismissState,
                        enableDismissFromEndToStart = false,
                        backgroundContent = {
                            if (dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd || dismissState.targetValue != SwipeToDismissBoxValue.Settled) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(cmrMintAccent().copy(alpha = 0.18f))
                                        .padding(horizontal = 20.dp),
                                    contentAlignment = Alignment.CenterStart
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            tint = cmrMintAccent(),
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = if (task.done) tr("Buka kembali", "Reopen") else tr("Tandai selesai", "Mark done"),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = cmrMintAccent()
                                        )
                                    }
                                }
                            }
                        }
                    ) {
                        val isDarkCard = MaterialTheme.colorScheme.background == DarkBg
                        val cardGradient = when {
                            task.done -> if (isDarkCard) {
                                Brush.linearGradient(listOf(Color(0xFF1A1E30), Color(0xFF1F2438)))
                            } else {
                                Brush.linearGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF6F7FB)))
                            }
                            isHigh -> if (isDarkCard) {
                                Brush.linearGradient(listOf(Color(0xFF1F1A2C), Color(0xFF331826)))
                            } else {
                                Brush.linearGradient(listOf(Color(0xFFFFFFFF), Color(0xFFFFF1F4)))
                            }
                            isMed -> if (isDarkCard) {
                                Brush.linearGradient(listOf(Color(0xFF1E1D2E), Color(0xFF2E2418)))
                            } else {
                                Brush.linearGradient(listOf(Color(0xFFFFFFFF), Color(0xFFFFF8EA)))
                            }
                            else -> if (isDarkCard) {
                                Brush.linearGradient(listOf(Color(0xFF1A1F2E), Color(0xFF172826)))
                            } else {
                                Brush.linearGradient(listOf(Color(0xFFFFFFFF), Color(0xFFF1F9F6)))
                            }
                        }
                        val prettyDateText = remember(task.date, task.time, task.done, todayKey, lang) {
                            val shortDate = CMRDefaults.formatIndonesianDate(task.date, "EEE, d MMM").ifBlank { task.date }
                            when {
                                task.date == todayKey -> "${CMRLang.tr(lang, "Hari ini", "Today")}, ${task.time}"
                                !task.done && task.date.isNotBlank() && task.date < todayKey -> "${CMRLang.tr(lang, "Terlewat", "Overdue")} · $shortDate"
                                else -> "$shortDate · ${task.time}"
                            }
                        }
                        val isOverdue = !task.done && task.date.isNotBlank() && task.date < todayKey

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(MaterialTheme.colorScheme.surface)
                                .background(cardGradient)
                                .clickable {
                                    if (task.isClassAssignment && task.courseId != null) {
                                        viewModel.setSelectedCourse(task.courseId)
                                        viewModel.navigateToTab(MainTab.Kelas)
                                    } else {
                                        viewModel.openSheet(SheetType.Task, task.id)
                                    }
                                }
                        ) {
                            // Crafted Draw-Phase Ornaments: curved left priority ribbon + corner orbital arc + micro-sparkles
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val p = sharedPriorityPulse?.value ?: 0f
                                val stripeCol = if (task.done) CMRMint else prioFg
                                drawRoundRect(
                                    brush = Brush.verticalGradient(
                                        listOf(stripeCol.copy(alpha = 0.92f), stripeCol.copy(alpha = 0.45f))
                                    ),
                                    topLeft = Offset(0f, 14.dp.toPx()),
                                    size = androidx.compose.ui.geometry.Size(4.5.dp.toPx(), (size.height - 28.dp.toPx()).coerceAtLeast(18.dp.toPx())),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                                // Subtle corner geometric orbital ornament
                                val cornerCenter = Offset(size.width - 10.dp.toPx(), 10.dp.toPx())
                                drawCircle(
                                    color = stripeCol.copy(alpha = if (task.done) 0.05f else 0.09f),
                                    radius = 32.dp.toPx(),
                                    center = cornerCenter,
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                                )
                                drawCircle(
                                    color = stripeCol.copy(alpha = if (task.done) 0.04f else 0.06f),
                                    radius = 52.dp.toPx(),
                                    center = cornerCenter,
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 0.8.dp.toPx())
                                )
                                if (!task.done) {
                                    drawCircle(
                                        color = stripeCol.copy(alpha = if (isHigh) 0.25f + 0.35f * p else 0.22f),
                                        radius = 2.4.dp.toPx(),
                                        center = Offset(size.width - 28.dp.toPx(), 18.dp.toPx())
                                    )
                                }
                                if (isHigh) {
                                    drawCircle(
                                        brush = Brush.radialGradient(
                                            colors = listOf(prioFg.copy(alpha = 0.08f + 0.07f * p), Color.Transparent),
                                            center = Offset(size.width * 0.90f, size.height * 0.18f),
                                            radius = size.width * 0.36f
                                        ),
                                        radius = size.width * 0.36f,
                                        center = Offset(size.width * 0.90f, size.height * 0.18f)
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 18.dp, end = 16.dp, top = 15.dp, bottom = 14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Tier 1: Check Circle + Bold Readable Title + Priority Badge
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            if (task.isClassAssignment) {
                                                viewModel.toggleClassAssignment(task.id)
                                            } else {
                                                viewModel.toggleTask(task.id)
                                            }
                                        },
                                        shape = CircleShape,
                                        color = if (task.done) CMRMint else Color.Transparent,
                                        border = BorderStroke(
                                            width = if (task.done) 0.dp else 1.8.dp,
                                            color = if (task.done) CMRMint else if (isHigh) prioFg else MaterialTheme.colorScheme.outline
                                        ),
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(24.dp)
                                    ) {
                                        if (task.done) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.Default.Check,
                                                    contentDescription = "Selesai",
                                                    tint = Color.White,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                            }
                                        }
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = task.title,
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 15.5.sp,
                                            lineHeight = 20.sp,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None,
                                            color = if (task.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                        )
                                        if (task.description.isNotBlank()) {
                                            Text(
                                                text = task.description,
                                                fontSize = 12.sp,
                                                lineHeight = 16.5.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Surface(
                                        shape = CircleShape,
                                        color = prioBg,
                                        border = BorderStroke(0.8.dp, prioFg.copy(alpha = 0.24f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            if (isHigh || isMed) {
                                                Canvas(modifier = Modifier.size(7.dp)) {
                                                    val p = sharedPriorityPulse?.value ?: 0.5f
                                                    if (isHigh) {
                                                        drawCircle(
                                                            color = prioFg.copy(alpha = (0.45f * (1f - p)).coerceIn(0f, 0.45f)),
                                                            radius = size.minDimension * (0.45f + 0.55f * p)
                                                        )
                                                    }
                                                    drawCircle(
                                                        color = prioFg.copy(alpha = 0.72f + 0.28f * p),
                                                        radius = size.minDimension * 0.36f
                                                    )
                                                }
                                            }
                                            Text(
                                                text = CMRLang.priorityLabel(task.priority, lang),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = prioFg
                                            )
                                        }
                                    }
                                }

                                // Tier 2: Optional Subtasks Progress Strip & Thumbnail
                                if (task.subtasksTotal > 0 || task.imageUri != null) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(start = 34.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (task.subtasksTotal > 0) {
                                            val subRatio = (task.subtasksDone.toFloat() / task.subtasksTotal.toFloat()).coerceIn(0f, 1f)
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Text(
                                                        text = tr("Progres langkah", "Steps progress"),
                                                        fontSize = 10.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Text(
                                                        text = "${task.subtasksDone}/${task.subtasksTotal}",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.ExtraBold,
                                                        color = if (task.subtasksDone == task.subtasksTotal) CMRMint else prioFg
                                                    )
                                                }
                                                LinearProgressIndicator(
                                                    progress = { subRatio },
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(5.dp)
                                                        .clip(CircleShape),
                                                    color = if (task.subtasksDone == task.subtasksTotal) CMRMint else prioFg,
                                                    trackColor = MaterialTheme.colorScheme.surfaceVariant
                                                )
                                            }
                                        }
                                        if (task.imageUri != null) {
                                            AsyncImage(
                                                model = task.imageUri,
                                                contentDescription = tr("Lihat Foto Tugas", "View Task Photo"),
                                                modifier = Modifier
                                                    .size(44.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable { previewImageUri = task.imageUri }
                                                    .testTag("tasks_thumbnail_${task.id}"),
                                                contentScale = ContentScale.Crop
                                            )
                                        }
                                    }
                                }

                                HorizontalDivider(
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                                )

                                // Tier 3: Natural Schedule Copy + Category Pill + Crisp Focus CTA
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Schedule,
                                                contentDescription = null,
                                                tint = if (isOverdue) CMRDanger else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = prettyDateText,
                                                fontSize = 11.5.sp,
                                                fontWeight = if (isOverdue || task.date == todayKey) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isOverdue) CMRDanger else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Surface(
                                                shape = CircleShape,
                                                color = if (task.isClassAssignment) {
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                                }
                                            ) {
                                                Text(
                                                    text = if (task.isClassAssignment) "${tr("Kelas", "Class")} · ${task.label}" else task.label,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = if (task.isClassAssignment) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                            if (!task.isClassAssignment && task.estimatedMinutes > 0) {
                                                Text(
                                                    text = "${task.estimatedMinutes} ${tr("mnt", "min")}",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                    }

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (!task.submissionUrl.isNullOrBlank()) {
                                            val ctx = LocalContext.current
                                            Surface(
                                                onClick = { openExternalUrl(ctx, task.submissionUrl) { viewModel.showToast(it) } },
                                                shape = CircleShape,
                                                color = cmrSkyAccent().copy(alpha = 0.14f)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Icon(Icons.Default.Link, contentDescription = null, tint = cmrSkyAccent(), modifier = Modifier.size(13.dp))
                                                    Text(tr("Kumpul", "Submit"), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = cmrSkyAccent())
                                                }
                                            }
                                        }
                                        if (!task.done) {
                                            Surface(
                                                onClick = { viewModel.startFocusForTask(task.title, task.estimatedMinutes) },
                                                shape = CircleShape,
                                                color = cmrActivePillContainerColor()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.PlayArrow,
                                                        contentDescription = tr("Fokus pada tugas ini", "Focus on this task"),
                                                        tint = Color.White,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                    Text(
                                                        text = tr("Fokus", "Focus"),
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color.White
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "tasks_add_cta") {
            Spacer(modifier = Modifier.height(4.dp))
            Button(
                onClick = { viewModel.openSheet(SheetType.Task) },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("tasks_add_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = cmrActivePillContainerColor(),
                    contentColor = Color.White
                )
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(6.dp))
                Text(tr("Tambah tugas pribadi", "Add personal task"), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun IntegratedPomodoroSegment(
    state: CMRState,
    viewModel: CMRViewModel,
    modifier: Modifier = Modifier
) {
    val secondsLeft by viewModel.focusSecondsLeft.collectAsState()
    val isRunning by viewModel.focusRunning.collectAsState()
    val pomodoroPhase by viewModel.pomodoroPhase.collectAsState()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val today = CMRDefaults.toDateKey()

    val todayMinutes = state.studySessions.filter { it.date == today }.sumOf { it.minutes }
    val totalMinutes = state.studySessions.sumOf { it.minutes }
    val dailyGoal = state.studySchedule.dailyGoalMinutes.coerceAtLeast(15)
    val activeTrack = state.tracks.getOrNull(state.music.trackIndex) ?: state.tracks.firstOrNull()
    val rhythmSnapshot = remember(
        state.events,
        state.tasks,
        state.classAssignments,
        state.studySessions,
        state.sleepLogs,
        state.sleepSchedule,
        state.studySchedule,
        state.dailyMood,
        state.dailyMoodDate,
        today
    ) {
        RhythmEngine.computeSnapshot(state)
    }

    val quickFocusCandidates = remember(state.tasks, state.classAssignments) {
        (state.tasks.filter { !it.done }.map { it.title } +
            state.classAssignments.filter { !it.completed }.map { it.title })
            .distinct()
            .take(5)
    }

    var showWheelPickerDialog by remember { mutableStateOf(false) }
    var insightsTab by remember { mutableIntStateOf(0) } // 0 = Statistik, 1 = Riwayat

    if (showWheelPickerDialog) {
        val curHours = (secondsLeft / 3600).coerceIn(0, 12)
        val curMins = ((secondsLeft % 3600) / 60).coerceIn(0, 59)
        ScrollWheelDurationDialog(
            initialHours = curHours,
            initialMinutes = curMins,
            onDismiss = { showWheelPickerDialog = false },
            onApply = { h, m ->
                viewModel.setFreeTimerDuration(h, m)
                showWheelPickerDialog = false
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxWidth()
            .testTag("study_screen_scroll"),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 90.dp)
    ) {
        // Quick task selector strip for Pomodoro
        if (quickFocusCandidates.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = tr("Fokus pada tugas:", "Focus on task:"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        quickFocusCandidates.forEach { title ->
                            val selected = state.studySchedule.linkedTaskTitle == title
                            Surface(
                                onClick = {
                                    if (selected) viewModel.clearLinkedFocusTask()
                                    else viewModel.startFocusForTask(title)
                                },
                                shape = CircleShape,
                                color = if (selected) cmrActivePillContainerColor() else MaterialTheme.colorScheme.surface,
                                border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Text(
                                    text = title.take(26),
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // #SOFTDAY-Inspired Calm Pastel Pomodoro Hero Card with Breathing Capi
        item {
            val isDark = MaterialTheme.colorScheme.background == DarkBg
            val isBreak = pomodoroPhase == PomodoroPhase.BREAK
            val activeSubject = state.studySchedule.linkedTaskTitle?.takeIf { it.isNotBlank() }
                ?: state.studySchedule.subject

            val maxSec = ((if (isBreak) state.studySchedule.breakMinutes else state.studySchedule.focusMinutes).coerceAtLeast(1) * 60).toFloat()
            val progress = if (maxSec > 0) ((maxSec - secondsLeft) / maxSec).coerceIn(0f, 1f) else 0f

            // Dynamic Capi mood reacting to user's live focus activity and phase
            val capiMood = when {
                isBreak -> CapybaraMood.DUCK_ON_HEAD
                !isRunning && progress > 0.02f -> CapybaraMood.LOADING_TIRED
                !isRunning -> CapybaraMood.PEEK_HI
                progress >= 0.80f -> CapybaraMood.HAPPY_SPARKLE
                else -> CapybaraMood.FOCUS_MUSIC
            }
            val capiStatusLabel = when {
                isBreak -> tr("Istirahat santai bersama Capi", "Chill break with Capi")
                !isRunning && progress > 0.02f -> tr("Dijeda sejenak · siap lanjut?", "Paused for a breath · ready?")
                !isRunning -> tr("Capi siap menemani fokusmu", "Capi is ready to focus with you")
                progress >= 0.80f -> tr("Sebentar lagi selesai, semangat!", "Almost there, keep going!")
                else -> tr("Fokus berjalan tenang", "Locked in deep focus")
            }

            // Gentle living breathing halo animation (read inside graphicsLayer only -> 0 recompositions/sec)
            val breathInf = rememberInfiniteTransition(label = "softday_breath")
            val breathScaleState = breathInf.animateFloat(
                initialValue = if (isRunning) 0.92f else 0.96f,
                targetValue = if (isRunning) 1.09f else 1.04f,
                animationSpec = infiniteRepeatable(
                    animation = tween(if (isRunning) 2400 else 3400, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "breath_scale"
            )
            val mascotFloatYState = breathInf.animateFloat(
                initialValue = -3f,
                targetValue = 3f,
                animationSpec = infiniteRepeatable(
                    animation = tween(2200, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "mascot_float"
            )

            val primaryTextColor = if (isDark) Color.White else CMRObsidian
            val mutedTextColor = if (isDark) Color.White.copy(alpha = 0.76f) else CMRObsidian.copy(alpha = 0.68f)
            val heroBgBrush = if (isDark) SoftDayPomodoroDarkGradient else SoftDayPomodoroGradient
            val isPomodoroEnabled = state.studySchedule.breakMinutes > 0

            Surface(
                shape = RoundedCornerShape(30.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.9f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(10.dp, RoundedCornerShape(30.dp), spotColor = CMRPrimaryPurple.copy(alpha = 0.14f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(heroBgBrush)
                ) {
                    // SoftDay floating cloud/glow pastel orbs
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val w = size.width
                        val h = size.height
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    (if (isDark) CMRPrimaryPurple else Color(0xFFFFD8C2)).copy(alpha = if (isDark) 0.24f else 0.55f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.20f, h * 0.28f),
                                radius = w * 0.50f
                            ),
                            radius = w * 0.50f,
                            center = Offset(w * 0.20f, h * 0.28f)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    (if (isDark) CMRPrimary else Color(0xFFD9CCFF)).copy(alpha = if (isDark) 0.22f else 0.52f),
                                    Color.Transparent
                                ),
                                center = Offset(w * 0.82f, h * 0.34f),
                                radius = w * 0.48f
                            ),
                            radius = w * 0.48f,
                            center = Offset(w * 0.82f, h * 0.34f)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Clean Top Row: Subtle Mode Badge on Left + Mode Zen Pill on Right
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.78f),
                                border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.14f) else Color.White)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    isBreak -> cmrAmberAccent()
                                                    isPomodoroEnabled -> cmrPrimaryAccent()
                                                    else -> cmrMintAccent()
                                                }
                                            )
                                    )
                                    Text(
                                        text = when {
                                            isBreak -> tr("Sesi Jeda", "Break Time")
                                            isPomodoroEnabled -> "Pomodoro"
                                            else -> tr("Timer Bebas", "Free Timer")
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = primaryTextColor
                                    )
                                }
                            }

                            Surface(
                                onClick = { viewModel.setZenFocusMode(true) },
                                shape = CircleShape,
                                color = if (isDark) CMRPrimaryLight.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.90f),
                                border = BorderStroke(
                                    1.dp,
                                    if (isDark) CMRPrimaryLight.copy(alpha = 0.50f) else Color(0xFFE1D6FF)
                                ),
                                modifier = Modifier.testTag("open_zen_focus_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Fullscreen,
                                        contentDescription = tr("Mode Zen Penuh", "Zen Fullscreen"),
                                        tint = if (isDark) Color.White else CMRPrimary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = tr("Mode Zen", "Zen Mode"),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isDark) Color.White else CMRPrimary
                                    )
                                }
                            }
                        }

                        // Compact Pomodoro Switch Bar (Pomodoro 25m <-> Free Timer 00:00)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.72f),
                            border = BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.12f) else Color.White),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (isPomodoroEnabled) Icons.Default.Loop else Icons.Default.Timer,
                                        contentDescription = null,
                                        tint = if (isPomodoroEnabled) cmrPrimaryAccent() else cmrMintAccent(),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Column {
                                        Text(
                                            text = if (isPomodoroEnabled) {
                                                tr("Mode Pomodoro", "Pomodoro Mode")
                                            } else {
                                                tr("Mode Timer Bebas", "Free Timer Mode")
                                            },
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = primaryTextColor
                                        )
                                        Text(
                                            text = if (isPomodoroEnabled) {
                                                tr("Standar 25 menit fokus · 5 menit jeda", "Standard 25m focus · 5m break")
                                            } else {
                                                tr("Ketuk angka waktu untuk atur jam & menit", "Tap the time below to scroll hours & mins")
                                            },
                                            fontSize = 10.sp,
                                            color = mutedTextColor
                                        )
                                    }
                                }
                                Switch(
                                    checked = isPomodoroEnabled,
                                    onCheckedChange = { enablePomo ->
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        if (enablePomo) {
                                            viewModel.enableStandardPomodoroMode()
                                        } else {
                                            viewModel.enableFreeTimerZeroMode()
                                        }
                                    },
                                    modifier = Modifier.testTag("pomodoro_mode_switch")
                                )
                            }
                        }

                        // SoftDay Centerpiece: Luminous Breathing Halo Ring + Animated Reactive Capi Mascot
                        Box(
                            modifier = Modifier
                                .size(152.dp)
                                .padding(top = 2.dp)
                                .clickable { viewModel.setZenFocusMode(true) },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(146.dp)
                                    .graphicsLayer {
                                        scaleX = breathScaleState.value
                                        scaleY = breathScaleState.value
                                    }
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(
                                                (if (isBreak) Color(0xFFFFD8A8) else Color(0xFFC9B8FF)).copy(alpha = if (isDark) 0.36f else 0.58f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )
                            Surface(
                                shape = CircleShape,
                                color = if (isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.82f),
                                border = BorderStroke(
                                    2.dp,
                                    if (isDark) Color.White.copy(alpha = 0.24f) else Color.White
                                ),
                                modifier = Modifier
                                    .size(122.dp)
                                    .graphicsLayer { translationY = mascotFloatYState.value }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    CapybaraMascot(
                                        mood = capiMood,
                                        size = 114.dp
                                    )
                                }
                            }
                        }

                        // Live Capi Expression Status Pill
                        Surface(
                            shape = CircleShape,
                            color = if (isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.76f)
                        ) {
                            Text(
                                text = capiStatusLabel,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = mutedTextColor,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }

                        // Subject + Interactive Giant Crisp Countdown (Clickable to Scroll Hours & Minutes in Free Timer Mode!)
                        val canTapTime = !isPomodoroEnabled && !isRunning
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (isBreak) {
                                    tr("Tarik napas pelan & rehat", "Breathe in slowly & recharge")
                                } else {
                                    activeSubject
                                },
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )

                            Surface(
                                onClick = { if (canTapTime) showWheelPickerDialog = true },
                                enabled = canTapTime,
                                shape = RoundedCornerShape(22.dp),
                                color = if (canTapTime) {
                                    if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.74f)
                                } else Color.Transparent,
                                border = if (canTapTime) {
                                    BorderStroke(1.2.dp, cmrPrimaryAccent().copy(alpha = 0.42f))
                                } else null,
                                modifier = Modifier.testTag("focus_timer_display_tap")
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(
                                        horizontal = if (canTapTime) 22.dp else 4.dp,
                                        vertical = if (canTapTime) 8.dp else 0.dp
                                    )
                                ) {
                                    Text(
                                        text = CMRDefaults.formatSecondsToTime(secondsLeft),
                                        fontSize = if (secondsLeft >= 3600) 44.sp else 52.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = primaryTextColor,
                                        style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum")
                                    )
                                    if (canTapTime) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.UnfoldMore,
                                                contentDescription = null,
                                                tint = cmrPrimaryAccent(),
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = tr("Ketuk untuk atur jam & menit", "Tap to scroll hours & minutes"),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = cmrPrimaryAccent()
                                            )
                                        }
                                    }
                                }
                            }

                            if (!canTapTime) {
                                Text(
                                    text = tr("Waktu tersisa", "Time remaining"),
                                    fontSize = 11.5.sp,
                                    color = mutedTextColor
                                )
                            }
                        }

                        LinearProgressIndicator(
                            progress = { if (secondsLeft <= 0 && !isRunning) 0f else progress },
                            modifier = Modifier
                                .fillMaxWidth(0.88f)
                                .height(6.dp)
                                .clip(CircleShape),
                            color = if (isBreak) cmrAmberAccent() else cmrPrimaryAccent(),
                            trackColor = if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.78f)
                        )

                        // SoftDay Signature 2-Button Pill Control Row (Starting launches calm Zen Mode!)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    if (!isRunning && secondsLeft <= 0) {
                                        showWheelPickerDialog = true
                                    } else {
                                        val startingNow = !isRunning
                                        viewModel.toggleFocusRunning()
                                        if (startingNow) {
                                            viewModel.setZenFocusMode(true)
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("focus_toggle_button"),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = cmrActivePillContainerColor(),
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        isRunning -> tr("Jeda", "Pause")
                                        isBreak -> tr("Mulai Rehat", "Start Break")
                                        else -> tr("Mulai Zen", "Start Zen")
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            OutlinedButton(
                                onClick = { viewModel.finishFocusSession() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("focus_finish_button"),
                                shape = CircleShape,
                                border = BorderStroke(1.2.dp, primaryTextColor.copy(alpha = 0.3f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = if (isDark) Color.Transparent else Color.White.copy(alpha = 0.6f),
                                    contentColor = primaryTextColor
                                )
                            ) {
                                Text(
                                    text = if (isBreak) tr("Lewati", "Skip break") else tr("Akhiri sesi", "End session"),
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        TextButton(onClick = { viewModel.openSheet(SheetType.FocusSchedule) }) {
                            Text(
                                text = tr(
                                    "Atur durasi & target harian (${dailyGoal}m)",
                                    "Adjust timer & daily goal (${dailyGoal}m)"
                                ),
                                color = mutedTextColor,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        // Inline Focus Music Bar (Bridges Pomodoro & Local Music Player)
        item {
            CMRBentoCard(
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Headphones, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeTrack?.title ?: tr("Musik Fokus", "Focus Music"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (activeTrack != null) {
                                "${activeTrack.artist} · ${state.tracks.size} ${tr("lagu", "tracks")}"
                            } else {
                                tr("Tambahkan lagu lokal pengiring belajar", "Add local study music tracks")
                            },
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (activeTrack != null) {
                        IconButton(onClick = { viewModel.togglePlayPause() }) {
                            Icon(
                                imageVector = if (state.music.isPlaying) Icons.Default.PauseCircle else Icons.Default.PlayCircle,
                                contentDescription = if (state.music.isPlaying) tr("Jeda musik", "Pause music") else tr("Putar musik", "Play music"),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        IconButton(onClick = { viewModel.nextTrack(1) }) {
                            Icon(Icons.Default.SkipNext, contentDescription = tr("Berikutnya", "Next"))
                        }
                    } else {
                        TextButton(onClick = { viewModel.navigateToSub(SubRoute.Musik) }) {
                            Text(tr("Pilih", "Pick"), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Clean Uncluttered Tabbed Insights & History Switcher (Statistik | Riwayat)
        item {
            val activePillBg = cmrActivePillContainerColor()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                CMRBentoCard(
                    shape = CircleShape,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(modifier = Modifier.padding(4.dp)) {
                        listOf(
                            0 to tr("Statistik Fokus", "Focus Insights"),
                            1 to "${tr("Riwayat", "History")} (${state.studySessions.size})"
                        ).forEach { (idx, label) ->
                            val selected = insightsTab == idx
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) activePillBg else Color.Transparent)
                                    .clickable { insightsTab = idx },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        if (insightsTab == 0) {
            // Upgraded High-Craft Focus KPI Bento Cards (Today Radial Goal Ring + Total Sessions)
            item {
                val isDarkStats = MaterialTheme.colorScheme.background == DarkBg
                val goalProgress = (todayMinutes.toFloat() / dailyGoal.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                val goalPct = (goalProgress * 100).toInt()
                val primaryAcc = cmrPrimaryAccent()
                val amberAcc = cmrAmberAccent()
                val mintAcc = cmrMintAccent()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Card 1: Today's Focus Goal with Radial Progress Gauge
                    CMRBentoCard(
                        shape = RoundedCornerShape(24.dp),
                        containerColor = cmrTintedCardColor(CMRCardTone.LAVENDER),
                        borderColor = if (isDarkStats) primaryAcc.copy(alpha = 0.28f) else Color.White,
                        shadowElevation = if (isDarkStats) 1.dp else 3.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                drawCircle(
                                    color = (if (isDarkStats) primaryAcc else Color.White).copy(alpha = if (isDarkStats) 0.12f else 0.55f),
                                    radius = size.width * 0.42f,
                                    center = Offset(size.width * 0.92f, size.height * 0.10f)
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = tr("Fokus Hari Ini", "Today's Focus"),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Box(
                                        modifier = Modifier.size(38.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                            val stroke = 4.dp.toPx()
                                            val pad = stroke / 2f
                                            val sz = androidx.compose.ui.geometry.Size(size.width - stroke, size.height - stroke)
                                            drawArc(
                                                color = primaryAcc.copy(alpha = 0.18f),
                                                startAngle = -90f,
                                                sweepAngle = 360f,
                                                useCenter = false,
                                                topLeft = Offset(pad, pad),
                                                size = sz,
                                                style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                                            )
                                            drawArc(
                                                color = if (goalProgress >= 1f) mintAcc else primaryAcc,
                                                startAngle = -90f,
                                                sweepAngle = (360f * goalProgress).coerceAtLeast(10f),
                                                useCenter = false,
                                                topLeft = Offset(pad, pad),
                                                size = sz,
                                                style = androidx.compose.ui.graphics.drawscope.Stroke(stroke, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                                            )
                                        }
                                        Text(
                                            text = "$goalPct%",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (goalProgress >= 1f) mintAcc else primaryAcc
                                        )
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.Bottom,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = "$todayMinutes",
                                            fontSize = 26.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum")
                                        )
                                        Text(
                                            text = "/ ${dailyGoal} ${tr("mnt", "min")}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(bottom = 4.dp)
                                        )
                                    }
                                    Text(
                                        text = if (todayMinutes >= dailyGoal) {
                                            tr("Target harian tercapai!", "Daily goal achieved!")
                                        } else {
                                            tr("Sisa ${(dailyGoal - todayMinutes).coerceAtLeast(0)} mnt lagi", "${(dailyGoal - todayMinutes).coerceAtLeast(0)} min left today")
                                        },
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = if (todayMinutes >= dailyGoal) mintAcc else primaryAcc
                                    )
                                }
                            }
                        }
                    }

                    // Card 2: Total Focus Volume & Completed Sessions
                    CMRBentoCard(
                        shape = RoundedCornerShape(24.dp),
                        containerColor = cmrTintedCardColor(CMRCardTone.PEACH),
                        borderColor = if (isDarkStats) amberAcc.copy(alpha = 0.28f) else Color.White,
                        shadowElevation = if (isDarkStats) 1.dp else 3.dp,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                drawCircle(
                                    color = (if (isDarkStats) amberAcc else Color.White).copy(alpha = if (isDarkStats) 0.12f else 0.55f),
                                    radius = size.width * 0.40f,
                                    center = Offset(size.width * 0.90f, size.height * 0.14f)
                                )
                            }
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = tr("Total Fokus", "Total Focus"),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = amberAcc.copy(alpha = 0.16f),
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.LocalFireDepartment,
                                                contentDescription = null,
                                                tint = amberAcc,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                }

                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.Bottom,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = if (totalMinutes >= 60) {
                                                "${totalMinutes / 60}${tr("j", "h")} ${totalMinutes % 60}${tr("m", "m")}"
                                            } else {
                                                "$totalMinutes"
                                            },
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            style = MaterialTheme.typography.headlineSmall.copy(fontFeatureSettings = "tnum")
                                        )
                                        if (totalMinutes < 60) {
                                            Text(
                                                text = tr("mnt", "min"),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(bottom = 3.dp)
                                            )
                                        }
                                    }
                                    Text(
                                        text = "${state.studySessions.size} ${tr("sesi selesai", "sessions done")}",
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = amberAcc
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                WeeklyRhythmChartCard(
                    snapshot = rhythmSnapshot,
                    dailyGoalMinutes = dailyGoal,
                    compact = false,
                    onShareDigest = {
                        val digest = RhythmEngine.buildWeeklyDigestText(
                            snapshot = rhythmSnapshot,
                            userName = state.userName,
                            dailyGoalMinutes = dailyGoal
                        )
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Ringkasan Ritme Mingguan")
                            putExtra(Intent.EXTRA_TEXT, digest)
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(sendIntent, "Bagikan Ringkasan Ritme"))
                        }.onFailure {
                            viewModel.showToast("Tidak ada aplikasi berbagi yang tersedia")
                        }
                    }
                )
            }
        } else {
            // Spacious Unified Session History Card
            item {
                val lang = LocalAppLanguage.current
                val recentSessions = state.studySessions.takeLast(8).reversed()
                CMRBentoCard(
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr("Riwayat Sesi Terbaru", "Recent Focus Sessions"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            if (state.studySessions.isNotEmpty()) {
                                TextButton(
                                    onClick = { viewModel.resetStudySessions() },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp), tint = cmrDangerAccent())
                                    Spacer(Modifier.width(4.dp))
                                    Text(tr("Reset", "Reset"), fontSize = 11.5.sp, color = cmrDangerAccent(), fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        if (recentSessions.isEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 18.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CapybaraMascot(mood = CapybaraMood.PEEK_HI, size = 68.dp, animated = false)
                                Text(
                                    text = tr("Belum ada sesi fokus tercatat", "No focus sessions yet"),
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = tr("Selesaikan sesi pertamamu dan riwayatnya akan muncul rapi di sini.", "Complete your first session and it will appear cleanly here."),
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        } else {
                            recentSessions.forEachIndexed { idx, session ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = cmrMintAccent().copy(alpha = 0.14f),
                                        modifier = Modifier.size(38.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.CheckCircle,
                                                contentDescription = null,
                                                tint = cmrMintAccent(),
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = session.subject,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = CMRLang.formatDateKey(session.date, lang),
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        shape = CircleShape,
                                        color = cmrPrimaryAccent().copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = "${session.minutes} ${tr("mnt", "min")}",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = cmrPrimaryAccent(),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                                if (idx < recentSessions.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScrollWheelDurationDialog(
    initialHours: Int,
    initialMinutes: Int,
    onDismiss: () -> Unit,
    onApply: (hours: Int, minutes: Int) -> Unit
) {
    val hoursRange = remember { (0..12).toList() }
    val minutesRange = remember { (0..59).toList() }
    var selectedHours by remember { mutableIntStateOf(initialHours.coerceIn(0, 12)) }
    var selectedMinutes by remember { mutableIntStateOf(initialMinutes.coerceIn(0, 59)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = tr("Atur Durasi Belajar", "Set Study Duration"),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp
                )
                Text(
                    text = tr("Geser ke atas atau bawah untuk memilih jam dan menit", "Scroll up or down to pick hours and minutes"),
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live Selected Preview Pill
                Surface(
                    shape = CircleShape,
                    color = cmrPrimaryAccent().copy(alpha = 0.14f)
                ) {
                    Text(
                        text = String.format(java.util.Locale.US, "%02d : %02d", selectedHours, selectedMinutes) +
                            " (${if (selectedHours > 0) "${selectedHours}${tr("j", "h")} " else ""}${selectedMinutes}${tr("m", "m")})",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = cmrPrimaryAccent(),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                // Dual Vertical Snap-Scroll Wheel Picker (Jam : Menit)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = tr("Jam", "Hours"),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        VerticalNumberWheel(
                            values = hoursRange,
                            initialValue = selectedHours,
                            onValueChanged = { selectedHours = it },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    Text(
                        text = ":",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = cmrPrimaryAccent(),
                        modifier = Modifier.padding(top = 20.dp, start = 4.dp, end = 4.dp)
                    )

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = tr("Menit", "Minutes"),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(6.dp))
                        VerticalNumberWheel(
                            values = minutesRange,
                            initialValue = selectedMinutes,
                            onValueChanged = { selectedMinutes = it },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(selectedHours, selectedMinutes) },
                enabled = selectedHours > 0 || selectedMinutes > 0,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = cmrActivePillContainerColor(),
                    contentColor = Color.White
                )
            ) {
                Text(tr("Terapkan", "Apply"), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Batal", "Cancel"))
            }
        }
    )
}

@Composable
private fun VerticalNumberWheel(
    values: List<Int>,
    initialValue: Int,
    onValueChanged: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val itemHeight = 44.dp
    val initialIdx = values.indexOf(initialValue).coerceAtLeast(0)
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = initialIdx)
    val snapFling = rememberSnapFlingBehavior(lazyListState = listState)
    val haptic = LocalHapticFeedback.current

    val centerIndex by remember {
        derivedStateOf {
            val first = listState.firstVisibleItemIndex
            val offset = listState.firstVisibleItemScrollOffset
            val idx = if (offset > 50) first + 1 else first
            idx.coerceIn(0, values.lastIndex)
        }
    }

    LaunchedEffect(centerIndex) {
        val v = values.getOrNull(centerIndex) ?: return@LaunchedEffect
        onValueChanged(v)
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
    }

    Box(
        modifier = modifier.height(itemHeight * 3),
        contentAlignment = Alignment.Center
    ) {
        // Center Selection Highlight Pill
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = cmrPrimaryAccent().copy(alpha = 0.14f),
            border = BorderStroke(1.dp, cmrPrimaryAccent().copy(alpha = 0.35f)),
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .height(itemHeight)
        ) {}

        LazyColumn(
            state = listState,
            flingBehavior = snapFling,
            contentPadding = PaddingValues(vertical = itemHeight),
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxSize()
        ) {
            items(values.size) { index ->
                val isCenter = index == centerIndex
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(itemHeight),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = String.format(java.util.Locale.US, "%02d", values[index]),
                        fontSize = if (isCenter) 24.sp else 17.sp,
                        fontWeight = if (isCenter) FontWeight.ExtraBold else FontWeight.Medium,
                        color = if (isCenter) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum")
                    )
                }
            }
        }
    }
}
