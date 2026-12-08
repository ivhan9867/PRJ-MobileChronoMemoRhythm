package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.CMRDefaults
import com.example.model.AgentChatSession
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
    if (!state.isLoggedIn || state.authProvider == "guest") {
        CMRAuroraBackground(modifier = modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { viewModel.navigateBack() },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = tr("Kembali", "Back"),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = "Capi AI",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                CMRGuestLockedGate(
                    featureTitle = tr("Asisten Capi AI Terkunci", "Capi AI Assistant Locked"),
                    featureSubtitle = tr(
                        "Fitur asisten pintar Capi AI hanya tersedia untuk pengguna yang sudah masuk. Yuk login atau buat akun biar Capi bisa bantu atur jadwalmu otomatis!",
                        "Capi AI assistant is available for signed-in users. Sign in or create an account so Capi can auto-plan your schedule!"
                    ),
                    accentColor = CMRPrimary,
                    onSignInClick = { viewModel.openLoginFromGuest() },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        return
    }

    val isGenerating by viewModel.agentGenerating.collectAsState()
    val isApiKeyActive by viewModel.customGeminiApiKeyActive.collectAsState()
    var inputText by remember { mutableStateOf("") }
    var pendingImageUri by remember { mutableStateOf<String?>(null) }
    var showHistorySheet by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingImageUri = uri.toString()
        }
    }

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
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        modifier = Modifier.fillMaxSize(),
        topBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                shadowElevation = 2.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = { viewModel.navigateBack() },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.size(38.dp)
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

                    Spacer(modifier = Modifier.width(12.dp))

                    // Signature Capi AI Avatar with live emerald pulse dot
                    Box(modifier = Modifier.size(44.dp)) {
                        Surface(
                            shape = RoundedCornerShape(15.dp),
                            color = CMRPrimary.copy(alpha = 0.12f),
                            border = BorderStroke(1.2.dp, CMRPrimary.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                CapybaraMascot(
                                    mood = CapybaraMood.HERO_WAVE,
                                    size = 40.dp,
                                    animated = true
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(2.dp)
                                .clip(CircleShape)
                                .background(CMRSuccess)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Capi AI",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.5.sp,
                                letterSpacing = (-0.3).sp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Surface(
                                shape = CircleShape,
                                color = Color.Transparent,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(Brush.horizontalGradient(listOf(CMRPrimary, CMRPrimaryPurple)))
                            ) {
                                Text(
                                    text = "PRO",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 0.8.sp,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = tr("Asisten Ritme & Jadwal Pintar", "Smart Rhythm & Schedule Assistant"),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        // Chat History Drawer Button
                        Surface(
                            onClick = { showHistorySheet = true },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.60f),
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("agent_history_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.History,
                                    contentDescription = tr("Riwayat Chat", "Chat History"),
                                    tint = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        // New Chat Session Button
                        Surface(
                            onClick = {
                                pendingImageUri = null
                                viewModel.startNewAgentSession()
                            },
                            shape = CircleShape,
                            color = CMRPrimary.copy(alpha = 0.12f),
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("agent_new_chat_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.AddComment,
                                    contentDescription = tr("Obrolan Baru", "New Chat"),
                                    tint = CMRPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.98f),
                shadowElevation = 10.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.ime.union(WindowInsets.navigationBars))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Context-Aware Quick Prompts Row (auto-hides while typing so keyboard space stays clean!)
                    if (inputText.isEmpty()) {
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(horizontal = 2.dp)
                        ) {
                            items(quickPrompts) { (chipLabel, fullPrompt) ->
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.60f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                                    modifier = Modifier.clickable {
                                        if (!isGenerating) {
                                            viewModel.sendAgentPrompt(fullPrompt)
                                        }
                                    }
                                ) {
                                    Text(
                                        text = chipLabel,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Pending Schedule Image Attachment Preview
                    if (pendingImageUri != null) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, CMRPrimary.copy(alpha = 0.28f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                AsyncImage(
                                    model = pendingImageUri,
                                    contentDescription = tr("Lampiran gambar jadwal", "Schedule image attachment"),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tr("Foto jadwal / tugas terlampir", "Schedule / task image attached"),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = tr("Hanya gambar jadwal, tugas, atau catatan belajar", "Schedules, tasks, or study notes only"),
                                        fontSize = 10.5.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(
                                    onClick = { pendingImageUri = null },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = tr("Hapus lampiran", "Remove attachment"),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Sleek Pill Composer Bar with Schedule Image Upload
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = {
                                if (!isGenerating) {
                                    imagePickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                }
                            },
                            shape = CircleShape,
                            color = if (pendingImageUri != null) CMRPrimary.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, if (pendingImageUri != null) CMRPrimary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .size(46.dp)
                                .testTag("agent_attach_image_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.AddPhotoAlternate,
                                    contentDescription = tr("Unggah foto jadwal", "Upload schedule photo"),
                                    tint = if (pendingImageUri != null) CMRPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(21.dp)
                                )
                            }
                        }

                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            placeholder = {
                                Text(
                                    tr(
                                        "Tanya atau kirim foto jadwal ke Capi AI...",
                                        "Ask or attach a schedule photo for Capi AI..."
                                    ),
                                    fontSize = 13.sp
                                )
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("agent_input_field"),
                            shape = RoundedCornerShape(24.dp),
                            maxLines = 4,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.40f),
                                focusedBorderColor = CMRPrimary,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                            )
                        )

                        FilledIconButton(
                            onClick = {
                                val text = inputText.trim()
                                val img = pendingImageUri
                                if ((text.isNotBlank() || !img.isNullOrBlank()) && !isGenerating) {
                                    inputText = ""
                                    pendingImageUri = null
                                    viewModel.sendAgentPrompt(text, img)
                                }
                            },
                            enabled = (inputText.isNotBlank() || !pendingImageUri.isNullOrBlank()) && !isGenerating,
                            shape = CircleShape,
                            colors = IconButtonDefaults.filledIconButtonColors(
                                containerColor = activePillBg,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("agent_send_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Kirim",
                                modifier = Modifier.size(19.dp)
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
                                    "Ceritakan jadwal kuliah, ujian, atau tugasmu. Capi bantu susun jadwal rapi tanpa bentrok jam tidur dan ibadah.",
                                    "Share your classes, exams, or tasks. Capi builds a clean schedule around your sleep and prayer times."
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
                    UserMessageBubble(text = msg.text, imageUri = msg.imageUri)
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

            // Typing Indicator (Clean Capi thinking card)
            if (isGenerating) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CMRPrimary.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, CMRPrimary.copy(alpha = 0.24f)),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                CapybaraMascot(mood = CapybaraMood.ORGANIZER, size = 32.dp, animated = true)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(topStart = 6.dp, topEnd = 20.dp, bottomStart = 20.dp, bottomEnd = 20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                            shadowElevation = 2.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(15.dp),
                                    strokeWidth = 2.dp,
                                    color = CMRPrimary
                                )
                                Text(
                                    text = tr("Capi sedang menyusun jawaban...", "Capi is crafting your reply..."),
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

    // Chat History Modal Bottom Sheet
    if (showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = tr("Riwayat Chat Capi AI", "Capi AI Chat History"),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${state.agentSessions.size} ${tr("sesi tersimpan", "saved sessions")}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Button(
                        onClick = {
                            pendingImageUri = null
                            viewModel.startNewAgentSession()
                            showHistorySheet = false
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = activePillBg, contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(tr("Obrolan Baru", "New Chat"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (state.agentSessions.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CapybaraMascot(mood = CapybaraMood.PEEK_HI, size = 76.dp, animated = false)
                            Text(
                                text = tr("Belum ada riwayat chat tersimpan", "No saved chat history yet"),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = tr("Setiap percakapanmu dengan Capi AI akan tersimpan otomatis di sini.", "Every conversation with Capi AI will be saved here automatically."),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 380.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(state.agentSessions, key = { it.id }) { session ->
                            val isActive = session.id == state.activeAgentSessionId
                            val dateLabel = remember(session.updatedAt) {
                                java.text.SimpleDateFormat("d MMM · HH:mm", java.util.Locale.getDefault())
                                    .format(java.util.Date(session.updatedAt))
                            }
                            Surface(
                                onClick = {
                                    pendingImageUri = null
                                    viewModel.selectAgentSession(session.id)
                                    showHistorySheet = false
                                },
                                shape = RoundedCornerShape(18.dp),
                                color = if (isActive) {
                                    CMRPrimary.copy(alpha = 0.12f)
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                },
                                border = BorderStroke(
                                    1.dp,
                                    if (isActive) CMRPrimary.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    CMRIconBadge(
                                        icon = Icons.Default.ChatBubbleOutline,
                                        tint = if (isActive) CMRPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        size = 38.dp,
                                        iconSize = 18.dp,
                                        cornerRadius = 12.dp
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = session.title,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "$dateLabel · ${session.messages.size} ${tr("pesan", "msgs")}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.deleteAgentSession(session.id) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = tr("Hapus sesi", "Delete session"),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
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

@Composable
private fun UserMessageBubble(text: String, imageUri: String? = null) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        Surface(
            shape = RoundedCornerShape(topStart = 22.dp, topEnd = 6.dp, bottomStart = 22.dp, bottomEnd = 22.dp),
            color = Color.Transparent,
            shadowElevation = 4.dp,
            modifier = Modifier.widthIn(max = 285.dp)
        ) {
            Column(
                modifier = Modifier
                    .background(Brush.linearGradient(listOf(CMRPrimary, CMRPrimaryPurple)))
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (!imageUri.isNullOrBlank()) {
                    AsyncImage(
                        model = imageUri,
                        contentDescription = tr("Gambar terlampir", "Attached image"),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 175.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                }
                Text(
                    text = text,
                    color = Color.White,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }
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
        // Real Capi Mascot Avatar (replaces old default purple sparkle circle!)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = CMRPrimary.copy(alpha = 0.12f),
            border = BorderStroke(1.dp, CMRPrimary.copy(alpha = 0.25f)),
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                CapybaraMascot(
                    mood = CapybaraMood.PEEK_HI,
                    size = 33.dp,
                    animated = false
                )
            }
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
                    // Clean Capi AI Label (NO raw model name pill!)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Capi AI",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.2).sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        if (message.isOfflineFallback) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = tr("Mode Offline", "Offline Mode"),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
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
