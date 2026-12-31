package com.l0gic0l.chances.tools

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker1D
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.l0gic0l.chances.data.ChancesViewModel
import com.l0gic0l.chances.data.MOST_OPTIONS
import com.l0gic0l.chances.data.ResultInfo
import com.l0gic0l.chances.data.odds
import com.l0gic0l.chances.ui.components.ChanceButton
import com.l0gic0l.chances.ui.components.Polygons
import com.l0gic0l.chances.ui.components.ResultCard
import com.l0gic0l.chances.ui.components.ToolScreen
import com.l0gic0l.chances.ui.components.pathIn
import com.l0gic0l.chances.ui.components.rememberCelebration
import com.l0gic0l.chances.ui.components.rememberHaptics
import com.l0gic0l.chances.ui.theme.Jewels
import com.l0gic0l.chances.ui.theme.LocalJewels
import com.l0gic0l.chances.ui.theme.isDarkScheme
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

/** Where each segment begins on the wheel, in degrees, and 360 at the end. */
internal fun bounds(weights: List<Int>): List<Float> {
    val all = weights.sum().toFloat()
    return weights.runningFold(0) { sum, w -> sum + w }.map { it * 360f / all }
}

/** Index of the segment under the top pointer for a given wheel rotation (degrees, clockwise). */
internal fun segmentAt(rotation: Float, bounds: List<Float>): Int {
    val a = ((-rotation % 360f) + 360f) % 360f
    return bounds.indexOfLast { it <= a }.coerceIn(0, bounds.size - 2)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WheelScreen(vm: ChancesViewModel, onBack: (() -> Unit)?) {
    val tool = Tool.Wheel
    val accent = tool.accent
    val jewels = LocalJewels.current
    val m = vm.wheel
    val scope = rememberCoroutineScope()
    val celebration = rememberCelebration()
    val haptics = rememberHaptics()
    val tm = rememberTextMeasurer()
    val rotation = remember { Animatable(m.rotation) }
    val kick = remember { Animatable(0f) }
    val winnerGlow = remember { Animatable(0f) }
    var spinning by remember { mutableStateOf(false) }
    var input by rememberSaveable { mutableStateOf("") }
    val n = m.entries.size
    val edges = bounds(m.entries.map(m::weight))

    // Ticks: each time a segment boundary passes the pointer.
    LaunchedEffect(edges) {
        var last = segmentAt(rotation.value, edges)
        snapshotFlow { rotation.value }.collect { r ->
            val seg = segmentAt(r, edges)
            if (seg != last) {
                last = seg
                if (spinning) {
                    haptics.tick()
                    launch { kick.snapTo(1f); kick.animateTo(0f, spring(0.35f, 900f)) }
                }
            }
        }
    }

    suspend fun finish() {
        m.rotation = rotation.value
        val w = segmentAt(rotation.value, bounds(m.entries.map(m::weight)))
        m.winner = w
        val name = m.entries[w]
        // Counted here, as somebody may have gone out since the wheel began to turn.
        val all = m.entries.size
        val same = m.entries.filter { it == name }.sumOf { m.weight(it) }.toLong()
        m.result = ResultInfo(name, odds(same, m.entries.sumOf { m.weight(it) }.toLong()) + if (m.knockout) " · out next" else "")
        vm.record(tool, name, "$all options")
        haptics.success()
        celebration.fire(jewels.segment(w).festive, Offset(0.5f, 0.5f))
        winnerGlow.snapTo(0f)
        spinning = false
        winnerGlow.animateTo(1f, tween(500))
    }

    fun spin(extra: Float = 0f) {
        if (spinning || n < 2) return
        spinning = true
        m.nextRound()
        scope.launch {
            haptics.heavy()
            val target = rotation.value + 360f * Random.nextInt(5, 9) + Random.nextFloat() * 360f + extra
            rotation.animateTo(target, tween(5200, easing = CubicBezierEasing(0.12f, 0.75f, 0.15f, 1f)))
            finish()
        }
    }

    WhenAsked(vm, tool) { spin() }

    ToolScreen(
        tool = tool,
        onBack = onBack,
        celebration = celebration,
        stage = {
            val dark = isDarkScheme()
            val rimColor = if (dark) Color(0xFF1A1B21) else Color(0xFF2B2A33)
            Canvas(
                Modifier
                    .fillMaxSize()
                    .padding(16.dp)
                    .pointerInput(jewels) {
                        // Drag the wheel around, fling to spin.
                        val tracker = VelocityTracker1D(isDataDifferential = false)
                        var unwrapped = 0f
                        var lastAngle = 0f
                        fun angleOf(o: Offset) = (atan2(o.y - size.height / 2f, o.x - size.width / 2f) * 180f / PI.toFloat())
                        detectDragGestures(
                            onDragStart = { o ->
                                if (spinning) return@detectDragGestures
                                tracker.resetTracking()
                                lastAngle = angleOf(o); unwrapped = rotation.value
                                m.nextRound()
                            },
                            onDragEnd = {
                                if (spinning) return@detectDragGestures
                                val v = tracker.calculateVelocity()
                                if (abs(v) > 300f) {
                                    spinning = true
                                    scope.launch {
                                        haptics.heavy()
                                        val dir = if (v > 0) 1f else -1f
                                        val speed = abs(v).coerceIn(900f, 2600f)
                                        val distance = dir * (speed * 2.2f + Random.nextFloat() * 360f)
                                        val dur = (2800 + speed * 1.1f).toInt()
                                        rotation.animateTo(rotation.value + distance, tween(dur, easing = CubicBezierEasing(0.05f, 0.7f, 0.15f, 1f)))
                                        finish()
                                    }
                                } else m.rotation = rotation.value
                            },
                        ) { change, _ ->
                            if (spinning) return@detectDragGestures
                            val a = angleOf(change.position)
                            var d = a - lastAngle
                            if (d > 180f) d -= 360f
                            if (d < -180f) d += 360f
                            lastAngle = a
                            unwrapped += d
                            tracker.addDataPoint(change.uptimeMillis, unwrapped)
                            scope.launch { rotation.snapTo(unwrapped) }
                        }
                    },
            ) {
                drawWheel(m.entries, edges, rotation.value, m.winner, winnerGlow.value, kick.value, rimColor, jewels, tm, spinning)
            }
        },
        controls = {
            ResultCard(m.result, accent, "Fling the wheel or press Spin")
            ChanceButton("Spin", Icons.Rounded.Refresh, accent, enabled = !spinning && n >= 2) { spin() }
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it.take(24) },
                    label = { Text("Add an option") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        if (input.isNotBlank() && n < MOST_OPTIONS && !spinning) { m.entries.add(input.trim()); input = "" }
                    }),
                )
                FilledTonalIconButton(
                    onClick = { if (input.isNotBlank() && n < MOST_OPTIONS && !spinning) { m.entries.add(input.trim()); input = "" } },
                    modifier = Modifier.size(56.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = accent.container(), contentColor = accent.onContainer()),
                ) { Icon(Icons.Rounded.Add, "Add") }
            }
            Text("Touch an option to make its slice bigger", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                m.entries.forEachIndexed { i, e ->
                    InputChip(
                        selected = m.winner == i,
                        onClick = { if (!spinning) m.grow(e) },
                        label = { Text(if (m.weight(e) > 1) "$e ×${m.weight(e)}" else e, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        leadingIcon = {
                            Canvas(Modifier.size(12.dp)) { drawCircle(jewels.segment(i).main) }
                        },
                        trailingIcon = if (n > 2) {
                            {
                                Icon(
                                    Icons.Rounded.Close, "Remove $e",
                                    Modifier.size(20.dp).clip(CircleShape).clickable {
                                        if (!spinning) m.remove(i)
                                    },
                                )
                            }
                        } else null,
                    )
                }
            }
            KnockoutRow(m, accent, enabled = !spinning)
            Lists(vm, m, accent, enabled = !spinning) { m.result = null }
        },
    )
}

