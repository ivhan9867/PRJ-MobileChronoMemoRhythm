package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CMRDefaults
import com.example.model.CMRState
import com.example.model.FocusHubTab
import com.example.model.MainTab
import com.example.model.SheetType
import com.example.ui.components.CMRDatePickerDialog
import com.example.ui.components.CMRBentoCard
import com.example.ui.components.CalendarDistinctCard
import com.example.ui.components.DayTimelineHelper
import com.example.ui.components.FullScreenPhotoPreviewDialog
import com.example.ui.components.TimelineEventRow
import com.example.ui.components.TimelineFreeSlotRow
import com.example.ui.components.TimelineNowIndicator
import com.example.ui.components.cmrActivePillContainerColor
import com.example.ui.components.dateKeyToLocalDate
import com.example.ui.theme.CMRAmber
import com.example.ui.theme.CMRLimeMint
import com.example.ui.theme.CMRPrimary
import com.example.ui.theme.PrimaryGradient
import com.example.util.RhythmEngine
import com.example.viewmodel.CMRViewModel
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.*

data class CalendarCombinedItem(
    val id: Long,
    val title: String,
    val date: String,
    val time: String,
    val end: String,
    val location: String,
    val type: String,
    val isTask: Boolean,
    val isClassAssignment: Boolean = false,
    val courseId: Long? = null,
    val isOnline: Boolean = false,
    val mapsUrl: String? = null,
    val onlineMeetingUrl: String? = null,
    val imageUri: String? = null,
    val recurrenceLabel: String? = null,
    val isDone: Boolean = false,
    val priority: String? = null
)

