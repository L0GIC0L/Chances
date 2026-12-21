package com.l0gic0l.chances.tools

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.l0gic0l.chances.data.ChancesViewModel
import com.l0gic0l.chances.data.ResultInfo
import com.l0gic0l.chances.data.odds
import com.l0gic0l.chances.ui.components.ChanceButton
import com.l0gic0l.chances.ui.components.ResultCard
import com.l0gic0l.chances.ui.components.ToolScreen
import com.l0gic0l.chances.ui.components.rememberCelebration
import com.l0gic0l.chances.ui.components.rememberHaptics
import com.l0gic0l.chances.ui.theme.isDarkScheme
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.launch
import kotlin.math.floor
import kotlin.random.Random

private const val MaxDigits = 9

@Composable
fun NumberScreen(vm: ChancesViewModel, onBack: (() -> Unit)?) {
    val tool = Tool.Number
    val m = vm.number
    val scope = rememberCoroutineScope()
    val celebration = rememberCelebration()
    val haptics = rememberHaptics()
    val reels = remember { List(MaxDigits) { Animatable(0f) } }
    var busy by remember { mutableStateOf(false) }

    val lo = m.min.toLongOrNull()
    val hi = m.max.toLongOrNull()
    val valid = lo != null && hi != null && lo >= 0 && hi >= lo && hi < 1_000_000_000L
    val digits = if (valid) maxOf(hi.toString().length, 1) else maxOf(m.value.toString().length, 1)

    // Show the stored value on first composition.
    LaunchedEffect(digits) {
        if (!busy) {
            val s = m.value.toString().padStart(digits, '0').takeLast(digits)
            s.forEachIndexed { i, ch -> reels[i].snapTo((ch - '0').toFloat()) }
        }
    }

    fun go() {
        if (busy || !valid) return
        val range = hi!! - lo!! + 1
        val pool = if (m.noRepeats) range - m.used.count { it in lo..hi } else range
        if (pool <= 0) { m.used.clear(); m.result = ResultInfo("All drawn", "Starting over with a fresh pool"); return }
        busy = true
        var v: Long
        do { v = lo + (Random.nextDouble() * range).toLong().coerceAtMost(range - 1) } while (m.noRepeats && v in m.used)
        val s = v.toString().padStart(digits, '0')
        scope.launch {
            haptics.heavy()
            (0 until digits).map { i ->
                async {
                    val reel = reels[i]
                    val start = floor(reel.value)
                    val target = start + 10f * (2 + i) + ((s[i] - '0') - start.mod(10f) + 10f) % 10f
                    reel.animateTo(target, tween(1100 + i * 380, easing = CubicBezierEasing(0.25f, 0.9f, 0.3f, 1.06f)))
                    haptics.tick()
                }
            }.awaitAll()
            m.value = v
            if (m.noRepeats) m.used.add(v)
            m.result = ResultInfo("%,d".format(v), "Between %,d and %,d · %s".format(lo, hi, odds(1, pool)))
            vm.record(tool, "%,d".format(v), "Range %,d–%,d".format(lo, hi))
            haptics.success()
            celebration.fire(tool.accent.festive, Offset(0.5f, 0.5f))
            busy = false
        }
    }

    ToolScreen(
        tool = tool,
        onBack = onBack,
        celebration = celebration,
        stage = {
            BoxWithConstraints(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                val reelW = minOf(maxWidth / (digits + 0.6f), 92.dp)
                val reelH = reelW * 1.5f
                val leading = m.value.toString().length
                Row(horizontalArrangement = Arrangement.spacedBy(reelW * 0.08f)) {
                    for (i in 0 until digits) {
                        // Leading zeros fade back once the reels stop.
                        val dim = !busy && i < digits - leading
                        Reel(reels[i].value, reelW * 0.92f, reelH, tool.accent.deep, tool.accent.light, dim)
                    }
                }
            }
        },
        controls = {
            ResultCard(m.result, tool.accent, "Set a range and draw")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    m.min, { m.min = it.filter(Char::isDigit).take(MaxDigits) },
                    label = { Text("From") }, singleLine = true, modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = !valid,
                )
                OutlinedTextField(
                    m.max, { m.max = it.filter(Char::isDigit).take(MaxDigits) },
                    label = { Text("To") }, singleLine = true, modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = !valid,
                )
            }
            ListItem(
                headlineContent = { Text("No repeats") },
                supportingContent = { Text(if (m.noRepeats) "${m.used.size} drawn so far — like a raffle" else "Every number can come up again") },
                trailingContent = {
                    Switch(
                        m.noRepeats, { m.noRepeats = it; m.used.clear() },
                        colors = SwitchDefaults.colors(checkedTrackColor = tool.accent.fill(), checkedThumbColor = tool.accent.onFill()),
                    )
                },
                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                modifier = Modifier.clip(RoundedCornerShape(24.dp)),
            )
            ChanceButton("Draw a number", Icons.Rounded.Numbers, tool.accent, enabled = !busy && valid) { go() }
        },
    )
}

@Composable
private fun Reel(position: Float, w: Dp, h: Dp, deep: Color, light: Color, dim: Boolean) {
    val dark = isDarkScheme()
    val bg = if (dark) lerp(deep, Color.Black, 0.35f) else Color.White
    val fg = if (dark) light else deep
    Box(
        Modifier
            .width(w).height(h)
            .clip(RoundedCornerShape(w * 0.28f))
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawRect(bg)
                drawContent()
                // fade the digits out at the top and bottom edges
                drawRect(
                    Brush.verticalGradient(0f to Color.Transparent, 0.28f to Color.Black, 0.72f to Color.Black, 1f to Color.Transparent),
                    blendMode = BlendMode.DstIn,
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        val base = floor(position)
        val frac = position - base
        val style = TextStyle(
            fontSize = (w.value * 0.78f).sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            fontFeatureSettings = "tnum",
            color = fg,
        )
        for (k in -1..2) {
            val digit = (((base.toInt() + k) % 10) + 10) % 10
            Text(
                "$digit",
                style = style,
                modifier = Modifier.graphicsLayer {
                    translationY = (k - frac) * h.toPx() * 0.72f
                    alpha = if (dim) 0.22f else 1f
                },
            )
        }
    }
}

