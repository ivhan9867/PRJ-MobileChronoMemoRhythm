package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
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
import kotlinx.coroutines.delay
import java.util.*
import kotlin.math.PI
import kotlin.math.sin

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
    val waterMlToday = if (state.waterDate == today) state.waterMlToday else 0
    val waterGoalMl = state.waterGoalMl.coerceIn(500, 6000)

    val prayerSchedule = remember(
        state.prayerCity,
        state.prayerLatitude,
        state.prayerLongitude,
        state.prayerUtcOffset,
        state.timezone,
        today
    ) {
        PrayerTimesCalculator.calculateForState(state, nowCal.time)
    }
    val nextPrayer = remember(prayerSchedule, nowMillis) {
        PrayerTimesCalculator.getNextPrayer(prayerSchedule, nowCal.time)
    }
    var previewImageUri by remember { mutableStateOf<String?>(null) }

    previewImageUri?.let { uri ->
        FullScreenPhotoPreviewDialog(
            imageUri = uri,
            title = tr("Pratinjau Foto", "Photo Preview"),
            onDismiss = { previewImageUri = null },
            onError = { viewModel.showToast(it) }
        )
    }

    // Living Capi Companion dynamic mood & short natural message
    val (capiMood, capiTitle, capiMessage) = remember(
        waterMlToday,
        waterGoalMl,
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
                if (isEn) "Schedule overlap found" else "Ada jadwal yang bentrok",
                if (isEn) "Tap so Capi can shift your slots cleanly." else "Ketuk agar Capi bantu geser jamnya."
            )
            waterMlToday < (waterGoalMl / 2) && hour >= 12 -> Triple(
                CapybaraMood.CHILL_FLOAT,
                if (isEn) "Time for water!" else "Waktunya minum air!",
                if (isEn) "$waterMlToday / $waterGoalMl ml logged today." else "Baru $waterMlToday / $waterGoalMl ml hari ini."
            )
            effectiveMood == "Lelah" -> Triple(
                CapybaraMood.CHILL_FLOAT,
                if (isEn) "Take it easy today" else "Pelan-pelan aja hari ini",
                if (isEn) "Try a short 15m focus block, then rest." else "Coba fokus ringan 15 menit, lalu istirahat."
            )
            rhythm.overallScore >= 75 -> Triple(
                CapybaraMood.HERO_WAVE,
                if (isEn) "Great pace today!" else "Ritme hari ini mantap!",
                if (isEn) "Score ${rhythm.overallScore}% is steady. Keep going." else "Skor ${rhythm.overallScore}% stabil. Pertahankan."
            )
            rhythm.todayFocusMinutes > 0 -> Triple(
                CapybaraMood.FOCUS_MUSIC,
                if (isEn) "Nice focus streak" else "Fokus berjalan bagus",
                if (isEn) "${rhythm.todayFocusMinutes} min logged today." else "${rhythm.todayFocusMinutes} menit tercatat hari ini."
            )
            else -> Triple(
                CapybaraMood.HERO_WAVE,
                if (isEn) "Hey, ready to plan?" else "Halo, siap atur hari ini?",
                if (isEn) "Tap to plan classes and study blocks with Capi." else "Ketuk untuk susun jadwal bareng Capi."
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

        // 2. Bright Ornamented Rhythm Hero Card (Clean, Luminous & Non-Slop)
        item {
            val isDark = MaterialTheme.colorScheme.background == DarkBg
            val heroBrush = if (isDark) {
                Brush.linearGradient(
                    colors = listOf(Color(0xFF1F274D), Color(0xFF2B2252), Color(0xFF1A2F4A))
                )
            } else {
                Brush.linearGradient(
                    colors = listOf(Color(0xFFEBEFFF), Color(0xFFFFF1E6), Color(0xFFF3ECFF))
                )
            }
            val heroTextPrimary = if (isDark) Color.White else CMRObsidian
            val heroTextMuted = if (isDark) Color.White.copy(alpha = 0.72f) else CMRObsidian.copy(alpha = 0.62f)
            val heroBorder = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.92f)

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(
                        elevation = if (isDark) 8.dp else 10.dp,
                        shape = RoundedCornerShape(28.dp),
                        ambientColor = CMRPrimary.copy(alpha = 0.14f),
                        spotColor = CMRPrimary.copy(alpha = 0.16f)
                    ),
                shape = RoundedCornerShape(28.dp),
                color = Color.Transparent,
                border = BorderStroke(1.2.dp, heroBorder)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(heroBrush)
                ) {
                    // Decorative luminous rings, gentle wave ribbon & sparkle stars ornament
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val w = size.width
                        val h = size.height
                        val ringTint = if (isDark) Color.White.copy(alpha = 0.08f) else CMRPrimary.copy(alpha = 0.09f)
                        val orbTint = if (isDark) CMRPrimaryLight.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.65f)
                        val peachTint = if (isDark) CMRAmber.copy(alpha = 0.10f) else Color(0xFFFFD6B8).copy(alpha = 0.45f)

                        // Top-right soft halo & concentric ring
                        drawCircle(
                            color = orbTint,
                            radius = w * 0.28f,
                            center = Offset(w * 0.92f, h * 0.10f)
                        )
                        drawCircle(
                            color = ringTint,
                            radius = w * 0.36f,
                            center = Offset(w * 0.92f, h * 0.10f),
                            style = Stroke(width = 1.6.dp.toPx())
                        )
                        // Bottom-left warm pastel glow
                        drawCircle(
                            color = peachTint,
                            radius = w * 0.24f,
                            center = Offset(w * 0.08f, h * 0.88f)
                        )
                        // Soft translucent curved ribbon across lower card
                        val ribbon = Path().apply {
                            moveTo(0f, h * 0.78f)
                            quadraticTo(w * 0.38f, h * 0.64f, w * 0.72f, h * 0.80f)
                            quadraticTo(w * 0.88f, h * 0.87f, w, h * 0.75f)
                            lineTo(w, h)
                            lineTo(0f, h)
                            close()
                        }
                        drawPath(
                            path = ribbon,
                            color = if (isDark) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.42f)
                        )
                        // Subtle 4-point sparkle stars
                        val starPositions = listOf(
                            Triple(w * 0.78f, h * 0.18f, 5.5.dp.toPx()),
                            Triple(w * 0.86f, h * 0.36f, 3.8.dp.toPx()),
                            Triple(w * 0.14f, h * 0.22f, 4.2.dp.toPx())
                        )
                        starPositions.forEach { (sx, sy, sr) ->
                            val star = Path().apply {
                                moveTo(sx, sy - sr)
                                quadraticTo(sx + sr * 0.22f, sy - sr * 0.22f, sx + sr, sy)
                                quadraticTo(sx + sr * 0.22f, sy + sr * 0.22f, sx, sy + sr)
                                quadraticTo(sx - sr * 0.22f, sy + sr * 0.22f, sx - sr, sy)
                                quadraticTo(sx - sr * 0.22f, sy - sr * 0.22f, sx, sy - sr)
                                close()
                            }
                            drawPath(
                                path = star,
                                color = if (isDark) Color(0xFFFDE68A).copy(alpha = 0.65f) else CMRPrimary.copy(alpha = 0.30f)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Top status & streak row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr("Ritme Hari Ini", "Today's Rhythm"),
                                color = heroTextPrimary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.5.sp
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isDark) CMRLimeMint.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.86f),
                                    border = if (isDark) null else BorderStroke(1.dp, CMRPrimary.copy(alpha = 0.16f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(if (isDark) CMRLimeMint else CMRMint)
                                        )
                                        Text(
                                            text = rhythm.statusLabel,
                                            color = if (isDark) CMRLimeMint else CMRPrimary,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                if (rhythm.focusStreakDays > 0) {
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isDark) CMRAmber.copy(alpha = 0.20f) else Color(0xFFFFF4E0)
                                    ) {
                                        Text(
                                            text = "${rhythm.focusStreakDays}d",
                                            color = if (isDark) Color(0xFFFDE68A) else CMRAmber,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Center split: Luminous Ring on Left + 3 Airy Stat Rows on Right
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            RhythmRingGauge(
                                score = rhythm.overallScore,
                                size = 94.dp,
                                strokeWidth = 10.dp,
                                onDarkSurface = isDark
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                BrightHeroStatRow(
                                    icon = Icons.Default.Event,
                                    accent = CMRPrimary,
                                    value = "${todayEvents.size}",
                                    label = tr("Agenda", "Events"),
                                    primaryInk = heroTextPrimary,
                                    mutedInk = heroTextMuted,
                                    isDark = isDark
                                )
                                BrightHeroStatRow(
                                    icon = Icons.Default.TaskAlt,
                                    accent = CMRTeal,
                                    value = "$totalActiveTasks",
                                    label = tr("Tugas Aktif", "Active Tasks"),
                                    primaryInk = heroTextPrimary,
                                    mutedInk = heroTextMuted,
                                    isDark = isDark
                                )
                                BrightHeroStatRow(
                                    icon = Icons.Default.Timer,
                                    accent = CMRPrimaryPurple,
                                    value = "${rhythm.todayFocusMinutes}/${dailyGoalMinutes}m",
                                    label = tr("Fokus", "Focus"),
                                    primaryInk = heroTextPrimary,
                                    mutedInk = heroTextMuted,
                                    isDark = isDark
                                )
                            }
                        }

                        // 2 Crisp Action Pills
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = { viewModel.navigateToSub(SubRoute.AsistenAI) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isDark) Color.White else CMRPrimary,
                                    contentColor = if (isDark) CMRObsidian else Color.White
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
                                    containerColor = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.90f),
                                    contentColor = heroTextPrimary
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

        // 2a. Ornamented Wellness & Ibadah 2-Column Bento Strip (Hydration -> HydrationScreen, Prayer -> PrayerScreen)
        item {
            val isDark = MaterialTheme.colorScheme.background == DarkBg
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Left: Ornamented Hydration Card -> opens dedicated HydrationScreen
                val waterRatio = (waterMlToday.toFloat() / waterGoalMl.toFloat()).coerceIn(0f, 1f)
                val waterPct = ((waterMlToday.toFloat() / waterGoalMl.toFloat()) * 100f).toInt().coerceAtMost(999)
                val formattedMl = if (waterMlToday >= 1000) {
                    "${waterMlToday / 1000} ${String.format(Locale.US, "%03d", waterMlToday % 1000)}"
                } else {
                    "$waterMlToday"
                }

                CMRBentoCard(
                    onClick = { viewModel.navigateToSub(SubRoute.Hidrasi) },
                    shape = RoundedCornerShape(24.dp),
                    containerColor = cmrTintedCardColor(CMRCardTone.SKY),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_water_card")
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        // Flowing Water Wave & Bubbles Canvas Ornament
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val w = size.width
                            val h = size.height
                            val waveY = h * (0.82f - waterRatio * 0.24f)
                            val backWave = Path().apply {
                                moveTo(0f, waveY + 6.dp.toPx())
                                var x = 0f
                                while (x <= w + 12f) {
                                    val y = waveY + 4.dp.toPx() + sin((x / w) * 2f * PI + 1.1).toFloat() * 5.dp.toPx()
                                    lineTo(x, y)
                                    x += 12f
                                }
                                lineTo(w, h)
                                lineTo(0f, h)
                                close()
                            }
                            drawPath(
                                path = backWave,
                                color = CMRSky.copy(alpha = if (isDark) 0.14f else 0.13f)
                            )
                            val frontWave = Path().apply {
                                moveTo(0f, waveY)
                                var x = 0f
                                while (x <= w + 12f) {
                                    val y = waveY + sin((x / w) * 2f * PI).toFloat() * 4.5.dp.toPx()
                                    lineTo(x, y)
                                    x += 12f
                                }
                                lineTo(w, h)
                                lineTo(0f, h)
                                close()
                            }
                            drawPath(
                                path = frontWave,
                                color = CMRSky.copy(alpha = if (isDark) 0.20f else 0.20f)
                            )
                            // Floating water bubbles
                            drawCircle(
                                color = Color.White.copy(alpha = if (isDark) 0.16f else 0.65f),
                                radius = 5.dp.toPx(),
                                center = Offset(w * 0.84f, h * 0.26f)
                            )
                            drawCircle(
                                color = CMRSky.copy(alpha = 0.24f),
                                radius = 3.dp.toPx(),
                                center = Offset(w * 0.74f, h * 0.44f)
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = if (isDark) 0.14f else 0.55f),
                                radius = 2.5.dp.toPx(),
                                center = Offset(w * 0.89f, h * 0.48f)
                            )
                        }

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
                                            .background(CMRSky.copy(alpha = 0.20f)),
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
                                        text = tr("Air Minum", "Drink"),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = CMRSky.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = "$waterPct%",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CMRSky,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = formattedMl,
                                        fontSize = 21.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "ml",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(bottom = 2.dp)
                                    )
                                }
                                Text(
                                    text = "${tr("Target", "Goal")} $waterGoalMl ml",
                                    fontSize = 10.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        viewModel.addWaterMl(250)
                                    },
                                    shape = CircleShape,
                                    color = if (isDark) CMRSky else Color.White.copy(alpha = 0.94f),
                                    shadowElevation = 2.dp,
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
                                            tint = if (isDark) Color.White else CMRSky,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(Modifier.width(3.dp))
                                        Text(
                                            text = "250ml",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDark) Color.White else CMRObsidian
                                        )
                                    }
                                }
                                Surface(
                                    onClick = { viewModel.navigateToSub(SubRoute.Hidrasi) },
                                    shape = CircleShape,
                                    color = CMRSky.copy(alpha = 0.18f),
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = tr("Buka Hidrasi", "Open Drink"),
                                            tint = CMRSky,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Right: Ornamented Atmospheric Prayer Card -> opens dedicated PrayerScreen
                if (state.prayerReminderEnabled) {
                    CMRBentoCard(
                        onClick = { viewModel.navigateToSub(SubRoute.Ibadah) },
                        shape = RoundedCornerShape(24.dp),
                        containerColor = cmrTintedCardColor(CMRCardTone.MINT),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_prayer_card")
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            // Subtle Mosque Dome Silhouette & Crescent Halo Canvas Ornament
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val w = size.width
                                val h = size.height
                                val domeColor = CMRMint.copy(alpha = if (isDark) 0.16f else 0.15f)
                                val glowColor = CMRMint.copy(alpha = if (isDark) 0.14f else 0.12f)

                                // Soft glowing moon/sun halo top-right
                                drawCircle(
                                    color = glowColor,
                                    radius = w * 0.24f,
                                    center = Offset(w * 0.84f, h * 0.24f)
                                )
                                drawCircle(
                                    color = Color.White.copy(alpha = if (isDark) 0.18f else 0.65f),
                                    radius = w * 0.11f,
                                    center = Offset(w * 0.84f, h * 0.24f)
                                )
                                // Silhouette Mosque Dome & Minaret in bottom-right corner
                                val domePath = Path().apply {
                                    moveTo(w * 0.48f, h)
                                    lineTo(w * 0.48f, h * 0.86f)
                                    // Small minaret
                                    lineTo(w * 0.56f, h * 0.86f)
                                    lineTo(w * 0.56f, h * 0.68f)
                                    lineTo(w * 0.59f, h * 0.62f)
                                    lineTo(w * 0.62f, h * 0.68f)
                                    lineTo(w * 0.62f, h * 0.82f)
                                    // Main dome curve
                                    lineTo(w * 0.67f, h * 0.82f)
                                    quadraticTo(w * 0.67f, h * 0.62f, w * 0.82f, h * 0.54f)
                                    quadraticTo(w * 0.97f, h * 0.62f, w * 0.97f, h * 0.82f)
                                    lineTo(w, h * 0.82f)
                                    lineTo(w, h)
                                    close()
                                }
                                drawPath(path = domePath, color = domeColor)
                                // Tiny spire above dome
                                drawLine(
                                    color = domeColor,
                                    start = Offset(w * 0.82f, h * 0.54f),
                                    end = Offset(w * 0.82f, h * 0.47f),
                                    strokeWidth = 1.6.dp.toPx()
                                )
                            }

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
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(CMRMint.copy(alpha = 0.20f)),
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
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.Default.ChevronRight,
                                        contentDescription = null,
                                        tint = CMRMint,
                                        modifier = Modifier.size(16.dp)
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
                                        fontSize = 21.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = if (isDark) CMRMint.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.88f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = CMRLang.prayerCountdown(nextPrayer.minutesRemaining, lang),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CMRMint,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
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
private fun BrightHeroStatRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: Color,
    value: String,
    label: String,
    primaryInk: Color,
    mutedInk: Color,
    isDark: Boolean
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(if (isDark) accent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.86f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (isDark) CMRLimeMint else accent,
                modifier = Modifier.size(15.dp)
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = value,
                color = primaryInk,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 14.5.sp,
                maxLines = 1,
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum")
            )
            Text(
                text = label,
                color = mutedInk,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
