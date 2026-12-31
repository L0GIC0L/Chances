package com.l0gic0l.chances.tools

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import com.l0gic0l.chances.data.ChancesViewModel
import com.l0gic0l.chances.data.MOST_BONUS
import com.l0gic0l.chances.data.MOST_DICE
import com.l0gic0l.chances.data.ResultInfo
import com.l0gic0l.chances.data.Roll
import com.l0gic0l.chances.ui.components.ChanceButton
import com.l0gic0l.chances.ui.components.Polygons
import com.l0gic0l.chances.ui.components.ResultCard
import com.l0gic0l.chances.ui.components.ShakeDetector
import com.l0gic0l.chances.ui.components.Stepper
import com.l0gic0l.chances.ui.components.ToolScreen
import com.l0gic0l.chances.ui.components.pathIn
import com.l0gic0l.chances.ui.components.rememberCelebration
import com.l0gic0l.chances.ui.components.rememberHaptics
import com.l0gic0l.chances.ui.expressive.ConnectedChoice
import com.l0gic0l.chances.ui.theme.Accent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

private val DieTypes = listOf(4, 6, 8, 10, 12, 20)

private fun dieShape(sides: Int): RoundedPolygon = when (sides) {
    4 -> Polygons.triangle
    6 -> Polygons.square
    8 -> Polygons.diamond
    10 -> Polygons.pentagonDown
    12 -> Polygons.pentagon
    else -> Polygons.hexagon
}

private class RollPlan(val morphs: List<List<Morph>>, val spin: List<Float>, val phase: List<Float>)

