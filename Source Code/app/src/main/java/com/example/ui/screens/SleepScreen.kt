package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CMRDefaults
import com.example.model.CMRState
import com.example.model.SheetType
import com.example.ui.components.*
import com.example.ui.i18n.CMRLang
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.ui.theme.*
import com.example.viewmodel.CMRViewModel
import java.util.Locale

@Composable
fun SleepScreen(
    state: CMRState,
    viewModel: CMRViewModel,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background == DarkBg
    val primaryAccent = cmrPrimaryAccent()
    val amberAccent = cmrAmberAccent()
    val mintAccent = cmrMintAccent()
    val activePillBg = cmrActivePillContainerColor()

    val sleepDurationLabel = remember(state.sleepSchedule.bedtime, state.sleepSchedule.wakeTime) {
        CMRDefaults.formatSleepDuration(state.sleepSchedule.bedtime, state.sleepSchedule.wakeTime)
    }
    val recentLogs = remember(state.sleepLogs) { state.sleepLogs.takeLast(7) }
    val avgHours7Days = remember(recentLogs) {
        val withHours = recentLogs.filter { it.durationHours > 0f }
        if (withHours.isEmpty()) null else withHours.map { it.durationHours }.average()
    }
    val avgQuality7Days = remember(recentLogs) {
        if (recentLogs.isEmpty()) null else recentLogs.map { it.quality }.average()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("sleep_screen_scroll"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Rich Ornamented Celestial Twilight Hero Card
        item {
            val sleepHeroBrush = if (isDark) {
                Brush.linearGradient(listOf(Color(0xFF1D224D), Color(0xFF2E225B), Color(0xFF17274A)))
            } else {
                Brush.linearGradient(listOf(Color(0xFFECEEFF), Color(0xFFF3EBFF), Color(0xFFE5F2FF)))
            }
            val inkPrimary = if (isDark) Color.White else CMRObsidian
            val inkMuted = if (isDark) Color.White.copy(alpha = 0.78f) else CMRObsidian.copy(alpha = 0.68f)

            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.2.dp, if (isDark) primaryAccent.copy(alpha = 0.34f) else Color.White),
                shadowElevation = if (isDark) 2.dp else 5.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(sleepHeroBrush)
                ) {
                    // Celestial Moon, Constellation Arc & Soft Stars Ornaments
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val w = size.width
                        val h = size.height
                        drawCircle(
                            color = (if (isDark) Color(0xFF818CF8) else Color.White).copy(alpha = if (isDark) 0.16f else 0.62f),
                            radius = w * 0.32f,
                            center = Offset(w * 0.88f, h * 0.14f)
                        )
                        drawCircle(
                            color = (if (isDark) Color(0xFFC084FC) else Color(0xFFD8D0FF)).copy(alpha = if (isDark) 0.14f else 0.45f),
                            radius = w * 0.24f,
                            center = Offset(w * 0.10f, h * 0.86f)
                        )
                        // Subtle crescent moon top-right
                        val mC = Offset(w * 0.86f, h * 0.22f)
                        drawCircle(if (isDark) Color(0xFFFDE68A).copy(alpha = 0.85f) else CMRAmber.copy(alpha = 0.38f), 14.dp.toPx(), mC)
                        drawCircle(if (isDark) Color(0xFF282256) else Color(0xFFEEEBFF), 12.dp.toPx(), Offset(mC.x - 5.dp.toPx(), mC.y - 2.dp.toPx()))
                        // Subtle starry constellation dots
                        listOf(
                            Offset(w * 0.16f, h * 0.20f) to 3.dp.toPx(),
                            Offset(w * 0.24f, h * 0.14f) to 2.dp.toPx(),
                            Offset(w * 0.72f, h * 0.16f) to 2.5.dp.toPx(),
                            Offset(w * 0.82f, h * 0.74f) to 3.dp.toPx()
                        ).forEach { (pt, r) ->
                            drawCircle(if (isDark) Color(0xFFE0E7FF).copy(alpha = 0.65f) else CMRPrimary.copy(alpha = 0.28f), r, pt)
                        }
                        // Dotted horizon arc
                        drawArc(
                            color = (if (isDark) Color.White else CMRPrimary).copy(alpha = 0.12f),
                            startAngle = 200f,
                            sweepAngle = 140f,
                            useCenter = false,
                            topLeft = Offset(w * 0.14f, h * 0.08f),
                            size = androidx.compose.ui.geometry.Size(w * 0.72f, h * 0.72f),
                            style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (isDark) Color.White.copy(alpha = 0.10f) else Color.White,
                            border = BorderStroke(1.5.dp, if (isDark) primaryAccent.copy(alpha = 0.4f) else Color(0xFFE8E2FF)),
                            modifier = Modifier.size(92.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                CapybaraMascot(mood = CapybaraMood.CHILL_FLOAT, size = 82.dp)
                            }
                        }

                        Surface(
                            shape = CircleShape,
                            color = if (isDark) primaryAccent.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.90f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.NightsStay, contentDescription = null, tint = primaryAccent, modifier = Modifier.size(15.dp))
                                Text(
                                    text = "${tr("Target Istirahat", "Rest Target")} · $sleepDurationLabel",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = primaryAccent
                                )
                            }
                        }

                        // Crisp Bedtime -> Wake Time Pill Row
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (isDark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.85f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(tr("Tidur", "Bedtime"), fontSize = 10.sp, color = inkMuted, fontWeight = FontWeight.SemiBold)
                                    Text(state.sleepSchedule.bedtime, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = inkPrimary)
                                }
                            }
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = primaryAccent)
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (isDark) Color.White.copy(alpha = 0.09f) else Color.White.copy(alpha = 0.85f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(tr("Bangun", "Wake up"), fontSize = 10.sp, color = inkMuted, fontWeight = FontWeight.SemiBold)
                                    Text(state.sleepSchedule.wakeTime, fontSize = 26.sp, fontWeight = FontWeight.ExtraBold, color = inkPrimary)
                                }
                            }
                        }

                        Text(
                            text = state.sleepSchedule.days.joinToString(" · "),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = inkMuted
                        )
                    }
                }
            }
        }

        // 2. Live Ultra-Dim Capi Sleep Tracker Launcher Card (New!)
        item {
            Surface(
                onClick = { viewModel.startSleepTracker() },
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.2.dp, Color(0xFF6366F1).copy(alpha = 0.45f)),
                shadowElevation = if (isDark) 2.dp else 5.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("start_sleep_tracker_card")
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF141838), Color(0xFF231D52), Color(0xFF17254A))
                            )
                        )
                        .padding(18.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF6366F1).copy(alpha = 0.25f),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Bedtime, contentDescription = null, tint = Color(0xFFFDE68A), modifier = Modifier.size(24.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = tr("Aktifkan Sleep Tracker", "Start Live Sleep Tracker"),
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = Color.White
                            )
                            Text(
                                text = tr(
                                    "Layar meredup nyaman & Capi menjaga waktu tidurmu sampai bangun.",
                                    "Ultra-dim screen where Capi tracks your sleep until wake-up."
                                ),
                                fontSize = 11.5.sp,
                                color = Color(0xFFC7D2FE),
                                lineHeight = 16.sp
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF6366F1)
                        ) {
                            Text(
                                text = tr("Mulai", "Start"),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        // 3. Action Buttons Row: Manual Sleep Hours Logger + Schedule Picker
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { viewModel.openSheet(SheetType.SleepQuality) },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("sleep_log_quality_button"),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = activePillBg,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Default.AccessTimeFilled, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Catat Jam Tidur", "Log Sleep Hours"), fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    }

                    OutlinedButton(
                        onClick = { viewModel.openSheet(SheetType.SleepSchedule) },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("sleep_schedule_button"),
                        shape = CircleShape,
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Icon(Icons.Default.EditCalendar, contentDescription = null, modifier = Modifier.size(18.dp), tint = primaryAccent)
                        Spacer(Modifier.width(6.dp))
                        Text(tr("Atur Jadwal", "Set Schedule"), fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                    }
                }

                CMRBentoCard(
                    shape = RoundedCornerShape(18.dp),
                    containerColor = cmrTintedCardColor(CMRCardTone.LAVENDER),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (state.notificationsEnabled) Icons.Default.NotificationsActive else Icons.Outlined.NotificationsOff,
                            contentDescription = null,
                            tint = if (state.notificationsEnabled) primaryAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (state.notificationsEnabled) {
                                tr(
                                    "Pengingat tidur (${state.sleepSchedule.bedtime}) & bangun (${state.sleepSchedule.wakeTime}) aktif.",
                                    "Bedtime (${state.sleepSchedule.bedtime}) & wake (${state.sleepSchedule.wakeTime}) alerts on."
                                )
                            } else {
                                tr(
                                    "Notifikasi sedang nonaktif. Aktifkan di Pengaturan agar pengingat tidur muncul.",
                                    "Notifications are off. Enable them in Settings for sleep reminders."
                                )
                            },
                            fontSize = 11.5.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }

        // 4. 7-Day Sleep Average Bento Summary (Hours + Quality)
        if (avgQuality7Days != null || avgHours7Days != null) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CMRBentoCard(
                        shape = RoundedCornerShape(22.dp),
                        containerColor = cmrTintedCardColor(CMRCardTone.SKY),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(tr("Rata-rata Durasi", "Avg Duration"), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = avgHours7Days?.let { String.format(Locale.US, "%.1f %s", it, tr("jam", "hrs")) } ?: sleepDurationLabel,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = cmrSkyAccent()
                            )
                            Text(tr("7 catatan terakhir", "Last 7 logs"), fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    CMRBentoCard(
                        shape = RoundedCornerShape(22.dp),
                        containerColor = cmrTintedCardColor(CMRCardTone.SUNNY),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(tr("Skor Istirahat", "Rest Score"), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = avgQuality7Days?.let { String.format(Locale.US, "%.1f / 5 ★", it) } ?: "–",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = amberAccent
                            )
                            Text(tr("Kualitas tidur", "Sleep feel"), fontSize = 10.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        // 5. Sleep History Section
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(tr("Riwayat Tidur", "Sleep History"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                if (state.sleepLogs.isNotEmpty()) {
                    TextButton(onClick = { viewModel.resetSleepLogs() }) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = cmrDangerAccent())
                        Spacer(Modifier.width(4.dp))
                        Text(tr("Reset", "Reset"), fontSize = 12.sp, color = cmrDangerAccent())
                    }
                }
            }
        }

        if (state.sleepLogs.isEmpty()) {
            item {
                CMRBentoCard(
                    shape = RoundedCornerShape(24.dp),
                    containerColor = cmrTintedCardColor(CMRCardTone.SKY),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CapybaraMascot(mood = CapybaraMood.CHILL_FLOAT, size = 88.dp, animated = false)
                        Text(tr("Belum Ada Catatan Tidur", "No Sleep Logs Yet"), fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                        Text(
                            text = tr(
                                "Aktifkan Sleep Tracker saat hendak tidur, atau ketuk 'Catat Jam Tidur' untuk mencatat manual.",
                                "Start Live Sleep Tracker at bedtime, or tap 'Log Sleep Hours' to log manually."
                            ),
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(state.sleepLogs.takeLast(7).reversed(), key = { it.id }) { log ->
                val lang = LocalAppLanguage.current
                CMRBentoCard(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = (if (log.trackedLive) mintAccent else primaryAccent).copy(alpha = 0.14f),
                            modifier = Modifier.size(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (log.trackedLive) Icons.Default.Bedtime else Icons.Default.AccessTimeFilled,
                                    contentDescription = null,
                                    tint = if (log.trackedLive) mintAccent else primaryAccent,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (log.durationHours > 0f) {
                                    String.format(Locale.US, "%.1f %s", log.durationHours, tr("jam tidur", "hours slept"))
                                } else {
                                    tr("Catatan kualitas tidur", "Sleep quality log")
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                            Text(
                                text = "${CMRLang.formatDateKey(log.date, lang)} · ${if (log.trackedLive) "Sleep Tracker" else tr("Manual", "Manual")}",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = amberAccent.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = "${log.quality}/5 ★",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = amberAccent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(96.dp)) }
    }
}
