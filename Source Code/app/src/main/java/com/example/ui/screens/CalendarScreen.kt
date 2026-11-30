package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import android.content.Intent
import androidx.core.net.toUri
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import com.example.data.CMRDefaults
import com.example.model.CMRState
import com.example.model.FocusHubTab
import com.example.model.MainTab
import com.example.model.SheetType
import com.example.ui.components.CMRDatePickerDialog
import com.example.ui.components.DayTimelineHelper
import com.example.ui.components.FullScreenPhotoPreviewDialog
import com.example.ui.components.TimelineEventRow
import com.example.ui.components.TimelineFreeSlotRow
import com.example.ui.components.TimelineNowIndicator
import com.example.ui.components.dateKeyToLocalDate
import com.example.ui.components.openExternalUrl
import com.example.ui.theme.CMRPrimary
import com.example.ui.theme.CMRTeal
import com.example.ui.theme.PrimaryGradient
import com.example.util.RhythmEngine
import com.example.viewmodel.CMRViewModel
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
    val recurrenceLabel: String? = null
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

    previewImageUri?.let { uri ->
        FullScreenPhotoPreviewDialog(
            imageUri = uri,
            title = "Pratinjau Foto",
            onDismiss = { previewImageUri = null },
            onError = { viewModel.showToast(it) }
        )
    }

    val selectedDateKey = remember(calendarDate) { CMRDefaults.toDateKey(calendarDate) }
    val todayKey = CMRDefaults.toDateKey()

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
        val c = Calendar.getInstance()
        c.time = calendarDate
        c
    }
    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH)

    val monthName = remember(calendarDate) {
        SimpleDateFormat("MMMM yyyy", Locale.forLanguageTag("id-ID")).format(calendarDate)
    }

    // Days in month
    val firstDayCal = remember(year, month) {
        val c = Calendar.getInstance()
        c.set(year, month, 1)
        c
    }
    val dayOfWeekFirst = (firstDayCal.get(Calendar.DAY_OF_WEEK) + 5) % 7 // Monday = 0
    val daysInMonth = remember(year, month) {
        val c = Calendar.getInstance()
        c.set(year, month + 1, 0)
        c.get(Calendar.DAY_OF_MONTH)
    }

    // Week days calculation around calendarDate
    val weekDays = remember(calendarDate) {
        val c = Calendar.getInstance()
        c.time = calendarDate
        val dayOfWeek = (c.get(Calendar.DAY_OF_WEEK) + 5) % 7
        c.add(Calendar.DAY_OF_YEAR, -dayOfWeek)
        (0 until 7).map {
            val d = c.time
            c.add(Calendar.DAY_OF_YEAR, 1)
            d
        }
    }

    // Combined items (events + personal tasks + class assignments)
    val combinedItems = remember(state.events, state.tasks, state.classAssignments, state.courses) {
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
                type = "Tugas (${it.priority})",
                isTask = true,
                imageUri = it.imageUri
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
                imageUri = a.imageUri
            )
        }
        (evs + tsks + classTasks).sortedBy { "${it.date}${it.time}" }
    }

    val daysWithItems = remember(combinedItems) {
        combinedItems.map { it.date }.toSet()
    }

    val agendaGroups = remember(combinedItems) {
        combinedItems.groupBy { it.date }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("calendar_screen_scroll"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Title
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Kalender",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "Ruang untuk setiap rencana.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // View Tabs (Hari, Minggu, Bulan, Agenda)
        item {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    listOf("Hari", "Minggu", "Bulan", "Agenda").forEach { viewName ->
                        val selected = calendarView == viewName
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (selected) CMRPrimary else Color.Transparent)
                                .clickable { viewModel.setCalendarView(viewName) }
                                .testTag("calendar_tab_$viewName"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = viewName,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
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

        // Week strip (for Hari & Minggu views)
        if (calendarView == "Hari" || calendarView == "Minggu") {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val dayNames = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
                    weekDays.forEachIndexed { idx, d ->
                        val key = CMRDefaults.toDateKey(d)
                        val isSelected = key == selectedDateKey
                        val isToday = key == todayKey
                        val calDay = Calendar.getInstance().apply { time = d }.get(Calendar.DAY_OF_MONTH)

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(64.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .then(
                                    if (isSelected) Modifier.background(PrimaryGradient)
                                    else Modifier.background(MaterialTheme.colorScheme.surface)
                                )
                                .then(
                                    if (!isSelected && isToday) {
                                        Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                                    } else Modifier
                                )
                                .clickable { viewModel.setCalendarDate(d) }
                                .padding(vertical = 6.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = dayNames[idx],
                                    fontSize = 11.sp,
                                    color = if (isSelected) Color.White else if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "$calDay",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                if (daysWithItems.contains(key)) {
                                    Box(
                                        modifier = Modifier
                                            .size(5.dp)
                                            .clip(CircleShape)
                                            .background(if (isSelected) Color.White else MaterialTheme.colorScheme.secondary)
                                    )
                                } else {
                                    Spacer(modifier = Modifier.size(5.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // Month Grid view
        if (calendarView == "Bulan") {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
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

                        for (r in 0 until rows) {
                            Row(modifier = Modifier.fillMaxWidth()) {
                                for (c in 0 until 7) {
                                    val slotIndex = r * 7 + c
                                    val dayNum = slotIndex - dayOfWeekFirst + 1
                                    if (dayNum in 1..daysInMonth) {
                                        val dayCal = Calendar.getInstance().apply {
                                            set(year, month, dayNum)
                                        }
                                        val d = dayCal.time
                                        val key = CMRDefaults.toDateKey(d)
                                        val isSelected = key == selectedDateKey
                                        val isToday = key == todayKey

                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(42.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (isSelected) CMRPrimary else Color.Transparent)
                                                .then(
                                                    if (!isSelected && isToday) {
                                                        Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(10.dp))
                                                    } else Modifier
                                                )
                                                .clickable {
                                                    viewModel.setCalendarDate(d)
                                                    viewModel.setCalendarView("Hari")
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = "$dayNum",
                                                    fontSize = 12.sp,
                                                    fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Normal,
                                                    color = if (isSelected) Color.White else if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                                )
                                                if (daysWithItems.contains(key)) {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(4.dp)
                                                            .clip(CircleShape)
                                                            .background(if (isSelected) Color.White else MaterialTheme.colorScheme.secondary)
                                                    )
                                                }
                                            }
                                        }
                                    } else {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Hari view items
        if (calendarView == "Hari") {
            val dayConflicts = RhythmEngine.findConflicts(state.events, selectedDateKey)
            val conflictingIds = dayConflicts.flatMap { listOf(it.first.id, it.second.id) }.toSet()

            item {
                Text(
                    text = CMRDefaults.formatIndonesianDate(selectedDateKey),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (dayConflicts.isNotEmpty()) {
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
            val freeSlots = DayTimelineHelper.computeFreeSlots(dayItems)
            val isViewingToday = selectedDateKey == todayKey
            val nowCal = Calendar.getInstance()
            val nowHHmm = String.format(Locale.US, "%02d:%02d", nowCal.get(Calendar.HOUR_OF_DAY), nowCal.get(Calendar.MINUTE))
            val nowMinutes = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)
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
                                text = "Belum ada agenda terjadwal pada tanggal ini.",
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
                    item(key = "timeline_${item.isTask}_${item.id}_${idx}") {
                        TimelineEventRow(
                            item = item,
                            hasConflict = !item.isTask && item.id in conflictingIds,
                            isFirst = idx == 0,
                            isLast = idx == dayItems.lastIndex,
                            onPreviewImage = { previewImageUri = it },
                            onError = { viewModel.showToast(it) },
                            onClick = {
                                if (item.isClassAssignment) {
                                    viewModel.navigateToTab(MainTab.Kelas)
                                    item.courseId?.let { viewModel.setSelectedCourse(it) }
                                } else if (item.isTask) {
                                    viewModel.openSheet(SheetType.Task, item.id)
                                } else {
                                    viewModel.openSheet(SheetType.Event, item.id)
                                }
                            }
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
                                onAddEvent = { viewModel.openSheet(SheetType.Event) }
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

        // Minggu view items
        if (calendarView == "Minggu") {
            weekDays.forEach { d ->
                val key = CMRDefaults.toDateKey(d)
                val items = agendaGroups[key].orEmpty()

                item {
                    Text(
                        text = CMRDefaults.formatIndonesianDate(key),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                if (items.isEmpty()) {
                    item {
                        Text(
                            text = "Belum ada agenda.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    items(items) { item ->
                        AgendaItemCard(
                            item = item,
                            timezone = state.timezone,
                            onPreviewImage = { previewImageUri = it },
                            onError = { viewModel.showToast(it) }
                        ) {
                            if (item.isClassAssignment) {
                                viewModel.navigateToTab(MainTab.Kelas)
                                item.courseId?.let { viewModel.setSelectedCourse(it) }
                            } else if (item.isTask) {
                                viewModel.openSheet(SheetType.Task, item.id)
                            } else {
                                viewModel.openSheet(SheetType.Event, item.id)
                            }
                        }
                    }
                }
            }
        }

        // Agenda view (all grouped by date)
        if (calendarView == "Agenda") {
            if (agendaGroups.isEmpty()) {
                item {
                    Text("Belum ada agenda.", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            } else {
                agendaGroups.forEach { (dateKey, items) ->
                    item {
                        Text(
                            text = CMRDefaults.formatIndonesianDate(dateKey),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }
                    items(items) { item ->
                        AgendaItemCard(
                            item = item,
                            timezone = state.timezone,
                            onPreviewImage = { previewImageUri = it },
                            onError = { viewModel.showToast(it) }
                        ) {
                            if (item.isClassAssignment) {
                                viewModel.navigateToTab(MainTab.Kelas)
                                item.courseId?.let { viewModel.setSelectedCourse(it) }
                            } else if (item.isTask) {
                                viewModel.openSheet(SheetType.Task, item.id)
                            } else {
                                viewModel.openSheet(SheetType.Event, item.id)
                            }
                        }
                    }
                }
            }
        }

        // Add event button
        item {
            Button(
                onClick = { viewModel.openSheet(SheetType.Event) },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("calendar_add_event_button"),
                colors = ButtonDefaults.buttonColors(containerColor = CMRPrimary)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Tambah acara", fontWeight = FontWeight.Bold)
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
    onPreviewImage: (String) -> Unit = {},
    onError: (String) -> Unit = {},
    onClick: () -> Unit
) {
    val context = LocalContext.current

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            width = if (hasConflict) 1.3.dp else 1.dp,
            color = if (hasConflict) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(
                modifier = Modifier.width(68.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = item.time,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = timezone,
                    fontSize = 10.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = item.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f, fill = false)
                    )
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
                Text(
                    text = "${item.type} · ${item.location.ifBlank { if (item.isOnline) "Daring (Online)" else "Tatap Muka" }}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (item.recurrenceLabel != null) {
                    Spacer(Modifier.height(2.dp))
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
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                if (!item.onlineMeetingUrl.isNullOrBlank() || !item.mapsUrl.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        item.onlineMeetingUrl?.takeIf { it.isNotBlank() }?.let { meetUrl ->
                            AssistChip(
                                onClick = {
                                    openExternalUrl(context, meetUrl, onError)
                                },
                                label = { Text("🎥 Link Rapat", fontSize = 11.sp) }
                            )
                        }
                        item.mapsUrl?.takeIf { it.isNotBlank() }?.let { mapUrl ->
                            AssistChip(
                                onClick = {
                                    openExternalUrl(context, mapUrl, onError)
                                },
                                label = { Text("📍 Maps", fontSize = 11.sp) }
                            )
                        }
                    }
                }
            }
            if (item.imageUri != null) {
                AsyncImage(
                    model = item.imageUri,
                    contentDescription = "Lihat Foto",
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onPreviewImage(item.imageUri) },
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                )
            }
            Icon(
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
