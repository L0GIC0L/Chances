package com.l0gic0l.chances.tools

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Toll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.l0gic0l.chances.data.ChancesViewModel
import com.l0gic0l.chances.data.ResultInfo
import com.l0gic0l.chances.data.odds
import com.l0gic0l.chances.ui.components.ChanceButton
import com.l0gic0l.chances.ui.components.Polygons
import com.l0gic0l.chances.ui.components.ResultCard
import com.l0gic0l.chances.ui.components.StatPill
import com.l0gic0l.chances.ui.components.ToolScreen
import com.l0gic0l.chances.ui.motion.decorativeMotion
import com.l0gic0l.chances.ui.components.pathIn
import com.l0gic0l.chances.ui.components.rememberCelebration
import com.l0gic0l.chances.ui.components.rememberHaptics
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

private val GoldHi = Color(0xFFFBEBC0)
private val GoldMid = Color(0xFFD9AE52)
private val GoldLo = Color(0xFF9A7426)
private val GoldEdge = Color(0xFF6E5216)

@Composable
fun CoinScreen(vm: ChancesViewModel, onBack: (() -> Unit)?) {
    val tool = Tool.Coin
    val accent = tool.accent
    val m = vm.coin
    val scope = rememberCoroutineScope()
    val celebration = rememberCelebration()
    val haptics = rememberHaptics()
    val textMeasurer = rememberTextMeasurer()

    val progress = remember { Animatable(1f) }
    val squash = remember { Animatable(1f) }
    var halfTurns by remember { mutableIntStateOf(0) }
    var startHeads by remember { mutableStateOf(m.headsUp) }
    var busy by remember { mutableStateOf(false) }

    // At rest the coin hovers a little above the table.
    val hover = if (decorativeMotion()) {
        rememberInfiniteTransition(label = "hover").animateFloat(0f, 1f, infiniteRepeatable(tween(1900, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "hover").value
    } else 0f

    fun flip() {
        if (busy) return
        busy = true
        val heads = Random.nextBoolean()
        startHeads = m.headsUp
        halfTurns = 2 * Random.nextInt(5, 8) + if (heads != m.headsUp) 1 else 0
        scope.launch {
            haptics.heavy()
            progress.snapTo(0f)
            progress.animateTo(1f, tween(1750, easing = LinearEasing))
            // Land: reset the spin so the resting angle is 0 with the right face up.
            val again = m.heads + m.tails > 0 && heads == startHeads
            m.headsUp = heads
            startHeads = heads
            halfTurns = 0
            haptics.success()
            celebration.fire(accent.festive, Offset(0.5f, 0.42f))
            if (heads) m.heads++ else m.tails++
            m.streak = if (again) m.streak + 1 else 1
            val name = if (heads) "Heads" else "Tails"
            m.result = ResultInfo(name, "${odds(1, 2)} · streak of ${m.streak}")
            vm.record(tool, name, odds(1, 2))
            busy = false
            squash.snapTo(0.82f)
            squash.animateTo(1f, spring(0.3f, 500f))
        }
    }

    WhenAsked(vm, tool) { flip() }

    ToolScreen(
        tool = tool,
        onBack = onBack,
        celebration = celebration,
        stage = {
            BoxWithConstraints(Modifier.clickable(remember { MutableInteractionSource() }, null) { flip() }) {
                val coinSize = minOf(maxWidth * 0.62f, maxHeight * 0.48f)
                val p = progress.value
                val eased = 1f - (1f - p).pow(2.4f)
                val angle = halfTurns * 180f * eased
                val air = 4f * p * (1f - p) // 0 → 1 → 0
                val lift = maxHeight * 0.3f * air + 5.dp * hover * (1f - air)
                val norm = ((angle % 360f) + 360f) % 360f
                val backVisible = norm > 90f && norm < 270f
                val showHeads = if (backVisible) !startHeads else startHeads
                val rad = angle * PI.toFloat() / 180f

                // Shadow
                Canvas(
                    Modifier.align(Alignment.Center).offset(y = coinSize * 0.62f).size(coinSize, coinSize * 0.18f),
                ) {
                    val k = 1f - 0.55f * air
                    scale(1f, size.height / size.width, Offset(size.width / 2f, size.height / 2f)) {
                        drawCircle(
                            Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.4f * k), Color.Transparent), radius = size.width / 2f * k),
                            radius = size.width / 2f * k,
                        )
                    }
                }
                // Edge: a stack of discs offset along the coin's normal gives it real thickness.
                val thickness = coinSize.value * 0.08f
                for (i in 6 downTo 1) {
                    Canvas(
                        Modifier.align(Alignment.Center).offset(y = -lift).size(coinSize).graphicsLayer {
                            rotationX = angle
                            translationY = (thickness * i / 6f).dp.toPx() * sin(rad)
                            cameraDistance = 14f * density
                            scaleX = squash.value * (1f + 0.25f * air); scaleY = scaleX
                        },
                    ) {
                        drawCircle(if (i % 2 == 0) GoldEdge else GoldLo)
                    }
                }
                Canvas(
                    Modifier.align(Alignment.Center).offset(y = -lift).size(coinSize).graphicsLayer {
                        rotationX = angle
                        cameraDistance = 14f * density
                        scaleX = squash.value * (1f + 0.25f * air); scaleY = scaleX
                    },
                ) {
                    // Un-mirror the face when we are looking at the back of the layer.
                    val flipY = if (backVisible) -1f else 1f
                    translate(0f, if (backVisible) size.height else 0f) {
                        drawContext.transform.scale(1f, flipY, Offset.Zero)
                        drawCoinFace(showHeads, textMeasurer, shine = cos(rad))
                    }
                }
            }
        },
        controls = {
            ResultCard(m.result, accent, "Tap the coin or press Flip")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatPill("Heads", "${m.heads}", accent, Modifier.weight(1f))
                StatPill("Tails", "${m.tails}", accent, Modifier.weight(1f))
                StatPill("Streak", "${m.streak}", accent, Modifier.weight(1f))
            }
            ChanceButton("Flip", Icons.Rounded.Toll, accent, enabled = !busy) { flip() }
        },
    )
}

