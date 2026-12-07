package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Core Brand & High-Contrast Accents (Obsidian x Soft Lavender-Pearl)
val CMRPrimary = Color(0xFF4F46E5)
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
val DarkSuccess = Color(0xFF34D399)

// Soft Aurora & Pastel Tint Tokens
val AuroraLavender = Color(0xFFC4B5FD)
val AuroraPeach = Color(0xFFFED7AA)
val AuroraSky = Color(0xFFBAE6FD)
val PastelGreenBg = Color(0xFFE6F7EC)
val PastelAmberBg = Color(0xFFFFF2DF)
val PastelRoseBg = Color(0xFFFFE7EE)
val PastelLavenderBg = Color(0xFFEEEBFE)

// Light Palette (Soft Lavender-Pearl Canvas + Crisp Obsidian Ink)
val LightBg = Color(0xFFF6F5FC)
val LightSurface = Color(0xFFFFFFFF)
val LightText = Color(0xFF141724)
val LightMuted = Color(0xFF636B83)
val LightBorder = Color(0xFFE5E7F5)
val LightSoft = Color(0xFFEDEEFA)

// Dark Palette (Deep Midnight Slate + Crisp Luminous Accents)
val DarkBg = Color(0xFF0D101D)
val DarkSurface = Color(0xFF161B2E)
val DarkText = Color(0xFFF3F5FF)
val DarkMuted = Color(0xFFA7B1CE)
val DarkBorder = Color(0xFF2A3250)
val DarkSoft = Color(0xFF212842)
val DarkPrimary = Color(0xFFA5B4FC)
val DarkTeal = Color(0xFF5EEAD4)
val DarkAmber = Color(0xFFFBBF24)
val DarkDanger = Color(0xFFFB7185)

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
