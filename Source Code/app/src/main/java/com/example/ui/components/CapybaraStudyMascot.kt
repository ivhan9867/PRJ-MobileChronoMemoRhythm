package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

enum class StudyCapiExpression {
    WRITING_DEEP,
    THINKING_AHA,
    BLINK_CHEER,
    MUSIC_VIBE,
    BREAK_TEA,
    PAUSED_WAIT
}

private val StudyOutline = Color(0xFF2D1C14)
private val StudyFurHi = Color(0xFFE6C29C)
private val StudyFurBase = Color(0xFFCE9E74)
private val StudyFurShadow = Color(0xFFAE7E55)
private val StudySnoutHi = Color(0xFFAD7F5D)
private val StudySnoutBase = Color(0xFF8F6244)
private val StudyEarInner = Color(0xFF7C5238)
private val StudyBlush = Color(0xFFEF7E70)
private val StudyDeskTop = Color(0xFFE9C7A3)
private val StudyDeskEdge = Color(0xFFC59668)
private val StudyPagePaper = Color(0xFFFFFCF7)
private val StudyPageLine = Color(0xFFD6CEEB)
private val StudyPencilYellow = Color(0xFFFBBF24)
private val StudyMugBlue = Color(0xFF93C5FD)

/**
 * Custom living animated Studying Capi mascot for Zen Mode.
 * Uses ONE consistent kawaii 3D-shaded studying Capi model (at a mini desk with open notebook,
 * moving pencil, cozy headphones & steaming mug) whose expression and micro-motions shift
 * continuously as every second ticks so the companion feels truly alive.
 */
