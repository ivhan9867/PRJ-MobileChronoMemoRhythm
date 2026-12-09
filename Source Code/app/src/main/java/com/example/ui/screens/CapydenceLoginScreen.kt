package com.example.ui.screens

import android.app.Activity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.auth.AuthManager
import com.example.ui.components.CapybaraMascot
import com.example.ui.components.CapybaraMood
import com.example.ui.components.GoogleLogoIcon
import com.example.ui.i18n.CMRLang
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.tr
import com.example.ui.theme.*
import com.example.viewmodel.CMRViewModel
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * High-Contrast 2-Screen Capydence Auth Experience (Log In <-> Sign Up).
 * - Seamless visual continuation from Onboarding Slide 3's panoramic wave gradient
 * - Uses the signature chubby Chibi `CapybaraMascot` with brand-new login poses
 *   (`LOGIN_SHY_COVER` when typing password, `LOGIN_PEEK_EYE` when password revealed!)
 * - Crisp elevated Bento card with high-contrast bordered fields & unique kinetic buttons
 * - 100% draw-phase / graphicsLayer animated for locked 60fps
 */
@Composable
fun CapydenceLoginScreen(
    viewModel: CMRViewModel,
    onBackToIntro: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val focusManager = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val isDark = MaterialTheme.colorScheme.background == DarkBg

    var isSignUp by remember { mutableStateOf(false) }
    var nameInput by remember { mutableStateOf("") }
    var emailInput by remember { mutableStateOf("") }
    var passwordInput by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var focusedField by remember { mutableStateOf("none") }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var isBusy by remember { mutableStateOf(false) }

    // Smooth panoramic wave colors continuing seamlessly from Onboarding Slide 3
    val waveStart by animateColorAsState(
        targetValue = if (isSignUp) Color(0xFF0F766E) else Color(0xFF4F46E5),
        animationSpec = tween(480, easing = FastOutSlowInEasing),
        label = "login_wave_start"
    )
    val waveMid by animateColorAsState(
        targetValue = if (isSignUp) CMRTeal else CMRPrimaryPurple,
        animationSpec = tween(480, easing = FastOutSlowInEasing),
        label = "login_wave_mid"
    )
    val waveEnd by animateColorAsState(
        targetValue = if (isSignUp) Color(0xFF2563EB) else Color(0xFF9333EA),
        animationSpec = tween(480, easing = FastOutSlowInEasing),
        label = "login_wave_end"
    )
    val primaryAccent by animateColorAsState(
        targetValue = if (isSignUp) CMRTeal else CMRPrimary,
        animationSpec = tween(360),
        label = "login_primary_accent"
    )

    val triggerGoogle: () -> Unit = {
        if (!isBusy && context is Activity) {
            errorMsg = null
            isBusy = true
            AuthManager.signInWithGoogle(
                activity = context,
                credentialManager = credentialManager,
                scope = coroutineScope,
                onSuccess = { user ->
                    isBusy = false
                    viewModel.handleGoogleSignInSuccess(user, isSilent = false, fromLoginGate = true)
                },
                onError = { err ->
                    isBusy = false
                    errorMsg = err
                },
                onCancelled = {
                    isBusy = false
                }
            )
        }
    }

    val triggerGuest: () -> Unit = {
        if (!isBusy) {
            errorMsg = null
            focusManager.clearFocus()
            viewModel.continueAsGuestFromLogin()
        }
    }

    val triggerManualSubmit: () -> Unit = {
        if (!isBusy) {
            focusManager.clearFocus()
            val cleanEmail = emailInput.trim()
            val cleanName = nameInput.trim()
            val cleanPass = passwordInput

            when {
                isSignUp && cleanName.length < 2 -> {
                    errorMsg = CMRLang.tr(lang, "Masukkan nama panggilanmu dulu ya (min. 2 huruf).", "Please enter your name (at least 2 characters).")
                }
                !cleanEmail.contains("@") || !cleanEmail.contains(".") -> {
                    errorMsg = CMRLang.tr(lang, "Format email belum valid. Contoh: nama@email.com", "Please enter a valid email address.")
                }
                cleanPass.length < 6 -> {
                    errorMsg = CMRLang.tr(lang, "Kata sandi minimal 6 karakter ya.", "Password must be at least 6 characters.")
                }
                else -> {
                    errorMsg = null
                    isBusy = true
                    if (isSignUp) {
                        AuthManager.signUpWithEmail(
                            name = cleanName,
                            email = cleanEmail,
                            password = cleanPass,
                            scope = coroutineScope,
                            onFirebaseSuccess = { user ->
                                isBusy = false
                                viewModel.handleManualAuthSuccess(
                                    displayName = cleanName.ifBlank { user.displayName ?: "Pengguna" },
                                    email = user.email ?: cleanEmail,
                                    firebaseUid = user.uid
                                )
                            },
                            onLocalFallback = { displayName, email ->
                                isBusy = false
                                viewModel.handleManualAuthSuccess(
                                    displayName = displayName,
                                    email = email,
                                    firebaseUid = null
                                )
                            },
                            onError = { err ->
                                isBusy = false
                                errorMsg = err
                            }
                        )
                    } else {
                        AuthManager.signInWithEmail(
                            email = cleanEmail,
                            password = cleanPass,
                            scope = coroutineScope,
                            onFirebaseSuccess = { user ->
                                isBusy = false
                                viewModel.handleManualAuthSuccess(
                                    displayName = user.displayName?.takeIf { it.isNotBlank() }
                                        ?: cleanEmail.substringBefore("@").replaceFirstChar { it.uppercase() },
                                    email = user.email ?: cleanEmail,
                                    firebaseUid = user.uid
                                )
                            },
                            onLocalFallback = { displayName, email ->
                                isBusy = false
                                viewModel.handleManualAuthSuccess(
                                    displayName = displayName,
                                    email = email,
                                    firebaseUid = null
                                )
                            },
                            onError = { err ->
                                isBusy = false
                                errorMsg = err
                            }
                        )
                    }
                }
            }
        }
    }

    // Reactive Chibi Capi mood with brand-new paw-cover & one-eye peek poses!
    val capiMood = when {
        focusedField == "password" && passwordVisible -> CapybaraMood.LOGIN_PEEK_EYE
        focusedField == "password" -> CapybaraMood.LOGIN_SHY_COVER
        isSignUp -> CapybaraMood.HAPPY_SPARKLE
        else -> CapybaraMood.HERO_WAVE
    }

    val canvasBg = if (isDark) DarkBg else Color(0xFFF0EDF9)
    val cardBg = if (isDark) DarkSurface else Color.White
    val cardBorder = if (isDark) primaryAccent.copy(alpha = 0.28f) else Color(0xFFE0D7F8)

    // Single consolidated 60fps draw-phase infinite transition shared by wave backdrop & card ornaments
    val sharedAmbientTransition = rememberInfiniteTransition(label = "login_shared_ambient")
    val ambientPhaseState = sharedAmbientTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(tween(7200, easing = LinearEasing), RepeatMode.Restart),
        label = "login_ambient_phase"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(canvasBg)
            .testTag("capydence_login_screen")
    ) {
        // Living Panoramic Wave Header matching FullScreenOnboarding Slide 3!
        LoginPanoramicWaveCanvas(
            startColor = waveStart,
            midColor = waveMid,
            endColor = waveEnd,
            phaseState = ambientPhaseState
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar: optional back to 3 intro slides + crisp white capydence. wordmark
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (onBackToIntro != null) {
                    Surface(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onBackToIntro()
                        },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.30f)),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = tr("Kembali", "Back"),
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                } else {
                    Spacer(Modifier.size(38.dp))
                }

                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.6).sp
                            )
                        ) {
                            append("capydence")
                        }
                        withStyle(
                            SpanStyle(
                                color = CMRLimeMint,
                                fontWeight = FontWeight.Black
                            )
                        ) {
                            append(".")
                        }
                    },
                    fontSize = 24.sp
                )

                Spacer(Modifier.size(38.dp))
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Chibi Capi Hero Stage with luminous halo + playful speech pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(166.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(172.dp)) {
                    val c = Offset(size.width / 2f, size.height / 2f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color.White.copy(alpha = 0.36f), Color.White.copy(alpha = 0.08f), Color.Transparent),
                            center = c,
                            radius = size.minDimension * 0.50f
                        ),
                        radius = size.minDimension * 0.50f,
                        center = c
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.24f),
                        radius = size.minDimension * 0.40f,
                        center = c,
                        style = Stroke(width = 1.4.dp.toPx())
                    )
                }

                CapybaraMascot(
                    mood = capiMood,
                    size = 158.dp,
                    animated = true
                )

                // Cute contextual micro-bubble reacting to password privacy!
                val bubbleText = when {
                    focusedField == "password" && passwordVisible -> tr("Intip dikit 👀", "Peeking 👀")
                    focusedField == "password" -> tr("Aman! 🙈", "Safe! 🙈")
                    isSignUp -> tr("Yuk gabung!", "Join us!")
                    else -> "Hi! ✨"
                }
                Surface(
                    shape = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 4.dp),
                    color = Color.White,
                    shadowElevation = 4.dp,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 12.dp, end = 22.dp)
                ) {
                    Text(
                        text = bubbleText,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = CMRObsidian,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Elevated High-Contrast Auth Bento Card with Lightweight Animated Ornaments
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = cardBg,
                border = BorderStroke(1.2.dp, cardBorder),
                shadowElevation = if (isDark) 3.dp else 5.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    // Draw-phase animated subtle geometric ornaments (driven by shared ambientPhaseState, zero extra transitions!)
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val phase = ambientPhaseState.value
                        val accentAlpha = if (isDark) 0.13f else 0.08f
                        val orbX = size.width * (0.90f + 0.03f * cos(phase))
                        val orbY = size.height * (0.10f + 0.03f * sin(phase))
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(primaryAccent.copy(alpha = accentAlpha), Color.Transparent),
                                center = Offset(orbX, orbY),
                                radius = size.width * 0.34f
                            ),
                            radius = size.width * 0.34f,
                            center = Offset(orbX, orbY)
                        )
                        val orb2X = size.width * (0.08f + 0.03f * sin(phase * 0.8f))
                        val orb2Y = size.height * (0.92f + 0.02f * cos(phase * 0.8f))
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(waveEnd.copy(alpha = accentAlpha * 0.85f), Color.Transparent),
                                center = Offset(orb2X, orb2Y),
                                radius = size.width * 0.28f
                            ),
                            radius = size.width * 0.28f,
                            center = Offset(orb2X, orb2Y)
                        )
                        // Subtle orbital ring accent at top-right corner
                        drawCircle(
                            color = primaryAccent.copy(alpha = if (isDark) 0.14f else 0.09f),
                            radius = 34.dp.toPx(),
                            center = Offset(size.width - 14.dp.toPx(), 18.dp.toPx()),
                            style = Stroke(width = 1.dp.toPx())
                        )
                        // Twinkling micro-sparkles
                        val sAlpha1 = (0.20f + 0.24f * (0.5f + 0.5f * sin(phase * 1.5f))).coerceIn(0.10f, 0.45f)
                        val sAlpha2 = (0.20f + 0.24f * (0.5f + 0.5f * cos(phase * 1.5f))).coerceIn(0.10f, 0.45f)
                        drawCircle(
                            color = primaryAccent.copy(alpha = sAlpha1),
                            radius = 2.6.dp.toPx(),
                            center = Offset(size.width - 28.dp.toPx(), 32.dp.toPx())
                        )
                        drawCircle(
                            color = waveEnd.copy(alpha = sAlpha2),
                            radius = 2.0.dp.toPx(),
                            center = Offset(22.dp.toPx(), 26.dp.toPx())
                        )
                    }

                    // Crisp top gradient accent ribbon
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .align(Alignment.TopCenter)
                            .background(Brush.horizontalGradient(listOf(waveStart, waveMid, waveEnd)))
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(13.dp)
                    ) {
                        // Segmented Masuk | Daftar Pill Switcher
                        Surface(
                            shape = CircleShape,
                            color = if (isDark) DarkSoft else Color(0xFFF1EEFC),
                            border = BorderStroke(1.dp, cardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(4.dp)) {
                                Surface(
                                    onClick = {
                                        if (isSignUp) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            errorMsg = null
                                            focusedField = "none"
                                            isSignUp = false
                                        }
                                    },
                                    shape = CircleShape,
                                    color = if (!isSignUp) primaryAccent else Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("login_gateway_login")
                                ) {
                                    Text(
                                        text = tr("Masuk", "Log In"),
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (!isSignUp) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 10.dp)
                                    )
                                }
                                Surface(
                                    onClick = {
                                        if (!isSignUp) {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            errorMsg = null
                                            focusedField = "none"
                                            isSignUp = true
                                        }
                                    },
                                    shape = CircleShape,
                                    color = if (isSignUp) primaryAccent else Color.Transparent,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("login_gateway_signup")
                                ) {
                                    Text(
                                        text = tr("Daftar Baru", "Sign Up"),
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = if (isSignUp) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(vertical = 10.dp)
                                    )
                                }
                            }
                        }

                        // Smooth headline + form fields transition between Log In & Sign Up
                        AnimatedContent(
                            targetState = isSignUp,
                            transitionSpec = {
                                (fadeIn(tween(200)) + slideInHorizontally(tween(220)) { if (targetState) it / 10 else -it / 10 })
                                    .togetherWith(fadeOut(tween(130)) + slideOutHorizontally(tween(150)) { if (targetState) -it / 12 else it / 12 })
                            },
                            label = "auth_form_mode",
                            modifier = Modifier.fillMaxWidth()
                        ) { signUpMode ->
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = primaryAccent.copy(alpha = 0.11f)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (signUpMode) Icons.Default.AutoAwesome else Icons.Default.WbSunny,
                                                contentDescription = null,
                                                tint = primaryAccent,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = if (signUpMode) {
                                                    tr("Akun Baru · Gratis Selamanya", "New Account · Free Forever")
                                                } else {
                                                    tr("Ruang Fokus & Ritme Harian", "Your Daily Focus & Rhythm")
                                                },
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = primaryAccent
                                            )
                                        }
                                    }
                                    Text(
                                        text = if (signUpMode) {
                                            tr("Mulai Perjalananmu", "Start Your Rhythm")
                                        } else {
                                            tr("Selamat Datang Kembali", "Welcome Back")
                                        },
                                        fontSize = 21.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        text = if (signUpMode) {
                                            tr(
                                                "Satu akun untuk sinkronisasi Circle Kelas & asisten Capi AI.",
                                                "One account to sync Class Circles & unlock Capi AI."
                                            )
                                        } else {
                                            tr(
                                                "Jadwal kuliah, tugas kelas, dan Capi AI sudah menunggumu.",
                                                "Your class schedules, tasks, and Capi AI are ready for you."
                                            )
                                        },
                                        fontSize = 12.sp,
                                        lineHeight = 17.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier.padding(horizontal = 6.dp)
                                    )
                                }

                                if (signUpMode) {
                                    HighContrastAuthField(
                                        value = nameInput,
                                        onValueChange = { nameInput = it; errorMsg = null },
                                        placeholder = tr("Nama panggilanmu", "Your name"),
                                        icon = Icons.Default.Person,
                                        isDark = isDark,
                                        accentColor = primaryAccent,
                                        imeAction = ImeAction.Next,
                                        onFocusChange = { if (it) focusedField = "name" },
                                        modifier = Modifier.testTag("login_input_name")
                                    )
                                }

                                HighContrastAuthField(
                                    value = emailInput,
                                    onValueChange = { emailInput = it; errorMsg = null },
                                    placeholder = "capy@email.com",
                                    icon = Icons.Default.Email,
                                    isDark = isDark,
                                    accentColor = primaryAccent,
                                    keyboardType = KeyboardType.Email,
                                    imeAction = ImeAction.Next,
                                    onFocusChange = { if (it) focusedField = "email" },
                                    modifier = Modifier.testTag("login_input_email")
                                )

                                HighContrastAuthField(
                                    value = passwordInput,
                                    onValueChange = { passwordInput = it; errorMsg = null },
                                    placeholder = tr("Kata sandi (min. 6 karakter)", "Password (min. 6 chars)"),
                                    icon = Icons.Default.Key,
                                    isDark = isDark,
                                    accentColor = primaryAccent,
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Done,
                                    isPassword = true,
                                    passwordVisible = passwordVisible,
                                    onTogglePassword = { passwordVisible = !passwordVisible },
                                    onFocusChange = { if (it) focusedField = "password" },
                                    onDone = triggerManualSubmit,
                                    modifier = Modifier.testTag("login_input_password")
                                )
                            }
                        }

                        if (errorMsg != null) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = CMRDanger.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, CMRDanger.copy(alpha = 0.36f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = errorMsg ?: "",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isDark) DarkDanger else CMRDanger,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                )
                            }
                        }

                        // Primary Tactile CTA Button (Optimized: zero idle infinite transition)
                        KineticPrimaryPillButton(
                            text = if (isSignUp) tr("DAFTAR & MULAI", "CREATE ACCOUNT") else tr("MASUK SEKARANG", "SIGN IN NOW"),
                            icon = if (isSignUp) Icons.Default.AutoAwesome else Icons.AutoMirrored.Filled.ArrowForward,
                            isLoading = isBusy,
                            enabled = !isBusy,
                            gradientColors = if (isSignUp) listOf(CMRTeal, Color(0xFF2563EB)) else listOf(CMRPrimary, CMRPrimaryPurple),
                            onClick = triggerManualSubmit,
                            modifier = Modifier.testTag("login_submit_btn")
                        )

                        // Divider
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                            Text(
                                text = tr("atau lanjut cepat", "or continue with"),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            HorizontalDivider(modifier = Modifier.weight(1f), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                        }

                        // High-Contrast Kinetic Google Pill Button
                        KineticGooglePillButton(
                            text = tr("Lanjutkan dengan Google", "Continue with Google"),
                            enabled = !isBusy,
                            isDark = isDark,
                            onClick = triggerGoogle,
                            modifier = Modifier.testTag("login_google_btn")
                        )

                        // High-Contrast Kinetic Guest Pill Button
                        KineticGuestPillButton(
                            title = tr("Coba sebagai Tamu", "Try as Guest"),
                            subtitle = tr("Tersimpan lokal · Capi AI & Circle Kelas terkunci", "Saved locally · Capi AI & Class Circles locked"),
                            enabled = !isBusy,
                            isDark = isDark,
                            onClick = triggerGuest,
                            modifier = Modifier.testTag("login_gateway_guest")
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = tr(
                    "Data tersinkron aman · Kamu bisa ganti akun kapan saja di Pengaturan",
                    "Securely synced · Switch accounts anytime in Settings"
                ),
                fontSize = 10.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(18.dp))
        }
    }
}

