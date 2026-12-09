package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import androidx.core.net.toUri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.auth.AuthManager
import com.example.data.CMRDefaults
import com.example.data.ClassInviteLinkHelper
import com.example.model.*
import com.example.ui.i18n.CMRLang
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.ui.theme.*
import com.example.util.QuickCaptureParser
import com.example.util.QuickCaptureType
import com.example.viewmodel.CMRViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CMRSheetContainer(
    sheetType: SheetType?,
    viewModel: CMRViewModel,
    state: CMRState
) {
    if (sheetType == null) return

    if (sheetType == SheetType.Note) {
        FullScreenNoteEditor(viewModel, state)
        return
    }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = { viewModel.closeSheet() },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.background,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 12.dp)
                    .width(46.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
            )
        }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 8.dp)
                .navigationBarsPadding()
                .imePadding()
        ) {
            when (sheetType) {
                SheetType.Quick -> QuickActionSheet(viewModel)
                SheetType.Note -> FullScreenNoteEditor(viewModel, state)
                SheetType.Task -> TaskEditorSheet(viewModel, state)
                SheetType.Event -> EventEditorSheet(viewModel, state)
                SheetType.Player -> FullPlayerSheet(viewModel, state)
                SheetType.SleepSchedule -> SleepScheduleSheet(viewModel, state)
                SheetType.SleepQuality -> SleepQualitySheet(viewModel)
                SheetType.FocusSchedule -> FocusScheduleSheet(viewModel, state)
                SheetType.StudySummary -> StudySummarySheet(viewModel, state)
                SheetType.Notifications -> NotificationsSheet(viewModel, state)
                SheetType.ClassSheet -> ClassSheet(viewModel, state)
                SheetType.AddClassAssignmentSheet -> AddClassAssignmentSheet(viewModel, state)
                SheetType.AddClassScheduleSheet -> AddClassScheduleSheet(viewModel, state)
            }
        }
    }
}

