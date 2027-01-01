package com.l0gic0l.chances.tools

import android.os.Build
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.l0gic0l.chances.data.ChancesViewModel
import com.l0gic0l.chances.data.ResultInfo
import com.l0gic0l.chances.data.odds
import com.l0gic0l.chances.ui.components.ChanceButton
import com.l0gic0l.chances.ui.components.Polygons
import com.l0gic0l.chances.ui.components.ResultCard
import com.l0gic0l.chances.ui.components.ShakeDetector
import com.l0gic0l.chances.ui.components.ToolScreen
import com.l0gic0l.chances.ui.components.pathIn
import com.l0gic0l.chances.ui.components.rememberCelebration
import com.l0gic0l.chances.ui.components.rememberHaptics
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

/** Original answers, grouped: 0 = yes, 1 = unclear, 2 = no. */
private val Answers = listOf(
    "Absolutely" to 0, "All signs say yes" to 0, "The odds favor you" to 0,
    "Count on it" to 0, "Yes — go for it" to 0, "Looking bright" to 0,
    "Ask once more, later" to 1, "The mist is thick" to 1, "Too close to call" to 1,
    "Focus, then ask again" to 1, "Hard to say right now" to 1, "Perhaps" to 1,
    "Not a chance" to 2, "The stars say no" to 2, "Unlikely" to 2,
    "Don't bet on it" to 2, "Doubtful at best" to 2, "The cards lean no" to 2,
)
private val Moods = listOf("Yes", "Unclear", "No")

