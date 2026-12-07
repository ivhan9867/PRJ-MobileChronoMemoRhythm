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
                        (if (isDark) CMRPrimary else AuroraLavender).copy(alpha = if (isDark) 0.22f else 0.44f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.22f, h * 0.04f),
                    radius = w * 0.72f
                ),
                radius = w * 0.72f,
                center = Offset(w * 0.22f, h * 0.04f)
            )

            // Top-right warm peach-violet hint for editorial warmth (Ref 1 + Ref 2 blend)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (isDark) CMRPrimaryPurple else AuroraPeach).copy(alpha = if (isDark) 0.16f else 0.34f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.88f, h * 0.10f),
                    radius = w * 0.65f
                ),
                radius = w * 0.65f,
                center = Offset(w * 0.88f, h * 0.10f)
            )

            // Subtle mid-top sky sheen
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (isDark) CMRSky else AuroraSky).copy(alpha = if (isDark) 0.08f else 0.18f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.55f, h * 0.24f),
                    radius = w * 0.55f
                ),
                radius = w * 0.55f,
                center = Offset(w * 0.55f, h * 0.24f)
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
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = shadowElevation,
            modifier = modifier,
            content = content
        )
    } else {
        Surface(
            shape = shape,
            color = containerColor,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = shadowElevation,
            modifier = modifier,
            content = content
        )
    }
}

/**
 * Adaptive high-contrast pill container color: Obsidian in Light Mode, Electric Indigo in Dark Mode.
 */
@Composable
fun cmrActivePillContainerColor(): Color {
    val isDark = MaterialTheme.colorScheme.background == DarkBg
    return if (isDark) CMRPrimary else CMRObsidian
}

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
