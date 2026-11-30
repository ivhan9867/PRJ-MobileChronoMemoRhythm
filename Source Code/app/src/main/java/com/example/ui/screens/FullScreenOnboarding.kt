package com.example.ui.screens

import android.app.Activity
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.auth.AuthManager
import com.example.ui.components.CMRAppLogo
import com.example.ui.theme.*
import com.example.viewmodel.CMRViewModel
import kotlinx.coroutines.launch

private data class OnboardingPageData(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val gradient: Brush,
    val highlights: List<String>
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullScreenOnboarding(
    viewModel: CMRViewModel,
    canDismiss: Boolean = false,
    onDismissReopened: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isSigningIn by remember { mutableStateOf(false) }

    val pages = remember {
        listOf(
            OnboardingPageData(
                title = "Selamat Datang di ChronoMemo",
                subtitle = "Aplikasi manajemen ritme harian: satukan agenda belajar, istirahat cukup, dan produktivitas dalam satu genggaman.",
                icon = Icons.Default.Schedule,
                gradient = PrimaryGradient,
                highlights = listOf(
                    "Penyusunan jadwal harian & mingguan fleksibel",
                    "Target jam tidur sehat & jam belajar fokus",
                    "Dirancang ramah pelajar & mahasiswa"
                )
            ),
            OnboardingPageData(
                title = "Agenda & Kelas Terintegrasi",
                subtitle = "Pantau jadwal kelas, tugas bersama, serta catatan materi penting tanpa takut ada yang terlewat.",
                icon = Icons.Default.CalendarMonth,
                gradient = Brush.linearGradient(listOf(Color(0xFF6366F1), Color(0xFF8B5CF6))),
                highlights = listOf(
                    "Kalender interaktif dengan filter tipe acara",
                    "Tandai tugas yang sudah diselesaikan",
                    "Bagikan jadwal dan materi kelas"
                )
            ),
            OnboardingPageData(
                title = "Musik Pengiring & Fokus",
                subtitle = "Pindai folder musik unduhanmu di HP dan putar lagu nyata saat belajar dengan timer Pomodoro.",
                icon = Icons.Default.Headphones,
                gradient = MusicGradient,
                highlights = listOf(
                    "Scan folder musik apapun di memori perangkat",
                    "Mini player mengambang dengan seek & repeat",
                    "Sesi fokus Pomodoro dengan statistik belajar"
                )
            ),
            OnboardingPageData(
                title = "Taurus · Asisten AI Agenda Pintar",
                subtitle = "Cukup ketik atau jelaskan kebutuhan agendamu, Taurus (berbasis Gemini AI) akan menyusun jadwal dan to-do list siap pakai.",
                icon = Icons.Default.AutoAwesome,
                gradient = Brush.linearGradient(listOf(Color(0xFF2563EB), Color(0xFF0284C7))),
                highlights = listOf(
                    "Rekomendasi jadwal cerdas bersama Taurus AI",
                    "1-Tap terapkan agenda langsung ke kalender",
                    "Sinkronisasi akun aman dengan Google Sign-In"
                )
            )
        )
    }

    val pagerState = rememberPagerState(pageCount = { pages.size })

    Surface(
        modifier = modifier
            .fillMaxSize()
            .testTag("fullscreen_onboarding"),
        color = MaterialTheme.colorScheme.background
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Header Top Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CMRAppLogo(size = 38.dp, shape = RoundedCornerShape(10.dp), elevation = 3.dp)
                    Text(
                        text = "ChronoMemo",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                if (canDismiss) {
                    TextButton(onClick = onDismissReopened) {
                        Text(
                            text = "Tutup",
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else if (pagerState.currentPage < pages.size - 1) {
                    TextButton(
                        onClick = {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(pages.size - 1)
                            }
                        }
                    ) {
                        Text(
                            text = "Lewati",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Pager content
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) { page ->
                val item = pages[page]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    // Feature Hero Illustration Box
                    if (page == 0) {
                        CMRAppLogo(
                            size = 150.dp,
                            shape = CircleShape,
                            elevation = 8.dp
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(140.dp)
                                .clip(CircleShape)
                                .background(item.gradient),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(70.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(28.dp))

                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onBackground
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = item.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        lineHeight = 22.sp,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )

                    Spacer(modifier = Modifier.height(20.dp))

                    // Feature Highlight Pills
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
                    ) {
                        item.highlights.forEach { highlight ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = highlight,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Bottom Navigation & Actions
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Page Indicator Dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(pages.size) { index ->
                        val isSelected = pagerState.currentPage == index
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(if (isSelected) 24.dp else 8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                                )
                        )
                    }
                }

                // If on final page, show Google Sign-In and Continue
                if (pagerState.currentPage == pages.size - 1) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Real Google Sign-In Button
                        Button(
                            onClick = {
                                if (context is Activity) {
                                    isSigningIn = true
                                    AuthManager.signInWithGoogle(
                                        activity = context,
                                        credentialManager = credentialManager,
                                        scope = coroutineScope,
                                        onSuccess = { user ->
                                            isSigningIn = false
                                            viewModel.handleGoogleSignInSuccess(user)
                                            if (canDismiss) onDismissReopened()
                                        },
                                        onError = { errorMsg ->
                                            isSigningIn = false
                                            viewModel.showToast(errorMsg)
                                        },
                                        onCancelled = {
                                            isSigningIn = false
                                        }
                                    )
                                }
                            },
                            enabled = !isSigningIn,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.surface,
                                contentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("google_signin_button")
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.dp,
                                    color = CMRPrimary
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Menghubungkan ke Google...", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(
                                    imageVector = Icons.Default.AccountCircle,
                                    contentDescription = null,
                                    tint = CMRPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "Masuk dengan Akun Google",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                        }

                        // Secondary action: Start without signing in
                        OutlinedButton(
                            onClick = { viewModel.completeOnboarding() },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("skip_signin_button"),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        ) {
                            Text("Mulai Tanpa Akun", fontWeight = FontWeight.SemiBold)
                        }
                    }
                } else {
                    // Next Page Button
                    Button(
                        onClick = {
                            coroutineScope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CMRPrimary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("onboarding_next_button")
                    ) {
                        Text("Lanjutkan", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
