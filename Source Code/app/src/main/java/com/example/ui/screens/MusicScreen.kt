package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CMRDefaults
import com.example.model.CMRState
import com.example.model.SheetType
import com.example.ui.components.*
import com.example.ui.i18n.tr
import com.example.ui.theme.*
import com.example.viewmodel.CMRViewModel

private data class CuratedFocusStream(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val colorKey: String,
    val streamUrl: String,
    val icon: ImageVector,
    val durationSec: Int = 3600
)

private val CuratedFocusStreams = listOf(
    CuratedFocusStream(
        id = "groove_salad",
        title = "Groove Salad Chill",
        subtitle = "SomaFM · Ambient Lo-Fi",
        category = "Lo-Fi",
        colorKey = "lilac",
        streamUrl = "https://ice1.somafm.com/groovesalad-128-mp3",
        icon = Icons.Default.Headphones
    ),
    CuratedFocusStream(
        id = "drone_zone",
        title = "Deep Focus Drift",
        subtitle = "SomaFM · Atmospheric Study",
        category = "Ambient",
        colorKey = "blue",
        streamUrl = "https://ice1.somafm.com/dronezone-128-mp3",
        icon = Icons.Default.AutoAwesome
    ),
    CuratedFocusStream(
        id = "lush_chill",
        title = "Warm Cafe Acoustics",
        subtitle = "SomaFM · Soft Chillout",
        category = "Kafe",
        colorKey = "peach",
        streamUrl = "https://ice1.somafm.com/lush-128-mp3",
        icon = Icons.Default.LocalCafe
    ),
    CuratedFocusStream(
        id = "fluid_beats",
        title = "Instrumental Beats",
        subtitle = "SomaFM · Study Flow",
        category = "Lo-Fi",
        colorKey = "sage",
        streamUrl = "https://ice1.somafm.com/fluid-128-mp3",
        icon = Icons.Default.GraphicEq
    ),
    CuratedFocusStream(
        id = "deepspace_one",
        title = "Night Coding Space",
        subtitle = "SomaFM · Deep Ambient",
        category = "Ambient",
        colorKey = "blue",
        streamUrl = "https://ice1.somafm.com/deepspaceone-128-mp3",
        icon = Icons.Default.NightsStay
    ),
    CuratedFocusStream(
        id = "classical_piano",
        title = "Gentle Study Piano",
        subtitle = "SomaFM · Calm Classics",
        category = "Piano",
        colorKey = "peach",
        streamUrl = "https://ice1.somafm.com/groovesaladclassic-128-mp3",
        icon = Icons.Default.Piano
    )
)

/**
 * Metrolist-inspired Material 3 Expressive Music Hub:
 * Combines Speed-Dial Online Focus Radio Streams, direct custom audio stream URLs,
 * and local device audio folder/file library with seamless expanded player handoff.
 */
