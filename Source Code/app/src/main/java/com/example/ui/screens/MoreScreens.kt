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
import androidx.compose.ui.window.Dialog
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
    val primaryAccent = cmrPrimaryAccent()

    val initials = state.userName.trim().split("\\s+".toRegex())
        .mapNotNull { it.firstOrNull()?.uppercase() }
        .take(2)
        .joinToString("")
        .ifEmpty { "U" }

    var showTutorialCenter by remember { mutableStateOf(false) }
    var showEditNameDialog by remember { mutableStateOf(false) }
    var geminiApiKeyInput by remember { mutableStateOf(viewModel.getRuntimeGeminiApiKey()) }
    var showApiKeyText by remember { mutableStateOf(false) }
    val isApiKeyActive by viewModel.customGeminiApiKeyActive.collectAsState()

    if (showEditNameDialog) {
        var nameDraft by remember(state.userName) { mutableStateOf(state.userName) }
        val previewName = nameDraft.trim().ifBlank { state.userName.ifBlank { "Pengguna" } }
        Dialog(onDismissRequest = { showEditNameDialog = false }) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.2.dp, primaryAccent.copy(alpha = if (isDark) 0.30f else 0.18f)),
                shadowElevation = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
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
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            CMRIconBadge(
                                icon = Icons.Default.Badge,
                                tint = primaryAccent,
                                size = 38.dp,
                                iconSize = 19.dp
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                Text(
                                    text = tr("Ubah Nama Pengguna", "Edit Display Name"),
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = tr("Tampil di Beranda & Circle Kelas", "Shown on Home & Class Circles"),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = { showEditNameDialog = false },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = tr("Tutup", "Close"), modifier = Modifier.size(18.dp))
                        }
                    }

                    // Live Interactive Preview using user's actual Profile Card Banner!
                    ProfileMemberBannerCard(
                        displayName = previewName,
                        subtitle = state.userEmail ?: tr("Halo, $previewName!", "Hello, $previewName!"),
                        photoUrl = state.userPhotoUrl,
                        bannerId = state.profileBannerId,
                        roleLabel = tr("Pratinjau", "Preview"),
                        isAdmin = true
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OutlinedTextField(
                            value = nameDraft,
                            onValueChange = { nameDraft = it.take(40) },
                            label = { Text(tr("Nama panggilan", "Display name")) },
                            placeholder = { Text(tr("Masukkan namamu...", "Enter your name...")) },
                            singleLine = true,
                            leadingIcon = {
                                Icon(Icons.Default.PersonOutline, contentDescription = null, tint = primaryAccent, modifier = Modifier.size(19.dp))
                            },
                            trailingIcon = if (nameDraft.isNotEmpty()) {
                                {
                                    IconButton(onClick = { nameDraft = "" }) {
                                        Icon(Icons.Default.Cancel, contentDescription = null, modifier = Modifier.size(17.dp))
                                    }
                                }
                            } else null,
                            shape = RoundedCornerShape(16.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = primaryAccent,
                                unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = "${nameDraft.length}/40 ${tr("karakter", "characters")}",
                            fontSize = 10.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.align(Alignment.End)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showEditNameDialog = false },
                            shape = CircleShape,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Text(tr("Batal", "Cancel"), fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = {
                                viewModel.updateUserName(nameDraft.trim().ifBlank { "Pengguna" })
                                showEditNameDialog = false
                            },
                            enabled = nameDraft.trim().isNotEmpty(),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = activePillBg, contentColor = Color.White),
                            modifier = Modifier
                                .weight(1.25f)
                                .height(46.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(tr("Simpan Nama", "Save Name"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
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
                        Text(state.userName, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = state.userEmail ?: tr("Ketuk untuk hubungkan Akun Google", "Tap to connect Google Account"),
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        FilledTonalIconButton(
                            onClick = { showEditNameDialog = true },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = tr("Ubah nama", "Edit name"), modifier = Modifier.size(16.dp))
                        }
                        if (state.isLoggedIn && state.authProvider == "google") {
                            Surface(
                                shape = CircleShape,
                                color = if (isDark) DarkSoft else Color.White,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    GoogleLogoIcon(size = 13.dp)
                                    Text(
                                        text = tr("Masuk", "Signed"),
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        } else {
                            Surface(
                                shape = CircleShape,
                                color = cmrPrimaryAccent().copy(alpha = 0.12f)
                            ) {
                                Text(
                                    text = if (state.isLoggedIn) tr("Akun", "Account") else tr("Tamu", "Guest"),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = cmrPrimaryAccent(),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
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
                                size = 50.dp,
                                animated = false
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
                        if (!state.isLoggedIn || state.authProvider == "guest") {
                            Surface(
                                shape = CircleShape,
                                color = cmrPrimaryAccent().copy(alpha = 0.14f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Lock,
                                        contentDescription = null,
                                        tint = cmrPrimaryAccent(),
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = tr("Masuk", "Sign In"),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = cmrPrimaryAccent()
                                    )
                                }
                            }
                        } else {
                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = if (isDark) Color.White else CMRPrimary
                            )
                        }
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

        // Group 1: Appearance & Language (Sleek Modern Settings Group)
        item {
            SettingsSectionGroup(title = tr("TAMPILAN & BAHASA", "APPEARANCE & LANGUAGE")) {
                SettingsItemRow(
                    icon = Icons.Default.DarkMode,
                    iconTint = cmrPrimaryAccent(),
                    title = tr("Mode Gelap", "Dark Mode"),
                    subtitle = tr("Tema malam velvet nyaman di mata", "Comfortable velvet night theme")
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
                    title = tr("Bahasa", "Language"),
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

        // Group 2: Reminders & Daily Routine (Clean Pixel-Aligned Bento Rows)
        item {
            SettingsSectionGroup(title = tr("PENGINGAT & RUTINITAS", "REMINDERS & ROUTINE")) {
                SettingsItemRow(
                    icon = Icons.Default.NotificationsActive,
                    iconTint = cmrAmberAccent(),
                    title = tr("Alarm & Notifikasi", "Alarms & Alerts"),
                    subtitle = tr("Pengingat acara, tugas & fokus", "Event, task & focus alerts")
                ) {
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

                HorizontalDivider(
                    modifier = Modifier.padding(start = 62.dp, end = 16.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )

                SettingsItemRow(
                    icon = Icons.Default.Mosque,
                    iconTint = cmrMintAccent(),
                    title = tr("Jadwal Sholat", "Prayer Times"),
                    subtitle = if (state.prayerReminderEnabled) {
                        state.prayerCity.ifBlank { tr("Otomatis sesuai GPS", "Auto-synced GPS") }
                    } else {
                        tr("Nonaktif", "Disabled")
                    }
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
                            text = tr("Sinkronisasi lokasi otomatis", "Live GPS location sync"),
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
                            color = cmrMintAccent().copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.MyLocation, contentDescription = null, tint = cmrMintAccent(), modifier = Modifier.size(13.dp))
                                Text(tr("Perbarui GPS", "Sync GPS"), fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = cmrMintAccent())
                            }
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

        // Group 3: AI & Integration (Clean Gemini API Key Card)
        item {
            SettingsSectionGroup(title = tr("AI & INTEGRASI", "AI & INTEGRATIONS")) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = cmrPrimaryAccent().copy(alpha = 0.14f),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Key, contentDescription = null, tint = cmrPrimaryAccent(), modifier = Modifier.size(18.dp))
                                }
                            }
                            Column {
                                Text("Gemini API Key", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(
                                    text = if (isApiKeyActive) tr("Menggunakan kunci pribadi", "Using personal key")
                                    else tr("Menggunakan layanan bawaan", "Using built-in service"),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = (if (isApiKeyActive) cmrMintAccent() else cmrPrimaryAccent()).copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = if (isApiKeyActive) tr("Aktif", "Active") else tr("Bawaan", "Default"),
                                color = if (isApiKeyActive) cmrMintAccent() else cmrPrimaryAccent(),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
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
                                .height(42.dp)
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
                                modifier = Modifier.height(42.dp)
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
internal fun SettingsSectionGroup(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.1.sp,
            modifier = Modifier.padding(start = 6.dp)
        )
        CMRBentoCard(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(content = content)
        }
    }
}

@Composable
internal fun SettingsItemRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    trailing: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        CMRIconBadge(
            icon = icon,
            tint = iconTint,
            size = 38.dp,
            iconSize = 19.dp,
            cornerRadius = 12.dp
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(1.dp)
        ) {
            Text(
                text = title,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        trailing()
    }
}

@Composable
internal fun CompactSegmentedPill(
    options: List<Pair<String, String>>,
    selectedKey: String,
    activeBg: Color,
    onSelect: (String) -> Unit
) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
    ) {
        Row(modifier = Modifier.padding(3.dp)) {
            options.forEach { (key, label) ->
                val selected = selectedKey == key
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(if (selected) activeBg else Color.Transparent)
                        .clickable { onSelect(key) }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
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
            CMRIconBadge(
                icon = icon,
                tint = accent,
                size = 40.dp,
                iconSize = 20.dp,
                cornerRadius = 13.dp,
                filledGradient = true
            )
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
                        CMRIconBadge(
                            icon = item.icon,
                            tint = MaterialTheme.colorScheme.primary,
                            size = 42.dp,
                            iconSize = 20.dp,
                            cornerRadius = 13.dp
                        )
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