@Composable
private fun LoginPanoramicWaveCanvas(
    startColor: Color,
    midColor: Color,
    endColor: Color,
    phaseState: State<Float>
) {
    val wavePath = remember { Path() }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val baseY = h * 0.36f
        val driftY = sin(phaseState.value) * h * 0.015f

        wavePath.reset()
        wavePath.moveTo(0f, 0f)
        wavePath.lineTo(w, 0f)
        wavePath.lineTo(w, baseY + driftY)
        wavePath.cubicTo(
            w * 0.72f, baseY + h * 0.07f - driftY,
            w * 0.28f, baseY - h * 0.05f + driftY,
            0f, baseY + h * 0.03f - driftY
        )
        wavePath.close()

        drawPath(
            path = wavePath,
            brush = Brush.linearGradient(
                colors = listOf(startColor, midColor, endColor),
                start = Offset(0f, 0f),
                end = Offset(w, baseY)
            )
        )
    }
}

@Composable
private fun KineticPrimaryPillButton(
    text: String,
    icon: ImageVector,
    isLoading: Boolean,
    enabled: Boolean,
    gradientColors: List<Color>,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "primary_btn_scale"
    )
    val iconSlideState = animateFloatAsState(
        targetValue = if (isPressed) 6f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "primary_btn_icon_slide"
    )

    Surface(
        shape = CircleShape,
        color = Color.Transparent,
        shadowElevation = if (isPressed) 1.dp else 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(52.dp)
            .graphicsLayer {
                scaleX = scaleState.value
                scaleY = scaleState.value
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.horizontalGradient(gradientColors)),
            contentAlignment = Alignment.Center
        ) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.4.dp, color = Color.White)
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .size(18.dp)
                            .graphicsLayer { translationX = iconSlideState.value }
                    )
                    Text(
                        text = text,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 0.8.sp,
                        color = Color.White
                    )
                }
            }
        }
    }
}

