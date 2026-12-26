package com.glasslauncher.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

enum class IconSize(val sizeDp: Int) {
    SMALL(52),
    MEDIUM(60),
    LARGE(68);

    companion object {
        fun fromName(name: String?): IconSize = entries.firstOrNull { it.name == name } ?: MEDIUM
    }
}

/** The shape the app icons are drawn with. */
enum class IconShape {
    /** The iOS shape: a rounded square. */
    SQUIRCLE,

    /** A circle. */
    CIRCLE,

    /** A soft rounded square. */
    ROUNDED;

    companion object {
        fun fromName(name: String?): IconShape =
            entries.firstOrNull { it.name == name } ?: SQUIRCLE
    }
}

/** The shape the icons use. The user can pick one in the settings. */
val LocalIconShape = staticCompositionLocalOf { IconShape.SQUIRCLE }

/** iOS-style glass chrome drawn over the wallpaper. */
data class LauncherPalette(
    val onWallpaper: Color,
    val onWallpaperMuted: Color,
    val glass: Color,
    val glassBorder: Color,
    val pill: Color,
    /** A veil over the wallpaper, so dark text stays readable in the light theme. */
    val scrim: Color,
)

private val GlassPalette = LauncherPalette(
    onWallpaper = Color.White,
    onWallpaperMuted = Color.White.copy(alpha = 0.72f),
    glass = Color(0x3DFFFFFF),
    glassBorder = Color(0x33FFFFFF),
    pill = Color(0x2EFFFFFF),
    scrim = Color.Transparent,
)

/** The light theme lays a white veil over the wallpaper and draws dark text on it. */
private val LightPalette = LauncherPalette(
    onWallpaper = Color(0xFF101317),
    onWallpaperMuted = Color(0xFF101317).copy(alpha = 0.68f),
    glass = Color(0x8CFFFFFF),
    glassBorder = Color(0x33FFFFFF),
    pill = Color(0x73FFFFFF),
    scrim = Color(0x73FFFFFF),
)

val LocalPalette = staticCompositionLocalOf { GlassPalette }

private val ChromeColors = darkColorScheme(
    primary = Color(0xFF0A84FF),
    onPrimary = Color.White,
    background = Color(0xFF0B0E13),
    onBackground = Color(0xFFF2F4F7),
    surface = Color(0xFF12161D),
    onSurface = Color(0xFFF2F4F7),
    surfaceVariant = Color(0xFF1C222B),
    onSurfaceVariant = Color(0xFFB6C0CC),
    outline = Color(0xFF3A4350),
)

private val ChromeLightColors = lightColorScheme(
    primary = Color(0xFF0A6CFF),
    onPrimary = Color.White,
    background = Color(0xFFF6F7F9),
    onBackground = Color(0xFF101317),
    surface = Color.White,
    onSurface = Color(0xFF101317),
    surfaceVariant = Color(0xFFE9ECF1),
    onSurfaceVariant = Color(0xFF4A5462),
    outline = Color(0xFFC7CDD6),
)

private val LauncherTypography = Typography()

@Composable
fun GlassLauncherTheme(
    lightTheme: Boolean = false,
    content: @Composable () -> Unit,
) {
    val palette = if (lightTheme) LightPalette else GlassPalette
    val colors = if (lightTheme) ChromeLightColors else ChromeColors
    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(colorScheme = colors, typography = LauncherTypography, content = content)
    }
}
