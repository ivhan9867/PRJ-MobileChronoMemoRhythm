package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.CMRLang
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.ui.theme.*
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * Calibrated fractional spotlight region [0..1] matched to each Capydence screen's live layout.
 */
data class SpotlightRegion(
    val xFrac: Float,
    val yFrac: Float,
    val widthFrac: Float,
    val heightFrac: Float,
    val cornerDp: Float = 26f
)

data class CapiCoachStep(
    val badgeId: String,
    val badgeEn: String,
    val titleId: String,
    val titleEn: String,
    val bodyId: String,
    val bodyEn: String,
    val region: SpotlightRegion,
    val bubbleAtTop: Boolean,
    val mood: CapybaraMood,
    val accent: Color
)

private fun coachStepsForScreen(screenKey: String): List<CapiCoachStep> = when (screenKey) {
    "home" -> listOf(
        CapiCoachStep(
            badgeId = "Kartu Utama",
            badgeEn = "Hero Carousel",
            titleId = "Ritme Harian & Kartu Auto-Slide",
            titleEn = "Daily Rhythm & Auto-Slide Cards",
            bodyId = "Geser atau biarkan kartu di atas berganti otomatis untuk memantau skor ritme, pengingat minum air, dan mood energimu hari ini.",
            bodyEn = "Swipe or watch the hero card auto-slide to check your rhythm score, hydration reminder, and today's energy check-in.",
            region = SpotlightRegion(0.04f, 0.178f, 0.92f, 0.315f, 28f),
            bubbleAtTop = false,
            mood = CapybaraMood.HERO_WAVE,
            accent = CMRPrimary
        ),
        CapiCoachStep(
            badgeId = "Hidrasi & Ibadah",
            badgeEn = "Hydration & Prayer",
            titleId = "Pantau Air Minum & Waktu Sholat",
            titleEn = "Track Water & Live Prayer Times",
            bodyId = "Ketuk kartu Hidrasi untuk mencatat air harian bersama Capi, atau kartu Ibadah untuk melihat langit 5 waktu sesuai GPS lokasimu.",
            bodyEn = "Tap Hydration to log daily water with Capi, or Prayer to explore 5 live sky animations synced to your GPS location.",
            region = SpotlightRegion(0.04f, 0.525f, 0.92f, 0.195f, 24f),
            bubbleAtTop = true,
            mood = CapybaraMood.DUCK_ON_HEAD,
            accent = CMRTeal
        ),
        CapiCoachStep(
            badgeId = "Tombol Aksi Capi",
            badgeEn = "Interactive Capi",
            titleId = "Ketuk Capi untuk Menu Cepat!",
            titleEn = "Tap Capi for Quick Actions!",
            bodyId = "Ketuk Capi mengambang di pojok kanan bawah ini untuk langsung menambah Agenda, Tugas, Catatan, Jam Belajar, atau tanya Capi AI.",
            bodyEn = "Tap the floating Capi companion at the bottom-right to quickly open Events, Tasks, Notes, Study Timer, or Capi AI.",
            region = SpotlightRegion(0.74f, 0.775f, 0.22f, 0.11f, 28f),
            bubbleAtTop = true,
            mood = CapybaraMood.HAPPY_SPARKLE,
            accent = CMRPrimaryPurple
        )
    )
    "calendar" -> listOf(
        CapiCoachStep(
            badgeId = "Tampilan Jadwal",
            badgeEn = "Schedule Views",
            titleId = "Pilih Mode Hari, Minggu, atau Bulan",
            titleEn = "Switch Day, Week, or Month Views",
            bodyId = "Atur tampilan kalender di bagian atas agar semua kelas, ujian, dan tenggat waktumu terlihat rapi dalam sekejap.",
            bodyEn = "Switch calendar modes up top so every class, exam, and deadline stays neatly organized at a glance.",
            region = SpotlightRegion(0.04f, 0.11f, 0.92f, 0.17f, 24f),
            bubbleAtTop = false,
            mood = CapybaraMood.ORGANIZER,
            accent = CMRPrimary
        ),
        CapiCoachStep(
            badgeId = "Agenda & Fokus",
            badgeEn = "Events & Focus",
            titleId = "Ketuk Acara untuk Pengingat & Fokus",
            titleEn = "Tap Any Event for Reminders & Focus",
            bodyId = "Ketuk agenda atau saran Capi di area ini untuk mengaktifkan pengingat notifikasi atau langsung mulai sesi Pomodoro.",
            bodyEn = "Tap any scheduled item or Capi suggestion here to trigger a reminder alert or jump straight into a Pomodoro session.",
            region = SpotlightRegion(0.04f, 0.46f, 0.92f, 0.26f, 26f),
            bubbleAtTop = true,
            mood = CapybaraMood.PEEK_HI,
            accent = CMRAmber
        )
    )
    "focus" -> listOf(
        CapiCoachStep(
            badgeId = "Ruang Fokus",
            badgeEn = "Focus Space",
            titleId = "Pindah Cepat Tugas & Pomodoro",
            titleEn = "Switch Tasks & Pomodoro Easily",
            bodyId = "Gunakan pil di atas untuk berpindah antara daftar tugas prioritas dan ruang timer belajarmu.",
            bodyEn = "Use the top pill switcher to jump between your priority task list and your study timer space.",
            region = SpotlightRegion(0.04f, 0.190f, 0.92f, 0.075f, 28f),
            bubbleAtTop = false,
            mood = CapybaraMood.ORGANIZER,
            accent = CMRPrimary
        ),
        CapiCoachStep(
            badgeId = "Timer Kustom",
            badgeEn = "Custom Timer",
            titleId = "Switch Pomodoro atau Atur Jam Sendiri",
            titleEn = "Pomodoro Switch or Custom Hours",
            bodyId = "Aktifkan switch untuk Pomodoro 25 menit, atau matikan ke Mode Bebas lalu ketuk angka 00:00 untuk scroll jam dan menit sesukamu!",
            bodyEn = "Toggle the switch for classic 25-min Pomodoro, or switch to Free Timer and tap 00:00 to scroll hours and minutes!",
            region = SpotlightRegion(0.04f, 0.28f, 0.92f, 0.36f, 28f),
            bubbleAtTop = false,
            mood = CapybaraMood.FOCUS_MUSIC,
            accent = CMRTeal
        ),
        CapiCoachStep(
            badgeId = "Mode Zen",
            badgeEn = "Zen Sanctuary",
            titleId = "Belajar Tanpa Distraksi Bareng Capi",
            titleEn = "Distraction-Free Study with Capi",
            bodyId = "Tekan Mulai Mode Zen di area ini untuk layar penuh tenang sambil ditemani animasi Capi belajar setiap detik.",
            bodyEn = "Tap Start Zen Mode right here for a calm full-screen sanctuary with animated Capi studying alongside you.",
            region = SpotlightRegion(0.06f, 0.64f, 0.88f, 0.11f, 26f),
            bubbleAtTop = true,
            mood = CapybaraMood.HAPPY_SPARKLE,
            accent = CMRPrimaryPurple
        )
    )
    "classes" -> listOf(
        CapiCoachStep(
            badgeId = "Circle Kelas",
            badgeEn = "Class Circles",
            titleId = "Satu Catatan, Tersinkron Sekelas",
            titleEn = "One Entry, Synced for Everyone",
            bodyId = "Jadwal kuliah, papan info cepat, dan deadline tugas di circle kelas otomatis tersinkron ke kalender seluruh anggota.",
            bodyEn = "Course schedules, pinned notices, and assignment deadlines in a class circle auto-sync to every member's calendar.",
            region = SpotlightRegion(0.04f, 0.21f, 0.92f, 0.195f, 28f),
            bubbleAtTop = false,
            mood = CapybaraMood.ORGANIZER,
            accent = CMRPrimary
        ),
        CapiCoachStep(
            badgeId = "Gabung & Bagikan",
            badgeEn = "Join & Share",
            titleId = "Gabung Pakai Kode atau Tempel Undangan",
            titleEn = "Join with Code or Paste Invite",
            bodyId = "Ketuk tombol ini untuk membuat kelas baru, atau tempel pesan undangan temanmu dari clipboard untuk langsung bergabung!",
            bodyEn = "Tap here to create a new class, or paste a friend's invite message from your clipboard to join instantly!",
            region = SpotlightRegion(0.04f, 0.405f, 0.92f, 0.085f, 26f),
            bubbleAtTop = false,
            mood = CapybaraMood.LOVE_HEART,
            accent = CMRRose
        )
    )
    "more" -> listOf(
        CapiCoachStep(
            badgeId = "Pintasan Cerdas",
            badgeEn = "Smart Tools",
            titleId = "Capi AI, Musik, Catatan & Jam Tidur",
            titleEn = "Capi AI, Music, Notes & Sleep",
            bodyId = "Akses Capi AI untuk menyusun jadwal otomatis, serta buka Musik Fokus, Catatan, dan Sleep Tracker dari ubin cepat di atas.",
            bodyEn = "Open Capi AI for smart planning, plus quick access to Focus Music, Notes, and Sleep Tracker right up here.",
            region = SpotlightRegion(0.04f, 0.325f, 0.92f, 0.285f, 26f),
            bubbleAtTop = false,
            mood = CapybaraMood.HERO_WAVE,
            accent = CMRPrimary
        ),
        CapiCoachStep(
            badgeId = "Pengaturan",
            badgeEn = "Settings",
            titleId = "Atur Profil, Tema & Gemini API Key",
            titleEn = "Profile, Theme & Gemini API Key",
            bodyId = "Ubah nama, bahasa ID/EN, mode gelap, lokasi sholat GPS, hingga Gemini API Key langsung dari kartu pengaturan yang rapi ini.",
            bodyEn = "Customize your name, ID/EN language, dark mode, GPS prayer location, and Gemini API Key right from this panel.",
            region = SpotlightRegion(0.04f, 0.625f, 0.92f, 0.225f, 26f),
            bubbleAtTop = true,
            mood = CapybaraMood.PEEK_HI,
            accent = CMRTeal
        )
    )
    "hydration" -> listOf(
        CapiCoachStep(
            badgeId = "Target & Tren",
            badgeEn = "Goal & Trends",
            titleId = "Cek Progres Harian & Tren 7 Hari",
            titleEn = "Daily Progress & 7-Day Trends",
            bodyId = "Geser tab di atas antara Hari Ini dan Tren untuk melihat grafik konsumsi air mingguan serta streak hidrasimu.",
            bodyEn = "Switch the top tab between Today and Trends to track your weekly water chart and hydration streak.",
            region = SpotlightRegion(0.05f, 0.125f, 0.90f, 0.068f, 26f),
            bubbleAtTop = false,
            mood = CapybaraMood.DUCK_ON_HEAD,
            accent = CMRSky
        ),
        CapiCoachStep(
            badgeId = "Minum 1 Ketuk",
            badgeEn = "1-Tap Water Log",
            titleId = "Tambah Air & Lihat Ekspresi Capi!",
            titleEn = "Log Water & Watch Capi React!",
            bodyId = "Ketuk tombol +200ml, +300ml, atau +500ml di bawah ini dan lihat Capi makin segar seiring target harianmu tercapai.",
            bodyEn = "Tap +200ml, +300ml, or +500ml below and watch Capi brighten up as you hit your daily hydration goal.",
            region = SpotlightRegion(0.06f, 0.76f, 0.88f, 0.215f, 28f),
            bubbleAtTop = true,
            mood = CapybaraMood.HAPPY_SPARKLE,
            accent = CMRTeal
        )
    )
    "prayer" -> listOf(
        CapiCoachStep(
            badgeId = "Langit GPS Live",
            badgeEn = "Live GPS Sky",
            titleId = "Langit 5 Waktu Sesuai Lokasi Aslimu",
            titleEn = "5 Prayer Skies Synced to Your GPS",
            bodyId = "Pemandangan langit, siluet masjid, dan waktu sholat di sini otomatis mengikuti koordinat GPS lokasimu sekarang.",
            bodyEn = "The sky scene, mosque silhouette, and prayer countdown automatically follow your real GPS coordinates.",
            region = SpotlightRegion(0.04f, 0.09f, 0.92f, 0.36f, 28f),
            bubbleAtTop = false,
            mood = CapybaraMood.CHILL_FLOAT,
            accent = CMRAmber
        ),
        CapiCoachStep(
            badgeId = "Preview 5 Waktu",
            badgeEn = "5-Time Preview",
            titleId = "Ketuk Tiap Waktu untuk Lihat Animasi",
            titleEn = "Tap Any Slot to Preview Its Sky",
            bodyId = "Ketuk Subuh, Dzuhur, Ashar, Maghrib, atau Isya di daftar bawah untuk melihat perubahan langit dan nuansa masing-masing waktu.",
            bodyEn = "Tap Fajr, Dhuhr, Asr, Maghrib, or Isha below to preview each prayer time's live sky animation.",
            region = SpotlightRegion(0.04f, 0.56f, 0.92f, 0.34f, 28f),
            bubbleAtTop = true,
            mood = CapybaraMood.LOVE_HEART,
            accent = CMRPrimary
        )
    )
    "sleep" -> listOf(
        CapiCoachStep(
            badgeId = "Sleep Tracker",
            badgeEn = "Live Sleep Tracker",
            titleId = "Aktifkan Mode Tidur Ultra-Redup",
            titleEn = "Activate Ultra-Dim Sleep Tracker",
            bodyId = "Nyalakan Sleep Tracker sebelum tidur agar layar meredup nyaman sementara Capi menemani dan mencatat durasi tidurmu otomatis.",
            bodyEn = "Turn on Sleep Tracker at bedtime to dim the screen softly while Capi watches over your sleep and tracks hours live.",
            region = SpotlightRegion(0.04f, 0.12f, 0.92f, 0.38f, 28f),
            bubbleAtTop = false,
            mood = CapybaraMood.CHILL_FLOAT,
            accent = CMRPrimaryPurple
        ),
        CapiCoachStep(
            badgeId = "Catat Jam Tidur",
            badgeEn = "Log Sleep Hours",
            titleId = "Catat Manual dengan Konfirmasi Jam",
            titleEn = "Manual Log with Hour Confirmation",
            bodyId = "Kamu juga bisa mencatat berapa jam tidurmu semalam secara manual lalu mengonfirmasi ulang sebelum disimpan ke riwayat.",
            bodyEn = "You can also log last night's exact sleep hours manually and confirm them before saving to your sleep history.",
            region = SpotlightRegion(0.04f, 0.52f, 0.92f, 0.20f, 24f),
            bubbleAtTop = true,
            mood = CapybaraMood.PEEK_HI,
            accent = CMRTeal
        )
    )
    else -> emptyList()
}