@Composable
fun QuickActionSheet(viewModel: CMRViewModel) {
    var quickInput by remember { mutableStateOf("") }
    var manualTypeOverride by remember { mutableStateOf<QuickCaptureType?>(null) }
    val parsed = remember(quickInput, manualTypeOverride) {
        QuickCaptureParser.parse(quickInput, overrideType = manualTypeOverride)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = tr("Tangkap Cepat", "Quick Capture"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                text = tr(
                    "Ketik 1 baris (mis. \"Presentasi IMK besok 10:00\") atau pilih formulir lengkap.",
                    "Type 1 line (e.g. \"HCI Presentation tomorrow 10:00\") or pick a full form."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Smart 1-Line Quick Capture
        CMRBentoCard(
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = quickInput,
                    onValueChange = { quickInput = it },
                    placeholder = {
                        Text(
                            text = "Contoh: Kumpulkan tugas IMK besok jam 20 penting",
                            fontSize = 12.sp
                        )
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedBorderColor = CMRPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_capture_input")
                )

                AnimatedVisibility(
                    visible = parsed != null,
                    enter = expandVertically(animationSpec = tween(220)) + fadeIn(tween(180)),
                    exit = shrinkVertically(animationSpec = tween(180)) + fadeOut(tween(140))
                ) {
                    val activeParsed = parsed ?: return@AnimatedVisibility
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Live parsed preview chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = true,
                                onClick = {
                                    manualTypeOverride = if (activeParsed.type == QuickCaptureType.EVENT) {
                                        QuickCaptureType.TASK
                                    } else {
                                        QuickCaptureType.EVENT
                                    }
                                },
                                label = { Text(activeParsed.type.label, fontSize = 11.sp, fontWeight = FontWeight.Bold) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (activeParsed.type == QuickCaptureType.EVENT) Icons.Outlined.CalendarMonth else Icons.Outlined.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            )
                            AssistChip(
                                onClick = {},
                                label = {
                                    Text(
                                        text = CMRDefaults.formatIndonesianDate(activeParsed.dateKey, "EEE, d MMM"),
                                        fontSize = 11.sp
                                    )
                                }
                            )
                            AssistChip(
                                onClick = {},
                                label = {
                                    Text(
                                        text = if (activeParsed.type == QuickCaptureType.EVENT) {
                                            "${activeParsed.startTime}–${activeParsed.endTime}"
                                        } else {
                                            activeParsed.startTime
                                        },
                                        fontSize = 11.sp
                                    )
                                }
                            )
                            if (activeParsed.type == QuickCaptureType.TASK) {
                                AssistChip(
                                    onClick = {},
                                    label = { Text(activeParsed.priority, fontSize = 11.sp) }
                                )
                            }
                        }

                        Button(
                            onClick = { viewModel.saveQuickCapture(activeParsed) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = cmrActivePillContainerColor(),
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("quick_capture_save_button")
                        ) {
                            Icon(Icons.Default.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Simpan ${activeParsed.type.label}: \"${activeParsed.title.take(26)}\"",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Featured Capi AI Choice inside Menu Pilihan (+) - Bright Pastel Card
        val isDarkQuick = MaterialTheme.colorScheme.background == DarkBg
        val quickCapiBrush = if (isDarkQuick) {
            Brush.linearGradient(listOf(Color(0xFF232B54), Color(0xFF31245A)))
        } else {
            Brush.linearGradient(listOf(Color(0xFFEEF1FF), Color(0xFFFFF1E6), Color(0xFFF3ECFF)))
        }
        val quickCapiInk = if (isDarkQuick) Color.White else CMRObsidian
        val quickCapiSubInk = if (isDarkQuick) Color.White.copy(alpha = 0.78f) else CMRObsidian.copy(alpha = 0.66f)
        Surface(
            onClick = {
                viewModel.closeSheet()
                viewModel.navigateToSub(SubRoute.AsistenAI)
            },
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, if (isDarkQuick) Color.White.copy(alpha = 0.14f) else Color.White),
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("quick_action_capi_ai")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(quickCapiBrush)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (isDarkQuick) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.90f)),
                        contentAlignment = Alignment.Center
                    ) {
                        CapybaraMascot(
                            mood = CapybaraMood.PEEK_HI,
                            size = 44.dp
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = tr("Tanya Capi AI", "Ask Capi AI"),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = quickCapiInk
                            )
                            Surface(
                                shape = CircleShape,
                                color = CMRPrimary.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "AI",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = CMRPrimary,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp)
                                )
                            }
                        }
                        Text(
                            text = tr(
                                "Susun jadwal kuliah & tugas otomatis anti bentrok",
                                "Auto-plan study blocks & tasks with zero conflicts"
                            ),
                            fontSize = 11.5.sp,
                            color = quickCapiSubInk,
                            lineHeight = 15.sp
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = if (isDarkQuick) Color.White else CMRPrimary
                    )
                }
            }
        }

        Text(
            text = tr("ATAU BUKA FORMULIR LENGKAP", "OR OPEN FULL FORM"),
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            letterSpacing = 1.sp
        )

        val rows = listOf(
            listOf(
                Triple("Acara", tr("Acara", "Event"), Icons.Outlined.CalendarMonth to SheetType.Event),
                Triple("Tugas", tr("Tugas", "Task"), Icons.Outlined.CheckCircle to SheetType.Task)
            ),
            listOf(
                Triple("Catatan", tr("Catatan", "Note"), Icons.Outlined.EditNote to SheetType.Note),
                Triple("Sesi belajar", tr("Sesi belajar", "Study Session"), Icons.AutoMirrored.Outlined.MenuBook to SheetType.FocusSchedule)
            )
        )

        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowItems.forEach { (tagKey, displayLabel, iconAndTarget) ->
                    val (icon, target) = iconAndTarget
                    CMRBentoCard(
                        onClick = { viewModel.openSheet(target) },
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_action_${tagKey.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(CMRPrimary.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(icon, contentDescription = null, tint = CMRPrimary, modifier = Modifier.size(20.dp))
                            }
                            Text(
                                text = displayLabel,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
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

@Composable
fun FullScreenNoteEditor(viewModel: CMRViewModel, state: CMRState) {
    BackHandler { viewModel.closeSheet() }

    val editingId = viewModel.editingId.collectAsState().value
    val note = remember(editingId, state.notes) { state.notes.find { it.id == editingId } }
    val currentDest by viewModel.currentDestination.collectAsState()
    val activeCourseId by viewModel.selectedCourseId.collectAsState()
    val openedFromClass = note == null &&
        currentDest == ScreenDestination.Tab(MainTab.Kelas) &&
        activeCourseId != null
    val context = LocalContext.current

    var title by remember(editingId) { mutableStateOf(note?.title ?: "") }
    var body by remember(editingId) { mutableStateOf(note?.body ?: "") }
    var label by remember(editingId) { mutableStateOf(note?.label ?: if (openedFromClass) "Kelas" else "Pribadi") }
    var color by remember(editingId) { mutableStateOf(note?.color ?: "lavender") }
    var pinned by remember(editingId) { mutableStateOf(note?.pinned ?: false) }
    var courseId by remember(editingId) { mutableStateOf(note?.courseId ?: if (openedFromClass) activeCourseId else null) }
    var noteDate by remember(editingId) {
        mutableStateOf(
            note?.updatedAt?.takeIf { Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(it) }
                ?: note?.createdAt?.takeIf { Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(it) }
                ?: CMRDefaults.toDateKey()
        )
    }
    var noteTime by remember(editingId) { mutableStateOf(note?.noteTime) }
    var reminderEnabled by remember(editingId) { mutableStateOf(note?.reminderEnabled ?: false) }

    var images by remember(editingId) { mutableStateOf(note?.images ?: emptyList()) }
    var videos by remember(editingId) { mutableStateOf(note?.videos ?: emptyList()) }
    var audios by remember(editingId) { mutableStateOf(note?.audios ?: emptyList()) }
    var links by remember(editingId) { mutableStateOf(note?.links ?: emptyList()) }

    val scope = rememberCoroutineScope()
    var showAddLinkDialog by remember { mutableStateOf(false) }
    var showMultimediaMenu by remember { mutableStateOf(false) }
    var showCourseMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showNoteDatePicker by remember { mutableStateOf(false) }
    var showNoteTimePicker by remember { mutableStateOf(false) }
    var newLinkInput by remember { mutableStateOf("") }
    var selectedPhotoPreview by remember { mutableStateOf<String?>(null) }
    var selectedVideoPreview by remember { mutableStateOf<String?>(null) }
    var playingAudioUri by remember(editingId) { mutableStateOf<String?>(null) }
    var isAudioPaused by remember(editingId) { mutableStateOf(false) }

    val noteNotifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            viewModel.showToast("Izin notifikasi ditolak; pengingat catatan hanya tampil di dalam aplikasi")
        }
    }

        val mediaPlayer = remember { MediaPlayer() }
        DisposableEffect(Unit) {
            onDispose {
                try {
                    if (mediaPlayer.isPlaying) mediaPlayer.stop()
                    mediaPlayer.release()
                } catch (_: Exception) {}
            }
        }

        val photoPickerLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            uri?.let { pickedUri ->
                scope.launch {
                    val persisted = persistPickedMedia(context, pickedUri, "note_img")
                    images = images + persisted
                }
            }
        }

        val videoPickerLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.PickVisualMedia()
        ) { uri ->
            uri?.let { pickedUri ->
                scope.launch {
                    val persisted = persistPickedMedia(context, pickedUri, "note_vid")
                    videos = videos + persisted
                }
            }
        }

        val audioPickerLauncher = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri ->
            uri?.let { pickedUri ->
                scope.launch {
                    val persisted = persistPickedMedia(context, pickedUri, "note_aud")
                    audios = audios + persisted
                }
            }
        }

        // Full Screen Image Preview Dialog
        selectedPhotoPreview?.let { photoUri ->
            FullScreenPhotoPreviewDialog(
                imageUri = photoUri,
                title = title.ifBlank { "Pratinjau Foto Catatan" },
                onDismiss = { selectedPhotoPreview = null },
                onError = { viewModel.showToast(it) }
            )
        }

        // Full Screen Video Preview Dialog
        selectedVideoPreview?.let { videoUri ->
            FullScreenVideoPreviewDialog(
                videoUri = videoUri,
                onDismiss = { selectedVideoPreview = null },
                onError = { viewModel.showToast(it) }
            )
        }

        // Delete Note Confirmation Dialog
        if (showDeleteConfirm && note != null) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirm = false },
                title = { Text("Hapus Catatan?") },
                text = {
                    Text("Catatan \"${note.title.ifBlank { "Tanpa judul" }}\" akan dihapus.")
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showDeleteConfirm = false
                            viewModel.deleteNote(note.id)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CMRDanger)
                    ) {
                        Text("Hapus", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirm = false }) {
                        Text("Batal")
                    }
                }
            )
        }

        // Add Link Dialog
        if (showAddLinkDialog) {
            AlertDialog(
                onDismissRequest = { showAddLinkDialog = false },
                title = { Text("Tambah Tautan / Link Web") },
                text = {
                    OutlinedTextField(
                        value = newLinkInput,
                        onValueChange = { newLinkInput = it },
                        label = { Text("URL Link (https://...)") },
                        placeholder = { Text("https://contoh.com") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val trimmed = newLinkInput.trim()
                            if (trimmed.isNotBlank()) {
                                val formatted = if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
                                    "https://$trimmed"
                                } else trimmed
                                links = links + formatted
                                newLinkInput = ""
                                showAddLinkDialog = false
                            }
                        }
                    ) {
                        Text("Tambah")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAddLinkDialog = false }) {
                        Text("Batal")
                    }
                }
            )
        }

        if (showNoteDatePicker) {
            CMRDatePickerDialog(
                initialDateKey = noteDate,
                title = "Pilih Tanggal Catatan",
                onDismiss = { showNoteDatePicker = false },
                onConfirm = { picked ->
                    noteDate = picked
                    showNoteDatePicker = false
                }
            )
        }

        if (showNoteTimePicker) {
            CMRTimePickerDialog(
                initialTime = noteTime ?: "09:00",
                title = "Pilih Waktu Catatan",
                onDismiss = { showNoteTimePicker = false },
                onConfirm = { picked ->
                    noteTime = picked
                    if (!reminderEnabled) reminderEnabled = true
                    showNoteTimePicker = false
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
                        if (!granted) {
                            noteNotifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                }
            )
        }

        Surface(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {},
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
            ) {
                // TOP BAR (Navigation, Title indicator, Pin, Save, Multimedia Dropdown)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { viewModel.closeSheet() }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Tutup")
                        }
                        Text(
                            text = if (note != null) "Ubah Catatan" else "Catatan Baru",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        // Pin Button
                        IconButton(
                            onClick = { pinned = !pinned },
                            modifier = Modifier
                                .background(if (pinned) MaterialTheme.colorScheme.primary.copy(alpha = 0.15f) else Color.Transparent, CircleShape)
                        ) {
                            Icon(
                                Icons.Default.PushPin,
                                contentDescription = "Sematkan",
                                tint = if (pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        // Save Button
                        Button(
                            onClick = {
                                if (title.isBlank() && body.isBlank()) {
                                    viewModel.showToast("Catatan kosong tidak disimpan")
                                } else {
                                    viewModel.saveNote(
                                        title = title.trim(),
                                        body = body.trim(),
                                        label = label,
                                        color = color,
                                        pinned = pinned,
                                        courseId = courseId,
                                        images = images,
                                        videos = videos,
                                        audios = audios,
                                        links = links,
                                        noteDate = noteDate,
                                        noteTime = noteTime,
                                        reminderEnabled = reminderEnabled
                                    )
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CMRPrimary),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("save_note_button")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Simpan", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        // Multimedia Dropdown Menu (Kanan Atas)
                        val mediaCount = images.size + videos.size + audios.size + links.size
                        Box {
                            FilledTonalButton(
                                onClick = { showMultimediaMenu = true },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                modifier = Modifier
                                    .defaultMinSize(minWidth = 48.dp, minHeight = 40.dp)
                                    .testTag("multimedia_dropdown_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PermMedia,
                                    contentDescription = "Menu Multimedia",
                                    tint = CMRPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                                if (mediaCount > 0) {
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "$mediaCount",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = CMRPrimary
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = null,
                                    tint = CMRPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }

                            DropdownMenu(
                                expanded = showMultimediaMenu,
                                onDismissRequest = { showMultimediaMenu = false },
                                modifier = Modifier.testTag("multimedia_dropdown_menu")
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Foto") },
                                    leadingIcon = {
                                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = CMRPrimary)
                                    },
                                    onClick = {
                                        showMultimediaMenu = false
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    modifier = Modifier.testTag("multimedia_menu_photo")
                                )
                                DropdownMenuItem(
                                    text = { Text("Video") },
                                    leadingIcon = {
                                        Icon(Icons.Default.VideoLibrary, contentDescription = null, tint = CMRPrimary)
                                    },
                                    onClick = {
                                        showMultimediaMenu = false
                                        videoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                        )
                                    },
                                    modifier = Modifier.testTag("multimedia_menu_video")
                                )
                                DropdownMenuItem(
                                    text = { Text("Audio") },
                                    leadingIcon = {
                                        Icon(Icons.Default.AudioFile, contentDescription = null, tint = CMRSuccess)
                                    },
                                    onClick = {
                                        showMultimediaMenu = false
                                        audioPickerLauncher.launch(arrayOf("audio/*"))
                                    },
                                    modifier = Modifier.testTag("multimedia_menu_audio")
                                )
                                DropdownMenuItem(
                                    text = { Text("Link") },
                                    leadingIcon = {
                                        Icon(Icons.Default.Link, contentDescription = null, tint = CMRSky)
                                    },
                                    onClick = {
                                        showMultimediaMenu = false
                                        showAddLinkDialog = true
                                    },
                                    modifier = Modifier.testTag("multimedia_menu_link")
                                )
                            }
                        }
                    }
                }

                // METADATA CHIPS BAR (Labels, Color dots, Course)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Pribadi", "Kelas", "Belajar", "Ide").forEach { item ->
                        FilterChip(
                            selected = label == item,
                            onClick = { label = item },
                            label = { Text(item, fontSize = 11.sp) },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.height(30.dp)
                        )
                    }

                    // Color dots
                    listOf("lavender", "mint", "peach", "sky", "sand").forEach { col ->
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(noteBrush(col))
                                .clickable { color = col }
                                .border(
                                    width = if (color == col) 2.5.dp else 1.dp,
                                    color = if (color == col) MaterialTheme.colorScheme.onBackground else Color.Transparent,
                                    shape = CircleShape
                                )
                        )
                    }

                    if (state.courses.isNotEmpty()) {
                        Box {
                            FilterChip(
                                selected = courseId != null,
                                onClick = { showCourseMenu = true },
                                label = {
                                    Text(
                                        state.courses.find { it.id == courseId }?.name ?: "Tautkan Kelas",
                                        fontSize = 11.sp
                                    )
                                },
                                trailingIcon = {
                                    Icon(
                                        Icons.Default.ArrowDropDown,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.height(30.dp)
                            )
                            DropdownMenu(
                                expanded = showCourseMenu,
                                onDismissRequest = { showCourseMenu = false }
                            ) {
                                DropdownMenuItem(
                                    text = { Text("Tanpa Kelas (Pribadi)") },
                                    onClick = {
                                        courseId = null
                                        showCourseMenu = false
                                    }
                                )
                                state.courses.forEach { courseItem ->
                                    DropdownMenuItem(
                                        text = { Text("${courseItem.name} (${courseItem.code})") },
                                        onClick = {
                                            courseId = courseItem.id
                                            label = "Kelas"
                                            showCourseMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                // DATE & TIME PICKER CHIPS FOR NOTE
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = true,
                        onClick = { showNoteDatePicker = true },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = "Pilih Tanggal Catatan",
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = {
                            Text(
                                text = CMRDefaults.formatIndonesianDate(noteDate, "EEE, d MMM yyyy"),
                                fontSize = 11.sp
                            )
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .height(32.dp)
                            .testTag("note_date_picker_chip")
                    )

                    FilterChip(
                        selected = noteTime != null,
                        onClick = { showNoteTimePicker = true },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = "Pilih Waktu Catatan",
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = {
                            Text(
                                text = noteTime ?: "Atur Waktu",
                                fontSize = 11.sp
                            )
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .height(32.dp)
                            .testTag("note_time_picker_chip")
                    )

                    if (noteTime != null) {
                        FilterChip(
                            selected = reminderEnabled,
                            onClick = {
                                val next = !reminderEnabled
                                reminderEnabled = next
                                if (next && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (!granted) {
                                        noteNotifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (reminderEnabled) Icons.Default.NotificationsActive else Icons.Outlined.NotificationsOff,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = if (reminderEnabled) "Ingatkan" else "Tanpa Alarm",
                                    fontSize = 11.sp
                                )
                            },
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .height(32.dp)
                                .testTag("note_reminder_toggle_chip")
                        )

                        IconButton(
                            onClick = {
                                noteTime = null
                                reminderEnabled = false
                            },
                            modifier = Modifier
                                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                                .testTag("note_clear_time_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Hapus Waktu Catatan",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), modifier = Modifier.padding(top = 4.dp))

                // 1. JUDUL DI ATAS (Title at top)
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    placeholder = {
                        Text(
                            "Judul Catatan...",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .testTag("note_input_title"),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color.Transparent,
                        unfocusedContainerColor = Color.Transparent
                    )
                )

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                // 2. SISANYA UNTUK MENGISI TEKS CATATAN (Middle, taking full remaining vertical space)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                ) {
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        placeholder = {
                            Text(
                                "Tuliskan isi catatan, pemikiran, rangkuman ide seluas-luasnya di sini...",
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                lineHeight = 22.sp
                            )
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("note_input_body"),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, lineHeight = 22.sp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent
                        )
                    )
                }

                // 3. DIBAWAH UNTUK PRATINJAU & BUKA LAMPIRAN MULTIMEDIA
                val totalAttachments = images.size + videos.size + audios.size + links.size
                if (totalAttachments > 0 || note != null) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Attached Media Previews, Openers & Clear/Delete Controls
                            if (totalAttachments > 0) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Lampiran Multimedia ($totalAttachments)",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    TextButton(
                                        onClick = {
                                            try {
                                                if (mediaPlayer.isPlaying) mediaPlayer.stop()
                                            } catch (_: Exception) {}
                                            playingAudioUri = null
                                            images = emptyList()
                                            videos = emptyList()
                                            audios = emptyList()
                                            links = emptyList()
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier
                                            .height(32.dp)
                                            .testTag("clear_all_note_media_button")
                                    ) {
                                        Icon(
                                            Icons.Default.DeleteSweep,
                                            contentDescription = null,
                                            tint = CMRDanger,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("Hapus Semua", fontSize = 11.sp, color = CMRDanger, fontWeight = FontWeight.Bold)
                                    }
                                }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                // PHOTOS (Click to view full screen, prominent delete button)
                                images.forEachIndexed { index, uriStr ->
                                    Box(
                                        modifier = Modifier
                                            .size(84.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(10.dp))
                                            .clickable { selectedPhotoPreview = uriStr }
                                            .testTag("note_media_photo_$index")
                                    ) {
                                        AsyncImage(
                                            model = uriStr,
                                            contentDescription = "Foto $index",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )
                                        IconButton(
                                            onClick = { images = images.filterIndexed { i, _ -> i != index } },
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                                .size(28.dp)
                                                .background(CMRDanger.copy(alpha = 0.9f), CircleShape)
                                                .testTag("delete_note_photo_$index")
                                        ) {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = "Hapus Foto",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }

                                // VIDEOS (Click to preview full-screen in-app or open externally)
                                videos.forEachIndexed { index, vidUri ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .clickable { selectedVideoPreview = vidUri }
                                            .testTag("note_media_video_$index")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Default.PlayCircle, contentDescription = null, tint = CMRPrimary, modifier = Modifier.size(20.dp))
                                            Text("Video #${index + 1}", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                            IconButton(
                                                onClick = { videos = videos.filterIndexed { i, _ -> i != index } },
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .testTag("delete_note_video_$index")
                                            ) {
                                                Icon(
                                                    Icons.Default.Close,
                                                    contentDescription = "Hapus Video",
                                                    tint = CMRDanger,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                // AUDIOS (Click to play in-app or via intent)
                                audios.forEachIndexed { index, audUri ->
                                    val isCurrentAudio = playingAudioUri == audUri
                                    val isActivelyPlaying = isCurrentAudio && !isAudioPaused
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isCurrentAudio) CMRMint.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .clickable {
                                                if (isCurrentAudio) {
                                                    try {
                                                        if (mediaPlayer.isPlaying) {
                                                            mediaPlayer.pause()
                                                            isAudioPaused = true
                                                        } else {
                                                            mediaPlayer.start()
                                                            isAudioPaused = false
                                                        }
                                                    } catch (_: Exception) {
                                                        playingAudioUri = null
                                                        isAudioPaused = false
                                                    }
                                                } else {
                                                    try {
                                                        if (state.music.isPlaying) {
                                                            viewModel.togglePlayPause()
                                                        }
                                                        mediaPlayer.reset()
                                                        mediaPlayer.setAudioAttributes(
                                                            android.media.AudioAttributes.Builder()
                                                                .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                                                                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                                                                .build()
                                                        )
                                                        mediaPlayer.setDataSource(context, audUri.toUri())
                                                        playingAudioUri = audUri
                                                        isAudioPaused = false
                                                        mediaPlayer.setOnPreparedListener { mp ->
                                                            if (playingAudioUri == audUri) {
                                                                mp.start()
                                                            }
                                                        }
                                                        mediaPlayer.setOnCompletionListener {
                                                            playingAudioUri = null
                                                            isAudioPaused = false
                                                        }
                                                        mediaPlayer.setOnErrorListener { _, _, _ ->
                                                            playingAudioUri = null
                                                            isAudioPaused = false
                                                            openMediaExternally(context, audUri, "audio/*") {
                                                                viewModel.showToast(it)
                                                            }
                                                            true
                                                        }
                                                        mediaPlayer.prepareAsync()
                                                    } catch (_: Exception) {
                                                        playingAudioUri = null
                                                        isAudioPaused = false
                                                        openMediaExternally(context, audUri, "audio/*") {
                                                            viewModel.showToast(it)
                                                        }
                                                    }
                                                }
                                            }
                                            .testTag("note_media_audio_$index")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                if (isActivelyPlaying) Icons.Default.PauseCircle else Icons.Default.PlayCircle,
                                                contentDescription = null,
                                                tint = if (isActivelyPlaying) CMRMint else CMRSuccess,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text("Audio #${index + 1}", fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                            IconButton(
                                                onClick = {
                                                    if (playingAudioUri == audUri) {
                                                        try {
                                                            if (mediaPlayer.isPlaying) mediaPlayer.stop()
                                                        } catch (_: Exception) {}
                                                        playingAudioUri = null
                                                        isAudioPaused = false
                                                    }
                                                    audios = audios.filterIndexed { i, _ -> i != index }
                                                },
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .testTag("delete_note_audio_$index")
                                            ) {
                                                Icon(
                                                    Icons.Default.Close,
                                                    contentDescription = "Hapus Audio",
                                                    tint = MaterialTheme.colorScheme.error,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                // LINKS (Click to open in browser)
                                links.forEachIndexed { index, linkUrl ->
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .clickable {
                                                openExternalUrl(context, linkUrl) { viewModel.showToast(it) }
                                            }
                                            .testTag("note_media_link_$index")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(start = 10.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Default.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                            Text(
                                                text = linkUrl.removePrefix("https://").removePrefix("http://"),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                            IconButton(
                                                onClick = { links = links.filterIndexed { i, _ -> i != index } },
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .testTag("delete_note_link_$index")
                                            ) {
                                                Icon(
                                                    Icons.Default.Close,
                                                    contentDescription = "Hapus Link",
                                                    tint = CMRDanger,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Extra actions if editing
                        if (note != null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TextButton(
                                    onClick = { viewModel.convertNoteToTask(note) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Jadikan Tugas", fontSize = 12.sp)
                                }
                                TextButton(
                                    onClick = { showDeleteConfirm = true },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("bottom_delete_note_button")
                                ) {
                                    Text("Hapus Catatan", fontSize = 12.sp, color = CMRDanger)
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
fun TaskEditorSheet(viewModel: CMRViewModel, state: CMRState) {
    TaskEditorContent(viewModel = viewModel, state = state, isClassMode = false)
}

@Composable
private fun TaskEditorContent(
    viewModel: CMRViewModel,
    state: CMRState,
    isClassMode: Boolean
) {
    val editingId = viewModel.editingId.collectAsState().value
    val selectedCourseId = viewModel.selectedCourseId.collectAsState().value
    val task = remember(editingId, isClassMode) {
        if (!isClassMode) state.tasks.find { it.id == editingId } else null
    }
    val classAssignment = remember(editingId, isClassMode) {
        if (isClassMode) state.classAssignments.find { it.id == editingId } else null
    }
    val targetCourseId = classAssignment?.courseId ?: selectedCourseId
    val course = remember(targetCourseId, state.courses) {
        state.courses.find { it.id == targetCourseId }
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember(editingId, isClassMode) { mutableStateOf(task?.title ?: classAssignment?.title ?: "") }
    var description by remember(editingId, isClassMode) { mutableStateOf(task?.description ?: classAssignment?.description ?: "") }
    var date by remember(editingId, isClassMode) { mutableStateOf(task?.date ?: classAssignment?.dueDate ?: CMRDefaults.toDateKey()) }
    var time by remember(editingId, isClassMode) {
        mutableStateOf(
            task?.time ?: classAssignment?.dueTime ?: if (isClassMode) "23:59" else "17:00"
        )
    }
    var priority by remember(editingId, isClassMode) { mutableStateOf(task?.priority ?: classAssignment?.priority ?: "Sedang") }
    var label by remember(editingId, isClassMode) {
        mutableStateOf(
            task?.label ?: classAssignment?.label ?: if (isClassMode) "Kelas" else "Pribadi"
        )
    }
    var imageUri by remember(editingId, isClassMode) { mutableStateOf(task?.imageUri ?: classAssignment?.imageUri) }
    var reminderMinutesBefore by remember(editingId, isClassMode) {
        mutableStateOf<Int?>(
            when {
                task != null -> task.reminderMinutesBefore
                classAssignment != null -> classAssignment.reminderMinutesBefore
                else -> 0
            }
        )
    }
    var showPhotoPreview by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }
    var estimatedMinutes by remember(editingId, isClassMode) { mutableStateOf(task?.estimatedMinutes ?: 25) }
    var submissionUrl by remember(editingId, isClassMode) { mutableStateOf(task?.submissionUrl ?: "") }
    var repeatRule by remember(editingId, isClassMode) { mutableStateOf(task?.repeatRule ?: "NONE") }
    var subtasks by remember(editingId, isClassMode) { mutableStateOf(task?.subtasks ?: emptyList()) }
    var newSubtaskDraft by remember { mutableStateOf("") }
    var showAdvancedOptions by remember(editingId, isClassMode) {
        mutableStateOf(
            (task?.description?.isNotBlank() == true) ||
                (classAssignment?.description?.isNotBlank() == true) ||
                (task?.submissionUrl?.isNotBlank() == true) ||
                (task?.imageUri != null) ||
                (classAssignment?.imageUri != null)
        )
    }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            viewModel.showToast("Izin notifikasi ditolak; pengingat hanya muncul di dalam aplikasi")
        }
    }

    val taskPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { pickedUri ->
            scope.launch {
                imageUri = persistPickedMedia(context, pickedUri, if (isClassMode) "class_task_img" else "task_img")
            }
        }
    }

    if (showPhotoPreview) {
        imageUri?.let { previewUri ->
            FullScreenPhotoPreviewDialog(
                imageUri = previewUri,
                title = title.ifBlank { if (isClassMode) "Foto Tugas Kelas" else "Foto Tugas" },
                onDismiss = { showPhotoPreview = false },
                onError = { viewModel.showToast(it) }
            )
        }
    }

    if (showDeleteConfirm && classAssignment != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Hapus Tugas Kelas?") },
            text = { Text("Tugas \"${classAssignment.title}\" akan dihapus dari kelas.") },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        viewModel.deleteClassAssignment(classAssignment.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CMRDanger)
                ) {
                    Text("Hapus", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Batal") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = when {
                    isClassMode && classAssignment != null -> tr("Ubah Tugas Kelas", "Edit Class Assignment")
                    isClassMode -> tr("Bagikan Tugas Kelas", "Share Class Assignment")
                    task != null -> tr("Ubah Tugas", "Edit Task")
                    else -> tr("Tambah Tugas", "Add New Task")
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold
            )
            if (isClassMode && course != null) {
                Text(
                    text = "Dibagikan ke kelas ${course.name} (${course.code})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // ─── 1. Judul Tugas (Fokus Utama) ───
        OutlinedTextField(
            value = title,
            onValueChange = { title = it; errorMessage = "" },
            label = { Text(tr("Judul Tugas *", "Task Title *")) },
            placeholder = { Text(tr("Contoh: Laporan Praktikum Bab 3", "e.g. Lab Report Chapter 3")) },
            isError = errorMessage.isNotBlank(),
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                focusedBorderColor = CMRPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("task_input_title"),
            shape = RoundedCornerShape(18.dp)
        )

        // ─── 2. Quick Deadline Chips + Tanggal & Jam ───
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val todayKey = remember { CMRDefaults.toDateKey() }
            val tomorrowKey = remember {
                val cal = java.util.Calendar.getInstance()
                cal.add(java.util.Calendar.DAY_OF_YEAR, 1)
                java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(cal.time)
            }
            val threeDaysKey = remember {
                val cal = java.util.Calendar.getInstance()
                cal.add(java.util.Calendar.DAY_OF_YEAR, 3)
                java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(cal.time)
            }
            val activePill = cmrActivePillContainerColor()
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                listOf(
                    tr("Hari ini", "Today") to todayKey,
                    tr("Besok", "Tomorrow") to tomorrowKey,
                    tr("+3 Hari", "+3 Days") to threeDaysKey
                ).forEach { (chipLabel, targetDate) ->
                    val active = date == targetDate
                    Surface(
                        onClick = { date = targetDate },
                        shape = CircleShape,
                        color = if (active) activePill else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    ) {
                        Text(
                            text = chipLabel,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DatePickerField(
                    label = tr("Tanggal", "Date"),
                    dateKey = date,
                    onDateSelected = { date = it },
                    modifier = Modifier
                        .weight(1.15f)
                        .testTag("task_date_picker_field")
                )
                TimePickerField(
                    label = tr("Jam", "Time"),
                    time = time,
                    onTimeSelected = { time = it },
                    modifier = Modifier
                        .weight(0.85f)
                        .testTag("task_time_picker_field")
                )
            }
        }

        // ─── 3. Visual 3-Card Priority Selector ───
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(tr("Tingkat Kepentingan", "Priority Level"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            val lang = LocalAppLanguage.current
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    Triple("Rendah", tr("Santai", "Calm"), Icons.Default.LowPriority),
                    Triple("Sedang", tr("Terjadwal", "Steady"), Icons.Default.Flag),
                    Triple("Tinggi", tr("Mendesak", "Urgent"), Icons.Default.PriorityHigh)
                ).forEach { (item, sub, prioIcon) ->
                    val isSelected = priority == item
                    val (prioBg, prioFg) = cmrPriorityColors(item)
                    Surface(
                        onClick = { priority = item },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) prioBg else MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            width = if (isSelected) 1.6.dp else 1.dp,
                            color = if (isSelected) prioFg else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = prioIcon,
                                contentDescription = null,
                                tint = if (isSelected) prioFg else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = CMRLang.priorityLabel(item, lang),
                                fontSize = 12.5.sp,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
                                color = if (isSelected) prioFg else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = sub,
                                fontSize = 9.5.sp,
                                color = if (isSelected) prioFg.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // ─── 4. Estimasi Durasi Fokus (Auto-Pomodoro) & Sub-tugas (Mode Pribadi) ───
        if (!isClassMode) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(tr("Estimasi Fokus (Pomodoro)", "Focus Estimate (Pomodoro)"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                val activePill = cmrActivePillContainerColor()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(15, 25, 50, 90).forEach { mins ->
                        val active = estimatedMinutes == mins
                        Surface(
                            onClick = { estimatedMinutes = mins },
                            shape = CircleShape,
                            color = if (active) activePill else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (mins >= 60) "${mins / 60}j ${mins % 60}m".replace(" 0m", "") else "${mins}m",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }
            }

            // Mini Subtasks Builder
            CMRBentoCard(
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${tr("Langkah Kecil (Sub-tugas)", "Mini Subtasks")} (${subtasks.size})",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    subtasks.forEach { st ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    subtasks = subtasks.map { if (it.id == st.id) it.copy(done = !it.done) else it }
                                },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(
                                    imageVector = if (st.done) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                                    contentDescription = null,
                                    tint = if (st.done) CMRMint else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Text(
                                text = st.title,
                                fontSize = 12.5.sp,
                                modifier = Modifier.weight(1f),
                                color = if (st.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                            )
                            IconButton(
                                onClick = { subtasks = subtasks.filterNot { it.id == st.id } },
                                modifier = Modifier.size(26.dp)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newSubtaskDraft,
                            onValueChange = { newSubtaskDraft = it.take(80) },
                            placeholder = { Text(tr("Tambah langkah kecil...", "Add a step..."), fontSize = 12.sp) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        )
                        FilledTonalIconButton(
                            onClick = {
                                val clean = newSubtaskDraft.trim()
                                if (clean.isNotBlank() && subtasks.size < 8) {
                                    subtasks = subtasks + TaskSubtaskItem(
                                        id = "st_${System.currentTimeMillis()}_${subtasks.size}",
                                        title = clean,
                                        done = false
                                    )
                                    newSubtaskDraft = ""
                                }
                            }
                        ) {
                            Icon(Icons.Default.Add, contentDescription = tr("Tambah langkah", "Add step"))
                        }
                    }
                }
            }
        }

        // ─── 5. Detail Tambahan (Progressive Disclosure Toggle) ───
        Surface(
            onClick = { showAdvancedOptions = !showAdvancedOptions },
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Tune, contentDescription = null, tint = CMRPrimary, modifier = Modifier.size(17.dp))
                    Text(
                        text = tr("Detail Tambahan (Deskripsi, Link, Foto, Pengingat)", "More Options (Notes, Link, Photo, Reminder)"),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Icon(
                    imageVector = if (showAdvancedOptions) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = null,
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        if (showAdvancedOptions) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(tr("Deskripsi / Catatan", "Description / Notes")) },
                    minLines = 2,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedBorderColor = CMRPrimary
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                )

                if (!isClassMode) {
                    OutlinedTextField(
                        value = submissionUrl,
                        onValueChange = { submissionUrl = it.take(300) },
                        label = { Text(tr("Link Pengumpulan (GCR / LMS / Drive)", "Submission Link (GCR / LMS / Drive)")) },
                        placeholder = { Text("https://classroom.google.com/...") },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val activePill = cmrActivePillContainerColor()
                        listOf(
                            "NONE" to tr("Sekali", "Once"),
                            "DAILY" to tr("Harian", "Daily"),
                            "WEEKLY" to tr("Mingguan", "Weekly")
                        ).forEach { (ruleKey, ruleLabel) ->
                            val active = repeatRule == ruleKey
                            Surface(
                                onClick = { repeatRule = ruleKey },
                                shape = CircleShape,
                                color = if (active) activePill else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = ruleLabel,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text(tr("Label / Kategori", "Label / Category")) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                        focusedBorderColor = CMRPrimary
                    ),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                )

                // Optional Image Attachment
                if (imageUri != null) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
                            .clickable { showPhotoPreview = true }
                            .testTag("task_image_preview_box")
                    ) {
                        AsyncImage(
                            model = imageUri,
                            contentDescription = "Gambar Tugas",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalButton(
                                onClick = { showPhotoPreview = true },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .height(30.dp)
                                    .testTag("task_view_photo_button")
                            ) {
                                Text("Lihat", fontSize = 11.sp)
                            }
                            IconButton(
                                onClick = { imageUri = null },
                                modifier = Modifier
                                    .size(30.dp)
                                    .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Hapus Gambar", tint = Color.White, modifier = Modifier.size(15.dp))
                            }
                        }
                    }
                } else {
                    OutlinedButton(
                        onClick = {
                            taskPhotoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(7.dp))
                        Text(tr("Lampirkan Foto Soal / Catatan", "Attach Photo"), fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                    }
                }

                ReminderLeadTimeSelector(
                    selectedMinutes = reminderMinutesBefore,
                    onSelect = { minutes ->
                        reminderMinutesBefore = minutes
                        if (minutes != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS
                            ) == PackageManager.PERMISSION_GRANTED
                            if (!granted) {
                                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        }
                    }
                )
            }
        }

        if (errorMessage.isNotBlank()) {
            Text(errorMessage, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
        }

        Button(
            onClick = {
                if (title.isBlank()) {
                    errorMessage = "Judul tugas wajib diisi."
                } else {
                    if (reminderMinutesBefore != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
                        if (!granted) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                    if (isClassMode) {
                        val cId = targetCourseId
                        if (cId != null) {
                            viewModel.saveClassAssignment(
                                courseId = cId,
                                title = title.trim(),
                                description = description.trim(),
                                dueDate = date.trim(),
                                dueTime = time.trim(),
                                priority = priority,
                                label = label.trim(),
                                imageUri = imageUri,
                                reminderMinutesBefore = reminderMinutesBefore
                            )
                        } else {
                            errorMessage = "Pilih kelas terlebih dahulu."
                        }
                    } else {
                        viewModel.saveTask(
                            title = title.trim(),
                            description = description.trim(),
                            date = date,
                            time = time,
                            priority = priority,
                            label = label.trim(),
                            imageUri = imageUri,
                            reminderMinutesBefore = reminderMinutesBefore,
                            subtasks = subtasks,
                            estimatedMinutes = estimatedMinutes,
                            submissionUrl = submissionUrl.trim().ifBlank { null },
                            repeatRule = repeatRule
                        )
                    }
                }
            },
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("save_task_button"),
            colors = ButtonDefaults.buttonColors(
                containerColor = cmrActivePillContainerColor(),
                contentColor = Color.White
            )
        ) {
            Text(
                when {
                    isClassMode && classAssignment != null -> tr("Simpan Perubahan Tugas", "Save Task Changes")
                    isClassMode -> tr("Bagikan Tugas Kelas", "Share Class Task")
                    else -> tr("Simpan Tugas", "Save Task")
                },
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }

        if (!isClassMode && task != null) {
            Button(
                onClick = { viewModel.deleteTask(task.id) },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CMRDanger.copy(alpha = 0.12f), contentColor = CMRDanger)
            ) {
                Text("Hapus Tugas", fontWeight = FontWeight.Bold)
            }
        } else if (isClassMode && classAssignment != null) {
            Button(
                onClick = { showDeleteConfirm = true },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("delete_class_assignment_button"),
                colors = ButtonDefaults.buttonColors(containerColor = CMRDanger.copy(alpha = 0.12f), contentColor = CMRDanger)
            ) {
                Text("Hapus Tugas Kelas", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun EventEditorSheet(viewModel: CMRViewModel, state: CMRState) {
    EventEditorContent(viewModel = viewModel, state = state, isClassMode = false)
}

@Composable
private fun EventEditorContent(
    viewModel: CMRViewModel,
    state: CMRState,
    isClassMode: Boolean
) {
    val editingId = viewModel.editingId.collectAsState().value
    val selectedCourseId = viewModel.selectedCourseId.collectAsState().value
    val draftPrefill = viewModel.eventDraftPrefill.collectAsState().value
    val event = remember(editingId, isClassMode) {
        if (!isClassMode) state.events.find { it.id == editingId } else null
    }
    val classSchedule = remember(editingId, isClassMode) {
        if (isClassMode) state.classSchedules.find { it.id == editingId } else null
    }
    val targetCourseId = classSchedule?.courseId ?: selectedCourseId
    val course = remember(targetCourseId, state.courses) {
        state.courses.find { it.id == targetCourseId }
    }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var title by remember(editingId, isClassMode) { mutableStateOf(event?.title ?: classSchedule?.title ?: "") }
    var date by remember(editingId, isClassMode, draftPrefill) {
        mutableStateOf(
            event?.date ?: classSchedule?.dayOrDate?.takeIf {
                Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(it.trim())
            } ?: draftPrefill?.dateKey?.takeIf { !isClassMode } ?: CMRDefaults.toDateKey()
        )
    }
    var time by remember(editingId, isClassMode, draftPrefill) {
        mutableStateOf(event?.time ?: classSchedule?.startTime ?: draftPrefill?.startTime?.takeIf { !isClassMode } ?: "09:00")
    }
    var end by remember(editingId, isClassMode, draftPrefill) {
        mutableStateOf(event?.end ?: classSchedule?.endTime ?: draftPrefill?.endTime?.takeIf { !isClassMode } ?: "10:00")
    }
    var location by remember(editingId, isClassMode) { mutableStateOf(event?.location ?: classSchedule?.room ?: "") }
    var type by remember(editingId, isClassMode) {
        mutableStateOf(event?.type ?: classSchedule?.type ?: if (isClassMode) "Kelas" else "Pribadi")
    }
    var isOnline by remember(editingId, isClassMode) { mutableStateOf(event?.isOnline ?: classSchedule?.isOnline ?: false) }
    var mapsUrl by remember(editingId, isClassMode) { mutableStateOf(event?.mapsUrl ?: classSchedule?.mapsUrl ?: "") }
    var onlineMeetingUrl by remember(editingId, isClassMode) {
        mutableStateOf(event?.onlineMeetingUrl ?: classSchedule?.onlineMeetingUrl ?: "")
    }
    var imageUri by remember(editingId, isClassMode) { mutableStateOf(event?.imageUri ?: classSchedule?.imageUri) }
    var reminderMinutesBefore by remember(editingId, isClassMode) {
        mutableStateOf<Int?>(
            when {
                event != null -> event.reminderMinutesBefore
                classSchedule != null -> classSchedule.reminderMinutesBefore
                else -> 0
            }
        )
    }
    var repeatUnit by remember(editingId, isClassMode) {
        mutableStateOf(event?.repeatUnit ?: classSchedule?.repeatUnit ?: "NONE")
    }
    var repeatInterval by remember(editingId, isClassMode) {
        mutableStateOf(event?.repeatInterval ?: classSchedule?.repeatInterval ?: 0)
    }
    var isCustomRecurrence by remember(editingId, isClassMode) {
        mutableStateOf((event?.repeatInterval ?: classSchedule?.repeatInterval ?: 0) > 1)
    }
    var customIntervalInput by remember(editingId, isClassMode) {
        val initialVal = event?.repeatInterval ?: classSchedule?.repeatInterval ?: 0
        mutableStateOf((initialVal.takeIf { it > 0 } ?: 2).toString())
    }
    var showEditScopeDialog by remember { mutableStateOf(false) }
    var showDeleteScopeDialog by remember { mutableStateOf(false) }
    var showClassScheduleDeleteConfirm by remember { mutableStateOf(false) }
    var selectedEditScope by remember { mutableStateOf(EventEditScope.SINGLE) }
    var selectedDeleteScope by remember { mutableStateOf(EventEditScope.SINGLE) }
    val isRecurringSeries = remember(event, state.events) {
        event?.recurrenceGroupId != null &&
            state.events.count { it.recurrenceGroupId == event.recurrenceGroupId } > 1
    }

    var showPhotoPreview by remember { mutableStateOf(false) }
    var showMapsPicker by remember { mutableStateOf(false) }
    var showManualMapsEdit by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf("") }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            viewModel.showToast("Izin notifikasi ditolak; pengingat hanya muncul di dalam aplikasi")
        }
    }

    val eventPhotoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        uri?.let { pickedUri ->
            scope.launch {
                imageUri = persistPickedMedia(context, pickedUri, if (isClassMode) "class_sched_img" else "event_img")
            }
        }
    }

    if (showPhotoPreview) {
        imageUri?.let { previewUri ->
            FullScreenPhotoPreviewDialog(
                imageUri = previewUri,
                title = title.ifBlank { if (isClassMode) "Foto Jadwal Kelas" else "Foto Acara" },
                onDismiss = { showPhotoPreview = false },
                onError = { viewModel.showToast(it) }
            )
        }
    }

    if (showMapsPicker) {
        GoogleMapsPickerDialog(
            initialQuery = location,
            initialMapsUrl = mapsUrl,
            onDismiss = { showMapsPicker = false },
            onLocationPicked = { pickedName, pickedUrl ->
                location = pickedName
                mapsUrl = pickedUrl
                showMapsPicker = false
                viewModel.showToast("Lokasi & link Google Maps dipilih")
            },
            onError = { viewModel.showToast(it) }
        )
    }

    if (showClassScheduleDeleteConfirm && classSchedule != null) {
        AlertDialog(
            onDismissRequest = { showClassScheduleDeleteConfirm = false },
            title = { Text("Hapus Jadwal Kelas?") },
            text = { Text("Jadwal \"${classSchedule.title}\" dan agenda kalender terkait akan dihapus.") },
            confirmButton = {
                Button(
                    onClick = {
                        showClassScheduleDeleteConfirm = false
                        viewModel.deleteClassSchedule(classSchedule.id)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CMRDanger)
                ) {
                    Text("Hapus", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClassScheduleDeleteConfirm = false }) { Text("Batal") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = when {
                    isClassMode && classSchedule != null -> tr("Ubah Jadwal Kelas", "Edit Class Schedule")
                    isClassMode -> tr("Bagikan Jadwal Kelas", "Share Class Schedule")
                    event != null -> tr("Ubah Acara", "Edit Event")
                    else -> tr("Tambah Acara", "Add Event")
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold
            )
            if (isClassMode && course != null) {
                Text(
                    text = "Disinkronkan ke kelas ${course.name} (${course.code}) & Kalender",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it; errorMessage = "" },
            label = { Text("Judul Acara *") },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                focusedBorderColor = CMRPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("event_input_title"),
            shape = RoundedCornerShape(18.dp)
        )

        // Online vs Offline Mode Selector
        Text("Format / Lokasi Pelaksanaan", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            FilterChip(
                selected = !isOnline,
                onClick = { isOnline = false; errorMessage = "" },
                leadingIcon = {
                    Icon(Icons.Default.LocationOn, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                label = { Text("Tatap Muka", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.weight(1f)
            )
            FilterChip(
                selected = isOnline,
                onClick = { isOnline = true; errorMessage = "" },
                leadingIcon = {
                    Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(16.dp))
                },
                label = { Text("Daring (Online)", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                modifier = Modifier.weight(1f)
            )
        }

        if (!isOnline) {
            // OFFLINE: Place Search Picker + Location name + auto-linked Maps URL
            Button(
                onClick = { showMapsPicker = true },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = cmrActivePillContainerColor(),
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("pick_location_maps_button")
            ) {
                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Cari & Pilih Lokasi", fontWeight = FontWeight.Bold)
            }

            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text("Nama Lokasi / Alamat Tempat") },
                placeholder = { Text("Cari lokasi atau ketik nama tempat...") },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    focusedBorderColor = CMRPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("event_input_location"),
                shape = RoundedCornerShape(18.dp)
            )

            if (mapsUrl.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    border = BorderStroke(1.dp, CMRPrimary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = CMRPrimary, modifier = Modifier.size(18.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Link Google Maps Terpasang", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text(
                                text = mapsUrl,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        TextButton(
                            onClick = {
                                openExternalUrl(context, mapsUrl) { viewModel.showToast(it) }
                            },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Text("Buka", fontSize = 12.sp)
                        }
                        IconButton(
                            onClick = { mapsUrl = "" },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Hapus Link Maps", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (location.isNotBlank()) Arrangement.SpaceBetween else Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (location.isNotBlank()) {
                        Text(
                            text = "Link Maps otomatis dibuat dari nama lokasi saat disimpan.",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    TextButton(onClick = { showManualMapsEdit = !showManualMapsEdit }) {
                        Text(if (showManualMapsEdit) "Sembunyikan" else "Tempel Link", fontSize = 11.sp)
                    }
                }
            }

            if (showManualMapsEdit) {
                OutlinedTextField(
                    value = mapsUrl,
                    onValueChange = { mapsUrl = it },
                    label = { Text("Link Google Maps Manual (Opsional)") },
                    placeholder = { Text("https://maps.app.goo.gl/...") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        } else {
            // ONLINE: Meeting Link (Meet, Zoom, etc.)
            Text("Pilihan Cepat Platform Rapat:", style = MaterialTheme.typography.bodySmall)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "Google Meet" to "https://meet.google.com/",
                    "Zoom" to "https://zoom.us/j/",
                    "Teams" to "https://teams.microsoft.com/"
                ).forEach { (platName, defaultPrefix) ->
                    AssistChip(
                        onClick = {
                            if (onlineMeetingUrl.isBlank() || onlineMeetingUrl.startsWith("http")) {
                                onlineMeetingUrl = defaultPrefix
                            }
                            if (location.isBlank()) {
                                location = platName
                            }
                        },
                        label = { Text(platName, fontSize = 12.sp) }
                    )
                }
            }

            OutlinedTextField(
                value = onlineMeetingUrl,
                onValueChange = { onlineMeetingUrl = it },
                label = { Text("Link Rapat Online (Meet, Zoom, dll.) *") },
                placeholder = { Text("https://meet.google.com/xxx-xxxx-xxx atau Zoom") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = location,
                onValueChange = { location = it },
                label = { Text("Keterangan Platform / Ruang") },
                placeholder = { Text("Google Meet, Zoom Meeting, dll.") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            if (onlineMeetingUrl.isNotBlank()) {
                OutlinedButton(
                    onClick = {
                        openExternalUrl(context, onlineMeetingUrl) { viewModel.showToast(it) }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Uji Buka Link Rapat Sekarang")
                }
            }
        }

        // Optional Event Image Attachment with full-screen preview
        Text("Foto / Poster Acara (Opsional)", style = MaterialTheme.typography.labelLarge)
        if (imageUri != null) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
                    .clickable { showPhotoPreview = true }
                    .testTag("event_image_preview_box")
            ) {
                AsyncImage(
                    model = imageUri,
                    contentDescription = "Foto Acara",
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = { showPhotoPreview = true },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier
                            .height(32.dp)
                            .testTag("event_view_photo_button")
                    ) {
                        Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Lihat", fontSize = 11.sp)
                    }
                    FilledTonalButton(
                        onClick = {
                            eventPhotoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text("Ganti", fontSize = 11.sp)
                    }
                    IconButton(
                        onClick = { imageUri = null },
                        modifier = Modifier
                            .size(32.dp)
                            .background(Color.Black.copy(alpha = 0.6f), CircleShape)
                    ) {
                        Icon(Icons.Default.Close, contentDescription = "Hapus Foto Acara", tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }
                Surface(
                    color = Color.Black.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "Ketuk foto untuk lihat penuh",
                        color = Color.White,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        } else {
            OutlinedButton(
                onClick = {
                    eventPhotoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .testTag("event_add_photo_button"),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Tambah Foto / Poster Acara (Opsional)")
            }
        }

        DatePickerField(
            label = "Tanggal",
            dateKey = date,
            onDateSelected = { date = it },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("event_date_picker_field")
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TimePickerField(
                label = "Mulai",
                time = time,
                onTimeSelected = { picked ->
                    time = picked
                    errorMessage = ""
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("event_start_time_picker_field")
            )
            TimePickerField(
                label = "Selesai",
                time = end,
                onTimeSelected = { picked ->
                    end = picked
                    errorMessage = ""
                },
                modifier = Modifier
                    .weight(1f)
                    .testTag("event_end_time_picker_field")
            )
        }

        Text("Jenis Acara", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Pribadi", "Kelas", "Belajar", "Tidur").forEach { item ->
                FilterChip(
                    selected = type == item,
                    onClick = { type = item },
                    label = { Text(item) }
                )
            }
        }

        ReminderLeadTimeSelector(
            selectedMinutes = reminderMinutesBefore,
            onSelect = { minutes ->
                reminderMinutesBefore = minutes
                if (minutes != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) {
                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                    }
                }
            }
        )

        RecurrenceSelector(
            repeatUnit = repeatUnit,
            repeatInterval = repeatInterval,
            isCustomMode = isCustomRecurrence,
            customIntervalInput = customIntervalInput,
            onPresetSelect = { unit, interval ->
                isCustomRecurrence = false
                repeatUnit = unit
                repeatInterval = interval
            },
            onCustomModeSelect = {
                isCustomRecurrence = true
                if (repeatUnit == "NONE") {
                    repeatUnit = "DAY"
                }
                val parsed = customIntervalInput.toIntOrNull()?.coerceIn(1, 99) ?: 2
                customIntervalInput = parsed.toString()
                repeatInterval = parsed
            },
            onCustomIntervalChange = { raw ->
                val digitsOnly = raw.filter { it.isDigit() }.take(2)
                customIntervalInput = digitsOnly
                val parsed = digitsOnly.toIntOrNull()
                if (parsed != null && parsed >= 1) {
                    repeatInterval = parsed.coerceIn(1, 99)
                }
            },
            onCustomStep = { delta ->
                val currentVal = customIntervalInput.toIntOrNull() ?: repeatInterval.coerceAtLeast(1)
                val nextVal = (currentVal + delta).coerceIn(1, 99)
                customIntervalInput = nextVal.toString()
                repeatInterval = nextVal
            },
            onCustomUnitSelect = { unit ->
                repeatUnit = unit
                if (repeatInterval <= 0) {
                    val parsed = customIntervalInput.toIntOrNull()?.coerceIn(1, 99) ?: 2
                    customIntervalInput = parsed.toString()
                    repeatInterval = parsed
                }
            }
        )

        if (errorMessage.isNotBlank()) {
            Text(errorMessage, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
        }

        val performSave: (EventEditScope) -> Unit = { editScope ->
            if (reminderMinutesBefore != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (!granted) {
                    notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
            val trimmedLocation = location.trim()
            val resolvedMapsUrl = if (!isOnline) {
                mapsUrl.trim().ifEmpty {
                    if (trimmedLocation.isNotBlank()) {
                        "https://www.google.com/maps/search/?api=1&query=${Uri.encode(trimmedLocation)}"
                    } else null
                }
            } else null

            val normalizedOnlineUrl = if (isOnline) {
                val trimmed = onlineMeetingUrl.trim()
                if (trimmed.isBlank()) null
                else if (!trimmed.startsWith("http://", ignoreCase = true) && !trimmed.startsWith("https://", ignoreCase = true)) {
                    "https://$trimmed"
                } else trimmed
            } else null

            val effectiveInterval = if (isCustomRecurrence) {
                (customIntervalInput.toIntOrNull() ?: repeatInterval).coerceIn(1, 99)
            } else {
                repeatInterval
            }
            val effectiveUnit = if (effectiveInterval <= 0) "NONE" else repeatUnit

            if (isClassMode) {
                val cId = targetCourseId
                if (cId != null) {
                    viewModel.saveClassSchedule(
                        courseId = cId,
                        title = title.trim(),
                        date = date.trim(),
                        startTime = time.trim(),
                        endTime = end.trim(),
                        location = trimmedLocation,
                        type = type,
                        isOnline = isOnline,
                        mapsUrl = resolvedMapsUrl,
                        onlineMeetingUrl = normalizedOnlineUrl,
                        imageUri = imageUri,
                        reminderMinutesBefore = reminderMinutesBefore,
                        repeatInterval = effectiveInterval,
                        repeatUnit = effectiveUnit
                    )
                } else {
                    errorMessage = "Pilih kelas terlebih dahulu."
                }
            } else {
                viewModel.saveEvent(
                    title = title.trim(),
                    date = date,
                    time = time,
                    end = end,
                    location = trimmedLocation,
                    type = type,
                    isOnline = isOnline,
                    mapsUrl = resolvedMapsUrl,
                    onlineMeetingUrl = normalizedOnlineUrl,
                    imageUri = imageUri,
                    reminderMinutesBefore = reminderMinutesBefore,
                    repeatInterval = effectiveInterval,
                    repeatUnit = effectiveUnit,
                    editScope = editScope
                )
            }
        }

        if (showEditScopeDialog) {
            AlertDialog(
                onDismissRequest = { showEditScopeDialog = false },
                title = { Text("Ubah acara berulang") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Acara ini merupakan bagian dari rangkaian agenda berulang. Pilih cakupan perubahan:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        listOf(
                            Triple(EventEditScope.SINGLE, "Hanya acara ini", "Hanya mengubah jadwal pada tanggal $date."),
                            Triple(EventEditScope.ALL, "Semua acara yang sama", "Mengubah seluruh rangkaian acara yang sama seperti acara ini.")
                        ).forEach { (scopeOption, titleText, descText) ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selectedEditScope == scopeOption) CMRPrimary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selectedEditScope == scopeOption) CMRPrimary else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedEditScope = scopeOption }
                                    .testTag("edit_scope_${scopeOption.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RadioButton(
                                        selected = selectedEditScope == scopeOption,
                                        onClick = { selectedEditScope = scopeOption }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(titleText, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(descText, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showEditScopeDialog = false
                            performSave(selectedEditScope)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CMRPrimary),
                        modifier = Modifier.testTag("confirm_edit_scope_button")
                    ) {
                        Text("Simpan", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showEditScopeDialog = false }) {
                        Text("Batal")
                    }
                }
            )
        }

        if (showDeleteScopeDialog && event != null) {
            AlertDialog(
                onDismissRequest = { showDeleteScopeDialog = false },
                title = { Text("Hapus acara berulang") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Pilih apakah ingin menghapus acara ini saja atau seluruh rangkaian acara berulang:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        listOf(
                            Triple(EventEditScope.SINGLE, "Hanya acara ini", "Menghapus jadwal tanggal ${event.date} saja."),
                            Triple(EventEditScope.ALL, "Semua acara yang sama", "Menghapus seluruh rangkaian acara berulang ini.")
                        ).forEach { (scopeOption, titleText, descText) ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selectedDeleteScope == scopeOption) CMRDanger.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (selectedDeleteScope == scopeOption) CMRDanger else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedDeleteScope = scopeOption }
                                    .testTag("delete_scope_${scopeOption.name.lowercase()}")
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    RadioButton(
                                        selected = selectedDeleteScope == scopeOption,
                                        onClick = { selectedDeleteScope = scopeOption }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(titleText, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        Text(descText, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showDeleteScopeDialog = false
                            viewModel.deleteEvent(event.id, selectedDeleteScope)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = CMRDanger),
                        modifier = Modifier.testTag("confirm_delete_scope_button")
                    ) {
                        Text("Hapus", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteScopeDialog = false }) {
                        Text("Batal")
                    }
                }
            )
        }

        Button(
            onClick = {
                if (title.isBlank()) {
                    errorMessage = if (isClassMode) "Judul jadwal / sesi wajib diisi." else "Judul acara wajib diisi."
                } else if (isOnline && onlineMeetingUrl.isBlank()) {
                    errorMessage = "Link rapat online wajib diisi untuk acara daring."
                } else if (type != "Tidur" && end <= time) {
                    errorMessage = "Jam selesai harus lebih akhir dari jam mulai."
                } else if (isCustomRecurrence && (customIntervalInput.toIntOrNull() ?: 0) < 1) {
                    errorMessage = "Masukkan angka pengulangan minimal 1."
                } else if (!isClassMode && event != null && isRecurringSeries) {
                    selectedEditScope = EventEditScope.SINGLE
                    showEditScopeDialog = true
                } else {
                    performSave(EventEditScope.SINGLE)
                }
            },
            shape = CircleShape,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp)
                .testTag("save_event_button"),
            colors = ButtonDefaults.buttonColors(
                containerColor = cmrActivePillContainerColor(),
                contentColor = Color.White
            )
        ) {
            Text(
                when {
                    isClassMode && classSchedule != null -> tr("Simpan Perubahan Jadwal", "Save Schedule Changes")
                    isClassMode -> tr("Bagikan Jadwal Kelas", "Share Class Schedule")
                    else -> tr("Simpan Acara", "Save Event")
                },
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }

        if (!isClassMode && event != null) {
            Button(
                onClick = {
                    if (isRecurringSeries) {
                        selectedDeleteScope = EventEditScope.SINGLE
                        showDeleteScopeDialog = true
                    } else {
                        viewModel.deleteEvent(event.id)
                    }
                },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("delete_event_button"),
                colors = ButtonDefaults.buttonColors(containerColor = CMRDanger.copy(alpha = 0.12f), contentColor = CMRDanger)
            ) {
                Text("Hapus Acara", fontWeight = FontWeight.Bold)
            }
        } else if (isClassMode && classSchedule != null) {
            Button(
                onClick = { showClassScheduleDeleteConfirm = true },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("delete_class_schedule_button"),
                colors = ButtonDefaults.buttonColors(containerColor = CMRDanger.copy(alpha = 0.12f), contentColor = CMRDanger)
            ) {
                Text("Hapus Jadwal Kelas", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun RecurrenceSelector(
    repeatUnit: String,
    repeatInterval: Int,
    isCustomMode: Boolean,
    customIntervalInput: String,
    onPresetSelect: (unit: String, interval: Int) -> Unit,
    onCustomModeSelect: () -> Unit,
    onCustomIntervalChange: (String) -> Unit,
    onCustomStep: (Int) -> Unit,
    onCustomUnitSelect: (String) -> Unit
) {
    val presets = listOf(
        Triple("Tidak", "NONE", 0),
        Triple("Per Hari", "DAY", 1),
        Triple("Per Minggu", "WEEK", 1),
        Triple("Per Bulan", "MONTH", 1),
        Triple("Per Tahun", "YEAR", 1)
    )
    val unitChoices = listOf(
        "DAY" to "Hari",
        "WEEK" to "Minggu",
        "MONTH" to "Bulan",
        "YEAR" to "Tahun"
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Repeat,
                contentDescription = null,
                tint = if (repeatUnit != "NONE" && repeatInterval > 0) CMRPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Text("Ulangi Agenda", style = MaterialTheme.typography.labelLarge)
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEach { (label, unit, interval) ->
                val isSelected = !isCustomMode && repeatUnit == unit && repeatInterval == interval
                FilterChip(
                    selected = isSelected,
                    onClick = { onPresetSelect(unit, interval) },
                    label = { Text(label, fontSize = 12.sp) },
                    modifier = Modifier.testTag("recurrence_chip_${unit.lowercase()}")
                )
            }
            FilterChip(
                selected = isCustomMode,
                onClick = onCustomModeSelect,
                label = { Text("Lainnya", fontSize = 12.sp) },
                modifier = Modifier.testTag("recurrence_chip_custom")
            )
        }

        if (isCustomMode) {
            val safeNum = customIntervalInput.toIntOrNull()?.coerceIn(1, 99) ?: 1
            val activeUnit = if (repeatUnit == "NONE") "DAY" else repeatUnit
            val unitLabel = unitChoices.find { it.first == activeUnit }?.second ?: "Hari"
            val previewCount = CMRDefaults.recurrenceOccurrenceCount(activeUnit, safeNum)

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, CMRPrimary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Atur Pengulangan Kustom",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Setiap", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        OutlinedIconButton(
                            onClick = { onCustomStep(-1) },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("custom_recurrence_minus")
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = "Kurangi", modifier = Modifier.size(18.dp))
                        }
                        OutlinedTextField(
                            value = customIntervalInput,
                            onValueChange = onCustomIntervalChange,
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .width(68.dp)
                                .testTag("custom_recurrence_number_input"),
                            shape = RoundedCornerShape(10.dp)
                        )
                        OutlinedIconButton(
                            onClick = { onCustomStep(1) },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("custom_recurrence_plus")
                        ) {
                            Icon(Icons.Default.Add, contentDescription = "Tambah", modifier = Modifier.size(18.dp))
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        unitChoices.forEach { (unitCode, unitName) ->
                            FilterChip(
                                selected = activeUnit == unitCode,
                                onClick = { onCustomUnitSelect(unitCode) },
                                label = { Text(unitName, fontSize = 12.sp) },
                                modifier = Modifier.testTag("custom_unit_${unitCode.lowercase()}")
                            )
                        }
                    }

                    Text(
                        text = "Berulang setiap $safeNum $unitLabel ($previewCount jadwal ke depan)",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CMRPrimary
                    )
                }
            }
        }
    }
}

@Composable
fun FullPlayerSheet(viewModel: CMRViewModel, state: CMRState) {
    val track = state.tracks.getOrNull(state.music.trackIndex) ?: state.tracks.firstOrNull()
    val isDark = MaterialTheme.colorScheme.background == DarkBg
    val activePillBg = cmrActivePillContainerColor()

    if (track == null) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 32.dp, horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CapybaraMascot(mood = CapybaraMood.FOCUS_MUSIC, size = 96.dp, animated = false)
            Text(
                text = tr("Belum Ada Musik", "No Music Yet"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = tr(
                    "Buka menu Musik untuk memutar Radio Lo-Fi Online atau mengimpor lagu lokal dari perangkatmu.",
                    "Open Music to play Online Lo-Fi Radio or import local audio files."
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = {
                    viewModel.closeSheet()
                    viewModel.navigateToSub(SubRoute.Musik)
                },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = activePillBg, contentColor = Color.White)
            ) {
                Text(tr("Buka Menu Musik", "Open Music Hub"), fontWeight = FontWeight.Bold)
            }
        }
        return
    }

    // Metrolist Material 3 Expressive Expanded Player (Pemutar | Antrean)
    var playerTab by remember { mutableIntStateOf(0) }
    val artScale by animateFloatAsState(
        targetValue = if (state.music.isPlaying) 1.0f else 0.90f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "metrolist_art_scale"
    )
    val playBtnCorner by animateDpAsState(
        targetValue = if (state.music.isPlaying) 22.dp else 36.dp,
        animationSpec = tween(220),
        label = "metrolist_play_morph"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Metrolist Top Switcher: Pemutar | Antrean
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.fillMaxWidth(0.76f)
        ) {
            Row(modifier = Modifier.padding(4.dp)) {
                listOf(
                    0 to tr("Pemutar", "Player"),
                    1 to "${tr("Antrean", "Up Next")} (${state.tracks.size})"
                ).forEach { (idx, label) ->
                    val selected = playerTab == idx
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(CircleShape)
                            .background(if (selected) activePillBg else Color.Transparent)
                            .clickable { playerTab = idx },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        if (playerTab == 0) {
            // Expressive Rounded-Square Artwork (Metrolist signature!)
            Box(
                modifier = Modifier
                    .size(236.dp)
                    .graphicsLayer {
                        scaleX = artScale
                        scaleY = artScale
                    }
                    .clip(RoundedCornerShape(30.dp))
                    .background(trackCoverBrush(track.color)),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.14f),
                        radius = size.minDimension * 0.42f,
                        center = Offset(size.width * 0.22f, size.height * 0.22f)
                    )
                    drawCircle(
                        color = Color.Black.copy(alpha = 0.10f),
                        radius = size.minDimension * 0.36f,
                        center = Offset(size.width * 0.85f, size.height * 0.84f)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.22f),
                        modifier = Modifier.size(96.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (state.music.isPlaying) {
                                MiniEqualizerBars()
                            } else {
                                Icon(
                                    imageVector = if (track.isLocal) Icons.Default.MusicNote else Icons.Default.WifiTethering,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(44.dp)
                                )
                            }
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.26f)
                    ) {
                        Text(
                            text = if (track.isLocal) tr("AUDIO LOKAL", "LOCAL AUDIO") else tr("ONLINE STREAM", "ONLINE STREAM"),
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.padding(horizontal = 12.dp)
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Expressive Seek Slider
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
                Slider(
                    value = state.music.seekSeconds.toFloat().coerceIn(0f, track.duration.coerceAtLeast(1).toFloat()),
                    onValueChange = { viewModel.setMusicSeek(it.toInt()) },
                    valueRange = 0f..track.duration.coerceAtLeast(1).toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = cmrPrimaryAccent(),
                        activeTrackColor = cmrPrimaryAccent(),
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = CMRDefaults.formatSecondsToTime(state.music.seekSeconds),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum")
                    )
                    Text(
                        text = if (track.isLocal) CMRDefaults.formatSecondsToTime(track.duration) else "LIVE",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (!track.isLocal) cmrMintAccent() else MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum")
                    )
                }
            }

            // Metrolist Material 3 Expressive Controls (Morphing Squircle Play/Pause!)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { viewModel.toggleShuffle() }) {
                    Icon(
                        imageVector = Icons.Default.Shuffle,
                        contentDescription = tr("Acak", "Shuffle"),
                        tint = if (state.music.shuffle) cmrPrimaryAccent() else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                FilledTonalIconButton(
                    onClick = { viewModel.nextTrack(-1) },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipPrevious,
                        contentDescription = tr("Sebelumnya", "Previous"),
                        modifier = Modifier.size(28.dp)
                    )
                }

                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(playBtnCorner))
                        .background(if (isDark) CMRPrimaryLight else CMRPrimary)
                        .clickable { viewModel.togglePlayPause() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (state.music.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                        contentDescription = if (state.music.isPlaying) tr("Jeda", "Pause") else tr("Putar", "Play"),
                        tint = Color.White,
                        modifier = Modifier.size(36.dp)
                    )
                }

                FilledTonalIconButton(
                    onClick = { viewModel.nextTrack(1) },
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.SkipNext,
                        contentDescription = tr("Berikutnya", "Next"),
                        modifier = Modifier.size(28.dp)
                    )
                }

                IconButton(onClick = { viewModel.toggleRepeat() }) {
                    Icon(
                        imageVector = Icons.Default.Repeat,
                        contentDescription = tr("Ulang", "Repeat"),
                        tint = if (state.music.repeat) cmrPrimaryAccent() else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            // Metrolist Up-Next Interactive Queue List
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 240.dp, max = 380.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.tracks.forEachIndexed { idx, item ->
                    val active = idx == state.music.trackIndex
                    Surface(
                        onClick = {
                            viewModel.playTrack(idx)
                            playerTab = 0
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = if (active) cmrTintedCardColor(CMRCardTone.LAVENDER) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = if (active) BorderStroke(1.dp, cmrPrimaryAccent().copy(alpha = 0.45f)) else null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(trackCoverBrush(item.color)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (active && state.music.isPlaying) {
                                    MiniEqualizerBars()
                                } else {
                                    Icon(
                                        imageVector = if (item.isLocal) Icons.Default.MusicNote else Icons.Default.WifiTethering,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = item.artist,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (active) {
                                Text(
                                    text = tr("Diputar", "Playing"),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cmrPrimaryAccent()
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
fun SleepScheduleSheet(viewModel: CMRViewModel, state: CMRState) {
    val context = LocalContext.current
    var bedtime by remember { mutableStateOf(state.sleepSchedule.bedtime) }
    var wakeTime by remember { mutableStateOf(state.sleepSchedule.wakeTime) }
    var selectedDays by remember { mutableStateOf(state.sleepSchedule.days) }
    var errorMessage by remember { mutableStateOf("") }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            viewModel.showToast("Izin notifikasi ditolak; pengingat hanya tampil di dalam aplikasi")
        }
    }

    val allDays = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
    val timeRegex = remember { Regex("^([01]\\d|2[0-3]):[0-5]\\d$") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Atur Jadwal Tidur & Bangun", style = MaterialTheme.typography.titleLarge)
        Text(
            "Notifikasi akan dikirim sesuai jam tidur dan jam bangun. Menekan notifikasi bangun akan membuka penilaian kualitas tidurmu.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TimePickerField(
                label = "Jam Tidur",
                time = bedtime,
                onTimeSelected = { bedtime = it; errorMessage = "" },
                modifier = Modifier
                    .weight(1f)
                    .testTag("sleep_bedtime_input")
            )
            TimePickerField(
                label = "Jam Bangun",
                time = wakeTime,
                onTimeSelected = { wakeTime = it; errorMessage = "" },
                modifier = Modifier
                    .weight(1f)
                    .testTag("sleep_waketime_input")
            )
        }

        Text("Hari Aktif", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            allDays.forEach { day ->
                val active = selectedDays.contains(day)
                FilterChip(
                    selected = active,
                    onClick = {
                        selectedDays = if (active) {
                            if (selectedDays.size > 1) selectedDays - day else selectedDays
                        } else {
                            selectedDays + day
                        }
                    },
                    label = { Text(day, fontSize = 12.sp) }
                )
            }
        }

        if (errorMessage.isNotBlank()) {
            Text(errorMessage, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
        }

        Button(
            onClick = {
                val trimmedBed = bedtime.trim()
                val trimmedWake = wakeTime.trim()
                if (!timeRegex.matches(trimmedBed) || !timeRegex.matches(trimmedWake)) {
                    errorMessage = "Gunakan format jam 24-jam HH:MM (contoh: 22:00 dan 06:00)."
                } else {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED
                        if (!granted) {
                            notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                    viewModel.saveSleepSchedule(trimmedBed, trimmedWake, selectedDays)
                }
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("save_sleep_schedule_button"),
            colors = ButtonDefaults.buttonColors(containerColor = CMRPrimary)
        ) {
            Text("Simpan Jadwal", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun SleepQualitySheet(viewModel: CMRViewModel) {
    var sleepHours by remember { mutableFloatStateOf(7.5f) }
    var selectedQuality by remember { mutableIntStateOf(4) }
    var confirming by remember { mutableStateOf(false) }

    val feelOptions = listOf(
        Triple(5, tr("Segar", "Refreshed"), cmrMintAccent()),
        Triple(4, tr("Cukup", "Good"), cmrPrimaryAccent()),
        Triple(3, tr("Biasa", "Okay"), cmrAmberAccent()),
        Triple(2, tr("Kurang", "Tired"), cmrDangerAccent())
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!confirming) {
            CapybaraMascot(mood = CapybaraMood.CHILL_FLOAT, size = 76.dp, animated = false)
            Text(
                text = tr("Berapa jam kamu tidur semalam?", "How many hours did you sleep?"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Text(
                text = tr("Geser atau tekan +/- untuk mencatat durasi tidurmu dengan tepat.", "Slide or tap +/- to log your exact sleep duration."),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cmrTintedCardColor(CMRCardTone.LAVENDER),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        FilledTonalIconButton(
                            onClick = { sleepHours = (sleepHours - 0.5f).coerceAtLeast(1.0f) },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(Icons.Default.Remove, contentDescription = null)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = String.format(java.util.Locale.US, "%.1f", sleepHours),
                                fontSize = 36.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = cmrPrimaryAccent(),
                                style = MaterialTheme.typography.displaySmall.copy(fontFeatureSettings = "tnum")
                            )
                            Text(
                                text = tr("jam tidur", "hours of sleep"),
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FilledTonalIconButton(
                            onClick = { sleepHours = (sleepHours + 0.5f).coerceAtMost(14.0f) },
                            modifier = Modifier.size(38.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                        }
                    }

                    Slider(
                        value = sleepHours,
                        onValueChange = {
                            sleepHours = (kotlin.math.round(it * 2f) / 2f).coerceIn(1.0f, 14.0f)
                        },
                        valueRange = 1.0f..14.0f,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Feel chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                feelOptions.forEach { (q, label, col) ->
                    val selected = selectedQuality == q
                    Surface(
                        onClick = { selectedQuality = q },
                        shape = CircleShape,
                        color = if (selected) col else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("sleep_quality_option_$q")
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Button(
                onClick = { confirming = true },
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = cmrActivePillContainerColor(),
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(tr("Lanjutkan & Konfirmasi", "Continue & Confirm"), fontWeight = FontWeight.Bold)
            }
        } else {
            // Mandatory Confirmation Step asking whether the logged hours match!
            CapybaraMascot(mood = CapybaraMood.PEEK_HI, size = 82.dp, animated = false)
            Text(
                text = tr("Sudah Sesuai Jam Tidurmu?", "Confirm Your Sleep Hours"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cmrTintedCardColor(CMRCardTone.SUNNY),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = String.format(java.util.Locale.US, "%.1f %s", sleepHours, tr("jam", "hours")),
                        fontSize = 28.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = cmrAmberAccent()
                    )
                    Text(
                        text = tr(
                            "Kamu mencatat tidur selama ${String.format(java.util.Locale.US, "%.1f", sleepHours)} jam semalam. Apakah sudah sesuai?",
                            "You logged ${String.format(java.util.Locale.US, "%.1f", sleepHours)} hours of sleep last night. Is this accurate?"
                        ),
                        fontSize = 12.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { confirming = false },
                    shape = CircleShape,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(tr("Ubah Lagi", "Edit Hours"), fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = { viewModel.recordSleepDuration(sleepHours, selectedQuality, trackedLive = false) },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cmrActivePillContainerColor(),
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text(tr("Ya, Sudah Sesuai", "Yes, Save"), fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun FocusScheduleSheet(viewModel: CMRViewModel, state: CMRState) {
    var subject by remember { mutableStateOf(state.studySchedule.subject) }
    var startTime by remember { mutableStateOf(state.studySchedule.startTime) }
    var focusMinutes by remember { mutableStateOf(state.studySchedule.focusMinutes.toString()) }
    var breakMinutes by remember { mutableStateOf(state.studySchedule.breakMinutes.toString()) }
    var dailyGoalMinutes by remember { mutableStateOf(state.studySchedule.dailyGoalMinutes.toString()) }
    var selectedDays by remember { mutableStateOf(state.studySchedule.days) }
    var errorMessage by remember { mutableStateOf("") }
    val allDays = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Atur Ruang Fokus", style = MaterialTheme.typography.titleLarge)

        OutlinedTextField(
            value = subject,
            onValueChange = { subject = it; errorMessage = "" },
            label = { Text("Mata Pelajaran") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TimePickerField(
                label = "Jam Mulai",
                time = startTime,
                onTimeSelected = { startTime = it },
                modifier = Modifier
                    .weight(1f)
                    .testTag("study_start_time_picker_field")
            )
            OutlinedTextField(
                value = focusMinutes,
                onValueChange = { raw ->
                    focusMinutes = raw.filter { it.isDigit() }.take(3)
                    errorMessage = ""
                },
                label = { Text("Fokus (menit)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = breakMinutes,
                onValueChange = { raw ->
                    breakMinutes = raw.filter { it.isDigit() }.take(2)
                    errorMessage = ""
                },
                label = { Text("Istirahat (menit)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = dailyGoalMinutes,
                onValueChange = { raw ->
                    dailyGoalMinutes = raw.filter { it.isDigit() }.take(3)
                    errorMessage = ""
                },
                label = { Text("Target/hari (mnt)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            )
        }

        Text("Hari Aktif", style = MaterialTheme.typography.labelLarge)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            allDays.forEach { day ->
                val active = selectedDays.contains(day)
                FilterChip(
                    selected = active,
                    onClick = {
                        selectedDays = if (active) {
                            if (selectedDays.size > 1) selectedDays - day else selectedDays
                        } else {
                            selectedDays + day
                        }
                    },
                    label = { Text(day, fontSize = 12.sp) }
                )
            }
        }

        if (errorMessage.isNotBlank()) {
            Text(errorMessage, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
        }

        Button(
            onClick = {
                val f = focusMinutes.toIntOrNull()
                val b = breakMinutes.toIntOrNull()
                val g = dailyGoalMinutes.toIntOrNull()
                when {
                    f == null || f !in 1..180 -> errorMessage = "Durasi fokus harus antara 1 sampai 180 menit."
                    b == null || b !in 0..60 -> errorMessage = "Durasi istirahat harus antara 0 sampai 60 menit."
                    g == null || g !in 15..720 -> errorMessage = "Target belajar harian harus antara 15 sampai 720 menit."
                    else -> viewModel.saveStudySchedule(subject.trim(), startTime, f, b, selectedDays, g)
                }
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CMRPrimary)
        ) {
            Text("Simpan Pengaturan", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun StudySummarySheet(viewModel: CMRViewModel, state: CMRState) {
    val recordedMins by viewModel.lastCompletedFocusMinutes.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(MintGradient),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(38.dp))
        }

        Text(
            text = "Satu langkah lebih dekat.",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Kamu sudah memberi ruang untuk fokus.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Text(
            text = "$recordedMins menit",
            fontSize = 38.sp,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.secondary
        )

        Button(
            onClick = { viewModel.closeSheet() },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CMRPrimary)
        ) {
            Text("Lihat progresku", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun ReminderLeadTimeSelector(
    selectedMinutes: Int?,
    onSelect: (Int?) -> Unit
) {
    val options: List<Pair<Int?, String>> = listOf(
        0 to "Tepat waktu",
        10 to "10 mnt sebelum",
        30 to "30 mnt sebelum",
        60 to "1 jam sebelum",
        null to "Nonaktif"
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (selectedMinutes != null) Icons.Default.NotificationsActive else Icons.Outlined.NotificationsOff,
                contentDescription = null,
                tint = if (selectedMinutes != null) CMRPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Text("Pengingat Alarm & Notifikasi", style = MaterialTheme.typography.labelLarge)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { (minutes, label) ->
                FilterChip(
                    selected = selectedMinutes == minutes,
                    onClick = { onSelect(minutes) },
                    label = { Text(label, fontSize = 12.sp) },
                    modifier = Modifier.testTag("reminder_chip_${minutes ?: "off"}")
                )
            }
        }
    }
}

@Composable
fun NotificationsSheet(viewModel: CMRViewModel, state: CMRState) {
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.background == DarkBg
    val primaryAccent = cmrPrimaryAccent()
    val skyAccent = cmrSkyAccent()
    val mintAccent = cmrMintAccent()
    val amberAccent = cmrAmberAccent()
    val dangerAccent = cmrDangerAccent()
    val activePillBg = cmrActivePillContainerColor()

    var hasNotificationPermission by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotificationPermission = granted
        if (granted) {
            viewModel.showToast(
                if (state.language == "en") "System notifications enabled"
                else "Izin notifikasi sistem diaktifkan"
            )
        }
    }

    val timeFormatter = remember(state.language) {
        val loc = if (state.language == "en") Locale.US else Locale.forLanguageTag("id-ID")
        SimpleDateFormat("d MMM, HH:mm", loc)
    }
    var selectedFilter by remember { mutableStateOf("all") } // all, unread, event, task
    val notifications = state.notifications
    val checkedCount = remember(notifications) { notifications.count { it.isRead } }
    val filteredNotifications = remember(notifications, selectedFilter) {
        when (selectedFilter) {
            "unread" -> notifications.filter { !it.isRead }
            "event" -> notifications.filter { it.type == "event" }
            "task" -> notifications.filter { it.type == "task" || it.type == "class_assignment" }
            else -> notifications
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Clean Editorial Header with Unread Pill & Clear Icon
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = tr("Notifikasi", "Notifications"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.ExtraBold
                    )
                    if (state.unreadNotifications > 0) {
                        Surface(
                            shape = CircleShape,
                            color = primaryAccent.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "${state.unreadNotifications} ${tr("baru", "new")}",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = primaryAccent,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
                Text(
                    text = if (notifications.isEmpty()) {
                        tr("Semua pengingat terbaru tampil rapi di sini.", "Your latest reminders appear neatly here.")
                    } else {
                        tr("Ketuk kartu untuk langsung membuka detailnya.", "Tap any card to jump straight to it.")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (notifications.isNotEmpty()) {
                Surface(
                    onClick = { viewModel.deleteAllNotifications() },
                    shape = CircleShape,
                    color = dangerAccent.copy(alpha = 0.12f),
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("delete_all_notifications_icon")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.DeleteSweep,
                            contentDescription = tr("Hapus Semua Notifikasi", "Clear All Notifications"),
                            tint = dangerAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // 2. Category Filter Chips (only shown when notifications exist)
        if (notifications.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "all" to "${tr("Semua", "All")} (${notifications.size})",
                    "unread" to "${tr("Belum Dibaca", "Unread")} (${state.unreadNotifications})",
                    "event" to tr("Agenda", "Events"),
                    "task" to tr("Tugas", "Tasks")
                ).forEach { (key, label) ->
                    val selected = selectedFilter == key
                    Surface(
                        onClick = { selectedFilter = key },
                        shape = CircleShape,
                        color = if (selected) activePillBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = label,
                            fontSize = 11.5.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // 3. System Permission Banner
        if (!hasNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = cmrTintedCardColor(CMRCardTone.LAVENDER),
                border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(primaryAccent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.NotificationsActive, contentDescription = null, tint = primaryAccent, modifier = Modifier.size(18.dp))
                    }
                    Text(
                        text = tr(
                            "Aktifkan izin agar alarm jadwal & tugas muncul di layar HP.",
                            "Allow notifications so schedule & task alerts pop up on your phone."
                        ),
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                        shape = CircleShape,
                        color = activePillBg,
                        modifier = Modifier.testTag("grant_notification_permission_button")
                    ) {
                        Text(
                            text = tr("Izinkan", "Allow"),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        if (!state.notificationsEnabled) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Outlined.NotificationsOff, contentDescription = null, tint = dangerAccent)
                    Text(
                        text = tr("Pengingat lokal sedang dimatikan.", "Local reminders are currently paused."),
                        fontSize = 12.sp,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = { viewModel.toggleNotificationsEnabled() }) {
                        Text(tr("Aktifkan", "Enable"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 4. Notification Feed or Kawaii Empty State
        if (filteredNotifications.isEmpty()) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = cmrTintedCardColor(CMRCardTone.LAVENDER),
                border = BorderStroke(1.dp, if (isDark) DarkBorder else Color.White),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CapybaraMascot(mood = CapybaraMood.CHILL_FLOAT, size = 84.dp)
                    Text(
                        text = if (notifications.isEmpty()) {
                            tr("Belum Ada Notifikasi", "All Caught Up")
                        } else {
                            tr("Kosong di Kategori Ini", "Nothing in This Filter")
                        },
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = tr(
                            "Pengingat agenda, tenggat tugas, dan jam tidur akan muncul otomatis di sini.",
                            "Event alerts, task deadlines, and sleep reminders will appear here automatically."
                        ),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        lineHeight = 17.sp
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 390.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                filteredNotifications.forEach { notif ->
                    val (typeIcon, typeAccent, typeLabel) = when (notif.type) {
                        "event" -> Triple(Icons.Default.Event, primaryAccent, tr("Agenda", "Event"))
                        "task" -> Triple(Icons.Default.TaskAlt, mintAccent, tr("Tugas", "Task"))
                        "class_assignment" -> Triple(Icons.Default.School, CMRPrimaryPurple, tr("Kelas", "Class"))
                        "note" -> Triple(Icons.Outlined.EditNote, amberAccent, tr("Catatan", "Note"))
                        "sleep_bedtime" -> Triple(Icons.Default.NightsStay, skyAccent, tr("Tidur", "Sleep"))
                        "sleep_wake" -> Triple(Icons.Default.WbSunny, amberAccent, tr("Bangun", "Wake"))
                        else -> Triple(Icons.Outlined.Notifications, primaryAccent, tr("Info", "Info"))
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (notif.isRead) {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.45f else 0.40f)
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        border = BorderStroke(
                            1.dp,
                            if (notif.isRead) MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                            else typeAccent.copy(alpha = 0.42f)
                        ),
                        shadowElevation = if (notif.isRead) 0.dp else 2.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                when (notif.type) {
                                    "sleep_wake" -> {
                                        viewModel.markNotificationRead(notif.id)
                                        viewModel.navigateToSub(SubRoute.JamTidur)
                                        viewModel.openSheet(SheetType.SleepQuality)
                                    }
                                    "sleep_bedtime" -> {
                                        viewModel.markNotificationRead(notif.id)
                                        viewModel.closeSheet()
                                        viewModel.navigateToSub(SubRoute.JamTidur)
                                    }
                                    "event" -> {
                                        viewModel.markNotificationRead(notif.id)
                                        val targetEv = notif.targetId?.let { tid -> state.events.find { it.id == tid } }
                                        viewModel.navigateToTab(MainTab.Kalender)
                                        if (targetEv != null) {
                                            dateKeyToLocalDate(targetEv.date)?.let { viewModel.setCalendarDate(it) }
                                            viewModel.openSheet(SheetType.Event, targetEv.id)
                                        } else {
                                            viewModel.closeSheet()
                                        }
                                    }
                                    "task" -> {
                                        viewModel.markNotificationRead(notif.id)
                                        val targetTask = notif.targetId?.let { tid -> state.tasks.find { it.id == tid } }
                                        viewModel.navigateToSub(SubRoute.Tugas)
                                        if (targetTask != null) {
                                            viewModel.openSheet(SheetType.Task, targetTask.id)
                                        } else {
                                            viewModel.closeSheet()
                                        }
                                    }
                                    "note" -> {
                                        viewModel.markNotificationRead(notif.id)
                                        val targetNote = notif.targetId?.let { tid -> state.notes.find { it.id == tid } }
                                        viewModel.navigateToSub(SubRoute.Catatan)
                                        if (targetNote != null) {
                                            viewModel.openSheet(SheetType.Note, targetNote.id)
                                        } else {
                                            viewModel.closeSheet()
                                        }
                                    }
                                    "class_assignment" -> {
                                        viewModel.markNotificationRead(notif.id)
                                        val targetAssign = notif.targetId?.let { tid -> state.classAssignments.find { it.id == tid } }
                                        viewModel.navigateToTab(MainTab.Kelas)
                                        if (targetAssign != null) {
                                            viewModel.setSelectedCourse(targetAssign.courseId)
                                        }
                                        viewModel.closeSheet()
                                    }
                                    else -> viewModel.toggleNotificationRead(notif.id)
                                }
                            }
                            .testTag("notification_card_${notif.id}")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                // Category Icon Badge with crisp Unread Dot
                                Box(modifier = Modifier.size(40.dp)) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(typeAccent.copy(alpha = if (notif.isRead) 0.10f else 0.18f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = typeIcon,
                                            contentDescription = null,
                                            tint = if (notif.isRead) MaterialTheme.colorScheme.onSurfaceVariant else typeAccent,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    if (!notif.isRead) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .align(Alignment.TopEnd)
                                                .clip(CircleShape)
                                                .background(typeAccent)
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = typeAccent.copy(alpha = 0.14f)
                                        ) {
                                            Text(
                                                text = typeLabel,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = typeAccent,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                        Text(
                                            text = timeFormatter.format(Date(notif.timestamp)),
                                            fontSize = 10.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }

                                    Text(
                                        text = notif.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        color = if (notif.isRead) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                        textDecoration = if (notif.isRead) TextDecoration.LineThrough else null,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = notif.message,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        lineHeight = 16.5.sp,
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (notif.type == "sleep_wake") {
                                        Text(
                                            text = tr("Ketuk untuk nilai kualitas tidur →", "Tap to rate your sleep quality →"),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = primaryAccent
                                        )
                                    }
                                }
                            }

                            // Clean Compact Footer Strip inside Card (Mark Read / Delete)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    onClick = { viewModel.toggleNotificationRead(notif.id) },
                                    shape = CircleShape,
                                    color = if (notif.isRead) mintAccent.copy(alpha = 0.14f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                                    modifier = Modifier.testTag("notif_checkbox_${notif.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (notif.isRead) Icons.Default.CheckCircle else Icons.Outlined.Circle,
                                            contentDescription = null,
                                            tint = if (notif.isRead) mintAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = if (notif.isRead) tr("Dibaca", "Read") else tr("Tandai baca", "Mark read"),
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (notif.isRead) mintAccent else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Spacer(Modifier.width(8.dp))
                                Surface(
                                    onClick = { viewModel.deleteNotification(notif.id) },
                                    shape = CircleShape,
                                    color = dangerAccent.copy(alpha = 0.12f),
                                    modifier = Modifier.testTag("notif_delete_${notif.id}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.DeleteOutline,
                                            contentDescription = tr("Hapus Notifikasi", "Delete Notification"),
                                            tint = dangerAccent,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = tr("Hapus", "Delete"),
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = dangerAccent
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (checkedCount > 0 || notifications.size > 1) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (checkedCount > 0) {
                        OutlinedButton(
                            onClick = { viewModel.deleteReadNotifications() },
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("delete_read_notifications_button")
                        ) {
                            Icon(Icons.Default.CleaningServices, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("${tr("Hapus Dibaca", "Clear Read")} ($checkedCount)", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                    OutlinedButton(
                        onClick = { viewModel.deleteAllNotifications() },
                        shape = CircleShape,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = dangerAccent),
                        border = BorderStroke(1.dp, dangerAccent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("delete_all_notifications_button")
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Hapus Semua", "Clear All"), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        if (state.unreadNotifications > 0) {
            Button(
                onClick = { viewModel.clearUnreadNotifications() },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("mark_all_read_notifications_button"),
                colors = ButtonDefaults.buttonColors(containerColor = activePillBg, contentColor = Color.White)
            ) {
                Text(tr("Tandai semua sudah dibaca", "Mark all as read"), fontWeight = FontWeight.Bold)
            }
        } else {
            OutlinedButton(
                onClick = { viewModel.closeSheet() },
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Text(tr("Tutup", "Close"), fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
fun ClassSheet(viewModel: CMRViewModel, state: CMRState) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val pendingInviteCode by viewModel.pendingInviteCode.collectAsState()
    val isLoading by viewModel.classActionLoading.collectAsState()
    val classError by viewModel.classError.collectAsState()

    var mode by remember { mutableStateOf("join") } // "join" or "create"
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf(pendingInviteCode.orEmpty()) }
    var isAuthenticating by remember { mutableStateOf(false) }

    LaunchedEffect(pendingInviteCode) {
        val incoming = pendingInviteCode
        if (!incoming.isNullOrBlank()) {
            mode = "join"
            code = incoming
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Kelola Kelas", style = MaterialTheme.typography.titleLarge)
        Text(
            "Gabung ke kelas teman lewat kode/link undangan atau buat ruang kelas barumu.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (!state.isLoggedIn) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                border = BorderStroke(1.dp, CMRPrimary.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Masuk dengan Google agar kelas, tugas, jadwal, dan catatan tersinkron otomatis ke semua anggota.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            if (context is Activity) {
                                isAuthenticating = true
                                viewModel.clearClassError()
                                AuthManager.signInWithGoogle(
                                    activity = context,
                                    credentialManager = credentialManager,
                                    scope = coroutineScope,
                                    onSuccess = { user ->
                                        isAuthenticating = false
                                        viewModel.handleGoogleSignInSuccess(user)
                                    },
                                    onError = { errorMsg ->
                                        isAuthenticating = false
                                        viewModel.showToast(errorMsg)
                                    },
                                    onCancelled = {
                                        isAuthenticating = false
                                    }
                                )
                            }
                        },
                        enabled = !isAuthenticating,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CMRPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .testTag("class_sheet_google_signin_button")
                    ) {
                        if (isAuthenticating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Menghubungkan...", fontWeight = FontWeight.Bold)
                        } else {
                            Icon(Icons.Default.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Masuk dengan Akun Google", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = mode == "join",
                onClick = {
                    mode = "join"
                    viewModel.clearClassError()
                },
                label = { Text("Gabung Kelas") }
            )
            FilterChip(
                selected = mode == "create",
                onClick = {
                    mode = "create"
                    viewModel.clearClassError()
                },
                label = { Text("Buat Kelas Baru") }
            )
        }

        if (mode == "create") {
            OutlinedTextField(
                value = name,
                onValueChange = {
                    name = it
                    viewModel.clearClassError()
                },
                enabled = !isLoading,
                label = { Text("Nama Kelas *") },
                placeholder = { Text("Contoh: Fisika XII") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("class_name_input"),
                shape = RoundedCornerShape(12.dp)
            )
        }

        val clipboardManager = LocalClipboardManager.current
        OutlinedTextField(
            value = code,
            onValueChange = { raw ->
                code = if (mode == "join") {
                    if (raw.contains("http", ignoreCase = true) ||
                        raw.contains("capydence://", ignoreCase = true) ||
                        raw.contains("chronomemo://", ignoreCase = true) ||
                        raw.contains("Kode Kelas", ignoreCase = true) ||
                        raw.contains("\n")
                    ) {
                        ClassInviteLinkHelper.extractInviteCode(raw)
                    } else {
                        raw
                    }
                } else {
                    raw
                }
                viewModel.clearClassError()
            },
            enabled = !isLoading,
            label = { Text(if (mode == "create") "Kode Kelas (Opsional)" else "Kode / Pesan Undangan Kelas *") },
            placeholder = {
                Text(if (mode == "create") "Kosongkan untuk otomatis" else "Contoh: KLS4B2 atau tempel pesan")
            },
            trailingIcon = if (mode == "join") {
                {
                    IconButton(
                        enabled = !isLoading,
                        onClick = {
                            val clipText = clipboardManager.getText()?.text.orEmpty()
                            val extracted = ClassInviteLinkHelper.extractInviteCode(clipText)
                            if (ClassInviteLinkHelper.isValidCode(extracted)) {
                                code = extracted
                                viewModel.clearClassError()
                                viewModel.showToast("Kode kelas $extracted berhasil ditempel")
                            } else {
                                viewModel.showToast("Clipboard tidak berisi kode undangan kelas")
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContentPaste,
                            contentDescription = "Tempel kode dari clipboard",
                            tint = cmrPrimaryAccent()
                        )
                    }
                }
            } else null,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("class_code_input"),
            shape = RoundedCornerShape(12.dp)
        )

        if (mode == "join") {
            OutlinedButton(
                onClick = {
                    val clipText = clipboardManager.getText()?.text.orEmpty()
                    val extracted = ClassInviteLinkHelper.extractInviteCode(clipText)
                    if (ClassInviteLinkHelper.isValidCode(extracted)) {
                        code = extracted
                        viewModel.clearClassError()
                        viewModel.showToast("Kode kelas $extracted otomatis terdeteksi!")
                    } else {
                        viewModel.showToast("Salin pesan atau kode undangan kelas dulu ya")
                    }
                },
                enabled = !isLoading,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, cmrPrimaryAccent().copy(alpha = 0.45f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = cmrPrimaryAccent()),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Tempel Undangan dari Clipboard", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            }
        }

        classError?.takeIf { it.isNotBlank() }?.let { errMsg ->
            Text(
                text = errMsg,
                color = CMRDanger,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )
        }

        Button(
            onClick = {
                if (mode == "create") {
                    viewModel.joinOrCreateClass(name, code)
                } else {
                    viewModel.joinOrCreateClass("", code)
                }
            },
            enabled = !isLoading && state.isLoggedIn,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("class_submit_button"),
            colors = ButtonDefaults.buttonColors(containerColor = CMRPrimary)
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = Color.White
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Memproses...", fontWeight = FontWeight.Bold)
            } else {
                Text(if (mode == "create") "Buat Kelas" else "Gabung Kelas", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun AddClassAssignmentSheet(viewModel: CMRViewModel, state: CMRState) {
    TaskEditorContent(viewModel = viewModel, state = state, isClassMode = true)
}

@Composable
fun AddClassScheduleSheet(viewModel: CMRViewModel, state: CMRState) {
    EventEditorContent(viewModel = viewModel, state = state, isClassMode = true)
}
