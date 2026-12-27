package com.l0gic0l.chances.ui.components

import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.material3.OutlinedButton
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.window.layout.FoldingFeature
import androidx.window.layout.WindowInfoTracker
import com.l0gic0l.chances.data.ResultInfo
import com.l0gic0l.chances.tools.Tool
import com.l0gic0l.chances.tools.accent
import com.l0gic0l.chances.ui.motion.decorativeMotion
import com.l0gic0l.chances.ui.motion.pressScale
import com.l0gic0l.chances.ui.theme.Accent
import com.l0gic0l.chances.ui.theme.corner
import com.l0gic0l.chances.ui.theme.isDarkScheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The hinge, if the device is half-opened like a laptop (tabletop posture). */
@Composable
fun rememberTabletopHinge(): FoldingFeature? {
    val activity = LocalActivity.current ?: return null
    val flow = remember(activity) { WindowInfoTracker.getOrCreate(activity).windowLayoutInfo(activity) }
    val info by flow.collectAsStateWithLifecycle(initialValue = null)
    return info?.displayFeatures
        ?.filterIsInstance<FoldingFeature>()
        ?.firstOrNull { it.state == FoldingFeature.State.HALF_OPENED && it.orientation == FoldingFeature.Orientation.HORIZONTAL }
}

/**
 * Standard tool page: header, a big animated "stage" and a controls area.
 * Tabletop: stage above the hinge, controls below. Wide + short: side by side. Otherwise stacked.
 */
@Composable
fun ToolScreen(
    tool: Tool,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    celebration: CelebrationState? = null,
    headerExtra: @Composable RowScope.() -> Unit = {},
    stage: @Composable BoxScope.() -> Unit,
    controls: @Composable ColumnScope.() -> Unit,
) {
    val hinge = rememberTabletopHinge()
    var topInWindow by remember { mutableStateOf(0f) }
    val density = LocalDensity.current

    Column(
        modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
    ) {
        ToolHeader(tool, onBack, headerExtra)
        BoxWithConstraints(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .onGloballyPositioned { topInWindow = it.boundsInWindow().top },
        ) {
            val maxH = maxHeight
            val stageBox: @Composable (Modifier) -> Unit = { m ->
                Stage(tool.accent, m, celebration, stage)
            }
            val controlsBox: @Composable (Modifier) -> Unit = { m ->
                Column(
                    m
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = controls,
                )
            }
            when {
                hinge != null && hinge.bounds.top > topInWindow -> {
                    val stageHeight = with(density) { (hinge.bounds.top - topInWindow).toDp() }
                    val hingeHeight = with(density) { hinge.bounds.height().toDp() }
                    Column(Modifier.fillMaxSize()) {
                        stageBox(Modifier.fillMaxWidth().height(stageHeight).padding(start = 16.dp, end = 16.dp, bottom = 12.dp))
                        Spacer(Modifier.height(hingeHeight))
                        controlsBox(Modifier.fillMaxWidth().weight(1f))
                    }
                }
                maxWidth > maxHeight * 1.15f && maxHeight < 560.dp -> Row(Modifier.fillMaxSize()) {
                    stageBox(Modifier.weight(1.15f).fillMaxSize().padding(start = 16.dp, bottom = 16.dp))
                    controlsBox(Modifier.weight(1f).fillMaxSize())
                }
                else -> Column(Modifier.fillMaxSize()) {
                    stageBox(Modifier.fillMaxWidth().weight(1f).heightIn(min = 220.dp).padding(horizontal = 16.dp))
                    controlsBox(Modifier.fillMaxWidth().heightIn(max = maxH * 0.55f))
                }
            }
        }
    }
}

@Composable
private fun ToolHeader(tool: Tool, onBack: (() -> Unit)?, extra: @Composable RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(start = if (onBack == null) 20.dp else 4.dp, end = 8.dp, top = 4.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, "Back") }
            Spacer(Modifier.width(4.dp))
        }
        Column(Modifier.weight(1f)) {
            Text(tool.title, style = MaterialTheme.typography.headlineSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                tool.tagline,
                style = MaterialTheme.typography.bodyMedium,
                color = tool.accent.onSurface(),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        extra()
    }
}

/** Rounded stage with a slowly drifting aurora of the tool's accent colours. */
@Composable
fun Stage(
    accent: Accent,
    modifier: Modifier = Modifier,
    celebration: CelebrationState? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val dark = isDarkScheme()
    val base = if (dark) lerp(accent.deep, Color.Black, 0.62f) else lerp(accent.light, Color.White, 0.72f)
    val blobA = if (dark) accent.deep.copy(alpha = 0.85f) else accent.light.copy(alpha = 0.9f)
    val blobB = if (dark) accent.main.copy(alpha = 0.35f) else accent.main.copy(alpha = 0.22f)
    // With Reduce motion on the aurora stands still.
    val phase = if (decorativeMotion()) {
        rememberInfiniteTransition(label = "aurora").animateFloat(
            0f, 2f * PI.toFloat(),
            infiniteRepeatable(tween(16000, easing = LinearEasing), RepeatMode.Restart),
            label = "phase",
        ).value
    } else 0f
    Box(
        modifier
            .clip(corner(32.dp))
            .background(base),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height; val r = size.maxDimension * 0.6f
            val c1 = Offset(w * (0.3f + 0.15f * cos(phase)), h * (0.3f + 0.12f * sin(phase * 2f)))
            val c2 = Offset(w * (0.72f + 0.12f * sin(phase)), h * (0.7f + 0.1f * cos(phase)))
            drawCircle(Brush.radialGradient(listOf(blobA, Color.Transparent), c1, r), r, c1)
            drawCircle(Brush.radialGradient(listOf(blobB, Color.Transparent), c2, r * 0.8f), r * 0.8f, c2)
        }
        val layer = if (celebration != null) Modifier.celebrationBackdrop(celebration) else Modifier
        val burst = if (celebration != null) Modifier.celebrationBurst(celebration) else Modifier
        Box(Modifier.fillMaxSize().then(layer).then(burst), contentAlignment = Alignment.Center, content = content)
    }
}

