package com.l0gic0l.chances.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import com.l0gic0l.chances.tools.Tool
import com.l0gic0l.chances.tools.accent
import com.l0gic0l.chances.ui.components.Polygons
import com.l0gic0l.chances.ui.components.pathIn
import com.l0gic0l.chances.ui.expressive.arriving
import com.l0gic0l.chances.ui.motion.decorativeMotion
import com.l0gic0l.chances.ui.motion.pressScale
import com.l0gic0l.chances.ui.theme.LocalJewels
import com.l0gic0l.chances.ui.theme.corner
import com.l0gic0l.chances.ui.theme.isDarkScheme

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
    Tool.Teams -> Polygons.clover
}

@Composable
fun GalleryScreen(selected: Tool?, onSelect: (Tool) -> Unit, modifier: Modifier = Modifier) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(140.dp),
        modifier = modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column(Modifier.fillMaxWidth().padding(start = 4.dp, top = 12.dp, bottom = 8.dp)) {
                Text("Chances", style = MaterialTheme.typography.displaySmall)
                Text(
                    "Leave it to luck — beautifully.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        // One tool too many for full rows: the first one takes a row to itself, so that none is left alone at the end.
        itemsIndexed(Tool.entries, key = { _, t -> t.id }, span = { i, _ -> GridItemSpan(if (i == 0 && Tool.entries.size % maxLineSpan == 1) maxLineSpan else 1) }) { index, tool ->
            BoxWithConstraints { ToolTile(tool, index, tool == selected, wide = maxWidth > 260.dp) { onSelect(tool) } }
        }
    }
}

@Composable
private fun ToolTile(tool: Tool, index: Int, selected: Boolean, wide: Boolean, onClick: () -> Unit) {
    val dark = isDarkScheme()
    val a = tool.accent
    val interaction = remember { MutableInteractionSource() }
    // The badge turns into a circle, or a circle's nearest thing into a sun, while it is pressed or its tool is open.
    val pressed by interaction.collectIsPressedAsState()
    val morph = remember(tool) { Morph(tool.polygon(), if (tool == Tool.Coin) Polygons.sunny else Polygons.circle) }
    val active by animateFloatAsState(if (pressed || selected) 1f else 0f, MaterialTheme.motionScheme.fastSpatialSpec(), label = "badge")
    val angle = if (decorativeMotion()) {
        rememberInfiniteTransition(label = "spin")
            .animateFloat(0f, 360f, infiniteRepeatable(tween(14000 + index * 900, easing = LinearEasing)), label = "a").value
    } else 0f

    val top = if (dark) lerp(a.deep, Color.Black, 0.15f) else lerp(a.light, Color.White, 0.35f)
    val bottom = if (dark) lerp(a.deep, Color.Black, 0.55f) else lerp(a.light, Color.White, 0.8f)
    Surface(
        onClick = onClick,
        interactionSource = interaction,
        shape = corner(28.dp),
        color = Color.Transparent,
        border = if (selected) BorderStroke(2.5.dp, a.fill()) else null,
        modifier = Modifier.fillMaxWidth().arriving(index).pressScale(interaction, 0.95f),
    ) {
        val ground = Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(top, bottom))).padding(16.dp)
        val badge = @Composable {
            Box(Modifier.size(58.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    rotate(angle) {
                        drawPath(morph.pathIn(active, size), Brush.linearGradient(listOf(a.light, a.main), Offset.Zero, Offset(size.width, size.height)))
                    }
                }
                Icon(tool.icon, null, tint = a.deep, modifier = Modifier.size(26.dp))
            }
        }
        if (wide) {
            Row(ground, verticalAlignment = Alignment.CenterVertically) {
                badge()
                Spacer(Modifier.width(16.dp))
                TileText(tool)
            }
        } else {
            Column(ground.height(132.dp)) {
                badge()
                Spacer(Modifier.weight(1f))
                TileText(tool)
            }
        }
    }
}

@Composable
private fun TileText(tool: Tool) {
    val dark = isDarkScheme()
    val a = tool.accent
    Column {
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

/** Shown in the detail pane on large screens before anything is picked. */
@Composable
fun WelcomePane() {
    val shapes = remember { Polygons.chaos }
    val morphs = remember { shapes.indices.map { Morph(shapes[it], shapes[(it + 1) % shapes.size]) } }
    val jewels = LocalJewels.current
    val p = if (decorativeMotion()) {
        rememberInfiniteTransition(label = "welcome")
            .animateFloat(0f, shapes.size.toFloat(), infiniteRepeatable(tween(shapes.size * 1600, easing = LinearEasing)), label = "p").value
    } else 0f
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
            val c1 = jewels.segment(i)
            val c2 = jewels.segment(i + 1)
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