@Composable
fun OracleScreen(vm: ChancesViewModel, onBack: (() -> Unit)?) {
    val tool = Tool.Oracle
    val accent = tool.accent
    val m = vm.oracle
    val scope = rememberCoroutineScope()
    val celebration = rememberCelebration()
    val haptics = rememberHaptics()
    val shake = remember { Animatable(1f) }
    val reveal = remember { Animatable(1f) }
    val swirl = remember { Animatable(0f) }
    var busy by remember { mutableStateOf(false) }

    fun ask() {
        if (busy) return
        busy = true
        scope.launch {
            haptics.heavy()
            launch { reveal.animateTo(0f, tween(250)) }
            launch { swirl.snapTo(0f); swirl.animateTo(1f, tween(1500, easing = LinearEasing)) }
            shake.snapTo(0f)
            shake.animateTo(1f, tween(950, easing = LinearEasing))
            delay(250)
            val own = vm.oracles.find { it.name == m.own }?.options
            val (text, mood) = own?.let { it.random() to null } ?: Answers.random()
            m.answer = text
            haptics.success()
            reveal.animateTo(1f, spring(0.55f, 120f))
            val q = m.question.trim()
            m.result = ResultInfo(text, (if (q.isNotEmpty()) "“$q” · " else "") + if (own != null && mood == null) odds(own.count { it == text }.toLong(), own.size.toLong())
                else "${Moods[mood ?: 1]} · ${odds(6, 18)} for this kind of answer")
            vm.record(tool, text, q.ifEmpty { "A silent question" })
            celebration.fire(accent.festive, Offset(0.5f, 0.5f), big = mood == 0)
            busy = false
        }
    }

    ShakeDetector(enabled = !busy) { ask() }

    ToolScreen(
        tool = tool,
        onBack = onBack,
        celebration = celebration,
        stage = {
            BoxWithConstraints(Modifier.fillMaxSize().clickable(remember { MutableInteractionSource() }, null) { ask() }, contentAlignment = Alignment.Center) {
                val d = minOf(maxWidth, maxHeight) * 0.78f
                val s = shake.value
                val amp = 1f - s
                Box(
                    Modifier.size(d).graphicsLayer {
                        translationX = sin(s * PI.toFloat() * 9f) * 26.dp.toPx() * amp
                        translationY = sin(s * PI.toFloat() * 6f) * 10.dp.toPx() * amp
                        rotationZ = sin(s * PI.toFloat() * 7f) * 9f * amp
                    },
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        val r = size.minDimension / 2f
                        drawOval(
                            Color.Black.copy(alpha = 0.3f),
                            topLeft = Offset(center.x - r * 0.7f, center.y + r * 0.92f),
                            size = Size(r * 1.4f, r * 0.14f),
                        )
                        drawCircle(
                            Brush.radialGradient(
                                listOf(accent.deep, lerp(accent.deep, Color.Black, 0.7f), lerp(accent.deep, Color.Black, 0.92f)),
                                center = Offset(center.x - r * 0.3f, center.y - r * 0.35f), radius = r * 1.5f,
                            ),
                        )
                        drawCircle(accent.light.copy(alpha = 0.25f), r * 0.985f, style = Stroke(r * 0.02f))
                        // specular highlight
                        drawOval(
                            Brush.radialGradient(
                                listOf(Color.White.copy(alpha = 0.55f), Color.Transparent),
                                center = Offset(center.x - r * 0.38f, center.y - r * 0.52f), radius = r * 0.36f,
                            ),
                            topLeft = Offset(center.x - r * 0.72f, center.y - r * 0.78f),
                            size = Size(r * 0.68f, r * 0.5f),
                        )
                        // window
                        val wr = r * 0.44f
                        drawCircle(lerp(accent.deep, Color.Black, 0.95f), wr * 1.08f)
                        drawCircle(Brush.radialGradient(listOf(lerp(accent.deep, Color.Black, 0.45f), lerp(accent.deep, Color.Black, 0.85f)), center, wr), wr)
                        // swirling bubbles while the liquid churns
                        val sw = swirl.value
                        if (sw in 0.01f..0.99f) {
                            for (k in 0 until 14) {
                                val a = k * 0.9f + sw * 9f
                                val rr = wr * (0.2f + 0.6f * ((k * 37 % 10) / 10f))
                                val p = Offset(center.x + kotlin.math.cos(a) * rr, center.y + sin(a) * rr - sw * wr * 0.3f)
                                drawCircle(accent.light.copy(alpha = 0.35f * sin(sw * PI.toFloat())), wr * (0.03f + 0.03f * (k % 3)), p)
                            }
                        }
                    }
                    // The answer triangle surfaces from the liquid
                    val rv = reveal.value
                    val tri = d * 0.4f
                    Box(
                        Modifier
                            .size(tri)
                            .graphicsLayer {
                                alpha = rv.coerceIn(0f, 1f)
                                scaleX = 0.55f + 0.45f * rv; scaleY = scaleX
                                rotationZ = (1f - rv) * 70f
                            }
                            .let { if (Build.VERSION.SDK_INT >= 31) it.blur(((1f - rv) * 14f).coerceAtLeast(0f).dp) else it },
                        contentAlignment = Alignment.Center,
                    ) {
                        Canvas(Modifier.fillMaxSize()) {
                            val path = Polygons.triangle.pathIn(size)
                            drawPath(path, Brush.verticalGradient(listOf(accent.main, accent.deep)))
                            drawPath(path, accent.light.copy(alpha = 0.6f), style = Stroke(size.width * 0.015f))
                        }
                        Text(
                            (m.answer ?: "Ask me").uppercase(),
                            style = TextStyle(
                                color = Color.White, fontWeight = FontWeight.Bold,
                                fontSize = (tri.value * 0.075f).sp, lineHeight = (tri.value * 0.085f).sp,
                                letterSpacing = 1.sp, textAlign = TextAlign.Center,
                            ),
                            modifier = Modifier.padding(start = tri * 0.24f, end = tri * 0.24f, top = tri * 0.16f),
                        )
                    }
                }
            }
        },
        controls = {
            ResultCard(m.result, accent, if (m.own == null) "Think of a yes-or-no question, then ask" else "Think of a question for ${m.own}, then ask")
            OutlinedTextField(
                m.question, { m.question = it.take(80) },
                label = { Text("Your question (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { ask() }),
            )
            ChanceButton("Ask the oracle", Icons.Rounded.AutoAwesome, accent, enabled = !busy) { ask() }
            Oracles(vm, accent, enabled = !busy)
        },
    )
}

