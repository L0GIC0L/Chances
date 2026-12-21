package com.l0gic0l.chances.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BackHand
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.DonutLarge
import androidx.compose.material.icons.rounded.Numbers
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Toll
import androidx.compose.material.icons.rounded.ViewWeek
import androidx.compose.ui.graphics.vector.ImageVector
import com.l0gic0l.chances.ui.theme.Accent
import com.l0gic0l.chances.ui.theme.Amethyst
import com.l0gic0l.chances.ui.theme.Burgundy
import com.l0gic0l.chances.ui.theme.Emerald
import com.l0gic0l.chances.ui.theme.Gold
import com.l0gic0l.chances.ui.theme.Plum
import com.l0gic0l.chances.ui.theme.Saffron
import com.l0gic0l.chances.ui.theme.Sapphire
import com.l0gic0l.chances.ui.theme.Teal
import com.l0gic0l.chances.ui.theme.Terracotta

enum class Tool(
    val id: String,
    val title: String,
    val tagline: String,
    val icon: ImageVector,
    val accent: Accent,
) {
    Coin("coin", "Coin Toss", "Heads or tails, with a proper toss", Icons.Rounded.Toll, Gold),
    Dice("dice", "Dice", "d4 to d20 — or just shake", Icons.Rounded.Casino, Sapphire),
    Straws("straws", "Draw Straws", "Who pulls the short one?", Icons.Rounded.ViewWeek, Terracotta),
    Wheel("wheel", "Wheel", "Fling it. Tick, tick… decided", Icons.Rounded.DonutLarge, Emerald),
    Cards("cards", "Cards", "Draw from a shuffled deck", Icons.Rounded.Style, Burgundy),
    Number("number", "Number", "Any range, odometer style", Icons.Rounded.Numbers, Teal),
    Oracle("oracle", "Oracle", "Ask a yes-or-no question", Icons.Rounded.AutoAwesome, Amethyst),
    Rps("rps", "Rock Paper Scissors", "You versus pure chance", Icons.Rounded.BackHand, Saffron),
    Picker("picker", "Decide", "Let fate pick from your list", Icons.Rounded.Shuffle, Plum);

    companion object {
        fun byId(id: String?): Tool? = entries.firstOrNull { it.id == id }
    }
}
