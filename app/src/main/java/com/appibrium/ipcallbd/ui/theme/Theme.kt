package com.appibrium.ipcallbd.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val darkScheme = darkColorScheme(
    primary = Brand.Orange,
    onPrimary = Brand.OrangeInk,
    secondary = Brand.OrangeSoftDark,
    background = DarkPalette.Background,
    onBackground = DarkPalette.OnBackground,
    surface = DarkPalette.Surface,
    onSurface = DarkPalette.OnBackground,
    surfaceVariant = DarkPalette.SurfaceAlt,
    onSurfaceVariant = DarkPalette.OnSurfaceVariant,
    outline = DarkPalette.Outline,
    error = Brand.Danger,
    // Left unset, Material3 substitutes its own lilac for these. Anything that
    // paints a selected/tonal surface picks them up — SegmentedButton uses
    // secondaryContainer for the active segment — so an unset slot shows up as
    // stock M3 purple in the middle of an orange-branded screen.
    secondaryContainer = DarkPalette.AvatarBg,
    onSecondaryContainer = Brand.OrangeSoftDark,
    primaryContainer = DarkPalette.AvatarBg,
    onPrimaryContainer = Brand.OrangeSoftDark,
)

private val lightScheme = lightColorScheme(
    primary = Brand.Orange,
    onPrimary = Brand.OrangeInk,
    secondary = Brand.OrangeSoftLight,
    background = LightPalette.Background,
    onBackground = LightPalette.OnBackground,
    surface = LightPalette.Surface,
    onSurface = LightPalette.OnBackground,
    surfaceVariant = LightPalette.SurfaceAlt,
    onSurfaceVariant = LightPalette.OnSurfaceVariant,
    outline = LightPalette.Outline,
    error = Brand.Danger,
    // See the dark scheme above.
    secondaryContainer = LightPalette.AvatarBg,
    onSecondaryContainer = Brand.OrangeSoftLight,
    primaryContainer = LightPalette.AvatarBg,
    onPrimaryContainer = Brand.OrangeSoftLight,
)

private val typography = Typography(
    headlineMedium = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 30.sp),
    titleLarge = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Normal, fontSize = 26.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.Default, fontSize = 16.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.Default, fontSize = 14.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = 12.sp),
)

@Composable
fun IpCallTheme(mode: ThemeMode = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    MaterialTheme(
        colorScheme = if (dark) darkScheme else lightScheme,
        typography = typography,
        content = content,
    )
}
