package com.l0gic0l.chances.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/** A jewel-tone accent: a pale tint, the true colour and a deep shade. */
@Immutable
data class Accent(val light: Color, val main: Color, val deep: Color) {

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
    val festive: List<Color> get() = listOf(light, main, deep, Gold.light, Gold.main)
}

val Gold = Accent(Color(0xFFF3DDA0), Color(0xFFD4A84B), Color(0xFF8C6A1E))
val Sapphire = Accent(Color(0xFFB4C8FF), Color(0xFF4A74D9), Color(0xFF1D3C8F))
val Terracotta = Accent(Color(0xFFF6BFA8), Color(0xFFCB6A48), Color(0xFF7E3520))
val Emerald = Accent(Color(0xFF9BE3C6), Color(0xFF2E9E78), Color(0xFF135C44))
val Burgundy = Accent(Color(0xFFF4B2C2), Color(0xFFB0405A), Color(0xFF6B1A2E))
val Teal = Accent(Color(0xFF9FDCE8), Color(0xFF2A93A6), Color(0xFF0F5562))
val Amethyst = Accent(Color(0xFFD3C2FF), Color(0xFF7D5BC9), Color(0xFF3E2A7A))
val Saffron = Accent(Color(0xFFFFD29C), Color(0xFFD98A2B), Color(0xFF7D4A0C))
val Plum = Accent(Color(0xFFF2B8E2), Color(0xFFA9558F), Color(0xFF5E2150))

/** Segment colours for the wheel / tokens: alternating warm and cool jewel tones. */
val JewelPalette = listOf(Sapphire, Saffron, Emerald, Burgundy, Teal, Gold, Amethyst, Terracotta, Plum)
