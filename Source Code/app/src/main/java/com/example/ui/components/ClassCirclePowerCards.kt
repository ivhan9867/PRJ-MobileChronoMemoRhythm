package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ClassAssignmentItem
import com.example.model.ClassPollItem
import com.example.model.ClassResourceItem
import com.example.model.CourseItem
import com.example.ui.i18n.tr
import com.example.ui.theme.*
import kotlinx.coroutines.delay

// â”€â”€â”€ 1. Papan Progres & Apresiasi Sekelas (Class Pulse) â”€â”€â”€

@Composable
fun ClassPulseOverviewCard(
    course: CourseItem,
    assignments: List<ClassAssignmentItem>,
    pollsCount: Int,
    resourcesCount: Int,
    onSendCheer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val isDark = MaterialTheme.colorScheme.background == DarkBg
    val mintAccent = cmrMintAccent()
    val primaryAccent = cmrPrimaryAccent()
    val amberAccent = cmrAmberAccent()

    val totalTasks = assignments.size
    val doneTasks = remember(assignments) { assignments.count { it.completed } }
    val completionRatio = remember(doneTasks, totalTasks) {
        if (totalTasks == 0) 1f else (doneTasks.toFloat() / totalTasks.toFloat()).coerceIn(0f, 1f)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = completionRatio,
        animationSpec = tween(520),
        label = "class_pulse_progress"
    )
    val percentInt = (completionRatio * 100).toInt()

    var cheerPop by remember { mutableStateOf(false) }
    val cheerScale by animateFloatAsState(
        targetValue = if (cheerPop) 1.12f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "cheer_pop_scale"
    )
    LaunchedEffect(cheerPop) {
        if (cheerPop) {
            delay(180)
            cheerPop = false
        }
    }

    val statusText = when {
        totalTasks == 0 -> tr("Belum ada tanggungan tugas saat ini.", "No pending assignments right now.")
        percentInt >= 80 -> tr("Progres kelas sangat baik, pertahankan ritmenya.", "Strong class pace â€” keep the momentum going.")
        percentInt >= 45 -> tr("Setengah jalan selesai, lanjutkan bareng teman.", "Halfway through â€” keep pushing together.")
        else -> tr("Ada beberapa tenggat dekat, yuk cicil bareng.", "Upcoming deadlines ahead â€” tackle them early.")
    }

    // Single lightweight draw-phase shimmer for the animated progress bar
    val barShimmer = rememberInfiniteTransition(label = "pulse_bar_shimmer")
    val sweepState = barShimmer.animateFloat(
        initialValue = -0.25f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
        label = "pulse_bar_sweep"
    )
    val cardBrush = if (isDark) {
        Brush.linearGradient(listOf(DarkSurface, Color(0xFF1A2235)))
    } else {
        Brush.linearGradient(listOf(Color.White, Color(0xFFF3F6FF)))
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, primaryAccent.copy(alpha = if (isDark) 0.30f else 0.18f)),
        shadowElevation = if (isDark) 1.dp else 3.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBrush)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Crisp Animated Ring
                Box(
                    modifier = Modifier.size(56.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 6.dp.toPx()
                        drawArc(
                            color = primaryAccent.copy(alpha = 0.14f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                        drawArc(
                            brush = Brush.sweepGradient(listOf(mintAccent, primaryAccent, mintAccent)),
                            startAngle = -90f,
                            sweepAngle = 360f * animatedProgress,
                            useCenter = false,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = "$percentInt%",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr("Progres Kelas", "Class Pulse"),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.5.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                cheerPop = true
                                onSendCheer()
                            },
                            shape = CircleShape,
                            color = amberAccent.copy(alpha = 0.15f),
                            border = BorderStroke(1.dp, amberAccent.copy(alpha = 0.35f)),
                            modifier = Modifier.graphicsLayer {
                                scaleX = cheerScale
                                scaleY = cheerScale
                            }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ThumbUpOffAlt,
                                    contentDescription = null,
                                    tint = amberAccent,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = if (course.classCheersCount > 0) "${course.classCheersCount}" else tr("Apresiasi", "Cheer"),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = amberAccent
                                )
                            }
                        }
                    }
                    Text(
                        text = statusText,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 16.sp
                    )
                }
            }

            // Animated Horizontal Progress Bar with luminous draw-phase sweep
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape)
                    .background(primaryAccent.copy(alpha = 0.12f))
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val fillW = (size.width * animatedProgress).coerceAtLeast(if (animatedProgress > 0f) 10.dp.toPx() else 0f)
                    if (fillW > 0f) {
                        drawRoundRect(
                            brush = Brush.horizontalGradient(listOf(mintAccent, primaryAccent)),
                            size = androidx.compose.ui.geometry.Size(fillW, size.height),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f, size.height / 2f)
                        )
                        val sweepX = fillW * sweepState.value
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.42f), Color.Transparent),
                                startX = sweepX - 36.dp.toPx(),
                                endX = sweepX + 36.dp.toPx()
                            ),
                            size = androidx.compose.ui.geometry.Size(fillW, size.height),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2f, size.height / 2f)
                        )
                    }
                }
            }

            // Clean 3-metric summary strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PulseMetricTile(
                    label = tr("Tugas Selesai", "Tasks Done"),
                    value = "$doneTasks/$totalTasks",
                    accent = mintAccent,
                    modifier = Modifier.weight(1f)
                )
                PulseMetricTile(
                    label = tr("Polling Aktif", "Active Polls"),
                    value = "$pollsCount",
                    accent = primaryAccent,
                    modifier = Modifier.weight(1f)
                )
                PulseMetricTile(
                    label = tr("Brankas", "Vault Files"),
                    value = "$resourcesCount",
                    accent = cmrSkyAccent(),
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PulseMetricTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = accent.copy(alpha = 0.09f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = value,
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                color = accent
            )
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// â”€â”€â”€ 2. Sesi Fokus Bareng (Study With Circle) â”€â”€â”€

@Composable
fun StudyWithCircleCard(
    course: CourseItem,
    myUid: String?,
    onJoinFocus: (topic: String) -> Unit,
    onLeaveFocus: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background == DarkBg
    val activeEntries = remember(course.activeFocusUids) {
        val cutoff = System.currentTimeMillis() - 3L * 60L * 60L * 1000L // Active within last 3 hours
        course.activeFocusUids.filterValues { it == 0L || it >= cutoff }
    }
    val effectiveUid = myUid ?: "local_self"
    val amIFocusing = activeEntries.containsKey(effectiveUid)
    val activeCount = activeEntries.size
    val activeNames = remember(activeEntries, course.memberNames) {
        activeEntries.keys.map { uid ->
            course.memberNames[uid]?.substringBefore(" ") ?: if (uid == effectiveUid) "Kamu" else "Teman"
        }.take(3)
    }

    // Single lightweight draw-phase pulse for LIVE indicator
    val pulseTransition = rememberInfiniteTransition(label = "study_circle_live")
    val pulseState = pulseTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse),
        label = "live_dot_pulse"
    )

    val cardBrush = if (isDark) {
        Brush.linearGradient(listOf(Color(0xFF1D243C), Color(0xFF182A33)))
    } else {
        Brush.linearGradient(listOf(Color(0xFFEEF2FF), Color(0xFFE6FAF5)))
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, CMRTeal.copy(alpha = if (activeCount > 0) 0.45f else 0.24f)),
        shadowElevation = if (isDark) 1.dp else 3.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(cardBrush)
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        CMRIconBadge(
                            icon = Icons.Default.Timer,
                            tint = CMRTeal,
                            size = 40.dp,
                            iconSize = 20.dp
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = tr("Sesi Fokus Bareng", "Study With Circle"),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (activeCount > 0) {
                                    Surface(
                                        shape = CircleShape,
                                        color = CMRMint.copy(alpha = 0.18f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Canvas(modifier = Modifier.size(7.dp)) {
                                                drawCircle(
                                                    color = CMRMint.copy(alpha = pulseState.value),
                                                    radius = size.minDimension / 2f
                                                )
                                            }
                                            Text(
                                                text = "$activeCount LIVE",
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = CMRMint
                                            )
                                        }
                                    }
                                }
                            }
                            Text(
                                text = if (activeCount > 0) {
                                    val who = activeNames.joinToString(", ")
                                    val topic = course.activeFocusTopic.ifBlank { course.name }
                                    "$who ${tr("sedang fokus", "focusing")} Â· $topic"
                                } else {
                                    tr(
                                        "Mulai sesi Pomodoro bareng teman sekelas agar lebih konsisten!",
                                        "Start a Pomodoro session together with classmates to stay consistent!"
                                    )
                                },
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { onJoinFocus("Fokus Bareng Â· ${course.name}") },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CMRTeal,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(40.dp)
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (amIFocusing) {
                                tr("Lanjutkan di Ruang Fokus", "Open Focus Room")
                            } else {
                                tr("Ikut Fokus Bareng", "Join Study Session")
                            },
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (amIFocusing) {
                        OutlinedButton(
                            onClick = onLeaveFocus,
                            shape = CircleShape,
                            border = BorderStroke(1.dp, CMRTeal.copy(alpha = 0.45f)),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.height(40.dp)
                        ) {
                            Text(
                                text = tr("Selesai", "Leave"),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = CMRTeal
                            )
                        }
                    }
                }
            }
        }
    }
}

