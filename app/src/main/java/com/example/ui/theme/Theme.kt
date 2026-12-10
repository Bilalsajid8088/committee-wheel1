package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

private val PremiumDarkColors = darkColorScheme(
    primary = EmeraldPrimary,
    onPrimary = EmeraldOnPrimary,
    primaryContainer = EmeraldContainer,
    onPrimaryContainer = OnEmeraldContainer,
    secondary = GoldSecondary,
    onSecondary = GoldOnSecondary,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = OnGoldContainer,
    tertiary = TealTertiary,
    onTertiary = EmeraldOnPrimary,
    tertiaryContainer = TealContainer,
    background = SlateBackground,
    onBackground = TextLight,
    surface = SlateSurface,
    onSurface = TextLight,
    surfaceVariant = SlateSurfaceElevated,
    onSurfaceVariant = TextMuted,
    outline = SlateBorder,
    error = DangerRed,
    onError = Color.White,
    errorContainer = DangerRedSoft
)

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun CommitteeManagerTheme(
    language: String = "ur",
    content: @Composable () -> Unit
) {
    val layoutDirection = if (language == "en") LayoutDirection.Ltr else LayoutDirection.Rtl
    CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
        MaterialTheme(
            colorScheme = PremiumDarkColors,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
