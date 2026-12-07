package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CMRDefaults
import com.example.model.AgentMessageItem
import com.example.model.CalendarEventItem
import com.example.model.CMRState
import com.example.model.TaskItem
import com.example.ui.components.*
import com.example.ui.i18n.CMRLang
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.ui.theme.*
import com.example.util.RhythmEngine
import com.example.viewmodel.CMRViewModel
import kotlinx.coroutines.launch

private val AgentGradient = Brush.linearGradient(
    listOf(Color(0xFF2563EB), Color(0xFF7C3AED), Color(0xFFDB2777))
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgentScreen(
    state: CMRState,
    viewModel: CMRViewModel,
    modifier: Modifier = Modifier
) {
    val isGenerating by viewModel.agentGenerating.collectAsState()
    val isApiKeyActive by viewModel.customGeminiApiKeyActive.collectAsState()
    var inputText by remember { mutableStateOf("") }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val todayKey = CMRDefaults.toDateKey()
    val todayConflicts = remember(state.events, todayKey) {
        RhythmEngine.findConflicts(state.events, todayKey)
    }
    val topActiveTask = remember(state.tasks, state.classAssignments) {
        state.tasks.firstOrNull { !it.done && it.priority == "Tinggi" }?.title
            ?: state.classAssignments.firstOrNull { !it.completed && it.priority == "Tinggi" }?.title
            ?: state.tasks.firstOrNull { !it.done }?.title
            ?: state.classAssignments.firstOrNull { !it.completed }?.title
    }
    val latestNote = remember(state.notes) {
        state.notes.maxByOrNull { it.updatedAt }
    }

    val lang = LocalAppLanguage.current
    val isEn = CMRLang.isEn(lang)
    val quickPrompts = remember(todayConflicts, topActiveTask, latestNote, isEn) {
        buildList {
            if (todayConflicts.isNotEmpty()) {
                val c = todayConflicts.first()
                add(
                    (if (isEn) "Fix today's schedule conflict" else "Rapikan bentrok jadwal hari ini") to
                        if (isEn) {
                            "Please resolve today's conflict between ${c.first.title} [id=${c.first.id}] (${c.first.time}-${c.first.end}) and ${c.second.title} [id=${c.second.id}] (${c.second.time}-${c.second.end}) by moving one to a free slot."
                        } else {
                            "Tolong rapikan bentrok jadwal hari ini antara ${c.first.title} [id=${c.first.id}] (${c.first.time}-${c.first.end}) dan ${c.second.title} [id=${c.second.id}] (${c.second.time}-${c.second.end}) dengan menggeser salah satunya ke slot kosong."
                        }
                )
            }
            if (!topActiveTask.isNullOrBlank()) {
                add(
                    (if (isEn) "Break priority task into steps" else "Pecah tugas prioritas jadi langkah kecil") to
                        if (isEn) {
                            "Break down the task '$topActiveTask' into 3 clear sub-tasks and schedule realistic focus blocks with no conflicts."
                        } else {
                            "Tolong pecah tugas '$topActiveTask' menjadi 3 sub-tugas terukur dan jadwalkan sesi fokus yang realistis tanpa bentrok."
                        }
                )
            }
            if (latestNote != null && (latestNote.title.isNotBlank() || latestNote.body.isNotBlank())) {
                val snippet = (latestNote.title + ": " + latestNote.body).take(140)
                add(
                    (if (isEn) "Study plan from latest note" else "Rencana belajar dari catatan terakhir") to
                        if (isEn) {
                            "Create a study schedule and review tasks based on my latest note: '$snippet'."
                        } else {
                            "Buatkan jadwal belajar & tugas ulasan berdasarkan catatan terakhir saya: '$snippet'."
                        }
                )
            }
            add(
                (if (isEn) "Review sleep & focus rhythm" else "Evaluasi ritme tidur & fokus minggu ini") to
                    if (isEn) {
                        "Evaluate my next 7 days schedule and sleep routine, then suggest balanced adjustments."
                    } else {
                        "Evaluasi jadwal 7 hari ke depan dan jam tidur saya, lalu sarankan penyesuaian agar fokus tetap seimbang."
                    }
            )
            add(
                (if (isEn) "3-day exam study plan" else "Susun jadwal belajar ujian 3 hari") to
                    if (isEn) {
                        "Create a structured 3-day exam prep schedule without conflicting with sleep or prayer times."
                    } else {
                        "Buatkan jadwal belajar terstruktur untuk persiapan ujian 3 hari ke depan tanpa menabrak jam tidur dan sholat."
                    }
            )
        }
    }

    LaunchedEffect(state.agentMessages.size, isGenerating) {
        val totalItems = 1 + state.agentMessages.size + (if (isGenerating) 1 else 0)
        if (totalItems > 1) {
            listState.animateScrollToItem((totalItems - 1).coerceAtLeast(0))
        }
    }

    val activePillBg = cmrActivePillContainerColor()

    CMRAuroraBackground(
        modifier = modifier
            .fillMaxSize()
            .testTag("agent_screen")
    ) {
    Scaffold(
        containerColor = Color.Transparent,
        modifier = Modifier.fillMaxSize(),
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.9f),
                shadowElevation = 2.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { viewModel.navigateBack() },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Kembali",
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(CMRPrimary.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CapybaraMascot(
                            mood = CapybaraMood.HERO_WAVE,
                            size = 38.dp
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Capi",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp
                            )
                            Surface(
                                shape = CircleShape,
                                color = activePillBg
                            ) {
                                Text(
                                    text = tr("Asisten AI", "AI Assistant"),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = if (isApiKeyActive) {
                                tr("Capi AI · Gemini API Key Aktif", "Capi AI · Gemini API Key Active")
                            } else {
                                tr("Teman Ritme & Jadwal · Ditenagai Gemini", "Rhythm & Schedule Buddy · Powered by Gemini")
                            },
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (state.agentMessages.isNotEmpty()) {
                        Surface(
                            onClick = { viewModel.clearAgentHistory() },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.DeleteSweep,
                                    contentDescription = "Hapus Riwayat",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f),
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Context-Aware Quick Prompts Row (clean editorial pills)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp)
                    ) {
                        items(quickPrompts) { (chipLabel, fullPrompt) ->
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.clickable {
                                    if (!isGenerating) {
                                        viewModel.sendAgentPrompt(fullPrompt)
                                    }
                                }
                            ) {
                                Text(
                                    text = chipLabel,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    // Input Text Bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = {
                                Text(
                                    tr(
                                        "Tulis instruksi agenda, misal: 'Besok ada kuliah jam 8-10'",
                                        "Ask Capi, e.g. 'Schedule class tomorrow 08:00-10:00'"
                                    ),
                                    fontSize = 13.sp
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("agent_input_field"),
                            shape = RoundedCornerShape(26.dp),
                            maxLines = 4,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                focusedBorderColor = CMRPrimary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                            )
                        )

                        FilledIconButton(
                            onClick = {
                                val text = inputText.trim()
                                if (text.isNotBlank() && !isGenerating) {
                                    inputText = ""
                                    viewModel.sendAgentPrompt(text)
                                }
                            },
                            enabled = inputText.isNotBlank() && !isGenerating,
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = activePillBg,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .size(50.dp)
                                .testTag("agent_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Kirim",
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Welcome Card when empty
            if (state.agentMessages.isEmpty()) {
                item {
                    CMRBentoCard(
                        shape = RoundedCornerShape(26.dp),
                        containerColor = cmrTintedCardColor(CMRCardTone.LAVENDER),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(22.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CapybaraMascot(
                                mood = CapybaraMood.HERO_WAVE,
                                size = 112.dp
                            )
                            Text(
                                text = tr("Halo, ${state.userName}! Aku Capi", "Hi ${state.userName}! I'm Capi"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = tr(
                                    "Asisten AI sekaligus teman ritme harianmu di ChronoMemo. Ceritakan jadwal kuliah, ujian, atau tugasmu — Capi bantu susun jadwal rapi tanpa bentrok jam tidur & sholat!",
                                    "Your AI assistant & daily rhythm buddy in ChronoMemo. Share your classes, exams, or tasks — Capi builds a clean schedule respecting your sleep & prayer times!"
                                ),
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                lineHeight = 19.sp
                            )
                        }
                    }
                }
            }

            // Message Items
            items(state.agentMessages, key = { it.id }) { msg ->
                if (msg.role == "user") {
                    UserMessageBubble(text = msg.text)
                } else {
                    AgentMessageCard(
                        message = msg,
                        existingEvents = state.events,
                        onApply = { eventIds, taskIds ->
                            viewModel.applyAgentAgenda(
                                messageId = msg.id,
                                selectedEventIds = eventIds,
                                selectedTaskIds = taskIds
                            )
                        }
                    )
                }
            }

            // Typing Indicator
            if (isGenerating) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = tr("Capi sedang merancang agenda terbaikmu...", "Capi is crafting your ideal schedule..."),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun UserMessageBubble(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 20.dp, topEnd = 6.dp, bottomStart = 20.dp, bottomEnd = 20.dp),
            color = cmrActivePillContainerColor(),
            shadowElevation = 3.dp,
            modifier = Modifier.widthIn(max = 285.dp)
        ) {
            Text(
                text = text,
                color = Color.White,
                fontSize = 14.sp,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
private fun AgentMessageCard(
    message: AgentMessageItem,
    existingEvents: List<CalendarEventItem>,
    onApply: (selectedEventIds: Set<Long>, selectedTaskIds: Set<Long>) -> Unit
) {
    var selectedEventIds by remember(message.id, message.suggestedEvents) {
        mutableStateOf(message.suggestedEvents.map { it.id }.toSet())
    }
    var selectedTaskIds by remember(message.id, message.suggestedTasks) {
        mutableStateOf(message.suggestedTasks.map { it.id }.toSet())
    }
    val totalSuggested = message.suggestedEvents.size + message.suggestedTasks.size
    val totalSelected = selectedEventIds.size + selectedTaskIds.size

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(AgentGradient),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(18.dp)
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CMRBentoCard(
                shape = RoundedCornerShape(topStart = 6.dp, topEnd = 22.dp, bottomStart = 22.dp, bottomEnd = 22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val badgeLabel = message.modelUsed?.takeIf { it.isNotBlank() }
                        ?: if (message.isOfflineFallback) "Mode Offline" else "Gemini AI"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Capi AI",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Surface(
                            shape = CircleShape,
                            color = if (message.isOfflineFallback) {
                                MaterialTheme.colorScheme.surfaceVariant
                            } else {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            }
                        ) {
                            Text(
                                text = badgeLabel,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (message.isOfflineFallback) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.primary
                                },
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = message.text,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        lineHeight = 20.sp
                    )

                    if (message.isOfflineFallback && !message.fallbackReason.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        ) {
                            Text(
                                text = "Mode Offline · ${message.fallbackReason}",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Display Suggested Events if any
                    if (message.suggestedEvents.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                        Text(
                            text = "Jadwal yang Dirancang (${message.suggestedEvents.size}):",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary
                        )

                        message.suggestedEvents.forEach { event ->
                            val isChecked = event.id in selectedEventIds
                            val replacedOldEvent = remember(event.replacesEventId, existingEvents) {
                                event.replacesEventId?.let { targetId ->
                                    existingEvents.find { it.id == targetId && it.remoteClassId == null }
                                }
                            }
                            val conflicts = remember(event, existingEvents, message.applied) {
                                if (message.applied) emptyList()
                                else RhythmEngine.findConflictsAgainstExisting(
                                    event,
                                    existingEvents.filter { it.id != event.replacesEventId }
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isChecked || message.applied) {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.18f)
                                },
                                border = BorderStroke(
                                    width = if (conflicts.isNotEmpty() && !message.applied) 1.2.dp else 0.8.dp,
                                    color = when {
                                        conflicts.isNotEmpty() && !message.applied -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.7f)
                                        isChecked && !message.applied -> MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !message.applied) {
                                        selectedEventIds = if (isChecked) {
                                            selectedEventIds - event.id
                                        } else {
                                            selectedEventIds + event.id
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (!message.applied) {
                                        Checkbox(
                                            checked = isChecked,
                                            onCheckedChange = { checked ->
                                                selectedEventIds = if (checked) {
                                                    selectedEventIds + event.id
                                                } else {
                                                    selectedEventIds - event.id
                                                }
                                            },
                                            modifier = Modifier.size(22.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.Event,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(event.title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(
                                            "${event.date} · ${event.time} - ${event.end}${if (event.location.isNotBlank()) " · ${event.location}" else ""}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        if (replacedOldEvent != null && !message.applied) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.SwapHoriz,
                                                    contentDescription = "Menggeser jadwal",
                                                    tint = MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = "Menggeser jadwal lama (${replacedOldEvent.time}–${replacedOldEvent.end})",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.secondary
                                                )
                                            }
                                        }
                                        if (conflicts.isNotEmpty()) {
                                            val firstHit = conflicts.first()
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.WarningAmber,
                                                    contentDescription = "Bentrok",
                                                    tint = MaterialTheme.colorScheme.tertiary,
                                                    modifier = Modifier.size(13.dp)
                                                )
                                                Text(
                                                    text = "Bentrok dengan ${firstHit.title} (${firstHit.time}–${firstHit.end})",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.tertiary
                                                )
                                            }
                                        }
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                    ) {
                                        Text(
                                            text = event.type,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Display Suggested Tasks if any
                    if (message.suggestedTasks.isNotEmpty()) {
                        Text(
                            text = "Tugas Terkait (${message.suggestedTasks.size}):",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.secondary
                        )

                        message.suggestedTasks.forEach { task ->
                            val isChecked = task.id in selectedTaskIds
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isChecked || message.applied) {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.18f)
                                },
                                border = BorderStroke(
                                    0.8.dp,
                                    if (isChecked && !message.applied) MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(enabled = !message.applied) {
                                        selectedTaskIds = if (isChecked) {
                                            selectedTaskIds - task.id
                                        } else {
                                            selectedTaskIds + task.id
                                        }
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (!message.applied) {
                                        Checkbox(
                                            checked = isChecked,
                                            onCheckedChange = { checked ->
                                                selectedTaskIds = if (checked) {
                                                    selectedTaskIds + task.id
                                                } else {
                                                    selectedTaskIds - task.id
                                                }
                                            },
                                            modifier = Modifier.size(22.dp)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircleOutline,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(task.title, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                                        if (task.description.isNotBlank()) {
                                            Text(task.description, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text("${task.date} jam ${task.time}", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    val (prioBg, prioColor) = cmrPriorityColors(task.priority)
                                    Surface(
                                        shape = CircleShape,
                                        color = prioBg
                                    ) {
                                        Text(
                                            text = task.priority,
                                            color = prioColor,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Apply Action Button
                    if (totalSuggested > 0) {
                        Spacer(modifier = Modifier.height(4.dp))
                        if (message.applied) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = CMRSuccess,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Sudah Diterapkan ke Kalender & Tugas",
                                    color = CMRSuccess,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        } else {
                            Button(
                                onClick = { onApply(selectedEventIds, selectedTaskIds) },
                                enabled = totalSelected > 0,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = cmrActivePillContainerColor(),
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .testTag("apply_agenda_button")
                            ) {
                                Icon(Icons.Default.AddAlarm, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (totalSelected == totalSuggested) {
                                        tr("Terapkan ke Jadwal Saya ($totalSelected)", "Apply to My Schedule ($totalSelected)")
                                    } else {
                                        tr("Terapkan $totalSelected dari $totalSuggested Terpilih", "Apply $totalSelected of $totalSuggested Selected")
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