@Composable
private fun KineticGooglePillButton(
    text: String,
    enabled: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.955f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "google_btn_scale"
    )
    val logoSpinState = animateFloatAsState(
        targetValue = if (isPressed) 22f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "google_logo_tilt"
    )

    Surface(
        shape = CircleShape,
        color = if (isDark) DarkSoft else Color(0xFFF8F7FC),
        border = BorderStroke(1.2.dp, if (isDark) DarkBorder else Color(0xFFD8D2F0)),
        shadowElevation = if (isPressed) 0.dp else 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .graphicsLayer {
                scaleX = scaleState.value
                scaleY = scaleState.value
            }
            .clip(CircleShape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                onClick()
            }
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.graphicsLayer { rotationZ = logoSpinState.value }) {
                GoogleLogoIcon(size = 18.dp)
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = text,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun KineticGuestPillButton(
    title: String,
    subtitle: String,
    enabled: Boolean,
    isDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) 0.965f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "guest_btn_scale"
    )
    val arrowShiftState = animateFloatAsState(
        targetValue = if (isPressed) 8f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "guest_arrow_shift"
    )

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isDark) DarkBg.copy(alpha = 0.72f) else Color(0xFFF3F0FA),
        border = BorderStroke(1.dp, if (isDark) DarkBorder.copy(alpha = 0.7f) else Color(0xFFE0D9F5)),
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scaleState.value
                scaleY = scaleState.value
            }
            .clip(RoundedCornerShape(18.dp))
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = (if (isDark) DarkPrimary else CMRPrimary).copy(alpha = 0.14f),
                    modifier = Modifier.size(32.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.PersonOutline,
                            contentDescription = null,
                            tint = if (isDark) DarkPrimary else CMRPrimary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                }
                Column {
                    Text(
                        text = title,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        fontSize = 10.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer { translationX = arrowShiftState.value }
            )
        }
    }
}

