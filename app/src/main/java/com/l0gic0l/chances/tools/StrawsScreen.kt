package com.l0gic0l.chances.tools

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.l0gic0l.chances.data.ChancesViewModel
import com.l0gic0l.chances.data.ResultInfo
import com.l0gic0l.chances.data.odds
import com.l0gic0l.chances.ui.components.ChanceButton
import com.l0gic0l.chances.ui.components.ResultCard
import com.l0gic0l.chances.ui.components.Stepper
import com.l0gic0l.chances.ui.components.ToolScreen
import com.l0gic0l.chances.ui.components.rememberCelebration
import com.l0gic0l.chances.ui.components.rememberHaptics
import com.l0gic0l.chances.ui.theme.Accent
import com.l0gic0l.chances.ui.theme.isDarkScheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

private val Cream = Color(0xFFFFF6E8)

@Composable
fun StrawsScreen(vm: ChancesViewModel, onBack: (() -> Unit)?) {
    val tool = Tool.Straws
    val m = vm.straws
    val scope = rememberCoroutineScope()
    val celebration = rememberCelebration()
    val haptics = rememberHaptics()
    var shuffling by remember { mutableStateOf(false) }
    val done = m.shortId in m.revealed

    fun newRound(count: Int = m.count) {
        if (shuffling) return
        shuffling = true
        m.result = null
        m.revealed.clear()
        scope.launch {
            delay(250) // let pulled straws slide back first
            if (m.slots.size != count) {
                m.slots.clear(); m.slots.addAll(0 until count)
            }
            m.shortId = Random.nextInt(count)
            repeat(7) {
                val perm = (0 until count).shuffled()
                for (i in 0 until count) m.slots[i] = perm[i]
                haptics.tick()
                delay(170)
            }
            delay(200)
            shuffling = false
        }
    }

    fun pull(id: Int) {
        if (shuffling || id in m.revealed || done) return
        m.revealed.add(id)
        val player = m.slots[id] + 1
        if (id == m.shortId) {
            haptics.success()
            celebration.fire(tool.accent.festive, Offset(0.5f, 0.35f))
            val pulledBefore = m.revealed.size
            m.result = ResultInfo("Straw $player is short!", "Found on pull $pulledBefore of ${m.count} · ${odds(1, m.count.toLong())} per straw")
            vm.record(tool, "Straw $player drew short", "${m.count} straws")
        } else {
            haptics.press()
            val left = m.count - m.revealed.size
            m.result = ResultInfo("Straw $player is safe", "$left left · next pull ${odds(1, left.toLong())}")
        }
    }

    fun revealAll() {
        if (shuffling || done) return
        scope.launch {
            val order = (0 until m.count).filter { it !in m.revealed }.sortedBy { m.slots[it] }
            for (id in order) {
                pull(id)
                if (id == m.shortId) break
                delay(260)
            }
        }
    }

    ToolScreen(
        tool = tool,
        onBack = onBack,
        celebration = celebration,
        stage = {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val n = m.slots.size
                val h = maxHeight
                val spacing = maxWidth / (n + 1)
                val strawW = minOf(30.dp, spacing * 0.55f)
                val coverTop = h * 0.62f
                for (id in 0 until n) key(id) {
                    val slot by animateFloatAsState(m.slots[id].toFloat(), spring(0.62f, 260f), label = "slot")
                    val pulled by animateFloatAsState(if (id in m.revealed) 1f else 0f, spring(0.5f, 170f), label = "pull")
                    val wobble = (slot - m.slots[id]).coerceIn(-1f, 1f)
                    val isShort = id == m.shortId
                    val length = if (isShort) h * 0.3f else h * 0.58f
                    val top = h * 0.42f - h * 0.4f * pulled
                    Straw(
                        accent = tool.accent,
                        short = isShort && pulled > 0.05f,
                        label = if (shuffling) null else "${m.slots[id] + 1}",
                        width = strawW,
                        height = length,
                        modifier = Modifier
                            .offset(x = spacing * (slot + 1) - strawW / 2, y = top)
                            .graphicsLayer {
                                rotationZ = wobble * 10f
                                translationY = -kotlin.math.abs(wobble) * 18.dp.toPx()
                            }
                            .clickable(remember { MutableInteractionSource() }, null) { pull(id) },
                    )
                }
                // The "fist" holding the straws
                val dark = isDarkScheme()
                Box(
                    Modifier
                        .offset(y = coverTop)
                        .fillMaxWidth()
                        .height(h - coverTop)
                        .padding(horizontal = 12.dp)
                        .clip(RoundedCornerShape(topStart = 40.dp, topEnd = 40.dp, bottomStart = 24.dp, bottomEnd = 24.dp))
                        .background(
                            Brush.verticalGradient(
                                if (dark) listOf(tool.accent.deep, lerp(tool.accent.deep, Color.Black, 0.5f))
                                else listOf(tool.accent.main, tool.accent.deep),
                            ),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        when {
                            shuffling -> "Shuffling…"
                            done -> "Shuffle for another round"
                            m.revealed.isEmpty() -> "Tap a straw to pull it"
                            else -> "Keep pulling…"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = tool.accent.light,
                    )
                }
            }
        },
        controls = {
            ResultCard(m.result, tool.accent, "Everyone pulls a straw — one of them is short")
            Stepper("Straws", m.count, 2..10, tool.accent, enabled = !shuffling) { c ->
                m.count = c
                newRound(c)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ChanceButton("Shuffle", Icons.Rounded.Shuffle, tool.accent, Modifier.weight(1f), enabled = !shuffling) { newRound() }
                OutlinedButton(
                    onClick = { revealAll() },
                    enabled = !shuffling && !done,
                    modifier = Modifier.weight(1f).height(64.dp),
                ) {
                    Icon(Icons.Rounded.Visibility, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Reveal all")
                }
            }
        },
    )
}

@Composable
private fun Straw(accent: Accent, short: Boolean, label: String?, width: Dp, height: Dp, modifier: Modifier) {
    val glow by animateFloatAsState(if (short) 1f else 0f, label = "glow")
    Box(modifier.size(width, height + 28.dp)) {
        if (label != null) {
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = accent.onSurface(),
                modifier = Modifier.align(Alignment.TopCenter),
            )
        }
        Canvas(Modifier.offset(y = 24.dp).size(width, height)) {
            val w = size.width
            val rr = RoundRect(0f, 0f, w, size.height, CornerRadius(w / 2f))
            if (glow > 0f) {
                drawRoundRect(
                    accent.light.copy(alpha = 0.6f * glow),
                    topLeft = Offset(-w * 0.35f, -w * 0.35f),
                    size = androidx.compose.ui.geometry.Size(w * 1.7f, size.height + w * 0.7f),
                    cornerRadius = CornerRadius(w),
                )
            }
            val path = Path().apply { addRoundRect(rr) }
            clipPath(path) {
                drawRect(Cream)
                val stripe = if (short) accent.deep else accent.main
                var y = -w * 2
                while (y < size.height + w) {
                    val p = Path().apply {
                        moveTo(0f, y); lineTo(w, y - w * 0.8f); lineTo(w, y - w * 0.8f + w * 0.45f); lineTo(0f, y + w * 0.45f); close()
                    }
                    drawPath(p, stripe)
                    y += w * 1.1f
                }
                drawRect(
                    Brush.horizontalGradient(listOf(Color.White.copy(alpha = 0.35f), Color.Transparent, Color.Black.copy(alpha = 0.18f))),
                )
            }
        }
    }
}
