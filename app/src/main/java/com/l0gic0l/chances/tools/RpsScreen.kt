package com.l0gic0l.chances.tools

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.l0gic0l.chances.data.ChancesViewModel
import com.l0gic0l.chances.data.ResultInfo
import com.l0gic0l.chances.data.odds
import com.l0gic0l.chances.ui.components.ResultCard
import com.l0gic0l.chances.ui.components.pressedShape
import com.l0gic0l.chances.ui.expressive.rememberMorphingShape
import com.l0gic0l.chances.ui.motion.pressScale
import com.l0gic0l.chances.ui.components.StatPill
import com.l0gic0l.chances.ui.components.ToolScreen
import com.l0gic0l.chances.ui.components.rememberCelebration
import com.l0gic0l.chances.ui.components.rememberHaptics
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

private val Hands = listOf("\u270A", "\u270B", "\u270C\uFE0F")
private val HandNames = listOf("Rock", "Paper", "Scissors")

@Composable
fun RpsScreen(vm: ChancesViewModel, onBack: (() -> Unit)?) {
    val tool = Tool.Rps
    val accent = tool.accent
    val m = vm.rps
    val scope = rememberCoroutineScope()
    val celebration = rememberCelebration()
    val haptics = rememberHaptics()
    val pump = remember { Animatable(1f) }
    val pop = remember { Animatable(1f) }
    var busy by remember { mutableStateOf(false) }
    var outcome by remember { mutableIntStateOf(-2) } // 1 win, 0 draw, -1 loss

    fun play(pick: Int) {
        if (busy) return
        busy = true
        outcome = -2
        m.yourPick = -1; m.chancePick = -1
        scope.launch {
            pump.snapTo(0f)
            var beat = -1
            launch {
                while (pump.value < 1f) {
                    val b = (pump.value * 3).toInt()
                    if (b != beat) { beat = b; haptics.tick() }
                    kotlinx.coroutines.delay(16)
                }
            }
            pump.animateTo(1f, tween(1500, easing = LinearEasing))
            val other = Random.nextInt(3)
            m.yourPick = pick; m.chancePick = other
            haptics.heavy()
            pop.snapTo(0.4f)
            launch { pop.animateTo(1f, spring(0.4f, 400f)) }
            val res = when ((pick - other + 3) % 3) { 0 -> 0; 1 -> 1; else -> -1 }
            outcome = res
            when (res) {
                1 -> { m.you++; haptics.success(); celebration.fire(accent.festive, Offset(0.27f, 0.45f)) }
                0 -> { m.draws++; celebration.fire(listOf(accent.light, accent.main), Offset(0.5f, 0.45f), big = false) }
                else -> { m.chance++; haptics.reject() }
            }
            val headline = when (res) { 1 -> "You win!"; 0 -> "Draw"; else -> "Chance wins" }
            m.result = ResultInfo(headline, "${HandNames[pick]} vs ${HandNames[other]} · ${odds(1, 3)} to win any round")
            vm.record(tool, headline, "${HandNames[pick]} vs ${HandNames[other]}")
            busy = false
        }
    }

    ToolScreen(
        tool = tool,
        onBack = onBack,
        celebration = celebration,
        stage = {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val handSize = minOf(maxWidth * 0.36f, maxHeight * 0.44f)
                val p = pump.value
                val pumping = p < 1f
                val bob = if (pumping) -abs(sin(p * PI.toFloat() * 3f)) else 0f
                val chant = if (pumping) listOf("Rock…", "Paper…", "Scissors…")[(p * 3).toInt().coerceAtMost(2)]
                else if (m.yourPick >= 0) "Shoot!" else "Pick your move"
                Column(Modifier.fillMaxSize().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    AnimatedContent(chant, transitionSpec = { (fadeIn() + scaleIn(initialScale = 0.6f)) togetherWith fadeOut() }, label = "chant") {
                        Text(it, style = MaterialTheme.typography.headlineMedium, color = accent.onSurface())
                    }
                    Row(Modifier.fillMaxWidth().weight(1f), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                        Player(
                            "You", if (pumping || m.yourPick < 0) Hands[0] else Hands[m.yourPick], handSize, bob,
                            if (!pumping) pop.value else 1f, mirrored = false, winner = outcome == 1, loser = outcome == -1,
                        )
                        Text("vs", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Player(
                            "Chance", if (pumping || m.chancePick < 0) Hands[0] else Hands[m.chancePick], handSize, bob,
                            if (!pumping) pop.value else 1f, mirrored = true, winner = outcome == -1, loser = outcome == 1,
                        )
                    }
                }
            }
        },
        controls = {
            ResultCard(m.result, accent, "Throw rock, paper or scissors")
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HandNames.forEachIndexed { i, name ->
                    val interaction = remember { MutableInteractionSource() }
                    FilledTonalButton(
                        onClick = { play(i) },
                        enabled = !busy,
                        interactionSource = interaction,
                        modifier = Modifier.weight(1f).height(84.dp).pressScale(interaction),
                        shape = pressedShape(interaction),
                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = accent.container(), contentColor = accent.onContainer()),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(Hands[i], fontSize = 28.sp)
                            Text(name, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatPill("You", "${m.you}", accent, Modifier.weight(1f))
                StatPill("Draws", "${m.draws}", accent, Modifier.weight(1f))
                StatPill("Chance", "${m.chance}", accent, Modifier.weight(1f))
            }
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Player(name: String, hand: String, size: Dp, bob: Float, pop: Float, mirrored: Boolean, winner: Boolean, loser: Boolean) {
    val accent = Tool.Rps.accent
    val plate = rememberMorphingShape(if (winner) MaterialShapes.Sunny else MaterialShapes.Cookie12Sided)
    val scale by animateFloatAsState(if (winner) 1.12f else if (loser) 0.86f else 1f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "plate")
    val color by animateColorAsState(if (winner) accent.main.copy(alpha = 0.55f) else accent.light.copy(alpha = 0.16f), MaterialTheme.motionScheme.defaultEffectsSpec(), label = "plateColor")
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier
                .size(size)
                .graphicsLayer { scaleX = scale; scaleY = scale }
                .background(color, plate),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                hand,
                fontSize = (size.value * 0.55f).sp,
                modifier = Modifier.graphicsLayer {
                    translationY = bob * size.toPx() * 0.22f
                    rotationZ = bob * (if (mirrored) -18f else 18f)
                    scaleX = pop * (if (mirrored) -1f else 1f); scaleY = pop
                },
            )
        }
        Text(name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
    }
}
