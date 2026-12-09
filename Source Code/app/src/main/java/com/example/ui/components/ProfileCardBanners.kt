package com.example.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.ui.theme.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Immutable
data class ProfileBannerStyle(
    val id: String,
    val nameId: String,
    val nameEn: String,
    val isAnimated: Boolean,
    val colors: List<Color>,
    val accent: Color
)

object ProfileBannerCatalog {
    val ALL_BANNERS: List<ProfileBannerStyle> = listOf(
        // ─── 10 Animated Live Banners (0-alloc draw-phase Canvas) ───
        ProfileBannerStyle(
            id = "anim_aurora",
            nameId = "Aurora Ribbon",
            nameEn = "Aurora Ribbon",
            isAnimated = true,
            colors = listOf(Color(0xFF2E2A9B), Color(0xFF6D28D9), Color(0xFF0D9488)),
            accent = Color(0xFF93C5FD)
        ),
        ProfileBannerStyle(
            id = "anim_starlight",
            nameId = "Konstelasi",
            nameEn = "Constellation",
            isAnimated = true,
            colors = listOf(Color(0xFF0B1120), Color(0xFF1E1B4B), Color(0xFF312E81)),
            accent = Color(0xFFE0E7FF)
        ),
        ProfileBannerStyle(
            id = "anim_prism",
            nameId = "Sinar Prisma",
            nameEn = "Prism Rays",
            isAnimated = true,
            colors = listOf(Color(0xFF1D4ED8), Color(0xFF7C3AED), Color(0xFFEC4899)),
            accent = Color(0xFFFDE68A)
        ),
        ProfileBannerStyle(
            id = "anim_bubbles",
            nameId = "Deep Ocean",
            nameEn = "Deep Ocean",
            isAnimated = true,
            colors = listOf(Color(0xFF0C4A6E), Color(0xFF0284C7), Color(0xFF14B8A6)),
            accent = Color(0xFFBAE6FD)
        ),
        ProfileBannerStyle(
            id = "anim_sunbeams",
            nameId = "Golden Arcs",
            nameEn = "Golden Arcs",
            isAnimated = true,
            colors = listOf(Color(0xFF1C1917), Color(0xFF78350F), Color(0xFFD97706)),
            accent = Color(0xFFFDE047)
        ),
        ProfileBannerStyle(
            id = "anim_neon_pulse",
            nameId = "Cyber Mesh",
            nameEn = "Cyber Mesh",
            isAnimated = true,
            colors = listOf(Color(0xFF0F172A), Color(0xFF4C1D95), Color(0xFFBE185D)),
            accent = Color(0xFF67E8F9)
        ),
        ProfileBannerStyle(
            id = "anim_sakura",
            nameId = "Sakura Drift",
            nameEn = "Sakura Drift",
            isAnimated = true,
            colors = listOf(Color(0xFF9D174D), Color(0xFFDB2777), Color(0xFFFB7185)),
            accent = Color(0xFFFFE4E6)
        ),
        ProfileBannerStyle(
            id = "anim_ember",
            nameId = "Ember Glow",
            nameEn = "Ember Glow",
            isAnimated = true,
            colors = listOf(Color(0xFF18181B), Color(0xFF7C2D12), Color(0xFFEA580C)),
            accent = Color(0xFFFDBA74)
        ),
        ProfileBannerStyle(
            id = "anim_liquid",
            nameId = "Liquid Velvet",
            nameEn = "Liquid Velvet",
            isAnimated = true,
            colors = listOf(Color(0xFF3B0764), Color(0xFF6B21A8), Color(0xFF2563EB)),
            accent = Color(0xFFD8B4FE)
        ),
        ProfileBannerStyle(
            id = "anim_mint_wave",
            nameId = "Emerald Tide",
            nameEn = "Emerald Tide",
            isAnimated = true,
            colors = listOf(Color(0xFF064E3B), Color(0xFF047857), Color(0xFF10B981)),
            accent = Color(0xFFA7F3D0)
        ),

        // ─── 6 Classic Curated Static Banners ───
        ProfileBannerStyle(
            id = "static_indigo",
            nameId = "Indigo Mist",
            nameEn = "Indigo Mist",
            isAnimated = false,
            colors = listOf(Color(0xFF4338CA), Color(0xFF6366F1)),
            accent = Color(0xFFC7D2FE)
        ),
        ProfileBannerStyle(
            id = "static_matcha",
            nameId = "Matcha Calm",
            nameEn = "Matcha Calm",
            isAnimated = false,
            colors = listOf(Color(0xFF0F766E), Color(0xFF10B981)),
            accent = Color(0xFFA7F3D0)
        ),
        ProfileBannerStyle(
            id = "static_sunset",
            nameId = "Warm Dusk",
            nameEn = "Warm Dusk",
            isAnimated = false,
            colors = listOf(Color(0xFFEA580C), Color(0xFFF43F5E)),
            accent = Color(0xFFFED7AA)
        ),
        ProfileBannerStyle(
            id = "static_velvet",
            nameId = "Obsidian Slate",
            nameEn = "Obsidian Slate",
            isAnimated = false,
            colors = listOf(Color(0xFF18181B), Color(0xFF3F3F46)),
            accent = Color(0xFFD4D4D8)
        ),
        ProfileBannerStyle(
            id = "static_rose",
            nameId = "Berry Velvet",
            nameEn = "Berry Velvet",
            isAnimated = false,
            colors = listOf(Color(0xFF831843), Color(0xFFDB2777)),
            accent = Color(0xFFFBCFE8)
        ),
        ProfileBannerStyle(
            id = "static_ocean",
            nameId = "Nordic Sea",
            nameEn = "Nordic Sea",
            isAnimated = false,
            colors = listOf(Color(0xFF0369A1), Color(0xFF38BDF8)),
            accent = Color(0xFFE0F2FE)
        )
    )

