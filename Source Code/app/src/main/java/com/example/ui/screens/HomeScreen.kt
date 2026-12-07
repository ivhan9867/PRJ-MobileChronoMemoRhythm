package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import com.example.ui.i18n.CMRLang
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.ui.theme.*
import com.example.util.DailyPrayerSchedule
import com.example.util.NextPrayerInfo
import com.example.util.PrayerTimesCalculator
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
    val lang = LocalAppLanguage.current
    val hour = nowCal.get(Calendar.HOUR_OF_DAY)
    val greeting = remember(hour, lang) {
        if (CMRLang.isEn(lang)) {
            when {
                hour < 12 -> "Good morning"
                hour < 17 -> "Good afternoon"
                else -> "Good evening"
            }
        } else {
            when {
                hour < 11 -> "Selamat pagi"
                hour < 15 -> "Selamat siang"
                hour < 18 -> "Selamat sore"
                else -> "Selamat malam"
            }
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
    val waterToday = if (state.waterDate == today) state.waterGlassesToday else 0
    val waterGoal = state.waterGoalGlasses.coerceIn(4, 16)

    val prayerSchedule = remember(state.prayerCity, state.timezone, today) {
        PrayerTimesCalculator.calculate(
            cityName = state.prayerCity,
            date = nowCal.time,
            fallbackTimezone = state.timezone
        )
    }
    val nextPrayer = remember(prayerSchedule, nowMillis) {
        PrayerTimesCalculator.getNextPrayer(prayerSchedule, nowCal.time)
    }
    var showPrayerScheduleDialog by remember { mutableStateOf(false) }
    var previewImageUri by remember { mutableStateOf<String?>(null) }

    if (showPrayerScheduleDialog) {
        PrayerScheduleDialog(
            schedule = prayerSchedule,
            nextPrayer = nextPrayer,
            onSelectCity = { city -> viewModel.setPrayerCity(city) },
            onAskCapiPlan = {
                showPrayerScheduleDialog = false
                viewModel.openAgentWithPrompt(
                    "Susun jadwal belajar hari ini yang rapi tanpa bentrok dengan waktu sholat (${prayerSchedule.toPromptSummary()})."
                )
            },
            onDismiss = { showPrayerScheduleDialog = false }
        )
    }

    previewImageUri?.let { uri ->
        FullScreenPhotoPreviewDialog(
            imageUri = uri,
            title = "Pratinjau Foto",
            onDismiss = { previewImageUri = null },
            onError = { viewModel.showToast(it) }
        )
    }

    // Living Capi Companion dynamic mood & reactive student coaching message
    val (capiMood, capiTitle, capiMessage) = remember(
        waterToday,
        waterGoal,
        hour,
        effectiveMood,
        rhythm.overallScore,
        rhythm.todayFocusMinutes,
        rhythm.todayConflicts.size,
        lang
    ) {
        val isEn = CMRLang.isEn(lang)
        when {
            rhythm.todayConflicts.isNotEmpty() -> Triple(
                CapybaraMood.ORGANIZER,
                if (isEn) "Schedule conflict detected!" else "Ada bentrok jadwal nih!",
                if (isEn) "Tap here so Capi AI can move your events cleanly." else "Ketuk di sini biar Capi AI bantu geser jadwalmu dengan rapi."
            )
            waterToday < (waterGoal / 2).coerceAtLeast(2) && hour >= 12 -> Triple(
                CapybaraMood.CHILL_FLOAT,
                if (isEn) "Capi says stay hydrated!" else "Capi ingetin minum air!",
                if (isEn) "Only $waterToday/$waterGoal cups today. Grab a glass to stay sharp." else "Baru $waterToday/$waterGoal gelas hari ini. Yuk minum segelas biar tetap fokus."
            )
            effectiveMood == "Lelah" -> Triple(
                CapybaraMood.CHILL_FLOAT,
                if (isEn) "Take it gentle today" else "Pelan-pelan aja hari ini",
                if (isEn) "Energy is low. Try a light 15m focus block and rest with Capi." else "Energi lagi rendah. Coba fokus ringan 15 menit lalu istirahat bareng Capi."
            )
            rhythm.overallScore >= 75 -> Triple(
                CapybaraMood.HERO_WAVE,
                if (isEn) "Your rhythm is on fire!" else "Ritme harimu on fire!",
                if (isEn) "Score ${rhythm.overallScore}% is going strong. Keep the flow!" else "Skor ${rhythm.overallScore}% terjaga bagus. Pertahankan momentum fokusmu!"
            )
            rhythm.todayFocusMinutes > 0 -> Triple(
                CapybaraMood.FOCUS_MUSIC,
                if (isEn) "Great momentum!" else "Keren, terus lanjut!",
                if (isEn) "${rhythm.todayFocusMinutes} focus minutes logged today." else "Sudah ${rhythm.todayFocusMinutes} menit fokus tercatat hari ini."
            )
            else -> Triple(
                CapybaraMood.HERO_WAVE,
                if (isEn) "Ready to start with Capi?" else "Siap mulai bareng Capi?",
                if (isEn) "Tap to plan classes, tasks, & prayer-friendly study blocks." else "Ketuk untuk susun jadwal kuliah, tugas, & waktu ibadah otomatis."
            )
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen_scroll"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Editorial Greeting Header
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = CMRLang.formatDateKey(today, lang).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.1.sp
                )
                Text(
                    text = "$greeting, ${state.userName}",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // 1b. Living Capi Companion Strip (bright pastel lavender card!)
        item {
            CMRBentoCard(
                onClick = { viewModel.navigateToSub(SubRoute.AsistenAI) },
                shape = RoundedCornerShape(22.dp),
                containerColor = cmrTintedCardColor(CMRCardTone.LAVENDER),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_living_capi_card")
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
                            .size(54.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(PastelLavenderBg),
                        contentAlignment = Alignment.Center
                    ) {
                        CapybaraMascot(
                            mood = capiMood,
                            size = 50.dp
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = capiTitle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = capiMessage,
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 16.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = cmrActivePillContainerColor(),
                        modifier = Modifier.size(32.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = "Tanya Capi AI",
                                tint = CMRLimeMint,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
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
                                text = tr("Progres Ritme Hari Ini", "Today's Rhythm Progress"),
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
                                    label = tr("Agenda Hari Ini", "Today's Events")
                                )
                                ObsidianHeroStatRow(
                                    icon = Icons.Default.TaskAlt,
                                    value = "$totalActiveTasks",
                                    label = tr("Tugas Aktif", "Active Tasks")
                                )
                                ObsidianHeroStatRow(
                                    icon = Icons.Default.Timer,
                                    value = "${rhythm.todayFocusMinutes}/${dailyGoalMinutes}m",
                                    label = tr("Fokus Harian", "Daily Focus")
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
                                Text(tr("Tanya Capi", "Ask Capi"), fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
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
                                Text(tr("Mulai Fokus", "Start Focus"), fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }

        // 2a. Wellness & Ibadah 2-Column Bento Strip (Hydration 1-Tap + Daily Prayer Times / Sleep)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Left: 1-Tap Hydration Tracker (Bright Sky Pastel Card)
                val waterRatio = (waterToday.toFloat() / waterGoal.toFloat()).coerceIn(0f, 1f)
                CMRBentoCard(
                    shape = RoundedCornerShape(22.dp),
                    containerColor = cmrTintedCardColor(CMRCardTone.SKY),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_water_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(CMRSky.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.WaterDrop,
                                        contentDescription = null,
                                        tint = CMRSky,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Text(
                                    text = tr("Air Minum", "Hydration"),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = "$waterToday",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "/ $waterGoal ${tr("gelas", "cups")}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(bottom = 3.dp)
                            )
                        }

                        LinearProgressIndicator(
                            progress = { waterRatio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape),
                            color = if (waterToday >= waterGoal) CMRMint else CMRSky,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (waterToday > 0) {
                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.removeWaterGlass()
                                    },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Remove,
                                            contentDescription = "Kurangi gelas air",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.addWaterGlass()
                                },
                                shape = CircleShape,
                                color = cmrActivePillContainerColor(),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(32.dp)
                                    .testTag("home_add_water_button")
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = null,
                                        tint = CMRLimeMint,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "250ml",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                // Right: Daily Prayer Countdown (Bright Fresh Mint Pastel Card)
                if (state.prayerReminderEnabled) {
                    CMRBentoCard(
                        onClick = { showPrayerScheduleDialog = true },
                        shape = RoundedCornerShape(22.dp),
                        containerColor = cmrTintedCardColor(CMRCardTone.MINT),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_prayer_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(CMRMint.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Mosque,
                                        contentDescription = null,
                                        tint = CMRMint,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Text(
                                    text = prayerSchedule.cityName,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = CMRLang.prayerName(nextPrayer.name, lang),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = nextPrayer.timeHHmm,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }

                            Surface(
                                shape = CircleShape,
                                color = CMRMint.copy(alpha = 0.16f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = CMRLang.prayerCountdown(nextPrayer.minutesRemaining, lang),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CMRMint,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                } else {
                    CMRBentoCard(
                        onClick = { viewModel.navigateToSub(SubRoute.JamTidur) },
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(CMRPrimary.copy(alpha = 0.14f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.NightsStay,
                                        contentDescription = null,
                                        tint = CMRPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                                Text(
                                    text = "Istirahat",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = "Target $sleepDurationLabel",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = state.sleepSchedule.bedtime,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = CMRPrimary.copy(alpha = 0.12f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (latestSleepQuality != null) "Skor $latestSleepQuality/5 ★" else "Bangun ${state.sleepSchedule.wakeTime}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CMRPrimary,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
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
                        text = tr("Agenda berikutnya", "Up next"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(onClick = { viewModel.navigateToTab(MainTab.Kalender) }) {
                        Text(tr("Kalender", "Calendar"), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                }

                if (nextEvent != null) {
                    CMRBentoCard(
                        onClick = { viewModel.navigateToTab(MainTab.Kalender) },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        containerColor = cmrTintedCardColor(CMRCardTone.PEACH)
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
                        text = tr("Prioritas tugas", "Priority tasks"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(
                        onClick = {
                            viewModel.setFocusHubTab(FocusHubTab.TUGAS)
                            viewModel.navigateToTab(MainTab.Fokus)
                        }
                    ) {
                        Text(tr("Lihat semua", "See all"), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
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

        // 8. Recent Notes Compact Card (Clean, non-redundant footer card)
        item {
            CMRBentoCard(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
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
                            Text(tr("Catatan terbaru", "Recent notes"), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                        TextButton(
                            onClick = { viewModel.navigateToSub(SubRoute.Catatan) },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(tr("Buka semua", "See all"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    if (sortedRecentNotes.isEmpty()) {
                        OutlinedButton(
                            onClick = { viewModel.openSheet(SheetType.Note) },
                            shape = CircleShape,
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
                                    shape = RoundedCornerShape(14.dp),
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

        item {
            Spacer(modifier = Modifier.height(96.dp))
        }
    }
}

@Composable
private fun PrayerScheduleDialog(
    schedule: DailyPrayerSchedule,
    nextPrayer: NextPrayerInfo,
    onSelectCity: (String) -> Unit,
    onAskCapiPlan: () -> Unit,
    onDismiss: () -> Unit
) {
    val activePillBg = cmrActivePillContainerColor()
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = tr("Jadwal Sholat Hari Ini", "Today's Prayer Times"),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp
                )
                Text(
                    text = "${schedule.cityName} (${schedule.timezoneLabel}) · ${tr("Standar Kemenag RI", "Kemenag RI Standard")}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Quick city chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PrayerTimesCalculator.PRESET_CITIES.forEach { city ->
                        val isSelected = city.name.equals(schedule.cityName, ignoreCase = true)
                        Surface(
                            onClick = { onSelectCity(city.name) },
                            shape = CircleShape,
                            color = if (isSelected) activePillBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = city.name,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                // 5 Prayer Time Slots
                val lang = LocalAppLanguage.current
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    schedule.allSlots.forEach { slot ->
                        val isNext = !nextPrayer.isTomorrow && nextPrayer.name == slot.name
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isNext) CMRMint.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = if (isNext) BorderStroke(1.dp, CMRMint.copy(alpha = 0.6f)) else null,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = CMRLang.prayerName(slot.name, lang),
                                        fontWeight = if (isNext) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (isNext) {
                                        Surface(
                                            shape = CircleShape,
                                            color = CMRMint
                                        ) {
                                            Text(
                                                text = tr("Berikutnya", "Next"),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = slot.timeHHmm,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    color = if (isNext) CMRMint else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = onAskCapiPlan,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = activePillBg,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = CMRLimeMint, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(tr("Susun Jadwal Anti-Bentrok Sholat", "Plan Prayer-Friendly Schedule"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(tr("Tutup", "Close"), fontWeight = FontWeight.Bold)
            }
        }
    )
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
