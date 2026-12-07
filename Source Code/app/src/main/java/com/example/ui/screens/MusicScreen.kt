package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CMRDefaults
import com.example.model.CMRState
import com.example.model.SheetType
import com.example.ui.components.CMRBentoCard
import com.example.ui.components.CMRCardTone
import com.example.ui.components.CapybaraMascot
import com.example.ui.components.CapybaraMood
import com.example.ui.components.cmrActivePillContainerColor
import com.example.ui.components.cmrTintedCardColor
import com.example.ui.i18n.tr
import com.example.ui.theme.CMRDanger
import com.example.ui.theme.CMRLimeMint
import com.example.ui.theme.CMRObsidian
import com.example.ui.theme.CMRPrimary
import com.example.ui.theme.ObsidianHeroGradient
import com.example.ui.theme.trackCoverBrush
import com.example.viewmodel.CMRViewModel

@Composable
fun MusicScreen(
    state: CMRState,
    viewModel: CMRViewModel,
    modifier: Modifier = Modifier
) {
    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            viewModel.scanFolderForMusic(uri)
        }
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.addAudioFiles(uris)
        }
    }

    var showResetDialog by remember { mutableStateOf(false) }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text("Kosongkan Playlist?") },
            text = { Text("Semua lagu akan dihapus dari daftar putar aplikasi. File lagu asli di perangkat Anda tidak akan terhapus.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearPlaylist()
                        showResetDialog = false
                    }
                ) {
                    Text("Ya, Kosongkan", color = CMRDanger, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text("Batal")
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("music_screen_scroll"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Card (Obsidian High-Contrast)
        item {
            val currentTrack = state.tracks.getOrNull(state.music.trackIndex) ?: state.tracks.firstOrNull()
            Surface(
                shape = RoundedCornerShape(26.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(14.dp, RoundedCornerShape(26.dp), spotColor = CMRObsidian.copy(alpha = 0.35f)),
                color = Color.Transparent
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ObsidianHeroGradient)
                        .padding(22.dp)
                ) {
                    if (currentTrack != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (state.music.isPlaying) CMRLimeMint else Color.White.copy(alpha = 0.45f))
                                    )
                                    Text(
                                        text = if (state.music.isPlaying) tr("SEDANG DIPUTAR", "NOW PLAYING") else tr("FOKUS DENGAN MUSIK", "STUDY WITH MUSIC"),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (state.music.isPlaying) CMRLimeMint else Color.White.copy(alpha = 0.8f),
                                        letterSpacing = 1.sp
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = Color.White.copy(alpha = 0.14f)
                                ) {
                                    Text(
                                        text = "${state.tracks.size} ${tr("Lagu", "Tracks")}",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                    )
                                }
                            }
                            Text(
                                text = currentTrack.title,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = currentTrack.artist,
                                fontSize = 13.sp,
                                color = Color.White.copy(alpha = 0.72f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Button(
                                onClick = {
                                    if (!state.music.isPlaying) {
                                        if (state.music.isStarted) {
                                            viewModel.togglePlayPause()
                                        } else {
                                            viewModel.playTrack(state.music.trackIndex)
                                        }
                                    }
                                    viewModel.openSheet(SheetType.Player)
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = CMRLimeMint, contentColor = CMRObsidian)
                            ) {
                                Icon(
                                    imageVector = if (state.music.isPlaying) Icons.Default.GraphicEq else Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (state.music.isPlaying) tr("Buka Pemutar", "Open Player") else tr("Putar Sekarang", "Play Now"), fontWeight = FontWeight.Bold)
                            }
                        }
                    } else {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.Start
                        ) {
                            Text(
                                text = tr("MUSIK PENGIRING BELAJAR", "STUDY SOUNDTRACK"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = CMRLimeMint,
                                letterSpacing = 1.sp
                            )
                            Text(
                                text = tr("Belum Ada Musik", "No Music Yet"),
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = tr(
                                    "Pindai folder download atau pilih file lagu dari memori HP Anda untuk memutar musik saat belajar di Pomodoro.",
                                    "Scan a folder or pick local audio files from your device to play while studying with Pomodoro."
                                ),
                                fontSize = 13.sp,
                                color = Color.White.copy(alpha = 0.76f)
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.padding(top = 4.dp)
                            ) {
                                Button(
                                    onClick = { folderPickerLauncher.launch(null) },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = CMRLimeMint, contentColor = CMRObsidian)
                                ) {
                                    Icon(Icons.Default.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(tr("Pindai Folder", "Scan Folder"), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                                OutlinedButton(
                                    onClick = { filePickerLauncher.launch(arrayOf("audio/*")) },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.45f))
                                ) {
                                    Icon(Icons.Default.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(tr("Pilih File", "Pick Files"), fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Folder & File Import Card (Bright Lavender Pastel)
        item {
            CMRBentoCard(
                shape = RoundedCornerShape(22.dp),
                containerColor = cmrTintedCardColor(CMRCardTone.LAVENDER),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("scan_music_card")
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(CMRPrimary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.FolderSpecial,
                                contentDescription = null,
                                tint = CMRPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tr("Scan & Masukkan Musik", "Scan & Import Music"), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(
                                text = tr(
                                    "Pilih folder apapun yang berisi lagu lokal untuk dimasukkan ke pemutar.",
                                    "Choose any folder with local audio files to load into your playlist."
                                ),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { folderPickerLauncher.launch(null) },
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1.3f)
                                .height(46.dp)
                                .testTag("scan_folder_button"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = cmrActivePillContainerColor(),
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr("Pindai Folder", "Scan Folder"), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        OutlinedButton(
                            onClick = { filePickerLauncher.launch(arrayOf("audio/*")) },
                            shape = CircleShape,
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .testTag("pick_audio_button")
                        ) {
                            Icon(Icons.Default.AudioFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(tr("Pilih File", "Pick Files"), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Playlist Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${tr("Daftar Lagu", "Playlist")} (${state.tracks.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (state.tracks.isNotEmpty()) {
                    TextButton(
                        onClick = { showResetDialog = true },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp), tint = CMRDanger)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(tr("Kosongkan", "Clear"), fontSize = 12.sp, color = CMRDanger)
                    }
                }
            }
        }

        if (state.tracks.isEmpty()) {
            item {
                CMRBentoCard(
                    shape = RoundedCornerShape(24.dp),
                    containerColor = cmrTintedCardColor(CMRCardTone.PEACH),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 26.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CapybaraMascot(
                            mood = CapybaraMood.FOCUS_MUSIC,
                            size = 114.dp
                        )
                        Text(tr("Playlist Masih Kosong", "Playlist is Empty"), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(
                            text = tr(
                                "Tekan 'Pindai Folder' atau 'Pilih File' di atas untuk memasukkan musik dari perangkat Anda.",
                                "Tap 'Scan Folder' or 'Pick Files' above to import music from your device."
                            ),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        itemsIndexed(state.tracks, key = { _, track -> track.id }) { actualIndex, track ->
            val isCurrent = state.music.trackIndex == actualIndex && state.music.isStarted

            CMRBentoCard(
                onClick = {
                    if (isCurrent) {
                        viewModel.togglePlayPause()
                    } else if (actualIndex >= 0) {
                        viewModel.playTrack(actualIndex)
                    }
                },
                shape = RoundedCornerShape(20.dp),
                containerColor = if (isCurrent) CMRPrimary.copy(alpha = 0.08f) else MaterialTheme.colorScheme.surface,
                borderColor = if (isCurrent) CMRPrimary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("track_item_${track.id}")
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(trackCoverBrush(track.color)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (track.isLocal) Icons.Default.Audiotrack else Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${track.artist} · ${CMRDefaults.formatSecondsToTime(track.duration)}",
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = { viewModel.removeTrack(track.id) },
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "Hapus lagu",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    IconButton(
                        onClick = {
                            if (isCurrent) {
                                viewModel.togglePlayPause()
                            } else if (actualIndex >= 0) {
                                viewModel.playTrack(actualIndex)
                            }
                        },
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = if (isCurrent && state.music.isPlaying) Icons.Default.PauseCircleFilled else Icons.Default.PlayCircleFilled,
                            contentDescription = if (isCurrent && state.music.isPlaying) "Jeda" else "Putar",
                            tint = if (isCurrent) cmrActivePillContainerColor() else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(96.dp))
        }
    }
}