/** A big pill button that squishes into a rounder-cornered square while pressed. */
@Composable
fun ChanceButton(
    text: String,
    icon: ImageVector,
    accent: Accent,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth().height(64.dp).pressScale(interaction, 0.95f),
        enabled = enabled,
        shape = pressedShape(interaction, 40.dp, 18.dp),
        colors = ButtonDefaults.buttonColors(containerColor = accent.fill(), contentColor = accent.onFill()),
        interactionSource = interaction,
    ) {
        Icon(icon, null, Modifier.size(24.dp))
        Spacer(Modifier.width(10.dp))
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}

/** The corners of a button of its own shape: they tighten while it is pressed, as those of [ChanceButton] do. */
@Composable
fun pressedShape(interaction: InteractionSource, rest: Dp = 28.dp, to: Dp = 16.dp): Shape {
    val pressed by interaction.collectIsPressedAsState()
    val rounding by animateDpAsState(if (pressed) to else rest, MaterialTheme.motionScheme.fastSpatialSpec(), label = "rounding")
    return corner(rounding.coerceAtLeast(0.dp))
}

/** The second choice beside a [ChanceButton]: as high, with only an outline. */
@Composable
fun QuietButton(text: String, icon: ImageVector, modifier: Modifier = Modifier, enabled: Boolean = true, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    OutlinedButton(
        onClick = onClick,
        modifier = modifier.height(64.dp).pressScale(interaction, 0.95f),
        enabled = enabled,
        shape = pressedShape(interaction, 40.dp, 18.dp),
        interactionSource = interaction,
    ) {
        Icon(icon, null)
        Spacer(Modifier.width(8.dp))
        Text(text)
    }
}

/** Animated card for the latest result: springs in from below every time [result] changes. */
@Composable
fun ResultCard(result: ResultInfo?, accent: Accent, placeholder: String, modifier: Modifier = Modifier) {
    val spatial = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val scale = MaterialTheme.motionScheme.defaultSpatialSpec<Float>()
    Surface(
        modifier.fillMaxWidth(),
        shape = corner(28.dp),
        color = accent.container(),
        contentColor = accent.onContainer(),
    ) {
        AnimatedContent(
            targetState = result,
            contentKey = { it?.id },
            transitionSpec = {
                (slideInVertically(spatial) { it / 2 } + fadeIn(tween(220)) +
                    scaleIn(scale, initialScale = 0.9f)) togetherWith
                    (slideOutVertically(tween(160)) { -it / 3 } + fadeOut(tween(120)))
            },
            label = "result",
        ) { r ->
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                if (r == null) {
                    Text(placeholder, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                } else {
                    Text(
                        r.headline,
                        style = MaterialTheme.typography.headlineMedium,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (r.detail.isNotEmpty()) {
                        Text(
                            r.detail,
                            style = MaterialTheme.typography.bodyMedium,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.graphicsLayer { alpha = 0.85f },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun Stepper(label: String, value: Int, range: IntRange, accent: Accent, enabled: Boolean = true, onChange: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(corner(24.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        val colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = accent.container(), contentColor = accent.onContainer())
        FilledTonalIconButton(onClick = { onChange(value - 1) }, enabled = enabled && value > range.first, colors = colors) {
            Icon(Icons.Rounded.Remove, "Fewer")
        }
        AnimatedContent(
            value,
            transitionSpec = {
                val dir = if (targetState > initialState) 1 else -1
                (slideInVertically { -it * dir } + fadeIn()) togetherWith (slideOutVertically { it * dir } + fadeOut())
            },
            label = "stepper",
        ) {
            Text(
                "$it",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(44.dp),
            )
        }
        FilledTonalIconButton(onClick = { onChange(value + 1) }, enabled = enabled && value < range.last, colors = colors) {
            Icon(Icons.Rounded.Add, "More")
        }
    }
}

@Composable
fun StatPill(label: String, value: String, accent: Accent, modifier: Modifier = Modifier) {
    Column(
        modifier.clip(corner(20.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedContent(value, transitionSpec = {
            (slideInVertically { -it } + fadeIn()) togetherWith (slideOutVertically { it } + fadeOut())
        }, label = "stat") {
            Text(it, style = MaterialTheme.typography.titleLarge, color = accent.onSurface(), fontWeight = FontWeight.Bold)
        }
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Small round accent badge with an icon, clipped to an expressive shape. */
@Composable
fun ShapeBadge(icon: ImageVector, accent: Accent, modifier: Modifier = Modifier, shape: androidx.compose.ui.graphics.Shape = CircleShape) {
    Box(
        modifier.clip(shape).background(Brush.linearGradient(listOf(accent.light, accent.main))),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = accent.deep, modifier = Modifier.size(22.dp))
    }
}
