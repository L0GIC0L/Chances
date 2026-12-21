package com.l0gic0l.chances.ui

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.FilledTonalIconToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import com.l0gic0l.chances.data.ChancesViewModel
import com.l0gic0l.chances.tools.Tool
import com.l0gic0l.chances.ui.components.Polygons
import com.l0gic0l.chances.ui.components.pathIn
import com.l0gic0l.chances.ui.theme.JewelPalette
import com.l0gic0l.chances.ui.theme.isDarkScheme
import kotlinx.coroutines.delay

fun Tool.polygon(): RoundedPolygon = when (this) {
    Tool.Coin -> Polygons.cookie12
    Tool.Dice -> Polygons.square
    Tool.Straws -> Polygons.pentagon
    Tool.Wheel -> Polygons.sunny
    Tool.Cards -> Polygons.diamond
    Tool.Number -> Polygons.hexagon
    Tool.Oracle -> Polygons.flower
    Tool.Rps -> Polygons.cookie9
    Tool.Picker -> Polygons.triangle
}

@Composable
fun GalleryScreen(vm: ChancesViewModel, selected: Tool?, onSelect: (Tool) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(140.dp),
        modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Chances", style = MaterialTheme.typography.displaySmall)
                    Text(
                        "Leave it to luck — beautifully.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    FilledTonalIconToggleButton(checked = vm.dynamicColor, onCheckedChange = { vm.toggleDynamicColor() }) {
                        Icon(
                            if (vm.dynamicColor) Icons.Rounded.Wallpaper else Icons.Rounded.Palette,
                            contentDescription = if (vm.dynamicColor) "Using wallpaper colours" else "Using Chances colours",
                        )
                    }
                }
            }
        }
        itemsIndexed(Tool.entries, key = { _, t -> t.id }) { index, tool ->
            ToolTile(tool, index, tool == selected) { onSelect(tool) }
        }
    }
}

@Composable
private fun ToolTile(tool: Tool, index: Int, selected: Boolean, onClick: () -> Unit) {
    val dark = isDarkScheme()
    val a = tool.accent
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(40L * index)
        enter.animateTo(1f, spring(0.62f, 220f))
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(if (pressed) 0.95f else 1f, spring(0.45f, 600f), label = "press")

    val spin = rememberInfiniteTransition(label = "spin")
    val angle by spin.animateFloat(0f, 360f, infiniteRepeatable(tween(14000 + index * 900, easing = LinearEasing)), label = "a")

    val top = if (dark) lerp(a.deep, Color.Black, 0.15f) else lerp(a.light, Color.White, 0.35f)
    val bottom = if (dark) lerp(a.deep, Color.Black, 0.55f) else lerp(a.light, Color.White, 0.8f)
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = RoundedCornerShape(28.dp),
        color = Color.Transparent,
        border = if (selected) BorderStroke(2.5.dp, a.fill()) else null,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = enter.value.coerceIn(0f, 1f)
                translationY = (1f - enter.value) * 60.dp.toPx()
                scaleX = pressScale * (0.9f + 0.1f * enter.value); scaleY = scaleX
            },
    ) {
        Column(
            Modifier
                .background(Brush.verticalGradient(listOf(top, bottom)))
                .padding(16.dp)
                .height(132.dp),
        ) {
            Box(Modifier.size(58.dp), contentAlignment = Alignment.Center) {
                val poly = tool.polygon()
                Canvas(Modifier.fillMaxSize()) {
                    rotate(angle) {
                        drawPath(poly.pathIn(size), Brush.linearGradient(listOf(a.light, a.main), Offset.Zero, Offset(size.width, size.height)))
                    }
                }
                Icon(tool.icon, null, tint = a.deep, modifier = Modifier.size(26.dp))
            }
            Spacer(Modifier.weight(1f))
            Text(
                tool.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (dark) Color.White else a.deep,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                tool.tagline,
                style = MaterialTheme.typography.bodySmall,
                color = if (dark) a.light else lerp(a.deep, Color.Black, 0.2f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Shown in the detail pane on large screens before anything is picked. */
@Composable
fun WelcomePane() {
    val shapes = remember { Polygons.chaos }
    val morphs = remember { shapes.indices.map { Morph(shapes[it], shapes[(it + 1) % shapes.size]) } }
    val t = rememberInfiniteTransition(label = "welcome")
    val p by t.animateFloat(0f, shapes.size.toFloat(), infiniteRepeatable(tween(shapes.size * 1600, easing = LinearEasing)), label = "p")
    Column(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Canvas(Modifier.size(220.dp)) {
            val i = p.toInt() % shapes.size
            val f = p - p.toInt()
            // hold each shape, then morph with an ease
            val e = if (f < 0.55f) 0f else ((f - 0.55f) / 0.45f).let { it * it * (3 - 2 * it) }
            val c1 = JewelPalette[i % JewelPalette.size]
            val c2 = JewelPalette[(i + 1) % JewelPalette.size]
            val main = lerp(c1.main, c2.main, e)
            val light = lerp(c1.light, c2.light, e)
            rotate(p * 40f) {
                drawPath(morphs[i].pathIn(e, size), Brush.linearGradient(listOf(light, main), Offset.Zero, Offset(size.width, size.height)))
            }
            translate(size.width * 0.3f, size.height * 0.3f) {
                drawCircle(Color.White.copy(alpha = 0.18f), size.width * 0.08f, Offset.Zero)
            }
        }
        Spacer(Modifier.height(32.dp))
        Text("Take a chance", style = MaterialTheme.typography.displaySmall)
        Text(
            "Pick a tool to begin",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

