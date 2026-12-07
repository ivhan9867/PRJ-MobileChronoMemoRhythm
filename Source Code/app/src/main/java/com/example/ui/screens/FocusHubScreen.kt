package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.example.data.CMRDefaults
import com.example.model.*
import com.example.ui.components.CMRBentoCard
import com.example.ui.components.FullScreenPhotoPreviewDialog
import com.example.ui.components.WeeklyRhythmChartCard
import com.example.ui.components.cmrActivePillContainerColor
import com.example.ui.components.cmrPriorityColors
import com.example.ui.theme.CMRLimeMint
import com.example.ui.theme.CMRMint
import com.example.ui.theme.CMRObsidian
import com.example.ui.theme.CMRPrimary
import com.example.ui.theme.ObsidianHeroGradient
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
    val imageUri: String? = null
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
                text = "Fokus",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = "Satukan daftar tugas dan sesi Pomodoro dalam satu alur.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // High-contrast Capsule Segmented Switcher: Tugas | Pomodoro
        val activePillBg = cmrActivePillContainerColor()
        CMRBentoCard(
            shape = CircleShape,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(5.dp)) {
                FocusHubTab.entries.forEach { tab ->
                    val selected = activeSegment == tab
                    val activeTasksCount = state.tasks.count { !it.done } + state.classAssignments.count { !it.completed }
                    val label = when (tab) {
                        FocusHubTab.TUGAS -> "Tugas ($activeTasksCount)"
                        FocusHubTab.POMODORO -> "Pomodoro"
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
                imageUri = t.imageUri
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

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("tasks_screen_container"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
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
            listOf(
                "Semua" to "Semua (${allEntries.size})",
                "Aktif" to "Aktif ($activeCount)",
                "Pribadi" to "Pribadi ($personalCount)",
                "Kelas" to "Kelas ($classCount)",
                "Selesai" to "Selesai ($doneCount)"
            ).forEach { (key, label) ->
                FilterChip(
                    selected = filterKey == key,
                    onClick = { filterKey = key },
                    label = { Text(label, fontSize = 12.sp) },
                    shape = RoundedCornerShape(20.dp)
                )
            }
        }

        CMRBentoCard(
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (displayedTasks.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.TaskAlt,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = if (allEntries.isEmpty()) "Belum ada tugas pribadi maupun tugas kelas." else "Tidak ada tugas pada filter ini.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 13.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 72.dp)
                ) {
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
                        SwipeToDismissBox(
                            state = dismissState,
                            enableDismissFromEndToStart = false,
                            backgroundContent = {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(CMRMint.copy(alpha = 0.16f))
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
                                            tint = CMRMint,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = if (task.done) "Buka kembali" else "Tandai selesai",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = CMRMint
                                        )
                                    }
                                }
                            }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surface)
                                    .clickable {
                                        if (task.isClassAssignment && task.courseId != null) {
                                            viewModel.setSelectedCourse(task.courseId)
                                            viewModel.navigateToTab(MainTab.Kelas)
                                        } else {
                                            viewModel.openSheet(SheetType.Task, task.id)
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                IconButton(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        if (task.isClassAssignment) {
                                            viewModel.toggleClassAssignment(task.id)
                                        } else {
                                            viewModel.toggleTask(task.id)
                                        }
                                    },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = if (task.done) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                                        contentDescription = if (task.done) "Selesai" else "Belum selesai",
                                        tint = if (task.done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = task.title,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None,
                                            color = if (task.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (task.isClassAssignment) {
                                            Surface(
                                                shape = RoundedCornerShape(5.dp),
                                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                            ) {
                                                Text(
                                                    text = "Kelas",
                                                    fontSize = 9.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        text = "${task.date} · ${task.time} · ${task.label}",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (!task.done) {
                                    IconButton(
                                        onClick = { viewModel.startFocusForTask(task.title) },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayCircleOutline,
                                            contentDescription = "Fokus pada tugas ini",
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }

                                if (task.imageUri != null) {
                                    AsyncImage(
                                        model = task.imageUri,
                                        contentDescription = "Lihat Foto Tugas",
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { previewImageUri = task.imageUri }
                                            .testTag("tasks_thumbnail_${task.id}"),
                                        contentScale = ContentScale.Crop
                                    )
                                }

                                val (prioBg, prioFg) = cmrPriorityColors(task.priority)
                                Surface(
                                    shape = CircleShape,
                                    color = prioBg
                                ) {
                                    Text(
                                        text = task.priority,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = prioFg,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    }
                }
            }
        }

        Button(
            onClick = { viewModel.openSheet(SheetType.Task) },
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("tasks_add_button"),
            colors = ButtonDefaults.buttonColors(containerColor = cmrActivePillContainerColor())
        ) {
            Icon(Icons.Default.Add, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text("Tambah tugas pribadi", fontWeight = FontWeight.SemiBold)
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
                        text = "Fokus pada tugas:",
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
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    if (selected) viewModel.clearLinkedFocusTask()
                                    else viewModel.startFocusForTask(title)
                                },
                                label = {
                                    Text(
                                        text = title.take(26),
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        // Main High-Contrast Obsidian Pomodoro Hero Card (Matches Home Obsidian Aesthetic)
        item {
            val isBreak = pomodoroPhase == PomodoroPhase.BREAK
            val activeSubject = state.studySchedule.linkedTaskTitle?.takeIf { it.isNotBlank() }
                ?: state.studySchedule.subject
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(14.dp, RoundedCornerShape(26.dp))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianHeroGradient)
                        .padding(22.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    onClick = { viewModel.switchPomodoroPhase(PomodoroPhase.FOCUS) },
                                    shape = CircleShape,
                                    color = if (!isBreak) CMRLimeMint else Color.White.copy(alpha = 0.12f)
                                ) {
                                    Text(
                                        text = "Fokus (${state.studySchedule.focusMinutes}m)",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (!isBreak) CMRObsidian else Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                                if (state.studySchedule.breakMinutes > 0) {
                                    Surface(
                                        onClick = { viewModel.switchPomodoroPhase(PomodoroPhase.BREAK) },
                                        shape = CircleShape,
                                        color = if (isBreak) Color(0xFFFBBF24) else Color.White.copy(alpha = 0.12f)
                                    ) {
                                        Text(
                                            text = "Jeda (${state.studySchedule.breakMinutes}m)",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isBreak) CMRObsidian else Color.White.copy(alpha = 0.85f),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }

                            Surface(
                                onClick = { viewModel.setZenFocusMode(true) },
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.14f),
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("open_zen_focus_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Fullscreen,
                                        contentDescription = "Mode Zen Penuh",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = if (isBreak) "WAKTU ISTIRAHAT" else "SESI FOKUS",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isBreak) Color(0xFFFBBF24) else CMRLimeMint,
                            letterSpacing = 1.2.sp
                        )
                        Text(
                            text = if (isBreak) "Rehat sejenak & minum air" else activeSubject,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = CMRDefaults.formatSecondsToTime(secondsLeft),
                            fontSize = 50.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum")
                        )

                        val maxSec = ((if (isBreak) state.studySchedule.breakMinutes else state.studySchedule.focusMinutes).coerceAtLeast(1) * 60).toFloat()
                        val progress = if (maxSec > 0) ((maxSec - secondsLeft) / maxSec).coerceIn(0f, 1f) else 0f
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(CircleShape),
                            color = if (isBreak) Color(0xFFFBBF24) else CMRLimeMint,
                            trackColor = Color.White.copy(alpha = 0.16f)
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.toggleFocusRunning()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("focus_toggle_button"),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = CMRObsidian
                                )
                            ) {
                                Icon(if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        isRunning -> "Jeda"
                                        isBreak -> "Mulai Rehat"
                                        else -> "Mulai Fokus"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            FilledTonalButton(
                                onClick = { viewModel.finishFocusSession() },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("focus_finish_button"),
                                shape = CircleShape,
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = Color.White.copy(alpha = 0.14f),
                                    contentColor = Color.White
                                )
                            ) {
                                Text(if (isBreak) "Lewati Rehat" else "Selesaikan", fontWeight = FontWeight.SemiBold)
                            }
                        }

                        TextButton(onClick = { viewModel.openSheet(SheetType.FocusSchedule) }) {
                            Text(
                                text = "Atur durasi & target harian (${dailyGoal}m)",
                                color = Color.White.copy(alpha = 0.78f),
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
                            text = activeTrack?.title ?: "Musik Fokus",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (activeTrack != null) {
                                "${activeTrack.artist} · ${state.tracks.size} lagu"
                            } else {
                                "Tambahkan lagu lokal pengiring belajar"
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
                                contentDescription = if (state.music.isPlaying) "Jeda musik" else "Putar musik",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                        IconButton(onClick = { viewModel.nextTrack(1) }) {
                            Icon(Icons.Default.SkipNext, contentDescription = "Berikutnya")
                        }
                    } else {
                        TextButton(onClick = { viewModel.navigateToSub(SubRoute.Musik) }) {
                            Text("Pilih", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // Daily Goal & Statistics
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Statistik fokus", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (state.studySessions.isNotEmpty()) {
                    TextButton(onClick = { viewModel.resetStudySessions() }) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(4.dp))
                        Text("Reset", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Hari ini", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$todayMinutes / ${dailyGoal}m", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Total (${state.studySessions.size} sesi)", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$totalMinutes m", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                    }
                }
            }
        }

        // Detailed 7-Day Rhythm Telemetry & 4-Pillar Score Breakdown + Share Digest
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
                        putExtra(Intent.EXTRA_SUBJECT, "Ringkasan Ritme Mingguan ChronoMemo")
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

        if (state.studySessions.isNotEmpty()) {
            item {
                Text("Riwayat sesi terbaru", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            items(state.studySessions.takeLast(5).reversed(), key = { it.id }) { session ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(session.subject, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                CMRDefaults.formatIndonesianDate(session.date),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${session.minutes} mnt",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                }
            }
        }
    }
}
