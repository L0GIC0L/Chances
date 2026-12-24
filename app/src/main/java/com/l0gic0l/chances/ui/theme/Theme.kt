package com.l0gic0l.chances.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.l0gic0l.chances.data.AppColors
import com.l0gic0l.chances.data.Contrast
import com.l0gic0l.chances.data.MotionStyle
import com.l0gic0l.chances.data.PaletteStyle
import com.l0gic0l.chances.data.ThemeMode
import com.l0gic0l.chances.data.UiPrefs

private val LightColors = lightColorScheme(
    primary = Color(0xFF3A5BA9),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDAE2FF),
    onPrimaryContainer = Color(0xFF001946),
    secondary = Color(0xFF575E71),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDBE2F9),
    onSecondaryContainer = Color(0xFF141B2C),
    tertiary = Color(0xFF8B5000),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDCBE),
    onTertiaryContainer = Color(0xFF2C1600),
    background = Color(0xFFFAF8FF),
    surface = Color(0xFFFAF8FF),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFB1C5FF),
    onPrimary = Color(0xFF002C70),
    primaryContainer = Color(0xFF1D438F),
    onPrimaryContainer = Color(0xFFDAE2FF),
    secondary = Color(0xFFBFC6DC),
    onSecondary = Color(0xFF293041),
    secondaryContainer = Color(0xFF3F4759),
    onSecondaryContainer = Color(0xFFDBE2F9),
    tertiary = Color(0xFFFFB870),
    onTertiary = Color(0xFF4A2800),
    tertiaryContainer = Color(0xFF6A3B00),
    onTertiaryContainer = Color(0xFFFFDCBE),
    background = Color(0xFF121318),
    surface = Color(0xFF121318),
)

// "Ink & champagne": a deep navy-ink base, champagne gold primary, sage teal and dusty rose supporting.
private val NavyGoldDark = darkColorScheme(
    primary = Color(0xFFE6C17A),
    onPrimary = Color(0xFF3F2E00),
    primaryContainer = Color(0xFF5B4300),
    onPrimaryContainer = Color(0xFFFFDEA6),
    secondary = Color(0xFF9FD3C2),
    onSecondary = Color(0xFF00382D),
    secondaryContainer = Color(0xFF1F4E44),
    onSecondaryContainer = Color(0xFFBBEFDD),
    tertiary = Color(0xFFF2B5C4),
    onTertiary = Color(0xFF51202E),
    tertiaryContainer = Color(0xFF6B2C3D),
    onTertiaryContainer = Color(0xFFFFD9E0),
    background = Color(0xFF121318),
    onBackground = Color(0xFFE3E2E9),
    surface = Color(0xFF121318),
    onSurface = Color(0xFFE3E2E9),
    surfaceVariant = Color(0xFF45464F),
    onSurfaceVariant = Color(0xFFC6C6D0),
    surfaceContainerLowest = Color(0xFF0D0E13),
    surfaceContainerLow = Color(0xFF1A1B21),
    surfaceContainer = Color(0xFF1E1F25),
    surfaceContainerHigh = Color(0xFF292A2F),
    surfaceContainerHighest = Color(0xFF34343A),
    surfaceBright = Color(0xFF38393F),
    surfaceDim = Color(0xFF121318),
    outline = Color(0xFF90909A),
    outlineVariant = Color(0xFF45464F),
    inverseSurface = Color(0xFFE3E2E9),
    inverseOnSurface = Color(0xFF2F3036),
    inversePrimary = Color(0xFF775A0B),
)

