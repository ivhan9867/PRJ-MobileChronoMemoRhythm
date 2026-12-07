package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.tr
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class CapybaraMood {
    CHILL_FLOAT,
    ORGANIZER,
    FOCUS_MUSIC,
    HERO_WAVE
}

/**
 * Animated Capybara mascot ("Capi") drawn natively with Jetpack Compose Canvas.
 * Lightweight, DPI-independent, and tuned to ChronoMemo's brand palette.
 */
@Composable
fun CapybaraMascot(
    mood: CapybaraMood,
    modifier: Modifier = Modifier,
    size: Dp = 210.dp
) {
    val infinite = rememberInfiniteTransition(label = "capybara_mascot")

    // Smooth vertical breathing / bobbing motion
    val bobPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bob_phase"
    )

    // Secondary slower float for props (cap, cards, yuzu, sparkles)
    val propPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "prop_phase"
    )

    // Natural eye blink cycle: open most of the time, crisp blink near the end of cycle
    val blinkCycle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = keyframes {
                durationMillis = 4200
                0f at 0
                0f at 3700
                1f at 3850
                0f at 4020
                0f at 4200
            },
            repeatMode = RepeatMode.Restart
        ),
        label = "blink_cycle"
    )

    // Wave / ear wiggle oscillation
    val waveAngle by infinite.animateFloat(
        initialValue = -10f,
        targetValue = 14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wave_angle"
    )

    val bobY = sin(bobPhase)
    val swayX = cos(propPhase)
    val propY = sin(propPhase)

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val unit = minOf(w, h)
        val cx = w * 0.5f
        val cy = h * 0.54f

        when (mood) {
            CapybaraMood.CHILL_FLOAT -> drawChillFloatScene(
                cx = cx,
                cy = cy,
                u = unit,
                bobY = bobY,
                propY = propY,
                swayX = swayX,
                blink = blinkCycle
            )
            CapybaraMood.ORGANIZER -> drawOrganizerScene(
                cx = cx,
                cy = cy,
                u = unit,
                bobY = bobY,
                propY = propY,
                swayX = swayX,
                blink = blinkCycle,
                waveAngle = waveAngle
            )
            CapybaraMood.FOCUS_MUSIC -> drawFocusMusicScene(
                cx = cx,
                cy = cy,
                u = unit,
                bobY = bobY,
                propY = propY,
                swayX = swayX,
                blink = blinkCycle
            )
            CapybaraMood.HERO_WAVE -> drawHeroWaveScene(
                cx = cx,
                cy = cy,
                u = unit,
                bobY = bobY,
                propY = propY,
                swayX = swayX,
                blink = blinkCycle,
                waveAngle = waveAngle
            )
        }
    }
}

private val FurHighlight3D = Color(0xFFF3CFA6)
private val FurLight = Color(0xFFDFAD7E)
private val FurMain = Color(0xFFC48A5A)
private val FurShadow = Color(0xFF8C5832)
private val FurDeepAO = Color(0xFF5D371D)
private val BellyCreamLight = Color(0xFFFFF1DF)
private val BellyCream = Color(0xFFF0D4B4)
private val SnoutLight = Color(0xFF8E5D3D)
private val SnoutDark = Color(0xFF5E3A22)
private val FeatureDark = Color(0xFF2B180E)
private val CheekBlush = Color(0xFFFF8BB3)
private val YuzuOrange = Color(0xFFFF981A)
private val YuzuHighlight = Color(0xFFFFE57F)
private val YuzuShadow = Color(0xFFD96B08)
private val YuzuLeaf = Color(0xFF10B981)