// â”€â”€â”€ 3. Polling / Voting Cepat Kelas â”€â”€â”€

@Composable
fun ClassPollCard(
    poll: ClassPollItem,
    myUid: String?,
    canManage: Boolean,
    onVote: (optionId: String) -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val primaryAccent = cmrPrimaryAccent()
    val effectiveUid = myUid ?: "local_self"
    val totalVotes = remember(poll.options) { poll.options.sumOf { it.voterUids.size } }

    CMRBentoCard(
        shape = RoundedCornerShape(22.dp),
        borderColor = primaryAccent.copy(alpha = 0.24f),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = primaryAccent.copy(alpha = 0.13f)
                        ) {
                            Text(
                                text = tr("POLLING CEPAT", "QUICK POLL"),
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.6.sp,
                                color = primaryAccent,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = "$totalVotes ${tr("suara", "votes")}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = poll.question,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.5.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 19.sp
                    )
                    if (poll.createdByName.isNotBlank()) {
                        Text(
                            text = "${tr("Oleh", "By")} ${poll.createdByName}",
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (canManage) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = tr("Hapus polling", "Delete poll"),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                poll.options.forEach { opt ->
                    val isSelected = effectiveUid in opt.voterUids
                    val ratio = if (totalVotes == 0) 0f else (opt.voterUids.size.toFloat() / totalVotes.toFloat()).coerceIn(0f, 1f)
                    val animatedRatio by animateFloatAsState(
                        targetValue = ratio,
                        animationSpec = tween(360),
                        label = "poll_opt_bar_${opt.id}"
                    )
                    val percent = (ratio * 100).toInt()

                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onVote(opt.id)
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) primaryAccent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 42.dp)
                        ) {
                            // Animated vote bar fill
                            if (animatedRatio > 0.005f) {
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .fillMaxWidth(animatedRatio)
                                        .background(
                                            if (isSelected) primaryAccent.copy(alpha = 0.22f)
                                            else primaryAccent.copy(alpha = 0.10f)
                                        )
                                )
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (isSelected) primaryAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(17.dp)
                                    )
                                    Text(
                                        text = opt.text,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                if (totalVotes > 0) {
                                    Text(
                                        text = "$percent%",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isSelected) primaryAccent else MaterialTheme.colorScheme.onSurfaceVariant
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

@Composable
fun CreateClassPollDialog(
    onDismiss: () -> Unit,
    onCreate: (question: String, options: List<String>) -> Unit
) {
    var question by remember { mutableStateOf("") }
    var opt1 by remember { mutableStateOf("") }
    var opt2 by remember { mutableStateOf("") }
    var opt3 by remember { mutableStateOf("") }
    var opt4 by remember { mutableStateOf("") }
    var optionCount by remember { mutableStateOf(2) }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CMRIconBadge(icon = Icons.Default.Poll, tint = cmrPrimaryAccent(), size = 34.dp, iconSize = 17.dp)
                Text(tr("Buat Polling Cepat", "Create Quick Poll"), fontWeight = FontWeight.ExtraBold, fontSize = 17.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it.take(140) },
                    label = { Text(tr("Pertanyaan", "Question")) },
                    placeholder = { Text(tr("Contoh: Kelas pengganti hari apa?", "e.g. Best day for makeup class?")) },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = opt1,
                    onValueChange = { opt1 = it.take(60) },
                    label = { Text("${tr("Pilihan", "Option")} 1") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = opt2,
                    onValueChange = { opt2 = it.take(60) },
                    label = { Text("${tr("Pilihan", "Option")} 2") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                if (optionCount >= 3) {
                    OutlinedTextField(
                        value = opt3,
                        onValueChange = { opt3 = it.take(60) },
                        label = { Text("${tr("Pilihan", "Option")} 3") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (optionCount >= 4) {
                    OutlinedTextField(
                        value = opt4,
                        onValueChange = { opt4 = it.take(60) },
                        label = { Text("${tr("Pilihan", "Option")} 4") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (optionCount < 4) {
                    TextButton(
                        onClick = { optionCount = (optionCount + 1).coerceAtMost(4) },
                        contentPadding = PaddingValues(horizontal = 4.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Tambah Pilihan", "Add Option"), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val opts = listOf(opt1, opt2, opt3, opt4).take(optionCount).filter { it.isNotBlank() }
                    onCreate(question, opts)
                    onDismiss()
                },
                enabled = question.isNotBlank() && listOf(opt1, opt2, opt3, opt4).take(optionCount).count { it.isNotBlank() } >= 2,
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = cmrActivePillContainerColor(), contentColor = Color.White)
            ) {
                Text(tr("Buat Poll", "Create Poll"), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("Batal", "Cancel")) }
        }
    )
}

// â”€â”€â”€ 4. Brankas Materi & Link Penting (Class Vault) â”€â”€â”€

@Composable
fun ClassVaultResourceCard(
    resource: ClassResourceItem,
    canManage: Boolean,
    onOpen: () -> Unit,
    onCopy: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (catIcon, catAccent) = when (resource.category.lowercase()) {
        "slide" -> Icons.Default.Slideshow to cmrAmberAccent()
        "lms" -> Icons.Default.School to cmrPrimaryAccent()
        "video" -> Icons.Default.OndemandVideo to CMRRose
        "drive" -> Icons.Default.CloudQueue to cmrSkyAccent()
        else -> Icons.Default.Link to cmrMintAccent()
    }
    val domainPreview = remember(resource.url) {
        resource.url
            .removePrefix("https://")
            .removePrefix("http://")
            .removePrefix("www.")
            .substringBefore("/")
            .ifBlank { resource.url }
    }

    CMRBentoCard(
        onClick = onOpen,
        shape = RoundedCornerShape(20.dp),
        borderColor = catAccent.copy(alpha = 0.24f),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CMRIconBadge(
                icon = catIcon,
                tint = catAccent,
                size = 42.dp,
                iconSize = 20.dp
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = catAccent.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = resource.category,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = catAccent,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                    if (resource.addedByName.isNotBlank()) {
                        Text(
                            text = resource.addedByName,
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Text(
                    text = resource.title,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = domainPreview,
                    fontSize = 11.sp,
                    color = catAccent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onCopy,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = tr("Salin tautan", "Copy link"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                }
                if (canManage) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = tr("Hapus materi", "Delete resource"),
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AddClassResourceDialog(
    onDismiss: () -> Unit,
    onAdd: (title: String, url: String, category: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    val categories = listOf("Drive", "Slide", "LMS", "Video", "Lainnya")
    var selectedCategory by remember { mutableStateOf("Drive") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                CMRIconBadge(icon = Icons.Default.FolderSpecial, tint = cmrSkyAccent(), size = 34.dp, iconSize = 17.dp)
                Text(tr("Tambah ke Brankas Materi", "Add to Class Vault"), fontWeight = FontWeight.ExtraBold, fontSize = 16.5.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    categories.forEach { cat ->
                        val active = selectedCategory == cat
                        Surface(
                            onClick = { selectedCategory = cat },
                            shape = CircleShape,
                            color = if (active) cmrActivePillContainerColor() else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                        ) {
                            Text(
                                text = cat,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(80) },
                    label = { Text(tr("Judul Materi / Link", "Resource Title")) },
                    placeholder = { Text(tr("Contoh: PPT Pertemuan 5 / Folder Drive", "e.g. Week 5 Slides / Drive Folder")) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = url,
                    onValueChange = { url = it.take(300) },
                    label = { Text("URL / Link") },
                    placeholder = { Text("https://drive.google.com/...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onAdd(title, url, selectedCategory)
                    onDismiss()
                },
                enabled = title.isNotBlank() && url.isNotBlank(),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = cmrActivePillContainerColor(), contentColor = Color.White)
            ) {
                Text(tr("Simpan", "Save"), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr("Batal", "Cancel")) }
        }
    )
}

// â”€â”€â”€ 5. Picker Tema Kartu Kelas Animated (Khusus Admin Circle) â”€â”€â”€

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClassCardThemePickerSheet(
    courseName: String,
    currentThemeId: String,
    language: String,
    onSelectTheme: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val themes = ClassCardThemeCatalog.ALL_THEMES

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = tr("Gaya Kartu Kelas", "Class Card Theme"),
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = "$courseName Â· ${themes.size} ${tr("desain animated", "animated themes")}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = tr("Tutup", "Close"))
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                themes.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { theme ->
                            val selected = currentThemeId == theme.id
                            Surface(
                                onClick = {
                                    onSelectTheme(theme.id)
                                    onDismiss()
                                },
                                shape = RoundedCornerShape(18.dp),
                                color = Color.Transparent,
                                border = BorderStroke(
                                    width = if (selected) 2.5.dp else 1.dp,
                                    color = if (selected) CMRPrimary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(78.dp)
                            ) {
                                Box(modifier = Modifier.fillMaxSize()) {
                                    ClassCardAnimatedBackdrop(
                                        themeId = theme.id,
                                        modifier = Modifier.matchParentSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .matchParentSize()
                                            .background(Color.Black.copy(alpha = 0.22f))
                                    )
                                    Row(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 11.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.Bottom,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (language == "en") theme.nameEn else theme.nameId,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (selected) {
                                            Surface(
                                                shape = CircleShape,
                                                color = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        Icons.Default.Check,
                                                        contentDescription = null,
                                                        tint = CMRPrimary,
                                                        modifier = Modifier.size(13.dp)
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
    }
}
