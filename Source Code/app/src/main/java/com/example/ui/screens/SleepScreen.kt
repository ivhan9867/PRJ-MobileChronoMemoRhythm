package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CMRDefaults
import com.example.model.CMRState
import com.example.model.SheetType
import com.example.ui.components.CMRBentoCard
import com.example.ui.components.CapybaraMascot
import com.example.ui.components.CapybaraMood
import com.example.ui.components.cmrActivePillContainerColor
import com.example.ui.theme.*
import com.example.viewmodel.CMRViewModel
import java.util.Locale

@Composable
fun SleepScreen(
    state: CMRState,
    viewModel: CMRViewModel,
    modifier: Modifier = Modifier
) {
    val sleepDurationLabel = remember(state.sleepSchedule.bedtime, state.sleepSchedule.wakeTime) {
        CMRDefaults.formatSleepDuration(state.sleepSchedule.bedtime, state.sleepSchedule.wakeTime)
    }
    val avgQuality7Days = remember(state.sleepLogs) {
        val recent = state.sleepLogs.takeLast(7)
        if (recent.isEmpty()) null else recent.map { it.quality }.average()
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .testTag("sleep_screen_scroll"),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Sleep Hero (Obsidian Midnight Bento)
        item {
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
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = CMRLimeMint.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.NightsStay, contentDescription = null, tint = CMRLimeMint, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Target Istirahat · $sleepDurationLabel",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = CMRLimeMint
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(state.sleepSchedule.bedtime, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = CMRLimeMint.copy(alpha = 0.85f))
                            Text(state.sleepSchedule.wakeTime, fontSize = 32.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                        }
                        Text(
                            text = state.sleepSchedule.days.joinToString(" · "),
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                    }
                }
            }
        }

        // Action Buttons (Schedule + Direct Sleep Quality Logging)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { viewModel.openSheet(SheetType.SleepSchedule) },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("sleep_schedule_button"),
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = cmrActivePillContainerColor(),
                            contentColor = Color.White
                        )
                    ) {
                        Icon(Icons.Default.Bedtime, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Atur Jadwal", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }

                    OutlinedButton(
                        onClick = { viewModel.openSheet(SheetType.SleepQuality) },
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("sleep_log_quality_button"),
                        shape = CircleShape,
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(18.dp), tint = CMRAmber)
                        Spacer(Modifier.width(6.dp))
                        Text("Catat Kualitas", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }

                CMRBentoCard(
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (state.notificationsEnabled) Icons.Default.NotificationsActive else Icons.Outlined.NotificationsOff,
                            contentDescription = null,
                            tint = if (state.notificationsEnabled) CMRPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (state.notificationsEnabled) {
                                "Pengingat tidur (${state.sleepSchedule.bedtime}) & bangun (${state.sleepSchedule.wakeTime}) aktif."
                            } else {
                                "Notifikasi sedang nonaktif. Aktifkan di Profil & Pengaturan agar pengingat muncul."
                            },
                            fontSize = 11.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            lineHeight = 15.sp
                        )
                    }
                }
            }
        }

        // 7-day average summary
        if (avgQuality7Days != null) {
            item {
                CMRBentoCard(
                    shape = RoundedCornerShape(22.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Rata-rata 7 catatan terakhir", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Kualitas Istirahatmu", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                        Surface(
                            shape = CircleShape,
                            color = PastelAmberBg
                        ) {
                            Text(
                                text = String.format(Locale.US, "%.1f / 5 ★", avgQuality7Days),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = CMRAmber,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Riwayat kualitas tidur", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                if (state.sleepLogs.isNotEmpty()) {
                    TextButton(onClick = { viewModel.resetSleepLogs() }) {
                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp), tint = CMRDanger)
                        Spacer(Modifier.width(4.dp))
                        Text("Reset", fontSize = 12.sp, color = CMRDanger)
                    }
                }
            }
        }

        if (state.sleepLogs.isEmpty()) {
            item {
                CMRBentoCard(
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CapybaraMascot(
                            mood = CapybaraMood.CHILL_FLOAT,
                            size = 98.dp
                        )
                        Text(
                            text = "Belum ada catatan kualitas tidur. Ketuk 'Catat Kualitas' di atas untuk menilai tidurmu hari ini.",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(state.sleepLogs.takeLast(7).reversed(), key = { it.id }) { log ->
                CMRBentoCard(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(CMRDefaults.formatIndonesianDate(log.date), fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Kualitas istirahat", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                        }
                        Surface(
                            shape = CircleShape,
                            color = CMRAmber.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "${log.quality} / 5 ★",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = CMRAmber,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            Spacer(modifier = Modifier.height(96.dp))
        }
    }
}
