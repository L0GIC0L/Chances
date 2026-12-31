package com.l0gic0l.chances.tools

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.l0gic0l.chances.data.ChancesViewModel
import com.l0gic0l.chances.data.MOST_OPTIONS
import com.l0gic0l.chances.data.ResultInfo
import com.l0gic0l.chances.data.TeamsModel
import com.l0gic0l.chances.data.odds
import com.l0gic0l.chances.ui.components.ChanceButton
import com.l0gic0l.chances.ui.components.QuietButton
import com.l0gic0l.chances.ui.components.ResultCard
import com.l0gic0l.chances.ui.components.ToolScreen
import com.l0gic0l.chances.ui.components.rememberCelebration
import com.l0gic0l.chances.ui.components.rememberHaptics
import com.l0gic0l.chances.ui.components.Stepper
import com.l0gic0l.chances.ui.components.shareText
import com.l0gic0l.chances.ui.theme.Accent
import com.l0gic0l.chances.ui.theme.LocalJewels
import com.l0gic0l.chances.ui.theme.corner
import com.l0gic0l.chances.ui.theme.isDarkScheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Names on the stage that are dealt into teams, one after the other. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TeamsScreen(vm: ChancesViewModel, onBack: (() -> Unit)?) {
    val tool = Tool.Teams
    val accent = tool.accent
    val jewels = LocalJewels.current
    val m = vm.teams
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val celebration = rememberCelebration()
    val haptics = rememberHaptics()
    var busy by remember { mutableStateOf(false) }
    var input by rememberSaveable { mutableStateOf("") }
    val n = m.entries.size
    val done = !busy && m.dealt.size == n

    fun deal() {
        if (busy || n < 2) return
        busy = true
        m.gather()
        val teams = m.count
        scope.launch {
            delay(300)
            for (one in TeamsModel.deal(n, teams)) {
                m.dealt.add(one)
                haptics.tick()
                delay(if (n > 12) 130 else 220)
            }
            val sizes = (0 until teams).map { m.team(it).size }.sortedDescending()
            val (cases, all) = TeamsModel.together(n, teams)
            val split = if (sizes.first() == sizes.last()) "$teams teams of ${sizes.first()}" else "Teams of ${sizes.dropLast(1).joinToString(", ")} and ${sizes.last()}"
            m.result = ResultInfo(split, if (cases > 0) "Any two together: ${odds(cases, all)}" else "Everybody on their own")
            vm.record(tool, (0 until teams).joinToString(" vs ") { m.team(it).joinToString(", ") }, "$n names in $teams teams")
            haptics.success()
            celebration.fire(accent.festive, Offset(0.5f, 0.4f))
            busy = false
        }
    }

    fun add() {
        // Several at once, as from a message.
        val names = input.split(',', '\n').map { it.trim().take(32) }.filter { it.isNotEmpty() }
        if (names.isEmpty() || busy) return
        m.gather()
        m.entries.addAll(names.take(MOST_OPTIONS - n))
        input = ""
    }

    ToolScreen(
        tool = tool,
        onBack = onBack,
        celebration = celebration,
        stage = {
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), Arrangement.spacedBy(12.dp, Alignment.CenterVertically)) {
                val left = m.entries.indices.filter { i -> m.dealt.none { it.first == i } }
                if (left.isNotEmpty()) FlowRow(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    for (i in left) key(i) {
                        Token(m.entries[i], accent, removable = !busy && n > 2) { m.gather(); m.entries.removeAt(i); m.gather() }
                    }
                }
                if (m.dealt.isNotEmpty()) for (row in (0 until m.count).chunked(2)) Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max), Arrangement.spacedBy(12.dp)) {
                    for (t in row) Team("Team ${t + 1}", m.team(t), jewels.segment(t), Modifier.weight(1f).fillMaxHeight())
                }
            }
        },
        controls = {
            ResultCard(m.result, accent, "Add names, then deal them into teams")
            Stepper("Teams", m.count, 2..minOf(TeamsModel.MOST_TEAMS, n).coerceAtLeast(2), accent, enabled = !busy) { m.count = it; m.gather() }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                ChanceButton(if (done) "Deal again" else "Deal", Icons.Rounded.Shuffle, accent, Modifier.weight(1f), enabled = !busy && n >= 2) { deal() }
                QuietButton("Share", Icons.Rounded.Share, Modifier.weight(1f), enabled = done) {
                    context.shareText((0 until m.count).joinToString("\n") { "Team ${it + 1}: ${m.team(it).joinToString(", ")}" })
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    input, { input = it.take(400) },
                    label = { Text(if (n < MOST_OPTIONS) "Add names, with commas" else "The table is full") }, singleLine = true, modifier = Modifier.weight(1f),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { add() }),
                )
                FilledTonalIconButton(
                    onClick = { add() }, enabled = !busy && n < MOST_OPTIONS, modifier = Modifier.size(56.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = accent.container(), contentColor = accent.onContainer()),
                ) { Icon(Icons.Rounded.Add, "Add") }
            }
            Lists(vm, m, accent, enabled = !busy, starters = false) { }
        },
    )
}

@Composable
private fun Team(title: String, names: List<String>, accent: Accent, modifier: Modifier) {
    Surface(modifier, shape = corner(24.dp), color = accent.container(), contentColor = accent.onContainer()) {
        Column(Modifier.padding(14.dp).animateContentSize(), Arrangement.spacedBy(4.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            names.forEachIndexed { i, name ->
                key(i) {
                    val pop = remember { Animatable(0.4f) }
                    LaunchedEffect(Unit) { pop.animateTo(1f, spring(0.5f, 500f)) }
                    Text(
                        name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.graphicsLayer { scaleX = pop.value; scaleY = pop.value; transformOrigin = TransformOrigin(0f, 0.5f) },
                    )
                }
            }
        }
    }
}

@Composable
private fun Token(text: String, accent: Accent, removable: Boolean, onRemove: () -> Unit) {
    val dark = isDarkScheme()
    val fg = if (dark) accent.light else accent.deep
    Row(
        Modifier.clip(corner(22.dp)).background(if (dark) accent.deep.copy(alpha = 0.7f) else Color.White.copy(alpha = 0.85f))
            .padding(start = 16.dp, end = if (removable) 6.dp else 16.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = MaterialTheme.typography.titleMedium, color = fg, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (removable) {
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Rounded.Close, "Remove $text", tint = fg.copy(alpha = 0.7f), modifier = Modifier.size(28.dp).clip(corner(14.dp)).clickable(onClick = onRemove).padding(5.dp))
        }
    }
}