    fun resolve(id: String?): ProfileBannerStyle {
        return ALL_BANNERS.find { it.id == id } ?: ALL_BANNERS.first()
    }
}

/**
 * 8 dedicated architectural & studio animated card themes exclusively for Circle Kelas `CourseCard`
 * (completely distinct from User Profile Banners!).
 */
object ClassCardThemeCatalog {
    val ALL_THEMES: List<ProfileBannerStyle> = listOf(
        ProfileBannerStyle(
            id = "class_blueprint",
            nameId = "Studio Blueprint",
            nameEn = "Studio Blueprint",
            isAnimated = true,
            colors = listOf(Color(0xFF0C1E42), Color(0xFF1D4ED8), Color(0xFF1E3A8A)),
            accent = Color(0xFF93C5FD)
        ),
        ProfileBannerStyle(
            id = "class_topography",
            nameId = "Contour Terra",
            nameEn = "Contour Terra",
            isAnimated = true,
            colors = listOf(Color(0xFF06372C), Color(0xFF0F766E), Color(0xFF115E59)),
            accent = Color(0xFF6EE7B7)
        ),
        ProfileBannerStyle(
            id = "class_glass_prism",
            nameId = "Kinetic Glass",
            nameEn = "Kinetic Glass",
            isAnimated = true,
            colors = listOf(Color(0xFF1E1B4B), Color(0xFF4338CA), Color(0xFF7C3AED)),
            accent = Color(0xFFC4B5FD)
        ),
        ProfileBannerStyle(
            id = "class_solar_orbit",
            nameId = "Orbital Lab",
            nameEn = "Orbital Lab",
            isAnimated = true,
            colors = listOf(Color(0xFF18181B), Color(0xFF451A03), Color(0xFF9A3412)),
            accent = Color(0xFFFDE047)
        ),
        ProfileBannerStyle(
            id = "class_soundwave",
            nameId = "Rhythm Wave",
            nameEn = "Rhythm Wave",
            isAnimated = true,
            colors = listOf(Color(0xFF3B0764), Color(0xFF831843), Color(0xFFBE185D)),
            accent = Color(0xFFFBCFE8)
        ),
        ProfileBannerStyle(
            id = "class_botanical",
            nameId = "Paper Botanical",
            nameEn = "Paper Botanical",
            isAnimated = true,
            colors = listOf(Color(0xFF122C22), Color(0xFF1B4D3E), Color(0xFF0D9488)),
            accent = Color(0xFFA7F3D0)
        ),
        ProfileBannerStyle(
            id = "class_minimal_ink",
            nameId = "Noir Editorial",
            nameEn = "Noir Editorial",
            isAnimated = true,
            colors = listOf(Color(0xFF0F172A), Color(0xFF1E293B), Color(0xFF334155)),
            accent = Color(0xFFFCD34D)
        ),
        ProfileBannerStyle(
            id = "class_coral_arch",
            nameId = "Sunset Portal",
            nameEn = "Sunset Portal",
            isAnimated = true,
            colors = listOf(Color(0xFF7C2D12), Color(0xFFC2410C), Color(0xFFE11D48)),
            accent = Color(0xFFFED7AA)
        )
    )

