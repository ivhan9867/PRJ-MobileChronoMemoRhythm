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

    val quickPrompts = remember(todayConflicts, topActiveTask, latestNote) {
        buildList {
            if (todayConflicts.isNotEmpty()) {
                val c = todayConflicts.first()
                add(
                    "Rapikan bentrok jadwal hari ini" to
                        "Tolong rapikan bentrok jadwal hari ini antara ${c.first.title} [id=${c.first.id}] (${c.first.time}-${c.first.end}) dan ${c.second.title} [id=${c.second.id}] (${c.second.time}-${c.second.end}) dengan menggeser salah satunya ke slot kosong."
                )
            }
            if (!topActiveTask.isNullOrBlank()) {
                add(
                    "Pecah tugas prioritas jadi langkah kecil" to
                        "Tolong pecah tugas '$topActiveTask' menjadi 3 sub-tugas terukur dan jadwalkan sesi fokus yang realistis tanpa bentrok."
                )
            }
            if (latestNote != null && (latestNote.title.isNotBlank() || latestNote.body.isNotBlank())) {
                val snippet = (latestNote.title + ": " + latestNote.body).take(140)
                add(
                    "Rencana belajar dari catatan terakhir" to
                        "Buatkan jadwal belajar & tugas ulasan berdasarkan catatan terakhir saya: '$snippet'."
                )
            }
            add(
                "Evaluasi ritme tidur & fokus minggu ini" to
                    "Evaluasi jadwal 7 hari ke depan dan jam tidur saya, lalu sarankan penyesuaian agar fokus tetap seimbang."
            )
            add(
                "Susun jadwal belajar ujian 3 hari" to
                    "Buatkan jadwal belajar terstruktur untuk persiapan ujian 3 hari ke depan tanpa menabrak jam tidur."
            )
        }
    }

    LaunchedEffect(state.agentMessages.size, isGenerating) {
        val totalItems = 1 + state.agentMessages.size + (if (isGenerating) 1 else 0)
        if (totalItems > 1) {
            listState.animateScrollToItem((totalItems - 1).coerceAtLeast(0))
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("agent_screen"),
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { viewModel.navigateBack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }

                    CMRAppLogo(
                        size = 38.dp,
                        shape = CircleShape,
                        elevation = 2.dp
                    )

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Taurus",
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "Asisten AI",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = if (isApiKeyActive) {
                                "Dual-Mode · Gemini API Key Aktif"
                            } else {
                                "Ditenagai Gemini AI · Siap membantu"
                            },
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (state.agentMessages.isNotEmpty()) {
                        IconButton(onClick = { viewModel.clearAgentHistory() }) {
                            Icon(
                                imageVector = Icons.Default.DeleteSweep,
                                contentDescription = "Hapus Riwayat",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Context-Aware Quick Prompts Row (clean, no emoji clutter)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(horizontal = 2.dp)
                    ) {
                        items(quickPrompts) { (chipLabel, fullPrompt) ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = BorderStroke(1.dp, CMRPrimary.copy(alpha = 0.25f)),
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
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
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
                                Text("Tulis instruksi agenda, misal: 'Besok ada kuliah jam 8-10'", fontSize = 13.sp)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("agent_input_field"),
                            shape = RoundedCornerShape(24.dp),
                            maxLines = 4,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CMRPrimary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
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
                                containerColor = CMRPrimary,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .size(48.dp)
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
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CMRAppLogo(
                                size = 68.dp,
                                shape = CircleShape,
                                elevation = 6.dp
                            )
                            Text(
                                text = "Halo, ${state.userName}!",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Saya Taurus, Asisten AI Agenda pintar di ChronoMemo. Jelaskan rencana kegiatan, ujian, jadwal kuliah, atau tugas Anda. Taurus akan membuatkan jadwal rapi yang bisa langsung diterapkan ke kalender!",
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
                            text = "Taurus sedang merancang agenda terbaik...",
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

@Composable
private fun UserMessageBubble(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 16.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp),
            color = CMRPrimary,
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Text(
                text = text,
                color = Color.White,
                fontSize = 14.sp,
                modifier = Modifier.padding(14.dp)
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
            Surface(
                shape = RoundedCornerShape(topStart = 4.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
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
                            text = "Taurus",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Surface(
                            shape = RoundedCornerShape(6.dp),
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
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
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
                                    val prioColor = when (task.priority) {
                                        "Tinggi" -> MaterialTheme.colorScheme.error
                                        "Sedang" -> MaterialTheme.colorScheme.tertiary
                                        else -> MaterialTheme.colorScheme.secondary
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = prioColor.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = task.priority,
                                            color = prioColor,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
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
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CMRPrimary),
                                modifier = Modifier.fillMaxWidth().testTag("apply_agenda_button")
                            ) {
                                Icon(Icons.Default.AddAlarm, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (totalSelected == totalSuggested) {
                                        "Terapkan ke Jadwal Saya ($totalSelected)"
                                    } else {
                                        "Terapkan $totalSelected dari $totalSuggested Terpilih"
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
