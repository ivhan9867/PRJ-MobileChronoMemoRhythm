package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import com.example.ui.components.CMRBentoCard
import com.example.ui.components.CMRCardTone
import com.example.ui.components.CapybaraMascot
import com.example.ui.components.CapybaraMood
import com.example.ui.components.FullScreenPhotoPreviewDialog
import com.example.ui.components.WeeklyRhythmChartCard
import com.example.ui.components.cmrActivePillContainerColor
import com.example.ui.components.cmrPriorityColors
import com.example.ui.components.cmrTintedCardColor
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
                            text = if (allEntries.isEmpty()) tr("Belum ada tugas pribadi maupun tugas kelas.", "No personal or class tasks yet.") else tr("Tidak ada tugas pada filter ini.", "No tasks match this filter."),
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
                                            text = if (task.done) tr("Buka kembali", "Reopen") else tr("Tandai selesai", "Mark done"),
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
                                val lang = LocalAppLanguage.current
                                Surface(
                                    shape = CircleShape,
                                    color = prioBg
                                ) {
                                    Text(
                                        text = CMRLang.priorityLabel(task.priority, lang),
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
            Text(tr("Tambah tugas pribadi", "Add personal task"), fontWeight = FontWeight.SemiBold)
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
            val lang = LocalAppLanguage.current
            val isDark = MaterialTheme.colorScheme.background == DarkBg
            val isBreak = pomodoroPhase == PomodoroPhase.BREAK
            val activeSubject = state.studySchedule.linkedTaskTitle?.takeIf { it.isNotBlank() }
                ?: state.studySchedule.subject
            val waterToday = if (state.waterDate == today) state.waterGlassesToday else 0
            val waterGoal = state.waterGoalGlasses.coerceIn(4, 16)
            val nextPrayerLabel = remember(
                state.prayerReminderEnabled,
                state.prayerCity,
                state.prayerLatitude,
                state.prayerLongitude,
                state.prayerUtcOffset,
                state.timezone,
                lang
            ) {
                if (!state.prayerReminderEnabled) null
                else {
                    val sched = PrayerTimesCalculator.calculateForState(state, java.util.Date())
                    val np = PrayerTimesCalculator.getNextPrayer(sched)
                    "${CMRLang.prayerName(np.name, lang)} ${np.timeHHmm}"
                }
            }

            // Gentle breathing halo animation when timer is running
            val breathScale = if (isRunning) {
                val inf = rememberInfiniteTransition(label = "softday_breath")
                inf.animateFloat(
                    initialValue = 0.93f,
                    targetValue = 1.07f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(2600, easing = FastOutSlowInEasing),
                        repeatMode = RepeatMode.Reverse
                    ),
                    label = "breath_scale"
                ).value
            } else 1f

            val primaryTextColor = if (isDark) Color.White else CMRObsidian
            val mutedTextColor = if (isDark) Color.White.copy(alpha = 0.72f) else CMRObsidian.copy(alpha = 0.65f)
            val heroBgBrush = if (isDark) SoftDayPomodoroDarkGradient else SoftDayPomodoroGradient

            Surface(
                shape = RoundedCornerShape(30.dp),
                color = Color.Transparent,
                border = BorderStroke(
                    1.dp,
                    if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.9f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(12.dp, RoundedCornerShape(30.dp), spotColor = CMRPrimaryPurple.copy(alpha = 0.16f))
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
                        // Top Row: Phase Switcher Pills + Zen Fullscreen Button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Surface(
                                    onClick = { viewModel.switchPomodoroPhase(PomodoroPhase.FOCUS) },
                                    shape = CircleShape,
                                    color = if (!isBreak) {
                                        if (isDark) CMRPrimary else Color(0xFFE7DFFF)
                                    } else {
                                        if (isDark) Color.White.copy(alpha = 0.1f) else Color.White.copy(alpha = 0.65f)
                                    }
                                ) {
                                    Text(
                                        text = "${tr("Fokus", "Focus")} · ${state.studySchedule.focusMinutes}m",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (!isBreak) {
                                            if (isDark) Color.White else CMRPrimary
                                        } else mutedTextColor,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                                if (state.studySchedule.breakMinutes > 0) {
                                    Surface(
                                        onClick = { viewModel.switchPomodoroPhase(PomodoroPhase.BREAK) },
                                        shape = CircleShape,
                                        color = if (isBreak) {
                                            if (isDark) CMRAmber else PastelSunnyBg
                                        } else {
                                            if (isDark) Color.White.copy(alpha = 0.1f) else Color.White.copy(alpha = 0.65f)
                                        }
                                    ) {
                                        Text(
                                            text = "${tr("Jeda", "Reset")} · ${state.studySchedule.breakMinutes}m",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isBreak) {
                                                if (isDark) CMRObsidian else CMRAmber
                                            } else mutedTextColor,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }

                            Surface(
                                onClick = { viewModel.setZenFocusMode(true) },
                                shape = CircleShape,
                                color = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.85f),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .size(38.dp)
                                    .testTag("open_zen_focus_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Fullscreen,
                                        contentDescription = tr("Mode Zen Penuh", "Zen Fullscreen"),
                                        tint = primaryTextColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        // SoftDay Centerpiece: Luminous Breathing Halo Ring + Capi Mascot
                        Box(
                            modifier = Modifier
                                .size(152.dp)
                                .padding(top = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(146.dp)
                                    .graphicsLayer {
                                        scaleX = breathScale
                                        scaleY = breathScale
                                    }
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(
                                                (if (isBreak) Color(0xFFFFD8A8) else Color(0xFFC9B8FF)).copy(alpha = if (isDark) 0.34f else 0.55f),
                                                Color.Transparent
                                            )
                                        )
                                    )
                            )
                            Surface(
                                shape = CircleShape,
                                color = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.72f),
                                border = BorderStroke(
                                    2.dp,
                                    if (isDark) Color.White.copy(alpha = 0.22f) else Color.White
                                ),
                                shadowElevation = 6.dp,
                                modifier = Modifier.size(124.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    CapybaraMascot(
                                        mood = if (isBreak) CapybaraMood.CHILL_FLOAT else CapybaraMood.FOCUS_MUSIC,
                                        size = 116.dp
                                    )
                                }
                            }
                        }

                        // Subject / Calm Instruction + Giant Crisp Countdown (SoftDay exact hierarchy!)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = if (isBreak) {
                                    tr("Tarik napas pelan & rehat", "Breathe in slowly & recharge")
                                } else {
                                    activeSubject
                                },
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = primaryTextColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = CMRDefaults.formatSecondsToTime(secondsLeft),
                                fontSize = 52.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = primaryTextColor,
                                style = MaterialTheme.typography.displayLarge.copy(fontFeatureSettings = "tnum")
                            )
                            Text(
                                text = tr("Waktu tersisa", "Time remaining"),
                                fontSize = 11.5.sp,
                                color = mutedTextColor
                            )
                        }

                        val maxSec = ((if (isBreak) state.studySchedule.breakMinutes else state.studySchedule.focusMinutes).coerceAtLeast(1) * 60).toFloat()
                        val progress = if (maxSec > 0) ((maxSec - secondsLeft) / maxSec).coerceIn(0f, 1f) else 0f
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth(0.85f)
                                .height(6.dp)
                                .clip(CircleShape),
                            color = if (isBreak) CMRAmber else CMRPrimary,
                            trackColor = if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.75f)
                        )

                        // SoftDay Mindful & Hydration Tip Card (with 1-tap +250ml water button!)
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.82f),
                            border = BorderStroke(
                                1.dp,
                                if (isDark) Color.White.copy(alpha = 0.12f) else Color.White
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = if (isBreak) Icons.Default.WaterDrop else Icons.Default.Air,
                                    contentDescription = null,
                                    tint = if (isBreak) CMRSky else CMRPrimaryPurple,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = if (isBreak) {
                                            tr("Minum segelas air dulu!", "Drink a glass of water!")
                                        } else {
                                            tr("Rilekskan bahumu.", "Let your shoulders drop.")
                                        },
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp,
                                        color = primaryTextColor
                                    )
                                    Text(
                                        text = if (nextPrayerLabel != null) {
                                            tr(
                                                "Air $waterToday/$waterGoal gelas · Sholat: $nextPrayerLabel",
                                                "Water $waterToday/$waterGoal · Prayer: $nextPrayerLabel"
                                            )
                                        } else {
                                            tr(
                                                "Temukan ritme fokus yang nyaman · Air $waterToday/$waterGoal gelas",
                                                "Find a rhythm that feels easy · Water $waterToday/$waterGoal"
                                            )
                                        },
                                        fontSize = 11.sp,
                                        color = mutedTextColor,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.addWaterGlass()
                                    },
                                    shape = CircleShape,
                                    color = CMRSky.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "+250ml",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CMRSky,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }

                        // SoftDay Signature 2-Button Pill Control Row (Solid Obsidian + Clean Outlined Pill)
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
                                    .height(50.dp)
                                    .testTag("focus_toggle_button"),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isDark) Color.White else CMRObsidian,
                                    contentColor = if (isDark) CMRObsidian else Color.White
                                )
                            ) {
                                Icon(if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        isRunning -> tr("Jeda", "Pause")
                                        isBreak -> tr("Mulai Rehat", "Start Break")
                                        else -> tr("Mulai", "Start")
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

        // Daily Goal & Statistics (SoftDay Bright Pastel Cards)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(tr("Statistik fokus", "Focus insights"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (state.studySessions.isNotEmpty()) {
                    TextButton(onClick = { viewModel.resetStudySessions() }) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Reset", "Reset"), fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                CMRBentoCard(
                    shape = RoundedCornerShape(22.dp),
                    containerColor = cmrTintedCardColor(CMRCardTone.LAVENDER),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(tr("Hari ini", "Today"), fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$todayMinutes / ${dailyGoal}m", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                    }
                }
                CMRBentoCard(
                    shape = RoundedCornerShape(22.dp),
                    containerColor = cmrTintedCardColor(CMRCardTone.PEACH),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("${tr("Total", "Total")} (${state.studySessions.size} ${tr("sesi", "sessions")})", fontSize = 11.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("$totalMinutes m", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = CMRAmber)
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
                Text(tr("Riwayat sesi terbaru", "Recent focus sessions"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            items(state.studySessions.takeLast(5).reversed(), key = { it.id }) { session ->
                val lang = LocalAppLanguage.current
                CMRBentoCard(
                    shape = RoundedCornerShape(18.dp),
                    containerColor = cmrTintedCardColor(CMRCardTone.MINT),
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
                                CMRLang.formatDateKey(session.date, lang),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${session.minutes} ${tr("mnt", "min")}",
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
