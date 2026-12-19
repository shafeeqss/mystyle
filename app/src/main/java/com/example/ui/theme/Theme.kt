package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LightColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = Color.White,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = OnTerracottaContainer,
    secondary = EspressoSecondary,
    onSecondary = Color.White,
    secondaryContainer = EspressoContainer,
    onSecondaryContainer = OnEspressoContainer,
    tertiary = SageTertiary,
    onTertiary = Color.White,
    tertiaryContainer = SageContainer,
    onTertiaryContainer = OnSageContainer,
    background = AlabasterBackground,
    onBackground = InkOnSurface,
    surface = AlabasterBackground,
    onSurface = InkOnSurface,
    surfaceVariant = WarmSurface,
    onSurfaceVariant = MutedInk,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = WarmSurfaceLow,
    surfaceContainer = WarmSurface,
    surfaceContainerHigh = WarmSurfaceHigh,
    outline = WarmOutline,
    outlineVariant = WarmOutlineVariant,
    error = ErrorRed,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = OnErrorContainerLight,
)

private val DarkColorScheme = darkColorScheme(
    primary = CoralTerracotta,
    onPrimary = OnCoralTerracotta,
    primaryContainer = TerracottaContainerDark,
    onPrimaryContainer = OnTerracottaContainerDark,
    secondary = SandSecondaryDark,
    onSecondary = OnSandSecondaryDark,
    secondaryContainer = EspressoContainerDark,
    onSecondaryContainer = OnEspressoContainerDark,
    tertiary = MintSageDark,
    onTertiary = OnMintSageDark,
    tertiaryContainer = SageContainerDark,
    onTertiaryContainer = OnSageContainerDark,
    background = ObsidianBackground,
    onBackground = CreamOnDark,
    surface = ObsidianBackground,
    onSurface = CreamOnDark,
    surfaceVariant = ObsidianSurface,
    onSurfaceVariant = MutedCreamOnDark,
    surfaceContainerLowest = ObsidianBackground,
    surfaceContainerLow = ObsidianSurfaceLow,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    outline = OutlineDark,
    outlineVariant = OutlineVariantDark,
)

val MyStyleShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun MyStyleTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = MyStyleTypography,
        shapes = MyStyleShapes,
        content = content,
    )
}