@Composable
fun CapybaraStudyMascot(
    expression: StudyCapiExpression,
    isRunning: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 160.dp
) {
    val inf = rememberInfiniteTransition(label = "living_study_capi")

    // Smooth breathing & subtle head sway (read strictly inside Canvas -> 0 recompositions/sec)
    val breathPhaseState = inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "study_breath"
    )
    // Continuous writing & particle loop
    val actionPhaseState = inf.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(if (isRunning) 1100 else 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "study_action"
    )
    // Natural blink + ear twitch cycle
    val blinkPhaseState = inf.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "study_blink"
    )

    val steamPath = remember { Path() }
    val bodyPath = remember { Path() }
    val heartPath = remember { Path() }

    Canvas(modifier = modifier.size(size)) {
        val breathPhase = breathPhaseState.value
        val actionPhase = actionPhaseState.value
        val blinkPhase = blinkPhaseState.value
        val w = this.size.width
        val h = this.size.height
        val s = minOf(w, h)
        val cx = w / 2f
        val cy = h * 0.50f
        val strokeW = (s * 0.024f).coerceIn(2.2f, 4.4f)

        val breath = sin(breathPhase)
        val headBobY = breath * s * 0.015f
        val headTilt = when (expression) {
            StudyCapiExpression.MUSIC_VIBE -> sin(breathPhase) * 6.5f
            StudyCapiExpression.THINKING_AHA -> -5.5f + sin(breathPhase) * 1.8f
            StudyCapiExpression.BLINK_CHEER -> sin(breathPhase) * 3.5f
            StudyCapiExpression.BREAK_TEA -> sin(breathPhase * 0.5f) * 2.5f
            StudyCapiExpression.PAUSED_WAIT -> 3.5f
            StudyCapiExpression.WRITING_DEEP -> 2.5f + sin(actionPhase) * 1.2f
        }
        val isBlinking = blinkPhase in 0.90f..0.96f
        val earTwitch = if (blinkPhase in 0.42f..0.48f) -10f else 0f

        // 1. Soft pastel floor shadow under desk
        drawOval(
            color = StudyOutline.copy(alpha = 0.09f),
            topLeft = Offset(cx - s * 0.42f, cy + s * 0.34f),
            size = Size(s * 0.84f, s * 0.11f)
        )

        // 2. Consistent Cute Chubby Capi Body & Head (rotates gently with vibe!)
        rotate(degrees = headTilt, pivot = Offset(cx, cy + s * 0.14f)) {
            val topY = cy - s * 0.25f + headBobY
            val botY = cy + s * 0.23f

            // Cozy Headphones headband arc behind ears
            if (expression != StudyCapiExpression.BREAK_TEA) {
                drawArc(
                    color = CMRPrimaryLight,
                    startAngle = 198f,
                    sweepAngle = 144f,
                    useCenter = false,
                    topLeft = Offset(cx - s * 0.27f, topY - s * 0.08f),
                    size = Size(s * 0.54f, s * 0.46f),
                    style = Stroke(width = s * 0.044f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = StudyOutline,
                    startAngle = 198f,
                    sweepAngle = 144f,
                    useCenter = false,
                    topLeft = Offset(cx - s * 0.27f, topY - s * 0.08f),
                    size = Size(s * 0.54f, s * 0.46f),
                    style = Stroke(width = strokeW * 0.72f, cap = StrokeCap.Round)
                )
            }

            // Left & Right Ears (with cute animated twitch on right ear!)
            val earR = s * 0.072f
            val lEar = Offset(cx - s * 0.18f, topY + s * 0.02f)
            val rEar = Offset(cx + s * 0.18f, topY + s * 0.02f)
            drawStudyEar(lEar, earR, strokeW, 0f)
            drawStudyEar(rEar, earR, strokeW, earTwitch)

            // Main rounded pear-shaped Capybara silhouette
            bodyPath.reset()
            bodyPath.moveTo(cx - s * 0.25f, botY)
            bodyPath.cubicTo(
                cx - s * 0.29f, cy + s * 0.06f + headBobY,
                cx - s * 0.24f, topY,
                cx, topY
            )
            bodyPath.cubicTo(
                cx + s * 0.24f, topY,
                cx + s * 0.29f, cy + s * 0.06f + headBobY,
                cx + s * 0.25f, botY
            )
            bodyPath.close()

            drawPath(
                path = bodyPath,
                brush = Brush.radialGradient(
                    colors = listOf(StudyFurHi, StudyFurBase, StudyFurShadow),
                    center = Offset(cx - s * 0.06f, topY + s * 0.12f),
                    radius = s * 0.44f
                )
            )
            drawPath(
                path = bodyPath,
                color = StudyOutline,
                style = Stroke(width = strokeW, join = StrokeJoin.Round)
            )

            // Cozy headphone earcups on left/right cheeks
            if (expression != StudyCapiExpression.BREAK_TEA) {
                val cupW = s * 0.078f
                val cupH = s * 0.13f
                val cupY = topY + s * 0.14f
                drawRoundRect(
                    color = CMRPrimary,
                    topLeft = Offset(cx - s * 0.275f, cupY),
                    size = Size(cupW, cupH),
                    cornerRadius = CornerRadius(cupW * 0.5f, cupW * 0.5f)
                )
                drawRoundRect(
                    color = StudyOutline,
                    topLeft = Offset(cx - s * 0.275f, cupY),
                    size = Size(cupW, cupH),
                    cornerRadius = CornerRadius(cupW * 0.5f, cupW * 0.5f),
                    style = Stroke(width = strokeW * 0.85f)
                )
                drawRoundRect(
                    color = CMRPrimary,
                    topLeft = Offset(cx + s * 0.275f - cupW, cupY),
                    size = Size(cupW, cupH),
                    cornerRadius = CornerRadius(cupW * 0.5f, cupW * 0.5f)
                )
                drawRoundRect(
                    color = StudyOutline,
                    topLeft = Offset(cx + s * 0.275f - cupW, cupY),
                    size = Size(cupW, cupH),
                    cornerRadius = CornerRadius(cupW * 0.5f, cupW * 0.5f),
                    style = Stroke(width = strokeW * 0.85f)
                )
            } else {
                // Cute yellow rubber ducky perched on head during break!
                drawMiniBreakDuck(Offset(cx, topY - s * 0.055f), s * 0.14f, strokeW)
            }

            // Soft Rosy Cheeks
            val blushY = topY + s * 0.21f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(StudyBlush.copy(alpha = 0.52f), Color.Transparent),
                    center = Offset(cx - s * 0.145f, blushY),
                    radius = s * 0.068f
                ),
                radius = s * 0.068f,
                center = Offset(cx - s * 0.145f, blushY)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(StudyBlush.copy(alpha = 0.52f), Color.Transparent),
                    center = Offset(cx + s * 0.145f, blushY),
                    radius = s * 0.068f
                ),
                radius = s * 0.068f,
                center = Offset(cx + s * 0.145f, blushY)
            )

            // Cute Snout Oval + Signature Y-nose
            val snoutW = s * 0.19f
            val snoutH = s * 0.145f
            val snoutY = topY + s * 0.155f
            drawOval(
                brush = Brush.verticalGradient(
                    colors = listOf(StudySnoutHi, StudySnoutBase),
                    startY = snoutY,
                    endY = snoutY + snoutH
                ),
                topLeft = Offset(cx - snoutW / 2f, snoutY),
                size = Size(snoutW, snoutH)
            )
            // Nose & expression mouth
            val noseY = snoutY + snoutH * 0.34f
            drawLine(StudyOutline, Offset(cx - s * 0.025f, noseY - s * 0.012f), Offset(cx, noseY + s * 0.012f), strokeW * 0.9f, StrokeCap.Round)
            drawLine(StudyOutline, Offset(cx + s * 0.025f, noseY - s * 0.012f), Offset(cx, noseY + s * 0.012f), strokeW * 0.9f, StrokeCap.Round)
            drawLine(StudyOutline, Offset(cx, noseY + s * 0.012f), Offset(cx, noseY + s * 0.052f), strokeW * 0.9f, StrokeCap.Round)

            if (expression == StudyCapiExpression.BLINK_CHEER || expression == StudyCapiExpression.MUSIC_VIBE) {
                // Happy upturned smile under nose
                drawArc(
                    color = StudyOutline,
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(cx - s * 0.036f, noseY + s * 0.032f),
                    size = Size(s * 0.072f, s * 0.038f),
                    style = Stroke(width = strokeW * 0.85f, cap = StrokeCap.Round)
                )
            } else {
                // Classic calm inverted-V lip
                drawLine(StudyOutline, Offset(cx, noseY + s * 0.052f), Offset(cx - s * 0.022f, noseY + s * 0.070f), strokeW * 0.8f, StrokeCap.Round)
                drawLine(StudyOutline, Offset(cx, noseY + s * 0.052f), Offset(cx + s * 0.022f, noseY + s * 0.070f), strokeW * 0.8f, StrokeCap.Round)
            }

            // Dynamic Facial Eyes on the SAME Capi model!
            val eyeY = topY + s * 0.145f
            val lEyeX = cx - s * 0.118f
            val rEyeX = cx + s * 0.118f
            val eyeR = s * 0.024f

            when {
                isBlinking || expression == StudyCapiExpression.BREAK_TEA -> {
                    // Relaxed horizontal eyes - -
                    drawLine(StudyOutline, Offset(lEyeX - eyeR * 1.4f, eyeY), Offset(lEyeX + eyeR * 1.4f, eyeY), strokeW, StrokeCap.Round)
                    drawLine(StudyOutline, Offset(rEyeX - eyeR * 1.4f, eyeY), Offset(rEyeX + eyeR * 1.4f, eyeY), strokeW, StrokeCap.Round)
                }
                expression == StudyCapiExpression.MUSIC_VIBE -> {
                    // Happy closed arcs ^ ^
                    drawArc(StudyOutline, 200f, 140f, false, Offset(lEyeX - eyeR * 1.4f, eyeY - eyeR), Size(eyeR * 2.8f, eyeR * 2.2f), style = Stroke(strokeW, cap = StrokeCap.Round))
                    drawArc(StudyOutline, 200f, 140f, false, Offset(rEyeX - eyeR * 1.4f, eyeY - eyeR), Size(eyeR * 2.8f, eyeR * 2.2f), style = Stroke(strokeW, cap = StrokeCap.Round))
                }
                expression == StudyCapiExpression.PAUSED_WAIT -> {
                    // Sleepy half-lidded eyes
                    drawCircle(StudyOutline, eyeR * 0.9f, Offset(lEyeX, eyeY + eyeR * 0.3f))
                    drawCircle(StudyOutline, eyeR * 0.9f, Offset(rEyeX, eyeY + eyeR * 0.3f))
                    drawLine(StudyOutline, Offset(lEyeX - eyeR * 1.4f, eyeY - eyeR * 0.3f), Offset(lEyeX + eyeR * 1.4f, eyeY - eyeR * 0.3f), strokeW, StrokeCap.Round)
                    drawLine(StudyOutline, Offset(rEyeX - eyeR * 1.4f, eyeY - eyeR * 0.3f), Offset(rEyeX + eyeR * 1.4f, eyeY - eyeR * 0.3f), strokeW, StrokeCap.Round)
                }
                expression == StudyCapiExpression.THINKING_AHA -> {
                    // Looking up-right with curious brows
                    drawCircle(StudyOutline, eyeR * 1.05f, Offset(lEyeX + eyeR * 0.35f, eyeY - eyeR * 0.35f))
                    drawCircle(StudyOutline, eyeR * 1.05f, Offset(rEyeX + eyeR * 0.35f, eyeY - eyeR * 0.35f))
                    drawCircle(Color.White, eyeR * 0.38f, Offset(lEyeX + eyeR * 0.6f, eyeY - eyeR * 0.6f))
                    drawCircle(Color.White, eyeR * 0.38f, Offset(rEyeX + eyeR * 0.6f, eyeY - eyeR * 0.6f))
                }
                expression == StudyCapiExpression.WRITING_DEEP -> {
                    // Focused eyes gazing down at the open notebook!
                    drawCircle(StudyOutline, eyeR * 1.0f, Offset(lEyeX, eyeY + eyeR * 0.45f))
                    drawCircle(StudyOutline, eyeR * 1.0f, Offset(rEyeX, eyeY + eyeR * 0.45f))
                    drawCircle(Color.White, eyeR * 0.34f, Offset(lEyeX - eyeR * 0.25f, eyeY + eyeR * 0.2f))
                    drawCircle(Color.White, eyeR * 0.34f, Offset(rEyeX - eyeR * 0.25f, eyeY + eyeR * 0.2f))
                    // Tiny determined brows
                    drawLine(StudyOutline, Offset(lEyeX - eyeR * 1.2f, eyeY - eyeR * 1.4f), Offset(lEyeX + eyeR * 0.9f, eyeY - eyeR * 1.0f), strokeW * 0.72f, StrokeCap.Round)
                    drawLine(StudyOutline, Offset(rEyeX + eyeR * 1.2f, eyeY - eyeR * 1.4f), Offset(rEyeX - eyeR * 0.9f, eyeY - eyeR * 1.0f), strokeW * 0.72f, StrokeCap.Round)
                }
                else -> {
                    // BLINK_CHEER: Bright sparkling eyes looking warmly at user!
                    drawCircle(StudyOutline, eyeR * 1.12f, Offset(lEyeX, eyeY))
                    drawCircle(StudyOutline, eyeR * 1.12f, Offset(rEyeX, eyeY))
                    drawCircle(Color.White, eyeR * 0.44f, Offset(lEyeX - eyeR * 0.32f, eyeY - eyeR * 0.32f))
                    drawCircle(Color.White, eyeR * 0.44f, Offset(rEyeX - eyeR * 0.32f, eyeY - eyeR * 0.32f))
                }
            }
        }

        // 3. Cozy Wooden Mini Study Desk in front of Capi
        val deskY = cy + s * 0.19f
        val deskW = s * 0.78f
        val deskH = s * 0.145f
        drawRoundRect(
            color = StudyDeskEdge,
            topLeft = Offset(cx - deskW / 2f, deskY + s * 0.025f),
            size = Size(deskW, deskH),
            cornerRadius = CornerRadius(s * 0.05f, s * 0.05f)
        )
        drawRoundRect(
            color = StudyDeskTop,
            topLeft = Offset(cx - deskW / 2f, deskY),
            size = Size(deskW, deskH * 0.84f),
            cornerRadius = CornerRadius(s * 0.05f, s * 0.05f)
        )
        drawRoundRect(
            color = StudyOutline,
            topLeft = Offset(cx - deskW / 2f, deskY),
            size = Size(deskW, deskH),
            cornerRadius = CornerRadius(s * 0.05f, s * 0.05f),
            style = Stroke(width = strokeW * 0.85f)
        )

        // 4. Steaming Ceramic Warm Mug on left side of desk
        val mugX = cx - s * 0.28f
        val mugY = deskY - s * 0.045f
        val mugW = s * 0.105f
        val mugH = s * 0.095f
        drawArc(
            color = StudyOutline,
            startAngle = 110f,
            sweepAngle = 140f,
            useCenter = false,
            topLeft = Offset(mugX - s * 0.028f, mugY + s * 0.015f),
            size = Size(s * 0.045f, s * 0.055f),
            style = Stroke(width = strokeW * 0.75f, cap = StrokeCap.Round)
        )
        drawRoundRect(
            color = StudyMugBlue,
            topLeft = Offset(mugX, mugY),
            size = Size(mugW, mugH),
            cornerRadius = CornerRadius(s * 0.024f, s * 0.024f)
        )
        drawRoundRect(
            color = StudyOutline,
            topLeft = Offset(mugX, mugY),
            size = Size(mugW, mugH),
            cornerRadius = CornerRadius(s * 0.024f, s * 0.024f),
            style = Stroke(width = strokeW * 0.75f)
        )
        // Animated curling warm steam wisps
        val steamDrift = sin(breathPhase) * s * 0.014f
        val steamAlpha = 0.35f + 0.35f * ((sin(breathPhase) + 1f) / 2f)
        steamPath.reset()
        steamPath.moveTo(mugX + mugW * 0.35f, mugY - s * 0.015f)
        steamPath.quadraticTo(mugX + mugW * 0.20f + steamDrift, mugY - s * 0.055f, mugX + mugW * 0.45f - steamDrift * 0.5f, mugY - s * 0.095f)
        drawPath(steamPath, Color.White.copy(alpha = steamAlpha), style = Stroke(width = strokeW * 0.6f, cap = StrokeCap.Round))
        steamPath.reset()
        steamPath.moveTo(mugX + mugW * 0.70f, mugY - s * 0.012f)
        steamPath.quadraticTo(mugX + mugW * 0.85f - steamDrift, mugY - s * 0.050f, mugX + mugW * 0.60f + steamDrift * 0.5f, mugY - s * 0.088f)
        drawPath(steamPath, Color.White.copy(alpha = steamAlpha * 0.85f), style = Stroke(width = strokeW * 0.55f, cap = StrokeCap.Round))

        // 5. Open Study Notebook centered on desk
        val bookW = s * 0.34f
        val bookH = s * 0.115f
        val bookX = cx - bookW * 0.42f
        val bookY = deskY - s * 0.032f
        // Cover base
        drawRoundRect(
            color = CMRPrimaryLight,
            topLeft = Offset(bookX - s * 0.012f, bookY + s * 0.012f),
            size = Size(bookW + s * 0.024f, bookH),
            cornerRadius = CornerRadius(s * 0.024f, s * 0.024f)
        )
        // Left & Right White Pages
        drawRoundRect(
            color = StudyPagePaper,
            topLeft = Offset(bookX, bookY),
            size = Size(bookW / 2f - 1f, bookH * 0.92f),
            cornerRadius = CornerRadius(s * 0.018f, s * 0.018f)
        )
        drawRoundRect(
            color = StudyPagePaper,
            topLeft = Offset(bookX + bookW / 2f + 1f, bookY),
            size = Size(bookW / 2f - 1f, bookH * 0.92f),
            cornerRadius = CornerRadius(s * 0.018f, s * 0.018f)
        )
        drawRoundRect(
            color = StudyOutline,
            topLeft = Offset(bookX, bookY),
            size = Size(bookW, bookH * 0.92f),
            cornerRadius = CornerRadius(s * 0.018f, s * 0.018f),
            style = Stroke(width = strokeW * 0.75f)
        )
        // Center spine + ruled notebook lines
        drawLine(StudyOutline, Offset(bookX + bookW / 2f, bookY), Offset(bookX + bookW / 2f, bookY + bookH * 0.92f), strokeW * 0.7f)
        for (row in 1..3) {
            val ly = bookY + bookH * (0.20f * row)
            drawLine(StudyPageLine, Offset(bookX + s * 0.024f, ly), Offset(bookX + bookW * 0.44f, ly), strokeW * 0.45f, StrokeCap.Round)
            drawLine(StudyPageLine, Offset(bookX + bookW * 0.56f, ly), Offset(bookX + bookW - s * 0.024f, ly), strokeW * 0.45f, StrokeCap.Round)
        }

        // 6. Left Paw resting on notebook + Right Paw actively writing with Pencil!
        val lPawCenter = Offset(bookX + s * 0.03f, bookY + s * 0.03f)
        drawOval(StudySnoutHi, Offset(lPawCenter.x - s * 0.048f, lPawCenter.y - s * 0.032f), Size(s * 0.096f, s * 0.064f))
        drawOval(StudyOutline, Offset(lPawCenter.x - s * 0.048f, lPawCenter.y - s * 0.032f), Size(s * 0.096f, s * 0.064f), style = Stroke(strokeW * 0.8f))

        val writeMoveX = if (isRunning && expression == StudyCapiExpression.WRITING_DEEP) sin(actionPhase) * s * 0.032f else sin(breathPhase) * s * 0.008f
        val writeMoveY = if (isRunning && expression == StudyCapiExpression.WRITING_DEEP) cos(actionPhase * 2f) * s * 0.014f else 0f
        val rPawCenter = when (expression) {
            StudyCapiExpression.THINKING_AHA -> Offset(cx + s * 0.12f, cy + s * 0.08f + headBobY)
            StudyCapiExpression.BLINK_CHEER -> Offset(cx + s * 0.21f, cy + s * 0.05f + sin(actionPhase) * s * 0.02f)
            else -> Offset(bookX + bookW * 0.78f + writeMoveX, bookY + s * 0.025f + writeMoveY)
        }

        // Cute Yellow Pencil held by right paw (tilts while writing!)
        val pencilAngle = when (expression) {
            StudyCapiExpression.WRITING_DEEP -> -34f + sin(actionPhase) * 14f
            StudyCapiExpression.THINKING_AHA -> -12f + sin(breathPhase) * 6f
            StudyCapiExpression.BLINK_CHEER -> 18f + sin(actionPhase) * 12f
            else -> -25f
        }
        if (expression != StudyCapiExpression.BREAK_TEA) {
            rotate(degrees = pencilAngle, pivot = rPawCenter) {
                val pLen = s * 0.145f
                val pW = s * 0.028f
                drawRoundRect(
                    color = StudyPencilYellow,
                    topLeft = Offset(rPawCenter.x - pW / 2f, rPawCenter.y - pLen * 0.82f),
                    size = Size(pW, pLen),
                    cornerRadius = CornerRadius(pW * 0.4f, pW * 0.4f)
                )
                // Eraser pink tip at top
                drawRoundRect(
                    color = StudyBlush,
                    topLeft = Offset(rPawCenter.x - pW / 2f, rPawCenter.y - pLen * 0.84f),
                    size = Size(pW, pLen * 0.18f),
                    cornerRadius = CornerRadius(pW * 0.4f, pW * 0.4f)
                )
                drawRoundRect(
                    color = StudyOutline,
                    topLeft = Offset(rPawCenter.x - pW / 2f, rPawCenter.y - pLen * 0.84f),
                    size = Size(pW, pLen),
                    cornerRadius = CornerRadius(pW * 0.4f, pW * 0.4f),
                    style = Stroke(width = strokeW * 0.65f)
                )
            }
        }
        // Right Paw over pencil grip
        drawOval(StudySnoutHi, Offset(rPawCenter.x - s * 0.048f, rPawCenter.y - s * 0.032f), Size(s * 0.096f, s * 0.064f))
        drawOval(StudyOutline, Offset(rPawCenter.x - s * 0.048f, rPawCenter.y - s * 0.032f), Size(s * 0.096f, s * 0.064f), style = Stroke(strokeW * 0.8f))

        // 7. Living Expression Ambient Reactions floating above Capi!
        val floatLift = ((sin(actionPhase) + 1f) / 2f)
        when (expression) {
            StudyCapiExpression.THINKING_AHA -> {
                // Glowing golden idea bulb popping above right ear!
                val bulbC = Offset(cx + s * 0.25f, cy - s * 0.30f - floatLift * s * 0.025f)
                val bulbR = s * 0.056f
                drawCircle(Color(0xFFFDE047).copy(alpha = 0.34f), bulbR * 1.7f, bulbC)
                drawCircle(Color(0xFFFACC15), bulbR, bulbC)
                drawCircle(StudyOutline, bulbR, bulbC, style = Stroke(strokeW * 0.65f))
                // 3 bright rays
                for (ray in -1..1) {
                    val ang = (-90.0 + ray * 42.0) * PI / 180.0
                    val p1 = Offset(bulbC.x + (cos(ang) * bulbR * 1.25f).toFloat(), bulbC.y + (sin(ang) * bulbR * 1.25f).toFloat())
                    val p2 = Offset(bulbC.x + (cos(ang) * bulbR * 1.75f).toFloat(), bulbC.y + (sin(ang) * bulbR * 1.75f).toFloat())
                    drawLine(Color(0xFFF59E0B), p1, p2, strokeW * 0.7f, StrokeCap.Round)
                }
            }
            StudyCapiExpression.MUSIC_VIBE -> {
                // Floating lavender music note
                val nC = Offset(cx + s * 0.26f, cy - s * 0.26f - floatLift * s * 0.04f)
                drawCircle(CMRPrimaryLight, s * 0.024f, nC)
                drawLine(CMRPrimaryLight, Offset(nC.x + s * 0.020f, nC.y), Offset(nC.x + s * 0.020f, nC.y - s * 0.085f), strokeW * 0.8f, StrokeCap.Round)
                drawLine(CMRPrimaryLight, Offset(nC.x + s * 0.020f, nC.y - s * 0.085f), Offset(nC.x + s * 0.062f, nC.y - s * 0.068f), strokeW * 0.8f, StrokeCap.Round)
            }
            StudyCapiExpression.BLINK_CHEER -> {
                // Sweet floating coral heart cheering user on!
                val hC = Offset(cx + s * 0.26f, cy - s * 0.26f - floatLift * s * 0.04f)
                val hr = s * 0.045f
                heartPath.reset()
                heartPath.moveTo(hC.x, hC.y + hr * 0.85f)
                heartPath.cubicTo(hC.x - hr * 1.2f, hC.y + hr * 0.1f, hC.x - hr * 1.1f, hC.y - hr * 0.9f, hC.x, hC.y - hr * 0.25f)
                heartPath.cubicTo(hC.x + hr * 1.1f, hC.y - hr * 0.9f, hC.x + hr * 1.2f, hC.y + hr * 0.1f, hC.x, hC.y + hr * 0.85f)
                heartPath.close()
                drawPath(heartPath, Color(0xFFFB7185))
            }
            StudyCapiExpression.WRITING_DEEP -> {
                // Crisp focus sparkles twinkling near pencil/head
                val sp1 = Offset(cx - s * 0.25f, cy - s * 0.26f - floatLift * s * 0.02f)
                val spR = s * 0.028f * (0.7f + 0.4f * floatLift)
                drawLine(CMRPrimaryLight, Offset(sp1.x - spR, sp1.y), Offset(sp1.x + spR, sp1.y), strokeW * 0.65f, StrokeCap.Round)
                drawLine(CMRPrimaryLight, Offset(sp1.x, sp1.y - spR), Offset(sp1.x, sp1.y + spR), strokeW * 0.65f, StrokeCap.Round)
            }
            StudyCapiExpression.PAUSED_WAIT -> {
                // Soft waiting dots
                for (d in 0..2) {
                    val da = 0.35f + 0.65f * ((sin(breathPhase - d * 0.9f) + 1f) / 2f)
                    drawCircle(
                        color = CMRPrimaryLight.copy(alpha = da),
                        radius = s * 0.015f,
                        center = Offset(cx + s * 0.20f + d * s * 0.042f, cy - s * 0.27f)
                    )
                }
            }
            StudyCapiExpression.BREAK_TEA -> Unit
        }
    }
}

