package com.example.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.CMRLang
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.ui.theme.*
import kotlinx.coroutines.delay

private data class SpeedDialMenuEntry(
    val key: String,
    val titleId: String,
    val titleEn: String,
    val subtitleId: String,
    val subtitleEn: String,
    val icon: ImageVector,
    val badgeColor: Color,
    val onClick: () -> Unit
)

/**
 * Interactive Multi-Pose Capi Companion FAB + Reference-Matched Stacked Speed-Dial Menu.
 * - Collapsed: Animated Capi button that cycles through lively poses and periodically pops
 *   a brief friendly check-in bubble ("Udah minum air?", "Ada jadwal baru?", "Tanya Capi yuk!").
 * - Expanded: Smooth dimmed backdrop with 5 stacked high-craft rounded action cards
 *   (Agenda, Tugas, Catatan, Jam Belajar, Tanya Capi AI) above a morphing Indigo X button.
 */
@Composable
fun InteractiveCapiSpeedDialOverlay(
    visible: Boolean,
    hasActivePlayer: Boolean,
    onAddEvent: () -> Unit,
    onAddTask: () -> Unit,
    onAddNote: () -> Unit,
    onStartFocus: () -> Unit,
    onOpenCapiAi: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!visible) return

    val isDark = MaterialTheme.colorScheme.background == DarkBg
    val lang = LocalAppLanguage.current
    val haptic = LocalHapticFeedback.current

    var expanded by remember { mutableStateOf(false) }

    BackHandler(enabled = expanded) {
        expanded = false
    }

    // Multi-pose cycle & periodic playful speech bubble when collapsed
    val poses = remember {
        listOf(
            CapybaraMood.PEEK_HI,
            CapybaraMood.HERO_WAVE,
            CapybaraMood.DUCK_ON_HEAD,
            CapybaraMood.ORGANIZER,
            CapybaraMood.HAPPY_SPARKLE,
            CapybaraMood.LOVE_HEART
        )
    }
    val prompts = remember {
        listOf(
            "Ada agenda baru?" to "Any new schedule?",
            "Udah minum air?" to "Had water yet?",
            "Mau fokus 25 mnt?" to "Ready to focus?",
            "Tanya Capi yuk!" to "Ask Capi AI!",
            "Catat ide cepat?" to "Jot a quick note?",
            "Semangat hari ini!" to "You've got this!"
        )
    }
    var poseIdx by remember { mutableIntStateOf(0) }
    var showPromptBubble by remember { mutableStateOf(false) }

    LaunchedEffect(expanded) {
        if (expanded) {
            showPromptBubble = false
            return@LaunchedEffect
        }
        delay(2800L)
        while (!expanded) {
            showPromptBubble = true
            delay(4200L)
            showPromptBubble = false
            delay(5200L)
            poseIdx = (poseIdx + 1) % poses.size
        }
    }

    val inf = rememberInfiniteTransition(label = "capi_fab_bob")
    val fabBobY by inf.animateFloat(
        initialValue = -2.5f,
        targetValue = 2.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "capi_bob_y"
    )

    val entries = remember(onAddEvent, onAddTask, onAddNote, onStartFocus, onOpenCapiAi) {
        listOf(
            SpeedDialMenuEntry(
                key = "agenda",
                titleId = "Agenda",
                titleEn = "Event",
                subtitleId = "Jadwal & pengingat baru",
                subtitleEn = "New schedule & reminder",
                icon = Icons.Outlined.CalendarToday,
                badgeColor = Color(0xFF4F46E5),
                onClick = onAddEvent
            ),
            SpeedDialMenuEntry(
                key = "tugas",
                titleId = "Tugas",
                titleEn = "Task",
                subtitleId = "Daftar yang harus selesai",
                subtitleEn = "To-do & deadline tracker",
                icon = Icons.Default.Check,
                badgeColor = Color(0xFF9333EA),
                onClick = onAddTask
            ),
            SpeedDialMenuEntry(
                key = "catatan",
                titleId = "Catatan",
                titleEn = "Note",
                subtitleId = "Tulis ide dengan cepat",
                subtitleEn = "Capture quick ideas & links",
                icon = Icons.Default.EditNote,
                badgeColor = Color(0xFF6D28D9),
                onClick = onAddNote
            ),
            SpeedDialMenuEntry(
                key = "fokus",
                titleId = "Jam Belajar",
                titleEn = "Study Focus",
                subtitleId = "Mulai sesi fokus tenang",
                subtitleEn = "Launch calm Pomodoro session",
                icon = Icons.AutoMirrored.Outlined.MenuBook,
                badgeColor = Color(0xFF0F766E),
                onClick = onStartFocus
            ),
            SpeedDialMenuEntry(
                key = "capi_ai",
                titleId = "Tanya Capi AI",
                titleEn = "Ask Capi AI",
                subtitleId = "Atur agenda otomatis",
                subtitleEn = "Auto-plan your day with AI",
                icon = Icons.Default.AutoAwesome,
                badgeColor = Color(0xFF2563EB),
                onClick = onOpenCapiAi
            )
        )
    }

    val bottomDockPadding = if (hasActivePlayer) 156.dp else 94.dp

    Box(modifier = modifier.fillMaxSize()) {
        // 1. Dimmed full-screen scrim when expanded
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(180))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x9E161A2E))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) { expanded = false }
            )
        }

        // 2. Stacked Speed-Dial Cards + Interactive Capi Trigger docked bottom-right
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(
                    start = 22.dp,
                    end = 20.dp,
                    bottom = bottomDockPadding
                ),
            horizontalAlignment = Alignment.End,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Staggered Stacked Cards matching reference layout!
            AnimatedVisibility(
                visible = expanded,
                enter = fadeIn(tween(220)) + slideInVertically(
                    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
                ) { it / 3 },
                exit = fadeOut(tween(160)) + slideOutVertically(tween(160)) { it / 4 }
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(11.dp)
                ) {
                    entries.forEach { entry ->
                        val cardSurface = if (isDark) DarkSurface else Color.White
                        val cardBorder = if (isDark) entry.badgeColor.copy(alpha = 0.34f) else Color.White
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                expanded = false
                                entry.onClick()
                            },
                            shape = RoundedCornerShape(22.dp),
                            color = cardSurface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = BorderStroke(1.dp, cardBorder),
                            shadowElevation = if (isDark) 4.dp else 8.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("speed_dial_${entry.key}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(15.dp),
                                    color = entry.badgeColor,
                                    modifier = Modifier.size(46.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = entry.icon,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(1.dp)
                                ) {
                                    Text(
                                        text = CMRLang.tr(lang, entry.titleId, entry.titleEn),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = CMRLang.tr(lang, entry.subtitleId, entry.subtitleEn),
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Trigger Row: Optional Interactive Capi Check-in Speech Bubble + Capi / X Squircle Button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AnimatedVisibility(
                    visible = !expanded && showPromptBubble,
                    enter = fadeIn(tween(240)) + slideInHorizontally(tween(240)) { it / 3 },
                    exit = fadeOut(tween(180)) + slideOutHorizontally(tween(180)) { it / 4 }
                ) {
                    val (idMsg, enMsg) = prompts[poseIdx % prompts.size]
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            expanded = true
                        },
                        shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp, bottomStart = 18.dp, bottomEnd = 6.dp),
                        color = if (isDark) DarkSurface else Color.White,
                        border = BorderStroke(1.dp, if (isDark) CMRPrimaryLight.copy(alpha = 0.4f) else Color(0xFFE6DFFF)),
                        shadowElevation = if (isDark) 2.dp else 5.dp
                    ) {
                        Text(
                            text = CMRLang.tr(lang, idMsg, enMsg),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp)
                        )
                    }
                }

                // Interactive Capi Companion Button (morphs into sleek Indigo X button when expanded!)
                val buttonShape = RoundedCornerShape(20.dp)
                Surface(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        if (!expanded) {
                            poseIdx = (poseIdx + 1) % poses.size
                        }
                        expanded = !expanded
                    },
                    shape = buttonShape,
                    color = if (expanded) {
                        if (isDark) CMRPrimaryLight else CMRPrimary
                    } else {
                        if (isDark) DarkTintLavender else Color.White
                    },
                    border = BorderStroke(
                        width = if (expanded) 0.dp else 1.8.dp,
                        color = if (expanded) Color.Transparent else if (isDark) CMRPrimaryLight.copy(alpha = 0.55f) else Color(0xFFE2DAFF)
                    ),
                    shadowElevation = if (isDark) 6.dp else 10.dp,
                    modifier = Modifier
                        .size(60.dp)
                        .graphicsLayer {
                            translationY = if (expanded) 0f else fabBobY
                        }
                        .testTag("fab_quick_add")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                if (expanded) {
                                    Brush.linearGradient(listOf(CMRPrimary, CMRPrimaryPurple))
                                } else {
                                    Brush.radialGradient(
                                        listOf(
                                            if (isDark) Color(0xFF2B3263) else Color(0xFFFFF6EE),
                                            if (isDark) DarkSurface else Color(0xFFF2EEFF)
                                        )
                                    )
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (expanded) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = tr("Tutup menu cepat", "Close quick menu"),
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        } else {
                            CapybaraMascot(
                                mood = poses[poseIdx % poses.size],
                                size = 50.dp,
                                animated = true
                            )
                        }
                    }
                }
            }
        }
    }
}
