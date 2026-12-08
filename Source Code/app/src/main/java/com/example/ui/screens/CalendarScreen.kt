package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CMRDefaults
import com.example.model.CMRState
import com.example.model.CalendarEventItem
import com.example.model.FocusHubTab
import com.example.model.MainTab
import com.example.model.SheetType
import com.example.ui.components.CMRBentoCard
import com.example.ui.components.CMRCardTone
import com.example.ui.components.CMRDatePickerDialog
import com.example.ui.components.CapybaraMascot
import com.example.ui.components.CapybaraMood
import com.example.ui.components.CalendarDistinctCard
import com.example.ui.components.DayTimelineHelper
import com.example.ui.components.FullScreenPhotoPreviewDialog
import com.example.ui.components.TimelineEventRow
import com.example.ui.components.TimelineFreeSlotRow
import com.example.ui.components.TimelineNowIndicator
import com.example.ui.components.cmrActivePillContainerColor
import com.example.ui.components.cmrMintAccent
import com.example.ui.components.cmrSkyAccent
import com.example.ui.components.cmrTintedCardColor
import com.example.ui.components.dateKeyToLocalDate
import com.example.ui.components.openExternalUrl
import com.example.ui.i18n.CMRLang
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.ui.theme.*
import com.example.util.PrayerTimesCalculator
import com.example.util.RhythmEngine
import com.example.viewmodel.CMRViewModel
import kotlinx.coroutines.delay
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
    val lang = LocalAppLanguage.current
    val context = LocalContext.current
    val calendarDate by viewModel.calendarDate.collectAsState()
    val calendarView by viewModel.calendarView.collectAsState()
    var previewImageUri by remember { mutableStateOf<String?>(null) }
    var showJumpDatePicker by remember { mutableStateOf(false) }
    var showRangeDropdown by remember { mutableStateOf(false) }
    var typeFilter by remember { mutableStateOf("Semua") } // Semua, Acara, Tugas
    var selectedEventForAction by remember { mutableStateOf<CalendarEventItem?>(null) }

    // Remember last non-agenda granularity (Hari, Minggu, Bulan) when toggling back from Agenda
    var lastCalendarGranularity by remember { mutableStateOf("Hari") }
    LaunchedEffect(calendarView) {
        if (calendarView in listOf("Hari", "Minggu", "Bulan")) {
            lastCalendarGranularity = calendarView
        }
    }

    // Live clock ticker every 30s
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

    val waterToday = if (state.waterDate == todayKey) state.waterGlassesToday else 0
    val waterGoal = state.waterGoalGlasses.coerceIn(4, 16)

    previewImageUri?.let { uri ->
        FullScreenPhotoPreviewDialog(
            imageUri = uri,
            title = tr("Pratinjau Foto", "Photo Preview"),
            onDismiss = { previewImageUri = null },
            onError = { viewModel.showToast(it) }
        )
    }

    selectedEventForAction?.let { targetEvent ->
        CalendarEventActionDialog(
            event = targetEvent,
            state = state,
            waterToday = waterToday,
            waterGoal = waterGoal,
            onPushReminder = {
                viewModel.triggerInstantEventReminder(targetEvent)
            },
            onLaunchPomodoro = {
                selectedEventForAction = null
                viewModel.startFocusFromEvent(targetEvent)
            },
            onAddWater = { viewModel.addWaterGlass() },
            onOpenUrl = { url -> openExternalUrl(context, url) { viewModel.showToast(it) } },
            onPreviewPhoto = { uri ->
                selectedEventForAction = null
                previewImageUri = uri
            },
            onEditEvent = {
                selectedEventForAction = null
                viewModel.openSheet(SheetType.Event, targetEvent.id)
            },
            onDismiss = { selectedEventForAction = null }
        )
    }

    val selectedDateKey = remember(calendarDate) { CMRDefaults.toDateKey(calendarDate) }

    if (showJumpDatePicker) {
        CMRDatePickerDialog(
            initialDateKey = selectedDateKey,
            title = tr("Lompat ke Tanggal", "Jump to Date"),
            onDismiss = { showJumpDatePicker = false },
            onConfirm = { picked ->
                dateKeyToLocalDate(picked)?.let { viewModel.setCalendarDate(it) }
                showJumpDatePicker = false
            }
        )
    }

    val cal = remember(calendarDate) {
        Calendar.getInstance().apply { time = calendarDate }
    }
    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH)
    val monthName = remember(calendarDate, lang) { CMRLang.formatMonthYear(calendarDate, lang) }

    val firstDayCal = remember(year, month) {
        Calendar.getInstance().apply { set(year, month, 1) }
    }
    val dayOfWeekFirst = (firstDayCal.get(Calendar.DAY_OF_WEEK) + 5) % 7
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

    val allCombinedItems = remember(state.events, state.tasks, state.classAssignments, state.courses, lang) {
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
            val prioDisp = CMRLang.priorityLabel(it.priority, lang)
            CalendarCombinedItem(
                id = it.id,
                title = it.title,
                date = it.date,
                time = it.time,
                end = it.time,
                location = it.description,
                type = if (it.done) CMRLang.tr(lang, "Tugas (Selesai)", "Task (Done)") else "${CMRLang.tr(lang, "Tugas", "Task")} ($prioDisp)",
                isTask = true,
                imageUri = it.imageUri,
                isDone = it.done,
                priority = it.priority
            )
        }
        val classTasks = state.classAssignments.map { a ->
            val cName = courseNames[a.courseId] ?: CMRLang.tr(lang, "Kelas", "Class")
            val prioDisp = CMRLang.priorityLabel(a.priority, lang)
            CalendarCombinedItem(
                id = a.id,
                title = "$cName · ${a.title}",
                date = a.dueDate,
                time = a.dueTime,
                end = a.dueTime,
                location = a.description.ifBlank { CMRLang.tr(lang, "Tugas Kelas", "Class Assignment") },
                type = if (a.completed) CMRLang.tr(lang, "Tugas Kelas (Selesai)", "Class Task (Done)") else "${CMRLang.tr(lang, "Tugas Kelas", "Class Task")} ($prioDisp)",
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

    val daysWithEvents = remember(allCombinedItems) {
        allCombinedItems.filter { !it.isTask }.map { it.date }.toSet()
    }
    val daysWithTasks = remember(allCombinedItems) {
        allCombinedItems.filter { it.isTask }.map { it.date }.toSet()
    }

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
            val rawEvent = state.events.find { it.id == item.id }
            if (rawEvent != null) {
                selectedEventForAction = rawEvent
            } else {
                viewModel.openSheet(SheetType.Event, item.id)
            }
        }
    }

    val handleToggleTask: (CalendarCombinedItem) -> Unit = { item ->
        if (item.isClassAssignment) {
            viewModel.toggleClassAssignment(item.id)
        } else {
            viewModel.toggleTask(item.id)
        }
    }

    val isAgendaMode = calendarView == "Agenda"
    val isDark = MaterialTheme.colorScheme.background == DarkBg
    val selectedDayCircleBg = if (isDark) CMRPrimary else SunnyYellowAccent
    val selectedDayCircleFg = if (isDark) Color.White else CMRObsidian
    val dayNames = remember(lang) { CMRLang.dayShortNames(lang) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("calendar_screen_scroll"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Clean Minimal Header (Mombo style)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp), modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("Kalender", "Calendar"),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = tr("Ringkas jadwal harian, fokus, dan agenda.", "Your calm daily schedule, focus & agenda."),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                // Compact Granularity Switcher (Hari / Minggu / Bulan) when not in Agenda tab
                if (!isAgendaMode) {
                    Box {
                        val currentRangeLabel = when (calendarView) {
                            "Minggu" -> tr("Minggu", "Week")
                            "Bulan" -> tr("Bulan", "Month")
                            else -> tr("Hari", "Day")
                        }
                        Surface(
                            onClick = { showRangeDropdown = true },
                            shape = CircleShape,
                            color = cmrTintedCardColor(CMRCardTone.LAVENDER),
                            border = BorderStroke(1.dp, CMRPrimary.copy(alpha = 0.25f)),
                            modifier = Modifier.testTag("calendar_range_dropdown")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = currentRangeLabel,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Icon(
                                    imageVector = Icons.Default.KeyboardArrowDown,
                                    contentDescription = tr("Ubah tampilan kalender", "Change calendar range"),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        DropdownMenu(
                            expanded = showRangeDropdown,
                            onDismissRequest = { showRangeDropdown = false }
                        ) {
                            listOf(
                                Triple("Hari", tr("Tampilan Hari", "Day View"), Icons.Default.ViewDay),
                                Triple("Minggu", tr("Tampilan Minggu", "Week View"), Icons.Default.ViewWeek),
                                Triple("Bulan", tr("Tampilan Bulan", "Month View"), Icons.Default.CalendarMonth)
                            ).forEach { (key, label, icon) ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = label,
                                            fontWeight = if (calendarView == key) FontWeight.Bold else FontWeight.Normal,
                                            color = if (calendarView == key) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (calendarView == key) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    },
                                    onClick = {
                                        viewModel.setCalendarView(key)
                                        showRangeDropdown = false
                                    },
                                    modifier = Modifier.testTag("calendar_tab_$key")
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Simplified 2-Mode Switcher: Hari (Calendar) | Agenda
        item {
            val activePillBg = cmrActivePillContainerColor()
            CMRBentoCard(
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(5.dp)) {
                    listOf(
                        Triple(false, tr("Hari", "Day"), "Hari"),
                        Triple(true, tr("Agenda", "Agenda"), "Agenda")
                    ).forEach { (isAgendaTab, label, tagKey) ->
                        val selected = isAgendaMode == isAgendaTab
                        val pillBg by animateColorAsState(
                            targetValue = if (selected) activePillBg else Color.Transparent,
                            animationSpec = tween(220),
                            label = "cal_tab_bg_$tagKey"
                        )
                        val pillFg by animateColorAsState(
                            targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            animationSpec = tween(220),
                            label = "cal_tab_fg_$tagKey"
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clip(CircleShape)
                                .background(pillBg)
                                .clickable {
                                    if (isAgendaTab) {
                                        viewModel.setCalendarView("Agenda")
                                    } else {
                                        viewModel.setCalendarView(lastCalendarGranularity)
                                    }
                                }
                                .testTag("calendar_tab_$tagKey"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = pillFg
                            )
                        }
                    }
                }
            }
        }

        // 3. Clean Month Navigation + Today Chip
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = { viewModel.changeMonth(-1) },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.ChevronLeft,
                            contentDescription = tr("Bulan sebelumnya", "Previous month"),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { showJumpDatePicker = true },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.testTag("calendar_jump_date_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = tr("Pilih Tanggal", "Pick Date"),
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = monthName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    if (selectedDateKey != todayKey) {
                        Surface(
                            onClick = { viewModel.setCalendarDate(Date()) },
                            shape = CircleShape,
                            color = cmrTintedCardColor(CMRCardTone.SUNNY),
                            modifier = Modifier.testTag("calendar_today_button")
                        ) {
                            Text(
                                text = tr("Hari Ini", "Today"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isDark) Color(0xFFFDE68A) else CMRObsidian,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                Surface(
                    onClick = { viewModel.changeMonth(1) },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = tr("Bulan berikutnya", "Next month"),
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // 4. Mombo-Style Airy Week Strip (Sunny Highlight Selected Circle)
        if (calendarView == "Hari" || calendarView == "Minggu") {
            item {
                val weekDayCal = remember { Calendar.getInstance() }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    weekDays.forEachIndexed { idx, d ->
                        val key = CMRDefaults.toDateKey(d)
                        val isSelected = key == selectedDateKey
                        val isToday = key == todayKey
                        val hasEv = key in daysWithEvents
                        val hasTsk = key in daysWithTasks
                        weekDayCal.time = d
                        val calDay = weekDayCal.get(Calendar.DAY_OF_MONTH)

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(22.dp))
                                .clickable { viewModel.setCalendarDate(d) }
                                .padding(vertical = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = dayNames[idx],
                                fontSize = 11.sp,
                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected || isToday) MaterialTheme.colorScheme.onBackground else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Surface(
                                shape = CircleShape,
                                color = when {
                                    isSelected -> selectedDayCircleBg
                                    isToday -> cmrTintedCardColor(CMRCardTone.LAVENDER)
                                    else -> MaterialTheme.colorScheme.surface
                                },
                                border = BorderStroke(
                                    width = if (isToday && !isSelected) 1.5.dp else 1.dp,
                                    color = when {
                                        isSelected -> Color.Transparent
                                        isToday -> MaterialTheme.colorScheme.primary
                                        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                                    }
                                ),
                                shadowElevation = if (isSelected) 4.dp else 1.dp,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "$calDay",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = when {
                                            isSelected -> selectedDayCircleFg
                                            isToday -> MaterialTheme.colorScheme.primary
                                            else -> MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                }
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

        // 5. Smart Bright Calendar Recommendation Card (Mombo "Today's Check-in" Highlight!)
        if (!isAgendaMode) {
            item {
                val dayConflicts = conflictsByDate[selectedDateKey].orEmpty()
                val dayEvents = state.events.filter { it.date == selectedDateKey }.sortedBy { it.time }
                val studyEvent = dayEvents.firstOrNull { it.type == "Belajar" || it.type == "Kelas" }
                val nextPrayerText = if (state.prayerReminderEnabled) {
                    val sched = PrayerTimesCalculator.calculateForState(state, nowCal.time)
                    val np = PrayerTimesCalculator.getNextPrayer(sched, nowCal.time)
                    "${CMRLang.prayerName(np.name, lang)} ${np.timeHHmm}"
                } else null

                val (recTitle, recDesc, recCta, recAction) = when {
                    dayConflicts.isNotEmpty() -> Quadruple(
                        tr("Ada ${dayConflicts.size} jadwal bentrok", "${dayConflicts.size} schedule conflicts"),
                        tr("Biar Capi AI geser salah satu acara ke jam kosong yang rapi.", "Let Capi AI move one event to a clean open slot."),
                        tr("Rapikan dengan Capi", "Fix with Capi AI")
                    ) {
                        val detail = dayConflicts.joinToString("; ") {
                            "${it.first.title} [id=${it.first.id}] (${it.first.time}-${it.first.end}) vs ${it.second.title} [id=${it.second.id}] (${it.second.time}-${it.second.end})"
                        }
                        viewModel.openAgentWithPrompt(
                            CMRLang.tr(
                                lang,
                                "Tolong rapikan bentrok jadwal tanggal $selectedDateKey: $detail",
                                "Please resolve the schedule conflict on $selectedDateKey: $detail"
                            )
                        )
                    }
                    studyEvent != null -> Quadruple(
                        studyEvent.title,
                        tr(
                            "Jadwal belajar ${studyEvent.time}–${studyEvent.end} siap dijalankan langsung di Pomodoro.",
                            "Your ${studyEvent.time}–${studyEvent.end} study block is ready for Pomodoro."
                        ),
                        tr("Mulai di Pomodoro", "Launch Pomodoro")
                    ) {
                        viewModel.startFocusFromEvent(studyEvent)
                    }
                    else -> Quadruple(
                        tr("Jadwal hari ini cukup lega", "Your day looks open"),
                        tr(
                            "Waktu pas untuk mulai satu sesi fokus santai bersama Capi.",
                            "A calm window to start a focused study session with Capi."
                        ),
                        tr("Mulai Sesi Fokus", "Start Focus Session")
                    ) {
                        viewModel.setFocusHubTab(FocusHubTab.POMODORO)
                        viewModel.navigateToTab(MainTab.Fokus)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(26.dp),
                    color = if (isDark) DarkTintSunny else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.2.dp, if (isDark) CMRAmber.copy(alpha = 0.35f) else Color.White.copy(alpha = 0.90f)),
                    shadowElevation = if (isDark) 2.dp else 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calendar_recommendation_card")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (isDark) Modifier else Modifier.background(SunnyCardGradient))
                    ) {
                        // Subtle sun-halo & cloud ornaments behind Recommendation card
                        Canvas(modifier = Modifier.matchParentSize()) {
                            drawCircle(
                                color = if (isDark) CMRAmber.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.55f),
                                radius = size.width * 0.25f,
                                center = Offset(size.width * 0.90f, size.height * 0.16f)
                            )
                            drawCircle(
                                color = if (isDark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.35f),
                                radius = size.width * 0.16f,
                                center = Offset(size.width * 0.12f, size.height * 0.88f)
                            )
                        }
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isDark) CMRAmber.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.72f)
                                ) {
                                    Text(
                                        text = tr("SARAN CAPI", "CAPI TIP"),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.8.sp,
                                        color = if (isDark) Color(0xFFFDE68A) else CMRPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                CapybaraMascot(
                                    mood = if (dayConflicts.isNotEmpty()) CapybaraMood.LOADING_TIRED else CapybaraMood.ORGANIZER,
                                    size = 38.dp,
                                    animated = false
                                )
                            }
                            Text(
                                text = recTitle,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = if (isDark) Color.White else CMRObsidian,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = recDesc,
                                fontSize = 12.5.sp,
                                color = if (isDark) Color.White.copy(alpha = 0.80f) else CMRObsidian.copy(alpha = 0.76f),
                                lineHeight = 18.sp
                            )
                            // Compact scannable status chips (Water & Next Prayer) instead of cluttered prose
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.78f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Default.WaterDrop, contentDescription = null, tint = cmrSkyAccent(), modifier = Modifier.size(13.dp))
                                        Text(
                                            text = "$waterToday/$waterGoal ${tr("gelas", "cups")}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isDark) Color.White else CMRObsidian
                                        )
                                    }
                                }
                                if (nextPrayerText != null) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.78f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Default.Mosque, contentDescription = null, tint = cmrMintAccent(), modifier = Modifier.size(13.dp))
                                            Text(
                                                text = nextPrayerText,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = if (isDark) Color.White else CMRObsidian
                                            )
                                        }
                                    }
                                }
                            }
                            Surface(
                                onClick = recAction,
                                shape = CircleShape,
                                color = cmrActivePillContainerColor(),
                                shadowElevation = 2.dp,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 11.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = recCta,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Quick Type Filter Pills (All / Events / Tasks)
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
                    Triple("Semua", "${tr("Semua", "All")} (${allCombinedItems.size})", Icons.Default.Dashboard),
                    Triple("Acara", "${tr("Acara", "Events")} ($eventCount)", Icons.Default.Event),
                    Triple("Tugas", "${tr("Tugas", "Tasks")} ($taskCount)", Icons.Default.TaskAlt)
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
                        shadowElevation = if (isSelected) 3.dp else 1.dp,
                        modifier = Modifier.testTag("calendar_filter_${key.lowercase(Locale.US)}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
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

        // 7. Month Grid View (when selected from Range Dropdown)
        if (calendarView == "Bulan") {
            item {
                CMRBentoCard(
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(modifier = Modifier.fillMaxWidth()) {
                            dayNames.forEach {
                                Text(
                                    text = it,
                                    modifier = Modifier.weight(1f),
                                    textAlign = TextAlign.Center,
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
                                                .clip(CircleShape)
                                                .background(if (isSelected) selectedDayCircleBg else Color.Transparent)
                                                .then(
                                                    if (!isSelected && isToday) {
                                                        Modifier.border(1.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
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
                                                    color = if (isSelected) selectedDayCircleFg else if (isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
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
                                                                .background(if (isSelected) selectedDayCircleFg else MaterialTheme.colorScheme.primary)
                                                        )
                                                    }
                                                    if (hasTsk) {
                                                        Box(
                                                            modifier = Modifier
                                                                .size(4.dp)
                                                                .clip(CircleShape)
                                                                .background(if (isSelected) Color(0xFF7C3AED) else CMRAmber)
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
                                Text(tr("Acara", "Events"), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Box(Modifier.size(6.dp).clip(CircleShape).background(CMRAmber))
                                Text(tr("Tugas", "Tasks"), fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        // 8. Day Timeline View
        if (calendarView == "Hari") {
            val conflictingIds = conflictingIdsByDate[selectedDateKey].orEmpty()

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = CMRLang.formatDateKey(selectedDateKey, lang),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = tr("Ketuk acara untuk aksi", "Tap event for actions"),
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
                    CMRBentoCard(
                        shape = RoundedCornerShape(22.dp),
                        containerColor = cmrTintedCardColor(CMRCardTone.PEACH),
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
                                    "Acara" -> tr("Belum ada acara terjadwal pada tanggal ini.", "No events scheduled for this date.")
                                    "Tugas" -> tr("Tidak ada deadline tugas pada tanggal ini.", "No task deadlines on this date.")
                                    else -> tr("Belum ada agenda atau tugas pada tanggal ini.", "No events or tasks for this date yet.")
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

        // 9. Week View
        if (calendarView == "Minggu") {
            weekDays.forEach { d ->
                val key = CMRDefaults.toDateKey(d)
                val items = agendaGroups[key].orEmpty()
                val dayConflictIds = conflictingIdsByDate[key].orEmpty()
                val isDayToday = key == todayKey

                item(key = "week_header_$key") {
                    Text(
                        text = CMRLang.formatDateKey(key, lang),
                        style = MaterialTheme.typography.labelLarge,
                        color = if (isDayToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (isDayToday) FontWeight.Bold else FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
                if (items.isEmpty()) {
                    item(key = "week_empty_$key") {
                        Text(
                            text = tr("Kosong.", "Clear."),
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

        // 10. Agenda View (Semua Acara: Ornamented Summary Header + Pastel Event Cards)
        if (calendarView == "Agenda") {
            item {
                CMRBentoCard(
                    shape = RoundedCornerShape(24.dp),
                    containerColor = cmrTintedCardColor(CMRCardTone.LAVENDER),
                    borderColor = if (isDark) CMRPrimary.copy(alpha = 0.26f) else Color.White.copy(alpha = 0.92f),
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            drawCircle(
                                color = if (isDark) CMRPrimary.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.58f),
                                radius = size.width * 0.24f,
                                center = Offset(size.width * 0.92f, size.height * 0.16f)
                            )
                            drawCircle(
                                color = if (isDark) CMRSky.copy(alpha = 0.10f) else Color(0xFFDCEBFF).copy(alpha = 0.50f),
                                radius = size.width * 0.16f,
                                center = Offset(size.width * 0.10f, size.height * 0.88f)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CapybaraMascot(mood = CapybaraMood.ORGANIZER, size = 56.dp)
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text(
                                    text = tr("Semua Acara & Agenda", "All Events & Agenda"),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 15.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = if (filteredItems.isEmpty()) {
                                        tr("Belum ada jadwal tercatat. Tambah acara pertamamu!", "No scheduled items yet. Add your first event!")
                                    } else {
                                        tr(
                                            "${filteredItems.size} item terjadwal dalam ${agendaGroups.size} hari.",
                                            "${filteredItems.size} items scheduled across ${agendaGroups.size} days."
                                        )
                                    },
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
            if (agendaGroups.isNotEmpty()) {
                agendaGroups.forEach { (dateKey, items) ->
                    val dayConflictIds = conflictingIdsByDate[dateKey].orEmpty()
                    val isDayToday = dateKey == todayKey
                    item(key = "agenda_header_$dateKey") {
                        Surface(
                            shape = CircleShape,
                            color = if (isDayToday) CMRPrimary.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            Text(
                                text = CMRLang.formatDateKey(dateKey, lang),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (isDayToday) CMRPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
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

        // 11. Add Event Pill CTA
        item {
            Button(
                onClick = { viewModel.openEventSheetWithPrefill(dateKey = selectedDateKey) },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("calendar_add_event_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = cmrActivePillContainerColor(),
                    contentColor = Color.White
                )
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (selectedDateKey == todayKey) {
                        tr("Tambah acara hari ini", "Add event for today")
                    } else {
                        "${tr("Tambah acara", "Add event")} (${CMRLang.formatDateKey(selectedDateKey, lang, "d MMM", "MMM d")})"
                    },
                    fontWeight = FontWeight.Bold
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(96.dp))
        }
    }
}

private data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun CalendarEventActionDialog(
    event: CalendarEventItem,
    state: CMRState,
    waterToday: Int,
    waterGoal: Int,
    onPushReminder: () -> Unit,
    onLaunchPomodoro: () -> Unit,
    onAddWater: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onPreviewPhoto: (String) -> Unit,
    onEditEvent: () -> Unit,
    onDismiss: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val activePillBg = cmrActivePillContainerColor()

    // Check nearby prayer time relative to this event
    val nearbyPrayerNote = remember(
        event,
        state.prayerReminderEnabled,
        state.prayerCity,
        state.prayerLatitude,
        state.prayerLongitude,
        state.prayerUtcOffset,
        state.timezone,
        lang
    ) {
        if (!state.prayerReminderEnabled) return@remember null
        val sched = PrayerTimesCalculator.calculateForState(state, Date())
        val evStart = RhythmEngine.parseMinutesOfDay(event.time) ?: return@remember null
        val evEnd = RhythmEngine.parseMinutesOfDay(event.end) ?: (evStart + 60)
        val nearby = sched.allSlots.firstOrNull { slot ->
            slot.minutesOfDay in (evStart - 25)..(evEnd + 25)
        }
        if (nearby != null) {
            val pName = CMRLang.prayerName(nearby.name, lang)
            CMRLang.tr(
                lang,
                "Dekat waktu $pName (${nearby.timeHHmm}), sisakan jeda ibadah 15 mnt.",
                "Close to $pName (${nearby.timeHHmm}), keep a 15m prayer break."
            )
        } else {
            val next = PrayerTimesCalculator.getNextPrayer(sched)
            val pName = CMRLang.prayerName(next.name, lang)
            CMRLang.tr(
                lang,
                "Aman · Sholat berikutnya: $pName ${next.timeHHmm}",
                "Clear · Next prayer: $pName ${next.timeHHmm}"
            )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Surface(
                    shape = CircleShape,
                    color = cmrTintedCardColor(
                        when (event.type) {
                            "Belajar" -> CMRCardTone.MINT
                            "Kelas" -> CMRCardTone.LAVENDER
                            else -> CMRCardTone.PEACH
                        }
                    )
                ) {
                    Text(
                        text = CMRLang.eventTypeLabel(event.type, lang),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = event.title,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp
                )
                Text(
                    text = "${CMRLang.formatDateKey(event.date, lang)} · ${event.time}–${event.end} ${state.timezone}",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (event.location.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = if (event.isOnline) Icons.Default.Videocam else Icons.Default.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = event.location,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Quick Links (Meet / Maps / Photo)
                if (!event.onlineMeetingUrl.isNullOrBlank() || !event.mapsUrl.isNullOrBlank() || !event.imageUri.isNullOrBlank()) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        event.onlineMeetingUrl?.takeIf { it.isNotBlank() }?.let { url ->
                            AssistChip(
                                onClick = { onOpenUrl(url) },
                                label = { Text(tr("Buka Rapat", "Join Meeting"), fontSize = 11.sp) },
                                leadingIcon = { Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(15.dp)) }
                            )
                        }
                        event.mapsUrl?.takeIf { it.isNotBlank() }?.let { url ->
                            AssistChip(
                                onClick = { onOpenUrl(url) },
                                label = { Text("Maps", fontSize = 11.sp) },
                                leadingIcon = { Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(15.dp)) }
                            )
                        }
                        event.imageUri?.takeIf { it.isNotBlank() }?.let { uri ->
                            AssistChip(
                                onClick = { onPreviewPhoto(uri) },
                                label = { Text(tr("Foto", "Photo"), fontSize = 11.sp) },
                                leadingIcon = { Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(15.dp)) }
                            )
                        }
                    }
                }

                // Hydration & Prayer Wellness Reminder Box
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cmrTintedCardColor(CMRCardTone.SKY),
                    modifier = Modifier.fillMaxWidth()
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
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Default.WaterDrop, contentDescription = null, tint = CMRSky, modifier = Modifier.size(16.dp))
                                Text(
                                    text = tr(
                                        "Jangan lupa minum air ($waterToday/$waterGoal gelas)",
                                        "Stay hydrated ($waterToday/$waterGoal glasses)"
                                    ),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Surface(
                                onClick = onAddWater,
                                shape = CircleShape,
                                color = CMRSky
                            ) {
                                Text(
                                    text = "+250ml",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        if (nearbyPrayerNote != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.Mosque, contentDescription = null, tint = CMRMint, modifier = Modifier.size(16.dp))
                                Text(
                                    text = nearbyPrayerNote,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }
                }

                // Primary Actions: Launch Pomodoro + Push Notification
                Button(
                    onClick = onLaunchPomodoro,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = activePillBg,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag("event_action_pomodoro")
                ) {
                    Icon(Icons.Default.Timer, contentDescription = null, tint = CMRLimeMint, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (event.type == "Belajar" || event.type == "Kelas") {
                            tr("Jalankan di Sesi Pomodoro", "Start Pomodoro Session")
                        } else {
                            tr("Fokuskan di Pomodoro", "Focus in Pomodoro")
                        },
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }

                FilledTonalButton(
                    onClick = onPushReminder,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("event_action_push_notif")
                ) {
                    Icon(Icons.Default.NotificationsActive, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = tr("Kirim Push Notifikasi Pengingat", "Send Push Notification Reminder"),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onEditEvent) {
                Text(tr("Ubah / Hapus", "Edit / Delete"), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Tutup", "Close"))
            }
        }
    )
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