private fun DrawScope.drawWheel(
    entries: List<String>, bounds: List<Float>, rotation: Float, winner: Int?, glow: Float, kick: Float,
    rim: Color, jewels: Jewels, tm: TextMeasurer, spinning: Boolean,
) {
    val n = entries.size
    val r = size.minDimension / 2f * 0.9f
    val c = center
    fun sweep(i: Int) = bounds[i + 1] - bounds[i]
    // As many as there would be if all were as slim as the slimmest, which its name has to fit.
    val slim = 360f / (0 until n).minOf(::sweep)

    // Drop shadow
    drawCircle(Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.35f), Color.Transparent), c + Offset(0f, r * 0.06f), r * 1.12f), r * 1.12f, c + Offset(0f, r * 0.06f))
    // Rim
    drawCircle(rim, r * 1.07f, c)

    rotate(rotation, c) {
        for (i in 0 until n) {
            val acc = jewels.segment(i)
            val start = -90f + bounds[i]
            val dim = winner != null && winner != i
            val base = if (dim) lerp(acc.main, Color.Black, 0.45f * glow) else acc.main
            drawArc(
                Brush.radialGradient(listOf(lerp(base, Color.White, 0.18f), base, lerp(base, Color.Black, 0.18f)), c, r),
                start, sweep(i), true, Offset(c.x - r, c.y - r), Size(r * 2, r * 2),
            )
            // separator
            val a = start * PI.toFloat() / 180f
            drawLine(Color.White.copy(alpha = 0.55f), c, Offset(c.x + cos(a) * r, c.y + sin(a) * r), strokeWidth = r * 0.012f)
        }
        // Labels, written along the radius
        for (i in 0 until n) {
            val mid = -90f + (bounds[i] + bounds[i + 1]) / 2f
            rotate(mid, c) {
                val maxW = (r * 0.62f).toInt()
                val fs = (r * (if (slim > 32f) 0.045f else if (slim > 18.5f) 0.06f else if (slim > 10.5f) 0.075f else 0.09f)).toSp()
                val layout = tm.measure(
                    entries[i],
                    TextStyle(fontSize = fs, fontWeight = FontWeight.Bold, color = Color.White),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    constraints = Constraints(maxWidth = maxW),
                )
                drawText(layout, topLeft = Offset(c.x + r * 0.9f - layout.size.width, c.y - layout.size.height / 2f))
            }
        }
        // Hub
        val hs = r * 0.34f
        translate(c.x - hs / 2f, c.y - hs / 2f) {
            val hub = Polygons.sunny.pathIn(Size(hs, hs))
            drawPath(hub, Brush.linearGradient(listOf(jewels.trim.light, lerp(jewels.trim.main, jewels.trim.deep, 0.4f)), Offset.Zero, Offset(hs, hs)))
        }
    }
    drawCircle(rim, r * 0.07f, c)
    // Rim bulbs, chasing while it spins
    val bulbs = 24
    for (k in 0 until bulbs) {
        val a = (k * 360f / bulbs) * PI.toFloat() / 180f
        val p = Offset(c.x + cos(a) * r * 1.035f, c.y + sin(a) * r * 1.035f)
        val lit = if (spinning) ((k + (rotation / 15f).toInt()) % 3 == 0) else (k % 2 == 0)
        drawCircle(if (lit) Color(0xFFFFE7A8) else Color(0xFF6E6450), r * 0.018f, p)
        if (lit) drawCircle(Color(0xFFFFE7A8).copy(alpha = 0.25f), r * 0.04f, p)
    }
    // Winner ring
    if (winner != null && glow > 0f) {
        rotate(rotation, c) {
            drawArc(
                Color.White.copy(alpha = 0.9f * glow), -90f + bounds[winner], sweep(winner), true,
                Offset(c.x - r, c.y - r), Size(r * 2, r * 2), style = Stroke(r * 0.03f),
            )
        }
    }
    // Pointer, kicked back by each passing peg
    rotate(-kick * 24f, Offset(c.x, c.y - r * 1.1f)) {
        val tip = Offset(c.x, c.y - r * 0.86f)
        val path = Path().apply {
            moveTo(tip.x, tip.y)
            cubicTo(c.x + r * 0.05f, c.y - r * 0.95f, c.x + r * 0.11f, c.y - r * 1.04f, c.x + r * 0.1f, c.y - r * 1.12f)
            cubicTo(c.x + r * 0.08f, c.y - r * 1.22f, c.x - r * 0.08f, c.y - r * 1.22f, c.x - r * 0.1f, c.y - r * 1.12f)
            cubicTo(c.x - r * 0.11f, c.y - r * 1.04f, c.x - r * 0.05f, c.y - r * 0.95f, tip.x, tip.y)
            close()
        }
        drawPath(path, Color.Black.copy(alpha = 0.3f))
        drawPath(path, Brush.verticalGradient(listOf(jewels.trim.light, jewels.trim.main, jewels.trim.deep), c.y - r * 1.2f, tip.y))
        drawCircle(rim, r * 0.03f, Offset(c.x, c.y - r * 1.11f))
    }
}

