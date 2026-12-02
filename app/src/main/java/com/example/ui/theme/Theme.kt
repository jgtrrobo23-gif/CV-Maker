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
    primary = DeepInkNavy,
    onPrimary = IvoryPaper,
    primaryContainer = NavyContainer,
    onPrimaryContainer = OnNavyContainer,
    secondary = BurnishedTerracotta,
    onSecondary = CrispSheet,
    secondaryContainer = TerracottaContainer,
    onSecondaryContainer = OnTerracottaContainer,
    tertiary = ForestSage,
    onTertiary = CrispSheet,
    tertiaryContainer = SageContainer,
    onTertiaryContainer = OnSageContainer,
    background = IvoryPaper,
    onBackground = CharcoalInk,
    surface = CrispSheet,
    onSurface = CharcoalInk,
    surfaceVariant = SoftParchment,
    onSurfaceVariant = SlateMuted,
    surfaceContainerLow = Color(0xFFF6F2EA),
    surfaceContainer = SoftParchment,
    surfaceContainerHigh = WarmParchmentHigh,
    outline = OutlineWarm,
    outlineVariant = HairlineWarm,
    error = CrimsonError,
    onError = CrispSheet,
    errorContainer = CrimsonContainer,
    onErrorContainer = Color(0xFF410E0B)
)

private val DarkColorScheme = darkColorScheme(
    primary = WarmSand,
    onPrimary = DeepInkNavy,
    primaryContainer = DarkNavyContainer,
    onPrimaryContainer = WarmSand,
    secondary = CopperAccent,
    onSecondary = Color(0xFF3E1608),
    secondaryContainer = DarkCopperContainer,
    onSecondaryContainer = Color(0xFFFFDBD0),
    tertiary = DarkSage,
    onTertiary = Color(0xFF0A291E),
    background = MidnightSlate,
    onBackground = OffWhitePaper,
    surface = ElevatedNavy,
    onSurface = OffWhitePaper,
    surfaceVariant = SlateSurfaceVariant,
    onSurfaceVariant = MutedSilver,
    surfaceContainerLow = Color(0xFF131C2B),
    surfaceContainer = ElevatedNavy,
    surfaceContainerHigh = SlateSurfaceVariant,
    outline = DarkOutline,
    outlineVariant = DarkHairline
)

val FolioShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun FolioCraftTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = FolioShapes,
        content = content
    )
}
