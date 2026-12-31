package com.marghich.goclean.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Core Obsidian & Graphite Palette
val ObsidianBlack = Color(0xFF0B0C10)
val DeepObsidian = Color(0xFF07080B)
val GraphiteCard = Color(0xFF141721)
val GraphiteCardElevated = Color(0xFF1B1F2C)
val GraphiteSurface = Color(0xFF11131B)
val WarningCardBg = Color(0xFF221A10)
val WarningCardBgEnd = Color(0xFF15120D)

// Luxury Metallic Gold Palette
val GoldRadiant = Color(0xFFFFD700)
val GoldLight = Color(0xFFF6DF89)
val GoldPrimary = Color(0xFFD4AF37)
val GoldBorder = Color(0xFFC5A059)
val GoldMuted = Color(0xFF8C7235)
val GoldDark = Color(0xFF9F7E28)
val ChampagneText = Color(0xFFF3E5AB)
val ChampagneSubtle = Color(0xFFCBBF92)

// Neutrals & Borders
val PureWhite = Color(0xFFF7F7FA)
val TextSecondary = Color(0xFF9DA3B4)
val BorderSubtle = Color(0xFF2D313F)
val DividerGold = Color(0x33D4AF37)

// Semantic Status Colors
val StatusSafeGreen = Color(0xFF39C679)
val StatusSafeGreenBg = Color(0xFF102A1D)
val StatusDangerRed = Color(0xFFE85454)
val StatusDangerRedBg = Color(0xFF2D1214)
val StatusWarningAmber = Color(0xFFF0A83A)
val StatusWarningAmberBg = Color(0xFF2C2010)

// Reusable Metallic Gold Gradients
val GoldButtonBrush = Brush.horizontalGradient(
    colors = listOf(
        Color(0xFFC79F32),
        Color(0xFFF6DF84),
        Color(0xFFFFE79A),
        Color(0xFFD4AF37),
        Color(0xFFA88321)
    )
)

val GoldTextBrush = Brush.verticalGradient(
    colors = listOf(
        Color(0xFFFFF0A8),
        Color(0xFFD4AF37)
    )
)

val GoldBorderBrush = Brush.linearGradient(
    colors = listOf(
        Color(0xFFFFE48C),
        Color(0xFFC5A059),
        Color(0xFF6B5525)
    )
)

val GoldCardHighlightBg = Brush.verticalGradient(
    colors = listOf(
        Color(0xFF201D14),
        Color(0xFF141721)
    )
)

val ObsidianRadialBg = Brush.radialGradient(
    colors = listOf(
        Color(0xFF1B1810),
        Color(0xFF0E1017),
        Color(0xFF0B0C10)
    )
)
