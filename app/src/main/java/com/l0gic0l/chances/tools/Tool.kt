package com.l0gic0l.chances.tools

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import com.l0gic0l.chances.data.ChancesViewModel
import kotlinx.coroutines.delay
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BackHand
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Toll
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.vector.ImageVector
import com.l0gic0l.chances.ui.theme.Accent
import com.l0gic0l.chances.ui.theme.LocalJewels

enum class Tool(
    val id: String,
    val title: String,
    val tagline: String,
    val icon: ImageVector,
) {
    Coin("coin", "Coin Toss", "Heads or tails, with a proper toss", Icons.Rounded.Toll),
    Dice("dice", "Dice", "d4 to d20 — or just shake", Icons.Rounded.Casino),
    Straws("straws", "Draw Straws", "Who pulls the short one?", Icons.Rounded.ViewWeek),
    Wheel("wheel", "Wheel", "Fling it. Tick, tick… decided", Icons.Rounded.DonutLarge),
    Cards("cards", "Cards", "Draw from a shuffled deck", Icons.Rounded.Style),
    Number("number", "Number", "Any range, odometer style", Icons.Rounded.Numbers),
    Oracle("oracle", "Oracle", "Ask a yes-or-no question", Icons.Rounded.AutoAwesome),
    Rps("rps", "Rock Paper Scissors", "You versus pure chance", Icons.Rounded.BackHand),
    Picker("picker", "Decide", "Let fate pick from your list", Icons.Rounded.Shuffle),
    Teams("teams", "Teams", "Fair sides from a list of names", Icons.Rounded.Groups);

    companion object {
        fun byId(id: String?): Tool? = entries.firstOrNull { it.id == id }
    }
}

/** The tool's color in the current theme. */
val Tool.accent: Accent
    @Composable @ReadOnlyComposable get() = LocalJewels.current.of(this)

/** Sets [tool] going by itself when a shortcut asked for it, once it has opened. */
@Composable
fun WhenAsked(vm: ChancesViewModel, tool: Tool, go: () -> Unit) {
    val now by rememberUpdatedState(go)
    LaunchedEffect(vm.asked) {
        if (vm.asked != tool) return@LaunchedEffect
        delay(500)
        vm.asked = null
        now()
    }
}