private fun DrawScope.drawChillFloatScene(
    cx: Float,
    cy: Float,
    u: Float,
    bobY: Float,
    propY: Float,
    swayX: Float,
    blink: Float
) {
    val floatOffset = bobY * u * 0.032f

    // Soft glowing water halo
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
            center = Offset(cx, cy + u * 0.22f),
            radius = u * 0.44f
        ),
        topLeft = Offset(cx - u * 0.44f, cy + u * 0.06f),
        size = Size(u * 0.88f, u * 0.30f)
    )

    // Floating moon & clock sparkles in background
    drawFourPointStar(
        center = Offset(cx - u * 0.34f, cy - u * 0.26f + propY * u * 0.025f),
        radius = u * 0.042f,
        color = Color(0xFFFDE68A)
    )
    drawFourPointStar(
        center = Offset(cx + u * 0.36f, cy - u * 0.18f - propY * u * 0.02f),
        radius = u * 0.032f,
        color = Color.White.copy(alpha = 0.88f)
    )
    drawCircle(
        color = Color(0xFF93C5FD).copy(alpha = 0.65f),
        radius = u * 0.022f,
        center = Offset(cx + u * 0.28f, cy - u * 0.34f + bobY * u * 0.02f)
    )

    translate(top = floatOffset) {
        // Back half of glossy Indigo-Sky floatie ring
        drawOval(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF38BDF8), CMRPrimary),
                start = Offset(cx - u * 0.34f, cy + u * 0.06f),
                end = Offset(cx + u * 0.34f, cy + u * 0.28f)
            ),
            topLeft = Offset(cx - u * 0.35f, cy + u * 0.07f),
            size = Size(u * 0.70f, u * 0.23f)
        )
        drawOval(
            color = Color(0xFF1E3A8A).copy(alpha = 0.35f),
            topLeft = Offset(cx - u * 0.22f, cy + u * 0.12f),
            size = Size(u * 0.44f, u * 0.11f)
        )

        // Capybara lounging body
        drawCapybaraBody(
            cx = cx,
            cy = cy + u * 0.02f,
            u = u,
            scale = 0.92f,
            tiltDeg = swayX * 2.2f
        )

        // Cozy front rim of the floatie ring overlapping lower belly
        drawArc(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF60A5FA), Color(0xFF6366F1), Color(0xFF818CF8)),
                start = Offset(cx - u * 0.35f, cy + u * 0.14f),
                end = Offset(cx + u * 0.35f, cy + u * 0.28f)
            ),
            startAngle = 8f,
            sweepAngle = 164f,
            useCenter = false,
            topLeft = Offset(cx - u * 0.33f, cy + u * 0.09f),
            size = Size(u * 0.66f, u * 0.20f),
            style = Stroke(width = u * 0.065f, cap = StrokeCap.Round)
        )
        // Specular highlight on floatie
        drawArc(
            color = Color.White.copy(alpha = 0.45f),
            startAngle = 28f,
            sweepAngle = 55f,
            useCenter = false,
            topLeft = Offset(cx - u * 0.30f, cy + u * 0.11f),
            size = Size(u * 0.60f, u * 0.16f),
            style = Stroke(width = u * 0.018f, cap = StrokeCap.Round)
        )

        // Capybara head (relaxed happy eyes)
        drawCapybaraHead(
            cx = cx + u * 0.02f,
            cy = cy - u * 0.11f,
            u = u,
            scale = 0.96f,
            blink = blink,
            relaxedEyes = true,
            earTilt = swayX * 4f
        )

        // Iconic golden Yuzu balanced on top of head!
        val yuzuCenter = Offset(cx + u * 0.03f, cy - u * 0.295f + propY * u * 0.012f)
        drawYuzuFruit(center = yuzuCenter, radius = u * 0.062f)
    }

    // Subtle animated water ripples beneath floatie
    val rippleShift = swayX * u * 0.03f
    drawLine(
        color = Color.White.copy(alpha = 0.5f),
        start = Offset(cx - u * 0.30f + rippleShift, cy + u * 0.33f),
        end = Offset(cx - u * 0.10f + rippleShift, cy + u * 0.33f),
        strokeWidth = u * 0.016f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color.White.copy(alpha = 0.4f),
        start = Offset(cx + u * 0.06f - rippleShift, cy + u * 0.35f),
        end = Offset(cx + u * 0.28f - rippleShift, cy + u * 0.35f),
        strokeWidth = u * 0.014f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawOrganizerScene(
    cx: Float,
    cy: Float,
    u: Float,
    bobY: Float,
    propY: Float,
    swayX: Float,
    blink: Float,
    waveAngle: Float
) {
    val bounce = bobY * u * 0.026f

    // Ground soft shadow
    drawOval(
        color = Color(0xFF1E293B).copy(alpha = 0.16f),
        topLeft = Offset(cx - u * 0.26f, cy + u * 0.28f),
        size = Size(u * 0.52f, u * 0.08f)
    )

    // Floating mini Calendar Card on left
    val calPos = Offset(cx - u * 0.33f, cy - u * 0.14f + propY * u * 0.035f)
    rotate(degrees = -10f + swayX * 3f, pivot = calPos) {
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(calPos.x - u * 0.10f, calPos.y - u * 0.09f),
            size = Size(u * 0.20f, u * 0.18f),
            cornerRadius = CornerRadius(u * 0.03f)
        )
        drawRoundRect(
            color = CMRPrimary,
            topLeft = Offset(calPos.x - u * 0.10f, calPos.y - u * 0.09f),
            size = Size(u * 0.20f, u * 0.055f),
            cornerRadius = CornerRadius(u * 0.025f)
        )
        // Mini date grid dots
        for (row in 0..1) {
            for (col in 0..2) {
                drawCircle(
                    color = if (row == 0 && col == 1) CMRTeal else Color(0xFFCBD5E1),
                    radius = u * 0.012f,
                    center = Offset(
                        calPos.x - u * 0.05f + col * u * 0.05f,
                        calPos.y + u * 0.005f + row * u * 0.042f
                    )
                )
            }
        }
    }

    // Floating Checklist Card on right
    val checkPos = Offset(cx + u * 0.34f, cy - u * 0.10f - propY * u * 0.032f)
    rotate(degrees = 11f - swayX * 3f, pivot = checkPos) {
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(checkPos.x - u * 0.105f, checkPos.y - u * 0.075f),
            size = Size(u * 0.21f, u * 0.15f),
            cornerRadius = CornerRadius(u * 0.03f)
        )
        // Green check badge
        drawCircle(
            color = CMRSuccess,
            radius = u * 0.024f,
            center = Offset(checkPos.x - u * 0.055f, checkPos.y - u * 0.022f)
        )
        drawLine(
            color = Color(0xFF64748B),
            start = Offset(checkPos.x - u * 0.015f, checkPos.y - u * 0.022f),
            end = Offset(checkPos.x + u * 0.07f, checkPos.y - u * 0.022f),
            strokeWidth = u * 0.016f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = CMRPrimary.copy(alpha = 0.6f),
            radius = u * 0.018f,
            center = Offset(checkPos.x - u * 0.055f, checkPos.y + u * 0.032f)
        )
        drawLine(
            color = Color(0xFF94A3B8),
            start = Offset(checkPos.x - u * 0.015f, checkPos.y + u * 0.032f),
            end = Offset(checkPos.x + u * 0.055f, checkPos.y + u * 0.032f),
            strokeWidth = u * 0.014f,
            cap = StrokeCap.Round
        )
    }

    translate(top = bounce) {
        // Capybara body with student crossbody satchel strap
        drawCapybaraBody(
            cx = cx,
            cy = cy + u * 0.05f,
            u = u,
            scale = 0.96f,
            tiltDeg = swayX * 1.8f,
            showPaws = true
        )

        // Teal student satchel strap across body
        drawLine(
            color = CMRTeal,
            start = Offset(cx - u * 0.13f, cy - u * 0.03f),
            end = Offset(cx + u * 0.15f, cy + u * 0.15f),
            strokeWidth = u * 0.032f,
            cap = StrokeCap.Round
        )
        // Mini satchel pouch
        drawRoundRect(
            color = Color(0xFF0F766E),
            topLeft = Offset(cx + u * 0.08f, cy + u * 0.10f),
            size = Size(u * 0.12f, u * 0.10f),
            cornerRadius = CornerRadius(u * 0.025f)
        )
        drawCircle(
            color = Color(0xFFFDE68A),
            radius = u * 0.014f,
            center = Offset(cx + u * 0.14f, cy + u * 0.145f)
        )

        // Capybara head + cute round smart glasses
        drawCapybaraHead(
            cx = cx,
            cy = cy - u * 0.12f,
            u = u,
            scale = 1.0f,
            blink = blink,
            relaxedEyes = false,
            earTilt = waveAngle * 0.25f,
            withGlasses = true
        )
    }

    drawFourPointStar(
        center = Offset(cx - u * 0.18f, cy - u * 0.34f + bobY * u * 0.02f),
        radius = u * 0.032f,
        color = Color(0xFFFDE68A)
    )
}