private val NavyGoldLight = lightColorScheme(
    primary = Color(0xFF775A0B),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFDEA6),
    onPrimaryContainer = Color(0xFF261900),
    secondary = Color(0xFF2E6A5C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFB2F0DD),
    onSecondaryContainer = Color(0xFF00201A),
    tertiary = Color(0xFF8A4A5A),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFD9E0),
    onTertiaryContainer = Color(0xFF380818),
    background = Color(0xFFFBF8F2),
    onBackground = Color(0xFF1C1B17),
    surface = Color(0xFFFBF8F2),
    onSurface = Color(0xFF1C1B17),
    surfaceVariant = Color(0xFFE9E2D0),
    onSurfaceVariant = Color(0xFF4B4739),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5F2EC),
    surfaceContainer = Color(0xFFEFEDE6),
    surfaceContainerHigh = Color(0xFFEAE7E1),
    surfaceContainerHighest = Color(0xFFE4E2DB),
    surfaceBright = Color(0xFFFBF8F2),
    surfaceDim = Color(0xFFDCD9D3),
    outline = Color(0xFF7C7767),
    outlineVariant = Color(0xFFCDC6B4),
    inverseSurface = Color(0xFF31302C),
    inverseOnSurface = Color(0xFFF4F0E9),
    inversePrimary = Color(0xFFE6C17A),
)

private val Base = Typography()

val ChancesTypography = Typography(
    displayLarge = Base.displayLarge.copy(fontWeight = FontWeight.Black, letterSpacing = (-1.5).sp),
    displayMedium = Base.displayMedium.copy(fontWeight = FontWeight.ExtraBold, letterSpacing = (-1).sp),
    displaySmall = Base.displaySmall.copy(fontWeight = FontWeight.Bold, letterSpacing = (-0.5).sp),
    headlineLarge = Base.headlineLarge.copy(fontWeight = FontWeight.Bold),
    headlineMedium = Base.headlineMedium.copy(fontWeight = FontWeight.Bold),
    headlineSmall = Base.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
    titleLarge = Base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = Base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = Base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
)

/** The app's theme as set in Settings, for the whole app. */
@Composable
fun ChancesTheme(prefs: UiPrefs, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalPrefs provides prefs) {
        ChancesTheme(
            mode = prefs.theme, colors = prefs.colors, dynamicColor = prefs.dynamicColor, pureBlack = prefs.pureBlack, accentHue = prefs.accentHue,
            palette = prefs.palette, contrast = prefs.contrast, corners = prefs.corners.factor, bouncy = prefs.motion == MotionStyle.BOUNCY,
            content = content,
        )
    }
}

@Composable
fun ChancesTheme(
    mode: ThemeMode = ThemeMode.SYSTEM,
    colors: AppColors = AppColors.MATERIAL_YOU,
    dynamicColor: Boolean = true,
    pureBlack: Boolean = false,
    /** Degrees to turn the built-in palette round the colour wheel; not used with wallpaper colours. */
    accentHue: Float = 0f,
    palette: PaletteStyle = PaletteStyle.VIBRANT,
    contrast: Contrast = Contrast.NORMAL,
    /** Rounding of every card and button relative to the default. */
    corners: Float = 1f,
    /** Springs that overshoot (Material's expressive motion) or glide to a stop (its standard motion). */
    bouncy: Boolean = true,
    content: @Composable () -> Unit,
) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val own = colors == AppColors.NAVY_GOLD
    val context = LocalContext.current
    val wallpaper = remember(dark, dynamicColor, own, context, LocalConfiguration.current) { if (dynamicColor && !own) wallpaperScheme(context, dark) else null }
    val scheme = remember(wallpaper, dark, own, pureBlack, accentHue, palette, contrast) {
        val base = if (own) navyGoldScheme(dark) else (wallpaper ?: builtInScheme(dark, accentHue)).styled(palette, dark)
        base.let { if (dark && pureBlack) it.blackened() else it }.contrasted(contrast, dark)
    }
    val jewels = remember(scheme, own, dark) { if (own) JewelTones else jewelsOf(scheme, dark) }
    CompositionLocalProvider(LocalCorners provides corners, LocalDark provides dark, LocalJewels provides jewels) {
        MaterialTheme(
            colorScheme = animateColorScheme(scheme),
            motionScheme = if (bouncy) MotionScheme.expressive() else MotionScheme.standard(),
            typography = ChancesTypography,
            shapes = remember(corners) { scaledShapes(corners) },
            content = content,
        )
    }
}

