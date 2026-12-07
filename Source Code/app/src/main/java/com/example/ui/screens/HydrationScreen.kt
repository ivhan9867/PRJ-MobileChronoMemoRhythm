package com.example.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CMRDefaults
import com.example.model.CMRState
import com.example.ui.components.CMRBentoCard
import com.example.ui.components.CapybaraMascot
import com.example.ui.components.CapybaraMood
import com.example.ui.components.cmrActivePillContainerColor
import com.example.ui.i18n.CMRLang
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.ui.theme.*
import com.example.viewmodel.CMRViewModel
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun HydrationScreen(
    state: CMRState,
    viewModel: CMRViewModel,
    modifier: Modifier = Modifier
) {
    val lang = LocalAppLanguage.current
    val haptic = LocalHapticFeedback.current
    val isDark = MaterialTheme.colorScheme.background == DarkBg

    var activeTab by remember { mutableIntStateOf(0) } // 0 = Today, 1 = Trends
    var dayOffset by remember { mutableIntStateOf(0) } // 0 = today, -1 = yesterday, ...
    var showGoalDialog by remember { mutableStateOf(false) }
    var showCustomDialog by remember { mutableStateOf(false) }
    var customMlInput by remember { mutableStateOf("250") }

    val todayKey = remember { CMRDefaults.toDateKey() }
    val activeDateKey = remember(dayOffset) {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, dayOffset)
        CMRDefaults.toDateKey(cal.time)
    }

    val goalMl = state.waterGoalMl.coerceIn(1000, 5000)
    val currentMl = remember(state.waterMlToday, state.waterDate, state.waterLogs, activeDateKey, todayKey) {
        if (activeDateKey == todayKey) {
            if (state.waterDate == todayKey) state.waterMlToday else 0
        } else {
            state.waterLogs.find { it.date == activeDateKey }?.totalMl ?: 0
        }
    }
    val percent = ((currentMl * 100f) / goalMl.toFloat()).toInt().coerceAtLeast(0)
    val fillRatio by animateFloatAsState(
        targetValue = (currentMl.toFloat() / goalMl.toFloat()).coerceIn(0.08f, 1.0f),
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "hydration_wave_level"
    )

    if (showGoalDialog) {
        AlertDialog(
            onDismissRequest = { showGoalDialog = false },
            shape = RoundedCornerShape(26.dp),
            title = { Text(tr("Target Minum Harian", "Daily Hydration Target"), fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = tr("Pilih target asupan air harianmu:", "Choose your daily water target:"),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    listOf(1500, 2000, 2500, 3000).forEach { target ->
                        val selected = goalMl == target
                        Surface(
                            onClick = {
                                viewModel.setWaterGoalMl(target)
                                showGoalDialog = false
                            },
                            shape = CircleShape,
                            color = if (selected) cmrActivePillContainerColor() else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "$target ml",
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "${target / 250} ${tr("gelas", "cups")}",
                                    fontSize = 12.sp,
                                    color = if (selected) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showGoalDialog = false }) {
                    Text(tr("Tutup", "Close"), fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showCustomDialog) {
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            shape = RoundedCornerShape(26.dp),
            title = { Text(tr("Catat / Kurangi Air", "Log or Adjust Water"), fontWeight = FontWeight.ExtraBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = customMlInput,
                        onValueChange = { customMlInput = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text(tr("Jumlah (ml)", "Amount (ml)")) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (currentMl > 0) {
                        OutlinedButton(
                            onClick = {
                                val amt = customMlInput.toIntOrNull()?.coerceIn(50, 2000) ?: 250
                                viewModel.removeWaterMl(amt, activeDateKey)
                                showCustomDialog = false
                            },
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(tr("Kurangi jumlah ini", "Subtract this amount"), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = customMlInput.toIntOrNull()?.coerceIn(50, 2000) ?: 250
                        viewModel.addWaterMl(amt, activeDateKey)
                        showCustomDialog = false
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cmrActivePillContainerColor(),
                        contentColor = Color.White
                    )
                ) {
                    Text(tr("Tambah", "Add"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDialog = false }) {
                    Text(tr("Batal", "Cancel"))
                }
            }
        )
    }

    val screenBg = if (isDark) {
        Brush.verticalGradient(listOf(Color(0xFF0E162B), Color(0xFF132242), Color(0xFF0F1A33)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFF3F8FF), Color(0xFFECF4FF), Color(0xFFDFEEFF)))
    }
    val inkPrimary = if (isDark) Color.White else Color(0xFF1B1F3B)
    val inkMuted = if (isDark) Color.White.copy(alpha = 0.68f) else Color(0xFF6B7394)

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(screenBg)
            .testTag("hydration_screen")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            // Top Bar (exact reference layout: Chevron Down | Centered Title | Gear)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { viewModel.navigateBack() },
                    modifier = Modifier.testTag("hydration_back_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowDown,
                        contentDescription = tr("Kembali", "Back"),
                        tint = inkPrimary,
                        modifier = Modifier.size(28.dp)
                    )
                }
                Text(
                    text = tr("Hidrasi", "Drink"),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = inkPrimary
                )
                IconButton(
                    onClick = { showGoalDialog = true },
                    modifier = Modifier.testTag("hydration_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = tr("Target Hidrasi", "Hydration Goal"),
                        tint = inkPrimary,
                        modifier = Modifier.size(23.dp)
                    )
                }
            }

            // Segmented Switcher: Today | Trends
            Surface(
                shape = CircleShape,
                color = if (isDark) Color.White.copy(alpha = 0.10f) else Color(0xFFE3EBF8),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    listOf(tr("Hari Ini", "Today"), tr("Tren", "Trends")).forEachIndexed { idx, label ->
                        val selected = activeTab == idx
                        Surface(
                            onClick = { activeTab = idx },
                            shape = CircleShape,
                            color = if (selected) {
                                if (isDark) CMRPrimary else Color.White
                            } else Color.Transparent,
                            shadowElevation = if (selected) 2.dp else 0.dp,
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    fontSize = 13.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) {
                                        if (isDark) Color.White else inkPrimary
                                    } else inkMuted
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (activeTab == 0) {
                // Date Navigator Pill (<  Jun 8, Today  >)
                val dateLabel = remember(activeDateKey, dayOffset, lang) {
                    val short = CMRLang.formatDateKey(activeDateKey, lang, "d MMM", "MMM d")
                    when (dayOffset) {
                        0 -> "$short, ${CMRLang.tr(lang, "Hari Ini", "Today")}"
                        -1 -> "$short, ${CMRLang.tr(lang, "Kemarin", "Yesterday")}"
                        else -> short
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = if (isDark) Color.White.copy(alpha = 0.10f) else Color.White,
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { if (dayOffset > -14) dayOffset -= 1 },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Default.ChevronLeft, contentDescription = null, tint = inkPrimary)
                        }
                        Text(
                            text = dateLabel,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = inkPrimary
                        )
                        IconButton(
                            onClick = { if (dayOffset < 0) dayOffset += 1 },
                            enabled = dayOffset < 0,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = if (dayOffset < 0) inkPrimary else inkMuted.copy(alpha = 0.35f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Giant Intake Readout (2 000 ml / 133%)
                val formattedMl = remember(currentMl) {
                    NumberFormat.getNumberInstance(Locale.US).format(currentMl).replace(",", " ")
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = formattedMl,
                            fontSize = 44.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = inkPrimary,
                            style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum")
                        )
                        Text(
                            text = "ml",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = inkPrimary,
                            modifier = Modifier.padding(bottom = 7.dp)
                        )
                    }
                    Text(
                        text = "$percent%  ·  ${tr("Target", "Goal")} $goalMl ml",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = inkMuted
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Interactive Animated Wave + Floating 3D Capi + Action Bubbles
                val infinite = rememberInfiniteTransition(label = "hydration_waves")
                val wavePhase by infinite.animateFloat(
                    initialValue = 0f,
                    targetValue = (2.0 * PI).toFloat(),
                    animationSpec = infiniteRepeatable(
                        animation = tween(durationMillis = 4200, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "wave_phase"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    // Animated Wave Canvas + Sparkles
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        val waterTopY = h * (0.72f - fillRatio * 0.44f)

                        // Ambient pastel sparkles above water
                        val spark1 = Offset(w * 0.18f, (waterTopY - 90f).coerceAtLeast(36f))
                        val spark2 = Offset(w * 0.80f, (waterTopY - 120f).coerceAtLeast(28f))
                        val spark3 = Offset(w * 0.89f, (waterTopY - 30f).coerceAtLeast(64f))
                        drawCircle(Color(0xFF93C5FD).copy(alpha = 0.55f), 10f, spark1)
                        drawCircle(Color(0xFFF9A8D4).copy(alpha = 0.65f), 8f, spark2)
                        drawCircle(Color(0xFF38BDF8).copy(alpha = 0.65f), 9f, spark3)

                        // Back translucent wave
                        val backPath = Path().apply {
                            moveTo(0f, h)
                            lineTo(0f, waterTopY)
                            val steps = 36
                            for (i in 0..steps) {
                                val x = (i.toFloat() / steps) * w
                                val y = waterTopY + sin((i.toFloat() / steps) * 2.4f * PI + wavePhase + 1.2f).toFloat() * 16f
                                lineTo(x, y)
                            }
                            lineTo(w, h)
                            close()
                        }
                        drawPath(
                            path = backPath,
                            brush = Brush.verticalGradient(
                                colors = if (isDark) {
                                    listOf(Color(0xFF3B82F6).copy(alpha = 0.32f), Color(0xFF1D4ED8).copy(alpha = 0.45f))
                                } else {
                                    listOf(Color(0xFFBFDBFE).copy(alpha = 0.65f), Color(0xFF93C5FD).copy(alpha = 0.35f))
                                },
                                startY = waterTopY,
                                endY = h
                            )
                        )

                        // Front luminous wave
                        val frontPath = Path().apply {
                            moveTo(0f, h)
                            lineTo(0f, waterTopY + 12f)
                            val steps = 36
                            for (i in 0..steps) {
                                val x = (i.toFloat() / steps) * w
                                val y = waterTopY + 12f + sin((i.toFloat() / steps) * 2.1f * PI - wavePhase).toFloat() * 14f
                                lineTo(x, y)
                            }
                            lineTo(w, h)
                            close()
                        }
                        drawPath(
                            path = frontPath,
                            brush = Brush.verticalGradient(
                                colors = if (isDark) {
                                    listOf(Color(0xFF60A5FA).copy(alpha = 0.35f), Color(0xFF1E3A8A).copy(alpha = 0.72f))
                                } else {
                                    listOf(Color(0xFF93C5FD).copy(alpha = 0.55f), Color(0xFFDBEAFE).copy(alpha = 0.85f))
                                },
                                startY = waterTopY,
                                endY = h
                            )
                        )
                    }

                    // Left ml Ruler Scale (1500 / 900 / 600 / 300)
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 12.dp, bottom = 36.dp),
                        verticalArrangement = Arrangement.spacedBy(32.dp)
                    ) {
                        listOf("1500", "900", "600", "300").forEach { mark ->
                            Text(
                                text = mark,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = inkMuted.copy(alpha = 0.75f)
                            )
                        }
                    }

                    // Dynamic Kawaii Capi reacting to exact hydration state, riding cleanly above the water crest!
                    val (capiHydrationMood, capiHydrationCaption) = when {
                        percent >= 100 -> CapybaraMood.LOVE_HEART to tr("Target tercapai!", "Goal reached!")
                        percent >= 70 -> CapybaraMood.DUCK_ON_HEAD to tr("Segar & tenang", "Fresh & chill")
                        percent >= 35 -> CapybaraMood.PEEK_HI to tr("Lanjut minum yuk", "Keep sipping")
                        else -> CapybaraMood.THIRSTY_DROOP to tr("Capi haus nih...", "Capi is thirsty...")
                    }
                    Column(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = ((1f - fillRatio) * 44f).coerceIn(4f, 44f).dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(156.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            Color.White.copy(alpha = if (isDark) 0.14f else 0.72f),
                                            Color.Transparent
                                        )
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            CapybaraMascot(
                                mood = capiHydrationMood,
                                size = 148.dp
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (isDark) DarkSurface.copy(alpha = 0.84f) else Color.White.copy(alpha = 0.90f),
                            shadowElevation = 2.dp
                        ) {
                            Text(
                                text = capiHydrationCaption,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (percent >= 100) CMRMint else CMRSky,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Reference-style Circular White Quick-Add Bubbles at Bottom
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Top Bubble Row: 300ml | 500ml
                        Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                            HydrationCircleButton(
                                topText = "300",
                                bottomText = "ml",
                                isDark = isDark,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.addWaterMl(300, activeDateKey)
                                }
                            )
                            HydrationCircleButton(
                                topText = "500",
                                bottomText = "ml",
                                isDark = isDark,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.addWaterMl(500, activeDateKey)
                                }
                            )
                        }

                        // Bottom Bubble Row: 200ml | (+) 250ml | Edit/Undo
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(20.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            HydrationCircleButton(
                                topText = "200",
                                bottomText = "ml",
                                isDark = isDark,
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    viewModel.addWaterMl(200, activeDateKey)
                                }
                            )

                            Surface(
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.addWaterMl(250, activeDateKey)
                                },
                                shape = CircleShape,
                                color = if (isDark) CMRPrimary else Color.White,
                                shadowElevation = 8.dp,
                                modifier = Modifier
                                    .size(72.dp)
                                    .testTag("hydration_quick_plus")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "+250 ml",
                                        tint = if (isDark) Color.White else Color(0xFF2B95F6),
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }

                            Surface(
                                onClick = { showCustomDialog = true },
                                shape = CircleShape,
                                color = if (isDark) DarkSurface else Color.White,
                                shadowElevation = 6.dp,
                                modifier = Modifier
                                    .size(66.dp)
                                    .testTag("hydration_custom_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = tr("Ubah manual", "Custom log"),
                                        tint = inkPrimary,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                // Trends Tab (7-Day Hydration Chart)
                HydrationTrendsContent(
                    state = state,
                    goalMl = goalMl,
                    todayKey = todayKey,
                    inkPrimary = inkPrimary,
                    inkMuted = inkMuted
                )
            }
        }
    }
}

@Composable
private fun HydrationCircleButton(
    topText: String,
    bottomText: String,
    isDark: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (isDark) DarkSurface else Color.White,
        shadowElevation = 6.dp,
        modifier = Modifier.size(66.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = topText,
                fontSize = 15.sp,
                fontWeight = FontWeight.ExtraBold,
                color = if (isDark) Color.White else Color(0xFF1B1F3B)
            )
            Text(
                text = bottomText,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isDark) Color.White.copy(alpha = 0.7f) else Color(0xFF646C84)
            )
        }
    }
}

@Composable
private fun HydrationTrendsContent(
    state: CMRState,
    goalMl: Int,
    todayKey: String,
    inkPrimary: Color,
    inkMuted: Color
) {
    val lang = LocalAppLanguage.current
    val last7Days = remember(state.waterLogs, state.waterMlToday, state.waterDate, todayKey, lang) {
        val logMap = state.waterLogs.associate { it.date to it.totalMl }.toMutableMap()
        if (state.waterDate == todayKey) {
            logMap[todayKey] = state.waterMlToday
        }
        val cal = Calendar.getInstance()
        (-6..0).map { offset ->
            val c = Calendar.getInstance().apply {
                time = cal.time
                add(Calendar.DAY_OF_YEAR, offset)
            }
            val key = CMRDefaults.toDateKey(c.time)
            val label = CMRLang.formatDateKey(key, lang, "EEE", "EEE").take(3)
            Triple(key, label, logMap[key] ?: 0)
        }
    }
    val avgMl = last7Days.map { it.third }.average().toInt()
    val goalHitDays = last7Days.count { it.third >= goalMl }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CMRBentoCard(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(tr("Rata-rata 7 hari", "7-day average"), fontSize = 11.sp, color = inkMuted)
                    Text("$avgMl ml", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = CMRSky)
                }
            }
            CMRBentoCard(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.weight(1f)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(tr("Target tercapai", "Goal reached"), fontSize = 11.sp, color = inkMuted)
                    Text("$goalHitDays / 7 ${tr("hari", "days")}", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = CMRMint)
                }
            }
        }

        CMRBentoCard(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = tr("Asupan Air 7 Hari Terakhir", "Last 7 Days Intake"),
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = inkPrimary
                )
                val maxVal = maxOf(goalMl, last7Days.maxOfOrNull { it.third } ?: goalMl).coerceAtLeast(1000)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    last7Days.forEach { (key, dayLabel, ml) ->
                        val ratio = (ml.toFloat() / maxVal.toFloat()).coerceIn(0.06f, 1f)
                        val isToday = key == todayKey
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Text(
                                text = if (ml > 0) "${ml / 1000.0}".take(3) + "L" else "",
                                fontSize = 9.sp,
                                color = inkMuted,
                                maxLines = 1
                            )
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.65f)
                                    .fillMaxHeight(ratio * 0.78f)
                                    .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                                    .background(
                                        when {
                                            ml >= goalMl -> CMRMint
                                            isToday -> CMRSky
                                            else -> CMRSky.copy(alpha = 0.45f)
                                        }
                                    )
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = dayLabel,
                                fontSize = 11.sp,
                                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                                color = if (isToday) CMRPrimary else inkMuted
                            )
                        }
                    }
                }
            }
        }
    }
}