private fun DrawScope.drawFocusMusicScene(
    cx: Float,
    cy: Float,
    u: Float,
    bobY: Float,
    propY: Float,
    swayX: Float,
    blink: Float
) {
    val floatOffset = bobY * u * 0.03f

    // Glowing Pomodoro progress halo behind capybara
    drawCircle(
        color = Color.White.copy(alpha = 0.16f),
        radius = u * 0.34f,
        center = Offset(cx, cy - u * 0.02f),
        style = Stroke(width = u * 0.026f)
    )
    drawArc(
        brush = Brush.sweepGradient(
            colors = listOf(Color(0xFF34D399), Color(0xFF38BDF8), Color(0xFFC084FC), Color(0xFF34D399))
        ),
        startAngle = -90f + swayX * 20f,
        sweepAngle = 250f,
        useCenter = false,
        topLeft = Offset(cx - u * 0.34f, cy - u * 0.36f),
        size = Size(u * 0.68f, u * 0.68f),
        style = Stroke(width = u * 0.028f, cap = StrokeCap.Round)
    )

    // Floating musical notes
    drawMusicNote(
        origin = Offset(cx - u * 0.34f, cy - u * 0.20f + propY * u * 0.04f),
        scale = u * 0.085f,
        color = Color(0xFFFDE68A)
    )
    drawMusicNote(
        origin = Offset(cx + u * 0.31f, cy - u * 0.24f - propY * u * 0.035f),
        scale = u * 0.07f,
        color = Color(0xFF67E8F9)
    )
    drawFourPointStar(
        center = Offset(cx + u * 0.35f, cy + u * 0.10f + bobY * u * 0.02f),
        radius = u * 0.03f,
        color = Color.White.copy(alpha = 0.85f)
    )

    translate(top = floatOffset) {
        drawCapybaraBody(
            cx = cx,
            cy = cy + u * 0.07f,
            u = u,
            scale = 0.94f,
            tiltDeg = swayX * 2.5f,
            showPaws = true
        )

        drawCapybaraHead(
            cx = cx,
            cy = cy - u * 0.10f,
            u = u,
            scale = 1.0f,
            blink = blink,
            relaxedEyes = true,
            earTilt = swayX * 3f
        )

        // Stylish Over-Ear Focus Headphones
        val headTopY = cy - u * 0.25f
        drawArc(
            brush = Brush.linearGradient(listOf(CMRRose, CMRPrimaryPurple, CMRSky)),
            startAngle = 192f,
            sweepAngle = 156f,
            useCenter = false,
            topLeft = Offset(cx - u * 0.195f, headTopY - u * 0.02f),
            size = Size(u * 0.39f, u * 0.29f),
            style = Stroke(width = u * 0.038f, cap = StrokeCap.Round)
        )
        // Left & right ear cups
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFFEC4899), CMRPrimaryPurple)),
            topLeft = Offset(cx - u * 0.23f, cy - u * 0.165f),
            size = Size(u * 0.072f, u * 0.115f),
            cornerRadius = CornerRadius(u * 0.035f)
        )
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFFEC4899), CMRPrimaryPurple)),
            topLeft = Offset(cx + u * 0.158f, cy - u * 0.165f),
            size = Size(u * 0.072f, u * 0.115f),
            cornerRadius = CornerRadius(u * 0.035f)
        )
        // Subtle pulsing acoustic wave rings outside right cup
        val pulseAlpha = ((bobY + 1f) * 0.35f + 0.15f).coerceIn(0.1f, 0.7f)
        drawArc(
            color = Color.White.copy(alpha = pulseAlpha),
            startAngle = -35f,
            sweepAngle = 70f,
            useCenter = false,
            topLeft = Offset(cx + u * 0.21f, cy - u * 0.17f),
            size = Size(u * 0.09f, u * 0.12f),
            style = Stroke(width = u * 0.014f, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawHeroWaveScene(
    cx: Float,
    cy: Float,
    u: Float,
    bobY: Float,
    propY: Float,
    swayX: Float,
    blink: Float,
    waveAngle: Float
) {
    val floatOffset = bobY * u * 0.028f

    // Radiant Taurus AI aura behind hero capybara
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF93C5FD).copy(alpha = 0.40f), Color.Transparent),
            center = Offset(cx, cy - u * 0.05f),
            radius = u * 0.44f
        ),
        radius = u * 0.44f,
        center = Offset(cx, cy - u * 0.05f)
    )

    // Sparkling Taurus AI stars around
    drawFourPointStar(
        center = Offset(cx - u * 0.35f, cy - u * 0.22f + propY * u * 0.025f),
        radius = u * 0.052f,
        color = Color(0xFFFDE68A)
    )
    drawFourPointStar(
        center = Offset(cx + u * 0.35f, cy - u * 0.06f - propY * u * 0.025f),
        radius = u * 0.038f,
        color = Color(0xFF67E8F9)
    )
    drawFourPointStar(
        center = Offset(cx - u * 0.26f, cy + u * 0.14f - bobY * u * 0.02f),
        radius = u * 0.026f,
        color = Color.White.copy(alpha = 0.85f)
    )

    translate(top = floatOffset) {
        // Cheering raised paw (waving playfully like Image 1!)
        val pawPivot = Offset(cx - u * 0.15f, cy + u * 0.02f)
        rotate(degrees = -34f + waveAngle, pivot = pawPivot) {
            drawRoundRect(
                color = FurMain,
                topLeft = Offset(pawPivot.x - u * 0.045f, pawPivot.y - u * 0.22f),
                size = Size(u * 0.09f, u * 0.23f),
                cornerRadius = CornerRadius(u * 0.045f)
            )
            // Cute dark paw tip
            drawOval(
                color = SnoutDark,
                topLeft = Offset(pawPivot.x - u * 0.045f, pawPivot.y - u * 0.23f),
                size = Size(u * 0.09f, u * 0.065f)
            )
        }

        // Hero Capybara body with cozy indigo hoodie/scarf accent
        drawCapybaraBody(
            cx = cx + u * 0.02f,
            cy = cy + u * 0.10f,
            u = u,
            scale = 0.96f,
            tiltDeg = -3f + swayX * 2f,
            showPaws = false
        )
        // Stylish ChronoMemo Indigo-Rose scarf/collar
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFF38BDF8), CMRPrimary, CMRPrimaryPurple)),
            topLeft = Offset(cx - u * 0.16f, cy - u * 0.01f),
            size = Size(u * 0.35f, u * 0.068f),
            cornerRadius = CornerRadius(u * 0.034f)
        )

        // Hero Capybara head
        drawCapybaraHead(
            cx = cx + u * 0.02f,
            cy = cy - u * 0.10f,
            u = u,
            scale = 1.02f,
            blink = blink,
            relaxedEyes = false,
            earTilt = waveAngle * 0.3f,
            bigSmile = true
        )

        // Floating Cyan-Blue Cap hovering playfully above ear (inspired by Image 1's floating cap!)
        val capPos = Offset(cx + u * 0.20f + swayX * u * 0.02f, cy - u * 0.31f + propY * u * 0.03f)
        rotate(degrees = 18f + swayX * 6f, pivot = capPos) {
            // Cap dome
            drawArc(
                brush = Brush.linearGradient(listOf(Color(0xFF38BDF8), Color(0xFF2563EB))),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(capPos.x - u * 0.10f, capPos.y - u * 0.065f),
                size = Size(u * 0.20f, u * 0.13f)
            )
            // Cap visor / brim
            drawOval(
                color = Color(0xFF1D4ED8),
                topLeft = Offset(capPos.x - u * 0.02f, capPos.y - u * 0.012f),
                size = Size(u * 0.16f, u * 0.042f)
            )
            // Cap button on top
            drawCircle(
                color = Color(0xFFBAE6FD),
                radius = u * 0.014f,
                center = Offset(capPos.x, capPos.y - u * 0.068f)
            )
        }
    }
}

