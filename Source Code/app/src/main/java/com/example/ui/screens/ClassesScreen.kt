package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.graphics.Brush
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
import com.example.ui.components.AddClassResourceDialog
import com.example.ui.components.CMRBentoCard
import com.example.ui.components.CMRCardTone
import com.example.ui.components.CMRGuestLockedGate
import com.example.ui.components.CMRIconBadge
import com.example.ui.components.CapybaraMascot
import com.example.ui.components.CapybaraMood
import com.example.ui.components.ClassCardAnimatedBackdrop
import com.example.ui.components.ClassCardThemePickerSheet
import com.example.ui.components.ClassPollCard
import com.example.ui.components.ClassPulseOverviewCard
import com.example.ui.components.ClassVaultResourceCard
import com.example.ui.components.CreateClassPollDialog
import com.example.ui.components.FullScreenPhotoPreviewDialog
import com.example.ui.components.ProfileBannerCatalog
import com.example.ui.components.ProfileMemberBannerCard
import com.example.ui.components.SessionTutorialCard
import com.example.ui.components.StudyWithCircleCard
import com.example.ui.components.cmrActivePillContainerColor
import com.example.ui.components.cmrAmberAccent
import com.example.ui.components.cmrMintAccent
import com.example.ui.components.cmrPrimaryAccent
import com.example.ui.components.cmrPriorityColors
import com.example.ui.components.cmrSkyAccent
import com.example.ui.components.cmrTintedCardColor
import com.example.ui.components.openExternalUrl
import com.example.ui.i18n.CMRLang
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.ui.theme.*
import com.example.viewmodel.CMRViewModel
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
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
    val coursePolls = remember(selectedCourse?.id, state.classPolls) {
        val cid = selectedCourse?.id ?: return@remember emptyList()
        state.classPolls.filter { it.courseId == cid }
    }
    val courseResources = remember(selectedCourse?.id, state.classResources) {
        val cid = selectedCourse?.id ?: return@remember emptyList()
        state.classResources.filter { it.courseId == cid }
    }
    var selectedDetailTab by remember(selectedCourse?.id) { mutableStateOf(0) } // 0=Utama, 1=Fokus & Poll, 2=Brankas
    var selectedVaultCategory by remember(selectedCourse?.id) { mutableStateOf("Semua") }
    var showCreatePollDialog by remember { mutableStateOf(false) }
    var showAddResourceDialog by remember { mutableStateOf(false) }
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
    var membersSheetCourseId by remember { mutableStateOf<Long?>(null) }
    var themePickerCourseId by remember { mutableStateOf<Long?>(null) }
    val myUid = remember(state.isLoggedIn, state.userEmail, state.userName) { viewModel.currentUserUid() }
    val isSelectedCourseAdmin = selectedCourse?.isUserAdmin(myUid) ?: true
    val membersSheetCourse = remember(state.courses, membersSheetCourseId) {
        state.courses.find { it.id == membersSheetCourseId }
    }
    val themePickerCourse = remember(state.courses, themePickerCourseId) {
        state.courses.find { it.id == themePickerCourseId }
    }

    themePickerCourse?.let { targetCourse ->
        ClassCardThemePickerSheet(
            courseName = targetCourse.name,
            currentThemeId = targetCourse.cardThemeId,
            language = state.language,
            onSelectTheme = { themeId ->
                viewModel.updateCourseCardTheme(targetCourse.id, themeId)
            },
            onDismiss = { themePickerCourseId = null }
        )
    }

    membersSheetCourse?.let { rosterCourse ->
        ClassMembersRosterSheet(
            course = rosterCourse,
            state = state,
            myUid = myUid,
            isViewerAdmin = rosterCourse.isUserAdmin(myUid),
            onToggleAdmin = { targetUid, makeAdmin ->
                viewModel.toggleClassMemberAdmin(rosterCourse.id, targetUid, makeAdmin)
            },
            onDismiss = { membersSheetCourseId = null }
        )
    }

    if (showCreatePollDialog && selectedCourse != null) {
        CreateClassPollDialog(
            onDismiss = { showCreatePollDialog = false },
            onCreate = { q, opts ->
                viewModel.addClassPoll(selectedCourse.id, q, opts)
            }
        )
    }

    if (showAddResourceDialog && selectedCourse != null) {
        AddClassResourceDialog(
            onDismiss = { showAddResourceDialog = false },
            onAdd = { title, url, cat ->
                viewModel.addClassResource(selectedCourse.id, title, url, cat)
            }
        )
    }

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
                    val courseAdmin = course.isUserAdmin(myUid)
                    CourseCard(
                        course = course,
                        isUserAdmin = courseAdmin,
                        onMembersClick = { membersSheetCourseId = course.id },
                        onCustomizeThemeClick = if (courseAdmin) {
                            { themePickerCourseId = course.id }
                        } else null,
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
                    isUserAdmin = isSelectedCourseAdmin,
                    onMembersClick = { membersSheetCourseId = selectedCourse.id },
                    onCustomizeThemeClick = if (isSelectedCourseAdmin) {
                        { themePickerCourseId = selectedCourse.id }
                    } else null,
                    onShareClick = { shareClassInvite(context, selectedCourse, viewModel) },
                    onCopyLinkClick = {
                        val inviteMessage = ClassInviteLinkHelper.buildShareMessage(selectedCourse)
                        clipboardManager.setText(AnnotatedString(inviteMessage))
                        viewModel.showToast("Undangan & kode kelas ${selectedCourse.code} disalin")
                    },
                    onClick = {}
                )
            }

            // Papan Info Cepat (Editorial Pinned Bulletin Card with Admin Guard)
            item {
                val hasNotice = selectedCourse.pinnedNotice.isNotBlank()
                val amberAccent = cmrAmberAccent()
                val isDark = MaterialTheme.colorScheme.background == DarkBg
                val noticeTransition = rememberInfiniteTransition(label = "pinned_notice_glow")
                val glowPhase by noticeTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(tween(4600, easing = LinearEasing), RepeatMode.Reverse),
                    label = "notice_phase"
                )
                val cardBrush = if (hasNotice) {
                    if (isDark) {
                        Brush.linearGradient(listOf(Color(0xFF2D2418), Color(0xFF221C16)))
                    } else {
                        Brush.linearGradient(listOf(Color(0xFFFFF8E8), Color(0xFFFFF1D6)))
                    }
                } else {
                    if (isDark) {
                        Brush.linearGradient(listOf(DarkSurface, DarkTintLavender.copy(alpha = 0.45f)))
                    } else {
                        Brush.linearGradient(listOf(Color.White, Color(0xFFFFFBF2)))
                    }
                }

                Surface(
                    onClick = {
                        if (isSelectedCourseAdmin) {
                            pinnedNoticeDraft = selectedCourse.pinnedNotice
                            editingPinnedNoticeCourse = selectedCourse
                        } else {
                            viewModel.showToast(
                                if (state.language == "en") "Only Admin Circle can edit the Quick Notice Board"
                                else "Hanya Admin Circle yang dapat mengubah Papan Info Cepat"
                            )
                        }
                    },
                    shape = RoundedCornerShape(24.dp),
                    color = Color.Transparent,
                    border = BorderStroke(
                        1.2.dp,
                        if (hasNotice) amberAccent.copy(alpha = 0.48f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                    ),
                    shadowElevation = if (isDark) 1.dp else 4.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("class_pinned_notice_card")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(cardBrush)
                    ) {
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val r = size.height * (0.65f + 0.12f * glowPhase)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(amberAccent.copy(alpha = if (hasNotice) 0.18f else 0.09f), Color.Transparent),
                                    center = Offset(size.width * 0.92f, size.height * 0.18f),
                                    radius = r
                                ),
                                radius = r,
                                center = Offset(size.width * 0.92f, size.height * 0.18f)
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CMRIconBadge(
                                icon = Icons.Default.Campaign,
                                tint = amberAccent,
                                size = 42.dp,
                                iconSize = 20.dp
                            )
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = amberAccent.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = tr("DIPIN · INFO CEPAT", "PINNED · NOTICE"),
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            letterSpacing = 0.7.sp,
                                            color = amberAccent,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (!isSelectedCourseAdmin) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                        ) {
                                            Text(
                                                text = tr("Hanya Admin", "Admin Only"),
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = if (hasNotice) {
                                        selectedCourse.pinnedNotice
                                    } else {
                                        tr(
                                            if (isSelectedCourseAdmin) "Ketuk untuk sematkan info penting (pindah ruang, dosen telat, aturan UTS)."
                                            else "Belum ada pengumuman yang disematkan oleh Admin kelas.",
                                            if (isSelectedCourseAdmin) "Tap to pin important updates (room change, exam rules, lecturer note)."
                                            else "No pinned announcement from class Admins yet."
                                        )
                                    },
                                    fontSize = 13.sp,
                                    fontWeight = if (hasNotice) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (hasNotice) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 18.sp
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (isSelectedCourseAdmin) amberAccent.copy(alpha = 0.15f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isSelectedCourseAdmin) Icons.Outlined.Edit else Icons.Outlined.Lock,
                                        contentDescription = "Ubah papan info",
                                        tint = if (isSelectedCourseAdmin) amberAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Dedicated Member Roster Entry Card (Preview + Open Full Animated Member Roster Sheet!)
            item {
                val rosterUids = remember(selectedCourse.memberUids, selectedCourse.memberNames, myUid) {
                    val combined = LinkedHashSet<String>()
                    combined.addAll(selectedCourse.memberUids)
                    combined.addAll(selectedCourse.memberNames.keys)
                    if (combined.isEmpty() && !myUid.isNullOrBlank()) combined.add(myUid)
                    combined.toList()
                }
                val rosterCount = rosterUids.size.coerceAtLeast(1)
                val primaryAccent = cmrPrimaryAccent()
                CMRBentoCard(
                    onClick = { membersSheetCourseId = selectedCourse.id },
                    shape = RoundedCornerShape(22.dp),
                    containerColor = cmrTintedCardColor(CMRCardTone.LAVENDER),
                    borderColor = primaryAccent.copy(alpha = 0.25f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CMRIconBadge(
                            icon = Icons.Default.Groups,
                            tint = primaryAccent,
                            size = 42.dp,
                            iconSize = 21.dp
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = tr("Anggota Circle", "Circle Members"),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 14.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = primaryAccent.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "$rosterCount",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = primaryAccent,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp)
                                    )
                                }
                            }
                            Text(
                                text = if (isSelectedCourseAdmin) {
                                    tr(
                                        "Lihat kartu profil anggota & atur peran Admin kelas.",
                                        "View member profile cards & manage class Admin roles."
                                    )
                                } else {
                                    tr(
                                        "Lihat kartu profil anggota kelas · Peranmu: Anggota",
                                        "View classmate profile cards · Your role: Member"
                                    )
                                },
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = primaryAccent,
                            modifier = Modifier.height(32.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 11.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = tr("Lihat", "View"),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Icon(
                                    Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }

            // 3-Tab Pill Segment Switcher for Zero-Clutter 60fps Class Navigation
            item {
                val activePillBg = cmrActivePillContainerColor()
                val liveFocusCount = remember(selectedCourse.activeFocusUids) {
                    val cutoff = System.currentTimeMillis() - 3L * 60L * 60L * 1000L
                    selectedCourse.activeFocusUids.count { (_, ts) -> ts == 0L || ts >= cutoff }
                }
                val tabs = listOf(
                    Triple(0, tr("Utama", "Overview"), Icons.Default.Dashboard),
                    Triple(1, if (coursePolls.isNotEmpty() || liveFocusCount > 0) "${tr("Fokus & Poll", "Focus & Poll")} (${coursePolls.size + liveFocusCount})" else tr("Fokus & Poll", "Focus & Poll"), Icons.Default.Poll),
                    Triple(2, if (courseResources.isNotEmpty()) "${tr("Brankas", "Vault")} (${courseResources.size})" else tr("Brankas", "Vault"), Icons.Default.FolderSpecial)
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        tabs.forEach { (idx, label, tabIcon) ->
                            val isSelected = selectedDetailTab == idx
                            Surface(
                                onClick = { selectedDetailTab = idx },
                                shape = CircleShape,
                                color = if (isSelected) activePillBg else Color.Transparent,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 9.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = tabIcon,
                                        contentDescription = null,
                                        tint = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = label,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (selectedDetailTab == 0) {
                // Class Pulse Overview Card (Progress Ring + Polls/Vault Stats + Send Cheer!)
                item {
                    ClassPulseOverviewCard(
                        course = selectedCourse,
                        assignments = courseAssignments,
                        pollsCount = coursePolls.size,
                        resourcesCount = courseResources.size,
                        onSendCheer = { viewModel.sendClassCheer(selectedCourse.id) }
                    )
                }

                // Section 1: Tugas Kelas (Class Assignments)
                item {
                    ClassSectionHeader(
                        icon = Icons.Default.TaskAlt,
                        accentColor = cmrMintAccent(),
                        title = tr("Tugas Kelas", "Class Assignments"),
                        count = courseAssignments.size,
                        actionLabel = tr("Bagikan Tugas", "Share Task"),
                        onAction = { viewModel.openSheet(SheetType.AddClassAssignmentSheet) }
                    )
                }

                if (courseAssignments.isEmpty()) {
                    item {
                        ClassSectionEmptyCard(
                            icon = Icons.Outlined.Assignment,
                            accentColor = cmrMintAccent(),
                            message = tr(
                                "Belum ada tugas kelas. Tekan '+ Bagikan Tugas' untuk berbagi deadline bareng teman.",
                                "No class assignments yet. Tap '+ Share Task' to sync deadlines with classmates."
                            )
                        )
                    }
                } else {
                    val courseMemberCount = maxOf(selectedCourse.memberUids.size, selectedCourse.memberNames.size, 1)
                    items(courseAssignments, key = { it.id }) { assignment ->
                        ClassAssignmentCard(
                            assignment = assignment,
                            memberCount = courseMemberCount,
                            canManage = isSelectedCourseAdmin,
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
                    ClassSectionHeader(
                        icon = Icons.Default.CalendarMonth,
                        accentColor = cmrSkyAccent(),
                        title = tr("Jadwal Kelas", "Class Schedules"),
                        count = courseSchedules.size,
                        actionLabel = tr("Bagikan Jadwal", "Share Schedule"),
                        onAction = { viewModel.openSheet(SheetType.AddClassScheduleSheet) }
                    )
                }

                if (courseSchedules.isEmpty()) {
                    item {
                        ClassSectionEmptyCard(
                            icon = Icons.Outlined.EventNote,
                            accentColor = cmrSkyAccent(),
                            message = tr(
                                "Belum ada jadwal kelas. Tekan '+ Bagikan Jadwal' agar otomatis masuk kalender anggota.",
                                "No class schedules yet. Tap '+ Share Schedule' to auto-sync to members' calendars."
                            )
                        )
                    }
                } else {
                    items(courseSchedules, key = { it.id }) { schedule ->
                        ClassScheduleCard(
                            schedule = schedule,
                            canManage = isSelectedCourseAdmin,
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
                    ClassSectionHeader(
                        icon = Icons.Default.StickyNote2,
                        accentColor = cmrPrimaryAccent(),
                        title = tr("Catatan Kelas", "Class Notes"),
                        count = linkedNotes.size,
                        actionLabel = tr("Tulis Catatan", "Write Note"),
                        onAction = { viewModel.openSheet(SheetType.Note) }
                    )
                }

                if (linkedNotes.isEmpty()) {
                    item {
                        ClassSectionEmptyCard(
                            icon = Icons.Outlined.EditNote,
                            accentColor = cmrPrimaryAccent(),
                            message = tr(
                                "Belum ada catatan kelas. Tulis ringkasan kuliah atau link referensi bersama di sini.",
                                "No class notes yet. Write lecture summaries or shared reference links here."
                            )
                        )
                    }
                } else {
                    items(linkedNotes, key = { it.id }) { note ->
                        ClassNoteCard(
                            note = note,
                            canManage = isSelectedCourseAdmin,
                            onEdit = { viewModel.openSheet(SheetType.Note, note.id) },
                            onDelete = { noteToDelete = note }
                        )
                    }
                }
            } else if (selectedDetailTab == 1) {
                // Study With Circle (Live Focus Together)
                item {
                    StudyWithCircleCard(
                        course = selectedCourse,
                        myUid = myUid,
                        onJoinFocus = { topic ->
                            viewModel.joinOrToggleClassFocus(selectedCourse.id, topic, openFocusHub = true)
                        },
                        onLeaveFocus = {
                            viewModel.joinOrToggleClassFocus(selectedCourse.id, "", openFocusHub = false)
                        }
                    )
                }

                // Quick Class Polls
                item {
                    ClassSectionHeader(
                        icon = Icons.Default.Poll,
                        accentColor = cmrPrimaryAccent(),
                        title = tr("Polling Cepat Kelas", "Class Quick Polls"),
                        count = coursePolls.size,
                        actionLabel = tr("Buat Poll", "New Poll"),
                        onAction = { showCreatePollDialog = true }
                    )
                }

                if (coursePolls.isEmpty()) {
                    item {
                        ClassSectionEmptyCard(
                            icon = Icons.Outlined.HowToVote,
                            accentColor = cmrPrimaryAccent(),
                            message = tr(
                                "Belum ada polling. Buat voting cepat untuk jadwal pengganti, pembagian kelompok, atau jam kumpul tugas!",
                                "No polls yet. Create a quick vote for makeup classes, team splits, or submission times!"
                            )
                        )
                    }
                } else {
                    items(coursePolls, key = { it.id }) { poll ->
                        ClassPollCard(
                            poll = poll,
                            myUid = myUid,
                            canManage = isSelectedCourseAdmin,
                            onVote = { optionId -> viewModel.voteClassPoll(poll.id, optionId) },
                            onDelete = { viewModel.deleteClassPoll(poll.id) }
                        )
                    }
                }
            } else {
                // Brankas Materi & Link Penting (Class Vault)
                item {
                    ClassSectionHeader(
                        icon = Icons.Default.FolderSpecial,
                        accentColor = cmrSkyAccent(),
                        title = tr("Brankas Materi & Link", "Class Resource Vault"),
                        count = courseResources.size,
                        actionLabel = tr("Tambah Link", "Add Link"),
                        onAction = { showAddResourceDialog = true }
                    )
                }

                item {
                    val vaultCategories = listOf("Semua", "Drive", "Slide", "LMS", "Video", "Lainnya")
                    val activePillBg = cmrActivePillContainerColor()
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        vaultCategories.forEach { cat ->
                            val isSelected = selectedVaultCategory == cat
                            Surface(
                                onClick = { selectedVaultCategory = cat },
                                shape = CircleShape,
                                color = if (isSelected) activePillBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            ) {
                                Text(
                                    text = cat,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                val filteredResources = if (selectedVaultCategory == "Semua") {
                    courseResources
                } else {
                    courseResources.filter { it.category.equals(selectedVaultCategory, ignoreCase = true) }
                }

                if (filteredResources.isEmpty()) {
                    item {
                        ClassSectionEmptyCard(
                            icon = Icons.Outlined.CloudUpload,
                            accentColor = cmrSkyAccent(),
                            message = tr(
                                "Belum ada materi di kategori ini. Simpan link Google Drive, PPT dosen, silabus, atau GCR agar mudah diakses semua anggota.",
                                "No resources in this category yet. Save Drive folders, slides, syllabus, or LMS links for everyone."
                            )
                        )
                    }
                } else {
                    items(filteredResources, key = { it.id }) { res ->
                        ClassVaultResourceCard(
                            resource = res,
                            canManage = isSelectedCourseAdmin,
                            onOpen = { openExternalUrl(context, res.url) { viewModel.showToast(it) } },
                            onCopy = {
                                clipboardManager.setText(AnnotatedString(res.url))
                                viewModel.showToast("Tautan \"${res.title}\" disalin")
                            },
                            onDelete = { viewModel.deleteClassResource(res.id) }
                        )
                    }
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
private fun ClassSectionHeader(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    title: String,
    count: Int,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            CMRIconBadge(
                icon = icon,
                tint = accentColor,
                size = 32.dp,
                iconSize = 16.dp
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (count > 0) {
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = "$count",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = accentColor,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
        }
        Surface(
            onClick = onAction,
            shape = CircleShape,
            color = accentColor.copy(alpha = 0.14f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null, tint = accentColor, modifier = Modifier.size(15.dp))
                Text(actionLabel, color = accentColor, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
            }
        }
    }
}

@Composable
private fun ClassSectionEmptyCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color,
    message: String
) {
    CMRBentoCard(
        shape = RoundedCornerShape(22.dp),
        borderColor = accentColor.copy(alpha = 0.18f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = accentColor.copy(alpha = 0.12f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accentColor, modifier = Modifier.size(18.dp))
                }
            }
            Text(
                text = message,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClassMembersRosterSheet(
    course: CourseItem,
    state: CMRState,
    myUid: String?,
    isViewerAdmin: Boolean,
    onToggleAdmin: (targetUid: String, makeAdmin: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val allMemberUids = remember(course.memberUids, course.memberNames, myUid) {
        val ordered = LinkedHashSet<String>()
        if (!course.creatorUid.isNullOrBlank()) ordered.add(course.creatorUid)
        ordered.addAll(course.adminUids)
        ordered.addAll(course.memberUids)
        ordered.addAll(course.memberNames.keys)
        if (ordered.isEmpty()) {
            ordered.add(myUid ?: "local_self")
        }
        ordered.toList()
    }
    val primaryAccent = cmrPrimaryAccent()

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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    CMRIconBadge(
                        icon = Icons.Default.Groups,
                        tint = primaryAccent,
                        size = 42.dp,
                        iconSize = 21.dp
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${tr("Anggota Circle", "Circle Members")} (${allMemberUids.size})",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = course.name,
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Tutup")
                }
            }

            // Role permission explainer pill
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = primaryAccent.copy(alpha = 0.09f),
                border = BorderStroke(1.dp, primaryAccent.copy(alpha = 0.22f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        Icons.Default.AdminPanelSettings,
                        contentDescription = null,
                        tint = primaryAccent,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = if (isViewerAdmin) {
                            tr(
                                "Peranmu Admin Circle · Ketuk ⋮ pada kartu member untuk mengangkat atau mengubah status Admin Circle.",
                                "You are Admin Circle · Tap ⋮ on a member card to promote or adjust Admin Circle status."
                            )
                        } else {
                            tr(
                                "Member dapat menambah tugas, jadwal, catatan, poll, & link. Pengeditan dan penghapusan dikelola Admin Circle.",
                                "Members can add tasks, schedules, notes, polls, & links. Editing and deletion are managed by Admin Circle."
                            )
                        },
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 440.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(allMemberUids, key = { it }) { uid ->
                    val isMe = uid == myUid || uid == "local_self"
                    val isCreator = !course.creatorUid.isNullOrBlank() && uid == course.creatorUid
                    val isMemberAdmin = isCreator || uid in course.adminUids
                    val displayName = when {
                        !course.memberNames[uid].isNullOrBlank() -> course.memberNames[uid]!!
                        isMe -> state.userName
                        else -> "Member"
                    }
                    val photoUrl = course.memberPhotos[uid] ?: if (isMe) state.userPhotoUrl else null
                    val bannerId = course.memberBanners[uid]
                        ?: if (isMe) state.profileBannerId
                        else ProfileBannerCatalog.ALL_BANNERS[abs(uid.hashCode()) % ProfileBannerCatalog.ALL_BANNERS.size].id
                    val roleLabel = if (isMemberAdmin) "Admin Circle" else "Member"
                    val subtitle = buildString {
                        if (isMe) append(tr("Kamu · ", "You · "))
                        append(
                            if (isMemberAdmin) tr("Kelola tugas, jadwal & tema kelas", "Manage tasks, schedules & class theme")
                            else tr("Tambah tugas, poll & materi kelas", "Add tasks, polls & class resources")
                        )
                    }
                    var menuExpanded by remember(uid) { mutableStateOf(false) }
                    val canManageThisMember = isViewerAdmin && !isCreator && uid != "local_self"

                    ProfileMemberBannerCard(
                        displayName = displayName,
                        subtitle = subtitle,
                        photoUrl = photoUrl,
                        bannerId = bannerId,
                        roleLabel = roleLabel,
                        isAdmin = isMemberAdmin,
                        trailingContent = if (canManageThisMember) {
                            {
                                Box {
                                    Surface(
                                        onClick = { menuExpanded = true },
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.28f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                                        modifier = Modifier.size(34.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Default.MoreVert,
                                                contentDescription = tr("Atur peran", "Manage role"),
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                    DropdownMenu(
                                        expanded = menuExpanded,
                                        onDismissRequest = { menuExpanded = false }
                                    ) {
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = if (isMemberAdmin) {
                                                        tr("Ubah ke Member", "Set as Member")
                                                    } else {
                                                        tr("Angkat jadi Admin Circle", "Promote to Admin Circle")
                                                    },
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = if (isMemberAdmin) Icons.Default.PersonOutline else Icons.Default.AdminPanelSettings,
                                                    contentDescription = null,
                                                    tint = if (isMemberAdmin) CMRDanger else CMRPrimary
                                                )
                                            },
                                            onClick = {
                                                menuExpanded = false
                                                onToggleAdmin(uid, !isMemberAdmin)
                                            }
                                        )
                                    }
                                }
                            }
                        } else null
                    )
                }
            }
        }
    }
}

@Composable
fun ClassAssignmentCard(
    assignment: ClassAssignmentItem,
    memberCount: Int = 1,
    canManage: Boolean = true,
    onToggleDone: () -> Unit,
    onEdit: () -> Unit = {},
    onDelete: () -> Unit = {},
    onPreviewPhoto: (String) -> Unit = {}
) {
    val (prioBg, prioColor) = cmrPriorityColors(assignment.priority)
    val isHigh = !assignment.completed && assignment.priority.equals("Tinggi", ignoreCase = true)
    val isMed = !assignment.completed && assignment.priority.equals("Sedang", ignoreCase = true)

    // Priority-driven lightweight draw-phase pulse (ONLY runs for active High/Medium tasks!)
    val pulseState = if (isHigh || isMed) {
        val inf = rememberInfiniteTransition(label = "class_task_prio_${assignment.id}")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                tween(if (isHigh) 1100 else 2200, easing = LinearEasing),
                RepeatMode.Reverse
            ),
            label = "prio_beacon"
        )
    } else null

    val todayKey = remember { CMRDefaults.toDateKey() }
    val urgencyChipText = remember(assignment.dueDate, assignment.completed, todayKey) {
        when {
            assignment.completed -> null
            assignment.dueDate.isBlank() -> null
            assignment.dueDate < todayKey -> "Terlewat"
            assignment.dueDate == todayKey -> "Hari ini"
            else -> null
        }
    }

    val borderCol = when {
        assignment.completed -> CMRMint.copy(alpha = 0.50f)
        isHigh -> prioColor.copy(alpha = 0.55f)
        isMed -> prioColor.copy(alpha = 0.32f)
        else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
    }

    Surface(
        onClick = onToggleDone,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(if (isHigh) 1.4.dp else 1.dp, borderCol),
        shadowElevation = if (isHigh) 3.dp else 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Left priority ribbon + subtle draw-phase urgency glow for High priority
            Canvas(modifier = Modifier.matchParentSize()) {
                val p = pulseState?.value ?: 0f
                val stripeColor = if (assignment.completed) CMRMint else prioColor
                drawRoundRect(
                    color = stripeColor.copy(alpha = if (isHigh) 0.78f + 0.22f * p else 0.70f),
                    topLeft = Offset(0f, 12.dp.toPx()),
                    size = androidx.compose.ui.geometry.Size(4.5.dp.toPx(), (size.height - 24.dp.toPx()).coerceAtLeast(16.dp.toPx())),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )
                if (isHigh) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(prioColor.copy(alpha = 0.08f + 0.07f * p), Color.Transparent),
                            center = Offset(size.width * 0.92f, size.height * 0.16f),
                            radius = size.width * 0.34f
                        ),
                        radius = size.width * 0.34f,
                        center = Offset(size.width * 0.92f, size.height * 0.16f)
                    )
                }
            }

            Column(
                modifier = Modifier.padding(start = 18.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = prioBg
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    if (isHigh || isMed) {
                                        Canvas(modifier = Modifier.size(7.dp)) {
                                            val p = pulseState?.value ?: 0.5f
                                            if (isHigh) {
                                                drawCircle(
                                                    color = prioColor.copy(alpha = (0.45f * (1f - p)).coerceIn(0f, 0.45f)),
                                                    radius = size.minDimension * (0.45f + 0.55f * p)
                                                )
                                            }
                                            drawCircle(
                                                color = prioColor.copy(alpha = 0.72f + 0.28f * p),
                                                radius = size.minDimension * 0.36f
                                            )
                                        }
                                    }
                                    Text(
                                        text = assignment.priority,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = prioColor
                                    )
                                }
                            }
                            if (urgencyChipText != null) {
                                Surface(
                                    shape = CircleShape,
                                    color = CMRDanger.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = urgencyChipText,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = CMRDanger,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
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
                    if (canManage) {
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
}

@Composable
fun ClassScheduleCard(
    schedule: ClassScheduleItem,
    canManage: Boolean = true,
    onEdit: () -> Unit = {},
    onDelete: () -> Unit = {},
    onPreviewPhoto: (String) -> Unit = {},
    onOpenLink: (String) -> Unit = {}
) {
    val activeLink = if (schedule.isOnline) schedule.onlineMeetingUrl else schedule.mapsUrl
    val skyAccent = cmrSkyAccent()

    CMRBentoCard(
        onClick = if (canManage) onEdit else null,
        shape = RoundedCornerShape(22.dp),
        borderColor = skyAccent.copy(alpha = 0.24f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(15.dp))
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

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(
                        text = schedule.title,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Surface(
                        shape = CircleShape,
                        color = skyAccent.copy(alpha = 0.13f)
                    ) {
                        Text(
                            text = "${schedule.dayOrDate} · ${schedule.startTime}–${schedule.endTime}",
                            fontSize = 11.sp,
                            color = skyAccent,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = schedule.room.ifBlank { if (schedule.isOnline) "Pertemuan Daring" else "Ruang Kelas Bersama" },
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (canManage) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("edit_class_schedule_${schedule.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Edit,
                                contentDescription = "Ubah jadwal kelas",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier
                                .size(38.dp)
                                .testTag("delete_class_schedule_${schedule.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = "Hapus jadwal kelas",
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                        }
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
    canManage: Boolean = true,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val totalMedia = note.images.size + note.videos.size + note.audios.size + note.links.size
    CMRBentoCard(
        onClick = if (canManage) onEdit else null,
        shape = RoundedCornerShape(22.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(15.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(7.dp)
                    .height(50.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(noteBrush(note.color))
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = note.title.ifBlank { "Catatan Tanpa Judul" },
                    fontWeight = FontWeight.ExtraBold,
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
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = 16.sp
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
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
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (totalMedia > 0) {
                        Surface(
                            shape = CircleShape,
                            color = CMRPrimary.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "$totalMedia media",
                                fontSize = 10.sp,
                                color = CMRPrimary,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
            if (canManage) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("edit_class_note_${note.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Edit,
                            contentDescription = "Ubah catatan kelas",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("delete_class_note_${note.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = "Hapus catatan kelas",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                    }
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
    isUserAdmin: Boolean? = null,
    onMembersClick: (() -> Unit)? = null,
    onCustomizeThemeClick: (() -> Unit)? = null,
    onShareClick: (() -> Unit)? = null,
    onCopyLinkClick: (() -> Unit)? = null,
    onLeaveClick: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    val memberCount = maxOf(course.memberUids.size, course.memberNames.size, 1)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(26.dp),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
        shadowElevation = 5.dp,
        modifier = Modifier.fillMaxWidth(),
        color = Color.Transparent
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Custom 60fps Animated Class Card Theme (8 designs selectable by Admin Circle!)
            ClassCardAnimatedBackdrop(
                themeId = course.cardThemeId,
                fallbackColor = course.color,
                modifier = Modifier.matchParentSize()
            )
            // Subtle contrast scrim so white typography stays razor-sharp on every theme
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Black.copy(alpha = 0.20f), Color.Black.copy(alpha = 0.34f))
                        )
                    )
            )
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
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = if (onCopyLinkClick != null) {
                                Modifier
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.22f))
                                    .clickable { onCopyLinkClick() }
                                    .padding(vertical = 5.dp, horizontal = 11.dp)
                                    .testTag("copy_class_link_${course.id}")
                            } else {
                                Modifier
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.22f))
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

                        if (isUserAdmin != null) {
                            Surface(
                                shape = CircleShape,
                                color = Color.Black.copy(alpha = 0.28f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.32f))
                            ) {
                                Text(
                                    text = if (isUserAdmin) "Admin Circle" else "Member",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (onCustomizeThemeClick != null) {
                            Surface(
                                onClick = onCustomizeThemeClick,
                                shape = CircleShape,
                                color = Color.White.copy(alpha = 0.24f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.36f)),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Palette,
                                        contentDescription = tr("Ubah tema kartu kelas", "Change class card theme"),
                                        tint = Color.White,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = tr("Tema", "Theme"),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                }
                            }
                        }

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
                    fontSize = 21.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 26.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = course.teacher.ifBlank { tr("Circle Kelas", "Class Circle") },
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.92f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        onClick = { onMembersClick?.invoke() ?: onClick() },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Groups,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "$memberCount ${tr("Member", "Members")}",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}
