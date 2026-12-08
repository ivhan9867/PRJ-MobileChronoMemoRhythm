package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.WbSunny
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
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
import com.example.util.DailyRhythmSnapshot
import com.example.util.PrayerTimesCalculator
import com.example.util.RhythmEngine
import com.example.viewmodel.CMRViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.*
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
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
    val isDark = MaterialTheme.colorScheme.background == DarkBg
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
        state.waterMlToday,
        state.waterGoalMl,
        state.waterDate,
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

    // Reliable continuous looping auto-slide for 3-card Hero Carousel (0 -> 1 -> 2 -> 0)
    val heroPagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })
    val carouselScope = rememberCoroutineScope()
    LaunchedEffect(heroPagerState) {
        while (true) {
            delay(4200L)
            if (!heroPagerState.isScrollInProgress) {
                val nextPage = (heroPagerState.currentPage + 1) % 3
                heroPagerState.animateScrollToPage(
                    page = nextPage,
                    animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    // Shared lightweight ambient animation phase (read strictly inside hero Canvas -> 0 recompositions/sec on HomeScreen!)
    val heroAmbientTransition = rememberInfiniteTransition(label = "home_hero_ambient")
    val heroAmbientPhaseState = heroAmbientTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hero_ambient_phase"
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("home_screen_scroll"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Editorial Greeting Header
        item(key = "home_greeting", contentType = "header") {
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

        // 2. Uniform-Size Auto-Sliding Looping 3-Card Hero Carousel (Rhythm / Hydration Capi / Energy Capi)
        item(key = "home_hero_carousel", contentType = "carousel") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HorizontalPager(
                    state = heroPagerState,
                    pageSpacing = 12.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_hero_carousel")
                ) { page ->
                    val pageOffset = abs((heroPagerState.currentPage - page) + heroPagerState.currentPageOffsetFraction).coerceIn(0f, 1f)
                    val cardMotionMod = Modifier.graphicsLayer {
                        val s = 1f - pageOffset * 0.04f
                        scaleX = s
                        scaleY = s
                        alpha = 1f - pageOffset * 0.16f
                    }
                    Box(modifier = cardMotionMod) {
                        when (page) {
                            0 -> HomeRhythmHeroSlide(
                                rhythm = rhythm,
                                todayEventsCount = todayEvents.size,
                                totalActiveTasks = totalActiveTasks,
                                dailyGoalMinutes = dailyGoalMinutes,
                                isDark = isDark,
                                ambientPhaseState = heroAmbientPhaseState,
                                onAskCapi = { viewModel.navigateToSub(SubRoute.AsistenAI) },
                                onStartFocus = {
                                    viewModel.setFocusHubTab(FocusHubTab.POMODORO)
                                    viewModel.navigateToTab(MainTab.Fokus)
                                }
                            )
                            1 -> HomeHydrationCapiSlide(
                                waterMlToday = waterMlToday,
                                waterGoalMl = waterGoalMl,
                                isDark = isDark,
                                ambientPhaseState = heroAmbientPhaseState,
                                onAddWater = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.addWaterMl(250)
                                },
                                onOpenHydration = { viewModel.navigateToSub(SubRoute.Hidrasi) }
                            )
                            else -> HomeEnergyCapiSlide(
                                selectedMood = effectiveMood,
                                currentFocusMinutes = state.studySchedule.focusMinutes,
                                isDark = isDark,
                                ambientPhaseState = heroAmbientPhaseState,
                                onSelectMood = { mood ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.setDailyMood(mood)
                                },
                                onApplyLightPreset = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.applyAdaptivePomodoroPreset(15, 5)
                                }
                            )
                        }
                    }
                }

                // Crisp clickable carousel pill indicators
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val slideLabels = listOf(
                        tr("Ritme", "Rhythm"),
                        tr("Air", "Drink"),
                        tr("Energi", "Energy")
                    )
                    slideLabels.forEachIndexed { idx, label ->
                        val active = heroPagerState.currentPage == idx
                        val pillWidth by animateDpAsState(
                            targetValue = if (active) 24.dp else 7.dp,
                            animationSpec = tween(250),
                            label = "hero_dot_w_$idx"
                        )
                        val pillColor by animateColorAsState(
                            targetValue = if (active) CMRPrimary else MaterialTheme.colorScheme.outlineVariant,
                            animationSpec = tween(250),
                            label = "hero_dot_c_$idx"
                        )
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .height(7.dp)
                                .width(pillWidth)
                                .clip(CircleShape)
                                .background(pillColor)
                                .clickable {
                                    carouselScope.launch { heroPagerState.animateScrollToPage(idx) }
                                }
                                .testTag("home_carousel_dot_$label")
                        )
                    }
                }
            }
        }

        // 2a. Ornamented Wellness & Ibadah 2-Column Bento Strip (Hydration -> HydrationScreen, Prayer -> PrayerScreen)
        item(key = "home_wellness_strip", contentType = "bento_row") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Left: Ornamented Hydration Card -> opens dedicated HydrationScreen
                val skyAccent = cmrSkyAccent()
                val mintAccent = cmrMintAccent()
                val waterRatio = (waterMlToday.toFloat() / waterGoalMl.toFloat()).coerceIn(0f, 1f)
                val waterPct = ((waterMlToday.toFloat() / waterGoalMl.toFloat()) * 100f).toInt().coerceAtMost(999)
                val sep = if (lang == "en") "," else "."
                val formattedMl = if (waterMlToday >= 1000) {
                    "${waterMlToday / 1000}$sep${String.format(Locale.US, "%03d", waterMlToday % 1000)}"
                } else {
                    "$waterMlToday"
                }
                val formattedGoalMl = if (waterGoalMl >= 1000) {
                    "${waterGoalMl / 1000}$sep${String.format(Locale.US, "%03d", waterGoalMl % 1000)}"
                } else {
                    "$waterGoalMl"
                }

                CMRBentoCard(
                    onClick = { viewModel.navigateToSub(SubRoute.Hidrasi) },
                    shape = RoundedCornerShape(24.dp),
                    containerColor = cmrTintedCardColor(CMRCardTone.SKY),
                    borderColor = if (isDark) skyAccent.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.92f),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("home_water_card")
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        val homeBackWave = remember { Path() }
                        val homeFrontWave = remember { Path() }
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val w = size.width
                            val h = size.height
                            val waveY = h * (0.82f - waterRatio * 0.24f)
                            homeBackWave.reset()
                            homeBackWave.moveTo(0f, waveY + 6.dp.toPx())
                            var x = 0f
                            while (x <= w + 12f) {
                                val y = waveY + 4.dp.toPx() + sin((x / w) * 2f * PI + 1.1).toFloat() * 5.dp.toPx()
                                homeBackWave.lineTo(x, y)
                                x += 12f
                            }
                            homeBackWave.lineTo(w, h)
                            homeBackWave.lineTo(0f, h)
                            homeBackWave.close()
                            drawPath(
                                path = homeBackWave,
                                color = skyAccent.copy(alpha = if (isDark) 0.16f else 0.13f)
                            )
                            homeFrontWave.reset()
                            homeFrontWave.moveTo(0f, waveY)
                            x = 0f
                            while (x <= w + 12f) {
                                val y = waveY + sin((x / w) * 2f * PI).toFloat() * 4.5.dp.toPx()
                                homeFrontWave.lineTo(x, y)
                                x += 12f
                            }
                            homeFrontWave.lineTo(w, h)
                            homeFrontWave.lineTo(0f, h)
                            homeFrontWave.close()
                            drawPath(
                                path = homeFrontWave,
                                color = skyAccent.copy(alpha = if (isDark) 0.24f else 0.20f)
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = if (isDark) 0.14f else 0.65f),
                                radius = 5.dp.toPx(),
                                center = Offset(w * 0.84f, h * 0.26f)
                            )
                            drawCircle(
                                color = skyAccent.copy(alpha = 0.24f),
                                radius = 3.dp.toPx(),
                                center = Offset(w * 0.74f, h * 0.44f)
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
                                            .size(26.dp)
                                            .clip(CircleShape)
                                            .background(skyAccent.copy(alpha = 0.20f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.WaterDrop,
                                            contentDescription = null,
                                            tint = skyAccent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = tr("Air Minum", "Drink"),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = skyAccent.copy(alpha = 0.18f)
                                ) {
                                    Text(
                                        text = "$waterPct%",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = skyAccent,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    verticalAlignment = Alignment.Bottom,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = formattedMl,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum")
                                    )
                                    Text(
                                        text = "ml",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = skyAccent,
                                        modifier = Modifier.padding(bottom = 2.dp)
                                    )
                                }
                                Text(
                                    text = "${tr("Target", "Goal")} $formattedGoalMl ml",
                                    fontSize = 10.5.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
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
                                    color = if (isDark) skyAccent else Color.White.copy(alpha = 0.94f),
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
                                            tint = if (isDark) DarkBg else skyAccent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(2.dp))
                                        Text(
                                            text = "250ml",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isDark) DarkBg else CMRObsidian,
                                            maxLines = 1
                                        )
                                    }
                                }
                                Surface(
                                    onClick = { viewModel.navigateToSub(SubRoute.Hidrasi) },
                                    shape = CircleShape,
                                    color = skyAccent.copy(alpha = 0.18f),
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = tr("Buka Hidrasi", "Open Drink"),
                                            tint = skyAccent,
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
                    val prayerCityDisplay = prayerSchedule.cityName.ifBlank { tr("Lokasi Anda", "Your Location") }
                    CMRBentoCard(
                        onClick = { viewModel.navigateToSub(SubRoute.Ibadah) },
                        shape = RoundedCornerShape(24.dp),
                        containerColor = cmrTintedCardColor(CMRCardTone.MINT),
                        borderColor = if (isDark) mintAccent.copy(alpha = 0.30f) else Color.White.copy(alpha = 0.92f),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_prayer_card")
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                val w = size.width
                                val h = size.height
                                val domeColor = mintAccent.copy(alpha = if (isDark) 0.18f else 0.15f)
                                val glowColor = mintAccent.copy(alpha = if (isDark) 0.16f else 0.12f)

                                drawCircle(
                                    color = glowColor,
                                    radius = w * 0.24f,
                                    center = Offset(w * 0.84f, h * 0.24f)
                                )
                                drawCircle(
                                    color = Color.White.copy(alpha = if (isDark) 0.16f else 0.65f),
                                    radius = w * 0.11f,
                                    center = Offset(w * 0.84f, h * 0.24f)
                                )
                                val domePath = Path().apply {
                                    moveTo(w * 0.48f, h)
                                    lineTo(w * 0.48f, h * 0.86f)
                                    lineTo(w * 0.56f, h * 0.86f)
                                    lineTo(w * 0.56f, h * 0.68f)
                                    lineTo(w * 0.59f, h * 0.62f)
                                    lineTo(w * 0.62f, h * 0.68f)
                                    lineTo(w * 0.62f, h * 0.82f)
                                    lineTo(w * 0.67f, h * 0.82f)
                                    quadraticTo(w * 0.67f, h * 0.62f, w * 0.82f, h * 0.54f)
                                    quadraticTo(w * 0.97f, h * 0.62f, w * 0.97f, h * 0.82f)
                                    lineTo(w, h * 0.82f)
                                    lineTo(w, h)
                                    close()
                                }
                                drawPath(path = domePath, color = domeColor)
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
                                                .size(26.dp)
                                                .clip(CircleShape)
                                                .background(mintAccent.copy(alpha = 0.20f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Mosque,
                                                contentDescription = null,
                                                tint = mintAccent,
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                        Text(
                                            text = prayerCityDisplay,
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
                                        tint = mintAccent,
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
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum")
                                    )
                                }

                                Surface(
                                    shape = CircleShape,
                                    color = if (isDark) mintAccent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.90f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = CMRLang.prayerCountdown(nextPrayer.minutesRemaining, lang),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = mintAccent,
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
                        shape = RoundedCornerShape(24.dp),
                        containerColor = cmrTintedCardColor(CMRCardTone.LAVENDER),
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
                                    text = tr("Istirahat", "Sleep"),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = "${tr("Target", "Goal")} $sleepDurationLabel",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = state.sleepSchedule.bedtime,
                                    fontSize = 21.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (isDark) CMRPrimary.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.88f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (latestSleepQuality != null) "${tr("Skor", "Score")} $latestSleepQuality/5 ★" else "${tr("Bangun", "Wake")} ${state.sleepSchedule.wakeTime}",
                                    fontSize = 10.5.sp,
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

        // 2b. 3-Column Bento Mini Ring Row (Sleep / Focus / Tasks)
        item(key = "home_mini_pillars", contentType = "pillars") {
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
                CMRBentoCard(
                    shape = RoundedCornerShape(22.dp),
                    containerColor = cmrTintedCardColor(CMRCardTone.PEACH),
                    borderColor = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_conflict_notice")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CapybaraMascot(
                            mood = CapybaraMood.LOADING_TIRED,
                            size = 46.dp
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "${rhythm.todayConflicts.size} ${tr("Bentrok Jadwal", "Schedule Conflicts")}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${firstConflict.first.title} (${firstConflict.first.time}–${firstConflict.first.end}) & ${firstConflict.second.title} (${firstConflict.second.time}–${firstConflict.second.end}).",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 15.sp
                            )
                        }
                        Surface(
                            onClick = {
                                val summary = rhythm.todayConflicts.joinToString("; ") {
                                    "${it.first.title} [id=${it.first.id}] (${it.first.time}-${it.first.end}) bentrok dengan ${it.second.title} [id=${it.second.id}] (${it.second.time}-${it.second.end})"
                                }
                                viewModel.openAgentWithPrompt(
                                    "Tolong rapikan bentrok jadwal saya hari ini dengan menggeser salah satu acara ke slot kosong: $summary"
                                )
                            },
                            shape = CircleShape,
                            color = CMRPrimary
                        ) {
                            Text(
                                text = tr("Rapikan", "Fix"),
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        // 4. Next Agenda Card (Ornamented Pastel Card)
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
                        shape = RoundedCornerShape(24.dp),
                        containerColor = cmrTintedCardColor(CMRCardTone.PEACH),
                        shadowElevation = 3.dp
                    ) {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                drawCircle(
                                    color = Color.White.copy(alpha = if (isDark) 0.06f else 0.52f),
                                    radius = size.height * 0.72f,
                                    center = Offset(size.width * 0.94f, size.height * 0.12f)
                                )
                            }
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
                                            shape = CircleShape,
                                            color = CMRTeal.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                text = if (nextEvent.date == today) {
                                                    nextEvent.type.uppercase()
                                                } else {
                                                    "${nextEvent.type.uppercase()} · ${CMRLang.formatDateKey(nextEvent.date, lang, "d MMM", "MMM d")}"
                                                },
                                                color = CMRTeal,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
                                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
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
                                        text = nextEvent.location.ifBlank {
                                            if (nextEvent.isOnline) tr("Daring (Online)", "Online") else tr("Lokasi belum disetel", "No location set")
                                        },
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
                                                    label = { Text(tr("Buka Rapat", "Join"), fontSize = 11.sp) },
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
                                                    label = { Text(tr("Foto", "Photo"), fontSize = 11.sp) },
                                                    leadingIcon = { Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(15.dp)) }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    CMRBentoCard(
                        shape = RoundedCornerShape(22.dp),
                        containerColor = cmrTintedCardColor(CMRCardTone.PEACH),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CapybaraMascot(mood = CapybaraMood.ORGANIZER, size = 44.dp)
                            Text(
                                text = if (allTodayEventsFinished) tr("Semua agenda hari ini selesai.", "All of today's events are done.")
                                else tr("Belum ada agenda berikutnya.", "No upcoming events yet."),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 12.5.sp,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                onClick = { viewModel.openSheet(SheetType.Event) },
                                shape = CircleShape,
                                color = CMRPrimary
                            ) {
                                Text(
                                    text = tr("Tambah", "Add"),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Redesigned Priority Tasks Card (Vibrant Pastel Framing + Priority Badges + Kawaii Empty State)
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
                    shape = RoundedCornerShape(24.dp),
                    containerColor = cmrTintedCardColor(CMRCardTone.MINT),
                    borderColor = if (isDark) CMRMint.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.92f),
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            drawCircle(
                                color = if (isDark) CMRMint.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.55f),
                                radius = size.width * 0.22f,
                                center = Offset(size.width * 0.92f, size.height * 0.12f)
                            )
                        }
                        val mintAccent = cmrMintAccent()
                        val primaryAccent = cmrPrimaryAccent()
                        val activePillBg = cmrActivePillContainerColor()
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val progress = if (unifiedTodayAndPriorityTasks.isNotEmpty()) {
                                todayCompletedCount.toFloat() / unifiedTodayAndPriorityTasks.size
                            } else 0f

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isDark) mintAccent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.88f)
                                ) {
                                    Text(
                                        text = if (unifiedTodayAndPriorityTasks.isEmpty()) {
                                            tr("Semua beres", "All clear")
                                        } else {
                                            "$todayCompletedCount / ${unifiedTodayAndPriorityTasks.size} ${tr("selesai", "done")}"
                                        },
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = mintAccent,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier
                                        .width(104.dp)
                                        .height(6.dp)
                                        .clip(CircleShape),
                                    color = mintAccent,
                                    trackColor = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.78f)
                                )
                            }

                            if (unifiedTodayAndPriorityTasks.isEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = if (isDark) DarkSurface.copy(alpha = 0.78f) else Color.White.copy(alpha = 0.84f),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        CapybaraMascot(mood = CapybaraMood.PEEK_HI, size = 46.dp, animated = false)
                                        Text(
                                            text = tr("Belum ada tugas hari ini. Tambah satu yuk!", "No tasks for today yet. Add one!"),
                                            fontSize = 12.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            onClick = { viewModel.openSheet(SheetType.Task) },
                                            shape = CircleShape,
                                            color = activePillBg
                                        ) {
                                            Text(
                                                text = tr("Tambah", "Add"),
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    unifiedTodayAndPriorityTasks.take(4).forEach { item ->
                                        val (prioBg, prioFg) = cmrPriorityColors(item.priority)
                                        Surface(
                                            onClick = {
                                                if (item.isClassAssignment && item.courseId != null) {
                                                    viewModel.setSelectedCourse(item.courseId)
                                                    viewModel.navigateToTab(MainTab.Kelas)
                                                } else {
                                                    viewModel.openSheet(SheetType.Task, item.id)
                                                }
                                            },
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (isDark) DarkSurface.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.90f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 9.dp),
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
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Icon(
                                                        imageVector = if (item.done) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                                                        contentDescription = if (item.done) tr("Selesai", "Done") else tr("Belum selesai", "Pending"),
                                                        tint = if (item.done) mintAccent else primaryAccent
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text(
                                                        text = item.title,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None,
                                                        color = if (item.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                                    )
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                    ) {
                                                        Surface(
                                                            shape = CircleShape,
                                                            color = prioBg
                                                        ) {
                                                            Text(
                                                                text = CMRLang.priorityLabel(item.priority, lang),
                                                                fontSize = 9.5.sp,
                                                                fontWeight = FontWeight.Bold,
                                                                color = prioFg,
                                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                                            )
                                                        }
                                                        Text(
                                                            text = "${item.time} · ${item.badge}",
                                                            fontSize = 10.5.sp,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                                if (!item.done) {
                                                    Surface(
                                                        onClick = { viewModel.startFocusForTask(item.title) },
                                                        shape = CircleShape,
                                                        color = primaryAccent.copy(alpha = 0.16f),
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = Icons.Default.Timer,
                                                                contentDescription = tr("Mulai Fokus", "Start Focus"),
                                                                tint = primaryAccent,
                                                                modifier = Modifier.size(16.dp)
                                                            )
                                                        }
                                                    }
                                                }
                                                if (item.imageUri != null) {
                                                    AsyncImage(
                                                        model = item.imageUri,
                                                        contentDescription = tr("Lihat Foto Tugas", "View Task Photo"),
                                                        modifier = Modifier
                                                            .size(32.dp)
                                                            .clip(RoundedCornerShape(8.dp))
                                                            .clickable { previewImageUri = item.imageUri },
                                                        contentScale = ContentScale.Crop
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

        // 6. Compact 7-Day Rhythm Trend Chart (Upgraded Pastel Area + Gradient Bars)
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

        // 7. Redesigned Recent Notes Card (Vibrant Color-Coded Pastel Sticky Cards)
        item {
            CMRBentoCard(
                shape = RoundedCornerShape(24.dp),
                containerColor = cmrTintedCardColor(CMRCardTone.SUNNY),
                borderColor = if (isDark) CMRAmber.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.92f),
                shadowElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawCircle(
                            color = if (isDark) CMRAmber.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.55f),
                            radius = size.width * 0.20f,
                            center = Offset(size.width * 0.90f, size.height * 0.16f)
                        )
                    }
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(CMRAmber.copy(alpha = 0.18f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.EditNote, contentDescription = null, tint = CMRAmber, modifier = Modifier.size(18.dp))
                                }
                                Text(tr("Catatan terbaru", "Recent notes"), fontWeight = FontWeight.ExtraBold, fontSize = 14.5.sp)
                            }
                            Surface(
                                onClick = { viewModel.navigateToSub(SubRoute.Catatan) },
                                shape = CircleShape,
                                color = if (isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.88f)
                            ) {
                                Text(
                                    text = tr("Buka semua", "See all"),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CMRPrimary,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                                )
                            }
                        }

                        if (sortedRecentNotes.isEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (isDark) DarkSurface.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.86f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    CapybaraMascot(mood = CapybaraMood.CHILL_FLOAT, size = 46.dp, animated = false)
                                    Text(
                                        text = tr("Simpan ide kuliah atau rangkuman cepat di sini.", "Jot down lecture ideas or quick notes here."),
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        onClick = { viewModel.openSheet(SheetType.Note) },
                                        shape = CircleShape,
                                        color = CMRPrimary
                                    ) {
                                        Text(
                                            text = tr("Tulis", "Write"),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                val skyA = cmrSkyAccent()
                                val mintA = cmrMintAccent()
                                val amberA = cmrAmberAccent()
                                val primA = cmrPrimaryAccent()
                                sortedRecentNotes.forEach { note ->
                                    val (noteBg, noteAccent) = when (note.color.lowercase()) {
                                        "sky" -> (if (isDark) DarkTintSky else Color(0xFFE7F4FF)) to skyA
                                        "mint", "sage" -> (if (isDark) DarkTintMint else Color(0xFFE4FAEF)) to mintA
                                        "peach", "amber" -> (if (isDark) DarkTintPeach else Color(0xFFFFEFE3)) to amberA
                                        else -> (if (isDark) DarkTintLavender else Color(0xFFEEEBFF)) to primA
                                    }
                                    Surface(
                                        onClick = { viewModel.openSheet(SheetType.Note, note.id) },
                                        shape = RoundedCornerShape(18.dp),
                                        color = noteBg,
                                        border = BorderStroke(1.dp, if (isDark) noteAccent.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.9f)),
                                        shadowElevation = 2.dp,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(104.dp)
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = noteAccent.copy(alpha = 0.16f)
                                                ) {
                                                    Text(
                                                        text = note.label,
                                                        fontSize = 9.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = noteAccent,
                                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                    )
                                                }
                                                if (note.pinned) {
                                                    Icon(
                                                        imageVector = Icons.Default.PushPin,
                                                        contentDescription = tr("Disematkan", "Pinned"),
                                                        tint = noteAccent,
                                                        modifier = Modifier.size(13.dp)
                                                    )
                                                }
                                            }
                                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(
                                                    text = note.title.ifBlank { tr("Tanpa judul", "Untitled") },
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.5.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = note.body.ifBlank { tr("Belum ada isi.", "No content yet.") },
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 2,
                                                    lineHeight = 14.sp,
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
        }

        item {
            Spacer(modifier = Modifier.height(96.dp))
        }
    }
}

private val HOME_HERO_CARD_HEIGHT = 248.dp

/**
 * Hero Carousel Slide 1: Bright Ornamented Daily Rhythm Card (honest 0-100 score + crisp metrics).
 */
@Composable
private fun HomeRhythmHeroSlide(
    rhythm: DailyRhythmSnapshot,
    todayEventsCount: Int,
    totalActiveTasks: Int,
    dailyGoalMinutes: Int,
    isDark: Boolean,
    ambientPhaseState: State<Float>,
    onAskCapi: () -> Unit,
    onStartFocus: () -> Unit
) {
    val heroBrush = if (isDark) {
        Brush.linearGradient(listOf(Color(0xFF232B56), Color(0xFF32265E), Color(0xFF1F3557)))
    } else {
        Brush.linearGradient(listOf(Color(0xFFEBEFFF), Color(0xFFFFF1E6), Color(0xFFF3ECFF)))
    }
    val heroTextPrimary = if (isDark) Color.White else CMRObsidian
    val heroTextMuted = if (isDark) Color.White.copy(alpha = 0.78f) else CMRObsidian.copy(alpha = 0.62f)
    val heroBorder = if (isDark) DarkPrimary.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.94f)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(HOME_HERO_CARD_HEIGHT)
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
                .fillMaxSize()
                .background(heroBrush)
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val ambientPhase = ambientPhaseState.value
                val driftX = cos(ambientPhase) * 10.dp.toPx()
                val driftY = sin(ambientPhase) * 7.dp.toPx()
                val pulse = 0.94f + 0.08f * sin(ambientPhase)

                drawCircle(
                    color = if (isDark) CMRPrimaryLight.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.68f),
                    radius = w * 0.27f * pulse,
                    center = Offset(w * 0.90f + driftX, h * 0.12f + driftY)
                )
                drawCircle(
                    color = if (isDark) Color.White.copy(alpha = 0.10f) else CMRPrimary.copy(alpha = 0.10f),
                    radius = w * 0.35f * pulse,
                    center = Offset(w * 0.90f + driftX, h * 0.12f + driftY),
                    style = Stroke(width = 1.6.dp.toPx())
                )
                drawCircle(
                    color = if (isDark) DarkAmber.copy(alpha = 0.14f) else Color(0xFFFFD6B8).copy(alpha = 0.48f),
                    radius = w * 0.23f,
                    center = Offset(w * 0.09f - driftX * 0.7f, h * 0.86f - driftY * 0.6f)
                )
                val ribbon = Path().apply {
                    moveTo(0f, h * 0.78f + driftY * 0.5f)
                    quadraticTo(w * 0.38f, h * 0.64f - driftY * 0.8f, w * 0.72f, h * 0.80f + driftY * 0.6f)
                    quadraticTo(w * 0.88f, h * 0.87f, w, h * 0.75f - driftY * 0.5f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(
                    path = ribbon,
                    color = if (isDark) Color.White.copy(alpha = 0.06f) else Color.White.copy(alpha = 0.44f)
                )
                // Twinkling sparkle star accents
                val sparkleAlpha = (0.45f + 0.50f * ((sin(ambientPhase * 1.5f) + 1f) * 0.5f))
                val sCenter = Offset(w * 0.76f, h * 0.20f + driftY * 0.4f)
                val sr = 5.5.dp.toPx()
                val star = Path().apply {
                    moveTo(sCenter.x, sCenter.y - sr)
                    quadraticTo(sCenter.x + sr * 0.22f, sCenter.y - sr * 0.22f, sCenter.x + sr, sCenter.y)
                    quadraticTo(sCenter.x + sr * 0.22f, sCenter.y + sr * 0.22f, sCenter.x, sCenter.y + sr)
                    quadraticTo(sCenter.x - sr * 0.22f, sCenter.y + sr * 0.22f, sCenter.x - sr, sCenter.y)
                    quadraticTo(sCenter.x - sr * 0.22f, sCenter.y - sr * 0.22f, sCenter.x, sCenter.y - sr)
                    close()
                }
                drawPath(star, color = (if (isDark) DarkAmber else CMRPrimary).copy(alpha = sparkleAlpha * 0.55f))
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("Ritme Hari Ini", "Today's Rhythm"),
                        color = heroTextPrimary,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.5.sp
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isDark) CMRLimeMint.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.88f),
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    RhythmRingGauge(
                        score = rhythm.overallScore,
                        size = 92.dp,
                        strokeWidth = 10.dp,
                        onDarkSurface = isDark
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        BrightHeroStatRow(
                            icon = Icons.Default.Event,
                            accent = CMRPrimary,
                            value = "$todayEventsCount",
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onAskCapi,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cmrActivePillContainerColor(),
                            contentColor = Color.White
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
                        onClick = onStartFocus,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.92f),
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

/**
 * Hero Carousel Slide 2: Contextual Hydration Reminder Card with Dynamic Kawaii Capi Mood.
 */
@Composable
private fun HomeHydrationCapiSlide(
    waterMlToday: Int,
    waterGoalMl: Int,
    isDark: Boolean,
    ambientPhaseState: State<Float>,
    onAddWater: () -> Unit,
    onOpenHydration: () -> Unit
) {
    val ratio = (waterMlToday.toFloat() / waterGoalMl.toFloat()).coerceIn(0f, 1f)
    val pct = ((waterMlToday.toFloat() / waterGoalMl.toFloat()) * 100f).toInt().coerceAtMost(999)

    val skyAccent = cmrSkyAccent()
    val mintAccent = cmrMintAccent()
    val lang = LocalAppLanguage.current
    val sep = if (lang == "en") "," else "."
    val formattedToday = if (waterMlToday >= 1000) "${waterMlToday / 1000}$sep${String.format(Locale.US, "%03d", waterMlToday % 1000)}" else "$waterMlToday"
    val formattedGoal = if (waterGoalMl >= 1000) "${waterGoalMl / 1000}$sep${String.format(Locale.US, "%03d", waterGoalMl % 1000)}" else "$waterGoalMl"

    val (mood, title, subtitle) = when {
        pct >= 100 -> Triple(
            CapybaraMood.LOVE_HEART,
            tr("Target air tercapai!", "Hydration goal reached!"),
            tr("Keren banget, Capi ikut senang dan segar hari ini.", "Awesome job, Capi feels refreshed with you today.")
        )
        pct >= 70 -> Triple(
            CapybaraMood.DUCK_ON_HEAD,
            tr("Tinggal sedikit lagi!", "Almost at your goal!"),
            tr("Sudah $formattedToday / $formattedGoal ml. Lanjut santai sampai penuh.", "$formattedToday / $formattedGoal ml logged. Almost there.")
        )
        pct >= 35 -> Triple(
            CapybaraMood.PEEK_HI,
            tr("Jangan lupa minum ya!", "Keep sipping water!"),
            tr("Baru $formattedToday / $formattedGoal ml. Yuk tambah segelas biar fokus.", "$formattedToday / $formattedGoal ml so far. Grab a glass to stay sharp.")
        )
        else -> Triple(
            CapybaraMood.THIRSTY_DROOP,
            tr("Waktunya minum air!", "Time to drink water!"),
            tr("Capi mulai haus nih ($formattedToday / $formattedGoal ml). Minum dulu yuk.", "Capi is thirsty ($formattedToday / $formattedGoal ml). Take a sip now.")
        )
    }

    val slideBrush = if (isDark) {
        Brush.linearGradient(listOf(Color(0xFF163052), Color(0xFF1A3F63), Color(0xFF142744)))
    } else {
        Brush.linearGradient(listOf(Color(0xFFE3F4FF), Color(0xFFF0F9FF), Color(0xFFDAF0FF)))
    }
    val inkPrimary = if (isDark) Color.White else CMRObsidian
    val inkMuted = if (isDark) Color.White.copy(alpha = 0.78f) else CMRObsidian.copy(alpha = 0.65f)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(HOME_HERO_CARD_HEIGHT)
            .shadow(
                elevation = if (isDark) 8.dp else 10.dp,
                shape = RoundedCornerShape(28.dp),
                spotColor = skyAccent.copy(alpha = 0.22f)
            )
            .testTag("home_living_capi_card"),
        shape = RoundedCornerShape(28.dp),
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, if (isDark) skyAccent.copy(alpha = 0.34f) else Color.White.copy(alpha = 0.94f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(slideBrush)
        ) {
            val heroWaterWave = remember { Path() }
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val waveY = h * 0.74f
                val sway = sin(ambientPhaseState.value) * 9.dp.toPx()
                heroWaterWave.reset()
                heroWaterWave.moveTo(0f, waveY + sway * 0.4f)
                heroWaterWave.quadraticTo(w * 0.28f, waveY - 16.dp.toPx() - sway, w * 0.56f, waveY + 4.dp.toPx() + sway * 0.5f)
                heroWaterWave.quadraticTo(w * 0.80f, waveY + 18.dp.toPx() - sway * 0.6f, w, waveY - 8.dp.toPx() + sway * 0.4f)
                heroWaterWave.lineTo(w, h)
                heroWaterWave.lineTo(0f, h)
                heroWaterWave.close()
                drawPath(heroWaterWave, skyAccent.copy(alpha = if (isDark) 0.20f else 0.18f))
                drawCircle(Color.White.copy(alpha = if (isDark) 0.14f else 0.72f), 13.dp.toPx(), Offset(w * 0.88f, h * 0.18f - sway * 0.5f))
                drawCircle(skyAccent.copy(alpha = 0.24f), 8.dp.toPx(), Offset(w * 0.76f, h * 0.14f + sway * 0.4f))
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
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
                        Icon(Icons.Default.WaterDrop, contentDescription = null, tint = skyAccent, modifier = Modifier.size(16.dp))
                        Text(
                            text = tr("Pengingat Hidrasi", "Hydration Check"),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = inkPrimary
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (isDark) skyAccent.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.90f)
                    ) {
                        Text(
                            text = "$pct% · $formattedToday ml",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = skyAccent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(98.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.78f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CapybaraMascot(mood = mood, size = 90.dp)
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = title,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            fontSize = 11.5.sp,
                            color = inkMuted,
                            lineHeight = 16.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        LinearProgressIndicator(
                            progress = { ratio },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(CircleShape),
                            color = if (pct >= 100) mintAccent else skyAccent,
                            trackColor = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.85f)
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onAddWater,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = skyAccent,
                            contentColor = if (isDark) DarkBg else Color.White
                        ),
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("+250 ml", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    FilledTonalButton(
                        onClick = onOpenHydration,
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.92f),
                            contentColor = inkPrimary
                        ),
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(tr("Buka Hidrasi", "Open Drink"), fontWeight = FontWeight.SemiBold, fontSize = 12.sp, maxLines = 1)
                    }
                }
            }
        }
    }
}

/**
 * Hero Carousel Slide 3: Interactive Daily Energy Check-In Card with Reacting Kawaii Capi.
 */
@Composable
private fun HomeEnergyCapiSlide(
    selectedMood: String,
    currentFocusMinutes: Int,
    isDark: Boolean,
    ambientPhaseState: State<Float>,
    onSelectMood: (String) -> Unit,
    onApplyLightPreset: () -> Unit
) {
    val lang = LocalAppLanguage.current
    val (moodIcon, headline, helper) = when (selectedMood) {
        "Segar" -> Triple(
            CapybaraMood.HAPPY_SPARKLE,
            tr("Energi lagi penuh!", "Energy is high!"),
            tr("Cocok untuk fokus penuh dan selesaikan tugas utama.", "Great momentum for deep focus and top tasks.")
        )
        "Lelah" -> Triple(
            CapybaraMood.LOADING_TIRED,
            tr("Lagi lelah ya hari ini?", "Feeling low energy today?"),
            tr("Capi sarankan sesi pendek 15 menit biar tetap ringan.", "Capi recommends light 15m blocks so you can recharge.")
        )
        else -> Triple(
            CapybaraMood.CHILL_FLOAT,
            tr("Gimana energimu hari ini?", "How's your energy today?"),
            tr("Pilih kondisimu agar ritme belajar menyesuaikan otomatis.", "Pick how you feel so your focus rhythm adapts smoothly.")
        )
    }

    val slideBrush = if (isDark) {
        Brush.linearGradient(listOf(Color(0xFF31243B), Color(0xFF282040), Color(0xFF1F273D)))
    } else {
        Brush.linearGradient(listOf(Color(0xFFFFF3E4), Color(0xFFFFF9EB), Color(0xFFFDEEF4)))
    }
    val inkPrimary = if (isDark) Color.White else CMRObsidian
    val inkMuted = if (isDark) Color.White.copy(alpha = 0.74f) else CMRObsidian.copy(alpha = 0.65f)

    val moods: List<Triple<String, String, ImageVector>> = listOf(
        Triple("Segar", CMRLang.moodLabel("Segar", lang), Icons.Outlined.WbSunny),
        Triple("Stabil", CMRLang.moodLabel("Stabil", lang), Icons.Outlined.Spa),
        Triple("Lelah", CMRLang.moodLabel("Lelah", lang), Icons.Outlined.Bedtime)
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(HOME_HERO_CARD_HEIGHT)
            .shadow(
                elevation = if (isDark) 8.dp else 10.dp,
                shape = RoundedCornerShape(28.dp),
                spotColor = CMRAmber.copy(alpha = 0.18f)
            )
            .testTag("energy_checkin_bar"),
        shape = RoundedCornerShape(28.dp),
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, if (isDark) CMRAmber.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.94f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(slideBrush)
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val w = size.width
                val h = size.height
                val ambientPhase = ambientPhaseState.value
                val pulse = 0.93f + 0.09f * sin(ambientPhase)
                val drift = cos(ambientPhase) * 8.dp.toPx()
                drawCircle(
                    color = if (isDark) DarkAmber.copy(alpha = 0.15f) else Color(0xFFFFDFBA).copy(alpha = 0.58f),
                    radius = w * 0.25f * pulse,
                    center = Offset(w * 0.91f + drift, h * 0.15f)
                )
                drawCircle(
                    color = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.68f),
                    radius = w * 0.18f,
                    center = Offset(w * 0.10f - drift * 0.6f, h * 0.85f)
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("Energi Hari Ini", "Daily Energy"),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = inkPrimary
                    )
                    if (selectedMood == "Lelah" && currentFocusMinutes > 15) {
                        Surface(
                            onClick = onApplyLightPreset,
                            shape = CircleShape,
                            color = CMRAmber,
                            modifier = Modifier.testTag("apply_light_pomodoro_button")
                        ) {
                            Text(
                                text = tr("Mode Ringan 15m", "Light 15m"),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = if (isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.88f)
                        ) {
                            Text(
                                text = CMRLang.moodLabel(selectedMood, lang),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = CMRAmber,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(94.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.80f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CapybaraMascot(mood = moodIcon, size = 86.dp)
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = headline,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = inkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = helper,
                            fontSize = 11.5.sp,
                            color = inkMuted,
                            lineHeight = 16.sp,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    moods.forEach { (key, label, icon) ->
                        val isSelected = selectedMood == key
                        val amberAccent = cmrAmberAccent()
                        val activeMoodBg = cmrActivePillContainerColor()
                        Surface(
                            onClick = { onSelectMood(key) },
                            shape = CircleShape,
                            color = if (isSelected) activeMoodBg else if (isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.90f),
                            shadowElevation = if (isSelected) 3.dp else 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("mood_option_${key.lowercase(Locale.US)}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = label,
                                    tint = if (isSelected) Color.White else amberAccent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = label,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isSelected) Color.White else inkPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BrightHeroStatRow(
    icon: ImageVector,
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
