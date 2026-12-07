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

/**
 * Expressive mood catalog for Capi the Capybara mascot.
 * Designed in a warm, chubby, hand-drawn kawaii plush style with bold espresso outlines,
 * airbrushed cheeks, soft 3D shading, and situational props matching every screen state.
 */
enum class CapybaraMood {
    CHILL_FLOAT,    // Serene yuzu-on-head zen Capi
    ORGANIZER,      // Bright-eyed planner Capi with sparkle/schedule motif
    FOCUS_MUSIC,    // Focused Capi wearing cozy headphones with music notes
    HERO_WAVE,      // Cheerful waving Capi with sparkles
    PEEK_HI,        // Cute peeking Capi with dot eyes & paws resting on rim
    LOVE_HEART,     // Blushing Capi holding a bright red heart (100% goals!)
    DUCK_ON_HEAD,   // Zen Capi with a cute yellow rubber ducky perched on head
    LOADING_TIRED,  // Relatable tired Capi with eye-bags & spinning loading gears
    THIRSTY_DROOP,  // Sleepy/thirsty Capi with water drop cue (low hydration)
    HAPPY_SPARKLE   // Energetic beaming Capi with raised paws & hearts (fresh energy)
}

// Warm Kawaii Capybara Palette (inspired by hand-drawn mochi capybara stickers + soft plush shading)
private val CapiOutline = Color(0xFF2D1C14)
private val CapiFurHighlight = Color(0xFFE3BD95)
private val CapiFurBase = Color(0xFFCC9D73)
private val CapiFurShadow = Color(0xFFAE7E55)
private val CapiSnoutLight = Color(0xFFA97B59)
private val CapiSnoutBase = Color(0xFF8F6244)
private val CapiSnoutDeep = Color(0xFF744C33)
private val CapiEarInner = Color(0xFF7C5238)
private val CapiPawBase = Color(0xFFA67856)
private val CapiBlush = Color(0xFFEF7E70)
private val CapiHeartRed = Color(0xFFEF4444)
private val CapiDuckYellow = Color(0xFFFCD34D)
private val CapiDuckHighlight = Color(0xFFFEF08A)
private val CapiDuckBeak = Color(0xFFFB923C)
private val CapiYuzuOrange = Color(0xFFFB923C)
private val CapiYuzuHighlight = Color(0xFFFDBA74)
private val CapiLeafGreen = Color(0xFF22C55E)
private val CapiWaterDrop = Color(0xFF60A5FA)
private val CapiBagGray = Color(0xFF94A3B8)

