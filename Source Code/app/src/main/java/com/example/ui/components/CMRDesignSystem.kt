package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.*

/**
 * Ambient Soft Lavender-Pearl (Light) / Deep Midnight Indigo (Dark) aurora mesh backdrop.
 * Drawn via lightweight radial gradients in a single Canvas pass (zero BlurMaskFilter overhead).
 */
@Composable
fun CMRAuroraBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val bgColor = MaterialTheme.colorScheme.background
    val isDark = bgColor == DarkBg

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgColor)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Top-left soft lavender glow
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (isDark) CMRPrimaryLight else AuroraLavender).copy(alpha = if (isDark) 0.24f else 0.42f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.18f, h * 0.04f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.18f, h * 0.04f)
            )

            // Top-right warm SoftDay peach-butter glow for bright joyful warmth
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (isDark) CMRPrimaryPurple else AuroraPeach).copy(alpha = if (isDark) 0.20f else 0.46f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.88f, h * 0.09f),
                    radius = w * 0.70f
                ),
                radius = w * 0.70f,
                center = Offset(w * 0.88f, h * 0.09f)
            )

            // Subtle mid-top sunny/sky warmth
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (isDark) DarkSky else AuroraSunny).copy(alpha = if (isDark) 0.12f else 0.26f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.50f, h * 0.26f),
                    radius = w * 0.60f
                ),
                radius = w * 0.60f,
                center = Offset(w * 0.50f, h * 0.26f)
            )
        }

        content()
    }
}

/**
 * Reusable high-craft Bento surface card with clean rounded corners and balanced border/elevation.
 */
@Composable
fun CMRBentoCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f),
    shadowElevation: Dp = 2.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val cardContentColor = MaterialTheme.colorScheme.onSurface
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = containerColor,
            contentColor = cardContentColor,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = shadowElevation,
            modifier = modifier,
            content = content
        )
    } else {
        Surface(
            shape = shape,
            color = containerColor,
            contentColor = cardContentColor,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = shadowElevation,
            modifier = modifier,
            content = content
        )
    }
}

/**
 * Adaptive vibrant pill container color: Bright Indigo in Light Mode, Luminous Periwinkle in Dark Mode
 * so primary buttons, tabs, and chips always stay lively, crisp, and legible.
 */
@Composable
fun cmrActivePillContainerColor(): Color {
    val isDark = MaterialTheme.colorScheme.background == DarkBg
    return if (isDark) CMRPrimaryLight else CMRPrimary
}

/**
 * Adaptive high-contrast semantic accent colors so icons & text never look dull/dead in Dark Mode.
 */
@Composable
fun cmrPrimaryAccent(): Color = if (MaterialTheme.colorScheme.background == DarkBg) DarkPrimary else CMRPrimary

@Composable
fun cmrSkyAccent(): Color = if (MaterialTheme.colorScheme.background == DarkBg) DarkSky else CMRSky

@Composable
fun cmrMintAccent(): Color = if (MaterialTheme.colorScheme.background == DarkBg) DarkMint else CMRMint

@Composable
fun cmrAmberAccent(): Color = if (MaterialTheme.colorScheme.background == DarkBg) DarkAmber else CMRAmber

@Composable
fun cmrTealAccent(): Color = if (MaterialTheme.colorScheme.background == DarkBg) DarkTeal else CMRTeal

@Composable
fun cmrDangerAccent(): Color = if (MaterialTheme.colorScheme.background == DarkBg) DarkDanger else CMRDanger

/**
 * High-contrast pastel priority badge colors matching Reference 1's clean editorial pills.
 */
@Composable
fun cmrPriorityColors(priority: String): Pair<Color, Color> {
    val isDark = MaterialTheme.colorScheme.background == DarkBg
    return when (priority) {
        "Tinggi" -> if (isDark) Color(0xFF4C192A) to DarkDanger else PastelRoseBg to CMRDanger
        "Rendah" -> if (isDark) Color(0xFF10382B) to DarkSuccess else PastelGreenBg to CMRMint
        else -> if (isDark) Color(0xFF3E2914) to DarkAmber else PastelAmberBg to CMRAmber
    }
}

enum class CMRCardTone {
    SURFACE,
    LAVENDER,
    PEACH,
    MINT,
    SKY,
    SUNNY
}

/**
 * Adaptive bright pastel Bento card surface (Mombo x SoftDay vibe in Light mode, rich subtle tint in Dark mode).
 */
@Composable
fun cmrTintedCardColor(tone: CMRCardTone): Color {
    val isDark = MaterialTheme.colorScheme.background == DarkBg
    return when (tone) {
        CMRCardTone.SURFACE -> MaterialTheme.colorScheme.surface
        CMRCardTone.LAVENDER -> if (isDark) DarkTintLavender else PastelLavenderBg
        CMRCardTone.PEACH -> if (isDark) DarkTintPeach else PastelPeachBg
        CMRCardTone.MINT -> if (isDark) DarkTintMint else PastelGreenBg
        CMRCardTone.SKY -> if (isDark) DarkTintSky else PastelSkyBg
        CMRCardTone.SUNNY -> if (isDark) DarkTintSunny else PastelSunnyBg
    }
}

@Composable
fun cmrEventTone(eventType: String): CMRCardTone = when (eventType) {
    "Kelas" -> CMRCardTone.LAVENDER
    "Belajar" -> CMRCardTone.MINT
    "Tidur" -> CMRCardTone.SKY
    else -> CMRCardTone.PEACH
}
