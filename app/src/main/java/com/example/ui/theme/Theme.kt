package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val PaikraLightColorScheme = lightColorScheme(
    primary = StudioBlue,
    onPrimary = PureWhite,
    primaryContainer = SoftSkyTint,
    onPrimaryContainer = RoyalNavy,
    secondary = ImperialGold,
    onSecondary = ObsidianBlack,
    secondaryContainer = WarmGoldTint,
    onSecondaryContainer = DeepBronzeGold,
    tertiary = RoyalNavy,
    onTertiary = ChampagneGold,
    background = CrispSurface,
    onBackground = SlateInk,
    surface = PureWhite,
    onSurface = SlateInk,
    surfaceVariant = SoftSkyTint,
    onSurfaceVariant = MutedSlate,
    outline = OutlineBlue,
    error = CrimsonError,
    onError = PureWhite
)

private val PaikraDarkColorScheme = darkColorScheme(
    primary = ElectricAzure,
    onPrimary = ObsidianBlack,
    primaryContainer = DeepSapphire,
    onPrimaryContainer = PureWhite,
    secondary = ChampagneGold,
    onSecondary = ObsidianBlack,
    secondaryContainer = DeepBronzeGold,
    onSecondaryContainer = WarmGoldTint,
    tertiary = ImperialGold,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = PureWhite,
    surface = ObsidianElevated,
    onSurface = PureWhite,
    surfaceVariant = DeepSapphire,
    onSurfaceVariant = SoftSkyTint,
    outline = DeepSapphire,
    error = CrimsonError,
    onError = PureWhite
)

val PaikraShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun PaikraTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) PaikraDarkColorScheme else PaikraLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = PaikraTypography,
        shapes = PaikraShapes,
        content = content
    )
}