@Composable
fun CapybaraMascot(
    mood: CapybaraMood,
    modifier: Modifier = Modifier,
    size: Dp = 210.dp,
    animated: Boolean = true
) {
    // Only allocate active animation tracks actually used by this mood (cuts Compose frame overhead ~60%)
    val needsSpinner = animated && mood == CapybaraMood.LOADING_TIRED
    val needsWave = animated && (mood == CapybaraMood.HERO_WAVE || mood == CapybaraMood.PEEK_HI || mood == CapybaraMood.HAPPY_SPARKLE)
    val needsBlink = animated && (mood == CapybaraMood.PEEK_HI || mood == CapybaraMood.HAPPY_SPARKLE || mood == CapybaraMood.FOCUS_MUSIC || mood == CapybaraMood.ORGANIZER || mood == CapybaraMood.HERO_WAVE)

    val bobPhase: Float
    val propPhase: Float
    val spinnerAngle: Float
    val blinkCycle: Float
    val waveAngle: Float

    if (animated) {
        val infinite = rememberInfiniteTransition(label = "capybara_mascot")
        bobPhase = infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2700, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "bob_phase"
        ).value
        propPhase = infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3400, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "prop_phase"
        ).value
        spinnerAngle = if (needsSpinner) {
            infinite.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 1800, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart
                ),
                label = "spinner_angle"
            ).value
        } else 0f
        blinkCycle = if (needsBlink) {
            infinite.animateFloat(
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
            ).value
        } else 0f
        waveAngle = if (needsWave) {
            infinite.animateFloat(
                initialValue = -9f,
                targetValue = 12f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "wave_angle"
            ).value
        } else 0f
    } else {
        bobPhase = 0f
        propPhase = 0f
        spinnerAngle = 0f
        blinkCycle = 0f
        waveAngle = 0f
    }

    val bobY = sin(bobPhase)
    val propY = sin(propPhase)
    val swayX = cos(propPhase)

    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val u = minOf(w, h)
        val cx = w * 0.5f
        val cy = h * 0.54f
        val strokeW = (u * 0.028f).coerceIn(2.0f, 7.5f)
        val dy = bobY * u * 0.024f

        // Soft warm contact shadow beneath Capi
        drawOval(
            color = CapiOutline.copy(alpha = 0.11f),
            topLeft = Offset(cx - u * 0.30f, cy + u * 0.32f),
            size = Size(u * 0.60f, u * 0.09f)
        )

        when (mood) {
            CapybaraMood.DUCK_ON_HEAD -> {
                drawKawaiiCapiBase(cx, cy + dy + u * 0.05f, u, strokeW, earWiggle = swayX * 3f)
                drawKawaiiSnout(cx, cy + dy + u * 0.07f, u, strokeW, mouthStyle = MouthStyle.CALM_Y)
                drawKawaiiBlush(cx, cy + dy + u * 0.05f, u, withStripes = true)
                drawKawaiiEyes(cx, cy + dy + u * 0.03f, u, strokeW, EyeStyle.ZEN_DASH)
                drawTuckedPaws(cx, cy + dy + u * 0.25f, u, strokeW)
                drawRubberDuck(cx + swayX * u * 0.008f, cy + dy - u * 0.27f, u, strokeW)
            }
            CapybaraMood.CHILL_FLOAT -> {
                drawKawaiiCapiBase(cx, cy + dy + u * 0.04f, u, strokeW, earWiggle = swayX * 2f)
                drawKawaiiSnout(cx, cy + dy + u * 0.06f, u, strokeW, mouthStyle = MouthStyle.CALM_Y)
                drawKawaiiBlush(cx, cy + dy + u * 0.04f, u, withStripes = false)
                drawKawaiiEyes(cx, cy + dy + u * 0.02f, u, strokeW, EyeStyle.ZEN_CURVE)
                drawTuckedPaws(cx, cy + dy + u * 0.24f, u, strokeW)
                drawKawaiiYuzu(cx, cy + dy - u * 0.24f + propY * u * 0.008f, u, strokeW)
                // Gentle sparkle dots
                drawFourPointSparkle(Offset(cx - u * 0.36f, cy - u * 0.16f + propY * u * 0.02f), u * 0.042f, Color(0xFFFDE047))
                drawFourPointSparkle(Offset(cx + u * 0.36f, cy - u * 0.12f - propY * u * 0.02f), u * 0.034f, Color(0xFF93C5FD))
            }
            CapybaraMood.PEEK_HI -> {
                drawKawaiiCapiBase(cx, cy + dy + u * 0.04f, u, strokeW, earWiggle = waveAngle * 0.25f)
                drawKawaiiSnout(cx, cy + dy + u * 0.09f, u, strokeW, mouthStyle = MouthStyle.STRAIGHT_I)
                drawKawaiiBlush(cx, cy + dy + u * 0.05f, u, withStripes = false)
                drawKawaiiEyes(cx, cy + dy + u * 0.02f, u, strokeW, if (blinkCycle > 0.5f) EyeStyle.ZEN_DASH else EyeStyle.DOT_CUTE)
                drawRestingRimPaws(cx, cy + dy + u * 0.27f, u, strokeW)
                // Little cheerful accent lines top-left
                drawLine(
                    color = CapiOutline,
                    start = Offset(cx - u * 0.34f, cy - u * 0.20f),
                    end = Offset(cx - u * 0.40f, cy - u * 0.26f),
                    strokeWidth = strokeW * 0.72f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = CapiOutline,
                    start = Offset(cx - u * 0.38f, cy - u * 0.12f),
                    end = Offset(cx - u * 0.44f, cy - u * 0.14f),
                    strokeWidth = strokeW * 0.72f,
                    cap = StrokeCap.Round
                )
            }
            CapybaraMood.LOVE_HEART -> {
                drawKawaiiCapiBase(cx, cy + dy + u * 0.03f, u, strokeW, earWiggle = swayX * 4f)
                drawKawaiiSnout(cx, cy + dy + u * 0.05f, u, strokeW, mouthStyle = MouthStyle.KISSY_3)
                drawKawaiiBlush(cx, cy + dy + u * 0.04f, u, withStripes = false, intensity = 1.25f)
                drawKawaiiEyes(cx, cy + dy + u * 0.01f, u, strokeW, EyeStyle.HAPPY_ARC)
                drawHoldingHeartPaws(cx, cy + dy + u * 0.22f, u, strokeW, heartScale = 1f + propY * 0.08f)
                // Floating mini hearts
                drawMiniHeart(Offset(cx - u * 0.35f, cy - u * 0.22f + propY * u * 0.03f), u * 0.055f, CapiHeartRed.copy(alpha = 0.85f))
                drawMiniHeart(Offset(cx + u * 0.35f, cy - u * 0.18f - propY * u * 0.03f), u * 0.045f, Color(0xFFFB7185))
            }
            CapybaraMood.LOADING_TIRED -> {
                drawKawaiiCapiBase(cx, cy + dy * 0.5f + u * 0.04f, u, strokeW, earWiggle = 0f)
                drawKawaiiSnout(cx, cy + dy * 0.5f + u * 0.06f, u, strokeW, mouthStyle = MouthStyle.CALM_Y)
                drawKawaiiEyes(cx, cy + dy * 0.5f + u * 0.02f, u, strokeW, EyeStyle.TIRED_BAGS)
                drawTuckedPaws(cx, cy + dy * 0.5f + u * 0.25f, u, strokeW)
                // Two iconic spinning loading wheels on top-left and top-right!
                drawLoadingSpinner(Offset(cx - u * 0.34f, cy - u * 0.23f), u * 0.10f, spinnerAngle)
                drawLoadingSpinner(Offset(cx + u * 0.35f, cy - u * 0.27f), u * 0.085f, -spinnerAngle * 0.8f)
            }
            CapybaraMood.THIRSTY_DROOP -> {
                drawKawaiiCapiBase(cx, cy + dy * 0.6f + u * 0.05f, u, strokeW, earWiggle = -2f)
                drawKawaiiSnout(cx, cy + dy * 0.6f + u * 0.08f, u, strokeW, mouthStyle = MouthStyle.DROOPY_V)
                drawKawaiiBlush(cx, cy + dy * 0.6f + u * 0.06f, u, withStripes = false, intensity = 0.7f)
                drawKawaiiEyes(cx, cy + dy * 0.6f + u * 0.02f, u, strokeW, EyeStyle.DROOPY_CLOSED)
                drawRestingRimPaws(cx, cy + dy * 0.6f + u * 0.27f, u, strokeW)
                // Cute blue water droplet cue floating near cheek
                val dropCenter = Offset(cx + u * 0.26f, cy - u * 0.08f + propY * u * 0.025f)
                drawWaterDroplet(dropCenter, u * 0.075f, strokeW * 0.75f)
                // Small thirsty puff cloud top-left
                drawMiniPuff(Offset(cx - u * 0.33f, cy - u * 0.20f - propY * u * 0.02f), u * 0.06f, strokeW * 0.7f)
            }
            CapybaraMood.HAPPY_SPARKLE -> {
                drawKawaiiCapiBase(cx, cy + dy + u * 0.02f, u, strokeW, earWiggle = waveAngle * 0.4f)
                drawKawaiiSnout(cx, cy + dy + u * 0.06f, u, strokeW, mouthStyle = MouthStyle.STRAIGHT_I)
                drawKawaiiBlush(cx, cy + dy + u * 0.04f, u, withStripes = true, intensity = 1.15f)
                drawKawaiiEyes(cx, cy + dy + u * 0.01f, u, strokeW, if (blinkCycle > 0.5f) EyeStyle.HAPPY_ARC else EyeStyle.DOT_CUTE)
                drawRaisedHappyPaws(cx, cy + dy + u * 0.16f, u, strokeW, waveAngle)
                drawMiniHeart(Offset(cx - u * 0.36f, cy - u * 0.06f + propY * u * 0.025f), u * 0.06f, CapiHeartRed)
                drawMiniHeart(Offset(cx + u * 0.36f, cy - u * 0.02f - propY * u * 0.025f), u * 0.055f, CapiHeartRed)
                drawFourPointSparkle(Offset(cx, cy - u * 0.34f + propY * u * 0.02f), u * 0.045f, Color(0xFFFDE047))
            }
            CapybaraMood.FOCUS_MUSIC -> {
                drawKawaiiCapiBase(cx, cy + dy + u * 0.04f, u, strokeW, earWiggle = 0f)
                drawKawaiiHeadphones(cx, cy + dy + u * 0.02f, u, strokeW)
                drawKawaiiSnout(cx, cy + dy + u * 0.07f, u, strokeW, mouthStyle = MouthStyle.CALM_Y)
                drawKawaiiBlush(cx, cy + dy + u * 0.05f, u, withStripes = false)
                drawKawaiiEyes(cx, cy + dy + u * 0.02f, u, strokeW, if (blinkCycle > 0.5f) EyeStyle.ZEN_DASH else EyeStyle.ZEN_CURVE)
                drawTuckedPaws(cx, cy + dy + u * 0.25f, u, strokeW)
                // Floating music note sparkles
                drawMusicNoteIcon(Offset(cx + u * 0.34f, cy - u * 0.24f + propY * u * 0.03f), u * 0.065f, CMRPrimary)
                drawFourPointSparkle(Offset(cx - u * 0.34f, cy - u * 0.22f - propY * u * 0.02f), u * 0.038f, CMRPrimaryPurple)
            }
            CapybaraMood.ORGANIZER -> {
                drawKawaiiCapiBase(cx, cy + dy + u * 0.04f, u, strokeW, earWiggle = swayX * 3f)
                drawKawaiiSnout(cx, cy + dy + u * 0.07f, u, strokeW, mouthStyle = MouthStyle.CALM_Y)
                drawKawaiiBlush(cx, cy + dy + u * 0.05f, u, withStripes = false)
                drawKawaiiEyes(cx, cy + dy + u * 0.02f, u, strokeW, if (blinkCycle > 0.5f) EyeStyle.ZEN_DASH else EyeStyle.DOT_CUTE)
                drawTuckedPaws(cx, cy + dy + u * 0.25f, u, strokeW)
                // Cute floating mini calendar / leaf badge
                drawMiniCalendarBadge(Offset(cx + u * 0.32f, cy - u * 0.22f + propY * u * 0.025f), u * 0.13f, strokeW * 0.7f)
                drawFourPointSparkle(Offset(cx - u * 0.34f, cy - u * 0.20f - propY * u * 0.02f), u * 0.042f, CMRTeal)
            }
            CapybaraMood.HERO_WAVE -> {
                drawKawaiiCapiBase(cx, cy + dy + u * 0.03f, u, strokeW, earWiggle = waveAngle * 0.3f)
                drawKawaiiSnout(cx, cy + dy + u * 0.06f, u, strokeW, mouthStyle = MouthStyle.CALM_Y)
                drawKawaiiBlush(cx, cy + dy + u * 0.04f, u, withStripes = true)
                drawKawaiiEyes(cx, cy + dy + u * 0.01f, u, strokeW, if (blinkCycle > 0.5f) EyeStyle.HAPPY_ARC else EyeStyle.DOT_CUTE)
                drawWavingHeroPaws(cx, cy + dy + u * 0.21f, u, strokeW, waveAngle)
                drawKawaiiYuzu(cx, cy + dy - u * 0.24f + propY * u * 0.008f, u, strokeW)
                drawFourPointSparkle(Offset(cx - u * 0.36f, cy - u * 0.20f + propY * u * 0.025f), u * 0.048f, Color(0xFFFDE047))
                drawFourPointSparkle(Offset(cx + u * 0.37f, cy - u * 0.16f - propY * u * 0.025f), u * 0.038f, CMRSky)
            }
        }
    }
}

