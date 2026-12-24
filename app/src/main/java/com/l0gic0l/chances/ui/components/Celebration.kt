package com.l0gic0l.chances.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.graphics.shapes.Morph
import com.l0gic0l.chances.ui.motion.decorativeMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

internal class Particle(
    val angle: Float,
    val speed: Float,
    val size: Float,
    val shape: Int,
    val color: Color,
    val spin: Float,
    val life: Float,
    val wobble: Float,
)

private val particlePaths: List<Path> by lazy {
    listOf(Polygons.star5, Polygons.circle, Polygons.square, Polygons.triangle, Polygons.cookie9, Polygons.flower)
        .map { it.unitPathCentered() }
}

private val bloomMorph: Morph by lazy { Morph(Polygons.cookie12, Polygons.sunny) }

/**
 * The shared "moment of truth" effect: a soft glow and a rotating expressive bloom behind the
 * result, then expanding rings and a burst of shape confetti in front of it.
 */
@Stable
class CelebrationState {
    internal var shot by mutableIntStateOf(0)
    internal var time by mutableFloatStateOf(-1f)
    internal var particles: List<Particle> = emptyList()
    internal var colors: List<Color> = emptyList()
    internal var origin: Offset = Offset(0.5f, 0.5f)
    internal var big = true
    internal var allowed = true

    /** Does nothing with Reduce motion on. [origin] is a fraction of the layer size. [big] = full confetti, otherwise only glow and rings. */
    fun fire(colors: List<Color>, origin: Offset = Offset(0.5f, 0.45f), big: Boolean = true) {
        if (!allowed) return
        this.colors = colors
        this.origin = origin
        this.big = big
        val count = if (big) 90 else 0
        particles = List(count) {
            Particle(
                angle = Random.nextFloat() * 2f * PI.toFloat(),
                speed = 0.35f + Random.nextFloat() * 0.85f,
                size = 0.018f + Random.nextFloat() * 0.03f,
                shape = Random.nextInt(6),
                color = colors.random(),
                spin = (Random.nextFloat() - 0.5f) * 900f,
                life = 1.3f + Random.nextFloat() * 1.1f,
                wobble = Random.nextFloat() * 6f,
            )
        }
        shot++
    }
}

@Composable
fun rememberCelebration(): CelebrationState {
    val state = remember { CelebrationState() }
    state.allowed = decorativeMotion()
    LaunchedEffect(state.shot) {
        if (state.shot == 0) return@LaunchedEffect
        val start = withFrameNanos { it }
        var t = 0f
        while (t < 2.6f) {
            t = (withFrameNanos { it } - start) / 1_000_000_000f
            state.time = t
        }
        state.time = -1f
    }
    return state
}

private fun easeOutCubic(x: Float) = 1f - (1f - x).let { it * it * it }
private fun easeOutBack(x: Float): Float {
    val c1 = 1.70158f; val c3 = c1 + 1f
    val p = x - 1f
    return 1f + c3 * p * p * p + c1 * p * p
}

/** Glow + bloom, drawn behind the content. */
fun Modifier.celebrationBackdrop(state: CelebrationState): Modifier = drawBehind {
    val t = state.time
    if (t < 0f) return@drawBehind
    val o = Offset(size.width * state.origin.x, size.height * state.origin.y)
    val dim = size.minDimension
    // Glow
    val glowA = (1f - t / 1.6f).coerceIn(0f, 1f)
    if (glowA > 0f) {
        drawCircle(
            Brush.radialGradient(
                listOf(state.colors.first().copy(alpha = 0.55f * glowA), Color.Transparent),
                center = o, radius = dim * (0.35f + 0.35f * easeOutCubic(min(1f, t / 0.8f))),
            ),
            radius = dim, center = o,
        )
    }
    // Bloom: a big rotating, morphing cookie shape.
    val bt = (t / 1.4f).coerceIn(0f, 1f)
    if (bt < 1f) {
        val s = dim * 0.9f * easeOutBack(min(1f, t / 0.6f))
        val path = bloomMorph.pathIn((sin(bt * PI.toFloat())), androidx.compose.ui.geometry.Size(s, s))
        withTransform({
            translate(o.x - s / 2f, o.y - s / 2f)
            rotate(bt * 120f, Offset(s / 2f, s / 2f))
        }) {
            drawPath(path, state.colors.getOrElse(1) { state.colors.first() }.copy(alpha = 0.28f * (1f - bt)))
        }
    }
}

/** Rings + confetti, drawn above the content. */
fun Modifier.celebrationBurst(state: CelebrationState): Modifier = drawWithContent {
    drawContent()
    val t = state.time
    if (t < 0f) return@drawWithContent
    drawBurst(state, t)
}

private fun DrawScope.drawBurst(state: CelebrationState, t: Float) {
    val o = Offset(size.width * state.origin.x, size.height * state.origin.y)
    val dim = size.minDimension
    // Two expanding rings
    for (k in 0..1) {
        val rt = ((t - k * 0.14f) / 0.95f)
        if (rt in 0f..1f) {
            drawCircle(
                color = state.colors.getOrElse(k + 1) { state.colors.first() }.copy(alpha = (1f - rt) * 0.8f),
                radius = dim * (0.12f + 0.62f * easeOutCubic(rt)),
                center = o,
                style = Stroke(width = dim * 0.018f * (1f - rt) + 1f),
            )
        }
    }
    // Confetti
    val g = 0.42f
    for (p in state.particles) {
        if (t > p.life) continue
        val d = p.speed * (1f - exp(-3.2f * t)) / 3.2f * 1.25f
        val x = o.x + (cos(p.angle) * d + sin(t * p.wobble) * 0.012f) * dim
        val y = o.y + (sin(p.angle) * d + 0.5f * g * t * t) * dim
        val fade = (1f - ((t - p.life * 0.6f) / (p.life * 0.4f)).coerceIn(0f, 1f))
        val pop = min(1f, t * 9f)
        val s = p.size * dim * pop
        translate(x, y) {
            rotate(p.spin * t, Offset.Zero) {
                scale(s, s, Offset.Zero) {
                    drawPath(particlePaths[p.shape], p.color.copy(alpha = fade))
                }
            }
        }
    }
}