private fun DrawScope.drawCapybaraBody(
    cx: Float,
    cy: Float,
    u: Float,
    scale: Float,
    tiltDeg: Float = 0f,
    showPaws: Boolean = false
) {
    val bw = u * 0.45f * scale
    val bh = u * 0.35f * scale

    rotate(degrees = tiltDeg, pivot = Offset(cx, cy)) {
        // Soft 3D contact shadow under body
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(FurDeepAO.copy(alpha = 0.34f), Color.Transparent),
                center = Offset(cx, cy + bh * 0.48f),
                radius = bw * 0.56f
            ),
            topLeft = Offset(cx - bw * 0.52f, cy + bh * 0.34f),
            size = Size(bw * 1.04f, bh * 0.28f)
        )

        // Plump 3D spherical-shaded body
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(FurHighlight3D, FurLight, FurMain, FurShadow),
                center = Offset(cx - bw * 0.16f, cy - bh * 0.22f),
                radius = bw * 0.72f
            ),
            topLeft = Offset(cx - bw * 0.5f, cy - bh * 0.45f),
            size = Size(bw, bh)
        )

        // Subtle warm top-left specular clay sheen on shoulder/back
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                center = Offset(cx - bw * 0.18f, cy - bh * 0.24f),
                radius = bw * 0.28f
            ),
            topLeft = Offset(cx - bw * 0.42f, cy - bh * 0.40f),
            size = Size(bw * 0.48f, bh * 0.34f)
        )

        // Soft 3D plush cream belly with radial highlight
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(BellyCreamLight, BellyCream, FurLight.copy(alpha = 0.85f)),
                center = Offset(cx - bw * 0.05f, cy + bh * 0.04f),
                radius = bw * 0.36f
            ),
            topLeft = Offset(cx - bw * 0.29f, cy - bh * 0.16f),
            size = Size(bw * 0.58f, bh * 0.62f)
        )

        // Ambient occlusion shadow directly under head/chin on top of torso
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(FurDeepAO.copy(alpha = 0.32f), Color.Transparent),
                center = Offset(cx, cy - bh * 0.22f),
                radius = bw * 0.36f
            ),
            topLeft = Offset(cx - bw * 0.34f, cy - bh * 0.36f),
            size = Size(bw * 0.68f, bh * 0.28f)
        )

        // Soft rim light along lower edge for 3D bounce light
        drawArc(
            color = Color.White.copy(alpha = 0.22f),
            startAngle = 20f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(cx - bw * 0.47f, cy - bh * 0.42f),
            size = Size(bw * 0.94f, bh * 0.94f),
            style = Stroke(width = u * 0.011f, cap = StrokeCap.Round)
        )

        if (showPaws) {
            // 3D rounded stubby front paws with specular highlight
            listOf(cx - bw * 0.32f, cx + bw * 0.12f).forEach { pawLeft ->
                drawRoundRect(
                    brush = Brush.radialGradient(
                        colors = listOf(SnoutLight, SnoutDark, FeatureDark),
                        center = Offset(pawLeft + bw * 0.08f, cy + bh * 0.36f),
                        radius = bw * 0.20f
                    ),
                    topLeft = Offset(pawLeft, cy + bh * 0.30f),
                    size = Size(bw * 0.20f, bh * 0.28f),
                    cornerRadius = CornerRadius(u * 0.04f)
                )
                drawOval(
                    color = Color.White.copy(alpha = 0.22f),
                    topLeft = Offset(pawLeft + bw * 0.04f, cy + bh * 0.33f),
                    size = Size(bw * 0.09f, bh * 0.07f)
                )
            }
        }
    }
}

