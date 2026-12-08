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
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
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
    val tone: CMRCardTone,
    val lockedForGuest: Boolean = false,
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
    isGuest: Boolean = false,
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
    val fabBobYState = inf.animateFloat(
        initialValue = -5f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1700, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "capi_bob_y"
    )
    val fabPulseScaleState = inf.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(2100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "capi_pulse_scale"
    )
    val fabTiltState = inf.animateFloat(
        initialValue = -4.5f,
        targetValue = 4.5f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "capi_tilt"
    )

    val entries = remember(onAddEvent, onAddTask, onAddNote, onStartFocus, onOpenCapiAi, isGuest) {
        listOf(
            SpeedDialMenuEntry(
                key = "agenda",
                titleId = "Agenda",
                titleEn = "Event",
                subtitleId = "Jadwal & pengingat baru",
                subtitleEn = "New schedule & reminder",
                icon = Icons.Outlined.CalendarToday,
                badgeColor = Color(0xFF4F46E5),
                tone = CMRCardTone.LAVENDER,
                onClick = onAddEvent
            ),
            SpeedDialMenuEntry(
                key = "tugas",
                titleId = "Tugas",
                titleEn = "Task",
                subtitleId = "Daftar yang harus selesai",
                subtitleEn = "To-do & deadline tracker",
                icon = Icons.Default.Check,
                badgeColor = Color(0xFFDB2777),
                tone = CMRCardTone.PEACH,
                onClick = onAddTask
            ),
            SpeedDialMenuEntry(
                key = "catatan",
                titleId = "Catatan",
                titleEn = "Note",
                subtitleId = "Tulis ide dengan cepat",
                subtitleEn = "Capture quick ideas & links",
                icon = Icons.Default.EditNote,
                badgeColor = Color(0xFF7C3AED),
                tone = CMRCardTone.LAVENDER,
                onClick = onAddNote
            ),
            SpeedDialMenuEntry(
                key = "fokus",
                titleId = "Jam Belajar",
                titleEn = "Study Focus",
                subtitleId = "Mulai sesi fokus tenang",
                subtitleEn = "Launch calm Pomodoro session",
                icon = Icons.AutoMirrored.Outlined.MenuBook,
                badgeColor = Color(0xFF0D9488),
                tone = CMRCardTone.MINT,
                onClick = onStartFocus
            ),
            SpeedDialMenuEntry(
                key = "capi_ai",
                titleId = "Tanya Capi AI",
                titleEn = "Ask Capi AI",
                subtitleId = if (isGuest) "Masuk akun untuk membuka AI" else "Atur agenda otomatis",
                subtitleEn = if (isGuest) "Sign in to unlock Capi AI" else "Auto-plan your day with AI",
                icon = Icons.Default.AutoAwesome,
                badgeColor = Color(0xFF2563EB),
                tone = CMRCardTone.SKY,
                lockedForGuest = isGuest,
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
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Compact Frosted Header Pill
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                    ) {
                        Text(
                            text = tr("Aksi Cepat Capi", "Capi Quick Actions"),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.8.sp,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }

                    entries.forEach { entry ->
                        val tintedBg = cmrTintedCardColor(entry.tone)
                        val cardBorder = entry.badgeColor.copy(alpha = if (isDark) 0.42f else 0.22f)
                        Surface(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                expanded = false
                                entry.onClick()
                            },
                            shape = RoundedCornerShape(24.dp),
                            color = tintedBg,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            border = BorderStroke(1.1.dp, cardBorder),
                            shadowElevation = if (isDark) 5.dp else 10.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("speed_dial_${entry.key}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(13.dp)
                            ) {
                                CMRIconBadge(
                                    icon = entry.icon,
                                    tint = entry.badgeColor,
                                    size = 46.dp,
                                    iconSize = 22.dp,
                                    cornerRadius = 15.dp,
                                    filledGradient = true
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        text = CMRLang.tr(lang, entry.titleId, entry.titleEn),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = CMRLang.tr(lang, entry.subtitleId, entry.subtitleEn),
                                        fontSize = 11.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (entry.lockedForGuest) {
                                    Surface(
                                        shape = CircleShape,
                                        color = entry.badgeColor.copy(alpha = 0.14f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = tr("Terkunci", "Locked"),
                                            tint = entry.badgeColor,
                                            modifier = Modifier
                                                .padding(7.dp)
                                                .size(15.dp)
                                        )
                                    }
                                } else {
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surface.copy(alpha = if (isDark) 0.55f else 0.85f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ChevronRight,
                                            contentDescription = null,
                                            tint = entry.badgeColor,
                                            modifier = Modifier
                                                .padding(5.dp)
                                                .size(17.dp)
                                        )
                                    }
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

                // Pure Floating Capi Companion (NO background box!) with highlighted idle glow + breathing bob;
                // morphs cleanly into a sleek circular gradient X button when expanded!
                if (expanded) {
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            expanded = false
                        },
                        shape = CircleShape,
                        color = Color.Transparent,
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .size(58.dp)
                            .testTag("fab_quick_add")
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Brush.linearGradient(listOf(CMRPrimary, CMRPrimaryPurple))),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = tr("Tutup menu cepat", "Close quick menu"),
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .graphicsLayer {
                                translationY = fabBobYState.value
                                scaleX = fabPulseScaleState.value
                                scaleY = fabPulseScaleState.value
                                rotationZ = fabTiltState.value
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                poseIdx = (poseIdx + 1) % poses.size
                                expanded = true
                            }
                            .testTag("fab_quick_add"),
                        contentAlignment = Alignment.Center
                    ) {
                        // Soft luminous radial highlight aura behind floating Capi (zero box/border!)
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val c = Offset(size.width / 2f, size.height * 0.56f)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        (if (isDark) DarkPrimary else Color(0xFFFFD59E)).copy(alpha = if (isDark) 0.34f else 0.42f),
                                        (if (isDark) CMRPrimaryPurple else CMRPrimaryLight).copy(alpha = 0.16f),
                                        Color.Transparent
                                    ),
                                    center = c,
                                    radius = size.minDimension * 0.50f
                                ),
                                radius = size.minDimension * 0.50f,
                                center = c
                            )
                        }
                        CapybaraMascot(
                            mood = poses[poseIdx % poses.size],
                            size = 64.dp,
                            animated = true
                        )
                    }
                }
            }
        }
    }
}