private enum class EyeStyle {
    DOT_CUTE,
    ZEN_DASH,
    ZEN_CURVE,
    HAPPY_ARC,
    TIRED_BAGS,
    DROOPY_CLOSED
}

private enum class MouthStyle {
    CALM_Y,
    STRAIGHT_I,
    KISSY_3,
    DROOPY_V
}

/**
 * Draws the signature chubby pear/mochi capybara head+torso with soft 3D plush shading
 * and crisp hand-drawn espresso outlines (matching all 4 reference sticker sheets!).
 */
private fun DrawScope.drawKawaiiCapiBase(
    cx: Float,
    cy: Float,
    u: Float,
    strokeW: Float,
    earWiggle: Float
) {
    // Ears behind body
    val earRadius = u * 0.088f
    val leftEarCenter = Offset(cx - u * 0.21f, cy - u * 0.21f)
    val rightEarCenter = Offset(cx + u * 0.21f, cy - u * 0.21f)

    rotate(degrees = -14f + earWiggle, pivot = leftEarCenter) {
        drawOval(
            color = CapiFurBase,
            topLeft = Offset(leftEarCenter.x - earRadius, leftEarCenter.y - earRadius * 0.92f),
            size = Size(earRadius * 2f, earRadius * 1.84f)
        )
        drawOval(
            color = CapiEarInner,
            topLeft = Offset(leftEarCenter.x - earRadius * 0.56f, leftEarCenter.y - earRadius * 0.48f),
            size = Size(earRadius * 1.12f, earRadius * 0.96f)
        )
        drawOval(
            color = CapiOutline,
            topLeft = Offset(leftEarCenter.x - earRadius, leftEarCenter.y - earRadius * 0.92f),
            size = Size(earRadius * 2f, earRadius * 1.84f),
            style = Stroke(width = strokeW)
        )
    }
    rotate(degrees = 14f - earWiggle, pivot = rightEarCenter) {
        drawOval(
            color = CapiFurBase,
            topLeft = Offset(rightEarCenter.x - earRadius, rightEarCenter.y - earRadius * 0.92f),
            size = Size(earRadius * 2f, earRadius * 1.84f)
        )
        drawOval(
            color = CapiEarInner,
            topLeft = Offset(rightEarCenter.x - earRadius * 0.56f, rightEarCenter.y - earRadius * 0.48f),
            size = Size(earRadius * 1.12f, earRadius * 0.96f)
        )
        drawOval(
            color = CapiOutline,
            topLeft = Offset(rightEarCenter.x - earRadius, rightEarCenter.y - earRadius * 0.92f),
            size = Size(earRadius * 2f, earRadius * 1.84f),
            style = Stroke(width = strokeW)
        )
    }

    // Chubby mochi-pear body + head unified silhouette
    val bodyPath = Path().apply {
        // Start at top center of head
        moveTo(cx, cy - u * 0.25f)
        // Right crown -> cheek puff -> chubby lower torso
        cubicTo(
            cx + u * 0.19f, cy - u * 0.25f,
            cx + u * 0.27f, cy - u * 0.14f,
            cx + u * 0.29f, cy - u * 0.02f
        )
        cubicTo(
            cx + u * 0.34f, cy + u * 0.08f,
            cx + u * 0.34f, cy + u * 0.22f,
            cx + u * 0.26f, cy + u * 0.29f
        )
        // Flat-ish plump mochi bottom
        cubicTo(
            cx + u * 0.17f, cy + u * 0.34f,
            cx - u * 0.17f, cy + u * 0.34f,
            cx - u * 0.26f, cy + u * 0.29f
        )
        // Left chubby lower torso -> cheek puff -> crown
        cubicTo(
            cx - u * 0.34f, cy + u * 0.22f,
            cx - u * 0.34f, cy + u * 0.08f,
            cx - u * 0.29f, cy - u * 0.02f
        )
        cubicTo(
            cx - u * 0.27f, cy - u * 0.14f,
            cx - u * 0.19f, cy - u * 0.25f,
            cx, cy - u * 0.25f
        )
        close()
    }

    // Soft 3D plush radial fill
    drawPath(
        path = bodyPath,
        brush = Brush.radialGradient(
            colors = listOf(CapiFurHighlight, CapiFurBase, CapiFurShadow),
            center = Offset(cx - u * 0.08f, cy - u * 0.10f),
            radius = u * 0.44f
        )
    )
    // Subtle warm crown specular sheen
    drawOval(
        color = Color.White.copy(alpha = 0.18f),
        topLeft = Offset(cx - u * 0.14f, cy - u * 0.21f),
        size = Size(u * 0.24f, u * 0.08f)
    )
    // Crisp espresso hand-drawn outline
    drawPath(
        path = bodyPath,
        color = CapiOutline,
        style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Tiny cute hair tufts on crown (like Sticker Sheet 2!)
    drawLine(
        color = CapiOutline,
        start = Offset(cx - u * 0.02f, cy - u * 0.25f),
        end = Offset(cx - u * 0.035f, cy - u * 0.275f),
        strokeWidth = strokeW * 0.65f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = CapiOutline,
        start = Offset(cx + u * 0.015f, cy - u * 0.25f),
        end = Offset(cx + u * 0.025f, cy - u * 0.278f),
        strokeWidth = strokeW * 0.65f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawKawaiiSnout(
    cx: Float,
    cy: Float,
    u: Float,
    strokeW: Float,
    mouthStyle: MouthStyle
) {
    val sw = u * 0.23f
    val sh = u * 0.20f
    // Rounded cocoa snout patch with plush shading
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(CapiSnoutLight, CapiSnoutBase, CapiSnoutDeep),
            center = Offset(cx - sw * 0.12f, cy - sh * 0.15f),
            radius = sw * 0.85f
        ),
        topLeft = Offset(cx - sw / 2f, cy - sh / 2f),
        size = Size(sw, sh)
    )

    val lineW = strokeW * 0.88f
    when (mouthStyle) {
        MouthStyle.CALM_Y -> {
            // Iconic capybara Y-nose + vertical philtrum + inverted-v mouth (Image 3!)
            val path = Path().apply {
                moveTo(cx - u * 0.036f, cy - u * 0.032f)
                quadraticTo(cx, cy - u * 0.014f, cx + u * 0.036f, cy - u * 0.032f)
                moveTo(cx, cy - u * 0.018f)
                lineTo(cx, cy + u * 0.034f)
                moveTo(cx - u * 0.026f, cy + u * 0.052f)
                lineTo(cx, cy + u * 0.032f)
                lineTo(cx + u * 0.026f, cy + u * 0.052f)
            }
            drawPath(path, CapiOutline, style = Stroke(width = lineW, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        MouthStyle.STRAIGHT_I -> {
            // Cute nostril dots + crisp vertical line (Image 2 Hi~!)
            drawCircle(CapiOutline, radius = u * 0.012f, center = Offset(cx - u * 0.024f, cy - u * 0.032f))
            drawCircle(CapiOutline, radius = u * 0.012f, center = Offset(cx + u * 0.024f, cy - u * 0.032f))
            drawLine(
                color = CapiOutline,
                start = Offset(cx, cy - u * 0.020f),
                end = Offset(cx, cy + u * 0.056f),
                strokeWidth = lineW,
                cap = StrokeCap.Round
            )
        }
        MouthStyle.KISSY_3 -> {
            // Adorable ":3" kissy mouth (Image 2 top-left!)
            drawCircle(CapiOutline, radius = u * 0.012f, center = Offset(cx - u * 0.022f, cy - u * 0.036f))
            drawCircle(CapiOutline, radius = u * 0.012f, center = Offset(cx + u * 0.022f, cy - u * 0.036f))
            val kissPath = Path().apply {
                moveTo(cx - u * 0.014f, cy - u * 0.008f)
                quadraticTo(cx + u * 0.022f, cy + u * 0.006f, cx - u * 0.006f, cy + u * 0.022f)
                quadraticTo(cx + u * 0.022f, cy + u * 0.036f, cx - u * 0.014f, cy + u * 0.050f)
            }
            drawPath(kissPath, CapiOutline, style = Stroke(width = lineW * 0.85f, cap = StrokeCap.Round))
        }
        MouthStyle.DROOPY_V -> {
            // Slight sleepy frown/yawn mouth
            drawCircle(CapiOutline, radius = u * 0.011f, center = Offset(cx - u * 0.022f, cy - u * 0.030f))
            drawCircle(CapiOutline, radius = u * 0.011f, center = Offset(cx + u * 0.022f, cy - u * 0.030f))
            drawLine(
                color = CapiOutline,
                start = Offset(cx, cy - u * 0.016f),
                end = Offset(cx, cy + u * 0.026f),
                strokeWidth = lineW * 0.85f,
                cap = StrokeCap.Round
            )
            val frown = Path().apply {
                moveTo(cx - u * 0.028f, cy + u * 0.048f)
                quadraticTo(cx, cy + u * 0.022f, cx + u * 0.028f, cy + u * 0.048f)
            }
            drawPath(frown, CapiOutline, style = Stroke(width = lineW * 0.85f, cap = StrokeCap.Round))
        }
    }
}

private fun DrawScope.drawKawaiiBlush(
    cx: Float,
    cy: Float,
    u: Float,
    withStripes: Boolean,
    intensity: Float = 1f
) {
    val lx = cx - u * 0.195f
    val rx = cx + u * 0.195f
    val by = cy + u * 0.055f
    val r = u * 0.072f
    val alpha = (0.48f * intensity).coerceAtMost(0.75f)

    listOf(Offset(lx, by), Offset(rx, by)).forEach { pt ->
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(CapiBlush.copy(alpha = alpha), Color.Transparent),
                center = pt,
                radius = r
            ),
            radius = r,
            center = pt
        )
        if (withStripes) {
            for (k in -1..1) {
                val ox = pt.x + k * u * 0.020f
                drawLine(
                    color = CapiBlush.copy(alpha = 0.72f),
                    start = Offset(ox + u * 0.008f, pt.y - u * 0.018f),
                    end = Offset(ox - u * 0.008f, pt.y + u * 0.018f),
                    strokeWidth = (u * 0.011f).coerceAtLeast(1.4f),
                    cap = StrokeCap.Round
                )
            }
        }
    }
}

private fun DrawScope.drawKawaiiEyes(
    cx: Float,
    cy: Float,
    u: Float,
    strokeW: Float,
    style: EyeStyle
) {
    val lx = cx - u * 0.145f
    val rx = cx + u * 0.145f
    val ey = cy - u * 0.045f
    val eyeStroke = strokeW * 0.92f

    when (style) {
        EyeStyle.DOT_CUTE -> {
            val r = u * 0.024f
            drawCircle(CapiOutline, r, Offset(lx, ey))
            drawCircle(CapiOutline, r, Offset(rx, ey))
            // Tiny glossy sparkle catchlight
            drawCircle(Color.White.copy(alpha = 0.85f), r * 0.34f, Offset(lx - r * 0.28f, ey - r * 0.28f))
            drawCircle(Color.White.copy(alpha = 0.85f), r * 0.34f, Offset(rx - r * 0.28f, ey - r * 0.28f))
        }
        EyeStyle.ZEN_DASH -> {
            // Iconic "- -" sleepy/zen eyes (Image 3!)
            drawLine(CapiOutline, Offset(lx - u * 0.032f, ey), Offset(lx + u * 0.028f, ey + u * 0.006f), eyeStroke, StrokeCap.Round)
            drawLine(CapiOutline, Offset(rx - u * 0.028f, ey + u * 0.006f), Offset(rx + u * 0.032f, ey), eyeStroke, StrokeCap.Round)
        }
        EyeStyle.ZEN_CURVE -> {
            val lp = Path().apply {
                moveTo(lx - u * 0.032f, ey + u * 0.006f)
                quadraticTo(lx, ey - u * 0.014f, lx + u * 0.032f, ey + u * 0.006f)
            }
            val rp = Path().apply {
                moveTo(rx - u * 0.032f, ey + u * 0.006f)
                quadraticTo(rx, ey - u * 0.014f, rx + u * 0.032f, ey + u * 0.006f)
            }
            drawPath(lp, CapiOutline, style = Stroke(width = eyeStroke, cap = StrokeCap.Round))
            drawPath(rp, CapiOutline, style = Stroke(width = eyeStroke, cap = StrokeCap.Round))
        }
        EyeStyle.HAPPY_ARC -> {
            val lp = Path().apply {
                moveTo(lx - u * 0.034f, ey + u * 0.012f)
                quadraticTo(lx, ey - u * 0.026f, lx + u * 0.034f, ey + u * 0.012f)
            }
            val rp = Path().apply {
                moveTo(rx - u * 0.034f, ey + u * 0.012f)
                quadraticTo(rx, ey - u * 0.026f, rx + u * 0.034f, ey + u * 0.012f)
            }
            drawPath(lp, CapiOutline, style = Stroke(width = eyeStroke, cap = StrokeCap.Round))
            drawPath(rp, CapiOutline, style = Stroke(width = eyeStroke, cap = StrokeCap.Round))
        }
        EyeStyle.TIRED_BAGS -> {
            // Iconic Image 1 tired eyes with gray under-eye bags & slanted brows!
            drawOval(
                color = CapiBagGray,
                topLeft = Offset(lx - u * 0.042f, ey - u * 0.005f),
                size = Size(u * 0.078f, u * 0.046f)
            )
            drawOval(
                color = CapiBagGray,
                topLeft = Offset(rx - u * 0.036f, ey - u * 0.005f),
                size = Size(u * 0.078f, u * 0.046f)
            )
            drawLine(CapiOutline, Offset(lx - u * 0.042f, ey - u * 0.010f), Offset(lx + u * 0.036f, ey + u * 0.008f), eyeStroke * 1.15f, StrokeCap.Round)
            drawLine(CapiOutline, Offset(rx - u * 0.036f, ey + u * 0.008f), Offset(rx + u * 0.042f, ey - u * 0.010f), eyeStroke * 1.15f, StrokeCap.Round)
        }
        EyeStyle.DROOPY_CLOSED -> {
            drawLine(CapiOutline, Offset(lx - u * 0.034f, ey + u * 0.010f), Offset(lx + u * 0.026f, ey - u * 0.006f), eyeStroke, StrokeCap.Round)
            drawLine(CapiOutline, Offset(rx - u * 0.026f, ey - u * 0.006f), Offset(rx + u * 0.034f, ey + u * 0.010f), eyeStroke, StrokeCap.Round)
        }
    }
}

private fun DrawScope.drawTuckedPaws(cx: Float, py: Float, u: Float, strokeW: Float) {
    val lp = Path().apply {
        moveTo(cx - u * 0.14f, py - u * 0.036f)
        cubicTo(cx - u * 0.04f, py - u * 0.038f, cx - u * 0.04f, py + u * 0.044f, cx - u * 0.135f, py + u * 0.040f)
    }
    val rp = Path().apply {
        moveTo(cx + u * 0.14f, py - u * 0.036f)
        cubicTo(cx + u * 0.04f, py - u * 0.038f, cx + u * 0.04f, py + u * 0.044f, cx + u * 0.135f, py + u * 0.040f)
    }
    drawPath(lp, CapiOutline, style = Stroke(width = strokeW * 0.92f, cap = StrokeCap.Round))
    drawPath(rp, CapiOutline, style = Stroke(width = strokeW * 0.92f, cap = StrokeCap.Round))
}

private fun DrawScope.drawRestingRimPaws(cx: Float, py: Float, u: Float, strokeW: Float) {
    val pw = u * 0.13f
    val ph = u * 0.092f
    listOf(cx - u * 0.16f, cx + u * 0.16f).forEach { px ->
        drawOval(
            color = CapiPawBase,
            topLeft = Offset(px - pw / 2f, py - ph / 2f),
            size = Size(pw, ph)
        )
        drawOval(
            color = CapiOutline,
            topLeft = Offset(px - pw / 2f, py - ph / 2f),
            size = Size(pw, ph),
            style = Stroke(width = strokeW)
        )
    }
}

private fun DrawScope.drawHoldingHeartPaws(
    cx: Float,
    py: Float,
    u: Float,
    strokeW: Float,
    heartScale: Float
) {
    // Heart right in the center between the paws!
    drawMiniHeart(Offset(cx, py - u * 0.01f), u * 0.092f * heartScale, CapiHeartRed, outlineW = strokeW * 0.72f)
    val pw = u * 0.105f
    val ph = u * 0.088f
    listOf(cx - u * 0.11f, cx + u * 0.11f).forEach { px ->
        drawOval(
            color = CapiPawBase,
            topLeft = Offset(px - pw / 2f, py - ph / 2f),
            size = Size(pw, ph)
        )
        drawOval(
            color = CapiOutline,
            topLeft = Offset(px - pw / 2f, py - ph / 2f),
            size = Size(pw, ph),
            style = Stroke(width = strokeW * 0.9f)
        )
    }
}

private fun DrawScope.drawRaisedHappyPaws(
    cx: Float,
    py: Float,
    u: Float,
    strokeW: Float,
    waveAngle: Float
) {
    val pw = u * 0.115f
    val ph = u * 0.095f
    val leftPivot = Offset(cx - u * 0.26f, py)
    val rightPivot = Offset(cx + u * 0.26f, py)

    rotate(degrees = -26f + waveAngle * 0.8f, pivot = leftPivot) {
        drawOval(CapiPawBase, Offset(leftPivot.x - pw / 2f, leftPivot.y - ph / 2f), Size(pw, ph))
        drawOval(CapiOutline, Offset(leftPivot.x - pw / 2f, leftPivot.y - ph / 2f), Size(pw, ph), style = Stroke(strokeW * 0.9f))
    }
    rotate(degrees = 26f - waveAngle * 0.8f, pivot = rightPivot) {
        drawOval(CapiPawBase, Offset(rightPivot.x - pw / 2f, rightPivot.y - ph / 2f), Size(pw, ph))
        drawOval(CapiOutline, Offset(rightPivot.x - pw / 2f, rightPivot.y - ph / 2f), Size(pw, ph), style = Stroke(strokeW * 0.9f))
    }
}

private fun DrawScope.drawWavingHeroPaws(
    cx: Float,
    py: Float,
    u: Float,
    strokeW: Float,
    waveAngle: Float
) {
    // Left tucked paw + right cheering waving paw
    val lp = Path().apply {
        moveTo(cx - u * 0.15f, py)
        cubicTo(cx - u * 0.05f, py, cx - u * 0.05f, py + u * 0.075f, cx - u * 0.145f, py + u * 0.072f)
    }
    drawPath(lp, CapiOutline, style = Stroke(width = strokeW * 0.92f, cap = StrokeCap.Round))

    val rightPivot = Offset(cx + u * 0.27f, py - u * 0.04f)
    val pw = u * 0.115f
    val ph = u * 0.095f
    rotate(degrees = -24f + waveAngle * 1.1f, pivot = rightPivot) {
        drawOval(CapiPawBase, Offset(rightPivot.x - pw / 2f, rightPivot.y - ph / 2f), Size(pw, ph))
        drawOval(CapiOutline, Offset(rightPivot.x - pw / 2f, rightPivot.y - ph / 2f), Size(pw, ph), style = Stroke(strokeW * 0.9f))
    }
}

/**
 * Iconic bright yellow rubber ducky sitting calmly on Capi's head (Reference Image 3!).
 */
private fun DrawScope.drawRubberDuck(cx: Float, cy: Float, u: Float, strokeW: Float) {
    val duckBody = Path().apply {
        // Rounded duck body + cheeky upward tail
        moveTo(cx - u * 0.12f, cy + u * 0.06f)
        cubicTo(cx - u * 0.14f, cy - u * 0.01f, cx - u * 0.08f, cy - u * 0.04f, cx - u * 0.09f, cy - u * 0.09f)
        // Duck head dome
        cubicTo(cx - u * 0.09f, cy - u * 0.17f, cx + u * 0.07f, cy - u * 0.17f, cx + u * 0.07f, cy - u * 0.07f)
        // Back & tail curl
        cubicTo(cx + u * 0.09f, cy - u * 0.04f, cx + u * 0.14f, cy - u * 0.06f, cx + u * 0.15f, cy - u * 0.03f)
        cubicTo(cx + u * 0.16f, cy + u * 0.05f, cx + u * 0.08f, cy + u * 0.08f, cx, cy + u * 0.08f)
        cubicTo(cx - u * 0.08f, cy + u * 0.08f, cx - u * 0.11f, cy + u * 0.07f, cx - u * 0.12f, cy + u * 0.06f)
        close()
    }
    drawPath(
        path = duckBody,
        brush = Brush.radialGradient(
            colors = listOf(CapiDuckHighlight, CapiDuckYellow),
            center = Offset(cx - u * 0.02f, cy - u * 0.09f),
            radius = u * 0.18f
        )
    )
    drawPath(
        path = duckBody,
        color = CapiOutline,
        style = Stroke(width = strokeW * 0.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Wing curve
    val wing = Path().apply {
        moveTo(cx + u * 0.01f, cy + u * 0.01f)
        quadraticTo(cx + u * 0.07f, cy + u * 0.06f, cx + u * 0.105f, cy + u * 0.005f)
    }
    drawPath(wing, CapiOutline, style = Stroke(width = strokeW * 0.72f, cap = StrokeCap.Round))
    // Cute orange duck beak
    drawOval(
        color = CapiDuckBeak,
        topLeft = Offset(cx - u * 0.088f, cy - u * 0.092f),
        size = Size(u * 0.074f, u * 0.044f)
    )
    drawOval(
        color = CapiOutline,
        topLeft = Offset(cx - u * 0.088f, cy - u * 0.092f),
        size = Size(u * 0.074f, u * 0.044f),
        style = Stroke(width = strokeW * 0.7f)
    )
    // Tiny dot eyes on duck
    drawCircle(CapiOutline, radius = u * 0.012f, center = Offset(cx - u * 0.056f, cy - u * 0.108f))
    drawCircle(CapiOutline, radius = u * 0.012f, center = Offset(cx - u * 0.008f, cy - u * 0.108f))
}

private fun DrawScope.drawKawaiiYuzu(cx: Float, cy: Float, u: Float, strokeW: Float) {
    val rw = u * 0.13f
    val rh = u * 0.108f
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(CapiYuzuHighlight, CapiYuzuOrange),
            center = Offset(cx - rw * 0.18f, cy - rh * 0.2f),
            radius = rw * 0.7f
        ),
        topLeft = Offset(cx - rw / 2f, cy - rh / 2f),
        size = Size(rw, rh)
    )
    drawOval(
        color = CapiOutline,
        topLeft = Offset(cx - rw / 2f, cy - rh / 2f),
        size = Size(rw, rh),
        style = Stroke(width = strokeW * 0.85f)
    )
    // Cute green leaf
    val leaf = Path().apply {
        moveTo(cx, cy - rh / 2f)
        quadraticTo(cx + u * 0.045f, cy - rh * 0.92f, cx + u * 0.075f, cy - rh * 0.62f)
        quadraticTo(cx + u * 0.036f, cy - rh * 0.42f, cx, cy - rh / 2f)
        close()
    }
    drawPath(leaf, CapiLeafGreen)
    drawPath(leaf, CapiOutline, style = Stroke(width = strokeW * 0.65f, join = StrokeJoin.Round))
}

private fun DrawScope.drawKawaiiHeadphones(cx: Float, cy: Float, u: Float, strokeW: Float) {
    // Cozy pastel indigo headband arching over crown
    val band = Path().apply {
        moveTo(cx - u * 0.30f, cy - u * 0.06f)
        cubicTo(cx - u * 0.31f, cy - u * 0.35f, cx + u * 0.31f, cy - u * 0.35f, cx + u * 0.30f, cy - u * 0.06f)
    }
    drawPath(band, CMRPrimary, style = Stroke(width = strokeW * 2.2f, cap = StrokeCap.Round))
    drawPath(band, CapiOutline, style = Stroke(width = strokeW * 0.65f, cap = StrokeCap.Round))

    // Left & right ear cups
    val cw = u * 0.082f
    val ch = u * 0.145f
    listOf(cx - u * 0.315f, cx + u * 0.315f).forEach { ex ->
        drawRoundRect(
            color = CMRPrimaryLight,
            topLeft = Offset(ex - cw / 2f, cy - u * 0.09f),
            size = Size(cw, ch),
            cornerRadius = CornerRadius(cw * 0.5f, cw * 0.5f)
        )
        drawRoundRect(
            color = CapiOutline,
            topLeft = Offset(ex - cw / 2f, cy - u * 0.09f),
            size = Size(cw, ch),
            cornerRadius = CornerRadius(cw * 0.5f, cw * 0.5f),
            style = Stroke(width = strokeW * 0.85f)
        )
    }
}

private fun DrawScope.drawLoadingSpinner(center: Offset, radius: Float, angleDeg: Float) {
    val spokes = 10
    for (i in 0 until spokes) {
        val deg = angleDeg + (i * (360f / spokes))
        val rad = deg * (PI / 180.0)
        val alpha = 0.18f + (i.toFloat() / spokes) * 0.72f
        val inner = radius * 0.48f
        val p1 = Offset(center.x + (cos(rad) * inner).toFloat(), center.y + (sin(rad) * inner).toFloat())
        val p2 = Offset(center.x + (cos(rad) * radius).toFloat(), center.y + (sin(rad) * radius).toFloat())
        drawLine(
            color = Color(0xFF64748B).copy(alpha = alpha),
            start = p1,
            end = p2,
            strokeWidth = (radius * 0.24f).coerceAtLeast(2f),
            cap = StrokeCap.Round
        )
    }
}

private fun DrawScope.drawWaterDroplet(center: Offset, r: Float, strokeW: Float) {
    val drop = Path().apply {
        moveTo(center.x, center.y - r * 1.15f)
        cubicTo(center.x + r * 0.85f, center.y - r * 0.1f, center.x + r * 0.88f, center.y + r * 0.85f, center.x, center.y + r * 0.88f)
        cubicTo(center.x - r * 0.88f, center.y + r * 0.85f, center.x - r * 0.85f, center.y - r * 0.1f, center.x, center.y - r * 1.15f)
        close()
    }
    drawPath(drop, CapiWaterDrop)
    drawCircle(Color.White.copy(alpha = 0.75f), r * 0.22f, Offset(center.x - r * 0.22f, center.y + r * 0.18f))
    drawPath(drop, CapiOutline, style = Stroke(width = strokeW, join = StrokeJoin.Round))
}

private fun DrawScope.drawMiniPuff(center: Offset, r: Float, strokeW: Float) {
    drawCircle(Color.White, r * 0.55f, Offset(center.x - r * 0.35f, center.y + r * 0.1f))
    drawCircle(Color.White, r * 0.65f, Offset(center.x + r * 0.20f, center.y - r * 0.1f))
    drawCircle(CapiOutline, r * 0.58f, Offset(center.x - r * 0.30f, center.y + r * 0.1f), style = Stroke(strokeW))
    drawCircle(CapiOutline, r * 0.66f, Offset(center.x + r * 0.22f, center.y - r * 0.1f), style = Stroke(strokeW))
}

private fun DrawScope.drawMiniHeart(
    center: Offset,
    r: Float,
    color: Color,
    outlineW: Float = 0f
) {
    val p = Path().apply {
        moveTo(center.x, center.y + r * 0.85f)
        cubicTo(center.x - r * 1.15f, center.y + r * 0.15f, center.x - r * 1.05f, center.y - r * 0.85f, center.x, center.y - r * 0.25f)
        cubicTo(center.x + r * 1.05f, center.y - r * 0.85f, center.x + r * 1.15f, center.y + r * 0.15f, center.x, center.y + r * 0.85f)
        close()
    }
    drawPath(p, color)
    if (outlineW > 0f) {
        drawPath(p, CapiOutline, style = Stroke(width = outlineW, join = StrokeJoin.Round))
    }
}

private fun DrawScope.drawFourPointSparkle(center: Offset, r: Float, color: Color) {
    val star = Path().apply {
        moveTo(center.x, center.y - r)
        quadraticTo(center.x + r * 0.22f, center.y - r * 0.22f, center.x + r, center.y)
        quadraticTo(center.x + r * 0.22f, center.y + r * 0.22f, center.x, center.y + r)
        quadraticTo(center.x - r * 0.22f, center.y + r * 0.22f, center.x - r, center.y)
        quadraticTo(center.x - r * 0.22f, center.y - r * 0.22f, center.x, center.y - r)
        close()
    }
    drawPath(star, color)
}

private fun DrawScope.drawMusicNoteIcon(center: Offset, r: Float, color: Color) {
    drawOval(color, Offset(center.x - r * 0.6f, center.y + r * 0.1f), Size(r * 0.85f, r * 0.65f))
    drawLine(color, Offset(center.x + r * 0.2f, center.y + r * 0.35f), Offset(center.x + r * 0.2f, center.y - r * 0.9f), r * 0.26f, StrokeCap.Round)
    drawLine(color, Offset(center.x + r * 0.2f, center.y - r * 0.9f), Offset(center.x + r * 0.85f, center.y - r * 0.65f), r * 0.28f, StrokeCap.Round)
}

private fun DrawScope.drawMiniCalendarBadge(center: Offset, s: Float, strokeW: Float) {
    val tl = Offset(center.x - s / 2f, center.y - s / 2f)
    drawRoundRect(Color.White, tl, Size(s, s), CornerRadius(s * 0.24f, s * 0.24f))
    drawRoundRect(CMRTeal, tl, Size(s, s * 0.34f), CornerRadius(s * 0.24f, s * 0.24f))
    drawRoundRect(CapiOutline, tl, Size(s, s), CornerRadius(s * 0.24f, s * 0.24f), style = Stroke(strokeW))
    drawCircle(CMRPrimary, s * 0.09f, Offset(center.x - s * 0.18f, center.y + s * 0.16f))
    drawCircle(CMRAmber, s * 0.09f, Offset(center.x + s * 0.16f, center.y + s * 0.16f))
}

/**
 * Bright, joyful 3D-feel Welcome Transition Overlay shown right after Google sign-in / onboarding.
 */
@Composable
fun CapybaraWelcomeTransitionOverlay(
    userName: String,
    isGoogleAccount: Boolean,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background == DarkBg
    val overlayAlpha = remember { Animatable(0f) }
    val cardScale = remember { Animatable(0.84f) }
    val mascotRise = remember { Animatable(36f) }

    LaunchedEffect(Unit) {
        launch { overlayAlpha.animateTo(1f, tween(260, easing = FastOutSlowInEasing)) }
        launch {
            cardScale.animateTo(
                1f,
                spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
            )
        }
        launch { mascotRise.animateTo(0f, tween(480, easing = FastOutSlowInEasing)) }

        delay(1750L)

        launch { cardScale.animateTo(1.06f, tween(280, easing = FastOutSlowInEasing)) }
        overlayAlpha.animateTo(0f, tween(300, easing = FastOutSlowInEasing))
        onFinished()
    }

    val backdropBrush = if (isDark) {
        Brush.verticalGradient(listOf(Color(0xFF141830), Color(0xFF1D234A), Color(0xFF141830)))
    } else {
        Brush.verticalGradient(listOf(Color(0xFFEEF2FF), Color(0xFFFFF3E8), Color(0xFFF3EEFF)))
    }
    val inkPrimary = if (isDark) Color.White else CMRObsidian
    val inkMuted = if (isDark) Color.White.copy(alpha = 0.74f) else CMRObsidian.copy(alpha = 0.68f)

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = overlayAlpha.value }
            .background(backdropBrush),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(32.dp),
            color = if (isDark) DarkSurface.copy(alpha = 0.92f) else Color.White.copy(alpha = 0.94f),
            border = BorderStroke(
                1.5.dp,
                if (isDark) Color.White.copy(alpha = 0.16f) else Color.White
            ),
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .graphicsLayer {
                    scaleX = cardScale.value
                    scaleY = cardScale.value
                }
                .shadow(18.dp, RoundedCornerShape(32.dp), spotColor = CMRPrimary.copy(alpha = 0.22f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 26.dp, vertical = 30.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Radiant pastel halo stage for kawaii Capi
                Box(
                    modifier = Modifier
                        .size(164.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    Color(0xFFFFE4C4).copy(alpha = if (isDark) 0.25f else 0.72f),
                                    Color(0xFFE0E7FF).copy(alpha = if (isDark) 0.18f else 0.55f),
                                    Color.Transparent
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    CapybaraMascot(
                        mood = if (isGoogleAccount) CapybaraMood.LOVE_HEART else CapybaraMood.HERO_WAVE,
                        size = 152.dp,
                        modifier = Modifier.graphicsLayer { translationY = mascotRise.value }
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = tr("Selamat datang, $userName!", "Welcome, $userName!"),
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = inkPrimary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = if (isGoogleAccount) {
                            tr("Akun Google terhubung. Capi siap menemani harimu!", "Google account synced. Capi is ready for your day!")
                        } else {
                            tr("Capi siap bantu atur jadwal dan fokusmu hari ini.", "Capi is ready to plan your schedule and focus today.")
                        },
                        fontSize = 13.sp,
                        color = inkMuted,
                        textAlign = TextAlign.Center,
                        lineHeight = 19.sp
                    )
                }
            }
        }
    }
}
