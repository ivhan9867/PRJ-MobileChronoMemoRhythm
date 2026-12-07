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

    val lang = LocalAppLanguage.current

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
                CMRBentoCard(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SwipeToDismissBox(
                        state = dismissState,
                        enableDismissFromEndToStart = false,
                        backgroundContent = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(cmrMintAccent().copy(alpha = 0.16f))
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
                                .padding(horizontal = 12.dp, vertical = 12.dp),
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
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = if (task.done) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                                    contentDescription = if (task.done) "Selesai" else "Belum selesai",
                                    tint = if (task.done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = task.title,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textDecoration = if (task.done) TextDecoration.LineThrough else TextDecoration.None,
                                        color = if (task.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (task.isClassAssignment) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = tr("Kelas", "Class"),
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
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
                                        contentDescription = tr("Fokus pada tugas ini", "Focus on this task"),
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            if (task.imageUri != null) {
                                AsyncImage(
                                    model = task.imageUri,
                                    contentDescription = tr("Lihat Foto Tugas", "View Task Photo"),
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
                                    text = CMRLang.priorityLabel(task.priority, lang),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = prioFg,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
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

    var showCustomTimerDialog by remember { mutableStateOf(false) }
    var lastSavedBreakMinutes by remember { mutableIntStateOf(state.studySchedule.breakMinutes.coerceAtLeast(5)) }
    var insightsTab by remember { mutableIntStateOf(0) } // 0 = Statistik, 1 = Riwayat

    if (showCustomTimerDialog) {
        CustomFocusTimerDialog(
            initialFocusMinutes = state.studySchedule.focusMinutes,
            initialBreakMinutes = state.studySchedule.breakMinutes,
            initialDailyGoal = dailyGoal,
            onDismiss = { showCustomTimerDialog = false },
            onApply = { customFocus, customBreak, customGoal ->
                if (customBreak > 0) lastSavedBreakMinutes = customBreak
                viewModel.saveStudySchedule(
                    subject = state.studySchedule.subject,
                    startTime = state.studySchedule.startTime,
                    focusMinutes = customFocus,
                    breakMinutes = customBreak,
                    days = state.studySchedule.days,
                    dailyGoalMinutes = customGoal
                )
                showCustomTimerDialog = false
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
            val lang = LocalAppLanguage.current
            val isDark = MaterialTheme.colorScheme.background == DarkBg
            val isBreak = pomodoroPhase == PomodoroPhase.BREAK
            val activeSubject = state.studySchedule.linkedTaskTitle?.takeIf { it.isNotBlank() }
                ?: state.studySchedule.subject
            val waterMlToday = if (state.waterDate == today) state.waterMlToday else 0
            val waterGoalMl = state.waterGoalMl.coerceIn(500, 6000)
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

            // Gentle living breathing halo animation
            val breathInf = rememberInfiniteTransition(label = "softday_breath")
            val breathScale by breathInf.animateFloat(
                initialValue = if (isRunning) 0.92f else 0.96f,
                targetValue = if (isRunning) 1.09f else 1.04f,
                animationSpec = infiniteRepeatable(
                    animation = tween(if (isRunning) 2400 else 3400, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "breath_scale"
            )
            val mascotFloatY by breathInf.animateFloat(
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
                        // Top Row: Pomodoro Switch + Phase Pills + Zen Mode Pill
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = { viewModel.switchPomodoroPhase(PomodoroPhase.FOCUS) },
                                    shape = CircleShape,
                                    color = if (!isBreak) {
                                        if (isDark) CMRPrimaryLight else Color(0xFFE7DFFF)
                                    } else {
                                        if (isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.65f)
                                    }
                                ) {
                                    Text(
                                        text = "${tr("Fokus", "Focus")} · ${state.studySchedule.focusMinutes}m",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (!isBreak) {
                                            if (isDark) Color.White else CMRPrimary
                                        } else mutedTextColor,
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                    )
                                }
                                if (isPomodoroEnabled) {
                                    Surface(
                                        onClick = { viewModel.switchPomodoroPhase(PomodoroPhase.BREAK) },
                                        shape = CircleShape,
                                        color = if (isBreak) {
                                            if (isDark) DarkAmber.copy(alpha = 0.24f) else PastelSunnyBg
                                        } else {
                                            if (isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.65f)
                                        }
                                    ) {
                                        Text(
                                            text = "${tr("Jeda", "Break")} · ${state.studySchedule.breakMinutes}m",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isBreak) {
                                                if (isDark) DarkAmber else CMRAmber
                                            } else mutedTextColor,
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                        )
                                    }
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

                        // Compact Pomodoro Switch Bar (Pomodoro Cycle vs Timer Bebas)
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
                                        tint = if (isPomodoroEnabled) cmrPrimaryAccent() else cmrAmberAccent(),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Column {
                                        Text(
                                            text = if (isPomodoroEnabled) {
                                                tr("Switch Pomodoro Aktif", "Pomodoro Switch On")
                                            } else {
                                                tr("Mode Timer Bebas", "Custom Timer Mode")
                                            },
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = primaryTextColor
                                        )
                                        Text(
                                            text = if (isPomodoroEnabled) {
                                                tr("Otomatis ganti ke jeda ${state.studySchedule.breakMinutes} mnt", "Auto-switch to ${state.studySchedule.breakMinutes}m break")
                                            } else {
                                                tr("Fokus tanpa jeda · atur durasi sesukamu", "Pure countdown · set any duration")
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
                                        val nextBreak = if (enablePomo) lastSavedBreakMinutes.coerceIn(5, 30) else 0
                                        viewModel.applyAdaptivePomodoroPreset(state.studySchedule.focusMinutes, nextBreak)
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
                                        scaleX = breathScale
                                        scaleY = breathScale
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
                                    .graphicsLayer { translationY = mascotFloatY }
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

                        // Subject / Calm Instruction + Giant Crisp Countdown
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
                                fontWeight = FontWeight.Bold,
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

                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth(0.88f)
                                .height(6.dp)
                                .clip(CircleShape),
                            color = if (isBreak) cmrAmberAccent() else cmrPrimaryAccent(),
                            trackColor = if (isDark) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.78f)
                        )

                        // Quick Duration Presets + Custom Timer Picker ("Atur Sendiri")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(7.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(15, 25, 45, 60).forEach { mins ->
                                val selected = state.studySchedule.focusMinutes == mins && !isBreak
                                Surface(
                                    onClick = {
                                        val b = if (isPomodoroEnabled) lastSavedBreakMinutes.coerceIn(5, 15) else 0
                                        viewModel.applyAdaptivePomodoroPreset(mins, b)
                                    },
                                    shape = CircleShape,
                                    color = if (selected) cmrActivePillContainerColor() else if (isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.85f),
                                    border = if (selected) null else BorderStroke(1.dp, if (isDark) Color.White.copy(alpha = 0.14f) else Color(0xFFE6E0F5))
                                ) {
                                    Text(
                                        text = "${mins}m",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (selected) Color.White else primaryTextColor,
                                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                                    )
                                }
                            }
                            Surface(
                                onClick = { showCustomTimerDialog = true },
                                shape = CircleShape,
                                color = if (isDark) DarkAmber.copy(alpha = 0.22f) else PastelSunnyBg,
                                border = BorderStroke(1.dp, cmrAmberAccent().copy(alpha = 0.45f)),
                                modifier = Modifier.testTag("custom_focus_timer_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Tune,
                                        contentDescription = null,
                                        tint = cmrAmberAccent(),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = tr("Atur Sendiri", "Custom"),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = cmrAmberAccent()
                                    )
                                }
                            }
                        }

                        // Clean Unclipped Mindful + Hydration + Prayer Card
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = if (isDark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.88f),
                            border = BorderStroke(
                                1.dp,
                                if (isDark) Color.White.copy(alpha = 0.15f) else Color.White
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = (if (isBreak) cmrSkyAccent() else cmrPrimaryAccent()).copy(alpha = 0.15f),
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (isBreak) Icons.Default.WaterDrop else Icons.Default.Air,
                                                contentDescription = null,
                                                tint = if (isBreak) cmrSkyAccent() else cmrPrimaryAccent(),
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            text = if (isBreak) {
                                                tr("Minum segelas air dulu!", "Drink a glass of water!")
                                            } else {
                                                tr("Rilekskan bahumu sejenak.", "Let your shoulders drop.")
                                            },
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = primaryTextColor
                                        )
                                        Text(
                                            text = if (isBreak) {
                                                tr("Segarkan tubuh dan mata sebelum lanjut ke sesi berikutnya.", "Refresh your body and eyes before jumping into the next round.")
                                            } else {
                                                tr("Temukan ritme belajar yang nyaman, satu langkah kecil dulu.", "Find a rhythm that feels easy, one calm step at a time.")
                                            },
                                            fontSize = 11.5.sp,
                                            color = mutedTextColor,
                                            lineHeight = 16.sp
                                        )
                                    }
                                }

                                HorizontalDivider(
                                    color = if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFFEEE8F8)
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.WaterDrop,
                                            contentDescription = null,
                                            tint = cmrSkyAccent(),
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "$waterMlToday / $waterGoalMl ml",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = primaryTextColor,
                                            maxLines = 1
                                        )
                                        if (nextPrayerLabel != null) {
                                            Text(
                                                text = "· $nextPrayerLabel",
                                                fontSize = 11.sp,
                                                color = mutedTextColor,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }

                                    Surface(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.addWaterMl(250)
                                        },
                                        shape = CircleShape,
                                        color = cmrSkyAccent().copy(alpha = 0.18f)
                                    ) {
                                        Text(
                                            text = "+250ml",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = cmrSkyAccent(),
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // SoftDay Signature 2-Button Pill Control Row (Starting launches calm Zen Mode!)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    val startingNow = !isRunning
                                    viewModel.toggleFocusRunning()
                                    if (startingNow) {
                                        viewModel.setZenFocusMode(true)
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
            // Compact Today / Total Summary Strip + Aligned Weekly Insights Card
            item {
                CMRBentoCard(
                    shape = RoundedCornerShape(20.dp),
                    containerColor = cmrTintedCardColor(CMRCardTone.SURFACE),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = tr("Hari ini", "Today"),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "$todayMinutes / ${dailyGoal}m",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = cmrPrimaryAccent(),
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum")
                            )
                        }
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(30.dp)
                                .background(MaterialTheme.colorScheme.outlineVariant)
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = tr("Total fokus", "Total focus"),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = "${totalMinutes}m · ${state.studySessions.size} ${tr("sesi", "sessions")}",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = cmrAmberAccent(),
                                style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum")
                            )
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
private fun CustomFocusTimerDialog(
    initialFocusMinutes: Int,
    initialBreakMinutes: Int,
    initialDailyGoal: Int,
    onDismiss: () -> Unit,
    onApply: (focusMinutes: Int, breakMinutes: Int, dailyGoal: Int) -> Unit
) {
    var focusMins by remember { mutableIntStateOf(initialFocusMinutes.coerceIn(5, 120)) }
    var pomodoroCycle by remember { mutableStateOf(initialBreakMinutes > 0) }
    var breakMins by remember { mutableIntStateOf(initialBreakMinutes.coerceAtLeast(5).coerceIn(1, 30)) }
    var goalMins by remember { mutableIntStateOf(initialDailyGoal.coerceIn(15, 240)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Tune, contentDescription = null, tint = cmrPrimaryAccent())
                Text(tr("Atur Timer Belajar", "Custom Study Timer"), fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // Focus duration stepper + slider
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(tr("Durasi Fokus", "Focus Duration"), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilledTonalIconButton(
                                onClick = { focusMins = (focusMins - 5).coerceAtLeast(5) },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                            Text(
                                text = "$focusMins ${tr("mnt", "min")}",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = cmrPrimaryAccent(),
                                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum")
                            )
                            FilledTonalIconButton(
                                onClick = { focusMins = (focusMins + 5).coerceAtMost(120) },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                    Slider(
                        value = focusMins.toFloat(),
                        onValueChange = { focusMins = it.toInt().coerceIn(5, 120) },
                        valueRange = 5f..120f
                    )
                }

                // Pomodoro Auto-Break Switch
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tr("Mode Pomodoro (Jeda)", "Pomodoro Break Switch"), fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            Text(
                                text = if (pomodoroCycle) tr("Beralih otomatis ke istirahat", "Auto-switch to break timer")
                                else tr("Timer bebas tanpa jeda", "Single timer without breaks"),
                                fontSize = 10.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = pomodoroCycle,
                            onCheckedChange = { pomodoroCycle = it }
                        )
                    }
                }

                if (pomodoroCycle) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(tr("Durasi Jeda", "Break Duration"), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(
                                text = "$breakMins ${tr("mnt", "min")}",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 14.sp,
                                color = cmrAmberAccent()
                            )
                        }
                        Slider(
                            value = breakMins.toFloat(),
                            onValueChange = { breakMins = it.toInt().coerceIn(1, 30) },
                            valueRange = 1f..30f
                        )
                    }
                }

                // Daily Goal Quick Chips
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(tr("Target Harian", "Daily Goal"), fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(30, 60, 90, 120).forEach { g ->
                            val selected = goalMins == g
                            Surface(
                                onClick = { goalMins = g },
                                shape = CircleShape,
                                color = if (selected) cmrActivePillContainerColor() else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            ) {
                                Text(
                                    text = "${g}m",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onApply(focusMins, if (pomodoroCycle) breakMins else 0, goalMins) },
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
