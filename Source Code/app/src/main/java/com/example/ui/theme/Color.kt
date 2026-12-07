package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Core Brand & High-Contrast Accents (Luminous Indigo x Soft Lavender-Pearl)
val CMRPrimary = Color(0xFF4F46E5)
val CMRPrimaryLight = Color(0xFF7B87FF)
val CMRPrimaryPurple = Color(0xFF7C3AED)
val CMRObsidian = Color(0xFF141724)
val CMRObsidianSurface = Color(0xFF1C2033)
val CMRLimeMint = Color(0xFF8EE57B)
val CMRTeal = Color(0xFF0D9488)
val CMRTealSecondary = Color(0xFF0891B2)
val CMRAmber = Color(0xFFD97706)
val CMRAmberSecondary = Color(0xFFEA580C)
val CMRRose = Color(0xFFDB2777)
val CMRRoseSecondary = Color(0xFF7C3AED)
val CMRSky = Color(0xFF2563EB)
val CMRMint = Color(0xFF059669)
val CMRDanger = Color(0xFFE11D48)
val CMRAccent = Color(0xFF7C3AED)
val CMRSuccess = Color(0xFF10B981)
val DarkSuccess = Color(0xFF3EE5A8)
val DarkSky = Color(0xFF5CC8FF)
val DarkMint = Color(0xFF3EE5A8)
val DarkRose = Color(0xFFFF7AA2)

// Soft Aurora & Bright Lively Pastel Card Tokens (#SOFTDAY x Mombo)
val AuroraLavender = Color(0xFFC8B8FF)
val AuroraPeach = Color(0xFFFFD6BA)
val AuroraSky = Color(0xFFBFE7FF)
val AuroraSunny = Color(0xFFFFE59A)
val PastelGreenBg = Color(0xFFE3F9EC)
val PastelAmberBg = Color(0xFFFFF1D6)
val PastelRoseBg = Color(0xFFFFE7EE)
val PastelLavenderBg = Color(0xFFEEEAFF)
val PastelSkyBg = Color(0xFFE6F3FF)
val PastelPeachBg = Color(0xFFFFEFE6)
val PastelSunnyBg = Color(0xFFFFF4C8)
val SunnyYellowAccent = Color(0xFFFFC845)

// Dark-mode vivid jewel-tinted card surfaces (high elevation separation & luminous contrast)
val DarkTintLavender = Color(0xFF23264F)
val DarkTintPeach = Color(0xFF362438)
val DarkTintMint = Color(0xFF163538)
val DarkTintSky = Color(0xFF172F4F)
val DarkTintSunny = Color(0xFF352C1D)

// Light Palette (Warm Luminous Pearl-Cream Canvas + Crisp Obsidian Ink)
val LightBg = Color(0xFFFAF7F4)
val LightSurface = Color(0xFFFFFFFF)
val LightText = Color(0xFF171A26)
val LightMuted = Color(0xFF646C84)
val LightBorder = Color(0xFFECE7F2)
val LightSoft = Color(0xFFF3EFF8)

// Dark Palette (Rich Midnight Indigo + Elevated Slate Cards + Luminous Readable Accents)
val DarkBg = Color(0xFF0E1222)
val DarkSurface = Color(0xFF181F36)
val DarkText = Color(0xFFF5F7FF)
val DarkMuted = Color(0xFFB3BEE0)
val DarkBorder = Color(0xFF334069)
val DarkSoft = Color(0xFF232C4B)
val DarkPrimary = Color(0xFF8E9AFF)
val DarkTeal = Color(0xFF47E6D2)
val DarkAmber = Color(0xFFFFCA58)
val DarkDanger = Color(0xFFFF6B8A)

// Brushes / Gradients
val PrimaryGradient = Brush.linearGradient(listOf(CMRPrimary, CMRPrimaryPurple))
val ObsidianHeroGradient = Brush.linearGradient(listOf(Color(0xFF121521), Color(0xFF1A1E33), Color(0xFF242848)))
val TealGradient = Brush.linearGradient(listOf(Color(0xFF0F766E), CMRTealSecondary))
val AmberGradient = Brush.linearGradient(listOf(Color(0xFFD97706), CMRAmberSecondary))
val RoseGradient = Brush.linearGradient(listOf(CMRRose, CMRRoseSecondary))
val SkyGradient = Brush.linearGradient(listOf(Color(0xFF1D4ED8), CMRPrimary))
val MintGradient = Brush.linearGradient(listOf(Color(0xFF059669), Color(0xFF0D9488)))
val NightGradient = Brush.linearGradient(listOf(Color(0xFF1A1E4D), Color(0xFF4C1D95), Color(0xFF1E3A8A)))
val MusicGradient = Brush.linearGradient(listOf(Color(0xFFDB2777), Color(0xFF7C3AED), Color(0xFF2563EB)))
val SoftDayPomodoroGradient = Brush.verticalGradient(listOf(Color(0xFFFFF5EA), Color(0xFFFEECE2), Color(0xFFF3ECFF)))
val SoftDayPomodoroDarkGradient = Brush.verticalGradient(listOf(Color(0xFF21254A), Color(0xFF2D2352), Color(0xFF1A2340)))
val SunnyCardGradient = Brush.linearGradient(listOf(Color(0xFFFFDC73), Color(0xFFFFC845)))

// Note card gradient helper
fun noteBrush(color: String): Brush {
    return when (color.lowercase()) {
        "lavender" -> PrimaryGradient
        "mint" -> MintGradient
        "peach" -> RoseGradient
        "sky" -> SkyGradient
        "sand" -> AmberGradient
        else -> PrimaryGradient
    }
}

fun trackCoverBrush(color: String): Brush {
    return when (color.lowercase()) {
        "sage" -> MusicGradient
        "peach" -> RoseGradient
        "lilac" -> PrimaryGradient
        "blue" -> SkyGradient
        else -> MusicGradient
    }
}
