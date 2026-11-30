package com.example.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.CMRDefaults
import com.example.model.MainTab
import com.example.model.MusicPlayerState
import com.example.model.TrackItem
import com.example.ui.theme.*
import kotlin.math.roundToInt

@Composable
fun CMRAppLogo(
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 36.dp,
    shape: androidx.compose.ui.graphics.Shape = RoundedCornerShape(10.dp),
    elevation: androidx.compose.ui.unit.Dp = 2.dp
) {
    Surface(
        modifier = modifier.size(size),
        shape = shape,
        color = Color.White,
        shadowElevation = elevation,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.9f))
    ) {
        androidx.compose.foundation.Image(
            painter = androidx.compose.ui.res.painterResource(id = com.example.R.drawable.ic_launcher_logo),
            contentDescription = "ChronoMemo Logo",
            modifier = Modifier
                .fillMaxSize()
                .padding(size * 0.08f)
        )
    }
}

@Composable
fun CMRBrand(modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        CMRAppLogo(size = 36.dp, shape = RoundedCornerShape(10.dp))
        Text(
            text = buildAnnotatedString {
                append("chrono")
                withStyle(SpanStyle(fontWeight = FontWeight.ExtraBold)) {
                    append("memo")
                }
                withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Black)) {
                    append(".")
                }
            },
            fontSize = 18.sp,
            color = MaterialTheme.colorScheme.onBackground
        )
    }
}

