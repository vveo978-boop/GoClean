package com.marghich.goclean.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val GoCleanColorScheme = darkColorScheme(
    primary = GoldPrimary,
    onPrimary = ObsidianBlack,
    primaryContainer = Color(0xFF282211),
    onPrimaryContainer = GoldRadiant,
    secondary = GoldBorder,
    onSecondary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = ChampagneText,
    surface = GraphiteCard,
    onSurface = PureWhite,
    surfaceVariant = GraphiteCardElevated,
    onSurfaceVariant = TextSecondary,
    outline = GoldBorder,
    error = StatusDangerRed,
    onError = PureWhite
)

@Composable
fun GoCleanTheme(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = GoCleanColorScheme,
            typography = GoCleanTypography,
            content = content
        )
    }
}

private fun Color(value: Long) = androidx.compose.ui.graphics.Color(value)