@Composable
fun MusicScreen(
    state: CMRState,
    viewModel: CMRViewModel,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background == DarkBg
    val activePillBg = cmrActivePillContainerColor()
    val primaryAccent = cmrPrimaryAccent()
    val mintAccent = cmrMintAccent()

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) viewModel.scanFolderForMusic(uri)
    }

    val filePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) viewModel.addAudioFiles(uris)
    }

    var activeSection by remember { mutableIntStateOf(0) } // 0 = Jelajah (Metrolist Speed-Dial), 1 = Pustaka
    var selectedCategory by remember { mutableStateOf("Semua") }
    var searchQuery by remember { mutableStateOf("") }
    var showResetDialog by remember { mutableStateOf(false) }
    var showAddStreamDialog by remember { mutableStateOf(false) }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text(tr("Kosongkan Pustaka?", "Clear Library?"), fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    tr(
                        "Semua lagu & stream akan dihapus dari daftar putar aplikasi. File asli di perangkatmu tetap aman.",
                        "All tracks and streams will be cleared from the app playlist. Original local files remain safe."
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearPlaylist()
                        showResetDialog = false
                    }
                ) {
                    Text(tr("Ya, Kosongkan", "Yes, Clear"), color = cmrDangerAccent(), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) { Text(tr("Batal", "Cancel")) }
            }
        )
    }

    if (showAddStreamDialog) {
        var urlInput by remember { mutableStateOf("") }
        var titleInput by remember { mutableStateOf("") }
        var artistInput by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddStreamDialog = false },
            shape = RoundedCornerShape(26.dp),
            title = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.WifiTethering, contentDescription = null, tint = primaryAccent)
                    Text(tr("Tambah Stream Online", "Add Online Stream"), fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = tr(
                            "Tempel link audio langsung (.mp3, .m4a, atau radio stream HTTPS) untuk diputar di pemutar.",
                            "Paste a direct audio or HTTPS radio stream URL (.mp3, .m4a, etc.) to stream in the player."
                        ),
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = urlInput,
                        onValueChange = { urlInput = it },
                        label = { Text("URL Audio / Stream (https://...)") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = titleInput,
                        onValueChange = { titleInput = it },
                        label = { Text(tr("Judul Lagu / Channel", "Track / Channel Title")) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = artistInput,
                        onValueChange = { artistInput = it },
                        label = { Text(tr("Artis / Sumber (Opsional)", "Artist / Source (Optional)")) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleaned = urlInput.trim()
                        if (cleaned.startsWith("http://", true) || cleaned.startsWith("https://", true)) {
                            viewModel.playOnlineStreamTrack(
                                title = titleInput.ifBlank { "Online Focus Stream" },
                                artist = artistInput.ifBlank { "Direct Stream" },
                                streamUrl = cleaned,
                                color = "lilac"
                            )
                            showAddStreamDialog = false
                            viewModel.openSheet(SheetType.Player)
                        } else {
                            viewModel.showToast("URL harus diawali http:// atau https://")
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = activePillBg, contentColor = Color.White)
                ) {
                    Text(tr("Putar & Simpan", "Play & Save"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddStreamDialog = false }) { Text(tr("Batal", "Cancel")) }
            }
        )
    }

    val currentTrack = state.tracks.getOrNull(state.music.trackIndex) ?: state.tracks.firstOrNull()
    val filteredStreams = remember(selectedCategory, searchQuery) {
        CuratedFocusStreams.filter { item ->
            val catOk = selectedCategory == "Semua" || item.category.equals(selectedCategory, ignoreCase = true)
            val qOk = searchQuery.isBlank() ||
                item.title.contains(searchQuery, ignoreCase = true) ||
                item.subtitle.contains(searchQuery, ignoreCase = true)
            catOk && qOk
        }
    }
    val filteredLibrary = remember(state.tracks, searchQuery) {
        state.tracks.mapIndexed { idx, t -> idx to t }.filter { (_, t) ->
            searchQuery.isBlank() ||
                t.title.contains(searchQuery, ignoreCase = true) ||
                t.artist.contains(searchQuery, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("music_screen_scroll"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Metrolist Expressive Now-Playing Hero Card
        item {
            val heroBrush = if (isDark) {
                Brush.linearGradient(listOf(Color(0xFF212854), Color(0xFF2F235C), Color(0xFF1A2B4C)))
            } else {
                Brush.linearGradient(listOf(Color(0xFFECEFFF), Color(0xFFE7F5FF), Color(0xFFF5ECFF)))
            }
            val inkPrimary = if (isDark) Color.White else CMRObsidian
            val inkMuted = if (isDark) Color.White.copy(alpha = 0.76f) else CMRObsidian.copy(alpha = 0.66f)

            Surface(
                onClick = { if (currentTrack != null) viewModel.openSheet(SheetType.Player) },
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.2.dp, if (isDark) Color.White.copy(alpha = 0.14f) else Color.White),
                shadowElevation = if (isDark) 2.dp else 5.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(heroBrush)
                ) {
                    Canvas(modifier = Modifier.matchParentSize()) {
                        drawCircle(
                            color = (if (isDark) CMRPrimaryLight else Color.White).copy(alpha = if (isDark) 0.16f else 0.55f),
                            radius = size.width * 0.34f,
                            center = Offset(size.width * 0.90f, size.height * 0.14f)
                        )
                    }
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
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (state.music.isPlaying) mintAccent else primaryAccent.copy(alpha = 0.55f))
                                )
                                Text(
                                    text = if (state.music.isPlaying) tr("SEDANG DIPUTAR", "NOW PLAYING") else tr("PEMUTAR MUSIK FOKUS", "FOCUS MUSIC PLAYER"),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.sp,
                                    color = if (state.music.isPlaying) mintAccent else primaryAccent
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (isDark) Color.White.copy(alpha = 0.12f) else Color.White.copy(alpha = 0.85f)
                            ) {
                                Text(
                                    text = if (currentTrack?.isLocal == false) tr("Stream Online", "Online Stream")
                                    else "${state.tracks.size} ${tr("Lagu", "Tracks")}",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = inkPrimary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(trackCoverBrush(currentTrack?.color ?: "lilac")),
                                contentAlignment = Alignment.Center
                            ) {
                                if (state.music.isPlaying) {
                                    MiniEqualizerBars()
                                } else {
                                    CapybaraMascot(mood = CapybaraMood.FOCUS_MUSIC, size = 54.dp, animated = false)
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = currentTrack?.title ?: tr("Pilih Radio Fokus atau Lagu Lokal", "Pick a Focus Stream or Local Track"),
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = inkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = currentTrack?.artist ?: tr("Putar stream online bebas iklan atau impor MP3", "Stream ad-free focus radio or import local audio"),
                                    fontSize = 12.sp,
                                    color = inkMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (currentTrack != null) {
                                Button(
                                    onClick = {
                                        if (!state.music.isPlaying) {
                                            if (state.music.isStarted) viewModel.togglePlayPause()
                                            else viewModel.playTrack(state.music.trackIndex)
                                        }
                                        viewModel.openSheet(SheetType.Player)
                                    },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = activePillBg, contentColor = Color.White),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = if (state.music.isPlaying) Icons.Default.GraphicEq else Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (state.music.isPlaying) tr("Buka Pemutar Penuh", "Open Full Player") else tr("Putar Sekarang", "Play Now"),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp
                                    )
                                }
                                FilledTonalIconButton(
                                    onClick = { viewModel.nextTrack(1) },
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Icon(Icons.Default.SkipNext, contentDescription = tr("Berikutnya", "Next"))
                                }
                            } else {
                                Button(
                                    onClick = {
                                        val first = CuratedFocusStreams.first()
                                        viewModel.playOnlineStreamTrack(first.title, first.subtitle, first.streamUrl, first.colorKey)
                                        viewModel.openSheet(SheetType.Player)
                                    },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = activePillBg, contentColor = Color.White),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(tr("Putar Radio Lo-Fi", "Play Lo-Fi Radio"), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Metrolist Pill Switcher: Jelajah (Online Speed-Dial) | Pustaka (Local & Saved)
        item {
            CMRBentoCard(
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(modifier = Modifier.padding(4.dp)) {
                    listOf(
                        0 to tr("Jelajah & Stream", "Discover & Stream"),
                        1 to "${tr("Pustaka", "Library")} (${state.tracks.size})"
                    ).forEach { (idx, label) ->
                        val selected = activeSection == idx
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(CircleShape)
                                .background(if (selected) activePillBg else Color.Transparent)
                                .clickable { activeSection = idx },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // 3. Clean Search Bar
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                    Text(
                        text = if (activeSection == 0) tr("Cari channel Lo-Fi, Piano, Ambient...", "Search Lo-Fi, Piano, Ambient...")
                        else tr("Cari lagu di pustakamu...", "Search tracks in library..."),
                        fontSize = 13.sp
                    )
                },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(20.dp)) },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                    }
                },
                singleLine = true,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth()
            )
        }

        if (activeSection == 0) {
            // Mood Filter Chips (Metrolist Speed-Dial style)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Semua", "Lo-Fi", "Ambient", "Kafe", "Piano").forEach { cat ->
                        val selected = selectedCategory == cat
                        Surface(
                            onClick = { selectedCategory = cat },
                            shape = CircleShape,
                            color = if (selected) activePillBg else MaterialTheme.colorScheme.surface,
                            border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Text(
                                text = if (cat == "Semua") tr("Semua", "All") else cat,
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            // Metrolist 2-Column Expressive Speed-Dial Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr("Speed Dial · Fokus Online", "Speed Dial · Online Focus"),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold
                        )
                        TextButton(
                            onClick = { showAddStreamDialog = true },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Icon(Icons.Default.AddLink, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(tr("Link Stream", "Stream URL"), fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    filteredStreams.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { stream ->
                                val isPlayingThis = currentTrack?.uriString == stream.streamUrl && state.music.isPlaying
                                Surface(
                                    onClick = {
                                        viewModel.playOnlineStreamTrack(
                                            title = stream.title,
                                            artist = stream.subtitle,
                                            streamUrl = stream.streamUrl,
                                            color = stream.colorKey,
                                            durationSec = stream.durationSec
                                        )
                                        viewModel.openSheet(SheetType.Player)
                                    },
                                    shape = RoundedCornerShape(22.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(
                                        width = if (isPlayingThis) 1.6.dp else 1.dp,
                                        color = if (isPlayingThis) primaryAccent else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
                                    ),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(86.dp)
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(trackCoverBrush(stream.colorKey)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isPlayingThis) {
                                                MiniEqualizerBars()
                                            } else {
                                                Icon(
                                                    imageVector = stream.icon,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(34.dp)
                                                )
                                            }
                                            Surface(
                                                shape = CircleShape,
                                                color = Color.Black.copy(alpha = 0.28f),
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(7.dp)
                                            ) {
                                                Text(
                                                    text = "LIVE",
                                                    fontSize = 8.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                            Text(
                                                text = stream.title,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = stream.subtitle,
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }

            // Quick Local Audio Import Banner at bottom of Discover
            item {
                CMRBentoCard(
                    shape = RoundedCornerShape(22.dp),
                    containerColor = cmrTintedCardColor(CMRCardTone.LAVENDER),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("scan_music_card")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = primaryAccent.copy(alpha = 0.15f),
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.FolderSpecial, contentDescription = null, tint = primaryAccent, modifier = Modifier.size(20.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(tr("Punya Koleksi MP3 Lokal?", "Have Local MP3 Files?"), fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                            Text(tr("Pindai folder perangkat agar bisa diputar offline.", "Scan a device folder for offline playback."), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Surface(
                            onClick = { folderPickerLauncher.launch(null) },
                            shape = CircleShape,
                            color = activePillBg
                        ) {
                            Text(
                                text = tr("Pindai", "Scan"),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        } else {
            // LIBRARY TAB: Clean 3-Button Import Strip + Saved/Local Tracks
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { folderPickerLauncher.launch(null) },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = activePillBg, contentColor = Color.White),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("scan_folder_button")
                    ) {
                        Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(tr("Folder", "Folder"), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { filePickerLauncher.launch(arrayOf("audio/*")) },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pick_audio_button")
                    ) {
                        Icon(Icons.Default.AudioFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(tr("File", "Files"), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = { showAddStreamDialog = true },
                        shape = CircleShape,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.AddLink, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("URL", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (state.tracks.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${tr("Antrean & Pustaka", "Queue & Library")} (${filteredLibrary.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(
                            onClick = { showResetDialog = true },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                        ) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(15.dp), tint = cmrDangerAccent())
                            Spacer(Modifier.width(4.dp))
                            Text(tr("Kosongkan", "Clear"), fontSize = 11.5.sp, color = cmrDangerAccent())
                        }
                    }
                }
            }

            if (filteredLibrary.isEmpty()) {
                item {
                    CMRBentoCard(
                        shape = RoundedCornerShape(24.dp),
                        containerColor = cmrTintedCardColor(CMRCardTone.PEACH),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CapybaraMascot(mood = CapybaraMood.FOCUS_MUSIC, size = 96.dp, animated = false)
                            Text(tr("Pustaka Masih Kosong", "Library is Empty"), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text(
                                text = tr(
                                    "Putar channel di tab Jelajah atau impor file MP3 lokal dari perangkatmu.",
                                    "Play a channel in Discover or import local audio files from your device."
                                ),
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(filteredLibrary, key = { _, pair -> pair.second.id }) { _, (actualIndex, track) ->
                    val isCurrent = state.music.trackIndex == actualIndex && state.music.isStarted
                    CMRBentoCard(
                        onClick = {
                            if (isCurrent) {
                                viewModel.openSheet(SheetType.Player)
                            } else {
                                viewModel.playTrack(actualIndex)
                                viewModel.openSheet(SheetType.Player)
                            }
                        },
                        shape = RoundedCornerShape(20.dp),
                        containerColor = if (isCurrent) cmrTintedCardColor(CMRCardTone.LAVENDER) else MaterialTheme.colorScheme.surface,
                        borderColor = if (isCurrent) primaryAccent.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(trackCoverBrush(track.color)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isCurrent && state.music.isPlaying) {
                                    MiniEqualizerBars()
                                } else {
                                    Icon(
                                        imageVector = if (track.isLocal) Icons.Default.MusicNote else Icons.Default.WifiTethering,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = track.title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${track.artist} · ${if (track.isLocal) CMRDefaults.formatSecondsToTime(track.duration) else "Stream"}",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(
                                onClick = { viewModel.removeTrackAt(actualIndex) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = tr("Hapus dari antrean", "Remove from queue"),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(96.dp)) }
    }
}
