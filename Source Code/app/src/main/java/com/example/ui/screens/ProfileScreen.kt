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
import com.example.auth.AuthManager
import com.example.model.CMRState
import com.example.ui.components.CMRAppLogo
import com.example.ui.components.CMRBentoCard
import com.example.ui.components.GoogleLogoIcon
import com.example.ui.components.ProfileBannerBackground
import com.example.ui.components.ProfileBannerCatalog
import com.example.ui.components.ProfileMemberBannerCard
import com.example.ui.components.cmrActivePillContainerColor
import com.example.ui.components.cmrAmberAccent
import com.example.ui.components.cmrMintAccent
import com.example.ui.components.cmrPrimaryAccent
import com.example.ui.components.cmrSkyAccent
import com.example.ui.i18n.tr
import com.example.ui.theme.CMRDanger
import com.example.ui.theme.CMRPrimary
import com.example.ui.theme.CMRSuccess
import com.example.ui.theme.PrimaryGradient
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

                        if (state.isLoggedIn && state.authProvider == "google") {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    GoogleLogoIcon(size = 13.dp)
                                    Text(
                                        text = tr("Masuk", "Signed"),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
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

        // Profile Card Banner Customization Studio (Static & Animated Banners for Circle Kelas!)
        item {
            var showAnimatedTab by remember { mutableStateOf(true) }
            val filteredBanners = remember(showAnimatedTab) {
                ProfileBannerCatalog.ALL_BANNERS.filter { it.isAnimated == showAnimatedTab }
            }
            val activePillBg = cmrActivePillContainerColor()

            CMRBentoCard(
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("Hias Kartu Profil", "Profile Card Studio"),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp
                            )
                            Text(
                                text = tr(
                                    "Tampil otomatis saat anggota Circle Kelas melihat profilmu.",
                                    "Displayed automatically when Class Circle members view your profile."
                                ),
                                fontSize = 11.5.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = CMRPrimary.copy(alpha = 0.12f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = CMRPrimary, modifier = Modifier.size(13.dp))
                                Text(
                                    text = "${ProfileBannerCatalog.ALL_BANNERS.size} ${tr("Tema", "Themes")}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CMRPrimary
                                )
                            }
                        }
                    }

                    // Live Interactive Preview of User's Profile Card!
                    ProfileMemberBannerCard(
                        displayName = state.userName,
                        subtitle = state.userEmail ?: tr("Anggota Capydence", "Capydence Member"),
                        photoUrl = state.userPhotoUrl,
                        bannerId = state.profileBannerId,
                        roleLabel = tr("Pratinjau", "Preview"),
                        isAdmin = true
                    )

                    // Category Switcher: Animated (6) vs Klasik (6)
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(modifier = Modifier.padding(4.dp)) {
                            Surface(
                                onClick = { showAnimatedTab = true },
                                shape = CircleShape,
                                color = if (showAnimatedTab) activePillBg else Color.Transparent,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = if (showAnimatedTab) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    val animCount = remember { ProfileBannerCatalog.ALL_BANNERS.count { it.isAnimated } }
                                    Text(
                                        text = "${tr("Animasi", "Animated")} ($animCount)",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (showAnimatedTab) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                onClick = { showAnimatedTab = false },
                                shape = CircleShape,
                                color = if (!showAnimatedTab) activePillBg else Color.Transparent,
                                modifier = Modifier.weight(1f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        Icons.Default.Palette,
                                        contentDescription = null,
                                        tint = if (!showAnimatedTab) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = tr("Klasik (6)", "Classic (6)"),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (!showAnimatedTab) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // 2-Column Banner Gallery Picker
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        filteredBanners.chunked(2).forEach { rowBanners ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowBanners.forEach { banner ->
                                    val selected = state.profileBannerId == banner.id
                                    Surface(
                                        onClick = { viewModel.updateProfileBanner(banner.id) },
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color.Transparent,
                                        border = BorderStroke(
                                            width = if (selected) 2.5.dp else 1.dp,
                                            color = if (selected) activePillBg else Color.White.copy(alpha = 0.25f)
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(64.dp)
                                    ) {
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            ProfileBannerBackground(
                                                bannerId = banner.id,
                                                modifier = Modifier.matchParentSize()
                                            )
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.Bottom,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = if (state.language == "en") banner.nameEn else banner.nameId,
                                                    fontSize = 11.5.sp,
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

        // Clean Gemini API Key Card
        item {
            val isApiKeyActive by viewModel.customGeminiApiKeyActive.collectAsState()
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
                            Icon(Icons.Default.Key, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("Gemini API Key", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                        if (isApiKeyActive) {
                            Surface(
                                shape = CircleShape,
                                color = CMRSuccess.copy(alpha = 0.14f)
                            ) {
                                Text(
                                    text = tr("Aktif", "Active"),
                                    color = CMRSuccess,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    Text(
                        text = tr(
                            "Opsional. Masukkan kunci API dari Google AI Studio jika ingin memakai kuota Gemini pribadimu untuk Capi AI. Jika dikosongkan, Capi tetap berjalan dengan layanan bawaan.",
                            "Optional. Paste a key from Google AI Studio to use your own Gemini quota for Capi AI. Leave blank to keep using the built-in assistant."
                        ),
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        lineHeight = 16.sp
                    )

                    OutlinedTextField(
                        value = geminiApiKeyInput,
                        onValueChange = { geminiApiKeyInput = it },
                        label = { Text("Gemini API Key") },
                        placeholder = { Text("AIza...") },
                        singleLine = true,
                        visualTransformation = if (showApiKeyText) VisualTransformation.None else PasswordVisualTransformation(),
                        trailingIcon = {
                            IconButton(onClick = { showApiKeyText = !showApiKeyText }) {
                                Icon(
                                    imageVector = if (showApiKeyText) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = tr("Tampilkan API Key", "Toggle API Key")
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

        // Clean Categorized Settings Groups (reusing shared SettingsSectionGroup / SettingsItemRow)
        item {
            val activePillBg = cmrActivePillContainerColor()
            SettingsSectionGroup(title = tr("PROFIL & TAMPILAN", "PROFILE & APPEARANCE")) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    OutlinedTextField(
                        value = editingName,
                        onValueChange = { editingName = it },
                        label = { Text(tr("Nama pengguna", "Display Name")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp)
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )

                SettingsItemRow(
                    icon = Icons.Default.DarkMode,
                    iconTint = cmrPrimaryAccent(),
                    title = tr("Mode Gelap", "Dark Mode"),
                    subtitle = tr("Tema malam velvet yang nyaman", "Comfortable velvet night theme")
                ) {
                    Switch(
                        checked = state.darkTheme,
                        onCheckedChange = { viewModel.toggleDarkTheme() }
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(start = 62.dp, end = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )

                SettingsItemRow(
                    icon = Icons.Default.Translate,
                    iconTint = cmrSkyAccent(),
                    title = tr("Bahasa Aplikasi", "App Language"),
                    subtitle = if (state.language == "en") "English" else "Bahasa Indonesia"
                ) {
                    CompactSegmentedPill(
                        options = listOf("id" to "ID", "en" to "EN"),
                        selectedKey = state.language,
                        activeBg = activePillBg,
                        onSelect = { viewModel.setLanguage(it) }
                    )
                }
            }
        }

        item {
            val localContext = LocalContext.current
            val activePillBg = cmrActivePillContainerColor()
            val notifPermissionLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (!granted) {
                    viewModel.showToast("Izin notifikasi sistem belum aktif; pengingat hanya tampil di dalam aplikasi")
                }
            }
            val locPermLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { grants ->
                val granted = grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
                    grants[Manifest.permission.ACCESS_FINE_LOCATION] == true
                if (granted) {
                    viewModel.detectAndApplyUserLocation(silent = false)
                } else {
                    viewModel.detectAndApplyUserLocation(silent = true)
                }
            }

            SettingsSectionGroup(title = tr("PENGINGAT & RUTINITAS", "REMINDERS & ROUTINE")) {
                SettingsItemRow(
                    icon = Icons.Default.NotificationsActive,
                    iconTint = cmrAmberAccent(),
                    title = tr("Alarm & Notifikasi", "Alarms & Notifications"),
                    subtitle = tr("Bunyikan pengingat jadwal & tugas", "Alert for scheduled events & tasks")
                ) {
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
                        }
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(start = 62.dp, end = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )

                SettingsItemRow(
                    icon = Icons.Default.Mosque,
                    iconTint = cmrMintAccent(),
                    title = tr("Jadwal Sholat", "Prayer Times"),
                    subtitle = if (state.prayerReminderEnabled) {
                        state.prayerCity.ifBlank { tr("Otomatis GPS", "Auto GPS") }
                    } else tr("Nonaktif", "Disabled")
                ) {
                    Switch(
                        checked = state.prayerReminderEnabled,
                        onCheckedChange = { viewModel.togglePrayerReminder() }
                    )
                }

                if (state.prayerReminderEnabled) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 62.dp, end = 16.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (state.prayerLatitude != null && state.prayerLongitude != null) {
                                String.format(java.util.Locale.US, "GPS Â· %.2fÂ°, %.2fÂ°", state.prayerLatitude, state.prayerLongitude)
                            } else tr("Sinkronisasi lokasi perangkat", "Synced to device GPS"),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
                            color = cmrMintAccent().copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = tr("Perbarui GPS", "Sync GPS"),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = cmrMintAccent(),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(start = 62.dp, end = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )

                SettingsItemRow(
                    icon = Icons.Default.WaterDrop,
                    iconTint = cmrSkyAccent(),
                    title = tr("Target Air", "Drink Goal"),
                    subtitle = "${state.waterGoalMl} ml / ${tr("hari", "day")}"
                ) {
                    CompactSegmentedPill(
                        options = listOf("1500" to "1.5L", "2000" to "2L", "2500" to "2.5L"),
                        selectedKey = state.waterGoalMl.toString(),
                        activeBg = activePillBg,
                        onSelect = { it.toIntOrNull()?.let { ml -> viewModel.setWaterGoalMl(ml) } }
                    )
                }

                HorizontalDivider(
                    modifier = Modifier.padding(start = 62.dp, end = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )

                SettingsItemRow(
                    icon = Icons.Default.Schedule,
                    iconTint = cmrPrimaryAccent(),
                    title = tr("Zona Waktu", "Timezone"),
                    subtitle = state.timezone
                ) {
                    CompactSegmentedPill(
                        options = listOf("WIB" to "WIB", "WITA" to "WITA", "WIT" to "WIT"),
                        selectedKey = state.timezone,
                        activeBg = activePillBg,
                        onSelect = { viewModel.setTimezone(it) }
                    )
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
                    CMRAppLogo(size = 56.dp, shape = CircleShape, elevation = 3.dp)
                    Text(
                        text = "Capydence",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = tr("Versi 2.0 Â· Student Rhythm & Focus", "Version 2.0 Â· Student Rhythm & Focus"),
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
