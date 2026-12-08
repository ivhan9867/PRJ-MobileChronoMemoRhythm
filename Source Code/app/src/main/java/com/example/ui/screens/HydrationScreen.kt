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
import com.example.ui.components.CMRCardTone
import com.example.ui.components.CMRIconBadge
import com.example.ui.components.CapybaraMascot
import com.example.ui.components.CapybaraMood
import com.example.ui.components.cmrActivePillContainerColor
import com.example.ui.components.cmrAmberAccent
import com.example.ui.components.cmrDangerAccent
import com.example.ui.components.cmrMintAccent
import com.example.ui.components.cmrPrimaryAccent
import com.example.ui.components.cmrSkyAccent
import com.example.ui.components.cmrTintedCardColor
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
        var isSubtractMode by remember { mutableStateOf(false) }
        val parsedAmt = (customMlInput.toIntOrNull() ?: 250).coerceIn(50, 2000)
        val presets = remember { listOf(100, 200, 250, 350, 500) }
        val skyColor = cmrSkyAccent()
        val modeAccent = if (isSubtractMode) cmrDangerAccent() else skyColor

        androidx.compose.ui.window.Dialog(onDismissRequest = { showCustomDialog = false }) {
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.2.dp, modeAccent.copy(alpha = if (isDark) 0.34f else 0.22f)),
                shadowElevation = 12.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header with layered icon badge + live current intake pill
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CMRIconBadge(
                            icon = Icons.Default.WaterDrop,
                            tint = modeAccent,
                            size = 44.dp,
                            iconSize = 22.dp,
                            filledGradient = true
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Catat Air Manual", "Custom Water Log"),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${tr("Total hari ini", "Today's total")}: ${formatHydrationMl(currentMl, lang)} ml",
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Segmented Tambah (+) / Kurangi (-) Toggle
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                onClick = { isSubtractMode = false },
                                shape = CircleShape,
                                color = if (!isSubtractMode) skyColor else Color.Transparent,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 9.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Add,
                                        contentDescription = null,
                                        tint = if (!isSubtractMode) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = tr("Tambah", "Add"),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (!isSubtractMode) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                onClick = { if (currentMl > 0) isSubtractMode = true },
                                shape = CircleShape,
                                color = if (isSubtractMode) cmrDangerAccent() else Color.Transparent,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 9.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Remove,
                                        contentDescription = null,
                                        tint = if (isSubtractMode) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (currentMl > 0) 1f else 0.4f),
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = tr("Kurangi", "Subtract"),
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSubtractMode) Color.White else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = if (currentMl > 0) 1f else 0.4f)
                                    )
                                }
                            }
                        }
                    }

                    // Tactile Stepper + Giant Live Amount Readout
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = modeAccent.copy(alpha = if (isDark) 0.14f else 0.08f),
                        border = BorderStroke(1.dp, modeAccent.copy(alpha = 0.22f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                onClick = {
                                    val next = (parsedAmt - 50).coerceAtLeast(50)
                                    customMlInput = next.toString()
                                },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Remove, contentDescription = "-50 ml", tint = modeAccent, modifier = Modifier.size(20.dp))
                                }
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${if (isSubtractMode) "-" else "+"}$parsedAmt",
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = modeAccent
                                )
                                Text(
                                    text = "ml (${String.format(Locale.US, "%.1f", parsedAmt / 250f)} ${tr("gelas", "cups")})",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Surface(
                                onClick = {
                                    val next = (parsedAmt + 50).coerceAtMost(2000)
                                    customMlInput = next.toString()
                                },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Add, contentDescription = "+50 ml", tint = modeAccent, modifier = Modifier.size(20.dp))
                                }
                            }
                        }
                    }

                    // Quick Preset Chips
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        presets.forEach { preset ->
                            val selected = parsedAmt == preset
                            Surface(
                                onClick = { customMlInput = preset.toString() },
                                shape = CircleShape,
                                color = if (selected) modeAccent else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = "$preset",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 7.dp)
                                )
                            }
                        }
                    }

                    // Clean Manual Input Field
                    OutlinedTextField(
                        value = customMlInput,
                        onValueChange = { customMlInput = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text(tr("Atau ketik jumlah (ml)", "Or enter exact amount (ml)"), fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Action Buttons Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showCustomDialog = false },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .weight(0.85f)
                                .height(48.dp)
                        ) {
                            Text(tr("Batal", "Cancel"), fontWeight = FontWeight.SemiBold)
                        }

                        Button(
                            onClick = {
                                if (isSubtractMode) {
                                    viewModel.removeWaterMl(parsedAmt, activeDateKey)
                                } else {
                                    viewModel.addWaterMl(parsedAmt, activeDateKey)
                                }
                                showCustomDialog = false
                            },
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = modeAccent,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1.35f)
                                .height(48.dp)
                        ) {
                            Text(
                                text = if (isSubtractMode) {
                                    tr("Kurangi $parsedAmt ml", "Subtract $parsedAmt ml")
                                } else {
                                    tr("Catat +$parsedAmt ml", "Log +$parsedAmt ml")
                                },
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 13.5.sp
                            )
                        }
                    }
                }
            }
        }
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
                    color = if (isDark) DarkSurface else Color.White,
                    shadowElevation = if (isDark) 0.dp else 2.dp,
                    border = if (isDark) BorderStroke(1.dp, DarkBorder) else null,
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

                // Crisp Intake Readout (e.g. 2.000 ml / 100% · Target 2.000 ml)
                val formattedMl = remember(currentMl, lang) { formatHydrationMl(currentMl, lang) }
                val formattedGoal = remember(goalMl, lang) { formatHydrationMl(goalMl, lang) }
                val skyColor = cmrSkyAccent()
                val mintColor = cmrMintAccent()
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = formattedMl,
                            fontSize = 42.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = inkPrimary,
                            maxLines = 1,
                            style = MaterialTheme.typography.displayMedium.copy(fontFeatureSettings = "tnum")
                        )
                        Text(
                            text = "ml",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = skyColor,
                            modifier = Modifier.padding(bottom = 7.dp)
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (isDark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.85f)
                    ) {
                        Text(
                            text = "$percent% · ${tr("Target", "Goal")} $formattedGoal ml",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (percent >= 100) mintColor else inkMuted,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                        )
                    }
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
                    val backWavePath = remember { Path() }
                    val frontWavePath = remember { Path() }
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

                        // Back translucent wave (reusable Path, zero per-frame allocation)
                        backWavePath.reset()
                        backWavePath.moveTo(0f, h)
                        backWavePath.lineTo(0f, waterTopY)
                        val steps = 36
                        for (i in 0..steps) {
                            val x = (i.toFloat() / steps) * w
                            val y = waterTopY + sin((i.toFloat() / steps) * 2.4f * PI + wavePhase + 1.2f).toFloat() * 16f
                            backWavePath.lineTo(x, y)
                        }
                        backWavePath.lineTo(w, h)
                        backWavePath.close()
                        drawPath(
                            path = backWavePath,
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

                        // Front luminous wave (reusable Path, zero per-frame allocation)
                        frontWavePath.reset()
                        frontWavePath.moveTo(0f, h)
                        frontWavePath.lineTo(0f, waterTopY + 12f)
                        for (i in 0..steps) {
                            val x = (i.toFloat() / steps) * w
                            val y = waterTopY + 12f + sin((i.toFloat() / steps) * 2.1f * PI - wavePhase).toFloat() * 14f
                            frontWavePath.lineTo(x, y)
                        }
                        frontWavePath.lineTo(w, h)
                        frontWavePath.close()
                        drawPath(
                            path = frontWavePath,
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
                            color = if (isDark) DarkSurface else Color.White,
                            border = BorderStroke(1.dp, if (isDark) DarkBorder else Color(0xFFE6EEF8)),
                            shadowElevation = if (isDark) 0.dp else 2.dp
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

private fun formatHydrationMl(ml: Int, lang: String): String {
    val sep = if (lang == "en") "," else "."
    return NumberFormat.getNumberInstance(Locale.US).format(ml).replace(",", sep)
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
    val isDark = MaterialTheme.colorScheme.background == DarkBg
    val skyAccent = cmrSkyAccent()
    val mintAccent = cmrMintAccent()
    val amberAccent = cmrAmberAccent()
    val primaryAccent = cmrPrimaryAccent()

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

    var selectedIdx by remember { mutableIntStateOf(6) } // Default selected: Today (last bar)
    val safeSelectedIdx = selectedIdx.coerceIn(0, last7Days.lastIndex.coerceAtLeast(0))
    val selectedDay = last7Days[safeSelectedIdx]
    val selectedPct = ((selectedDay.third.toFloat() / goalMl.toFloat()) * 100f).toInt().coerceAtLeast(0)

    val weeklyTotalMl = remember(last7Days) { last7Days.sumOf { it.third } }
    val avgMl = remember(last7Days) { last7Days.map { it.third }.average().toInt() }
    val goalHitDays = remember(last7Days, goalMl) { last7Days.count { it.third >= goalMl } }
    val bestDayMl = remember(last7Days) { last7Days.maxOfOrNull { it.third } ?: 0 }
    val streakDays = remember(last7Days, goalMl) {
        var streak = 0
        for (i in last7Days.lastIndex downTo 0) {
            if (last7Days[i].third >= goalMl) streak++ else break
        }
        streak
    }

    val (trendMood, trendTitle, trendSub) = when {
        avgMl >= goalMl -> Triple(
            CapybaraMood.LOVE_HEART,
            tr("Hidrasi minggu ini luar biasa!", "Amazing hydration week!"),
            tr("Rata-rata ${formatHydrationMl(avgMl, lang)} ml/hari. Tubuh dan fokusmu terjaga optimal.", "Averaging ${formatHydrationMl(avgMl, lang)} ml/day. Your focus stays sharp.")
        )
        avgMl >= (goalMl * 0.7f) -> Triple(
            CapybaraMood.DUCK_ON_HEAD,
            tr("Ritme minum sudah stabil!", "Steady hydration rhythm!"),
            tr("Rata-rata ${formatHydrationMl(avgMl, lang)} ml/hari. Tambah 1 gelas lagi biar tembus target.", "Averaging ${formatHydrationMl(avgMl, lang)} ml/day. One more glass hits goal.")
        )
        avgMl >= (goalMl * 0.35f) -> Triple(
            CapybaraMood.PEEK_HI,
            tr("Yuk tingkatkan pelan-pelan!", "Let's build the habit!"),
            tr("Total minggu ini ${String.format(Locale.US, "%.1f", weeklyTotalMl / 1000.0)} L. Coba minum setiap jeda Pomodoro.", "Weekly total ${String.format(Locale.US, "%.1f", weeklyTotalMl / 1000.0)} L. Sip during Pomodoro breaks.")
        )
        else -> Triple(
            CapybaraMood.THIRSTY_DROOP,
            tr("Capi nunggu kamu minum nih", "Capi is waiting for a sip"),
            tr("Mulai catat segelas air hari ini agar grafik 7 harimu hidup!", "Log your first glass today to bring your 7-day trend alive!")
        )
    }

    val heroBrush = if (isDark) {
        Brush.linearGradient(listOf(Color(0xFF163254), Color(0xFF1A3E5E), Color(0xFF182A4A)))
    } else {
        Brush.linearGradient(listOf(Color(0xFFE0F2FE), Color(0xFFECFDF5), Color(0xFFEFF6FF)))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Creative Capi Hydration Insights Hero Card
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, if (isDark) skyAccent.copy(alpha = 0.28f) else Color.White.copy(alpha = 0.94f)),
            shadowElevation = if (isDark) 2.dp else 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(heroBrush)
            ) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawCircle(
                        color = skyAccent.copy(alpha = if (isDark) 0.14f else 0.12f),
                        radius = size.width * 0.28f,
                        center = Offset(size.width * 0.90f, size.height * 0.16f)
                    )
                    drawCircle(
                        color = mintAccent.copy(alpha = if (isDark) 0.12f else 0.14f),
                        radius = size.width * 0.20f,
                        center = Offset(size.width * 0.12f, size.height * 0.90f)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(76.dp)
                            .clip(CircleShape)
                            .background(if (isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.85f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CapybaraMascot(mood = trendMood, size = 70.dp)
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = trendTitle,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = inkPrimary
                        )
                        Text(
                            text = trendSub,
                            fontSize = 11.5.sp,
                            color = inkMuted,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }

        // 2. 3-Metric Crisp Summary Strip (Weekly Liters | Streak | Best Day)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            HydrationStatMiniCard(
                label = tr("Total 7 Hari", "7-Day Total"),
                value = "${String.format(Locale.US, "%.1f", weeklyTotalMl / 1000.0)} L",
                accent = skyAccent,
                tone = CMRCardTone.SKY,
                modifier = Modifier.weight(1f)
            )
            HydrationStatMiniCard(
                label = tr("Target Penuh", "Goals Hit"),
                value = "$goalHitDays/7 ${tr("hari", "d")}",
                accent = mintAccent,
                tone = CMRCardTone.MINT,
                modifier = Modifier.weight(1f)
            )
            HydrationStatMiniCard(
                label = tr("Rekor", "Best Day"),
                value = "${String.format(Locale.US, "%.1f", bestDayMl / 1000.0)} L",
                accent = amberAccent,
                tone = CMRCardTone.SUNNY,
                modifier = Modifier.weight(1f)
            )
        }

        // 3. Interactive 7-Day Tap-to-Inspect Bar Chart with Dashed Goal Line
        CMRBentoCard(
            shape = RoundedCornerShape(26.dp),
            containerColor = if (isDark) DarkSurface else Color.White,
            borderColor = if (isDark) DarkBorder else Color.White.copy(alpha = 0.94f),
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = tr("Grafik Asupan 7 Hari", "7-Day Intake Chart"),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.sp,
                            color = inkPrimary
                        )
                        Text(
                            text = tr("Ketuk batang hari untuk melihat detail", "Tap any day bar for breakdown"),
                            fontSize = 11.sp,
                            color = inkMuted
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = skyAccent.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = "${tr("Target", "Goal")} ${formatHydrationMl(goalMl, lang)} ml",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = skyAccent,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }

                // Selected Day Inspector Pill
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = cmrTintedCardColor(if (selectedDay.third >= goalMl) CMRCardTone.MINT else CMRCardTone.SKY),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = if (selectedDay.third >= goalMl) Icons.Default.EmojiEvents else Icons.Default.WaterDrop,
                                contentDescription = null,
                                tint = if (selectedDay.third >= goalMl) mintAccent else skyAccent,
                                modifier = Modifier.size(18.dp)
                            )
                            Column {
                                Text(
                                    text = CMRLang.formatDateKey(selectedDay.first, lang, "EEEE, d MMM", "EEE, MMM d"),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = inkPrimary
                                )
                                Text(
                                    text = "${selectedDay.third / 250} ${tr("gelas", "cups")} · $selectedPct% ${tr("dari target", "of goal")}",
                                    fontSize = 10.5.sp,
                                    color = inkMuted
                                )
                            }
                        }
                        Text(
                            text = "${formatHydrationMl(selectedDay.third, lang)} ml",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (selectedDay.third >= goalMl) mintAccent else skyAccent
                        )
                    }
                }

                val maxVal = maxOf(goalMl, last7Days.maxOfOrNull { it.third } ?: goalMl).coerceAtLeast(1000)
                val goalLineFraction = (goalMl.toFloat() / maxVal.toFloat()).coerceIn(0.2f, 0.95f)

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(176.dp)
                ) {
                    // Dashed horizontal daily goal reference line
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(142.dp)
                            .align(Alignment.TopCenter)
                    ) {
                        val goalY = size.height * (1f - goalLineFraction * 0.84f)
                        drawLine(
                            color = mintAccent.copy(alpha = 0.55f),
                            start = Offset(0f, goalY),
                            end = Offset(size.width, goalY),
                            strokeWidth = 1.4.dp.toPx(),
                            pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxSize(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        last7Days.forEachIndexed { idx, (key, dayLabel, ml) ->
                            val targetRatio = (ml.toFloat() / maxVal.toFloat()).coerceIn(0.06f, 1f)
                            val animRatio by animateFloatAsState(
                                targetValue = targetRatio,
                                animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                                label = "trend_bar_$idx"
                            )
                            val isToday = key == todayKey
                            val isSelected = idx == safeSelectedIdx
                            val hitGoal = ml >= goalMl

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { selectedIdx = idx }
                                    .padding(vertical = 2.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Bottom
                            ) {
                                if (hitGoal) {
                                    Icon(
                                        imageVector = Icons.Default.Star,
                                        contentDescription = null,
                                        tint = amberAccent,
                                        modifier = Modifier.size(12.dp)
                                    )
                                } else {
                                    Text(
                                        text = if (ml > 0) String.format(Locale.US, "%.1fL", ml / 1000.0) else "",
                                        fontSize = 8.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) inkPrimary else inkMuted,
                                        maxLines = 1
                                    )
                                }
                                Spacer(Modifier.height(4.dp))
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxWidth(),
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(if (isSelected) 0.76f else 0.62f)
                                            .fillMaxHeight(animRatio * 0.88f)
                                            .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp, bottomStart = 6.dp, bottomEnd = 6.dp))
                                            .background(
                                                Brush.verticalGradient(
                                                    colors = when {
                                                        hitGoal -> listOf(mintAccent, mintAccent.copy(alpha = 0.65f))
                                                        isSelected || isToday -> listOf(skyAccent, primaryAccent.copy(alpha = 0.78f))
                                                        else -> listOf(skyAccent.copy(alpha = 0.55f), skyAccent.copy(alpha = 0.28f))
                                                    }
                                                )
                                            )
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Surface(
                                    shape = CircleShape,
                                    color = if (isSelected) primaryAccent else Color.Transparent
                                ) {
                                    Text(
                                        text = dayLabel,
                                        fontSize = 10.5.sp,
                                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color.White else if (isToday) primaryAccent else inkMuted,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Playful Hydration Milestones Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            HydrationBadgePill(
                icon = Icons.Default.LocalFireDepartment,
                label = tr("Streak ${streakDays}h", "${streakDays}d Streak"),
                unlocked = streakDays >= 2,
                accent = amberAccent,
                modifier = Modifier.weight(1f)
            )
            HydrationBadgePill(
                icon = Icons.Default.Verified,
                label = tr("Target Penuh", "Daily Goal"),
                unlocked = goalHitDays >= 1,
                accent = mintAccent,
                modifier = Modifier.weight(1f)
            )
            HydrationBadgePill(
                icon = Icons.Default.Waves,
                label = "10L / ${tr("Pekan", "Week")}",
                unlocked = weeklyTotalMl >= 10_000,
                accent = skyAccent,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))
    }
}

@Composable
private fun HydrationStatMiniCard(
    label: String,
    value: String,
    accent: Color,
    tone: CMRCardTone,
    modifier: Modifier = Modifier
) {
    CMRBentoCard(
        shape = RoundedCornerShape(20.dp),
        containerColor = cmrTintedCardColor(tone),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Text(
                text = value,
                fontSize = 16.5.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accent,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun HydrationBadgePill(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    unlocked: Boolean,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background == DarkBg
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (unlocked) accent.copy(alpha = if (isDark) 0.22f else 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, if (unlocked) accent.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (unlocked) accent else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f),
                modifier = Modifier.size(14.dp)
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = if (unlocked) FontWeight.Bold else FontWeight.Medium,
                color = if (unlocked) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