@Composable
fun DiceScreen(vm: ChancesViewModel, onBack: (() -> Unit)?) {
    val tool = Tool.Dice
    val accent = tool.accent
    val m = vm.dice
    val scope = rememberCoroutineScope()
    val celebration = rememberCelebration()
    val haptics = rememberHaptics()
    val tm = rememberTextMeasurer()
    val progress = remember { Animatable(1f) }
    var plan by remember { mutableStateOf<RollPlan?>(null) }
    var busy by remember { mutableStateOf(false) }

    fun roll() {
        if (busy) return
        busy = true
        val roll = m.roll
        val sides = roll.sides
        val n = sides.size
        val final = sides.map { Random.nextInt(1, it + 1) }
        plan = RollPlan(
            morphs = sides.map {
                val target = dieShape(it)
                val seq = listOf(target) + List(3) { Polygons.chaos.random() } + target
                seq.zipWithNext { a, b -> Morph(a, b) }
            },
            spin = List(n) { (if (Random.nextBoolean()) 1 else -1) * (540f + Random.nextFloat() * 360f) },
            phase = List(n) { Random.nextFloat() * 6f },
        )
        scope.launch {
            haptics.heavy()
            m.values.clear(); m.values.addAll(final)
            progress.snapTo(0f)
            var lastStep = -1
            launch {
                // rattling haptics while tumbling
                while (progress.value < 0.75f) {
                    val step = (progress.value * 14).toInt()
                    if (step != lastStep) { lastStep = step; haptics.tick() }
                    kotlinx.coroutines.delay(16)
                }
            }
            progress.animateTo(1f, tween(1500 + n * 90, easing = LinearEasing))
            val total = roll.total(final)
            val odds = withContext(Dispatchers.Default) { roll.oddsOf(total) }
            val sum = sumText(roll, final)
            val bare = n == 1 && roll.bonus == 0
            m.result = if (bare) ResultInfo("Rolled $total", "$roll · $odds") else ResultInfo("Total $total", "$sum · $odds")
            vm.record(tool, if (bare) "$total on a $roll" else "Total $total ($roll)", sum)
            haptics.success()
            celebration.fire(accent.festive, Offset(0.5f, 0.5f), big = bare || total >= roll.most * 0.8)
            busy = false
        }
    }

    ShakeDetector(enabled = !busy) { roll() }

    WhenAsked(vm, tool) { roll() }

    ToolScreen(
        tool = tool,
        onBack = onBack,
        celebration = celebration,
        stage = {
            BoxWithConstraints(Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, null) { roll() }) {
                val n = m.values.size
                // The arrangement that leaves the most room for each die: beside each other on a wide table, stacked on a tall one.
                val cols = (1..n).maxBy { min(maxWidth.value / it, maxHeight.value / ceil(n / it.toFloat())) }
                val rows = ceil(n / cols.toFloat()).toInt()
                val cell = min(maxWidth.value / cols, maxHeight.value / rows)
                val out = m.roll.dropped(m.values)
                val sides = m.roll.sides
                val dieSize = (cell * 0.64f).coerceAtMost(190f)
                val p = progress.value
                Canvas(Modifier.fillMaxSize()) {
                    val cellPx = min(size.width / cols, size.height / rows)
                    val gridW = cellPx * cols; val gridH = cellPx * rows
                    val ox = (size.width - gridW) / 2f; val oy = (size.height - gridH) / 2f
                    val dpx = dieSize.dp.toPx()
                    for (i in 0 until n) {
                        val r = i / cols; val c = i % cols
                        val inRow = if (r == rows - 1) n - r * cols else cols
                        val rowOffset = (cols - inRow) * cellPx / 2f
                        val cx = ox + rowOffset + c * cellPx + cellPx / 2f
                        val cy = oy + r * cellPx + cellPx / 2f
                        drawDie(i, n, p, plan, cx, cy, dpx, m.values[i], sides[i], i in out, accent, tm)
                    }
                }
            }
        },
        controls = {
            ResultCard(m.result, accent, "Tap the table, press Roll, or shake your phone")
            ConnectedChoice(
                DieTypes.map { "d$it" }, if (m.roll.simple) DieTypes.indexOf(m.roll.dice[0].sides) else -1, perRow = DieTypes.size,
                checkedColor = accent.fill(), checkedContentColor = accent.onFill(),
            ) { i ->
                if (!busy) m.take(Roll(m.roll.sides.size, DieTypes[i]).copy(bonus = m.roll.bonus))
            }
            if (m.roll.simple) Stepper("Dice", m.roll.dice[0].count, 1..MOST_DICE, accent, enabled = !busy) { m.take(Roll(it, m.roll.dice[0].sides).copy(bonus = m.roll.bonus)) }
            Stepper("Bonus", m.roll.bonus, -MOST_BONUS..MOST_BONUS, accent, enabled = !busy) { m.take(m.roll.copy(bonus = it)) }
            ChanceButton("Roll", Icons.Rounded.Casino, accent, enabled = !busy) { roll() }
            Rolls(vm, accent, enabled = !busy) { roll() }
        },
    )
}

/** "6 + 5 + 3 + 2, without 1": what counted, the bonus, and what did not. */
internal fun sumText(roll: Roll, values: List<Int>): String {
    val out = roll.dropped(values)
    val sum = values.filterIndexed { i, _ -> i !in out }.joinToString(" + ") + if (roll.bonus > 0) " + ${roll.bonus}" else if (roll.bonus < 0) " \u2212 ${-roll.bonus}" else ""
    return if (out.isEmpty()) sum else "$sum, without ${out.sorted().joinToString(" and ") { "${values[it]}" }}"
}

private fun smooth(x: Float) = x * x * (3 - 2 * x)