private fun DrawScope.drawStudyEar(center: Offset, r: Float, strokeW: Float, twitchDeg: Float) {
    rotate(degrees = twitchDeg, pivot = center) {
        drawCircle(StudyFurBase, r, center)
        drawCircle(StudyEarInner, r * 0.56f, Offset(center.x, center.y + r * 0.10f))
        drawCircle(StudyOutline, r, center, style = Stroke(width = strokeW))
    }
}

private fun DrawScope.drawMiniBreakDuck(center: Offset, s: Float, strokeW: Float) {
    drawOval(Color(0xFFFCD34D), Offset(center.x - s * 0.48f, center.y - s * 0.22f), Size(s * 0.96f, s * 0.58f))
    drawOval(StudyOutline, Offset(center.x - s * 0.48f, center.y - s * 0.22f), Size(s * 0.96f, s * 0.58f), style = Stroke(strokeW * 0.75f))
    val headC = Offset(center.x - s * 0.14f, center.y - s * 0.30f)
    drawCircle(Color(0xFFFDE047), s * 0.28f, headC)
    drawCircle(StudyOutline, s * 0.28f, headC, style = Stroke(strokeW * 0.75f))
    drawOval(Color(0xFFFB923C), Offset(headC.x - s * 0.42f, headC.y - s * 0.05f), Size(s * 0.24f, s * 0.14f))
    drawCircle(StudyOutline, s * 0.045f, Offset(headC.x - s * 0.10f, headC.y - s * 0.05f))
}
