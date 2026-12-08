package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.model.CMRState
import com.example.model.SubRoute
import com.example.ui.components.*
import com.example.ui.i18n.tr
import com.example.ui.theme.*
import com.example.viewmodel.CMRViewModel
import kotlinx.coroutines.delay

@Composable
fun MoreScreen(
    state: CMRState,
    viewModel: CMRViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isDark = MaterialTheme.colorScheme.background == DarkBg
    val activePillBg = cmrActivePillContainerColor()

    val initials = state.userName.trim().split("\\s+".toRegex())
        .mapNotNull { it.firstOrNull()?.uppercase() }
        .take(2)
        .joinToString("")
        .ifEmpty { "U" }

    var showTutorialCenter by remember { mutableStateOf(false) }
    var editingName by remember { mutableStateOf(state.userName) }
    var geminiApiKeyInput by remember { mutableStateOf(viewModel.getRuntimeGeminiApiKey()) }
    var showApiKeyText by remember { mutableStateOf(false) }
    val isApiKeyActive by viewModel.customGeminiApiKeyActive.collectAsState()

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

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            viewModel.showToast(
                if (state.language == "en") "System notification permission not enabled"
                else "Izin notifikasi sistem belum aktif"
            )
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

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("more_screen_scroll"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = tr("Pengaturan & Lainnya", "Settings & More"),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = tr("Kelola akun, tampilan, pengingat, Gemini API Key, dan fitur pendukung.", "Manage account, appearance, reminders, Gemini API Key, and tools."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Account & Profile Card
        item {
            CMRBentoCard(
                onClick = { viewModel.navigateToSub(SubRoute.Profil) },
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (!state.userPhotoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = state.userPhotoUrl,
                            contentDescription = "Foto Profil ${state.userName}",
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(50.dp)
                                .clip(CircleShape)
                                .background(PrimaryGradient),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initials,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(state.userName, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            text = state.userEmail ?: tr("Ketuk untuk hubungkan Akun Google", "Tap to connect Google Account"),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (state.isLoggedIn) cmrMintAccent().copy(alpha = 0.14f) else cmrPrimaryAccent().copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = if (state.isLoggedIn) "Google ✓" else tr("Akun", "Account"),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (state.isLoggedIn) cmrMintAccent() else cmrPrimaryAccent(),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
            }
        }

        // Featured Capi AI Assistant Banner
        item {
            val bannerBrush = if (isDark) {
                Brush.linearGradient(listOf(Color(0xFF212952), Color(0xFF2F2359)))
            } else {
                Brush.linearGradient(listOf(Color(0xFFEDF0FF), Color(0xFFFFF2E8), Color(0xFFF3ECFF)))
            }
            val titleInk = if (isDark) Color.White else CMRObsidian
            val subInk = if (isDark) Color.White.copy(alpha = 0.74f) else CMRObsidian.copy(alpha = 0.65f)

            Surface(
                onClick = { viewModel.navigateToSub(SubRoute.AsistenAI) },
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(
                    1.dp,
                    if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.90f)
                ),
                shadowElevation = if (isDark) 2.dp else 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("more_capi_ai_card")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(bannerBrush)
                        .padding(16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.85f)),
                            contentAlignment = Alignment.Center
                        ) {
                            CapybaraMascot(
                                mood = CapybaraMood.HERO_WAVE,
                                size = 50.dp
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "Capi AI",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.5.sp,
                                color = titleInk
                            )
                            Text(
                                text = tr(
                                    "Atur jadwal belajar, rapikan bentrok, dan sesuaikan waktu ibadah.",
                                    "Plan study blocks, resolve overlaps, and align with prayer times."
                                ),
                                fontSize = 11.5.sp,
                                color = subInk,
                                lineHeight = 16.sp
                            )
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = if (isDark) Color.White else CMRPrimary
                        )
                    }
                }
            }
        }

        // Compact Quick Tools Row (Catatan, Musik Fokus, Jam Tidur)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickToolTile(
                    title = tr("Catatan", "Notes"),
                    subtitle = "${state.notes.size} ${tr("item", "items")}",
                    icon = Icons.Default.EditNote,
                    accent = cmrPrimaryAccent(),
                    tone = CMRCardTone.LAVENDER,
                    onClick = { viewModel.navigateToSub(SubRoute.Catatan) },
                    modifier = Modifier.weight(1f)
                )
                QuickToolTile(
                    title = tr("Musik", "Music"),
                    subtitle = "${state.tracks.size} ${tr("lagu", "tracks")}",
                    icon = Icons.Default.Headphones,
                    accent = cmrSkyAccent(),
                    tone = CMRCardTone.SKY,
                    onClick = { viewModel.navigateToSub(SubRoute.Musik) },
                    modifier = Modifier.weight(1f)
                )
                QuickToolTile(
                    title = tr("Tidur", "Sleep"),
                    subtitle = state.sleepSchedule.bedtime,
                    icon = Icons.Default.NightsStay,
                    accent = cmrAmberAccent(),
                    tone = CMRCardTone.SUNNY,
                    onClick = { viewModel.navigateToSub(SubRoute.JamTidur) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Direct Primary Settings Card (Instant Access right inside Lainnya!)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = tr("PENGATURAN UTAMA", "MAIN SETTINGS"),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.1.sp,
                    modifier = Modifier.padding(start = 4.dp)
                )
                CMRBentoCard(
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        // Display Name
                        OutlinedTextField(
                            value = editingName,
                            onValueChange = { editingName = it },
                            label = { Text(tr("Nama Pengguna", "Display Name")) },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        // App Language Switcher
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(tr("Bahasa Aplikasi", "App Language"), fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("id" to "Bahasa Indonesia", "en" to "English").forEach { (code, label) ->
                                    val selected = state.language == code
                                    Surface(
                                        onClick = { viewModel.setLanguage(code) },
                                        shape = CircleShape,
                                        color = if (selected) activePillBg else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("more_lang_$code")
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

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                        // Dark Mode Toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tr("Mode Gelap", "Dark Mode"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text(tr("Tampilan tema malam yang nyaman", "Comfortable night theme"), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = state.darkTheme,
                                onCheckedChange = { viewModel.toggleDarkTheme() }
                            )
                        }

                        // Notifications Toggle
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tr("Alarm & Notifikasi", "Alarms & Notifications"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text(tr("Pengingat jadwal acara, tugas & fokus", "Alerts for events, tasks & focus"), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = state.notificationsEnabled,
                                onCheckedChange = { turningOn ->
                                    if (turningOn && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                        val granted = ContextCompat.checkSelfPermission(
                                            context,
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

                        // Prayer Schedule Toggle + Live GPS Sync
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(tr("Jadwal & Pengingat Sholat", "Daily Prayer Schedule"), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text(
                                    text = if (state.prayerReminderEnabled) {
                                        "${tr("Lokasi", "Location")}: ${state.prayerCity.ifBlank { tr("Otomatis GPS", "Auto GPS") }}"
                                    } else {
                                        tr("Aktifkan pengingat 5 waktu sholat", "Enable 5 daily prayer reminders")
                                    },
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = state.prayerReminderEnabled,
                                onCheckedChange = { viewModel.togglePrayerReminder() }
                            )
                        }

                        if (state.prayerReminderEnabled) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(Icons.Default.LocationOn, contentDescription = null, tint = cmrPrimaryAccent(), modifier = Modifier.size(18.dp))
                                        Text(
                                            text = state.prayerCity.ifBlank { tr("Deteksi lokasi GPS", "Detect GPS location") },
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Surface(
                                        onClick = {
                                            if (com.example.util.LocationHelper.hasLocationPermission(context)) {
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
                                        Text(
                                            text = tr("Perbarui GPS", "Sync GPS"),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))

                        // Daily Water Goal & Timezone
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(tr("Target Minum Harian", "Daily Drink Goal"), fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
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
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(tr("Zona Waktu", "Timezone"), fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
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
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Clean Minimal Gemini API Key Card (no dual-mode jargon!)
        item {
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
                            Icon(Icons.Default.Key, contentDescription = null, tint = cmrPrimaryAccent(), modifier = Modifier.size(20.dp))
                            Text("Gemini API Key", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                        if (isApiKeyActive) {
                            Surface(
                                shape = CircleShape,
                                color = cmrMintAccent().copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = tr("Aktif", "Active"),
                                    color = cmrMintAccent(),
                                    fontSize = 10.5.sp,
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
                                containerColor = activePillBg,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                        ) {
                            Text(tr("Simpan", "Save"), fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        }
                        if (geminiApiKeyInput.isNotBlank()) {
                            OutlinedButton(
                                onClick = {
                                    geminiApiKeyInput = ""
                                    viewModel.saveRuntimeGeminiApiKey("")
                                },
                                shape = CircleShape,
                                modifier = Modifier.height(44.dp)
                            ) {
                                Text(tr("Hapus", "Clear"), fontSize = 12.5.sp)
                            }
                        }
                    }
                }
            }
        }

        // Guide & Support group
        item {
            MenuGroupCard(
                title = tr("PANDUAN & BANTUAN", "GUIDE & HELP"),
                items = listOf(
                    MenuItemData(
                        tr("Pusat Panduan & Tutorial", "Guide & Tutorial Center"),
                        tr("Petunjuk lengkap semua fitur aplikasi", "Full guides for every feature"),
                        Icons.AutoMirrored.Filled.MenuBook
                    ) {
                        showTutorialCenter = true
                    },
                    MenuItemData(
                        tr("Putar Ulang Onboarding", "Replay Onboarding"),
                        tr("Lihat kembali pengenalan fitur utama", "Revisit the core feature intro"),
                        Icons.AutoMirrored.Filled.HelpOutline
                    ) {
                        viewModel.openIntro()
                    }
                )
            )
        }

        item {
            Spacer(modifier = Modifier.height(96.dp))
        }
    }

    if (showTutorialCenter) {
        TutorialCenterDialog(
            seenTutorials = state.seenTutorials,
            onDismissRequest = { showTutorialCenter = false },
            onResetTutorials = {
                viewModel.resetTutorials()
            }
        )
    }
}

@Composable
private fun QuickToolTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    tone: CMRCardTone,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    CMRBentoCard(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        containerColor = cmrTintedCardColor(tone),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = accent.copy(alpha = 0.16f),
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(19.dp))
                }
            }
            Text(title, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, maxLines = 1)
            Text(
                text = subtitle,
                fontSize = 10.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

data class MenuItemData(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val onClick: () -> Unit
)

@Composable
fun MenuGroupCard(title: String, items: List<MenuItemData>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.1.sp,
            modifier = Modifier.padding(start = 4.dp)
        )
        CMRBentoCard(
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                items.forEachIndexed { index, item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = item.onClick)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(item.icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                            Text(item.subtitle, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    if (index < items.size - 1) {
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TutorialCenterDialog(
    seenTutorials: List<String>,
    onDismissRequest: () -> Unit,
    onResetTutorials: () -> Unit
) {
    var selectedSessionKey by remember { mutableStateOf("home") }

    BasicAlertDialog(
        onDismissRequest = onDismissRequest,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp),
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .fillMaxHeight(0.85f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(CMRPrimary.copy(alpha = 0.15f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.MenuBook,
                                contentDescription = null,
                                tint = CMRPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Pusat Panduan & Tutorial",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Petunjuk lengkap semua fitur aplikasi",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(onClick = onDismissRequest) {
                        Icon(Icons.Default.Close, contentDescription = "Tutup")
                    }
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AllSessionTutorials) { info ->
                        val isSelected = info.sessionKey == selectedSessionKey
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedSessionKey = info.sessionKey },
                            label = { Text(info.title.substringBefore(" &").substringBefore(" ("), fontSize = 12.sp) },
                            leadingIcon = {
                                Icon(
                                    imageVector = info.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (isSelected) info.accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = info.accentColor.copy(alpha = 0.2f),
                                selectedLabelColor = info.accentColor
                            )
                        )
                    }
                }

                val activeInfo = AllSessionTutorials.find { it.sessionKey == selectedSessionKey } ?: AllSessionTutorials.first()

                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = activeInfo.accentColor.copy(alpha = 0.12f),
                            border = BorderStroke(1.dp, activeInfo.accentColor.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(CircleShape)
                                        .background(activeInfo.accentColor.copy(alpha = 0.25f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = activeInfo.icon,
                                        contentDescription = null,
                                        tint = activeInfo.accentColor,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = activeInfo.title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = activeInfo.subtitle,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    items(activeInfo.tips) { (title, desc) ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(activeInfo.accentColor.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.Check,
                                        contentDescription = null,
                                        tint = activeInfo.accentColor,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = title,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = desc,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onResetTutorials) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset Petunjuk Sesi", fontSize = 12.sp)
                    }
                    Button(
                        onClick = onDismissRequest,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cmrActivePillContainerColor(),
                            contentColor = Color.White
                        ),
                        shape = CircleShape
                    ) {
                        Text("Tutup", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