private fun DrawScope.drawCapybaraHead(
    cx: Float,
    cy: Float,
    u: Float,
    scale: Float,
    blink: Float,
    relaxedEyes: Boolean,
    earTilt: Float = 0f,
    withGlasses: Boolean = false,
    bigSmile: Boolean = false
) {
    val hw = u * 0.37f * scale
    val hh = u * 0.28f * scale

    // 3D shaded left & right rounded ears
    rotate(degrees = -14f + earTilt, pivot = Offset(cx - hw * 0.38f, cy - hh * 0.36f)) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(SnoutLight, SnoutDark, FeatureDark),
                center = Offset(cx - hw * 0.39f, cy - hh * 0.46f),
                radius = hw * 0.18f
            ),
            topLeft = Offset(cx - hw * 0.46f, cy - hh * 0.56f),
            size = Size(hw * 0.20f, hh * 0.32f)
        )
        drawOval(
            color = FurHighlight3D.copy(alpha = 0.55f),
            topLeft = Offset(cx - hw * 0.42f, cy - hh * 0.49f),
            size = Size(hw * 0.10f, hh * 0.17f)
        )
    }
    rotate(degrees = 14f - earTilt, pivot = Offset(cx + hw * 0.38f, cy - hh * 0.36f)) {
        drawOval(
            brush = Brush.radialGradient(
                colors = listOf(SnoutLight, SnoutDark, FeatureDark),
                center = Offset(cx + hw * 0.33f, cy - hh * 0.46f),
                radius = hw * 0.18f
            ),
            topLeft = Offset(cx + hw * 0.26f, cy - hh * 0.56f),
            size = Size(hw * 0.20f, hh * 0.32f)
        )
        drawOval(
            color = FurHighlight3D.copy(alpha = 0.55f),
            topLeft = Offset(cx + hw * 0.32f, cy - hh * 0.49f),
            size = Size(hw * 0.10f, hh * 0.17f)
        )
    }

    // 3D Clay-Shaded Iconic Boxy-Rounded Capybara Head
    drawRoundRect(
        brush = Brush.radialGradient(
            colors = listOf(FurHighlight3D, FurLight, FurMain, FurShadow),
            center = Offset(cx - hw * 0.14f, cy - hh * 0.26f),
            radius = hw * 0.78f
        ),
        topLeft = Offset(cx - hw * 0.5f, cy - hh * 0.5f),
        size = Size(hw, hh),
        cornerRadius = CornerRadius(hh * 0.48f, hh * 0.48f)
    )

    // Soft glossy forehead clay specular sheen
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.34f), Color.Transparent),
            center = Offset(cx - hw * 0.12f, cy - hh * 0.30f),
            radius = hw * 0.26f
        ),
        topLeft = Offset(cx - hw * 0.34f, cy - hh * 0.45f),
        size = Size(hw * 0.48f, hh * 0.28f)
    )

    // 3D plush protruding snout/muzzle with soft shadow underneath
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(FurDeepAO.copy(alpha = 0.26f), Color.Transparent),
            center = Offset(cx, cy + hh * 0.26f),
            radius = hw * 0.32f
        ),
        topLeft = Offset(cx - hw * 0.30f, cy + hh * 0.08f),
        size = Size(hw * 0.60f, hh * 0.42f)
    )
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(FurLight, Color(0xFFB77B4F), FurShadow),
            center = Offset(cx - hw * 0.06f, cy + hh * 0.12f),
            radius = hw * 0.34f
        ),
        topLeft = Offset(cx - hw * 0.27f, cy - hh * 0.02f),
        size = Size(hw * 0.54f, hh * 0.46f)
    )

    // Soft 3D radial rosy cheeks
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(CheekBlush.copy(alpha = 0.60f), Color.Transparent),
            center = Offset(cx - hw * 0.32f, cy + hh * 0.14f),
            radius = hw * 0.12f
        ),
        topLeft = Offset(cx - hw * 0.44f, cy + hh * 0.03f),
        size = Size(hw * 0.24f, hh * 0.22f)
    )
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(CheekBlush.copy(alpha = 0.60f), Color.Transparent),
            center = Offset(cx + hw * 0.32f, cy + hh * 0.14f),
            radius = hw * 0.12f
        ),
        topLeft = Offset(cx + hw * 0.20f, cy + hh * 0.03f),
        size = Size(hw * 0.24f, hh * 0.22f)
    )

    // 3D glossy nose button
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(SnoutLight, SnoutDark, FeatureDark),
            center = Offset(cx - hw * 0.03f, cy + hh * 0.07f),
            radius = hw * 0.16f
        ),
        topLeft = Offset(cx - hw * 0.125f, cy + hh * 0.025f),
        size = Size(hw * 0.25f, hh * 0.165f)
    )
    // Specular shine on nose tip
    drawOval(
        color = Color.White.copy(alpha = 0.42f),
        topLeft = Offset(cx - hw * 0.06f, cy + hh * 0.045f),
        size = Size(hw * 0.09f, hh * 0.045f)
    )
    // Nostril dots
    drawCircle(
        color = FeatureDark,
        radius = u * 0.0085f,
        center = Offset(cx - hw * 0.055f, cy + hh * 0.105f)
    )
    drawCircle(
        color = FeatureDark,
        radius = u * 0.0085f,
        center = Offset(cx + hw * 0.055f, cy + hh * 0.105f)
    )

    // Friendly "w" smile beneath nose
    val mouthY = cy + hh * 0.225f
    val smileDepth = if (bigSmile) hh * 0.13f else hh * 0.08f
    val mouthPath = Path().apply {
        moveTo(cx - hw * 0.10f, mouthY)
        quadraticTo(cx - hw * 0.05f, mouthY + smileDepth, cx, mouthY + smileDepth * 0.25f)
        quadraticTo(cx + hw * 0.05f, mouthY + smileDepth, cx + hw * 0.10f, mouthY)
    }
    drawPath(
        path = mouthPath,
        color = FeatureDark,
        style = Stroke(width = u * 0.013f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // 3D Glassy Eyes (relaxed arcs or twin-catchlight spheres)
    val leftEye = Offset(cx - hw * 0.25f, cy - hh * 0.08f)
    val rightEye = Offset(cx + hw * 0.25f, cy - hh * 0.08f)
    val isBlinking = blink > 0.45f

    if (relaxedEyes || isBlinking) {
        val eyeArcWidth = hw * 0.15f
        val eyeArcHeight = if (relaxedEyes) hh * 0.11f else hh * 0.04f
        drawArc(
            color = FeatureDark,
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(leftEye.x - eyeArcWidth * 0.5f, leftEye.y - eyeArcHeight * 0.5f),
            size = Size(eyeArcWidth, eyeArcHeight),
            style = Stroke(width = u * 0.016f, cap = StrokeCap.Round)
        )
        drawArc(
            color = FeatureDark,
            startAngle = 200f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(rightEye.x - eyeArcWidth * 0.5f, rightEye.y - eyeArcHeight * 0.5f),
            size = Size(eyeArcWidth, eyeArcHeight),
            style = Stroke(width = u * 0.016f, cap = StrokeCap.Round)
        )
    } else {
        val eyeRadius = u * 0.025f * scale
        listOf(leftEye, rightEye).forEach { eye ->
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF4B2E1E), FeatureDark, Color(0xFF140B06)),
                    center = Offset(eye.x - eyeRadius * 0.25f, eye.y - eyeRadius * 0.25f),
                    radius = eyeRadius * 1.3f
                ),
                radius = eyeRadius,
                center = eye
            )
            // Primary glossy catchlight
            drawCircle(
                color = Color.White,
                radius = eyeRadius * 0.38f,
                center = Offset(eye.x - eyeRadius * 0.26f, eye.y - eyeRadius * 0.28f)
            )
            // Secondary subtle bounce catchlight
            drawCircle(
                color = Color.White.copy(alpha = 0.65f),
                radius = eyeRadius * 0.16f,
                center = Offset(eye.x + eyeRadius * 0.26f, eye.y + eyeRadius * 0.24f)
            )
        }
    }

    // Optional smart round student glasses
    if (withGlasses) {
        val glassRadius = u * 0.056f * scale
        listOf(leftEye, rightEye).forEach { eye ->
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.36f), Color.White.copy(alpha = 0.08f)),
                    start = Offset(eye.x - glassRadius, eye.y - glassRadius),
                    end = Offset(eye.x + glassRadius, eye.y + glassRadius)
                ),
                radius = glassRadius,
                center = eye
            )
            drawCircle(
                color = CMRPrimary,
                radius = glassRadius,
                center = eye,
                style = Stroke(width = u * 0.015f)
            )
        }
        drawLine(
            color = CMRPrimary,
            start = Offset(leftEye.x + glassRadius, leftEye.y),
            end = Offset(rightEye.x - glassRadius, rightEye.y),
            strokeWidth = u * 0.014f,
            cap = StrokeCap.Round
        )
    }

    // Subtle luminous rim highlight along top of head
    drawArc(
        color = Color.White.copy(alpha = 0.30f),
        startAngle = 215f,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(cx - hw * 0.45f, cy - hh * 0.47f),
        size = Size(hw * 0.90f, hh * 0.50f),
        style = Stroke(width = u * 0.010f, cap = StrokeCap.Round)
    )
}

