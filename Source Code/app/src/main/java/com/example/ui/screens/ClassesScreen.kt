package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.auth.AuthManager
import com.example.data.CMRDefaults
import com.example.data.ClassInviteLinkHelper
import com.example.model.CMRState
import com.example.model.ClassAssignmentItem
import com.example.model.ClassScheduleItem
import com.example.model.CourseItem
import com.example.model.NoteItem
import com.example.model.SheetType
import com.example.ui.components.CMRBentoCard
import com.example.ui.components.CMRCardTone
import com.example.ui.components.CMRGuestLockedGate
import com.example.ui.components.CapybaraMascot
import com.example.ui.components.CapybaraMood
import com.example.ui.components.FullScreenPhotoPreviewDialog
import com.example.ui.components.SessionTutorialCard
import com.example.ui.components.cmrActivePillContainerColor
import com.example.ui.components.cmrPriorityColors
import com.example.ui.components.cmrTintedCardColor
import com.example.ui.components.openExternalUrl
import com.example.ui.i18n.CMRLang
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.ui.theme.*
import com.example.viewmodel.CMRViewModel

@Composable
fun ClassesScreen(
    state: CMRState,
    viewModel: CMRViewModel,
    modifier: Modifier = Modifier
) {
    if (!state.isLoggedIn || state.authProvider == "guest") {
        CMRGuestLockedGate(
            featureTitle = tr("Kelas Kolaboratif Terkunci", "Collaborative Classes Locked"),
            featureSubtitle = tr(
                "Mode Tamu hanya menyimpan data lokal di perangkat. Masuk dengan akun Capydence atau Google untuk bergabung & sinkronisasi circle kelas bareng teman.",
                "Guest mode stores data locally only. Sign in with a Capydence or Google account to join and sync class circles with friends."
            ),
            accentColor = CMRTeal,
            onSignInClick = { viewModel.openLoginFromGuest() },
            modifier = modifier
        )
        return
    }

    val selectedCourseId by viewModel.selectedCourseId.collectAsState()
    val selectedCourse = remember(state.courses, selectedCourseId) {
        state.courses.find { it.id == selectedCourseId }
    }
    val courseAssignments = remember(selectedCourse?.id, state.classAssignments) {
        val cid = selectedCourse?.id ?: return@remember emptyList()
        state.classAssignments.filter { it.courseId == cid }
    }
    val courseSchedules = remember(selectedCourse?.id, state.classSchedules) {
        val cid = selectedCourse?.id ?: return@remember emptyList()
        state.classSchedules.filter { it.courseId == cid }
    }
    val linkedNotes = remember(selectedCourse?.id, state.notes) {
        val cid = selectedCourse?.id ?: return@remember emptyList()
        state.notes.filter { it.courseId == cid }
    }
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isAuthenticating by remember { mutableStateOf(false) }
    var courseToLeave by remember { mutableStateOf<CourseItem?>(null) }
    var assignmentToDelete by remember { mutableStateOf<ClassAssignmentItem?>(null) }
    var scheduleToDelete by remember { mutableStateOf<ClassScheduleItem?>(null) }
    var noteToDelete by remember { mutableStateOf<NoteItem?>(null) }
    var previewPhotoUri by remember { mutableStateOf<Pair<String, String>?>(null) }
    var editingPinnedNoticeCourse by remember { mutableStateOf<CourseItem?>(null) }
    var pinnedNoticeDraft by remember { mutableStateOf("") }

    editingPinnedNoticeCourse?.let { targetCourse ->
        AlertDialog(
            onDismissRequest = { editingPinnedNoticeCourse = null },
            shape = RoundedCornerShape(24.dp),
            title = { Text("Papan Info Cepat", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Sematkan pengumuman singkat untuk kelas ${targetCourse.name} agar tidak tenggelam di grup chat (mis. pindah ruang, dosen telat, aturan ujian).",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = pinnedNoticeDraft,
                        onValueChange = { pinnedNoticeDraft = it.take(200) },
                        placeholder = { Text("Contoh: Besok pindah ke Lab 3, bawa laptop") },
                        minLines = 2,
                        maxLines = 4,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateCoursePinnedNotice(targetCourse.id, pinnedNoticeDraft)
                        editingPinnedNoticeCourse = null
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = cmrActivePillContainerColor(),
                        contentColor = Color.White
                    )
                ) {
                    Text("Simpan", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingPinnedNoticeCourse = null }) { Text("Batal") }
            }
        )
    }

    previewPhotoUri?.let { (uri, title) ->
        FullScreenPhotoPreviewDialog(
            imageUri = uri,
            title = title,
            onDismiss = { previewPhotoUri = null },
            onError = { viewModel.showToast(it) }
        )
    }

    assignmentToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { assignmentToDelete = null },
            title = { Text("Hapus Tugas Kelas?") },
            text = { Text("Tugas \"${target.title}\" akan dihapus dari daftar kelas.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteClassAssignment(target.id)
                        assignmentToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CMRDanger)
                ) {
                    Text("Hapus", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { assignmentToDelete = null }) { Text("Batal") }
            }
        )
    }

    scheduleToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { scheduleToDelete = null },
            title = { Text("Hapus Jadwal Kelas?") },
            text = { Text("Jadwal \"${target.title}\" dan agenda terkait di Kalender akan dihapus.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteClassSchedule(target.id)
                        scheduleToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CMRDanger)
                ) {
                    Text("Hapus", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { scheduleToDelete = null }) { Text("Batal") }
            }
        )
    }

    noteToDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { noteToDelete = null },
            title = { Text("Hapus Catatan Kelas?") },
            text = { Text("Catatan \"${target.title.ifBlank { "Tanpa judul" }}\" akan dihapus.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteNote(target.id)
                        noteToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CMRDanger)
                ) {
                    Text("Hapus", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { noteToDelete = null }) { Text("Batal") }
            }
        )
    }

    courseToLeave?.let { target ->
        AlertDialog(
            onDismissRequest = { courseToLeave = null },
            title = { Text("Keluar dari Kelas?") },
            text = {
                Text("Anda akan keluar dari kelas \"${target.name}\" (Kode ${target.code}). Tugas dan jadwal kelas ini akan dihapus dari daftar Anda.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.leaveClass(target.id)
                        courseToLeave = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CMRDanger)
                ) {
                    Text("Keluar Kelas", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { courseToLeave = null }) {
                    Text("Batal")
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("classes_screen_scroll"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = tr("Circle Kelas", "Class Circles"),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = tr(
                        "1 orang catat jadwal atau deadline, seluruh anggota tersinkron.",
                        "One member logs a schedule or deadline, everyone stays synced."
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (selectedCourse == null) {
            if (!state.isLoggedIn) {
                item {
                    CMRBentoCard(
                        shape = RoundedCornerShape(22.dp),
                        borderColor = CMRPrimary.copy(alpha = 0.3f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Sinkronisasi Kelas Multi-Pengguna",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                text = "Masuk dengan akun Google untuk membuat kelas, bergabung lewat link undangan, dan berbagi tugas/jadwal secara real-time.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = {
                                    if (context is Activity) {
                                        isAuthenticating = true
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
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = cmrActivePillContainerColor(),
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("classes_google_signin_button")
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
            }

            // Courses list (Empty state card first, then Join/Create CTA neatly below!)
            if (state.courses.isEmpty()) {
                item {
                    val isDark = MaterialTheme.colorScheme.background == DarkBg
                    val cardBgBrush = if (isDark) {
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            listOf(DarkTintLavender, DarkSurface, DarkTintSky)
                        )
                    } else {
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            listOf(Color(0xFFF3EEFF), Color(0xFFFFF8F2), Color(0xFFEAF4FF))
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(
                            1.2.dp,
                            if (isDark) CMRPrimaryLight.copy(alpha = 0.28f) else Color.White
                        ),
                        shadowElevation = if (isDark) 2.dp else 5.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(cardBgBrush)
                        ) {
                            Canvas(modifier = Modifier.matchParentSize()) {
                                drawCircle(
                                    color = (if (isDark) CMRPrimaryLight else Color.White).copy(alpha = if (isDark) 0.14f else 0.65f),
                                    radius = size.width * 0.30f,
                                    center = Offset(size.width * 0.90f, size.height * 0.12f)
                                )
                                drawCircle(
                                    color = (if (isDark) DarkSky else Color(0xFFD8EEFF)).copy(alpha = if (isDark) 0.12f else 0.55f),
                                    radius = size.width * 0.24f,
                                    center = Offset(size.width * 0.08f, size.height * 0.86f)
                                )
                            }

                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = if (isDark) DarkSurface else Color.White,
                                    border = BorderStroke(
                                        2.dp,
                                        if (isDark) CMRPrimaryLight.copy(alpha = 0.35f) else Color(0xFFEAE2FF)
                                    ),
                                    modifier = Modifier.size(118.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        CapybaraMascot(
                                            mood = CapybaraMood.ORGANIZER,
                                            size = 104.dp
                                        )
                                    }
                                }

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = tr("Belum Ada Circle Kelas", "No Class Circles Yet"),
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 18.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = tr(
                                            "Satukan jadwal matkul, pengumuman penting, dan deadline tugas bersama teman sekelasmu.",
                                            "Keep course schedules, key notices, and assignment deadlines synced with classmates."
                                        ),
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        lineHeight = 17.sp
                                    )
                                }

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    val steps = listOf(
                                        Triple(
                                            Icons.Default.GroupAdd,
                                            if (isDark) DarkPrimary else CMRPrimary,
                                            tr("Buat circle baru atau gabung dengan kode undangan teman", "Create a new circle or join using a friend's invite code")
                                        ),
                                        Triple(
                                            Icons.Default.PushPin,
                                            if (isDark) DarkAmber else CMRAmber,
                                            tr("Sematkan papan info cepat agar pengumuman tidak tenggelam", "Pin quick notices so updates never get buried in chat")
                                        ),
                                        Triple(
                                            Icons.Default.EventRepeat,
                                            if (isDark) DarkMint else CMRMint,
                                            tr("Jadwal & tugas otomatis sinkron ke kalender semua anggota", "Schedules & tasks auto-sync to every member's calendar")
                                        )
                                    )
                                    steps.forEach { (stepIcon, accent, text) ->
                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (isDark) DarkSurface else Color.White,
                                            border = BorderStroke(
                                                1.dp,
                                                if (isDark) DarkBorder else Color(0xFFEEE8F8)
                                            ),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Surface(
                                                    shape = CircleShape,
                                                    color = accent.copy(alpha = 0.14f),
                                                    modifier = Modifier.size(32.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = stepIcon,
                                                            contentDescription = null,
                                                            tint = accent,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = text,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    lineHeight = 16.sp,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Join / Create Class CTA cleanly positioned right below the explanatory empty card!
                item {
                    Button(
                        onClick = { viewModel.openSheet(SheetType.ClassSheet) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("join_create_class_button"),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cmrActivePillContainerColor(),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tr("Gabung / Buat Kelas", "Join / Create Class"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            } else {
                items(state.courses, key = { it.id }) { course ->
                    CourseCard(
                        course = course,
                        onShareClick = { shareClassInvite(context, course, viewModel) },
                        onCopyLinkClick = {
                            val inviteMessage = ClassInviteLinkHelper.buildShareMessage(course)
                            clipboardManager.setText(AnnotatedString(inviteMessage))
                            viewModel.showToast("Undangan & kode kelas ${course.code} disalin")
                        },
                        onLeaveClick = { courseToLeave = course },
                        onClick = { viewModel.setSelectedCourse(course.id) }
                    )
                }

                item {
                    Button(
                        onClick = { viewModel.openSheet(SheetType.ClassSheet) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("join_create_class_button"),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cmrActivePillContainerColor(),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tr("Gabung / Buat Kelas Baru", "Join / Create New Class"),
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                    }
                }
            }
        } else {
            // Course details view
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = { viewModel.setSelectedCourse(null) },
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("Semua kelas", "All classes"), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { courseToLeave = selectedCourse },
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("leave_selected_class_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("Keluar Kelas", "Leave Class"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            item {
                CourseCard(
                    course = selectedCourse,
                    onShareClick = { shareClassInvite(context, selectedCourse, viewModel) },
                    onCopyLinkClick = {
                        val inviteMessage = ClassInviteLinkHelper.buildShareMessage(selectedCourse)
                        clipboardManager.setText(AnnotatedString(inviteMessage))
                        viewModel.showToast("Undangan & kode kelas ${selectedCourse.code} disalin")
                    },
                    onClick = {}
                )
            }

            // Papan Info Cepat (Pinned Class Notice)
            item {
                val hasNotice = selectedCourse.pinnedNotice.isNotBlank()
                val amberAccent = com.example.ui.components.cmrAmberAccent()
                CMRBentoCard(
                    onClick = {
                        pinnedNoticeDraft = selectedCourse.pinnedNotice
                        editingPinnedNoticeCourse = selectedCourse
                    },
                    shape = RoundedCornerShape(20.dp),
                    containerColor = if (hasNotice) cmrTintedCardColor(CMRCardTone.SUNNY) else MaterialTheme.colorScheme.surface,
                    borderColor = if (hasNotice) amberAccent.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("class_pinned_notice_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(amberAccent.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Campaign,
                                contentDescription = null,
                                tint = amberAccent,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = tr("Papan Info Cepat", "Quick Notice Board"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = amberAccent
                            )
                            Text(
                                text = if (hasNotice) {
                                    selectedCourse.pinnedNotice
                                } else {
                                    tr(
                                        "Ketuk untuk sematkan info penting (pindah ruang, dosen telat, aturan UTS).",
                                        "Tap to pin important updates (room change, exam rules, lecturer note)."
                                    )
                                },
                                fontSize = 12.sp,
                                color = if (hasNotice) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                lineHeight = 16.sp
                            )
                        }
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Ubah papan info",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (selectedCourse.memberNames.isNotEmpty()) {
                item {
                    CMRBentoCard(
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Anggota Kelas (${selectedCourse.memberNames.size})",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                selectedCourse.memberNames.entries.forEach { (uid, memberName) ->
                                    val isCreator = uid == selectedCourse.creatorUid
                                    Surface(
                                        shape = CircleShape,
                                        color = if (isCreator) {
                                            cmrActivePillContainerColor()
                                        } else {
                                            MaterialTheme.colorScheme.surfaceVariant
                                        }
                                    ) {
                                        Text(
                                            text = if (isCreator) "$memberName (Pembuat)" else memberName,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (isCreator) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Section 1: Tugas Kelas (Class Assignments)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("Tugas Kelas", "Class Assignments"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(
                        onClick = { viewModel.openSheet(SheetType.AddClassAssignmentSheet) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = CMRPrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(tr("Bagikan Tugas", "Share Task"), color = CMRPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            if (courseAssignments.isEmpty()) {
                item {
                    CMRBentoCard(
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Belum ada tugas kelas. Tekan '+ Bagikan Tugas' untuk berbagi dengan anggota kelas.",
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }
                }
            } else {
                val courseMemberCount = maxOf(selectedCourse.memberUids.size, selectedCourse.memberNames.size, 1)
                items(courseAssignments, key = { it.id }) { assignment ->
                    ClassAssignmentCard(
                        assignment = assignment,
                        memberCount = courseMemberCount,
                        onToggleDone = { viewModel.toggleClassAssignment(assignment.id) },
                        onEdit = { viewModel.openSheet(SheetType.AddClassAssignmentSheet, assignment.id) },
                        onDelete = { assignmentToDelete = assignment },
                        onPreviewPhoto = { uri ->
                            previewPhotoUri = uri to assignment.title
                        }
                    )
                }
            }

            // Section 2: Jadwal Kelas (Class Schedules)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("Jadwal Kelas", "Class Schedules"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(
                        onClick = { viewModel.openSheet(SheetType.AddClassScheduleSheet) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = CMRPrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(tr("Bagikan Jadwal", "Share Schedule"), color = CMRPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            if (courseSchedules.isEmpty()) {
                item {
                    CMRBentoCard(
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Belum ada jadwal kelas. Tekan '+ Bagikan Jadwal' untuk menambahkan jadwal belajar.",
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 12.sp
                        )
                    }
                }
            } else {
                items(courseSchedules, key = { it.id }) { schedule ->
                    ClassScheduleCard(
                        schedule = schedule,
                        onEdit = { viewModel.openSheet(SheetType.AddClassScheduleSheet, schedule.id) },
                        onDelete = { scheduleToDelete = schedule },
                        onPreviewPhoto = { uri ->
                            previewPhotoUri = uri to schedule.title
                        },
                        onOpenLink = { url ->
                            openExternalUrl(context, url) { viewModel.showToast(it) }
                        }
                    )
                }
            }

            // Section 3: Catatan Kelas (Class Notes)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("Catatan Kelas", "Class Notes"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    TextButton(
                        onClick = { viewModel.openSheet(SheetType.Note) },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = CMRPrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(tr("Tulis Catatan", "Write Note"), color = CMRPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            if (linkedNotes.isEmpty()) {
                item {
                    CMRBentoCard(
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Belum ada catatan yang ditautkan ke kelas ini.",
                            modifier = Modifier.padding(16.dp),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                items(linkedNotes, key = { it.id }) { note ->
                    ClassNoteCard(
                        note = note,
                        onEdit = { viewModel.openSheet(SheetType.Note, note.id) },
                        onDelete = { noteToDelete = note }
                    )
                }
            }

            // Bottom Leave Class Action Card
            item {
                Spacer(modifier = Modifier.height(6.dp))
                Button(
                    onClick = { courseToLeave = selectedCourse },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("leave_class_bottom_button"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CMRDanger.copy(alpha = 0.12f),
                        contentColor = CMRDanger
                    )
                ) {
                    Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Keluar dari Kelas Ini", fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(96.dp))
        }
    }
}

@Composable
fun ClassAssignmentCard(
    assignment: ClassAssignmentItem,
    memberCount: Int = 1,
    onToggleDone: () -> Unit,
    onEdit: () -> Unit = {},
    onDelete: () -> Unit = {},
    onPreviewPhoto: (String) -> Unit = {}
) {
    val (prioBg, prioColor) = cmrPriorityColors(assignment.priority)

    CMRBentoCard(
        onClick = onToggleDone,
        shape = RoundedCornerShape(22.dp),
        borderColor = if (assignment.completed) CMRMint.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = prioBg
                        ) {
                            Text(
                                text = assignment.priority,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = prioColor,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                        if (assignment.label.isNotBlank()) {
                            Text(
                                text = assignment.label,
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = assignment.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        textDecoration = if (assignment.completed) TextDecoration.LineThrough else TextDecoration.None,
                        color = if (assignment.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                    )
                    if (assignment.description.isNotBlank()) {
                        Text(
                            text = assignment.description,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("edit_class_assignment_${assignment.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Ubah tugas kelas",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(34.dp)
                            .testTag("delete_class_assignment_${assignment.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Hapus tugas kelas",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onToggleDone,
                        modifier = Modifier.size(34.dp)
                    ) {
                        Icon(
                            imageVector = if (assignment.completed) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
                            contentDescription = if (assignment.completed) "Tugas selesai" else "Tandai tugas selesai",
                            tint = if (assignment.completed) CMRMint else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                }
            }

            if (!assignment.imageUri.isNullOrBlank()) {
                AsyncImage(
                    model = assignment.imageUri,
                    contentDescription = "Lampiran foto tugas",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onPreviewPhoto(assignment.imageUri) },
                    contentScale = ContentScale.Crop
                )
            }

            if (memberCount > 1) {
                val completedCount = assignment.completedByUids.size.coerceIn(0, memberCount)
                val progressRatio = (completedCount.toFloat() / memberCount.toFloat()).coerceIn(0f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Group,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "Progres kelas",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "$completedCount/$memberCount anggota selesai",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (completedCount == memberCount) CMRMint else MaterialTheme.colorScheme.secondary
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progressRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = if (completedCount == memberCount) CMRMint else MaterialTheme.colorScheme.secondary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Tenggat: ${assignment.dueDate} · ${assignment.dueTime}",
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = if (assignment.completed) CMRMint.copy(alpha = 0.15f) else CMRAmber.copy(alpha = 0.15f)
                ) {
                    Text(
                        text = if (assignment.completed) "Selesai ✓" else "Tandai Selesai",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (assignment.completed) CMRMint else CMRAmber,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun ClassScheduleCard(
    schedule: ClassScheduleItem,
    onEdit: () -> Unit = {},
    onDelete: () -> Unit = {},
    onPreviewPhoto: (String) -> Unit = {},
    onOpenLink: (String) -> Unit = {}
) {
    val activeLink = if (schedule.isOnline) schedule.onlineMeetingUrl else schedule.mapsUrl

    CMRBentoCard(
        onClick = onEdit,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(TealGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (schedule.isOnline) Icons.Default.Videocam else Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = schedule.title,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${schedule.dayOrDate} · ${schedule.startTime}–${schedule.endTime}",
                        fontSize = 11.sp,
                        color = CMRPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = schedule.room.ifBlank { if (schedule.isOnline) "Pertemuan Daring" else "Ruang Kelas Bersama" },
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("edit_class_schedule_${schedule.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Ubah jadwal kelas",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(44.dp)
                            .testTag("delete_class_schedule_${schedule.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Hapus jadwal kelas",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            if (!schedule.imageUri.isNullOrBlank()) {
                AsyncImage(
                    model = schedule.imageUri,
                    contentDescription = "Poster jadwal kelas",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { onPreviewPhoto(schedule.imageUri) },
                    contentScale = ContentScale.Crop
                )
            }

            if (!activeLink.isNullOrBlank() || schedule.repeatUnit != "NONE") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (!activeLink.isNullOrBlank()) {
                        FilledTonalButton(
                            onClick = { onOpenLink(activeLink) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Icon(
                                imageVector = if (schedule.isOnline) Icons.Default.Videocam else Icons.Default.LocationOn,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (schedule.isOnline) "Buka Link Rapat" else "Buka Google Maps",
                                fontSize = 11.sp
                            )
                        }
                    }
                    if (schedule.repeatUnit != "NONE" && schedule.repeatInterval > 0) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = CMRPrimary.copy(alpha = 0.1f)
                        ) {
                            Text(
                                text = "Berulang",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = CMRPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ClassNoteCard(
    note: NoteItem,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val totalMedia = note.images.size + note.videos.size + note.audios.size + note.links.size
    CMRBentoCard(
        onClick = onEdit,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(8.dp)
                    .height(44.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(noteBrush(note.color))
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = note.title.ifBlank { "Catatan Tanpa Judul" },
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (note.body.isNotBlank()) {
                    Text(
                        text = note.body,
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val noteDateLabel = CMRDefaults.formatIndonesianDate(note.updatedAt, "d MMM yyyy")
                if (noteDateLabel.isNotBlank() || !note.noteTime.isNullOrBlank()) {
                    Text(
                        text = buildString {
                            append(noteDateLabel)
                            if (!note.noteTime.isNullOrBlank()) {
                                if (isNotEmpty()) append(" · ")
                                append(note.noteTime)
                            }
                        },
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (totalMedia > 0) {
                    Text(
                        text = "$totalMedia lampiran multimedia",
                        fontSize = 10.sp,
                        color = CMRPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("edit_class_note_${note.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = "Ubah catatan kelas",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("delete_class_note_${note.id}")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = "Hapus catatan kelas",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

private fun shareClassInvite(
    context: Context,
    course: CourseItem,
    viewModel: CMRViewModel
) {
    val shareText = ClassInviteLinkHelper.buildShareMessage(course)
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Undangan Kelas ${course.name}")
        putExtra(Intent.EXTRA_TEXT, shareText)
    }
    try {
        context.startActivity(Intent.createChooser(sendIntent, "Bagikan Link Kelas"))
    } catch (e: Exception) {
        viewModel.showToast("Gagal membuka menu bagikan: ${e.message}")
    }
}

@Composable
fun CourseCard(
    course: CourseItem,
    onShareClick: (() -> Unit)? = null,
    onCopyLinkClick: (() -> Unit)? = null,
    onLeaveClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val brush = when (course.color.lowercase()) {
        "teal" -> TealGradient
        "indigo" -> PrimaryGradient
        "amber" -> AmberGradient
        else -> PrimaryGradient
    }
    val memberCount = course.memberUids.size.coerceAtLeast(1)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(26.dp),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(10.dp, RoundedCornerShape(26.dp), spotColor = CMRPrimary.copy(alpha = 0.22f)),
        color = Color.Transparent
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(brush)
        ) {
            // Subtle luminous geometric ornaments inside CourseCard
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.14f),
                    radius = size.width * 0.28f,
                    center = Offset(size.width * 0.92f, size.height * 0.14f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.08f),
                    radius = size.width * 0.20f,
                    center = Offset(size.width * 0.08f, size.height * 0.92f)
                )
            }
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = if (onCopyLinkClick != null) {
                            Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.20f))
                                .clickable { onCopyLinkClick() }
                                .padding(vertical = 5.dp, horizontal = 11.dp)
                                .testTag("copy_class_link_${course.id}")
                        } else {
                            Modifier
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.20f))
                                .padding(vertical = 5.dp, horizontal = 11.dp)
                        }
                    ) {
                        Text(
                            text = "KODE ${course.code}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            letterSpacing = 0.9.sp
                        )
                        if (onCopyLinkClick != null) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = "Salin link undangan kelas ${course.name}",
                                tint = Color.White.copy(alpha = 0.92f),
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onShareClick != null) {
                            Surface(
                                onClick = onShareClick,
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.24f),
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("share_class_card_button_${course.id}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Share,
                                        contentDescription = "Bagikan link kelas ${course.name}",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }

                        if (onLeaveClick != null) {
                            Surface(
                                onClick = onLeaveClick,
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.20f),
                                modifier = Modifier
                                    .size(32.dp)
                                    .testTag("leave_class_card_button_${course.id}")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                                        contentDescription = "Keluar kelas ${course.name}",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Text(
                    text = course.name,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${course.teacher} · $memberCount ${tr("anggota", "members")}",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.92f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
