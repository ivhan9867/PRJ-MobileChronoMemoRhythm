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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.CMRLang
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.ui.theme.*
import kotlin.math.PI
import kotlin.math.sin

enum class CoachSpotlightZone {
    TOP,
    MIDDLE,
    BOTTOM
}

enum class CapiCoachPose {
    POINT_UP,
    POINT_DOWN,
    WELCOME_WAVE,
    IDEA_TIP,
    CHEER_DONE
}

data class CapiCoachStep(
    val titleId: String,
    val titleEn: String,
    val bodyId: String,
    val bodyEn: String,
    val zone: CoachSpotlightZone,
    val pose: CapiCoachPose
)

private fun coachStepsForScreen(screenKey: String): List<CapiCoachStep> = when (screenKey) {
    "home" -> listOf(
        CapiCoachStep(
            titleId = "Kartu Utama & Ritme Harian",
            titleEn = "Hero Cards & Daily Rhythm",
            bodyId = "Geser atau tunggu kartu di atas berganti otomatis untuk cek skor ritme, pengingat minum air, dan mood energimu hari ini.",
            bodyEn = "Swipe or watch the top hero card auto-slide to check your rhythm score, hydration reminder, and today's energy check-in.",
            zone = CoachSpotlightZone.TOP,
            pose = CapiCoachPose.POINT_UP
        ),
        CapiCoachStep(
            titleId = "Pantau Air Minum & Waktu Sholat",
            titleEn = "Hydration & Prayer Shortcuts",
            bodyId = "Ketuk kartu Hidrasi atau Jadwal Ibadah untuk mencatat air harian dan melihat langit waktu sholat sesuai GPS lokasimu.",
            bodyEn = "Tap the Hydration or Prayer cards to log your daily water and view live GPS-synced prayer skies.",
            zone = CoachSpotlightZone.MIDDLE,
            pose = CapiCoachPose.IDEA_TIP
        ),
        CapiCoachStep(
            titleId = "Tambah Cepat dari Tombol +",
            titleEn = "Quick Add Anytime",
            bodyId = "Gunakan tombol + di pojok bawah untuk menambah acara, tugas, catatan, atau langsung ngobrol dengan Capi AI.",
            bodyEn = "Use the + button at the bottom corner to add events, tasks, notes, or chat with Capi AI right away.",
            zone = CoachSpotlightZone.BOTTOM,
            pose = CapiCoachPose.POINT_DOWN
        )
    )
    "calendar" -> listOf(
        CapiCoachStep(
            titleId = "Jadwal Ringkas & Terstruktur",
            titleEn = "Clean Daily & Agenda Views",
            bodyId = "Pilih tampilan Hari, Minggu, Bulan, atau Semua Acara di bagian atas agar semua kelas dan deadline tetap rapi.",
            bodyEn = "Switch between Day, Week, Month, or All Events at the top so every class and deadline stays crystal clear.",
            zone = CoachSpotlightZone.TOP,
            pose = CapiCoachPose.POINT_UP
        ),
        CapiCoachStep(
            titleId = "Ketuk Acara untuk Pomodoro & Pengingat",
            titleEn = "Tap Any Event for Focus & Alerts",
            bodyId = "Ketuk salah satu agenda untuk kirim push notifikasi pengingat, cek waktu sholat terdekat, atau langsung fokus di Pomodoro.",
            bodyEn = "Tap any scheduled event to trigger a push reminder, check nearby prayer times, or launch a Pomodoro session.",
            zone = CoachSpotlightZone.MIDDLE,
            pose = CapiCoachPose.CHEER_DONE
        )
    )
    "focus" -> listOf(
        CapiCoachStep(
            titleId = "Tugas & Pomodoro dalam Satu Ruang",
            titleEn = "Tasks & Pomodoro Together",
            bodyId = "Ganti tab di atas untuk mengelola daftar tugas pribadi/kelas atau masuk ke ruang timer belajarmu.",
            bodyEn = "Switch the top pill between your personal/class task list and your focused study timer.",
            zone = CoachSpotlightZone.TOP,
            pose = CapiCoachPose.POINT_UP
        ),
        CapiCoachStep(
            titleId = "Switch Pomodoro & Timer Bebas",
            titleEn = "Pomodoro Switch & Free Timer",
            bodyId = "Aktifkan switch untuk Pomodoro standar 25 menit, atau matikan ke Mode Bebas lalu ketuk 00:00 untuk scroll jam dan menit sesukamu!",
            bodyEn = "Toggle the switch for classic 25-min Pomodoro, or switch to Free Timer and tap 00:00 to scroll hours and minutes!",
            zone = CoachSpotlightZone.MIDDLE,
            pose = CapiCoachPose.IDEA_TIP
        ),
        CapiCoachStep(
            titleId = "Masuk Mode Zen Bersama Capi",
            titleEn = "Enter Zen Mode with Capi",
            bodyId = "Tekan Mulai Zen untuk masuk layar penuh bebas gangguan sambil ditemani animasi Capi belajar setiap detik.",
            bodyEn = "Hit Start Zen for a distraction-free sanctuary with animated Capi studying alongside you every second.",
            zone = CoachSpotlightZone.BOTTOM,
            pose = CapiCoachPose.CHEER_DONE
        )
    )
    "classes" -> listOf(
        CapiCoachStep(
            titleId = "Circle Kelas Kolaboratif",
            titleEn = "Collaborative Class Circles",
            bodyId = "Cukup 1 orang mencatat jadwal kuliah, papan info, atau deadline tugas, seluruh anggota circle langsung tersinkron!",
            bodyEn = "One classmate logs a schedule, notice, or assignment deadline and everyone in the circle stays synced!",
            zone = CoachSpotlightZone.MIDDLE,
            pose = CapiCoachPose.WELCOME_WAVE
        ),
        CapiCoachStep(
            titleId = "Gabung atau Buat Circle Baru",
            titleEn = "Join or Create a Circle",
            bodyId = "Ketuk tombol Gabung / Buat Kelas di bawah untuk membuat ruang matkul baru atau memasukkan kode undangan teman.",
            bodyEn = "Tap Join / Create Class below to start a new course space or enter a friend's invite code.",
            zone = CoachSpotlightZone.BOTTOM,
            pose = CapiCoachPose.POINT_DOWN
        )
    )
    "more" -> listOf(
        CapiCoachStep(
            titleId = "Capi AI & Alat Pendukung",
            titleEn = "Capi AI & Study Tools",
            bodyId = "Buka Capi AI untuk atur jadwal otomatis, atau akses Catatan, Musik Fokus, dan Jam Tidur dari ubin cepat di atas.",
            bodyEn = "Open Capi AI for smart planning, or jump into Notes, Focus Music, and Sleep Rhythm from the quick tiles.",
            zone = CoachSpotlightZone.TOP,
            pose = CapiCoachPose.POINT_UP
        ),
        CapiCoachStep(
            titleId = "Pengaturan Utama & Gemini API Key",
            titleEn = "Main Settings & Gemini API Key",
            bodyId = "Ubah nama, bahasa ID/EN, mode gelap, lokasi sholat GPS, hingga Gemini API Key langsung dari halaman ini.",
            bodyEn = "Adjust your name, ID/EN language, dark mode, GPS prayer location, and Gemini API Key right here.",
            zone = CoachSpotlightZone.MIDDLE,
            pose = CapiCoachPose.CHEER_DONE
        )
    )
    "hydration" -> listOf(
        CapiCoachStep(
            titleId = "Catat Air Minum dengan 1 Ketuk",
            titleEn = "Log Water in 1 Tap",
            bodyId = "Pilih tombol 200ml, 300ml, atau 500ml di bawah dan lihat Capi makin segar seiring target harianmu terpenuhi!",
            bodyEn = "Tap 200ml, 300ml, or 500ml below and watch Capi perk up as you hit your daily hydration goal!",
            zone = CoachSpotlightZone.BOTTOM,
            pose = CapiCoachPose.POINT_DOWN
        ),
        CapiCoachStep(
            titleId = "Cek Tren Hidrasi 7 Hari",
            titleEn = "Track 7-Day Hydration Trends",
            bodyId = "Geser ke tab Tren di atas untuk melihat grafik konsumsi air mingguan dan streak hidrasimu.",
            bodyEn = "Switch to the Trends tab at the top to see your weekly hydration chart and streak.",
            zone = CoachSpotlightZone.TOP,
            pose = CapiCoachPose.POINT_UP
        )
    )
    "prayer" -> listOf(
        CapiCoachStep(
            titleId = "Jadwal Sholat Otomatis Sesuai GPS",
            titleEn = "Live GPS Prayer Schedule",
            bodyId = "Waktu 5 sholat dan animasi langit di layar ini otomatis menyesuaikan lokasi aslimu. Ketuk salah satu waktu untuk melihat nuansanya!",
            bodyEn = "All 5 prayer times and sky animations sync to your real GPS location. Tap any slot to preview its sky!",
            zone = CoachSpotlightZone.MIDDLE,
            pose = CapiCoachPose.WELCOME_WAVE
        )
    )
    else -> emptyList()
}