/** Null where the phone has no colours to give. */
private fun wallpaperScheme(context: Context, dark: Boolean): ColorScheme? =
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) null else if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)

/** The app's own colours, turned to an accent, for phones without wallpaper colours or with them switched off. */
fun builtInScheme(dark: Boolean, accentHue: Float): ColorScheme = (if (dark) DarkColors else LightColors).rotateHue(accentHue)

/** The navy and gold the app came with. */
fun navyGoldScheme(dark: Boolean): ColorScheme = if (dark) NavyGoldDark else NavyGoldLight

/** Rounding set in Settings, as a factor on every corner; see [corner]. */
val LocalCorners = staticCompositionLocalOf { 1f }

/** Whether the dark theme is on, whoever chose it. */
val LocalDark = staticCompositionLocalOf { false }

/** The preferences, for parts far below the view model. */
val LocalPrefs = staticCompositionLocalOf { UiPrefs() }

/** True when the theme is a dark one, whoever chose it. */
@Composable
@ReadOnlyComposable
fun isDarkScheme(): Boolean = LocalDark.current

/** A rounded corner of [size], scaled by the Corners setting. */
@Composable
@ReadOnlyComposable
fun corner(size: Dp): RoundedCornerShape = RoundedCornerShape(size * LocalCorners.current)

/** Material's corner sizes, scaled. */
private fun scaledShapes(factor: Float): Shapes {
    fun r(size: Int) = RoundedCornerShape((size * factor).dp)
    return Shapes(
        extraSmall = r(4), small = r(8), medium = r(12), large = r(16), extraLarge = r(28),
        largeIncreased = r(20), extraLargeIncreased = r(32), extraExtraLarge = r(48),
    )
}

/** The primary colour of the built-in palette turned by [hueShift], for colour swatches. */
fun accentSwatch(hueShift: Float): Color = LightColors.primary.tuned(hueShift, 1.7f)

/** Theme changes fade between colours instead of snapping. */
@Composable
private fun animateColorScheme(target: ColorScheme): ColorScheme {
    val spec = tween<Color>(400)
    @Composable
    fun a(c: Color) = animateColorAsState(c, spec, label = "scheme").value
    return target.copy(
        primary = a(target.primary),
        onPrimary = a(target.onPrimary),
        primaryContainer = a(target.primaryContainer),
        onPrimaryContainer = a(target.onPrimaryContainer),
        secondary = a(target.secondary),
        onSecondary = a(target.onSecondary),
        secondaryContainer = a(target.secondaryContainer),
        onSecondaryContainer = a(target.onSecondaryContainer),
        tertiary = a(target.tertiary),
        onTertiary = a(target.onTertiary),
        tertiaryContainer = a(target.tertiaryContainer),
        onTertiaryContainer = a(target.onTertiaryContainer),
        background = a(target.background),
        onBackground = a(target.onBackground),
        surface = a(target.surface),
        onSurface = a(target.onSurface),
        surfaceVariant = a(target.surfaceVariant),
        onSurfaceVariant = a(target.onSurfaceVariant),
        outline = a(target.outline),
        outlineVariant = a(target.outlineVariant),
        surfaceContainerLowest = a(target.surfaceContainerLowest),
        surfaceContainerLow = a(target.surfaceContainerLow),
        surfaceContainer = a(target.surfaceContainer),
        surfaceContainerHigh = a(target.surfaceContainerHigh),
        surfaceContainerHighest = a(target.surfaceContainerHighest),
        error = a(target.error),
        errorContainer = a(target.errorContainer),
        onErrorContainer = a(target.onErrorContainer),
    )
}