private fun DrawScope.drawYuzuFruit(center: Offset, radius: Float) {
    // Contact shadow on head under yuzu
    drawOval(
        color = FurDeepAO.copy(alpha = 0.28f),
        topLeft = Offset(center.x - radius * 0.85f, center.y + radius * 0.65f),
        size = Size(radius * 1.7f, radius * 0.42f)
    )
    // 3D spherical glossy yuzu fruit
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(YuzuHighlight, YuzuOrange, YuzuShadow),
            center = Offset(center.x - radius * 0.30f, center.y - radius * 0.30f),
            radius = radius * 1.35f
        ),
        radius = radius,
        center = center
    )
    // Specular glossy dot on yuzu
    drawOval(
        color = Color.White.copy(alpha = 0.55f),
        topLeft = Offset(center.x - radius * 0.50f, center.y - radius * 0.52f),
        size = Size(radius * 0.42f, radius * 0.24f)
    )
    // Cute green leaf on top
    val leafPath = Path().apply {
        moveTo(center.x, center.y - radius * 0.85f)
        quadraticTo(center.x + radius * 0.7f, center.y - radius * 1.55f, center.x + radius * 1.05f, center.y - radius * 0.9f)
        quadraticTo(center.x + radius * 0.45f, center.y - radius * 0.65f, center.x, center.y - radius * 0.85f)
        close()
    }
    drawPath(path = leafPath, color = YuzuLeaf)
}