    fun resolve(themeId: String?, fallbackColor: String = "indigo"): ProfileBannerStyle {
        val exact = ALL_THEMES.find { it.id == themeId }
        if (exact != null) return exact
        return when (fallbackColor.lowercase()) {
            "teal" -> ALL_THEMES.first { it.id == "class_topography" }
            "amber" -> ALL_THEMES.first { it.id == "class_coral_arch" }
            else -> ALL_THEMES.first()
        }
    }
}

@Composable
fun ProfileBannerBackground(
    bannerId: String?,
    modifier: Modifier = Modifier,
    animate: Boolean = true
) {
    val style = remember(bannerId) { ProfileBannerCatalog.resolve(bannerId) }
    AnimatedBannerCanvasInternal(style = style, animate = animate, modifier = modifier)
}

@Composable
fun ClassCardAnimatedBackdrop(
    themeId: String?,
    fallbackColor: String = "indigo",
    modifier: Modifier = Modifier,
    animate: Boolean = true
) {
    val style = remember(themeId, fallbackColor) {
        ClassCardThemeCatalog.resolve(themeId, fallbackColor)
    }
    val phaseState = if (animate) {
        val inf = rememberInfiniteTransition(label = "class_card_studio_${style.id}")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(8400, easing = LinearEasing), RepeatMode.Restart),
            label = "class_studio_phase"
        )
    } else null

    val path1 = remember { Path() }
    val path2 = remember { Path() }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val t = phaseState?.value ?: 0.7f

        drawRect(
            brush = Brush.linearGradient(
                colors = style.colors,
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )

        when (style.id) {
            "class_blueprint" -> {
                // Precision architectural drafting grid + rotating compass arcs
                val step = 22.dp.toPx()
                var x = step
                while (x < w) {
                    drawLine(style.accent.copy(alpha = 0.09f), Offset(x, 0f), Offset(x, h), strokeWidth = 0.8.dp.toPx())
                    x += step
                }
                var y = step
                while (y < h) {
                    drawLine(style.accent.copy(alpha = 0.09f), Offset(0f, y), Offset(w, y), strokeWidth = 0.8.dp.toPx())
                    y += step
                }
                val compassCenter = Offset(w * 0.82f, h * 0.34f)
                for (i in 0..2) {
                    val r = (24f + i * 22f).dp.toPx()
                    drawCircle(style.accent.copy(alpha = 0.22f - i * 0.05f), r, compassCenter, style = Stroke(1.1.dp.toPx()))
                    drawArc(
                        color = Color.White.copy(alpha = 0.38f - i * 0.08f),
                        startAngle = (t * 26f) * (if (i % 2 == 0) 1f else -1f) + i * 60f,
                        sweepAngle = 72f,
                        useCenter = false,
                        topLeft = Offset(compassCenter.x - r, compassCenter.y - r),
                        size = Size(r * 2f, r * 2f),
                        style = Stroke(2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            "class_topography" -> {
                // 4 flowing topographic contour curves
                for (i in 0..3) {
                    val baseY = h * (0.24f + i * 0.19f)
                    val amp = (10f + i * 3f).dp.toPx()
                    path1.reset()
                    path1.moveTo(0f, baseY)
                    path1.cubicTo(
                        w * 0.32f, baseY - amp * sin(t + i * 0.9f),
                        w * 0.66f, baseY + amp * cos(t + i * 0.7f),
                        w, baseY - amp * 0.4f * sin(t + i)
                    )
                    drawPath(
                        path1,
                        style.accent.copy(alpha = 0.28f - i * 0.04f),
                        style = Stroke(width = (1.6f - i * 0.15f).dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            "class_glass_prism" -> {
                // Floating tilted translucent architectural glass panels
                for (i in 0..2) {
                    val px = w * (0.24f + i * 0.28f) + 8.dp.toPx() * sin(t + i * 1.4f)
                    val py = h * (0.30f + (i % 2) * 0.28f) + 5.dp.toPx() * cos(t + i)
                    val panelW = (54f + i * 12f).dp.toPx()
                    val panelH = (40f + i * 8f).dp.toPx()
                    rotate(degrees = -16f + i * 11f + 3f * sin(t + i), pivot = Offset(px, py)) {
                        drawRoundRect(
                            color = Color.White.copy(alpha = 0.09f + i * 0.02f),
                            topLeft = Offset(px - panelW / 2f, py - panelH / 2f),
                            size = Size(panelW, panelH),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(12.dp.toPx(), 12.dp.toPx())
                        )
                        drawRoundRect(
                            color = style.accent.copy(alpha = 0.28f),
                            topLeft = Offset(px - panelW / 2f, py - panelH / 2f),
                            size = Size(panelW, panelH),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(12.dp.toPx(), 12.dp.toPx()),
                            style = Stroke(1.dp.toPx())
                        )
                    }
                }
            }

            "class_solar_orbit" -> {
                // Elliptical orbital tracks + glowing satellite dot
                val cx = w * 0.78f
                val cy = h * 0.44f
                for (i in 0..2) {
                    val rx = (34f + i * 26f).dp.toPx()
                    val ry = (16f + i * 11f).dp.toPx()
                    rotate(degrees = -18f + i * 14f, pivot = Offset(cx, cy)) {
                        drawOval(
                            color = style.accent.copy(alpha = 0.24f - i * 0.05f),
                            topLeft = Offset(cx - rx, cy - ry),
                            size = Size(rx * 2f, ry * 2f),
                            style = Stroke(1.1.dp.toPx())
                        )
                        val satX = cx + rx * cos(t + i * 2.1f)
                        val satY = cy + ry * sin(t + i * 2.1f)
                        drawCircle(style.accent.copy(alpha = 0.85f), (2.8f - i * 0.4f).dp.toPx(), Offset(satX, satY))
                    }
                }
                drawCircle(
                    brush = Brush.radialGradient(listOf(style.accent.copy(alpha = 0.35f), Color.Transparent), Offset(cx, cy), 34.dp.toPx()),
                    radius = 34.dp.toPx(),
                    center = Offset(cx, cy)
                )
            }

            "class_soundwave" -> {
                // Flowing harmonic rhythm waves
                for (i in 0..2) {
                    val midY = h * (0.48f + i * 0.14f)
                    val amp = (14f - i * 3f).dp.toPx()
                    path1.reset()
                    path1.moveTo(0f, midY)
                    path1.cubicTo(
                        w * 0.28f, midY - amp * sin(t + i),
                        w * 0.62f, midY + amp * cos(t + i * 1.2f),
                        w, midY - amp * 0.6f * sin(t + i)
                    )
                    path1.lineTo(w, h)
                    path1.lineTo(0f, h)
                    path1.close()
                    drawPath(path1, style.accent.copy(alpha = 0.12f + i * 0.04f))
                }
            }

            "class_botanical" -> {
                // Layered organic botanical leaf arches
                for (i in 0..2) {
                    val lx = w * (0.76f + i * 0.11f)
                    val sway = 4f * sin(t + i * 1.1f)
                    rotate(degrees = -22f + i * 14f + sway, pivot = Offset(lx, h)) {
                        drawOval(
                            color = style.accent.copy(alpha = 0.16f + i * 0.03f),
                            topLeft = Offset(lx - 26.dp.toPx(), h - 108.dp.toPx() + i * 14.dp.toPx()),
                            size = Size(52.dp.toPx(), 120.dp.toPx())
                        )
                        drawOval(
                            color = style.accent.copy(alpha = 0.28f),
                            topLeft = Offset(lx - 26.dp.toPx(), h - 108.dp.toPx() + i * 14.dp.toPx()),
                            size = Size(52.dp.toPx(), 120.dp.toPx()),
                            style = Stroke(1.dp.toPx())
                        )
                    }
                }
            }

            "class_minimal_ink" -> {
                // Luxury editorial diagonal metallic hairlines + moving soft spotlight
                val spotX = w * (0.72f + 0.14f * cos(t))
                drawCircle(
                    brush = Brush.radialGradient(listOf(style.accent.copy(alpha = 0.16f), Color.Transparent), Offset(spotX, h * 0.24f), w * 0.42f),
                    radius = w * 0.42f,
                    center = Offset(spotX, h * 0.24f)
                )
                for (i in 0..3) {
                    val startX = w * (0.48f + i * 0.14f)
                    drawLine(
                        color = style.accent.copy(alpha = 0.26f - i * 0.05f),
                        start = Offset(startX, 0f),
                        end = Offset(startX - h * 0.55f, h),
                        strokeWidth = 1.2.dp.toPx()
                    )
                }
            }

            else -> {
                // class_coral_arch: Concentric glowing architectural portal arches
                val archCenterX = w * 0.84f
                for (i in 0..3) {
                    val archW = (52f + i * 32f).dp.toPx()
                    val archH = (86f + i * 28f).dp.toPx()
                    val pulseAlpha = (0.24f - i * 0.045f) + 0.04f * sin(t + i)
                    drawRoundRect(
                        color = style.accent.copy(alpha = pulseAlpha.coerceIn(0.05f, 0.35f)),
                        topLeft = Offset(archCenterX - archW / 2f, h - archH * 0.72f),
                        size = Size(archW, archH),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(archW / 2f, archW / 2f),
                        style = Stroke(1.5.dp.toPx())
                    )
                }
            }
        }
    }
}

@Composable
private fun AnimatedBannerCanvasInternal(
    style: ProfileBannerStyle,
    animate: Boolean,
    modifier: Modifier = Modifier
) {
    val shouldAnimate = style.isAnimated && animate
    val phaseState = if (shouldAnimate) {
        val inf = rememberInfiniteTransition(label = "banner_${style.id}")
        inf.animateFloat(
            initialValue = 0f,
            targetValue = (2.0 * PI).toFloat(),
            animationSpec = infiniteRepeatable(tween(7600, easing = LinearEasing), RepeatMode.Restart),
            label = "banner_phase"
        )
    } else null

    val path1 = remember { Path() }
    val path2 = remember { Path() }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val t = phaseState?.value ?: 0.8f

        // Base rich diagonal gradient
        drawRect(
            brush = Brush.linearGradient(
                colors = style.colors,
                start = Offset(0f, 0f),
                end = Offset(w, h)
            )
        )

        when (style.id) {
            "anim_aurora", "class_aurora" -> {
                path1.reset()
                path1.moveTo(0f, h * 0.65f)
                path1.cubicTo(
                    w * 0.30f, h * (0.30f + 0.16f * sin(t)),
                    w * 0.68f, h * (0.90f - 0.16f * cos(t)),
                    w, h * 0.42f
                )
                path1.lineTo(w, h)
                path1.lineTo(0f, h)
                path1.close()
                drawPath(path1, style.accent.copy(alpha = 0.22f))

                path2.reset()
                path2.moveTo(0f, h * 0.38f)
                path2.cubicTo(
                    w * 0.38f, h * (0.14f + 0.14f * cos(t)),
                    w * 0.72f, h * (0.64f + 0.12f * sin(t)),
                    w, h * 0.22f
                )
                drawPath(path2, Color.White.copy(alpha = 0.16f), style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round))
            }

            "anim_starlight", "class_galaxy" -> {
                // Constellation lines + twinkling stars
                val pts = listOf(
                    Offset(w * 0.16f, h * 0.28f),
                    Offset(w * 0.34f, h * 0.18f),
                    Offset(w * 0.56f, h * 0.36f),
                    Offset(w * 0.78f, h * 0.20f),
                    Offset(w * 0.88f, h * 0.62f),
                    Offset(w * 0.66f, h * 0.76f)
                )
                for (i in 0 until pts.lastIndex) {
                    drawLine(
                        color = style.accent.copy(alpha = 0.18f),
                        start = pts[i],
                        end = pts[i + 1],
                        strokeWidth = 1.dp.toPx()
                    )
                }
                pts.forEachIndexed { idx, p ->
                    val tw = (0.28f + 0.55f * (0.5f + 0.5f * sin(t * 1.6f + idx * 1.1f))).coerceIn(0.15f, 0.88f)
                    drawCircle(color = style.accent.copy(alpha = tw), radius = (1.6f + (idx % 3) * 0.7f).dp.toPx(), center = p)
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(style.accent.copy(alpha = 0.20f), Color.Transparent),
                        center = Offset(w * 0.84f, h * 0.22f),
                        radius = w * 0.28f
                    ),
                    radius = w * 0.28f,
                    center = Offset(w * 0.84f, h * 0.22f)
                )
            }

            "anim_prism", "class_ocean_prism" -> {
                // Diagonal sweeping luminous prism shafts
                for (i in 0..3) {
                    val shift = ((t / (2f * PI.toFloat()) + i * 0.26f) % 1.2f) - 0.1f
                    val startX = w * shift
                    drawLine(
                        brush = Brush.linearGradient(
                            listOf(Color.Transparent, Color.White.copy(alpha = 0.18f), style.accent.copy(alpha = 0.24f), Color.Transparent),
                            start = Offset(startX - w * 0.12f, 0f),
                            end = Offset(startX + w * 0.18f, h)
                        ),
                        start = Offset(startX - w * 0.12f, 0f),
                        end = Offset(startX + w * 0.18f, h),
                        strokeWidth = (18f + i * 5f).dp.toPx()
                    )
                }
            }

            "anim_bubbles" -> {
                for (i in 0..5) {
                    val bx = w * (0.12f + i * 0.16f + 0.03f * sin(t + i))
                    val progress = ((t / (2f * PI.toFloat()) + i * 0.19f) % 1f)
                    val by = h * (1.12f - progress * 1.28f)
                    val r = (7f + (i % 3) * 5f).dp.toPx()
                    drawCircle(color = style.accent.copy(alpha = 0.16f), radius = r, center = Offset(bx, by))
                    drawCircle(color = Color.White.copy(alpha = 0.28f), radius = r, center = Offset(bx, by), style = Stroke(1.dp.toPx()))
                }
            }

            "anim_sunbeams", "class_obsidian_gold" -> {
                val sunCenter = Offset(w * 0.86f, h * 0.22f)
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(style.accent.copy(alpha = 0.26f), Color.Transparent),
                        center = sunCenter,
                        radius = w * 0.40f
                    ),
                    radius = w * 0.40f,
                    center = sunCenter
                )
                for (i in 0..2) {
                    val rad = (26f + i * 24f + 4f * sin(t + i)).dp.toPx()
                    drawArc(
                        color = style.accent.copy(alpha = 0.30f - i * 0.07f),
                        startAngle = (t * 28f) + i * 95f,
                        sweepAngle = 115f,
                        useCenter = false,
                        topLeft = Offset(sunCenter.x - rad, sunCenter.y - rad),
                        size = Size(rad * 2f, rad * 2f),
                        style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            "anim_neon_pulse", "class_neon_horizon" -> {
                // Crisp perspective cyber grid lines + pulsing horizon glow
                val horizonY = h * 0.56f
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color.Transparent, style.accent.copy(alpha = 0.14f + 0.06f * sin(t)), Color.Transparent),
                        startY = horizonY - h * 0.22f,
                        endY = horizonY + h * 0.22f
                    )
                )
                for (i in 1..4) {
                    val y = horizonY + (h - horizonY) * (i / 4f)
                    drawLine(style.accent.copy(alpha = 0.20f), Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
                }
                for (i in -3..3) {
                    val topX = w * 0.5f + i * w * 0.12f
                    val botX = w * 0.5f + i * w * 0.26f
                    drawLine(style.accent.copy(alpha = 0.18f), Offset(topX, horizonY), Offset(botX, h), strokeWidth = 1.dp.toPx())
                }
            }

            "anim_sakura", "class_sakura_breeze" -> {
                for (i in 0..6) {
                    val prog = ((t / (2f * PI.toFloat()) + i * 0.16f) % 1f)
                    val px = w * (0.08f + i * 0.14f + 0.05f * sin(t + i))
                    val py = h * (-0.08f + prog * 1.18f)
                    rotate(degrees = (t * 40f) + i * 48f, pivot = Offset(px, py)) {
                        drawOval(
                            color = style.accent.copy(alpha = 0.52f),
                            topLeft = Offset(px - 5.dp.toPx(), py - 2.6.dp.toPx()),
                            size = Size(10.dp.toPx(), 5.2.dp.toPx())
                        )
                    }
                }
            }

            "anim_ember" -> {
                for (i in 0..7) {
                    val prog = ((t / (2f * PI.toFloat()) + i * 0.14f) % 1f)
                    val px = w * (0.10f + i * 0.12f + 0.03f * cos(t * 1.4f + i))
                    val py = h * (1.06f - prog * 1.12f)
                    val alpha = (1f - prog).coerceIn(0.08f, 0.85f)
                    drawCircle(color = style.accent.copy(alpha = alpha), radius = (1.8f + (i % 3) * 0.8f).dp.toPx(), center = Offset(px, py))
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(style.accent.copy(alpha = 0.20f), Color.Transparent),
                        center = Offset(w * 0.5f, h * 1.05f),
                        radius = w * 0.55f
                    ),
                    radius = w * 0.55f,
                    center = Offset(w * 0.5f, h * 1.05f)
                )
            }

            "anim_liquid" -> {
                val c1 = Offset(w * (0.24f + 0.12f * cos(t)), h * (0.32f + 0.14f * sin(t)))
                val c2 = Offset(w * (0.78f + 0.10f * sin(t)), h * (0.72f + 0.12f * cos(t)))
                drawCircle(
                    brush = Brush.radialGradient(listOf(style.accent.copy(alpha = 0.34f), Color.Transparent), c1, w * 0.38f),
                    radius = w * 0.38f,
                    center = c1
                )
                drawCircle(
                    brush = Brush.radialGradient(listOf(Color(0xFF60A5FA).copy(alpha = 0.28f), Color.Transparent), c2, w * 0.36f),
                    radius = w * 0.36f,
                    center = c2
                )
            }

            "anim_mint_wave", "class_emerald_tide", "class_sunset_dunes" -> {
                // Layered flowing dunes / waves
                path1.reset()
                path1.moveTo(0f, h * 0.68f)
                path1.cubicTo(
                    w * 0.32f, h * (0.50f + 0.10f * sin(t)),
                    w * 0.68f, h * (0.86f - 0.10f * cos(t)),
                    w, h * 0.58f
                )
                path1.lineTo(w, h)
                path1.lineTo(0f, h)
                path1.close()
                drawPath(path1, style.accent.copy(alpha = 0.20f))

                path2.reset()
                path2.moveTo(0f, h * 0.80f)
                path2.cubicTo(
                    w * 0.28f, h * (0.92f - 0.08f * sin(t)),
                    w * 0.72f, h * (0.64f + 0.08f * cos(t)),
                    w, h * 0.76f
                )
                path2.lineTo(w, h)
                path2.lineTo(0f, h)
                path2.close()
                drawPath(path2, Color.White.copy(alpha = 0.14f))
            }

            else -> {
                // Crisp static geometric accents
                drawCircle(
                    color = style.accent.copy(alpha = 0.18f),
                    radius = w * 0.26f,
                    center = Offset(w * 0.90f, h * 0.16f)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.10f),
                    radius = w * 0.18f,
                    center = Offset(w * 0.10f, h * 0.90f)
                )
            }
        }
    }
}

/**
 * Reusable Member Profile Card displayed in Circle Kelas Member Roster & Profile Card Studio preview.
 */
@Composable
fun ProfileMemberBannerCard(
    displayName: String,
    subtitle: String,
    photoUrl: String?,
    bannerId: String?,
    roleLabel: String? = null,
    isAdmin: Boolean = false,
    trailingContent: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.Transparent,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.24f)),
        shadowElevation = 3.dp,
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 84.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            ProfileBannerBackground(
                bannerId = bannerId,
                modifier = Modifier.matchParentSize()
            )
            // Subtle dark scrim for crisp white typography contrast
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color.Black.copy(alpha = 0.42f), Color.Black.copy(alpha = 0.16f))
                        )
                    )
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.24f),
                    border = BorderStroke(1.8.dp, Color.White.copy(alpha = 0.85f)),
                    modifier = Modifier.size(50.dp)
                ) {
                    if (!photoUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = photoUrl,
                            contentDescription = displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
                            Text(
                                text = displayName.trim().firstOrNull()?.uppercase() ?: "U",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 19.sp,
                                color = Color.White
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = displayName.ifBlank { "Member" },
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (!roleLabel.isNullOrBlank()) {
                            Surface(
                                shape = CircleShape,
                                color = if (isAdmin) Color.White.copy(alpha = 0.26f) else Color.Black.copy(alpha = 0.28f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = if (isAdmin) 0.55f else 0.25f))
                            ) {
                                Text(
                                    text = roleLabel,
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                    if (subtitle.isNotBlank()) {
                        Text(
                            text = subtitle,
                            fontSize = 11.5.sp,
                            color = Color.White.copy(alpha = 0.86f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                if (trailingContent != null) {
                    trailingContent()
                }
            }
        }
    }
}
