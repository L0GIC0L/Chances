package com.l0gic0l.chances.tools

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Sort
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.l0gic0l.chances.data.ChancesViewModel
import com.l0gic0l.chances.data.MOST_OPTIONS
import com.l0gic0l.chances.data.ResultInfo
import com.l0gic0l.chances.data.odds
import com.l0gic0l.chances.ui.components.ChanceButton
import com.l0gic0l.chances.ui.components.Polygons
import com.l0gic0l.chances.ui.components.QuietButton
import com.l0gic0l.chances.ui.components.ResultCard
import com.l0gic0l.chances.ui.components.ToolScreen
import com.l0gic0l.chances.ui.motion.decorativeMotion
import com.l0gic0l.chances.ui.theme.corner
import com.l0gic0l.chances.ui.components.pathIn
import com.l0gic0l.chances.ui.components.rememberCelebration
import com.l0gic0l.chances.ui.components.rememberHaptics
import com.l0gic0l.chances.ui.theme.LocalJewels
import com.l0gic0l.chances.ui.theme.isDarkScheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.pow
import kotlin.random.Random

private enum class PickerView { Tokens, Winner, Order }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PickerScreen(vm: ChancesViewModel, onBack: (() -> Unit)?) {
    val tool = Tool.Picker
    val accent = tool.accent
    val jewels = LocalJewels.current
    val m = vm.picker
    val scope = rememberCoroutineScope()
    val celebration = rememberCelebration()
    val haptics = rememberHaptics()
    var spot by remember { mutableIntStateOf(-1) }
    var busy by remember { mutableStateOf(false) }
    var view by remember { mutableStateOf(if (m.winner != null) PickerView.Winner else if (m.order.isNotEmpty()) PickerView.Order else PickerView.Tokens) }
    var input by rememberSaveable { mutableStateOf("") }
    val n = m.entries.size

    fun decide() {
        if (busy || m.entries.size < 2) return
        busy = true
        view = PickerView.Tokens
        m.nextRound()
        val n = m.entries.size
        scope.launch {
            val winner = Random.nextInt(n)
            val steps = 22 + Random.nextInt(n)
            var idx = ((winner - steps) % n + n) % n
            for (k in 0..steps) {
                spot = idx
                haptics.tick()
                delay((45 + 380 * (k / steps.toFloat()).pow(2.6f)).toLong())
                if (k < steps) idx = (idx + 1) % n
            }
            delay(250)
            m.winner = winner
            val name = m.entries[winner]
            m.result = ResultInfo(name, "Chosen from $n · ${odds(1, n.toLong())}" + if (m.knockout) " · out next" else "")
            vm.record(tool, name, "From $n options")
            haptics.success()
            view = PickerView.Winner
            celebration.fire(jewels.segment(winner).festive, Offset(0.5f, 0.5f))
            spot = -1
            busy = false
        }
    }

    fun order() {
        if (busy || n < 2) return
        busy = true
        scope.launch {
            m.winner = null
            m.order.clear(); m.order.addAll(m.entries)
            view = PickerView.Order
            delay(350)
            // Shuffle a few times so the rows visibly dance into place.
            repeat(4) {
                val s = m.order.shuffled()
                m.order.clear(); m.order.addAll(s)
                haptics.tick()
                delay(320)
            }
            m.result = ResultInfo("First up: ${m.order.first()}", "Random order of $n · ${odds(1, (1..n).fold(1L) { a, b -> a * b })} for this exact order")
            vm.record(tool, "Order: ${m.order.joinToString(", ")}", "$n options")
            haptics.success()
            busy = false
        }
    }

    fun add() {
        val t = input.trim()
        if (t.isNotEmpty() && n < MOST_OPTIONS && !busy) { m.entries.add(t); input = ""; view = PickerView.Tokens; m.winner = null }
    }

