package com.l0gic0l.chances.ui.motion

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp

/**
 * A tool grows out of the tile that was touched and shrinks back into it, as screens do in Classy Calc
 * and Squall. With Reduce motion on it only fades.
 */
class PaneMotion {
    internal lateinit var spatial: FiniteAnimationSpec<Float>
    internal lateinit var fade: FiniteAnimationSpec<Float>
    internal var grows by mutableStateOf(true)

    /** Where the finger last came down, as fractions of the pane. */
    private var touch by mutableStateOf(TransformOrigin.Center)

    val toolEnter: EnterTransition get() = if (grows) scaleIn(spatial, 0.3f, touch) + fadeIn(fade) else fadeIn(fade)
    val toolExit: ExitTransition get() = if (grows) scaleOut(spatial, 0.3f, touch) + fadeOut(fade) else fadeOut(fade)
    val listEnter: EnterTransition get() = if (grows) scaleIn(spatial, 1.1f, touch) + fadeIn(fade) else fadeIn(fade)
    val listExit: ExitTransition get() = if (grows) scaleOut(spatial, 1.1f, touch) + fadeOut(fade) else fadeOut(fade)

    internal fun touched(x: Float, y: Float) {
        touch = TransformOrigin(x.coerceIn(0f, 1f), y.coerceIn(0f, 1f))
    }
}

@Composable
fun rememberPaneMotion(): PaneMotion {
    val scheme = MaterialTheme.motionScheme
    val decorative = decorativeMotion()
    return remember { PaneMotion() }.also {
        it.spatial = scheme.defaultSpatialSpec()
        it.fade = scheme.defaultEffectsSpec()
        it.grows = decorative
    }
}

/** Notes where the finger comes down, without taking the touch from anything. */
fun Modifier.notesTouch(motion: PaneMotion): Modifier = pointerInput(motion) {
    awaitPointerEventScope {
        while (true) {
            val down = awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.changedToDownIgnoreConsumed() } ?: continue
            motion.touched(down.position.x / size.width, down.position.y / size.height)
        }
    }
}

/** Rounds the corners of a tool while it grows out of its tile or shrinks back into it. */
@Composable
fun Modifier.roundedWhileMoving(scope: AnimatedVisibilityScope, motion: PaneMotion): Modifier {
    val round by scope.transition.animateFloat({ MaterialTheme.motionScheme.defaultEffectsSpec() }, label = "round") { if (it == EnterExitState.Visible) 0f else 1f }
    return graphicsLayer {
        if (round > 0f && motion.grows) {
            shape = RoundedCornerShape(64.dp * round)
            clip = true
        }
    }
}
