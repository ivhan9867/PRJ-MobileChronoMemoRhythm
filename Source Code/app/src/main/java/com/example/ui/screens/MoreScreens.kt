package com.example.ui.screens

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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.CMRState
import com.example.model.SubRoute
import com.example.ui.components.AllSessionTutorials
import com.example.ui.components.CMRBentoCard
import com.example.ui.components.CapybaraMascot
import com.example.ui.components.CapybaraMood
import com.example.ui.components.cmrActivePillContainerColor
import com.example.ui.i18n.tr
import com.example.ui.theme.CMRObsidian
import com.example.ui.theme.CMRPrimary
import com.example.ui.theme.DarkBg
import com.example.ui.theme.PrimaryGradient
import com.example.viewmodel.CMRViewModel

@Composable
fun MoreScreen(
    state: CMRState,
    viewModel: CMRViewModel,
    modifier: Modifier = Modifier
) {
    val initials = state.userName.trim().split("\\s+".toRegex())
        .mapNotNull { it.firstOrNull()?.uppercase() }
        .take(2)
        .joinToString("")
        .ifEmpty { "CM" }

    val track = state.tracks.getOrNull(state.music.trackIndex) ?: state.tracks.firstOrNull()
    var showTutorialCenter by remember { mutableStateOf(false) }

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
                    text = tr("Lainnya", "More"),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = tr("Capi AI, catatan, pemulihan ritme, dan pengaturan.", "Capi AI, notes, rhythm recovery, and settings."),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Profile card
        item {
            CMRBentoCard(
                onClick = { viewModel.navigateToSub(SubRoute.Profil) },
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (!state.userPhotoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = state.userPhotoUrl,
                            contentDescription = "Foto Profil ${state.userName}",
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .background(PrimaryGradient),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initials,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(state.userName, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            text = state.userEmail ?: "Profil, Cloud Sync & Gemini API Key",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Featured Capi AI Assistant Banner in Menu Pilihan (Bright Pastel Hero)
        item {
            val isDark = MaterialTheme.colorScheme.background == DarkBg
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
                color = Color.Transparent,
                border = BorderStroke(
                    1.dp,
                    if (isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.90f)
                ),
                shadowElevation = if (isDark) 4.dp else 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("more_capi_ai_card")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(bannerBrush)
                        .padding(18.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(if (isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.85f)),
                            contentAlignment = Alignment.Center
                        ) {
                            CapybaraMascot(
                                mood = CapybaraMood.HERO_WAVE,
                                size = 52.dp
                            )
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(
                                text = tr("Capi AI", "Capi AI"),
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

        // Knowledge & Notes group
        item {
            MenuGroupCard(
                title = tr("CATATAN & PENGETAHUAN", "NOTES & KNOWLEDGE"),
                items = listOf(
                    MenuItemData(
                        tr("Catatan", "Notes"),
                        "${state.notes.size} ${tr("catatan multimedia & tautan", "multimedia notes & links")}",
                        Icons.Default.EditNote
                    ) {
                        viewModel.navigateToSub(SubRoute.Catatan)
                    }
                )
            )
        }

        // Rhythm & Recovery group
        item {
            MenuGroupCard(
                title = tr("RITME & PEMULIHAN", "RHYTHM & RECOVERY"),
                items = listOf(
                    MenuItemData(
                        tr("Air Minum", "Drink"),
                        "${state.waterMlToday} / ${state.waterGoalMl} ml · ${tr("target & tren 7 hari", "goal & 7-day trends")}",
                        Icons.Default.WaterDrop
                    ) {
                        viewModel.navigateToSub(SubRoute.Hidrasi)
                    },
                    MenuItemData(
                        tr("Jadwal Ibadah", "Prayer Times"),
                        "${state.prayerCity} · ${tr("otomatis sesuai lokasi", "synced to your location")}",
                        Icons.Default.Mosque
                    ) {
                        viewModel.navigateToSub(SubRoute.Ibadah)
                    },
                    MenuItemData(
                        tr("Musik Fokus", "Focus Music"),
                        if (state.music.isStarted && track != null) track.title
                        else if (state.tracks.isNotEmpty()) "${state.tracks.size} ${tr("lagu siap diputar", "tracks ready to play")}"
                        else tr("Pindai & putar musik lokal", "Scan & play local study music"),
                        Icons.Default.Headphones
                    ) {
                        viewModel.navigateToSub(SubRoute.Musik)
                    },
                    MenuItemData(
                        tr("Jam Tidur", "Sleep Rhythm"),
                        "${tr("Jadwal", "Schedule")} ${state.sleepSchedule.bedtime} – ${state.sleepSchedule.wakeTime} & ${tr("log kualitas", "quality log")}",
                        Icons.Default.NightsStay
                    ) {
                        viewModel.navigateToSub(SubRoute.JamTidur)
                    }
                )
            )
        }

        // Help & Settings group
        item {
            MenuGroupCard(
                title = tr("PENGATURAN & PANDUAN", "SETTINGS & GUIDE"),
                items = listOf(
                    MenuItemData(
                        tr("Profil & Pengaturan", "Profile & Settings"),
                        tr("Bahasa ID/EN, Akun Google, Sholat, Tema & API Key", "Language ID/EN, Google, Prayer, Theme & API Key"),
                        Icons.Default.Settings
                    ) {
                        viewModel.navigateToSub(SubRoute.Profil)
                    },
                    MenuItemData(
                        tr("Pusat Panduan & Tutorial", "Guide & Tutorial Center"),
                        tr("Buka petunjuk lengkap semua fitur kapan saja", "Open full guides for every feature anytime"),
                        Icons.AutoMirrored.Filled.MenuBook
                    ) {
                        showTutorialCenter = true
                    },
                    MenuItemData(
                        tr("Panduan Onboarding Aplikasi", "Replay App Onboarding"),
                        tr("Lihat kembali pengenalan fitur utama ChronoMemo", "Revisit ChronoMemo's core feature intro"),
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
