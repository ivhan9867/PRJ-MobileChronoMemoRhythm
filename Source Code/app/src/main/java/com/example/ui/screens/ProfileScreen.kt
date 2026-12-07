package com.example.ui.screens

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.ai.AgendaAgentService
import com.example.auth.AuthManager
import com.example.model.CMRState
import com.example.ui.components.CMRAppLogo
import com.example.ui.components.CMRBentoCard
import com.example.ui.components.CMRCardTone
import com.example.ui.components.cmrActivePillContainerColor
import com.example.ui.components.cmrTintedCardColor
import com.example.ui.i18n.tr
import com.example.ui.theme.CMRAmber
import com.example.ui.theme.CMRDanger
import com.example.ui.theme.CMRPrimary
import com.example.ui.theme.CMRSuccess
import com.example.ui.theme.PrimaryGradient
import com.example.util.AppCheckStatus
import com.example.util.PrayerTimesCalculator
import com.example.viewmodel.CMRViewModel
import kotlinx.coroutines.delay

@Composable
fun ProfileScreen(
    state: CMRState,
    viewModel: CMRViewModel,
    modifier: Modifier = Modifier
) {
    val initials = state.userName.trim().split("\\s+".toRegex())
        .mapNotNull { it.firstOrNull()?.uppercase() }
        .take(2)
        .joinToString("")
        .ifEmpty { "CM" }

    var editingName by remember { mutableStateOf(state.userName) }
    var geminiApiKeyInput by remember { mutableStateOf(viewModel.getRuntimeGeminiApiKey()) }
    var showApiKeyText by remember { mutableStateOf(false) }

    LaunchedEffect(state.userName) {
        if (editingName != state.userName) {
            editingName = state.userName
        }
    }

    LaunchedEffect(editingName) {
        if (editingName != state.userName) {
            delay(450)
            val cleaned = editingName.trim().ifBlank { "Pengguna" }
            if (cleaned != state.userName) {
                viewModel.updateUserName(cleaned)
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("profile_screen_scroll"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Profile Avatar & Google Auth Card
        item {
            val context = LocalContext.current
            val coroutineScope = rememberCoroutineScope()
            val credentialManager = remember { CredentialManager.create(context) }
            var isAuthenticating by remember { mutableStateOf(false) }

            CMRBentoCard(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        if (!state.userPhotoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = state.userPhotoUrl,
                                contentDescription = "Foto Profil",
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(PrimaryGradient),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(initials, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp)
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(state.userName, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            if (!state.userEmail.isNullOrBlank()) {
                                Text(state.userEmail, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                Text(tr("Mode Lokal (Belum Terhubung Cloud)", "Local Mode (Not Connected to Cloud)"), fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        if (state.isLoggedIn) {
                            Surface(
                                shape = CircleShape,
                                color = CMRSuccess.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = "Google ✓",
                                    color = CMRSuccess,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

                    if (state.isLoggedIn) {
                        OutlinedButton(
                            onClick = {
                                if (context is Activity) {
                                    viewModel.signOut(context)
                                }
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CMRDanger),
                            border = BorderStroke(1.dp, CMRDanger.copy(alpha = 0.5f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("profile_signout_button")
                        ) {
                            Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(tr("Keluar dari Akun Google", "Sign Out of Google"), fontWeight = FontWeight.Bold)
                        }
                    } else {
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
                                .testTag("profile_google_signin_button")
                        ) {
                            if (isAuthenticating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(tr("Menghubungkan...", "Connecting..."), fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Default.AccountCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(tr("Masuk dengan Akun Google", "Sign In with Google"), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // Taurus AI Dual-Mode & Firebase Diagnostics Card
        item {
            val isApiKeyActive by viewModel.customGeminiApiKeyActive.collectAsState()
            val diagnostics = remember(state.isLoggedIn, isApiKeyActive) {
                viewModel.getFirebaseDiagnostics()
            }
            val appCheckLabel = when (diagnostics.appCheckStatus) {
                AppCheckStatus.DEBUG_WITH_TOKEN -> "Debug Token Aktif"
                AppCheckStatus.DEBUG_GENERATED_TOKEN -> "Debug Auto-Token"
                AppCheckStatus.RECAPTCHA -> "reCAPTCHA Aktif"
                AppCheckStatus.FAILED -> "Gagal Inisialisasi"
                AppCheckStatus.NOT_CONFIGURED -> "Belum Aktif"
            }
            val appCheckHealthy = diagnostics.appCheckStatus in listOf(
                AppCheckStatus.DEBUG_WITH_TOKEN,
                AppCheckStatus.DEBUG_GENERATED_TOKEN,
                AppCheckStatus.RECAPTCHA
            )
            val firestoreLabel = if (diagnostics.firestoreDatabaseId.equals("(default)", ignoreCase = true)) {
                "(default)"
            } else {
                "Named DB (${diagnostics.firestoreDatabaseId.take(18)}…)"
            }
            CMRBentoCard(
                shape = RoundedCornerShape(22.dp),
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
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Capi AI · Dual-Mode", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                        Surface(
                            shape = CircleShape,
                            color = (if (isApiKeyActive) CMRSuccess else CMRPrimary).copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = if (isApiKeyActive) "API Key Aktif" else "Firebase AI",
                                color = if (isApiKeyActive) CMRSuccess else MaterialTheme.colorScheme.primary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Compact live Firebase & AI diagnostics strip
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = tr("STATUS KONEKSI FIREBASE & AI", "FIREBASE & AI CONNECTION STATUS"),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            DiagnosticStatusRow(
                                label = "Firebase & Cloud Sync",
                                value = when {
                                    diagnostics.isFirebaseInitialized && diagnostics.isSignedIn -> "Terhubung · Aktif"
                                    diagnostics.isFirebaseInitialized -> "Siap · Mode Lokal"
                                    else -> "Belum Terinisialisasi"
                                },
                                statusColor = when {
                                    diagnostics.isFirebaseInitialized && diagnostics.isSignedIn -> CMRSuccess
                                    diagnostics.isFirebaseInitialized -> CMRAmber
                                    else -> CMRDanger
                                }
                            )
                            DiagnosticStatusRow(
                                label = "Engine Capi AI",
                                value = if (isApiKeyActive) {
                                    "Direct API Key · Auto-Fallback"
                                } else {
                                    "Firebase AI · ${AgendaAgentService.formatModelDisplayName(diagnostics.primaryAiModel)}"
                                },
                                statusColor = if (isApiKeyActive) CMRSuccess else MaterialTheme.colorScheme.primary
                            )
                            DiagnosticStatusRow(
                                label = "App Check",
                                value = appCheckLabel,
                                statusColor = if (appCheckHealthy) CMRSuccess else CMRAmber
                            )
                            DiagnosticStatusRow(
                                label = "Firestore DB",
                                value = firestoreLabel,
                                statusColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Text(
                        text = tr(
                            "Opsional: masukkan Gemini API Key pribadi Anda untuk langsung memanggil Gemini Developer API, atau kosongkan agar otomatis memakai Firebase AI Logic.",
                            "Optional: enter your personal Gemini API Key to call Gemini Developer API directly, or leave empty to use Firebase AI Logic automatically."
                        ),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 16.sp
                    )

                    OutlinedTextField(
                        value = geminiApiKeyInput,
                        onValueChange = { geminiApiKeyInput = it },
                        label = { Text(tr("Gemini API Key (Opsional)", "Gemini API Key (Optional)")) },
                        placeholder = { Text("AIza...") },
                        singleLine = true,
                        visualTransformation = if (showApiKeyText) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showApiKeyText = !showApiKeyText }) {
                                Icon(
                                    imageVector = if (showApiKeyText) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = "Tampilkan API Key"
                                )
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { viewModel.saveRuntimeGeminiApiKey(geminiApiKeyInput) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = cmrActivePillContainerColor(),
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Text(tr("Simpan API Key", "Save API Key"), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        if (geminiApiKeyInput.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    geminiApiKeyInput = ""
                                    viewModel.saveRuntimeGeminiApiKey("")
                                },
                                shape = CircleShape,
                                modifier = Modifier.height(46.dp)
                            ) {
                                Text(tr("Hapus", "Clear"), fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        // Settings Form Card
        item {
            CMRBentoCard(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    OutlinedTextField(
                        value = editingName,
                        onValueChange = { editingName = it },
                        label = { Text(tr("Nama pengguna", "Display Name")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    )

                    // Full App Language Switcher (Bahasa Indonesia / English)
                    val langPillBg = cmrActivePillContainerColor()
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(tr("Bahasa Aplikasi", "App Language"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("id" to "Bahasa Indonesia", "en" to "English").forEach { (code, label) ->
                                val selected = state.language == code
                                Surface(
                                    onClick = { viewModel.setLanguage(code) },
                                    shape = CircleShape,
                                    color = if (selected) langPillBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("profile_lang_$code")
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = label,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(tr("Mode Gelap", "Dark Mode"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(tr("Tampilan tema malam yang nyaman", "Comfortable night theme"), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = state.darkTheme,
                            onCheckedChange = { viewModel.toggleDarkTheme() },
                            colors = SwitchDefaults.colors(checkedThumbColor = CMRPrimary, checkedTrackColor = CMRPrimary.copy(alpha = 0.3f))
                        )
                    }

                    val localContext = LocalContext.current
                    val notifPermissionLauncher = rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.RequestPermission()
                    ) { granted ->
                        if (!granted) {
                            viewModel.showToast("Izin notifikasi sistem belum aktif; pengingat hanya tampil di dalam aplikasi")
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tr("Alarm & Notifikasi Pengingat", "Alarms & Reminder Notifications"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(tr("Bunyikan notifikasi sesuai jadwal agenda & tugas", "Alert you for scheduled events & tasks"), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = state.notificationsEnabled,
                            onCheckedChange = { turningOn ->
                                if (turningOn && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    val granted = ContextCompat.checkSelfPermission(
                                        localContext,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (!granted) {
                                        notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    }
                                }
                                viewModel.toggleNotificationsEnabled()
                            },
                            colors = SwitchDefaults.colors(checkedThumbColor = CMRPrimary, checkedTrackColor = CMRPrimary.copy(alpha = 0.3f))
                        )
                    }

                    val activePillBg = cmrActivePillContainerColor()

                    // Prayer Reminder Toggle & City Picker (Inclusive / Optional)
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tr("Jadwal & Pengingat Sholat", "Daily Prayer Schedule"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(
                                tr(
                                    "Tampilkan countdown di Beranda & jeda otomatis di Capi AI",
                                    "Show countdown on Home & smart prayer buffer in Capi AI"
                                ),
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = state.prayerReminderEnabled,
                            onCheckedChange = { viewModel.togglePrayerReminder() },
                            colors = SwitchDefaults.colors(checkedThumbColor = CMRPrimary, checkedTrackColor = CMRPrimary.copy(alpha = 0.3f))
                        )
                    }

                    if (state.prayerReminderEnabled) {
                        val locPermLauncher = rememberLauncherForActivityResult(
                            contract = ActivityResultContracts.RequestMultiplePermissions()
                        ) { grants ->
                            val granted = grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
                                grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
                            if (granted) {
                                viewModel.detectAndApplyUserLocation(silent = false)
                            } else {
                                viewModel.showToast(
                                    if (state.language == "en") "Location permission denied, using timezone region"
                                    else "Izin lokasi ditolak, memakai wilayah zona waktu"
                                )
                                viewModel.detectAndApplyUserLocation(silent = true)
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                        Text(
                                            text = state.prayerCity.ifBlank { tr("Menunggu lokasi GPS", "Awaiting GPS location") },
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = if (state.prayerLatitude != null && state.prayerLongitude != null) {
                                                String.format(
                                                    java.util.Locale.US,
                                                    "GPS · %.2f°, %.2f°",
                                                    state.prayerLatitude,
                                                    state.prayerLongitude
                                                )
                                            } else {
                                                tr("Otomatis mengikuti lokasi perangkat", "Automatically synced to device GPS")
                                            },
                                            fontSize = 10.5.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Surface(
                                    onClick = {
                                        if (com.example.util.LocationHelper.hasLocationPermission(localContext)) {
                                            viewModel.detectAndApplyUserLocation(silent = false)
                                        } else {
                                            locPermLauncher.launch(
                                                arrayOf(
                                                    Manifest.permission.ACCESS_COARSE_LOCATION,
                                                    Manifest.permission.ACCESS_FINE_LOCATION
                                                )
                                            )
                                        }
                                    },
                                    shape = CircleShape,
                                    color = activePillBg
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Default.MyLocation, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                                        Text(tr("Perbarui", "Refresh"), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                }
                            }
                        }
                    }

                    // Daily Water Goal Selector (ml)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(tr("Target Minum Harian", "Daily Drink Goal"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1500, 2000, 2500).forEach { goalMl ->
                                val selected = state.waterGoalMl == goalMl
                                Surface(
                                    onClick = { viewModel.setWaterGoalMl(goalMl) },
                                    shape = CircleShape,
                                    color = if (selected) activePillBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Text(
                                        text = "$goalMl ml",
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(tr("Zona Waktu", "Timezone"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("WIB", "WITA", "WIT").forEach { tz ->
                                val selected = state.timezone == tz
                                Surface(
                                    onClick = { viewModel.setTimezone(tz) },
                                    shape = CircleShape,
                                    color = if (selected) activePillBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Text(
                                        text = tz,
                                        fontSize = 12.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // App About & Version Card
        item {
            CMRBentoCard(
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    CMRAppLogo(size = 60.dp, shape = CircleShape, elevation = 4.dp)
                    Text(
                        text = "ChronoMemo",
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Versi 2.0 · Student Rhythm & Focus OS",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    OutlinedButton(
                        onClick = { viewModel.openIntro() },
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                    ) {
                        Text(tr("Buka Panduan & Onboarding Aplikasi", "Replay App Onboarding & Guide"), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(96.dp))
        }
    }
}

@Composable
private fun DiagnosticStatusRow(
    label: String,
    value: String,
    statusColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = statusColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