@Composable
private fun HighContrastAuthField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    icon: ImageVector,
    isDark: Boolean,
    accentColor: Color,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    isPassword: Boolean = false,
    passwordVisible: Boolean = false,
    onTogglePassword: (() -> Unit)? = null,
    onFocusChange: (Boolean) -> Unit = {},
    onDone: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = true,
        placeholder = {
            Text(
                text = placeholder,
                fontSize = 13.5.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
            )
        },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(19.dp)
            )
        },
        trailingIcon = if (isPassword && onTogglePassword != null) {
            {
                IconButton(onClick = onTogglePassword) {
                    Icon(
                        imageVector = if (passwordVisible) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        } else null,
        visualTransformation = if (isPassword && !passwordVisible) {
            PasswordVisualTransformation()
        } else {
            VisualTransformation.None
        },
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
        keyboardActions = KeyboardActions(onDone = { onDone?.invoke() }),
        shape = RoundedCornerShape(18.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedContainerColor = if (isDark) DarkSoft else Color.White,
            unfocusedContainerColor = if (isDark) DarkBg.copy(alpha = 0.70f) else Color(0xFFF6F4FD),
            focusedBorderColor = accentColor,
            unfocusedBorderColor = if (isDark) DarkBorder else Color(0xFFD6CEFA)
        ),
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { onFocusChange(it.isFocused) }
    )
}