    ToolScreen(
        tool = tool,
        onBack = onBack,
        celebration = celebration,
        stage = {
            Box(Modifier.fillMaxSize()) {
                FlowRow(
                    Modifier.align(Alignment.Center).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    m.entries.forEachIndexed { i, e ->
                        Token(e, i, lit = spot == i, faded = view != PickerView.Tokens, removable = !busy && n > 2) {
                            m.entries.removeAt(i); m.winner = null; view = PickerView.Tokens
                        }
                    }
                }
                AnimatedVisibility(
                    view == PickerView.Winner && m.winner != null,
                    enter = fadeIn() + scaleIn(spring(0.5f, 250f), initialScale = 0.3f),
                    exit = fadeOut() + scaleOut(targetScale = 0.8f),
                    modifier = Modifier.align(Alignment.Center),
                ) {
                    WinnerBadge(m.winner?.let { m.entries.getOrNull(it) } ?: "", m.winner ?: 0) { view = PickerView.Tokens }
                }
                AnimatedVisibility(
                    view == PickerView.Order,
                    enter = fadeIn(), exit = fadeOut(),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    val dark = isDarkScheme()
                    LazyColumn(
                        Modifier.fillMaxSize().background(if (dark) Color.Black.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.75f))
                            .clickable(remember { MutableInteractionSource() }, null) { if (!busy) view = PickerView.Tokens }
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        itemsIndexed(m.order, key = { i, it -> it + "#" + m.order.take(i).count { o -> o == it } }) { i, e ->
                            val acc = jewels.segment(m.entries.indexOf(e).coerceAtLeast(0))
                            Surface(Modifier.fillMaxWidth().animateItem(), shape = corner(20.dp), color = acc.container(), contentColor = acc.onContainer()) {
                                Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("${i + 1}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Black, modifier = Modifier.width(36.dp))
                                    Text(e, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        },
        controls = {
            ResultCard(m.result, accent, "Add your options, then let fate decide")
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    input, { input = it.take(32) },
                    label = { Text("Add an option") }, singleLine = true, modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { add() }),
                )
                FilledTonalIconButton(
                    onClick = { add() }, modifier = Modifier.size(56.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = accent.container(), contentColor = accent.onContainer()),
                ) { Icon(Icons.Rounded.Add, "Add") }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ChanceButton("Decide", Icons.Rounded.Shuffle, accent, Modifier.weight(1f), enabled = !busy && n >= 2) { decide() }
                QuietButton("Random order", Icons.AutoMirrored.Rounded.Sort, Modifier.weight(1f), enabled = !busy && n >= 2) { order() }
            }
            KnockoutRow(m, accent, enabled = !busy)
            Lists(vm, m, accent, enabled = !busy) { m.result = null; view = PickerView.Tokens }
        },
    )
}

@Composable
private fun Token(text: String, index: Int, lit: Boolean, faded: Boolean, removable: Boolean, onRemove: () -> Unit) {
    val acc = LocalJewels.current.segment(index)
    val dark = isDarkScheme()
    val scale by animateFloatAsState(if (lit) 1.14f else 1f, spring(0.4f, 900f), label = "s")
    val bg by animateColorAsState(
        when {
            lit -> acc.main
            dark -> acc.deep.copy(alpha = 0.7f)
            else -> Color.White.copy(alpha = 0.85f)
        }, tween(90), label = "bg",
    )
    val fg = if (lit) Color.White else if (dark) acc.light else acc.deep
    val alpha by animateFloatAsState(if (faded) 0.25f else 1f, label = "a")
    Row(
        Modifier
            .graphicsLayer { scaleX = scale; scaleY = scale; this.alpha = alpha }
            .clip(corner(if (lit) 14.dp else 22.dp))
            .background(bg)
            .padding(start = 16.dp, end = if (removable) 6.dp else 16.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (removable) {
            Spacer(Modifier.width(4.dp))
            Icon(
                Icons.Rounded.Close, "Remove $text",
                tint = fg.copy(alpha = 0.7f),
                modifier = Modifier.size(28.dp).clip(corner(14.dp)).clickable(onClick = onRemove).padding(5.dp),
            )
        }
    }
}

@Composable
private fun WinnerBadge(text: String, index: Int, onDismiss: () -> Unit) {
    val acc = LocalJewels.current.segment(index)
    val angle = if (decorativeMotion()) {
        rememberInfiniteTransition(label = "badge").animateFloat(0f, 360f, infiniteRepeatable(tween(20000, easing = LinearEasing)), label = "a").value
    } else 0f
    Box(Modifier.size(260.dp).clickable(remember { MutableInteractionSource() }, null, onClick = onDismiss), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            rotate(angle) {
                drawPath(Polygons.cookie12.pathIn(size), Brush.linearGradient(listOf(acc.light, acc.main, acc.deep), Offset.Zero, Offset(size.width, size.height)))
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(36.dp)) {
            Text("Fate picked", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.85f))
            Spacer(Modifier.height(4.dp))
            Text(
                text, style = MaterialTheme.typography.headlineMedium, color = Color.White,
                textAlign = TextAlign.Center, maxLines = 3, overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