@Composable
fun CalendarScreen(
    state: CMRState,
    viewModel: CMRViewModel,
    modifier: Modifier = Modifier
) {
    val calendarDate by viewModel.calendarDate.collectAsState()
    val calendarView by viewModel.calendarView.collectAsState()
    var previewImageUri by remember { mutableStateOf<String?>(null) }
    var showJumpDatePicker by remember { mutableStateOf(false) }
    var typeFilter by remember { mutableStateOf("Semua") } // Semua, Acara, Tugas

    // Live clock ticker every 30s so "Sekarang" line and "Berlangsung" badge stay real-time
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
    val todayKey = remember(nowMillis) { CMRDefaults.toDateKey(nowCal.time) }
    val nowHHmm = remember(nowMillis) {
        String.format(Locale.US, "%02d:%02d", nowCal.get(Calendar.HOUR_OF_DAY), nowCal.get(Calendar.MINUTE))
    }
    val nowMinutes = remember(nowMillis) {
        nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)
    }

    previewImageUri?.let { uri ->
        FullScreenPhotoPreviewDialog(
            imageUri = uri,
            title = "Pratinjau Foto",
            onDismiss = { previewImageUri = null },
            onError = { viewModel.showToast(it) }
        )
    }

    val selectedDateKey = remember(calendarDate) { CMRDefaults.toDateKey(calendarDate) }

    if (showJumpDatePicker) {
        CMRDatePickerDialog(
            initialDateKey = selectedDateKey,
            title = "Lompat ke Tanggal",
            onDismiss = { showJumpDatePicker = false },
            onConfirm = { picked ->
                dateKeyToLocalDate(picked)?.let { viewModel.setCalendarDate(it) }
                showJumpDatePicker = false
            }
        )
    }

    // Prepare calendar computations
    val cal = remember(calendarDate) {
        Calendar.getInstance().apply { time = calendarDate }
    }
    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH)

    val monthName = remember(calendarDate) {
        SimpleDateFormat("MMMM yyyy", Locale.forLanguageTag("id-ID")).format(calendarDate)
    }

    val firstDayCal = remember(year, month) {
        Calendar.getInstance().apply { set(year, month, 1) }
    }
    val dayOfWeekFirst = (firstDayCal.get(Calendar.DAY_OF_WEEK) + 5) % 7 // Monday = 0
    val daysInMonth = remember(year, month) {
        Calendar.getInstance().apply { set(year, month + 1, 0) }.get(Calendar.DAY_OF_MONTH)
    }

    val weekDays = remember(calendarDate) {
        val c = Calendar.getInstance().apply { time = calendarDate }
        val dayOfWeek = (c.get(Calendar.DAY_OF_WEEK) + 5) % 7
        c.add(Calendar.DAY_OF_YEAR, -dayOfWeek)
        (0 until 7).map {
            val d = c.time
            c.add(Calendar.DAY_OF_YEAR, 1)
            d
        }
    }

    // Combined items (events + personal tasks + class assignments) with complete status & priority
    val allCombinedItems = remember(state.events, state.tasks, state.classAssignments, state.courses) {
        val courseNames = state.courses.associate { it.id to it.name }
        val evs = state.events.map {
            CalendarCombinedItem(
                id = it.id,
                title = it.title,
                date = it.date,
                time = it.time,
                end = it.end,
                location = it.location,
                type = it.type,
                isTask = false,
                isOnline = it.isOnline,
                mapsUrl = it.mapsUrl,
                onlineMeetingUrl = it.onlineMeetingUrl,
                imageUri = it.imageUri,
                recurrenceLabel = CMRDefaults.formatRecurrenceLabel(it.repeatInterval, it.repeatUnit)
            )
        }
        val tsks = state.tasks.map {
            CalendarCombinedItem(
                id = it.id,
                title = it.title,
                date = it.date,
                time = it.time,
                end = it.time,
                location = it.description,
                type = if (it.done) "Tugas (Selesai)" else "Tugas (${it.priority})",
                isTask = true,
                imageUri = it.imageUri,
                isDone = it.done,
                priority = it.priority
            )
        }
        val classTasks = state.classAssignments.map { a ->
            val cName = courseNames[a.courseId] ?: "Kelas"
            CalendarCombinedItem(
                id = a.id,
                title = "$cName · ${a.title}",
                date = a.dueDate,
                time = a.dueTime,
                end = a.dueTime,
                location = a.description.ifBlank { "Tugas Kelas" },
                type = if (a.completed) "Tugas Kelas (Selesai)" else "Tugas Kelas (${a.priority})",
                isTask = true,
                isClassAssignment = true,
                courseId = a.courseId,
                imageUri = a.imageUri,
                isDone = a.completed,
                priority = a.priority
            )
        }
        (evs + tsks + classTasks).sortedBy { "${it.date}${it.time}" }
    }

    // Multi-dot indicators per date (Events vs Tasks)
    val daysWithEvents = remember(allCombinedItems) {
        allCombinedItems.filter { !it.isTask }.map { it.date }.toSet()
    }
    val daysWithTasks = remember(allCombinedItems) {
        allCombinedItems.filter { it.isTask }.map { it.date }.toSet()
    }

    // Conflict lookup across ALL dates (so Hari, Minggu, & Agenda all display conflict indicators)
    val conflictsByDate = remember(state.events) {
        state.events
            .map { it.date }
            .distinct()
            .associateWith { dk -> RhythmEngine.findConflicts(state.events, dk) }
    }
    val conflictingIdsByDate = remember(conflictsByDate) {
        conflictsByDate.mapValues { (_, list) -> list.flatMap { listOf(it.first.id, it.second.id) }.toSet() }
    }

    val filteredItems = remember(allCombinedItems, typeFilter) {
        when (typeFilter) {
            "Acara" -> allCombinedItems.filter { !it.isTask }
            "Tugas" -> allCombinedItems.filter { it.isTask }
            else -> allCombinedItems
        }
    }

    val agendaGroups = remember(filteredItems) {
        filteredItems.groupBy { it.date }
    }

    val handleItemClick: (CalendarCombinedItem) -> Unit = { item ->
        if (item.isClassAssignment) {
            viewModel.navigateToTab(MainTab.Kelas)
            item.courseId?.let { viewModel.setSelectedCourse(it) }
        } else if (item.isTask) {
            viewModel.openSheet(SheetType.Task, item.id)
        } else {
            viewModel.openSheet(SheetType.Event, item.id)
        }
    }

    val handleToggleTask: (CalendarCombinedItem) -> Unit = { item ->
        if (item.isClassAssignment) {
            viewModel.toggleClassAssignment(item.id)
        } else {
            viewModel.toggleTask(item.id)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("calendar_screen_scroll"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Kalender",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Alur harian acara, deadline tugas, dan celah waktu luang.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // View Tabs (Hari, Minggu, Bulan, Agenda) with high-contrast Obsidian active pill
        item {
            val activePillBg = cmrActivePillContainerColor()
            CMRBentoCard(
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(5.dp)) {
                    listOf("Hari", "Minggu", "Bulan", "Agenda").forEach { viewName ->
                        val selected = calendarView == viewName
                        val pillBg by animateColorAsState(
                            targetValue = if (selected) activePillBg else Color.Transparent,
                            animationSpec = tween(220),
                            label = "calendar_tab_bg_$viewName"
                        )
                        val pillFg by animateColorAsState(
                            targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            animationSpec = tween(220),
                            label = "calendar_tab_fg_$viewName"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(CircleShape)
                                .background(pillBg)
                                .clickable { viewModel.setCalendarView(viewName) }
                                .testTag("calendar_tab_$viewName"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = viewName,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = pillFg
                            )
                        }
                    }
                }
            }
        }

        // Quick Type Filter Pills (Ref 1 style: Solid Obsidian active pill vs Pure White pills)
        item {
            val activePillBg = cmrActivePillContainerColor()
            val eventCount = allCombinedItems.count { !it.isTask }
            val taskCount = allCombinedItems.count { it.isTask }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple("Semua", "Semua (${allCombinedItems.size})", Icons.Default.Dashboard),
                    Triple("Acara", "Acara ($eventCount)", Icons.Default.Event),
                    Triple("Tugas", "Tugas ($taskCount)", Icons.Default.TaskAlt)
                ).forEach { (key, label, icon) ->
                    val isSelected = typeFilter == key
                    Surface(
                        onClick = { typeFilter = key },
                        shape = CircleShape,
                        color = if (isSelected) activePillBg else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (isSelected) 0.dp else 1.dp,
                            color = if (isSelected) Color.Transparent else MaterialTheme.colorScheme.outlineVariant
                        ),
                        shadowElevation = if (isSelected) 4.dp else 1.dp,
                        modifier = Modifier.testTag("calendar_filter_${key.lowercase(Locale.US)}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isSelected) CMRLimeMint else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(15.dp)
                            )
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
        }

        // Month Navigation
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { viewModel.changeMonth(-1) }) {
                    Icon(Icons.Default.ChevronLeft, contentDescription = "Bulan sebelumnya", tint = MaterialTheme.colorScheme.primary)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { showJumpDatePicker = true },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                        modifier = Modifier.testTag("calendar_jump_date_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = "Pilih Tanggal Kalender",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = monthName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    if (selectedDateKey != todayKey) {
                        Surface(
                            onClick = { viewModel.setCalendarDate(Date()) },
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                            modifier = Modifier.testTag("calendar_today_button")
                        ) {
                            Text(
                                text = "Hari Ini",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                IconButton(onClick = { viewModel.changeMonth(1) }) {
                    Icon(Icons.Default.ChevronRight, contentDescription = "Bulan berikutnya", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }

        // Capsule Week Strip (Reference 1 signature: Tall White Capsules + Obsidian Selected Circle)
        if (calendarView == "Hari" || calendarView == "Minggu") {
            item {
                val activePillBg = cmrActivePillContainerColor()
                val weekDayCal = remember { Calendar.getInstance() }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val dayNames = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
                    weekDays.forEachIndexed { idx, d ->
                        val key = CMRDefaults.toDateKey(d)
                        val isSelected = key == selectedDateKey
                        val isToday = key == todayKey
                        val hasEv = key in daysWithEvents
                        val hasTsk = key in daysWithTasks
                        weekDayCal.time = d
                        val calDay = weekDayCal.get(Calendar.DAY_OF_MONTH)

                        Surface(
                            onClick = { viewModel.setCalendarDate(d) },
                            shape = RoundedCornerShape(24.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = when {
                                    isSelected -> activePillBg
                                    isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                    else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                }
                            ),
                            shadowElevation = if (isSelected) 4.dp else 1.dp,
                            modifier = Modifier
                                .weight(1f)
                                .height(78.dp)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = dayNames[idx],
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (isSelected || isToday) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                isSelected -> activePillBg
                                                isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                                else -> Color.Transparent
                                            }
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "$calDay",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            isSelected -> Color.White
                                            isToday -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier.height(5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (hasEv) {
                                        Box(
                                            modifier = Modifier
                                                .size(4.5.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary)
                                        )
                                    }
                                    if (hasTsk) {
                                        Box(
                                            modifier = Modifier
                                                .size(4.5.dp)
                                                .clip(CircleShape)
                                                .background(CMRAmber)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Month Grid view with Multi-Dot indicators
        if (calendarView == "Bulan") {
            item {
                val activePillBg = cmrActivePillContainerColor()
                CMRBentoCard(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min").forEach {
                                Text(
                                    text = it,
                                    modifier = Modifier.weight(1f),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))

                        val totalSlots = dayOfWeekFirst + daysInMonth
                        val rows = (totalSlots + 6) / 7
                        val dayCal = remember { Calendar.getInstance() }

                        for (r in 0 until rows) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                for (c in 0 until 7) {
                                    val slotIndex = r * 7 + c
                                    val dayNum = slotIndex - dayOfWeekFirst + 1
                                    if (dayNum in 1..daysInMonth) {
                                        dayCal.set(year, month, dayNum)
                                        val d = dayCal.time
                                        val key = CMRDefaults.toDateKey(d)
                                        val isSelected = key == selectedDateKey
                                        val isToday = key == todayKey
                                        val hasEv = key in daysWithEvents
                                        val hasTsk = key in daysWithTasks

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(if (isSelected) activePillBg else Color.Transparent)
                                                .then(
                                                    if (!isSelected && isToday) {
                                                        Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(14.dp))
                                                    } else Modifier
                                                )
                                                .clickable {
                                                    viewModel.setCalendarDate(d)
                                                    viewModel.setCalendarView("Hari")
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    text = "$dayNum",
                                                    fontSize = 12.sp,
                                                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isSelected) Color.White else if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                )
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                    modifier = Modifier.height(4.dp)
                                                ) {
                                                    if (hasEv) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(4.dp)
                                                                .clip(CircleShape)
                                                                .background(if (isSelected) Color.White else MaterialTheme.colorScheme.primary)
                                                        )
                                                    }
                                                    if (hasTsk) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(4.dp)
                                                                .clip(CircleShape)
                                                                .background(if (isSelected) Color(0xFFFDE68A) else CMRAmber)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(Modifier.size(6.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary))
                                Text("Acara", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(Modifier.size(6.dp).clip(CircleShape).background(CMRAmber))
                                Text("Tugas", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // Hari view (Visual Day Timeline)
        if (calendarView == "Hari") {
            val dayConflicts = conflictsByDate[selectedDateKey].orEmpty()
            val conflictingIds = conflictingIdsByDate[selectedDateKey].orEmpty()

            item {
                Text(
                    text = CMRDefaults.formatIndonesianDate(selectedDateKey),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (dayConflicts.isNotEmpty() && typeFilter != "Tugas") {
                item {
                    val sample = dayConflicts.first()
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("calendar_conflict_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.WarningAmber,
                                contentDescription = "Bentrok jadwal",
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${dayConflicts.size} bentrok waktu terdeteksi",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${sample.first.title} (${sample.first.time}–${sample.first.end}) & ${sample.second.title} (${sample.second.time}–${sample.second.end})",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            TextButton(
                                onClick = {
                                    val detail = dayConflicts.joinToString("; ") {
                                        "${it.first.title} (${it.first.time}-${it.first.end}) bentrok dengan ${it.second.title} (${it.second.time}-${it.second.end})"
                                    }
                                    viewModel.openAgentWithPrompt(
                                        "Tolong susun ulang jadwal tanggal $selectedDateKey agar tidak bentrok: $detail"
                                    )
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text("Rapikan", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            val dayItems = agendaGroups[selectedDateKey].orEmpty()
            val freeSlots = if (typeFilter != "Tugas") DayTimelineHelper.computeFreeSlots(dayItems) else emptyMap()
            val isViewingToday = selectedDateKey == todayKey
            val nowInsertIndex = if (isViewingToday && dayItems.isNotEmpty()) {
                val firstAfter = dayItems.indexOfFirst { (RhythmEngine.parseMinutesOfDay(it.time) ?: 0) >= nowMinutes }
                if (firstAfter == -1) dayItems.size else firstAfter
            } else -1

            if (dayItems.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (isViewingToday) {
                                TimelineNowIndicator(nowHHmm = nowHHmm)
                            }
                            Text(
                                text = when (typeFilter) {
                                    "Acara" -> "Belum ada acara terjadwal pada tanggal ini."
                                    "Tugas" -> "Tidak ada deadline tugas pada tanggal ini."
                                    else -> "Belum ada agenda atau tugas pada tanggal ini."
                                },
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                dayItems.forEachIndexed { idx, item ->
                    if (isViewingToday && idx == nowInsertIndex) {
                        item(key = "now_marker_before_$idx") {
                            TimelineNowIndicator(nowHHmm = nowHHmm)
                        }
                    }
                    item(key = "timeline_${item.isTask}_${item.isClassAssignment}_${item.id}_${idx}") {
                        TimelineEventRow(
                            item = item,
                            hasConflict = !item.isTask && item.id in conflictingIds,
                            ongoingProgress = DayTimelineHelper.computeOngoingProgress(item, isViewingToday, nowMinutes),
                            isFirst = idx == 0,
                            isLast = idx == dayItems.lastIndex,
                            onToggleTask = if (item.isTask) ({ handleToggleTask(item) }) else null,
                            onStartFocus = if (item.isTask && !item.isDone) ({ viewModel.startFocusForTask(item.title) }) else null,
                            onPreviewImage = { previewImageUri = it },
                            onError = { viewModel.showToast(it) },
                            onClick = { handleItemClick(item) }
                        )
                    }
                    freeSlots[idx]?.let { gap ->
                        item(key = "free_slot_$idx") {
                            TimelineFreeSlotRow(
                                slot = gap,
                                onFillWithFocus = {
                                    viewModel.setFocusHubTab(FocusHubTab.POMODORO)
                                    viewModel.navigateToTab(MainTab.Fokus)
                                },
                                onAddEvent = {
                                    viewModel.openEventSheetWithPrefill(
                                        dateKey = selectedDateKey,
                                        startTime = gap.startTime,
                                        endTime = gap.endTime
                                    )
                                }
                            )
                        }
                    }
                }
                if (isViewingToday && nowInsertIndex == dayItems.size) {
                    item(key = "now_marker_end") {
                        TimelineNowIndicator(nowHHmm = nowHHmm)
                    }
                }
            }
        }

        // Minggu view items (with distinct Event vs Task cards + conflicts + inline task toggle)
        if (calendarView == "Minggu") {
            weekDays.forEach { d ->
                val key = CMRDefaults.toDateKey(d)
                val items = agendaGroups[key].orEmpty()
                val dayConflictIds = conflictingIdsByDate[key].orEmpty()
                val isDayToday = key == todayKey

                item(key = "week_header_$key") {
                    Text(
                        text = CMRDefaults.formatIndonesianDate(key),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isDayToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (isDayToday) FontWeight.Bold else FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                if (items.isEmpty()) {
                    item(key = "week_empty_$key") {
                        Text(
                            text = "Kosong.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                        )
                    }
                } else {
                    items(items, key = { "week_${it.isTask}_${it.isClassAssignment}_${it.id}_$key" }) { item ->
                        AgendaItemCard(
                            item = item,
                            timezone = state.timezone,
                            hasConflict = !item.isTask && item.id in dayConflictIds,
                            ongoingProgress = DayTimelineHelper.computeOngoingProgress(item, isDayToday, nowMinutes),
                            onToggleTask = if (item.isTask) ({ handleToggleTask(item) }) else null,
                            onStartFocus = if (item.isTask && !item.isDone) ({ viewModel.startFocusForTask(item.title) }) else null,
                            onPreviewImage = { previewImageUri = it },
                            onError = { viewModel.showToast(it) },
                            onClick = { handleItemClick(item) }
                        )
                    }
                }
            }
        }

        // Agenda view (all grouped by date with distinct Event vs Task cards + conflicts)
        if (calendarView == "Agenda") {
            if (agendaGroups.isEmpty()) {
                item {
                    Text("Belum ada agenda atau tugas.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                agendaGroups.forEach { (dateKey, items) ->
                    val dayConflictIds = conflictingIdsByDate[dateKey].orEmpty()
                    val isDayToday = dateKey == todayKey
                    item(key = "agenda_header_$dateKey") {
                        Text(
                            text = CMRDefaults.formatIndonesianDate(dateKey),
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isDayToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = if (isDayToday) FontWeight.Bold else FontWeight.SemiBold,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                    items(items, key = { "agenda_${it.isTask}_${it.isClassAssignment}_${it.id}_$dateKey" }) { item ->
                        AgendaItemCard(
                            item = item,
                            timezone = state.timezone,
                            hasConflict = !item.isTask && item.id in dayConflictIds,
                            ongoingProgress = DayTimelineHelper.computeOngoingProgress(item, isDayToday, nowMinutes),
                            onToggleTask = if (item.isTask) ({ handleToggleTask(item) }) else null,
                            onStartFocus = if (item.isTask && !item.isDone) ({ viewModel.startFocusForTask(item.title) }) else null,
                            onPreviewImage = { previewImageUri = it },
                            onError = { viewModel.showToast(it) },
                            onClick = { handleItemClick(item) }
                        )
                    }
                }
            }
        }

        // Add event button (prefills the currently viewed calendar date!)
        item {
            Button(
                onClick = { viewModel.openEventSheetWithPrefill(dateKey = selectedDateKey) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("calendar_add_event_button"),
                colors = ButtonDefaults.buttonColors(containerColor = CMRPrimary)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (selectedDateKey == todayKey) "Tambah acara hari ini" else "Tambah acara (${CMRDefaults.formatIndonesianDate(selectedDateKey, "d MMM")})",
                    fontWeight = FontWeight.Bold
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(80.dp))
        }
    }
}

@Composable
fun AgendaItemCard(
    item: CalendarCombinedItem,
    timezone: String,
    hasConflict: Boolean = false,
    ongoingProgress: Float? = null,
    onToggleTask: (() -> Unit)? = null,
    onStartFocus: (() -> Unit)? = null,
    onPreviewImage: (String) -> Unit = {},
    onError: (String) -> Unit = {},
    onClick: () -> Unit
) {
    CalendarDistinctCard(
        item = item,
        timezone = timezone,
        hasConflict = hasConflict,
        ongoingProgress = ongoingProgress,
        onToggleTask = onToggleTask,
        onStartFocus = onStartFocus,
        onPreviewImage = onPreviewImage,
        onError = onError,
        onClick = onClick
    )
}