private fun DrawScope.drawFourPointStar(center: Offset, radius: Float, color: Color) {
    val inner = radius * 0.28f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x + inner * 0.4f, center.y - inner * 0.4f, center.x + radius, center.y)
        quadraticTo(center.x + inner * 0.4f, center.y + inner * 0.4f, center.x, center.y + radius)
        quadraticTo(center.x - inner * 0.4f, center.y + inner * 0.4f, center.x - radius, center.y)
        quadraticTo(center.x - inner * 0.4f, center.y - inner * 0.4f, center.x, center.y - radius)
        close()
    }
    drawPath(path = path, color = color)
}

private fun DrawScope.drawMusicNote(origin: Offset, scale: Float, color: Color) {
    // Stem
    drawLine(
        color = color,
        start = Offset(origin.x + scale * 0.25f, origin.y),
        end = Offset(origin.x + scale * 0.25f, origin.y - scale * 0.85f),
        strokeWidth = scale * 0.16f,
        cap = StrokeCap.Round
    )
    // Flag
    val flagPath = Path().apply {
        moveTo(origin.x + scale * 0.25f, origin.y - scale * 0.85f)
        quadraticTo(origin.x + scale * 0.85f, origin.y - scale * 0.68f, origin.x + scale * 0.62f, origin.y - scale * 0.25f)
    }
    drawPath(
        path = flagPath,
        color = color,
        style = Stroke(width = scale * 0.16f, cap = StrokeCap.Round)
    )
    // Note head
    drawOval(
        color = color,
        topLeft = Offset(origin.x - scale * 0.15f, origin.y - scale * 0.16f),
        size = Size(scale * 0.48f, scale * 0.34f)
    )
}

/**
 * Morphing Obsidian Welcome Card transition after login or onboarding completion:
 * Matches the Pearl-Lavender aurora canvas of HomeScreen, springs in a crisp Obsidian card
 * with Capi waving hello, then glides upward and dissolves seamlessly into the Home Hero Card.
 */
