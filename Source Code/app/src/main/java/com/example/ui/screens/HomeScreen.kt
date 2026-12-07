package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Brush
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
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.util.RhythmEngine
import com.example.viewmodel.CMRViewModel
import kotlinx.coroutines.delay
import java.util.*

private data class HomeUnifiedTask(
    val id: Long,
    val title: String,
    val date: String,
    val time: String,
    val badge: String,
    val priority: String,
    val done: Boolean,
    val isClassAssignment: Boolean,
    val courseId: Long? = null,
    val imageUri: String? = null
)

@Composable
fun HomeScreen(
    state: CMRState,
    viewModel: CMRViewModel,
    modifier: Modifier = Modifier
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            nowMillis = System.currentTimeMillis()
        }
    }
    val nowCal = remember(nowMillis) {
        Calendar.getInstance().apply { timeInMillis = nowMillis }
    }
    val today = remember(nowMillis) { CMRDefaults.toDateKey(nowCal.time) }
    val nowHHmm = remember(nowMillis) {
        String.format(Locale.US, "%02d:%02d", nowCal.get(Calendar.HOUR_OF_DAY), nowCal.get(Calendar.MINUTE))
    }
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val hour = nowCal.get(Calendar.HOUR_OF_DAY)
    val greeting = remember(hour) {
        when {
            hour < 11 -> "pagi"
            hour < 15 -> "siang"
            hour < 18 -> "sore"
            else -> "malam"
        }
    }

    val rhythm = remember(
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
        RhythmEngine.computeSnapshot(state, nowCal.time)
    }

    val effectiveMood = if (state.dailyMoodDate == today) state.dailyMood else "Stabil"

    val courseNameById = remember(state.courses) {
        state.courses.associate { it.id to it.name }
    }

    val todayEvents = remember(state.events, today) {
        state.events.filter { it.date == today }.sortedBy { it.time }
    }

    val unifiedTodayAndPriorityTasks = remember(state.tasks, state.classAssignments, courseNameById, today) {
        val prioRank = mapOf("Tinggi" to 0, "Sedang" to 1, "Rendah" to 2)
        val personal = state.tasks.map { t ->
            HomeUnifiedTask(
                id = t.id,
                title = t.title,
                date = t.date,
                time = t.time,
                badge = t.label,
                priority = t.priority,
                done = t.done,
                isClassAssignment = false,
                imageUri = t.imageUri
            )
        }
        val classItems = state.classAssignments.map { a ->
            HomeUnifiedTask(
                id = a.id,
                title = a.title,
                date = a.dueDate,
                time = a.dueTime,
                badge = courseNameById[a.courseId] ?: "Kelas",
                priority = a.priority,
                done = a.completed,
                isClassAssignment = true,
                courseId = a.courseId,
                imageUri = a.imageUri
            )
        }
        val all = personal + classItems
        val todayOnly = all.filter { it.date == today }
        val baseList = if (todayOnly.isNotEmpty()) todayOnly else all.filter { !it.done }
        baseList.sortedWith(
            compareBy<HomeUnifiedTask> { it.done }
                .thenBy { it.date }
                .thenBy { prioRank[it.priority] ?: 1 }
                .thenBy { it.time }
        )
    }

    val totalActiveTasks = remember(state.tasks, state.classAssignments) {
        state.tasks.count { !it.done } + state.classAssignments.count { !it.completed }
    }
    val todayCompletedCount = remember(unifiedTodayAndPriorityTasks) {
        unifiedTodayAndPriorityTasks.count { it.done }
    }

    val nextEvent = remember(state.events, todayEvents, today, nowHHmm) {
        val upcomingToday = todayEvents.firstOrNull { ev ->
            val endNorm = CMRDefaults.normalizeHHmm(ev.end, ev.time)
            val startNorm = CMRDefaults.normalizeHHmm(ev.time, "00:00")
            endNorm > nowHHmm || endNorm < startNorm
        }
        upcomingToday ?: state.events
            .filter { it.date > today }
            .sortedWith(compareBy<CalendarEventItem> { it.date }.thenBy { it.time })
            .firstOrNull()
    }
    val allTodayEventsFinished = todayEvents.isNotEmpty() && (nextEvent == null || nextEvent.date != today)

    val sortedRecentNotes = remember(state.notes) {
        state.notes.sortedWith(compareByDescending<NoteItem> { it.pinned }.thenByDescending { it.updatedAt }).take(2)
    }

    val dailyGoalMinutes = state.studySchedule.dailyGoalMinutes.coerceAtLeast(15)
    val sleepDurationLabel = remember(state.sleepSchedule.bedtime, state.sleepSchedule.wakeTime) {
        CMRDefaults.formatSleepDuration(state.sleepSchedule.bedtime, state.sleepSchedule.wakeTime)
    }
    val latestSleepQuality = state.sleepLogs.lastOrNull()?.quality
    var previewImageUri by remember { mutableStateOf<String?>(null) }

    previewImageUri?.let { uri ->
        FullScreenPhotoPreviewDialog(
            imageUri = uri,
            title = "Pratinjau Foto",
            onDismiss = { previewImageUri = null },
            onError = { viewModel.showToast(it) }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen_scroll"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Editorial Greeting Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = CMRDefaults.formatIndonesianDate(today).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.1.sp
                )
                Text(
                    text = "Selamat $greeting, ${state.userName}",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // 2. High-Contrast Obsidian Rhythm Hero Card (Reference 1 Signature Layout)
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(14.dp, RoundedCornerShape(26.dp)),
                shape = RoundedCornerShape(26.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianHeroGradient)
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        // Top status & streak row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Progres Ritme Hari Ini",
                                color = Color.White.copy(alpha = 0.90f),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = CMRLimeMint.copy(alpha = 0.18f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(CMRLimeMint)
                                        )
                                        Text(
                                            text = rhythm.statusLabel,
                                            color = CMRLimeMint,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                if (rhythm.focusStreakDays > 0) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = "Streak ${rhythm.focusStreakDays}h",
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Center split: Thick Luminous Ring on Left + 3 Clean Stacked Metrics on Right (Ref 1!)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            RhythmRingGauge(
                                score = rhythm.overallScore,
                                size = 96.dp,
                                strokeWidth = 10.dp,
                                onDarkSurface = true
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                ObsidianHeroStatRow(
                                    icon = Icons.Default.Event,
                                    value = "${todayEvents.size}",
                                    label = "Agenda Hari Ini"
                                )
                                ObsidianHeroStatRow(
                                    icon = Icons.Default.TaskAlt,
                                    value = "$totalActiveTasks",
                                    label = "Tugas Aktif"
                                )
                                ObsidianHeroStatRow(
                                    icon = Icons.Default.Timer,
                                    value = "${rhythm.todayFocusMinutes}/${dailyGoalMinutes}m",
                                    label = "Fokus Harian"
                                )
                            }
                        }

                        // Empathic rhythm insight caption
                        Text(
                            text = rhythm.insight,
                            color = Color.White.copy(alpha = 0.76f),
                            fontSize = 11.5.sp,
                            lineHeight = 16.sp
                        )

                        // 2 Crisp High-Contrast Action Pills
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { viewModel.navigateToSub(SubRoute.AsistenAI) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color.White,
                                    contentColor = CMRObsidian
                                ),
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("home_agent_banner")
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Tanya Taurus", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                            }

                            FilledTonalButton(
                                onClick = {
                                    viewModel.setFocusHubTab(FocusHubTab.POMODORO)
                                    viewModel.navigateToTab(MainTab.Fokus)
                                },
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = Color.White.copy(alpha = 0.14f),
                                    contentColor = Color.White
                                ),
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Mulai Fokus", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // 2b. 3-Column Bento Mini Ring Row (Reference 2 Signature: Sleep / Focus / Tasks)
        item {
            RhythmMiniPillarsRow(
                snapshot = rhythm,
                dailyGoalMinutes = dailyGoalMinutes,
                onSleepClick = { viewModel.navigateToSub(SubRoute.JamTidur) },
                onFocusClick = {
                    viewModel.setFocusHubTab(FocusHubTab.POMODORO)
                    viewModel.navigateToTab(MainTab.Fokus)
                },
                onTaskClick = {
                    viewModel.setFocusHubTab(FocusHubTab.TUGAS)
                    viewModel.navigateToTab(MainTab.Fokus)
                }
            )
        }

        // 3. Proactive Schedule Conflict Notice (only shown when real overlap exists)
        if (rhythm.todayConflicts.isNotEmpty()) {
            item {
                val firstConflict = rhythm.todayConflicts.first()
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_conflict_notice")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.WarningAmber,
                            contentDescription = "Bentrok jadwal",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${rhythm.todayConflicts.size} Bentrok Jadwal Hari Ini",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${firstConflict.first.title} (${firstConflict.first.time}–${firstConflict.first.end}) bertabrakan dengan ${firstConflict.second.title} (${firstConflict.second.time}–${firstConflict.second.end}).",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 15.sp
                            )
                        }
                        TextButton(
                            onClick = {
                                val summary = rhythm.todayConflicts.joinToString("; ") {
                                    "${it.first.title} [id=${it.first.id}] (${it.first.time}-${it.first.end}) bentrok dengan ${it.second.title} [id=${it.second.id}] (${it.second.time}-${it.second.end})"
                                }
                                viewModel.openAgentWithPrompt(
                                    "Tolong rapikan bentrok jadwal saya hari ini dengan menggeser salah satu acara ke slot kosong: $summary"
                                )
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("Rapikan", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // 4. Adaptive Energy Check-In Bar
        item {
            EnergyCheckInBar(
                selectedMood = effectiveMood,
                currentFocusMinutes = state.studySchedule.focusMinutes,
                onSelectMood = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    viewModel.setDailyMood(it)
                },
                onApplyLightPreset = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    viewModel.applyAdaptivePomodoroPreset(15, 5)
                }
            )
        }

        // 5. Next Agenda Card
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Agenda berikutnya",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = { viewModel.navigateToTab(MainTab.Kalender) }) {
                        Text("Kalender", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                }

                if (nextEvent != null) {
                    CMRBentoCard(
                        onClick = { viewModel.navigateToTab(MainTab.Kalender) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(54.dp)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(CMRTeal)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = CMRTeal.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = if (nextEvent.date == today) {
                                                nextEvent.type.uppercase()
                                            } else {
                                                "${nextEvent.type.uppercase()} · ${CMRDefaults.formatIndonesianDate(nextEvent.date, "d MMM")}"
                                            },
                                            color = MaterialTheme.colorScheme.secondary,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 10.sp,
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                        )
                                    }
                                    Text(
                                        text = "${nextEvent.time} – ${nextEvent.end}",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum")
                                    )
                                }
                                Text(
                                    text = nextEvent.title,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = nextEvent.location.ifBlank { if (nextEvent.isOnline) "Daring (Online)" else "Lokasi tidak disetel" },
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 12.sp
                                )

                                if (!nextEvent.onlineMeetingUrl.isNullOrBlank() || !nextEvent.mapsUrl.isNullOrBlank() || !nextEvent.imageUri.isNullOrBlank()) {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(top = 6.dp)
                                    ) {
                                        nextEvent.onlineMeetingUrl?.takeIf { it.isNotBlank() }?.let { meetUrl ->
                                            AssistChip(
                                                onClick = { openExternalUrl(context, meetUrl) { viewModel.showToast(it) } },
                                                label = { Text("Buka Rapat", fontSize = 11.sp) },
                                                leadingIcon = { Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(15.dp)) }
                                            )
                                        }
                                        nextEvent.mapsUrl?.takeIf { it.isNotBlank() }?.let { mapUrl ->
                                            AssistChip(
                                                onClick = { openExternalUrl(context, mapUrl) { viewModel.showToast(it) } },
                                                label = { Text("Maps", fontSize = 11.sp) },
                                                leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(15.dp)) }
                                            )
                                        }
                                        nextEvent.imageUri?.takeIf { it.isNotBlank() }?.let { evImg ->
                                            AssistChip(
                                                onClick = { previewImageUri = evImg },
                                                label = { Text("Foto", fontSize = 11.sp) },
                                                leadingIcon = { Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(15.dp)) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (allTodayEventsFinished) "Semua agenda hari ini sudah selesai." else "Belum ada agenda berikutnya.",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 13.sp,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { viewModel.openSheet(SheetType.Event) }) {
                                Text("Tambah", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // 6. Unified Priority Tasks (Personal + Class Assignments)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Prioritas tugas",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(
                        onClick = {
                            viewModel.setFocusHubTab(FocusHubTab.TUGAS)
                            viewModel.navigateToTab(MainTab.Fokus)
                        }
                    ) {
                        Text("Lihat semua", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                }

                CMRBentoCard(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        val progress = if (unifiedTodayAndPriorityTasks.isNotEmpty()) {
                            todayCompletedCount.toFloat() / unifiedTodayAndPriorityTasks.size
                        } else 0f

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (unifiedTodayAndPriorityTasks.isEmpty()) {
                                    "Semua bersih"
                                } else {
                                    "$todayCompletedCount dari ${unifiedTodayAndPriorityTasks.size} selesai"
                                },
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .width(96.dp)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                        if (unifiedTodayAndPriorityTasks.isEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Belum ada tugas aktif hari ini.",
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(onClick = { viewModel.openSheet(SheetType.Task) }) {
                                    Text("Tambah", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        } else {
                            unifiedTodayAndPriorityTasks.take(4).forEachIndexed { idx, item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            if (item.isClassAssignment && item.courseId != null) {
                                                viewModel.setSelectedCourse(item.courseId)
                                                viewModel.navigateToTab(MainTab.Kelas)
                                            } else {
                                                viewModel.openSheet(SheetType.Task, item.id)
                                            }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    IconButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            if (item.isClassAssignment) {
                                                viewModel.toggleClassAssignment(item.id)
                                            } else {
                                                viewModel.toggleTask(item.id)
                                            }
                                        },
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (item.done) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                                            contentDescription = if (item.done) "Selesai" else "Belum selesai",
                                            tint = if (item.done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.title,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None,
                                            color = if (item.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${item.time} · ${item.badge}${if (item.isClassAssignment) " (Kelas)" else ""}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (!item.done) {
                                        IconButton(
                                            onClick = { viewModel.startFocusForTask(item.title) },
                                            modifier = Modifier.size(34.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Timer,
                                                contentDescription = "Mulai Fokus",
                                                tint = MaterialTheme.colorScheme.secondary,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    if (item.imageUri != null) {
                                        AsyncImage(
                                            model = item.imageUri,
                                            contentDescription = "Lihat Foto Tugas",
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { previewImageUri = item.imageUri },
                                            contentScale = ContentScale.Crop
                                        )
                                    }
                                }
                                if (idx < minOf(unifiedTodayAndPriorityTasks.size, 4) - 1) {
                                    HorizontalDivider(
                                        modifier = Modifier.padding(horizontal = 14.dp),
                                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 7. Compact 7-Day Rhythm Trend Chart (Taps into full telemetry in Focus tab)
        item {
            WeeklyRhythmChartCard(
                snapshot = rhythm,
                dailyGoalMinutes = dailyGoalMinutes,
                compact = true,
                onCardClick = {
                    viewModel.setFocusHubTab(FocusHubTab.POMODORO)
                    viewModel.navigateToTab(MainTab.Fokus)
                }
            )
        }

        // 8. Sleep & Recent Notes Compact Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                CMRBentoCard(
                    onClick = { viewModel.navigateToSub(SubRoute.JamTidur) },
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.NightsStay, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Jadwal tidur · $sleepDurationLabel", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(
                                text = if (latestSleepQuality != null) {
                                    "${state.sleepSchedule.bedtime} – ${state.sleepSchedule.wakeTime} · Kualitas terakhir $latestSleepQuality/5"
                                } else {
                                    "${state.sleepSchedule.bedtime} – ${state.sleepSchedule.wakeTime}"
                                },
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                CMRBentoCard(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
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
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Default.EditNote, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Text("Catatan terbaru", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                            TextButton(
                                onClick = { viewModel.navigateToSub(SubRoute.Catatan) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("Buka semua", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }

                        if (sortedRecentNotes.isEmpty()) {
                            OutlinedButton(
                                onClick = { viewModel.openSheet(SheetType.Note) },
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Tulis catatan baru", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                sortedRecentNotes.forEach { note ->
                                    Surface(
                                        onClick = { viewModel.openSheet(SheetType.Note, note.id) },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(88.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(10.dp),
                                            verticalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = note.label,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                if (note.pinned) {
                                                    Icon(
                                                        imageVector = Icons.Default.PushPin,
                                                        contentDescription = "Disematkan",
                                                        tint = MaterialTheme.colorScheme.primary,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                            Text(
                                                text = note.title.ifBlank { "Tanpa judul" },
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = note.body.ifBlank { "Belum ada isi." },
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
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

        item {
            Spacer(modifier = Modifier.height(92.dp))
        }
    }
}

@Composable
private fun ObsidianHeroStatRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(Color.White.copy(alpha = 0.10f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = CMRLimeMint,
                modifier = Modifier.size(15.dp)
            )
        }
        Column {
            Text(
                text = value,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                maxLines = 1,
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum")
            )
            Text(
                text = label,
                color = Color.White.copy(alpha = 0.65f),
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
