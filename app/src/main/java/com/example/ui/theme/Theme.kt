package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LinkLeafDarkColorScheme = darkColorScheme(
    primary = LeafPrimaryDark,
    onPrimary = LeafOnPrimaryDark,
    primaryContainer = LeafPrimaryContainerDark,
    onPrimaryContainer = LeafOnPrimaryContainerDark,
    secondary = MossSecondaryDark,
    onSecondary = MossOnSecondaryDark,
    secondaryContainer = MossSecondaryContainerDark,
    onSecondaryContainer = MossOnSecondaryContainerDark,
    tertiary = ClayTertiaryDark,
    onTertiary = ClayOnTertiaryDark,
    tertiaryContainer = ClayTertiaryContainerDark,
    onTertiaryContainer = ClayOnTertiaryContainerDark,
    background = ForestBackgroundDark,
    onBackground = CreamOnBackgroundDark,
    surface = ForestSurfaceDark,
    onSurface = CreamOnSurfaceDark,
    surfaceVariant = ForestSurfaceVariantDark,
    onSurfaceVariant = SageOnSurfaceVariantDark,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant,
    surfaceContainerLowest = DarkSurfaceContainerLowest,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
    error = DarkError,
    onError = DarkOnError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer,
)

private val LinkLeafLightColorScheme = lightColorScheme(
    primary = ForestPrimary,
    onPrimary = ForestOnPrimary,
    primaryContainer = MintPrimaryContainer,
    onPrimaryContainer = ForestOnPrimaryContainer,
    secondary = MossSecondary,
    onSecondary = MossOnSecondary,
    secondaryContainer = SageSecondaryContainer,
    onSecondaryContainer = MossOnSecondaryContainer,
    tertiary = TerracottaTertiary,
    onTertiary = TerracottaOnTertiary,
    tertiaryContainer = ClayTertiaryContainer,
    onTertiaryContainer = TerracottaOnTertiaryContainer,
    background = ParchmentBackground,
    onBackground = InkOnBackground,
    surface = PureSurface,
    onSurface = InkOnSurface,
    surfaceVariant = LinenSurfaceVariant,
    onSurfaceVariant = MutedOnSurfaceVariant,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant,
    surfaceContainerLowest = LightSurfaceContainerLowest,
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,
    error = LightError,
    onError = LightOnError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer,
)

val LinkLeafShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun LinkLeafTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) LinkLeafDarkColorScheme else LinkLeafLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = LinkLeafTypography,
        shapes = LinkLeafShapes,
        content = content,
    )
}
