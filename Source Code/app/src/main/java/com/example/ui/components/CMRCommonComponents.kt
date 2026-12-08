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
import com.example.ui.i18n.CMRLang
import com.example.ui.i18n.LocalAppLanguage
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
            contentDescription = "Capydence Logo",
            modifier = Modifier
                .fillMaxSize()
                .padding(size * 0.08f)
        )
    }
}

@Composable
fun CMRBrand(modifier: Modifier = Modifier, onClick: () -> Unit = {}) {
    val lang = LocalAppLanguage.current
    val greeting = remember(lang) {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        when (hour) {
            in 4..10 -> if (lang == "en") "Good morning" else "Selamat pagi"
            in 11..14 -> if (lang == "en") "Good afternoon" else "Selamat siang"
            in 15..17 -> if (lang == "en") "Good afternoon" else "Selamat sore"
            else -> if (lang == "en") "Good evening" else "Selamat malam"
        }
    }
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 2.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        CMRAppLogo(size = 32.dp, shape = CircleShape, elevation = 2.dp)
        Text(
            text = greeting,
            fontSize = 15.5.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1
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
    val initials = remember(userName) {
        userName.trim().split("\\s+".toRegex())
            .mapNotNull { it.firstOrNull()?.uppercase() }
            .take(2)
            .joinToString("")
            .ifEmpty { "CM" }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(54.dp)
            .padding(horizontal = 20.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.End
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Crisp circular white notification button (uncluttered header)
            Box {
                Surface(
                    onClick = onNotificationClick,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("top_notification_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Notifications,
                            contentDescription = "Notifikasi",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (unreadNotifications > 0) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .offset(x = 2.dp, y = (-2).dp)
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
                            fontWeight = FontWeight.Bold,
                            lineHeight = 10.sp
                        )
                    }
                }
            }

            // Profile avatar with clean luminous ring
            Surface(
                onClick = onProfileClick,
                shape = CircleShape,
                color = Color.Transparent,
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("top_profile_avatar")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(PrimaryGradient),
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
}

@Composable
fun CMRSubTopBar(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    onAgentClick: () -> Unit = {}
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .height(60.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            onClick = onBack,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
            shadowElevation = 2.dp,
            modifier = Modifier
                .size(40.dp)
                .testTag("sub_topbar_back")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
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
}

@Composable
fun CMRBottomNav(
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val activePillBg = cmrActivePillContainerColor()

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(14.dp, RoundedCornerShape(32.dp)),
            shape = RoundedCornerShape(32.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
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
                        targetValue = if (selected) 1.08f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "nav_icon_scale_${tab.name}"
                    )
                    val pillBg by animateColorAsState(
                        targetValue = if (selected) activePillBg else Color.Transparent,
                        animationSpec = tween(220),
                        label = "nav_pill_bg_${tab.name}"
                    )
                    val contentTint by animateColorAsState(
                        targetValue = if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                        animationSpec = tween(220),
                        label = "nav_tint_${tab.name}"
                    )

                    val lang = LocalAppLanguage.current
                    val tabLabel = CMRLang.tabTitle(tab, lang)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(26.dp))
                            .background(pillBg)
                            .clickable { onSelectTab(tab) }
                            .testTag("nav_tab_${tab.name.lowercase()}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = tabLabel,
                                tint = contentTint,
                                modifier = Modifier
                                    .size(20.dp)
                                    .scale(iconScale)
                            )
                            Text(
                                text = tabLabel,
                                fontSize = 9.5.sp,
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
fun MiniEqualizerBars(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "mini_equalizer")
    val bar1State = infiniteTransition.animateFloat(
        initialValue = 0.28f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 440, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq_bar_1"
    )
    val bar2State = infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 360, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq_bar_2"
    )
    val bar3State = infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.90f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eq_bar_3"
    )

    // Draw-phase only Canvas equalizer (0 layout/composition passes per second!)
    androidx.compose.foundation.Canvas(
        modifier = modifier
            .width(15.dp)
            .height(16.dp)
    ) {
        val barW = 3.dp.toPx()
        val gap = 3.dp.toPx()
        val r = 1.5.dp.toPx()
        val h = size.height
        val f1 = bar1State.value.coerceIn(0.2f, 1f)
        val f2 = bar2State.value.coerceIn(0.2f, 1f)
        val f3 = bar3State.value.coerceIn(0.2f, 1f)

        drawRoundRect(Color.White, androidx.compose.ui.geometry.Offset(0f, h * (1f - f1)), androidx.compose.ui.geometry.Size(barW, h * f1), androidx.compose.ui.geometry.CornerRadius(r, r))
        drawRoundRect(Color.White, androidx.compose.ui.geometry.Offset(barW + gap, h * (1f - f2)), androidx.compose.ui.geometry.Size(barW, h * f2), androidx.compose.ui.geometry.CornerRadius(r, r))
        drawRoundRect(Color.White, androidx.compose.ui.geometry.Offset((barW + gap) * 2f, h * (1f - f3)), androidx.compose.ui.geometry.Size(barW, h * f3), androidx.compose.ui.geometry.CornerRadius(r, r))
    }
}

@Composable
fun CMRFab(
    hasActivePlayer: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val fabBg = cmrActivePillContainerColor()
    FloatingActionButton(
        onClick = onClick,
        shape = CircleShape,
        containerColor = fabBg,
        contentColor = Color.White,
        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 8.dp),
        modifier = modifier
            .size(56.dp)
            .testTag("cmr_fab_quick_add")
    ) {
        Icon(
            imageVector = Icons.Default.Add,
            contentDescription = "Tambah cepat",
            modifier = Modifier.size(26.dp)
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
    val isDarkToast = MaterialTheme.colorScheme.background == DarkBg
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .shadow(10.dp, RoundedCornerShape(16.dp), spotColor = CMRPrimary.copy(alpha = 0.25f)),
        shape = RoundedCornerShape(16.dp),
        color = if (isDarkToast) Color(0xFF242D54) else Color(0xFF3944BC),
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
            "Ringkasan Ritme Hari Ini" to "Pantau skor ritme, progres air minum harian, countdown sholat, tugas, dan menit fokusmu bersama Capi.",
            "Capi AI · Asisten Ritme" to "Akses Capi AI lewat tombol (+) atau menu Lainnya untuk menyusun jadwal anti-bentrok secara otomatis.",
            "Tombol Tambah Cepat (+)" to "Gunakan tombol mengambang (+) di kanan bawah untuk tangkap cepat, buat agenda/tugas, atau bertanya ke Capi AI."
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
        title = "Circle Kelas & Belajar Bareng",
        subtitle = "1 orang catat jadwal atau deadline, semua anggota tersinkron",
        icon = Icons.Default.School,
        accentColor = Color(0xFF6366F1),
        tips = listOf(
            "Buat atau Gabung Circle Kelas" to "Gunakan kode kelas temanmu untuk bergabung, atau buat ruang kelas/kelompok belajar baru.",
            "Papan Info Cepat" to "Sematkan pengumuman penting (pindah ruang, jadwal ujian, atau catatan dosen) agar tidak tenggelam di grup chat.",
            "Progres Tugas Kolektif" to "Pantau berapa teman yang sudah selesai dan tandai tugas selesai cukup dengan satu sentuhan."
        )
    ),
    SessionTutorialInfo(
        sessionKey = "agent",
        title = "Capi AI · Asisten Ritme",
        subtitle = "Atur jadwal dan to-do list lewat obrolan cerdas bersama Capi",
        icon = Icons.Default.AutoAwesome,
        accentColor = Color(0xFF8B5CF6),
        tips = listOf(
            "Tuliskan Jadwalmu" to "Ketik bahasa santai ke Capi (contoh: 'Besok jam 9 kuliah IMK dan sore ada tugas kelompok').",
            "Anti Bentrok Tidur & Sholat" to "Capi otomatis merapikan jadwal dengan mempertimbangkan jadwal kuliah, waktu sholat, dan jam tidurmu.",
            "1-Klik Terapkan Jadwal" to "Tekan 'Terapkan ke Jadwal Saya' untuk memasukkan seluruh rencana langsung ke Kalender & Tugasmu."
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