@Composable
fun CMRTopBar(
    userName: String,
    userPhotoUrl: String? = null,
    unreadNotifications: Int,
    onBrandClick: () -> Unit,
    onAgentClick: () -> Unit = {},
    onNotificationClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    val initials = userName.trim().split("\\s+".toRegex())
        .mapNotNull { it.firstOrNull()?.uppercase() }
        .take(2)
        .joinToString("")
        .ifEmpty { "CM" }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(58.dp)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        CMRBrand(onClick = onBrandClick)

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                onClick = onAgentClick,
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                modifier = Modifier.testTag("top_agent_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = "Taurus AI",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Taurus",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Box {
                IconButton(
                    onClick = onNotificationClick,
                    modifier = Modifier
                        .size(44.dp)
                        .testTag("top_notification_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Notifications,
                        contentDescription = "Notifikasi",
                        tint = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(22.dp)
                    )
                }
                if (unreadNotifications > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 6.dp, end = 6.dp)
                            .defaultMinSize(minWidth = 17.dp, minHeight = 17.dp)
                            .clip(CircleShape)
                            .background(CMRDanger)
                            .padding(horizontal = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (unreadNotifications > 9) "9+" else "$unreadNotifications",
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 10.sp
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(PrimaryGradient)
                    .clickable(onClick = onProfileClick)
                    .testTag("top_profile_avatar"),
                contentAlignment = Alignment.Center
            ) {
                if (!userPhotoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = userPhotoUrl,
                        contentDescription = "Profil $userName",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        text = initials,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
fun CMRSubTopBar(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    onAgentClick: () -> Unit = {}
) {
    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .height(60.dp)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.weight(1f)
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("sub_topbar_back")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Kembali",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1
                    )
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }

            IconButton(
                onClick = onAgentClick,
                modifier = Modifier.testTag("sub_topbar_agent")
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = "Buka Taurus AI",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun CMRBottomNav(
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MainTab.entries.forEach { tab ->
                val selected = activeTab == tab
                val icon = when (tab) {
                    MainTab.Beranda -> if (selected) Icons.Filled.Home else Icons.Outlined.Home
                    MainTab.Kalender -> if (selected) Icons.Filled.CalendarMonth else Icons.Outlined.CalendarMonth
                    MainTab.Fokus -> if (selected) Icons.Filled.Timer else Icons.Outlined.Timer
                    MainTab.Kelas -> if (selected) Icons.Filled.School else Icons.Outlined.School
                    MainTab.Lainnya -> if (selected) Icons.Filled.Widgets else Icons.Outlined.Widgets
                }

                val iconScale by animateFloatAsState(
                    targetValue = if (selected) 1.12f else 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium
                    ),
                    label = "nav_icon_scale_${tab.name}"
                )
                val pillColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f) else Color.Transparent,
                    animationSpec = tween(200),
                    label = "nav_pill_color_${tab.name}"
                )
                val contentTint by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = tween(200),
                    label = "nav_tint_${tab.name}"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clickable { onSelectTab(tab) }
                        .testTag("nav_tab_${tab.name.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(pillColor)
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = tab.title,
                                tint = contentTint,
                                modifier = Modifier
                                    .size(21.dp)
                                    .scale(iconScale)
                            )
                        }
                        Text(
                            text = tab.title,
                            fontSize = 10.sp,
                            maxLines = 1,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = contentTint
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CMRMiniPlayer(
    music: MusicPlayerState,
    tracks: List<TrackItem> = emptyList(),
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onNext: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track: TrackItem? = tracks.getOrNull(music.trackIndex) ?: tracks.firstOrNull()
    if (track == null) return

    var offsetX by remember { mutableFloatStateOf(0f) }

    AnimatedVisibility(
        visible = music.isStarted,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .offset { IntOffset(offsetX.roundToInt(), 0) }
                .draggable(
                    state = rememberDraggableState { delta ->
                        offsetX += delta
                    },
                    orientation = Orientation.Horizontal,
                    onDragStopped = {
                        if (kotlin.math.abs(offsetX) > 200f) {
                            onDismiss()
                        }
                        offsetX = 0f
                    }
                )
                .shadow(12.dp, RoundedCornerShape(16.dp))
                .clip(RoundedCornerShape(16.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                .testTag("mini_player_container")
        ) {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable(onClick = onOpen),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(trackCoverBrush(track.color)),
                            contentAlignment = Alignment.Center
                        ) {
                            Crossfade(
                                targetState = music.isPlaying,
                                animationSpec = tween(220),
                                label = "mini_player_cover_state"
                            ) { playing ->
                                if (playing) {
                                    MiniEqualizerBars()
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.MusicNote,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = track.title,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "${track.artist} · ${CMRDefaults.formatSecondsToTime(music.seekSeconds)}",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                maxLines = 1,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        IconButton(
                            onClick = onToggle,
                            modifier = Modifier
                                .size(44.dp)
                                .testTag("mini_player_play_pause")
                        ) {
                            Icon(
                                imageVector = if (music.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (music.isPlaying) "Jeda" else "Putar",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        IconButton(
                            onClick = onNext,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("mini_player_next")
                        ) {
                            Icon(
                                imageVector = Icons.Default.SkipNext,
                                contentDescription = "Lagu berikutnya",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                // Seek bar line
                val targetProgress = if (track.duration > 0) {
                    (music.seekSeconds.toFloat() / track.duration.toFloat()).coerceIn(0f, 1f)
                } else 0f
                val animatedProgress by animateFloatAsState(
                    targetValue = targetProgress,
                    animationSpec = tween(durationMillis = 300),
                    label = "mini_player_seek"
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(3.dp)
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(fraction = animatedProgress)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniEqualizerBars(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "mini_equalizer")
    val bar1 by infiniteTransition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 440, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq_bar_1"
    )
    val bar2 by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 360, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq_bar_2"
    )
    val bar3 by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.90f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq_bar_3"
    )

    Row(
        modifier = modifier.height(16.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        listOf(bar1, bar2, bar3).forEach { fraction ->
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight(fraction.coerceIn(0.2f, 1f))
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color.White)
            )
        }
    }
}

@Composable
fun CMRFab(
    hasActivePlayer: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FloatingActionButton(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        containerColor = CMRPrimary,
        contentColor = Color.White,
        elevation = FloatingActionButtonDefaults.elevation(8.dp),
        modifier = modifier
            .testTag("cmr_fab_quick_add")
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = "Tambah cepat",
            modifier = Modifier.size(28.dp)
        )
    }
}

@Composable
fun CMRToastBar(
    message: String,
    undo: (() -> Unit)?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .shadow(10.dp, RoundedCornerShape(14.dp)),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF1E2640),
        contentColor = Color.White
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = message,
                fontSize = 13.sp,
                color = Color.White,
                modifier = Modifier.weight(1f)
            )
            if (undo != null) {
                TextButton(
                    onClick = {
                        undo()
                        onDismiss()
                    },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "Urungkan",
                        color = DarkPrimary,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

data class SessionTutorialInfo(
    val sessionKey: String,
    val title: String,
    val subtitle: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val accentColor: Color,
    val tips: List<Pair<String, String>>
)

val AllSessionTutorials = listOf(
    SessionTutorialInfo(
        sessionKey = "home",
        title = "Beranda & Ritme Harian",
        subtitle = "Ringkasan produktivitas, tugas, dan agenda harianmu",
        icon = Icons.Default.Dashboard,
        accentColor = CMRPrimary,
        tips = listOf(
            "Ringkasan Ritme Hari Ini" to "Pantau jumlah tugas yang telah diselesaikan, total menit fokus belajar, dan jadwal tidur teraturmu.",
            "Taurus · Asisten AI Agenda" to "Tekan banner Taurus AI di bagian atas untuk merencanakan harimu dalam sekejap bersama kecerdasan Gemini.",
            "Tombol Tambah Cepat (+)" to "Gunakan tombol mengambang (+) di kanan bawah untuk membuat agenda, tugas, atau catatan baru."
        )
    ),
    SessionTutorialInfo(
        sessionKey = "calendar",
        title = "Kalender & Agenda",
        subtitle = "Jadwalkan kegiatan dan pantau kalender lengkap",
        icon = Icons.Default.CalendarMonth,
        accentColor = CMRTeal,
        tips = listOf(
            "Pilihan Mode Tampilan" to "Beralih dengan mudah antara tampilan Hari, Minggu, Bulan, atau Agenda ringkas di bilah atas.",
            "Pilih Tanggal Kegiatan" to "Ketuk tanggal pada kalender untuk melihat seluruh agenda dan tugas yang dijadwalkan.",
            "Sinkronisasi Waktu Otomatis" to "Jadwal kelas, sesi belajar Pomodoro, dan waktu tidur otomatis ditampilkan di sini."
        )
    ),
    SessionTutorialInfo(
        sessionKey = "classes",
        title = "Kelas & Kolaborasi",
        subtitle = "Ruang belajar bersama untuk berbagi jadwal dan materi",
        icon = Icons.Default.School,
        accentColor = Color(0xFF6366F1),
        tips = listOf(
            "Gabung atau Buat Kelas" to "Gunakan kode kelas temanmu untuk bergabung, atau buat kelas baru untuk kelompok belajarmu.",
            "Saling Berbagi Jadwal & Tugas" to "Semua anggota kelas bebas mengunggah jadwal pelajaran dan membagikan tugas bersama.",
            "Tandai Tugas Selesai" to "Cukup satu sentuhan pada tombol centang untuk menandai tugas kelas sudah kamu selesaikan."
        )
    ),
    SessionTutorialInfo(
        sessionKey = "agent",
        title = "Taurus · Asisten AI Agenda",
        subtitle = "Atur jadwal dan to-do list lewat obrolan cerdas Gemini",
        icon = Icons.Default.AutoAwesome,
        accentColor = Color(0xFF8B5CF6),
        tips = listOf(
            "Tuliskan Jadwalmu" to "Ketik bahasa santai ke Taurus (contoh: 'Besok jam 9 kuliah matematika dan sore ada tugas biologi').",
            "Ekstraksi Jadwal Otomatis" to "Taurus akan merapikan waktu, kategori, serta membagi kegiatan menjadi agenda kalender dan tugas.",
            "1-Klik Terapkan Jadwal" to "Tekan 'Terapkan ke Jadwal Saya' untuk memasukkan seluruh agenda langsung ke Kalender & Tugasmu."
        )
    ),
    SessionTutorialInfo(
        sessionKey = "notes",
        title = "Catatan Cerdas",
        subtitle = "Simpan ringkasan materi belajar dan ide kreatif",
        icon = Icons.Default.EditNote,
        accentColor = Color(0xFFEC4899),
        tips = listOf(
            "Buat Catatan Baru" to "Tekan tombol '+ Catatan baru' untuk mulai menulis ringkasan pelajaran atau ide harian.",
            "Sematkan (Pin) Catatan" to "Gunakan ikon pin agar catatan penting selalu berada di urutan paling atas.",
            "Kode Warna Kategori" to "Pilih warna kartu catatan (Mint, Peach, Lavender, Sky) untuk membedakan kategori secara visual."
        )
    ),
    SessionTutorialInfo(
        sessionKey = "music",
        title = "Pemutar Musik Fokus",
        subtitle = "Dengarkan musik favorit dari penyimpanan lokal perangkat",
        icon = Icons.Default.Headphones,
        accentColor = Color(0xFF10B981),
        tips = listOf(
            "Pindai Folder Musik" to "Tekan 'Pilih Folder & Scan Musik' untuk memilih folder audio (Download/Music) di perangkatmu.",
            "Putar Musik Offline" to "Semua lagu hasil scan bisa langsung dinikmati tanpa sambungan internet dan tanpa kuota.",
            "Mini Player Melayang" to "Musik tetap dapat berjalan di latar belakang saat kamu berpindah ke menu lain."
        )
    ),
    SessionTutorialInfo(
        sessionKey = "tasks",
        title = "Daftar Tugas (To-Do)",
        subtitle = "Prioritaskan kewajiban dan pantau progres harian",
        icon = Icons.Default.CheckCircle,
        accentColor = Color(0xFFF59E0B),
        tips = listOf(
            "Tingkat Prioritas" to "Tentukan prioritas Tinggi, Sedang, atau Rendah untuk memudahkan fokus harianmu.",
            "Tandai Selesai" to "Centang tugas saat selesai untuk meningkatkan skor ritme produktivitas harianmu.",
            "Tautkan dari Catatan" to "Kamu juga bisa membuat tugas to-do secara praktis langsung dari catatan materi yang ada."
        )
    ),
    SessionTutorialInfo(
        sessionKey = "study",
        title = "Jam Belajar (Pomodoro)",
        subtitle = "Maksimalkan fokus belajar dengan teknik interval waktu",
        icon = Icons.Default.Timer,
        accentColor = Color(0xFF3B82F6),
        tips = listOf(
            "Fokus 25 Menit" to "Nyalakan timer Pomodoro untuk berkonsentrasi penuh tanpa gangguan.",
            "Istirahat 5 Menit" to "Ambil jeda istirahat singkat setelah sesi selesai agar pikiran tetap segar.",
            "Riwayat Sesi Belajar" to "Setiap sesi belajar akan otomatis dicatat ke dalam statistik mingguanmu."
        )
    ),
    SessionTutorialInfo(
        sessionKey = "sleep",
        title = "Jadwal & Kualitas Tidur",
        subtitle = "Jaga konsistensi istirahat agar tubuh selalu fit",
        icon = Icons.Default.Bedtime,
        accentColor = Color(0xFF6366F1),
        tips = listOf(
            "Target Jam Tidur & Bangun" to "Atur waktu tidur, bangun, dan hari aktif sesuai rutinitas istirahatmu.",
            "Notifikasi Pengingat Otomatis" to "Kamu akan mendapat notifikasi saat waktunya tidur dan saat waktunya bangun.",
            "Catat Pendapat Tidurmu" to "Ketuk notifikasi bangun untuk langsung mengisi rating kualitas tidurmu (1–5)."
        )
    )
)

@Composable
fun SessionTutorialCard(
    sessionKey: String,
    seenTutorials: List<String>,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    customInfo: SessionTutorialInfo? = null
) {
    val info = customInfo ?: AllSessionTutorials.find { it.sessionKey == sessionKey } ?: return
    val isSeen = seenTutorials.contains(sessionKey)

    AnimatedVisibility(
        visible = !isSeen,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            border = BorderStroke(1.dp, info.accentColor.copy(alpha = 0.4f))
        ) {
            Column(
                modifier = Modifier
                    .padding(14.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(info.accentColor.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = info.icon,
                                contentDescription = null,
                                tint = info.accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = info.title,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Surface(
                                    shape = RoundedCornerShape(4.dp),
                                    color = info.accentColor.copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = "Petunjuk Sesi",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = info.accentColor,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.5.dp)
                                    )
                                }
                            }
                            Text(
                                text = info.subtitle,
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Tutup petunjuk",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(start = 2.dp)
                ) {
                    info.tips.forEachIndexed { index, (pointTitle, pointDesc) ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = "${index + 1}.",
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.5.sp,
                                color = info.accentColor
                            )
                            Column {
                                Text(
                                    text = pointTitle,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = pointDesc,
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 15.sp
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "💡 Petunjuk sesi tampil sekali. Bisa dibaca lagi di Menu Lainnya.",
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f).padding(end = 8.dp)
                    )
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = info.accentColor),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.height(30.dp)
                    ) {
                        Icon(
                            Icons.Default.Check,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = Color.White
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Mengerti",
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
