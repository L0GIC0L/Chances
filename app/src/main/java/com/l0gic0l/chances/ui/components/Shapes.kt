package com.l0gic0l.chances.ui.components

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.CornerRounding
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.star
import androidx.graphics.shapes.toPath
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** A regular polygon whose first vertex sits at [startDeg] (screen coordinates, -90 = top). */
fun regularPolygon(n: Int, startDeg: Float = -90f, rounding: Float = 0.2f): RoundedPolygon {
    val pts = FloatArray(n * 2)
    for (i in 0 until n) {
        val a = (startDeg + i * 360f / n) * PI.toFloat() / 180f
        pts[i * 2] = cos(a)
        pts[i * 2 + 1] = sin(a)
    }
    return RoundedPolygon(pts, CornerRounding(rounding, 0.6f)).normalized()
}

/** Material-expressive style shapes, all normalised to a 0..1 box. */
object Polygons {
    val triangle = regularPolygon(3, -90f, 0.22f)
    val square = regularPolygon(4, -45f, 0.32f)
    val diamond = regularPolygon(4, -90f, 0.22f)
    val pentagon = regularPolygon(5, -90f, 0.2f)
    val pentagonDown = regularPolygon(5, 90f, 0.2f)
    val hexagon = regularPolygon(6, -90f, 0.18f)
    val cookie9 = RoundedPolygon.star(9, innerRadius = 0.8f, rounding = CornerRounding(0.18f, 0.8f)).normalized()
    val cookie12 = RoundedPolygon.star(12, innerRadius = 0.86f, rounding = CornerRounding(0.14f, 0.8f)).normalized()
    val sunny = RoundedPolygon.star(8, innerRadius = 0.72f, rounding = CornerRounding(0.12f, 0.6f)).normalized()
    val star5 = RoundedPolygon.star(5, innerRadius = 0.48f, rounding = CornerRounding(0.12f, 0.4f)).normalized()
    val clover = RoundedPolygon.star(4, innerRadius = 0.6f, rounding = CornerRounding(0.35f, 0.9f)).normalized()
    val flower = RoundedPolygon.star(6, innerRadius = 0.55f, rounding = CornerRounding(0.35f, 0.9f)).normalized()
    val circle = RoundedPolygon.star(16, innerRadius = 0.995f, rounding = CornerRounding(0.5f)).normalized()

    val chaos = listOf(triangle, square, diamond, pentagon, hexagon, cookie9, star5, flower, sunny)
}

private fun android.graphics.Path.scaledTo(size: Size): Path {
    val m = android.graphics.Matrix()
    m.setScale(size.width, size.height)
    transform(m)
    return asComposePath()
}

fun RoundedPolygon.pathIn(size: Size): Path = toPath().scaledTo(size)

fun Morph.pathIn(progress: Float, size: Size): Path = toPath(progress).scaledTo(size)

/** A unit-sized path centred on the origin, handy for particles. */
fun RoundedPolygon.unitPathCentered(): Path =
    pathIn(Size(1f, 1f)).also { it.translate(androidx.compose.ui.geometry.Offset(-0.5f, -0.5f)) }

class PolygonShape(private val polygon: RoundedPolygon) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) =
        Outline.Generic(polygon.pathIn(size))
}

class MorphShape(private val morph: Morph, private val progress: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) =
        Outline.Generic(morph.pathIn(progress, size))
}