private fun DrawScope.drawDie(
    i: Int, n: Int, p: Float, plan: RollPlan?, cx: Float, cy: Float, dpx: Float,
    value: Int, sides: Int, out: Boolean, accent: Accent, tm: TextMeasurer,
) {
    // Each die settles a little after the previous one.
    val settle = (0.72f + 0.28f * (if (n == 1) 1f else i / (n - 1f))).coerceAtMost(1f)
    val q = (p / settle).coerceIn(0f, 1f)
    val rolling = plan != null && p < 1f && q < 1f
    val inv = 1f - q
    val phase = plan?.phase?.getOrNull(i) ?: 0f
    val jx = if (rolling) sin(q * PI.toFloat() * 5f + phase) * dpx * 0.35f * inv else 0f
    val jy = if (rolling) -abs(sin(q * PI.toFloat() * 3.5f + phase)) * dpx * 0.5f * inv.pow(1.4f) else 0f
    val rot = if (rolling) (plan!!.spin[i] * inv * inv) else 0f
    // pop when it lands
    val post = if (plan != null && p < 1f) ((p - settle) / 0.12f).coerceIn(0f, 1f) else 1f
    val pop = if (post in 0.001f..0.999f) 1f + 0.18f * sin(post * PI.toFloat()) * (1f - post) else 1f
    val scale = (if (rolling) 1f + 0.12f * sin(q * PI.toFloat()) else 1f) * pop

    val shownValue = if (rolling) ((i * 7 + (q * 16).toInt() * 13 + phase.toInt()) % sides) + 1 else value
    val s = dpx * scale

    // A die that does not count steps back once it lies there.
    val there = if (out && !rolling) 1f - 0.65f * post else 1f
    if (there < 1f) drawContext.canvas.saveLayer(Rect(cx - dpx, cy - dpx, cx + dpx, cy + dpx), Paint().apply { alpha = there })

    // shadow
    val lift = -jy / dpx
    drawOval(
        Color.Black.copy(alpha = 0.22f * (1f - lift * 0.6f)),
        topLeft = Offset(cx - s * 0.42f, cy + s * 0.5f),
        size = Size(s * 0.84f, s * 0.14f),
    )

    translate(cx + jx - s / 2f, cy + jy - s / 2f) {
        rotate(rot, Offset(s / 2f, s / 2f)) {
            val path = if (rolling) {
                val seq = plan!!.morphs[i]
                val t = (q / 0.92f).coerceAtMost(1f) * seq.size
                val idx = t.toInt().coerceAtMost(seq.size - 1)
                seq[idx].pathIn(smooth((t - idx).coerceIn(0f, 1f)), Size(s, s))
            } else dieShape(sides).pathIn(Size(s, s))
            drawPath(path, Brush.linearGradient(listOf(Color.White, lerp(accent.light, Color.White, 0.3f)), Offset.Zero, Offset(s, s)))
            drawPath(path, Brush.linearGradient(listOf(Color.Transparent, accent.main.copy(alpha = 0.28f)), Offset(0f, s * 0.4f), Offset(s, s)))
            drawPath(path, accent.main.copy(alpha = 0.55f), style = Stroke(s * 0.025f))

            if (sides == 6 && !rolling) drawPips(value, s, accent.deep)
            else {
                val layout = tm.measure(
                    "$shownValue",
                    TextStyle(fontSize = (s * if (shownValue >= 100) 0.25f else if (shownValue >= 10) 0.32f else 0.4f).toSp(), fontWeight = FontWeight.Black, color = accent.deep),
                )
                val yOff = when (sides) { 4 -> s * 0.1f; 10 -> -s * 0.06f; 12 -> s * 0.04f; else -> 0f }
                drawText(layout, topLeft = Offset((s - layout.size.width) / 2f, (s - layout.size.height) / 2f + yOff))
            }
        }
    }
    if (there < 1f) drawContext.canvas.restore()
}

private fun DrawScope.drawPips(v: Int, s: Float, color: Color) {
    val a = 0.27f; val b = 0.5f; val c = 0.73f
    val spots = when (v) {
        1 -> listOf(b to b)
        2 -> listOf(a to a, c to c)
        3 -> listOf(a to a, b to b, c to c)
        4 -> listOf(a to a, c to a, a to c, c to c)
        5 -> listOf(a to a, c to a, b to b, a to c, c to c)
        else -> listOf(a to a, c to a, a to b, c to b, a to c, c to c)
    }
    val r = s * 0.075f
    for ((x, y) in spots) {
        drawCircle(color, r, Offset(s * x, s * y))
        drawCircle(Color.White.copy(alpha = 0.35f), r * 0.35f, Offset(s * x - r * 0.3f, s * y - r * 0.3f))
    }
}

