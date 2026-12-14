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

private val GirviLightColors = lightColorScheme(
    primary = EmeraldDeep,
    onPrimary = Color.White,
    primaryContainer = EmeraldSoft,
    onPrimaryContainer = EmeraldDarkSurface,
    secondary = GoldRoyal,
    onSecondary = Color.White,
    secondaryContainer = GoldSoft,
    onSecondaryContainer = GoldDarkContainer,
    tertiary = SilverSlate,
    onTertiary = Color.White,
    tertiaryContainer = SilverSoft,
    onTertiaryContainer = EspressoInk,
    background = IvoryBackground,
    onBackground = EspressoInk,
    surface = WarmCreamSurface,
    onSurface = EspressoInk,
    surfaceVariant = WarmCreamVariant,
    onSurfaceVariant = BronzeMuted,
    outline = WarmOutline,
    error = OverdueCrimson,
    onError = Color.White,
    errorContainer = OverdueSoft,
    onErrorContainer = OverdueCrimson
)

private val GirviDarkColors = darkColorScheme(
    primary = GoldChampagne,
    onPrimary = EspressoInk,
    primaryContainer = GoldDarkContainer,
    onPrimaryContainer = GoldSoft,
    secondary = JadeLight,
    onSecondary = EmeraldDarkSurface,
    secondaryContainer = EmeraldDarkSurface,
    onSecondaryContainer = EmeraldSoft,
    tertiary = SilverSoft,
    onTertiary = SilverSlate,
    tertiaryContainer = CharcoalVariant,
    onTertiaryContainer = IvoryText,
    background = ObsidianBackground,
    onBackground = IvoryText,
    surface = CharcoalSurface,
    onSurface = IvoryText,
    surfaceVariant = CharcoalVariant,
    onSurfaceVariant = SandMuted,
    outline = DarkOutline,
    error = CrimsonLight,
    onError = EspressoInk,
    errorContainer = Color(0xFF4A1916),
    onErrorContainer = CrimsonLight
)

val GirviShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun GirviKhataTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) GirviDarkColors else GirviLightColors

    MaterialTheme(
        colorScheme = colorScheme,
        typography = GirviTypography,
        shapes = GirviShapes,
        content = content
    )
}