private fun DrawScope.drawCoinFace(heads: Boolean, tm: TextMeasurer, shine: Float) {
    val r = size.minDimension / 2f
    val c = center
    drawCircle(
        Brush.radialGradient(listOf(GoldHi, GoldMid, GoldLo), center = Offset(c.x - r * 0.35f, c.y - r * 0.4f), radius = r * 1.6f),
        radius = r,
    )
    // Reeded edge
    for (i in 0 until 90) {
        rotate(i * 4f) {
            drawLine(GoldEdge.copy(alpha = 0.55f), Offset(c.x, c.y - r), Offset(c.x, c.y - r * 0.93f), strokeWidth = r * 0.018f)
        }
    }
    drawCircle(GoldEdge.copy(alpha = 0.65f), radius = r * 0.88f, style = Stroke(r * 0.025f))
    drawCircle(GoldHi.copy(alpha = 0.6f), radius = r * 0.85f, style = Stroke(r * 0.012f))

    // Emblem
    val emblem = if (heads) Polygons.sunny else Polygons.cookie12
    val es = r * (if (heads) 1.0f else 0.95f)
    translate(c.x - es / 2f, c.y - es / 2f - r * 0.1f) {
        val path = emblem.pathIn(Size(es, es))
        drawPath(path, Brush.linearGradient(listOf(GoldLo, GoldMid), Offset.Zero, Offset(es, es)))
        drawPath(path, GoldHi.copy(alpha = 0.5f), style = Stroke(r * 0.02f))
    }
    if (heads) {
        // little crown of dots
        for (i in -2..2) drawCircle(GoldHi, r * 0.045f, Offset(c.x + i * r * 0.14f, c.y - r * 0.1f - r * (0.06f - abs(i) * 0.02f)))
    } else {
        drawCircle(GoldHi.copy(alpha = 0.8f), r * 0.16f, Offset(c.x, c.y - r * 0.1f), style = Stroke(r * 0.04f))
    }
    val label = if (heads) "HEADS" else "TAILS"
    val layout = tm.measure(label, TextStyle(fontSize = (r * 0.17f).toSp(), fontWeight = FontWeight.Black, letterSpacing = 3.sp, color = GoldEdge))
    drawText(layout, topLeft = Offset(c.x - layout.size.width / 2f, c.y + r * 0.45f))

    // Moving sheen
    val band = (shine * 0.8f) * r
    drawCircle(
        Brush.linearGradient(
            listOf(Color.Transparent, Color.White.copy(alpha = 0.32f), Color.Transparent),
            start = Offset(c.x - r + band, c.y - r), end = Offset(c.x + band, c.y + r),
        ),
        radius = r,
    )
}
