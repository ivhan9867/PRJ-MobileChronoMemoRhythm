package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.i18n.tr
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
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val w = size.width
                    val h = size.height
                    val c1 = Offset(w * 0.18f, h * 0.04f)
                    val r1 = w * 0.72f
                    val b1 = Brush.radialGradient(
                        colors = listOf(
                            (if (isDark) CMRPrimaryLight else AuroraLavender).copy(alpha = if (isDark) 0.24f else 0.42f),
                            Color.Transparent
                        ),
                        center = c1,
                        radius = r1
                    )
                    val c2 = Offset(w * 0.88f, h * 0.09f)
                    val r2 = w * 0.70f
                    val b2 = Brush.radialGradient(
                        colors = listOf(
                            (if (isDark) CMRPrimaryPurple else AuroraPeach).copy(alpha = if (isDark) 0.20f else 0.46f),
                            Color.Transparent
                        ),
                        center = c2,
                        radius = r2
                    )
                    val c3 = Offset(w * 0.50f, h * 0.26f)
                    val r3 = w * 0.60f
                    val b3 = Brush.radialGradient(
                        colors = listOf(
                            (if (isDark) DarkSky else AuroraSunny).copy(alpha = if (isDark) 0.12f else 0.26f),
                            Color.Transparent
                        ),
                        center = c3,
                        radius = r3
                    )
                    onDrawBehind {
                        drawCircle(brush = b1, radius = r1, center = c1)
                        drawCircle(brush = b2, radius = r2, center = c2)
                        drawCircle(brush = b3, radius = r3, center = c3)
                    }
                }
        )

        content()
    }
}

/**
 * Ultra-lightweight high-craft Bento surface card with cached 1dp top specular sheen
 * and minimal shadow overdraw for locked 60fps scrolling across all screens.
 */
@Composable
fun CMRBentoCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    containerColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.85f),
    shadowElevation: Dp = 1.dp,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val isDark = MaterialTheme.colorScheme.background == DarkBg
    val effectiveElevation = if (isDark) 0.dp else shadowElevation
    val cardContentColor = MaterialTheme.colorScheme.onSurface
    val ornamentContent: @Composable () -> Unit = {
        Box(
            modifier = Modifier.drawWithCache {
                val topSheen = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color.White.copy(alpha = if (isDark) 0.13f else 0.72f),
                        Color.Transparent
                    )
                )
                onDrawBehind {
                    drawLine(
                        brush = topSheen,
                        start = Offset(size.width * 0.14f, 0.8.dp.toPx()),
                        end = Offset(size.width * 0.86f, 0.8.dp.toPx()),
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }
        ) {
            content()
        }
    }
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = shape,
            color = containerColor,
            contentColor = cardContentColor,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = effectiveElevation,
            modifier = modifier,
            content = ornamentContent
        )
    } else {
        Surface(
            shape = shape,
            color = containerColor,
            contentColor = cardContentColor,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = effectiveElevation,
            modifier = modifier,
            content = ornamentContent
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

/**
 * High-craft layered squircle icon badge with soft multi-stop gradient & crisp inner rim highlight.
 * Replaces flat generic single-color circles/squares across Capydence.
 */
@Composable
fun CMRIconBadge(
    icon: ImageVector,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    cornerRadius: Dp = 13.dp,
    filledGradient: Boolean = false
) {
    val isDark = MaterialTheme.colorScheme.background == DarkBg
    val shape = RoundedCornerShape(cornerRadius)
    val bgBrush = if (filledGradient) {
        Brush.linearGradient(
            listOf(tint.copy(alpha = 0.96f), tint.copy(alpha = 0.72f))
        )
    } else {
        Brush.linearGradient(
            listOf(
                tint.copy(alpha = if (isDark) 0.28f else 0.17f),
                tint.copy(alpha = if (isDark) 0.14f else 0.08f)
            )
        )
    }
    val borderColor = if (filledGradient) {
        Color.White.copy(alpha = 0.28f)
    } else {
        tint.copy(alpha = if (isDark) 0.34f else 0.22f)
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(bgBrush)
            .then(
                Modifier.background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = if (isDark) 0.08f else 0.35f), Color.Transparent)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = shape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier.fillMaxSize()
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (filledGradient) Color.White else tint,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}

/**
 * Crisp authentic 4-color Google "G" vector logo drawn cleanly on Canvas (no raw text "G").
 */
@Composable
fun GoogleLogoIcon(
    modifier: Modifier = Modifier,
    size: Dp = 18.dp
) {
    Canvas(modifier = modifier.size(size)) {
        val strokeW = this.size.minDimension * 0.20f
        val pad = strokeW / 2f + 0.5f
        val arcSize = Size(this.size.width - pad * 2f, this.size.height - pad * 2f)
        val topLeft = Offset(pad, pad)
        val stroke = Stroke(width = strokeW, cap = StrokeCap.Butt)

        // Red top-left arc
        drawArc(Color(0xFFEA4335), startAngle = 215f, sweepAngle = 100f, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
        // Yellow left arc
        drawArc(Color(0xFFFBBC05), startAngle = 140f, sweepAngle = 78f, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
        // Green bottom arc
        drawArc(Color(0xFF34A853), startAngle = 42f, sweepAngle = 100f, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
        // Blue right-bottom arc
        drawArc(Color(0xFF4285F4), startAngle = -8f, sweepAngle = 54f, useCenter = false, topLeft = topLeft, size = arcSize, style = stroke)
        // Blue horizontal bar
        val cy = this.size.height / 2f
        drawLine(
            color = Color(0xFF4285F4),
            start = Offset(this.size.width * 0.50f, cy),
            end = Offset(this.size.width - pad, cy),
            strokeWidth = strokeW,
            cap = StrokeCap.Butt
        )
    }
}

/**
 * Friendly Capydence Guest Locked Gate shown when a Guest user tries to access Capi AI or Classes.
 */
@Composable
fun CMRGuestLockedGate(
    featureTitle: String,
    featureSubtitle: String,
    accentColor: Color,
    onSignInClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = MaterialTheme.colorScheme.background == DarkBg
    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.2.dp, accentColor.copy(alpha = if (isDark) 0.34f else 0.22f)),
            shadowElevation = if (isDark) 4.dp else 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = accentColor.copy(alpha = 0.14f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = tr("KHUSUS PENGGUNA TERDAFTAR", "REGISTERED ACCOUNT REQUIRED"),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.9.sp,
                            color = accentColor
                        )
                    }
                }

                CapybaraMascot(
                    mood = CapybaraMood.PEEK_HI,
                    size = 132.dp,
                    animated = true
                )

                Text(
                    text = featureTitle,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = featureSubtitle,
                    fontSize = 13.sp,
                    lineHeight = 19.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = onSignInClick,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accentColor,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                ) {
                    Text(
                        text = tr("Masuk / Daftar Sekarang", "Sign In / Sign Up"),
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold
                    )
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