@Composable
fun CapybaraWelcomeTransitionOverlay(
    userName: String,
    isGoogleAccount: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val backdropAlpha = remember { Animatable(0f) }
    val cardAlpha = remember { Animatable(0f) }
    val cardScale = remember { Animatable(0.84f) }
    val cardOffsetY = remember { Animatable(56f) }
    val readyBarProgress = remember { Animatable(0f) }

    LaunchedEffect(userName, isGoogleAccount) {
        // Phase 1: Soft aurora canvas & crisp Obsidian Welcome Card spring entrance
        launch {
            backdropAlpha.animateTo(1f, tween(durationMillis = 200, easing = FastOutSlowInEasing))
        }
        launch {
            cardAlpha.animateTo(1f, tween(durationMillis = 260, easing = FastOutSlowInEasing))
        }
        launch {
            cardScale.animateTo(
                targetValue = 1.0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            cardOffsetY.animateTo(0f, tween(durationMillis = 360, easing = FastOutSlowInEasing))
        }
        launch {
            readyBarProgress.animateTo(1f, tween(durationMillis = 760, easing = FastOutSlowInEasing))
        }

        // Brief moment to read greeting & see Capi wave while HomeScreen settles beneath
        delay(820)

        // Phase 2: Morph upward toward HomeScreen Obsidian Hero Card slot & reveal live Home
        launch {
            cardOffsetY.animateTo(-170f, tween(durationMillis = 360, easing = FastOutSlowInEasing))
        }
        launch {
            cardScale.animateTo(0.95f, tween(durationMillis = 360, easing = FastOutSlowInEasing))
        }
        launch {
            cardAlpha.animateTo(0f, tween(durationMillis = 320, easing = FastOutSlowInEasing))
        }
        delay(60)
        backdropAlpha.animateTo(0f, tween(durationMillis = 300, easing = FastOutSlowInEasing))
        onFinished()
    }

    val safeName = userName.trim().ifBlank { "Teman" }
    val isDark = MaterialTheme.colorScheme.background == DarkBg
    val welcomeGradient = if (isDark) {
        SoftDayPomodoroDarkGradient
    } else {
        Brush.linearGradient(listOf(Color(0xFFFFF4E6), Color(0xFFF3ECFF), Color(0xFFE7F5FF)))
    }
    val inkPrimary = if (isDark) Color.White else CMRObsidian
    val inkMuted = if (isDark) Color.White.copy(alpha = 0.74f) else CMRObsidian.copy(alpha = 0.68f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = backdropAlpha.value }
    ) {
        CMRAuroraBackground(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = Color.Transparent,
                    border = BorderStroke(
                        1.2.dp,
                        if (isDark) Color.White.copy(alpha = 0.16f) else Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .graphicsLayer {
                            alpha = cardAlpha.value
                            scaleX = cardScale.value
                            scaleY = cardScale.value
                            translationY = cardOffsetY.value
                        }
                        .shadow(20.dp, RoundedCornerShape(30.dp), spotColor = CMRPrimary.copy(alpha = 0.22f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(welcomeGradient)
                            .padding(horizontal = 24.dp, vertical = 26.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            // Radiant 3D pedestal halo framing 3D Capi
                            Box(
                                modifier = Modifier.size(132.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(126.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.radialGradient(
                                                colors = listOf(
                                                    (if (isDark) CMRPrimary else SunnyYellowAccent).copy(alpha = 0.35f),
                                                    Color.Transparent
                                                )
                                            )
                                        )
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = if (isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.85f),
                                    border = BorderStroke(2.dp, Color.White),
                                    shadowElevation = 8.dp,
                                    modifier = Modifier.size(112.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        CapybaraMascot(
                                            mood = CapybaraMood.HERO_WAVE,
                                            size = 104.dp
                                        )
                                    }
                                }
                            }

                            Surface(
                                shape = CircleShape,
                                color = if (isDark) CMRLimeMint.copy(alpha = 0.18f) else CMRPrimary.copy(alpha = 0.12f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(if (isDark) CMRLimeMint else CMRPrimary)
                                    )
                                    Text(
                                        text = if (isGoogleAccount) tr("AKUN TERHUBUNG", "ACCOUNT SYNCED") else tr("SIAP MEMULAI", "READY TO GO"),
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 0.9.sp,
                                        color = if (isDark) CMRLimeMint else CMRPrimary
                                    )
                                }
                            }

                            Text(
                                text = "${tr("Halo", "Hi")}, $safeName!",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = inkPrimary,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = tr(
                                    "Capi menyiapkan harimu agar tetap tenang dan teratur.",
                                    "Capi is getting your day calm and organized."
                                ),
                                fontSize = 12.5.sp,
                                color = inkMuted,
                                textAlign = TextAlign.Center,
                                lineHeight = 18.sp
                            )

                            // Sleek filling pastel-indigo readiness bar
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.75f)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(if (isDark) Color.White.copy(alpha = 0.14f) else Color.White)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(readyBarProgress.value.coerceIn(0.06f, 1f))
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(
                                            Brush.horizontalGradient(listOf(CMRPrimary, CMRPrimaryPurple, SunnyYellowAccent))
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
