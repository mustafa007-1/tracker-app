package com.tracker.app.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/*
 * One blue on quiet greys: a grey page, plain groups on top of it, and colour only where it means something.
 * The colours are fixed instead of taken from the wallpaper, so the app looks the same and stays readable on every phone.
 */

private val Blue = Color(0xFF1565C0)
private val BlueSoft = Color(0xFFDCE8F8)
private val BlueInk = Color(0xFF0B3A6E)
private val Page = Color(0xFFF3F4F7)
private val Paper = Color(0xFFFFFFFF)

val LightColors = lightColorScheme(
    primary = Blue,
    onPrimary = Color.White,
    primaryContainer = BlueSoft,
    onPrimaryContainer = BlueInk,
    secondary = Color(0xFF4A5A70),
    onSecondary = Color.White,
    secondaryContainer = BlueSoft,
    onSecondaryContainer = BlueInk,
    tertiary = Blue,
    onTertiary = Color.White,
    tertiaryContainer = BlueSoft,
    onTertiaryContainer = BlueInk,
    background = Page,
    onBackground = Color(0xFF14171C),
    surface = Page,
    onSurface = Color(0xFF14171C),
    surfaceVariant = Paper, // cards
    onSurfaceVariant = Color(0xFF565D69),
    outline = Color(0xFF838A96),
    outlineVariant = Color(0xFFDFE2E8),
    error = Color(0xFFC62828),
    onError = Color.White,
    inverseSurface = Color(0xFF24272D),
    inverseOnSurface = Color(0xFFF2F3F5),
    inversePrimary = Color(0xFF8CBDF5),
    surfaceTint = Color.White, // menus and dialogs get lighter, not blue
    surfaceBright = Paper,
    surfaceDim = Color(0xFFE5E8ED),
    surfaceContainerLowest = Paper,
    surfaceContainerLow = Paper,
    surfaceContainer = Paper,
    surfaceContainerHigh = Page,
    surfaceContainerHighest = Paper
)

private val Sky = Color(0xFF8CBDF5)
private val SkyInk = Color(0xFFD6E6FA)
private val Night = Color(0xFF000000)
private val NightPaper = Color(0xFF1B1D21)
private val NightRaised = Color(0xFF26292E)

val DarkColors = darkColorScheme(
    primary = Sky,
    onPrimary = Color(0xFF06264A),
    primaryContainer = Color(0xFF1C3B5E),
    onPrimaryContainer = SkyInk,
    secondary = Color(0xFFB4C2D6),
    onSecondary = Color(0xFF1B2A3D),
    secondaryContainer = Color(0xFF243B55),
    onSecondaryContainer = SkyInk,
    tertiary = Sky,
    onTertiary = Color(0xFF06264A),
    tertiaryContainer = Color(0xFF1C3B5E),
    onTertiaryContainer = SkyInk,
    background = Night,
    onBackground = Color(0xFFF2F3F5),
    surface = Night,
    onSurface = Color(0xFFF2F3F5),
    surfaceVariant = NightPaper, // cards
    onSurfaceVariant = Color(0xFFA6ACB7),
    outline = Color(0xFF7D8490),
    outlineVariant = Color(0xFF30343B),
    error = Color(0xFFEF9A9A),
    onError = Color(0xFF4A0B0B),
    inverseSurface = Color(0xFFE5E8ED),
    inverseOnSurface = Color(0xFF14171C),
    inversePrimary = Blue,
    surfaceTint = Color.White,
    surfaceBright = NightRaised,
    surfaceDim = Night,
    surfaceContainerLowest = Night,
    surfaceContainerLow = NightPaper,
    surfaceContainer = NightRaised,
    surfaceContainerHigh = NightRaised,
    surfaceContainerHighest = NightPaper
)
