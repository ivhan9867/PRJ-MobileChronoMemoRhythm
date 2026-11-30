package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

val CMRPrimary = Color(0xFF4F46E5)
val CMRPrimaryPurple = Color(0xFF7C26CE)
val CMRTeal = Color(0xFF00786F)
val CMRTealSecondary = Color(0xFF087184)
val CMRAmber = Color(0xFFA84408)
val CMRAmberSecondary = Color(0xFFBE315C)
val CMRRose = Color(0xFFB52278)
val CMRRoseSecondary = Color(0xFF7131C7)
val CMRSky = Color(0xFF245AC7)
val CMRMint = Color(0xFF087C58)
val CMRDanger = Color(0xFFBD2349)
val CMRAccent = Color(0xFF7C3AED)
val CMRSuccess = Color(0xFF10B981)
val DarkSuccess = Color(0xFF34D399)

// Light Palette
val LightBg = Color(0xFFF6F7FF)
val LightSurface = Color(0xFFFFFFFF)
val LightText = Color(0xFF202944)
val LightMuted = Color(0xFF59647C)
val LightBorder = Color(0xFFDCE1F2)
val LightSoft = Color(0xFFEDF0FC)

// Dark Palette
val DarkBg = Color(0xFF10162C)
val DarkSurface = Color(0xFF1A2340)
val DarkText = Color(0xFFF1F4FF)
val DarkMuted = Color(0xFFB9C4DF)
val DarkBorder = Color(0xFF394564)
val DarkSoft = Color(0xFF253151)
val DarkPrimary = Color(0xFFB7AFFF)
val DarkTeal = Color(0xFF58D8C7)
val DarkAmber = Color(0xFFFFC07C)
val DarkDanger = Color(0xFFFF94AD)

// Brushes / Gradients
val PrimaryGradient = Brush.linearGradient(listOf(CMRPrimary, CMRPrimaryPurple))
val TealGradient = Brush.linearGradient(listOf(Color(0xFF00695F), CMRTealSecondary))
val AmberGradient = Brush.linearGradient(listOf(Color(0xFFA64C05), CMRAmberSecondary))
val RoseGradient = Brush.linearGradient(listOf(CMRRose, CMRRoseSecondary))
val SkyGradient = Brush.linearGradient(listOf(Color(0xFF1264BC), CMRPrimary))
val MintGradient = Brush.linearGradient(listOf(Color(0xFF087448), Color(0xFF007078)))
val NightGradient = Brush.linearGradient(listOf(Color(0xFF242866), Color(0xFF52278C), Color(0xFF224B8C)))
val MusicGradient = Brush.linearGradient(listOf(Color(0xFFB52278), Color(0xFF7131C7), Color(0xFF245AC7)))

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