/**
 * First-time interactive Capi spotlight coach overlay.
 * Highlights the exact calibrated widget region with a true spotlight cutout,
 * an animated curved glowing arrow pointing from the bubble straight to the target,
 * and a vibrant multi-mood animated 3D Capi tutor stage.
 */
@Composable
fun InteractiveCapiCoachOverlay(
    screenKey: String,
    visible: Boolean,
    onStepChanged: (String, Int) -> Unit = { _, _ -> },
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val steps = remember(screenKey) { coachStepsForScreen(screenKey) }
    if (steps.isEmpty()) return

    var stepIndex by remember(screenKey) { mutableIntStateOf(0) }
    val safeIdx = stepIndex.coerceIn(0, steps.lastIndex)
    val currentStep = steps[safeIdx]
    val isLastStep = safeIdx == steps.lastIndex

    // Auto-align underlying screen state (e.g. switch Focus tab to Pomodoro when explaining Pomodoro & Zen Mode!)
    LaunchedEffect(visible, screenKey, safeIdx) {
        if (visible) {
            onStepChanged(screenKey, safeIdx)
        }
    }
    val lang = LocalAppLanguage.current
    val haptic = LocalHapticFeedback.current
    val isDark = MaterialTheme.colorScheme.background == DarkBg

    // Smoothly glide and resize spotlight between steps
    val animX by animateFloatAsState(
        targetValue = currentStep.region.xFrac,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
        label = "spot_x"
    )
    val animY by animateFloatAsState(
        targetValue = currentStep.region.yFrac,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
        label = "spot_y"
    )
    val animW by animateFloatAsState(
        targetValue = currentStep.region.widthFrac,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
        label = "spot_w"
    )
    val animH by animateFloatAsState(
        targetValue = currentStep.region.heightFrac,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = Spring.StiffnessMediumLow),
        label = "spot_h"
    )

    val inf = rememberInfiniteTransition(label = "coach_spotlight_pulse")
    val spotlightPulse by inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "spotlight_pulse"
    )
    val arrowDashPhase by inf.animateFloat(
        initialValue = 0f,
        targetValue = 36f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "arrow_dash"
    )
    val capiFloatY by inf.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "coach_capi_float"
    )
    val orbitAngle by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(5200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "coach_orbit"
    )

    val cutoutPath = remember { Path() }
    val arrowPath = remember { Path() }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(260)),
        exit = fadeOut(tween(220)),
        modifier = modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (isLastStep) onFinish() else stepIndex = safeIdx + 1
                }
                .testTag("capi_coach_overlay_$screenKey")
        ) {
            // 1. True Spotlight Cutout Backdrop + Pulsing Accent Rim + Curved Glowing Pointer Arrow
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height

                val spotLeft = w * animX
                val spotTop = h * animY
                val spotW = (w * animW).coerceAtLeast(64f)
                val spotH = (h * animH).coerceAtLeast(52f)
                val cr = currentStep.region.cornerDp.dp.toPx()

                // Carve a real clear window over the exact highlighted widget!
                cutoutPath.reset()
                cutoutPath.addRoundRect(
                    RoundRect(
                        rect = Rect(spotLeft, spotTop, spotLeft + spotW, spotTop + spotH),
                        cornerRadius = CornerRadius(cr, cr)
                    )
                )

                clipPath(cutoutPath, clipOp = ClipOp.Difference) {
                    drawRect(color = Color(0xC80A0D1C))
                }

                // Soft luminous outer aura around spotlight edge
                drawRoundRect(
                    color = currentStep.accent.copy(alpha = 0.20f + 0.14f * spotlightPulse),
                    topLeft = Offset(spotLeft - 4.dp.toPx(), spotTop - 4.dp.toPx()),
                    size = Size(spotW + 8.dp.toPx(), spotH + 8.dp.toPx()),
                    cornerRadius = CornerRadius(cr + 4.dp.toPx(), cr + 4.dp.toPx()),
                    style = Stroke(width = (5.5f + 2.5f * spotlightPulse).dp.toPx())
                )

                // Crisp pulsing accent rim hugging the spotlight cutout
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.85f),
                    topLeft = Offset(spotLeft, spotTop),
                    size = Size(spotW, spotH),
                    cornerRadius = CornerRadius(cr, cr),
                    style = Stroke(width = 2.dp.toPx())
                )
                drawRoundRect(
                    color = currentStep.accent.copy(alpha = 0.75f + 0.25f * spotlightPulse),
                    topLeft = Offset(spotLeft - 1.dp.toPx(), spotTop - 1.dp.toPx()),
                    size = Size(spotW + 2.dp.toPx(), spotH + 2.dp.toPx()),
                    cornerRadius = CornerRadius(cr + 1.dp.toPx(), cr + 1.dp.toPx()),
                    style = Stroke(
                        width = 2.4.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 10f), arrowDashPhase)
                    )
                )

                // Animated curved pointer arrow from the coach bubble straight toward the spotlight target!
                val targetCenterX = (spotLeft + spotW * 0.5f).coerceIn(w * 0.14f, w * 0.86f)
                val targetY = if (currentStep.bubbleAtTop) {
                    spotTop - 10.dp.toPx()
                } else {
                    spotTop + spotH + 10.dp.toPx()
                }
                val startX = if (targetCenterX > w * 0.62f) w * 0.56f else w * 0.50f
                val startY = if (currentStep.bubbleAtTop) {
                    (targetY - 68.dp.toPx()).coerceAtLeast(h * 0.42f)
                } else {
                    (targetY + 68.dp.toPx()).coerceAtMost(h * 0.64f)
                }

                // Draw arrow only if there is enough breathing room between bubble and target
                if (kotlin.math.abs(targetY - startY) > 22.dp.toPx()) {
                    val ctrlX = (startX + targetCenterX) * 0.5f + if (targetCenterX > startX) 24.dp.toPx() else -18.dp.toPx()
                    val ctrlY = (startY + targetY) * 0.5f

                    arrowPath.reset()
                    arrowPath.moveTo(startX, startY)
                    arrowPath.quadraticTo(ctrlX, ctrlY, targetCenterX, targetY)

                    // Soft glow stroke
                    drawPath(
                        path = arrowPath,
                        color = currentStep.accent.copy(alpha = 0.35f),
                        style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round)
                    )
                    // Animated dashed bright beam
                    drawPath(
                        path = arrowPath,
                        color = Color.White.copy(alpha = 0.92f),
                        style = Stroke(
                            width = 2.6.dp.toPx(),
                            cap = StrokeCap.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), -arrowDashPhase)
                        )
                    )

                    // Crisp arrowhead aligned to the tangent at target point
                    val angle = atan2(targetY - ctrlY, targetCenterX - ctrlX)
                    val headLen = 11.dp.toPx()
                    val spread = 0.52f
                    val p1 = Offset(
                        targetCenterX - headLen * cos(angle - spread),
                        targetY - headLen * sin(angle - spread)
                    )
                    val p2 = Offset(
                        targetCenterX - headLen * cos(angle + spread),
                        targetY - headLen * sin(angle + spread)
                    )
                    drawLine(Color.White, Offset(targetCenterX, targetY), p1, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                    drawLine(Color.White, Offset(targetCenterX, targetY), p2, strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
                }
            }

            // 2. Expressive Multi-Mood Capi Tutor + Speech Bubble Card positioned cleanly opposite the spotlight
            val bubbleAlignment = if (currentStep.bubbleAtTop) Alignment.TopCenter else Alignment.BottomCenter
            val extraTopPad = if (currentStep.bubbleAtTop) 54.dp else 18.dp
            val extraBotPad = if (currentStep.bubbleAtTop) 18.dp else 28.dp

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(top = extraTopPad, bottom = extraBotPad),
                contentAlignment = bubbleAlignment
            ) {
                AnimatedContent(
                    targetState = safeIdx,
                    transitionSpec = {
                        (fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 16 })
                            .togetherWith(fadeOut(tween(150)))
                    },
                    label = "coach_step_card"
                ) { idx ->
                    val step = steps[idx]
                    val cardBg = if (isDark) Color(0xFF1B223C) else Color.White
                    val titleInk = if (isDark) Color(0xFFF8FAFF) else Color(0xFF161A2C)
                    val bodyInk = if (isDark) Color(0xFFC4CDE8) else Color(0xFF4F5770)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {},
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Expressive Multi-Mood 3D Capi Tutor Medallion perched playfully atop the card
                        Box(
                            modifier = Modifier
                                .offset(y = 20.dp)
                                .graphicsLayer { translationY = capiFloatY },
                            contentAlignment = Alignment.Center
                        ) {
                            // Orbiting luminous halo & sparkles behind Capi
                            Canvas(modifier = Modifier.size(124.dp)) {
                                val cx = size.width / 2f
                                val cy = size.height / 2f
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            step.accent.copy(alpha = 0.38f),
                                            step.accent.copy(alpha = 0.12f),
                                            Color.Transparent
                                        ),
                                        center = Offset(cx, cy),
                                        radius = size.minDimension * 0.5f
                                    ),
                                    radius = size.minDimension * 0.5f,
                                    center = Offset(cx, cy)
                                )
                                // Three subtle orbiting glowing stardust dots
                                for (k in 0 until 3) {
                                    val a = orbitAngle + k * (2.0 * PI / 3.0).toFloat()
                                    val r = size.minDimension * 0.44f
                                    val dx = cx + cos(a) * r
                                    val dy = cy + sin(a) * r * 0.85f
                                    drawCircle(
                                        color = if (k == 0) Color(0xFFFDE047) else Color.White.copy(alpha = 0.85f),
                                        radius = if (k == 0) 4.dp.toPx() else 2.8.dp.toPx(),
                                        center = Offset(dx, dy)
                                    )
                                }
                            }

                            // Crisp floating plush stage holding live animated CapybaraMascot
                            Surface(
                                shape = CircleShape,
                                color = if (isDark) Color(0xFF252D4E) else Color(0xFFFFFBF4),
                                border = BorderStroke(2.5.dp, step.accent.copy(alpha = 0.72f)),
                                shadowElevation = 10.dp,
                                modifier = Modifier.size(102.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    CapybaraMascot(
                                        mood = step.mood,
                                        size = 92.dp,
                                        animated = true
                                    )
                                }
                            }

                            // Floating accent sparkle chip on bottom-right of medallion
                            Surface(
                                shape = CircleShape,
                                color = step.accent,
                                border = BorderStroke(2.dp, cardBg),
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .offset(x = (-10).dp, y = (-10).dp)
                                    .size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(15.dp)
                                    )
                                }
                            }
                        }

                        // Speech Bubble Card with clean top padding for perched Capi
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = cardBg,
                            border = BorderStroke(
                                1.5.dp,
                                step.accent.copy(alpha = if (isDark) 0.55f else 0.32f)
                            ),
                            shadowElevation = 14.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 20.dp, end = 20.dp, top = 26.dp, bottom = 18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Top bar: Contextual topic badge + step counter + Skip
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = step.accent.copy(alpha = if (isDark) 0.22f else 0.12f)
                                    ) {
                                        Text(
                                            text = "${CMRLang.tr(lang, step.badgeId, step.badgeEn)} · ${idx + 1}/${steps.size}",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isDark) Color.White else step.accent,
                                            modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                                        )
                                    }

                                    TextButton(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            onFinish()
                                        },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                                        modifier = Modifier.height(28.dp)
                                    ) {
                                        Text(
                                            text = tr("Lewati", "Skip"),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = bodyInk
                                        )
                                    }
                                }

                                Text(
                                    text = CMRLang.tr(lang, step.titleId, step.titleEn),
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = titleInk,
                                    lineHeight = 22.sp
                                )
                                Text(
                                    text = CMRLang.tr(lang, step.bodyId, step.bodyEn),
                                    fontSize = 13.sp,
                                    color = bodyInk,
                                    lineHeight = 19.sp
                                )

                                // Bottom Row: Progress Dots + Primary Interactive Button
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                        repeat(steps.size) { d ->
                                            val active = d == idx
                                            Box(
                                                modifier = Modifier
                                                    .width(if (active) 22.dp else 6.dp)
                                                    .height(6.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (active) step.accent
                                                        else bodyInk.copy(alpha = 0.25f)
                                                    )
                                            )
                                        }
                                    }

                                    Button(
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            if (idx == steps.lastIndex) {
                                                onFinish()
                                            } else {
                                                stepIndex = idx + 1
                                            }
                                        },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = step.accent,
                                            contentColor = Color.White
                                        ),
                                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                                        modifier = Modifier.testTag("capi_coach_next_button")
                                    ) {
                                        Text(
                                            text = if (idx == steps.lastIndex) {
                                                tr("Paham!", "Got it!")
                                            } else {
                                                tr("Lanjut", "Next")
                                            },
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Icon(
                                            imageVector = if (idx == steps.lastIndex) Icons.Default.Check else Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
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