/**
 * First-time interactive Capi spotlight coach overlay.
 * Dims the screen with a soft pulsing spotlight region and shows an animated custom Capi guide
 * explaining the current screen's features step-by-step. Only appears once per screen for new users.
 */
@Composable
fun InteractiveCapiCoachOverlay(
    screenKey: String,
    visible: Boolean,
    onFinish: () -> Unit,
    modifier: Modifier = Modifier
) {
    val steps = remember(screenKey) { coachStepsForScreen(screenKey) }
    if (steps.isEmpty()) return

    var stepIndex by remember(screenKey) { mutableIntStateOf(0) }
    val safeIdx = stepIndex.coerceIn(0, steps.lastIndex)
    val currentStep = steps[safeIdx]
    val isLastStep = safeIdx == steps.lastIndex
    val lang = LocalAppLanguage.current
    val haptic = LocalHapticFeedback.current
    val isDark = MaterialTheme.colorScheme.background == DarkBg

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
    val capiFloatY by inf.animateFloat(
        initialValue = -4f,
        targetValue = 4f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "coach_capi_float"
    )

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
                    // Tap outside advances gently so the user never feels trapped
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    if (isLastStep) onFinish() else stepIndex = safeIdx + 1
                }
                .testTag("capi_coach_overlay_$screenKey")
        ) {
            // Dimmed backdrop + glowing spotlight frame highlighting the target zone
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                drawRect(color = Color(0xCC0B0E1D))

                val spotTop = when (currentStep.zone) {
                    CoachSpotlightZone.TOP -> h * 0.08f
                    CoachSpotlightZone.MIDDLE -> h * 0.30f
                    CoachSpotlightZone.BOTTOM -> h * 0.67f
                }
                val spotH = when (currentStep.zone) {
                    CoachSpotlightZone.TOP -> h * 0.24f
                    CoachSpotlightZone.MIDDLE -> h * 0.26f
                    CoachSpotlightZone.BOTTOM -> h * 0.21f
                }
                val spotPad = 18.dp.toPx()
                val spotW = (w - spotPad * 2).coerceAtLeast(120f)
                val cr = 26.dp.toPx()

                // Soft glowing highlight beam inside the spotlight window
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF818CF8).copy(alpha = 0.16f + 0.08f * spotlightPulse),
                            Color(0xFFC084FC).copy(alpha = 0.08f + 0.05f * spotlightPulse)
                        ),
                        startY = spotTop,
                        endY = spotTop + spotH
                    ),
                    topLeft = Offset(spotPad, spotTop),
                    size = Size(spotW, spotH),
                    cornerRadius = CornerRadius(cr, cr)
                )
                // Crisp pulsing dashed spotlight rim
                drawRoundRect(
                    color = Color(0xFFA5B4FC).copy(alpha = 0.55f + 0.35f * spotlightPulse),
                    topLeft = Offset(spotPad, spotTop),
                    size = Size(spotW, spotH),
                    cornerRadius = CornerRadius(cr, cr),
                    style = Stroke(
                        width = (2.0f + 0.8f * spotlightPulse).dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)
                    )
                )
            }

            // Dock Capi Guide + Speech Bubble cleanly opposite the spotlight zone!
            val bubbleAlignment = when (currentStep.zone) {
                CoachSpotlightZone.TOP -> Alignment.BottomCenter
                CoachSpotlightZone.MIDDLE -> Alignment.BottomCenter
                CoachSpotlightZone.BOTTOM -> Alignment.TopCenter
            }
            val extraTopPad = if (currentStep.zone == CoachSpotlightZone.BOTTOM) 88.dp else 20.dp
            val extraBotPad = if (currentStep.zone == CoachSpotlightZone.BOTTOM) 20.dp else 34.dp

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
                        (fadeIn(tween(240)) + slideInVertically(tween(240)) { it / 14 })
                            .togetherWith(fadeOut(tween(160)))
                    },
                    label = "coach_step_card"
                ) { idx ->
                    val step = steps[idx]
                    val cardBg = if (isDark) Color(0xFF1F2642) else Color.White
                    val titleInk = if (isDark) Color(0xFFF8FAFF) else Color(0xFF161A2C)
                    val bodyInk = if (isDark) Color(0xFFC4CDE8) else Color(0xFF535B74)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {},
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Custom Animated Capi Guide perched right atop the speech card
                        Box(
                            modifier = Modifier
                                .offset(y = 14.dp)
                                .graphicsLayer { translationY = capiFloatY },
                            contentAlignment = Alignment.Center
                        ) {
                            CapiCoachGuideMascot(
                                pose = step.pose,
                                size = 112.dp
                            )
                        }

                        // Clean Speech Bubble Card
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = cardBg,
                            border = BorderStroke(
                                1.5.dp,
                                if (isDark) CMRPrimaryLight.copy(alpha = 0.45f) else Color(0xFFE5DDFF)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                // Top bar: Capi Guide badge + step pills + Skip
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = cmrPrimaryAccent().copy(alpha = 0.15f)
                                        ) {
                                            Text(
                                                text = "Capi Guide · ${idx + 1}/${steps.size}",
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                color = cmrPrimaryAccent(),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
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
                                    color = titleInk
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
                                                    .width(if (active) 20.dp else 6.dp)
                                                    .height(6.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (active) cmrPrimaryAccent()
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
                                            containerColor = cmrActivePillContainerColor(),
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

private val CoachOutline = Color(0xFF2D1C14)
private val CoachFurHi = Color(0xFFE7C49E)
private val CoachFurBase = Color(0xFFCF9F75)
private val CoachFurShadow = Color(0xFFAE7E55)
private val CoachSnoutHi = Color(0xFFAE805E)
private val CoachSnoutBase = Color(0xFF8F6244)
private val CoachEarInner = Color(0xFF7C5238)
private val CoachBlush = Color(0xFFEF7E70)

/**
 * Custom animated Capi Guide mascot wearing smart round glasses & a mini scarf,
 * with distinct interactive poses (pointing up/down with a golden pointer baton,
 * waving warmly, holding an idea spark, or cheering!).
 */
@Composable
fun CapiCoachGuideMascot(
    pose: CapiCoachPose,
    modifier: Modifier = Modifier,
    size: Dp = 112.dp
) {
    val inf = rememberInfiniteTransition(label = "capi_coach_pose_anim")
    val motion by inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(1700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "coach_motion"
    )
    val bodyPath = remember { Path() }

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val s = minOf(w, h)
        val cx = w / 2f
        val cy = h * 0.56f
        val strokeW = (s * 0.026f).coerceIn(2.0f, 3.8f)

        val bob = sin(motion) * s * 0.016f
        val wave = sin(motion) * 14f

        // Luminous soft backdrop glow behind Capi Guide
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFFC4B5FD).copy(alpha = 0.42f), Color.Transparent),
                center = Offset(cx, cy),
                radius = s * 0.48f
            ),
            radius = s * 0.48f,
            center = Offset(cx, cy)
        )

        val topY = cy - s * 0.28f + bob
        val botY = cy + s * 0.30f

        // Ears
        val earR = s * 0.076f
        for (sign in listOf(-1f, 1f)) {
            val eC = Offset(cx + sign * s * 0.19f, topY + s * 0.03f)
            drawCircle(CoachFurBase, earR, eC)
            drawCircle(CoachEarInner, earR * 0.54f, Offset(eC.x, eC.y + earR * 0.1f))
            drawCircle(CoachOutline, earR, eC, style = Stroke(strokeW))
        }

        // Chubby plush body
        bodyPath.reset()
        bodyPath.moveTo(cx - s * 0.27f, botY)
        bodyPath.cubicTo(cx - s * 0.31f, cy + bob, cx - s * 0.26f, topY, cx, topY)
        bodyPath.cubicTo(cx + s * 0.26f, topY, cx + s * 0.31f, cy + bob, cx + s * 0.27f, botY)
        bodyPath.close()

        drawPath(
            path = bodyPath,
            brush = Brush.radialGradient(
                colors = listOf(CoachFurHi, CoachFurBase, CoachFurShadow),
                center = Offset(cx - s * 0.06f, topY + s * 0.12f),
                radius = s * 0.45f
            )
        )
        drawPath(bodyPath, CoachOutline, style = Stroke(strokeW, join = StrokeJoin.Round))

        // Cozy Indigo Guide Scarf around neck
        drawRoundRect(
            color = CMRPrimary,
            topLeft = Offset(cx - s * 0.22f, cy + s * 0.14f + bob * 0.5f),
            size = Size(s * 0.44f, s * 0.085f),
            cornerRadius = CornerRadius(s * 0.042f, s * 0.042f)
        )
        drawRoundRect(
            color = CoachOutline,
            topLeft = Offset(cx - s * 0.22f, cy + s * 0.14f + bob * 0.5f),
            size = Size(s * 0.44f, s * 0.085f),
            cornerRadius = CornerRadius(s * 0.042f, s * 0.042f),
            style = Stroke(strokeW * 0.78f)
        )

        // Rosy cheeks
        val blushY = topY + s * 0.22f
        drawCircle(CoachBlush.copy(alpha = 0.48f), s * 0.052f, Offset(cx - s * 0.155f, blushY))
        drawCircle(CoachBlush.copy(alpha = 0.48f), s * 0.052f, Offset(cx + s * 0.155f, blushY))

        // Cute Snout + Happy Smile
        val snoutW = s * 0.20f
        val snoutH = s * 0.15f
        val snoutY = topY + s * 0.165f
        drawOval(
            brush = Brush.verticalGradient(listOf(CoachSnoutHi, CoachSnoutBase), snoutY, snoutY + snoutH),
            topLeft = Offset(cx - snoutW / 2f, snoutY),
            size = Size(snoutW, snoutH)
        )
        val noseY = snoutY + snoutH * 0.34f
        drawLine(CoachOutline, Offset(cx - s * 0.025f, noseY - s * 0.01f), Offset(cx, noseY + s * 0.014f), strokeW * 0.85f, StrokeCap.Round)
        drawLine(CoachOutline, Offset(cx + s * 0.025f, noseY - s * 0.01f), Offset(cx, noseY + s * 0.014f), strokeW * 0.85f, StrokeCap.Round)
        drawLine(CoachOutline, Offset(cx, noseY + s * 0.014f), Offset(cx, noseY + s * 0.048f), strokeW * 0.85f, StrokeCap.Round)
        drawArc(
            color = CoachOutline,
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = Offset(cx - s * 0.036f, noseY + s * 0.032f),
            size = Size(s * 0.072f, s * 0.036f),
            style = Stroke(strokeW * 0.8f, cap = StrokeCap.Round)
        )

        // Bright Eyes + Smart Round Guide Glasses!
        val eyeY = topY + s * 0.15f
        val lEyeX = cx - s * 0.125f
        val rEyeX = cx + s * 0.125f
        val eyeR = s * 0.025f

        if (pose == CapiCoachPose.CHEER_DONE) {
            drawArc(CoachOutline, 200f, 140f, false, Offset(lEyeX - eyeR * 1.3f, eyeY - eyeR), Size(eyeR * 2.6f, eyeR * 2.2f), style = Stroke(strokeW, cap = StrokeCap.Round))
            drawArc(CoachOutline, 200f, 140f, false, Offset(rEyeX - eyeR * 1.3f, eyeY - eyeR), Size(eyeR * 2.6f, eyeR * 2.2f), style = Stroke(strokeW, cap = StrokeCap.Round))
        } else {
            drawCircle(CoachOutline, eyeR, Offset(lEyeX, eyeY))
            drawCircle(CoachOutline, eyeR, Offset(rEyeX, eyeY))
            drawCircle(Color.White, eyeR * 0.42f, Offset(lEyeX - eyeR * 0.3f, eyeY - eyeR * 0.3f))
            drawCircle(Color.White, eyeR * 0.42f, Offset(rEyeX - eyeR * 0.3f, eyeY - eyeR * 0.3f))
        }

        // Cute Round Golden-Rim Glasses
        val glassR = s * 0.064f
        drawCircle(Color.White.copy(alpha = 0.22f), glassR, Offset(lEyeX, eyeY))
        drawCircle(Color.White.copy(alpha = 0.22f), glassR, Offset(rEyeX, eyeY))
        drawCircle(Color(0xFFF59E0B), glassR, Offset(lEyeX, eyeY), style = Stroke(strokeW * 0.72f))
        drawCircle(Color(0xFFF59E0B), glassR, Offset(rEyeX, eyeY), style = Stroke(strokeW * 0.72f))
        drawLine(Color(0xFFF59E0B), Offset(lEyeX + glassR, eyeY), Offset(rEyeX - glassR, eyeY), strokeW * 0.72f, StrokeCap.Round)

        // Pose-specific interactive arm & prop!
        when (pose) {
            CapiCoachPose.POINT_UP -> {
                // Raised paw holding golden star pointer pointing UP!
                val pawC = Offset(cx + s * 0.29f, cy - s * 0.02f + bob)
                rotate(degrees = -12f + wave * 0.45f, pivot = pawC) {
                    drawLine(Color(0xFFF59E0B), pawC, Offset(pawC.x + s * 0.06f, pawC.y - s * 0.24f), strokeW * 1.1f, StrokeCap.Round)
                    drawCircle(Color(0xFFFDE047), s * 0.045f, Offset(pawC.x + s * 0.06f, pawC.y - s * 0.25f))
                }
                drawCircle(CoachSnoutHi, s * 0.056f, pawC)
                drawCircle(CoachOutline, s * 0.056f, pawC, style = Stroke(strokeW * 0.85f))
            }
            CapiCoachPose.POINT_DOWN -> {
                // Paw pointing DOWN with golden pointer!
                val pawC = Offset(cx + s * 0.29f, cy + s * 0.14f + bob)
                rotate(degrees = 12f + wave * 0.4f, pivot = pawC) {
                    drawLine(Color(0xFFF59E0B), pawC, Offset(pawC.x + s * 0.05f, pawC.y + s * 0.20f), strokeW * 1.1f, StrokeCap.Round)
                    drawCircle(Color(0xFFFDE047), s * 0.042f, Offset(pawC.x + s * 0.05f, pawC.y + s * 0.21f))
                }
                drawCircle(CoachSnoutHi, s * 0.056f, pawC)
                drawCircle(CoachOutline, s * 0.056f, pawC, style = Stroke(strokeW * 0.85f))
            }
            CapiCoachPose.IDEA_TIP -> {
                // Glowing golden lightbulb beside head!
                val bulbC = Offset(cx + s * 0.30f, topY + s * 0.04f - bob * 1.2f)
                drawCircle(Color(0xFFFDE047).copy(alpha = 0.36f), s * 0.095f, bulbC)
                drawCircle(Color(0xFFFACC15), s * 0.055f, bulbC)
                drawCircle(CoachOutline, s * 0.055f, bulbC, style = Stroke(strokeW * 0.7f))
            }
            CapiCoachPose.CHEER_DONE -> {
                // Both paws raised happily with mint sparkle!
                for (sign in listOf(-1f, 1f)) {
                    val pC = Offset(cx + sign * s * 0.28f, cy + s * 0.04f + bob)
                    drawCircle(CoachSnoutHi, s * 0.054f, pC)
                    drawCircle(CoachOutline, s * 0.054f, pC, style = Stroke(strokeW * 0.85f))
                }
                drawCircle(CMRLimeMint, s * 0.036f, Offset(cx, topY - s * 0.08f - bob))
            }
            CapiCoachPose.WELCOME_WAVE -> {
                val pawC = Offset(cx + s * 0.29f, cy + s * 0.04f + bob)
                rotate(degrees = wave, pivot = Offset(cx + s * 0.22f, cy + s * 0.12f)) {
                    drawOval(CoachSnoutHi, Offset(pawC.x - s * 0.052f, pawC.y - s * 0.062f), Size(s * 0.104f, s * 0.124f))
                    drawOval(CoachOutline, Offset(pawC.x - s * 0.052f, pawC.y - s * 0.062f), Size(s * 0.104f, s * 0.124f), style = Stroke(strokeW * 0.85f))
                }
            }
        }
    }
}
