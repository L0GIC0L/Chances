package com.l0gic0l.chances.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.l0gic0l.chances.tools.Tool

/** A tool's color: a pale tint, the true color, which white text reads on, and a deep shade. [spark] joins them in the confetti. */
@Immutable
data class Accent(val light: Color, val main: Color, val deep: Color, val spark: List<Color> = GoldSpark) {

    /** Text / icon colour that reads well on the plain surface. */
    @Composable
    @ReadOnlyComposable
    fun onSurface(): Color = if (isDarkScheme()) light else deep

    /** Filled button / strong emphasis. */
    @Composable
    @ReadOnlyComposable
    fun fill(): Color = if (isDarkScheme()) light else main

    @Composable
    @ReadOnlyComposable
    fun onFill(): Color = if (isDarkScheme()) lerp(deep, Color.Black, 0.45f) else Color.White

    @Composable
    @ReadOnlyComposable
    fun container(): Color =
        if (isDarkScheme()) lerp(deep, MaterialTheme.colorScheme.surface, 0.45f)
        else lerp(light, Color.White, 0.55f)

    @Composable
    @ReadOnlyComposable
    fun onContainer(): Color = if (isDarkScheme()) light else lerp(deep, Color.Black, 0.25f)

    /** Colours used for confetti and gradients. */
    val festive: List<Color> get() = listOf(light, main, deep) + spark
}

private val GoldSpark = listOf(Color(0xFFF3DDA0), Color(0xFFD4A84B))

val Gold = Accent(Color(0xFFF3DDA0), Color(0xFFD4A84B), Color(0xFF8C6A1E))
val Sapphire = Accent(Color(0xFFB4C8FF), Color(0xFF4A74D9), Color(0xFF1D3C8F))
val Terracotta = Accent(Color(0xFFF6BFA8), Color(0xFFCB6A48), Color(0xFF7E3520))
val Emerald = Accent(Color(0xFF9BE3C6), Color(0xFF2E9E78), Color(0xFF135C44))
val Burgundy = Accent(Color(0xFFF4B2C2), Color(0xFFB0405A), Color(0xFF6B1A2E))
val Teal = Accent(Color(0xFF9FDCE8), Color(0xFF2A93A6), Color(0xFF0F5562))
val Amethyst = Accent(Color(0xFFD3C2FF), Color(0xFF7D5BC9), Color(0xFF3E2A7A))
val Saffron = Accent(Color(0xFFFFD29C), Color(0xFFD98A2B), Color(0xFF7D4A0C))
val Plum = Accent(Color(0xFFF2B8E2), Color(0xFFA9558F), Color(0xFF5E2150))
val Olive = Accent(Color(0xFFDDE8B0), Color(0xFF7C8F3A), Color(0xFF3F4D16))

/**
 * The colors of the tools and of everything drawn in them.
 * [segments] color the slices of the wheel and the options of Decide, neighbors apart from each other.
 * [trim] is the metal of the wheel and the pattern on the cards.
 */
@Immutable
class Jewels(private val tools: List<Accent>, val segments: List<Accent>, val trim: Accent) {
    fun of(tool: Tool): Accent = tools[tool.ordinal]
    fun segment(index: Int): Accent = segments[index % segments.size]
}

/** The jewel tones that go with navy and gold, one for each tool. */
val JewelTones = Jewels(
    tools = listOf(Gold, Sapphire, Terracotta, Emerald, Burgundy, Teal, Amethyst, Saffron, Plum, Olive),
    segments = listOf(Sapphire, Saffron, Emerald, Burgundy, Teal, Gold, Amethyst, Terracotta, Plum),
    trim = Accent(Color(0xFFFBEBC0), Color(0xFFD4A84B), Color(0xFF8C6A1E)),
)

/** The three color families of a Material You scheme in place of the jewel tones. The wheel needs more, so there they are joined by their neighbors on the color wheel. */
fun jewelsOf(scheme: ColorScheme, dark: Boolean): Jewels {
    val spark = listOf(scheme.tertiary, scheme.tertiaryContainer)
    fun accent(strong: Color, container: Color, onContainer: Color): Accent =
        if (dark) Accent(strong, readable(strong, container), container, spark)
        else Accent(container, readable(strong, onContainer), lerp(strong, onContainer, 0.5f), spark)
    val families = listOf(
        accent(scheme.primary, scheme.primaryContainer, scheme.onPrimaryContainer),
        accent(scheme.tertiary, scheme.tertiaryContainer, scheme.onTertiaryContainer),
        accent(scheme.secondary, scheme.secondaryContainer, scheme.onSecondaryContainer),
    )
    return Jewels(
        tools = Tool.entries.map { families[it.ordinal % families.size] },
        segments = listOf(0f, 28f, -28f).flatMap { turn -> families.map { it.turned(turn) } },
        trim = families[1],
    )
}

private fun Accent.turned(degrees: Float) = Accent(light.tuned(degrees), main.tuned(degrees), deep.tuned(degrees), spark)

/** [color], moved towards the darker [towards] until white text on it has a contrast of 4.5 to 1. */
private fun readable(color: Color, towards: Color): Color {
    val enough = 1.05f / 4.6f - 0.05f
    return if (color.luminance() <= enough) color else lerp(color, towards, solve { lerp(color, towards, it).luminance() > enough })
}

val LocalJewels = staticCompositionLocalOf { JewelTones }
