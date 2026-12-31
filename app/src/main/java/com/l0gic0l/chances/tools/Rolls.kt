package com.l0gic0l.chances.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.l0gic0l.chances.data.ChancesViewModel
import com.l0gic0l.chances.data.Dice
import com.l0gic0l.chances.data.MOST_DICE
import com.l0gic0l.chances.data.Roll
import com.l0gic0l.chances.data.SavedRoll
import com.l0gic0l.chances.ui.theme.Accent

/** Rolls to begin with. */
private val Starters = listOf(
    SavedRoll("Best of two d20", Roll(listOf(Dice(2, 20, 1)))),
    SavedRoll("Worst of two d20", Roll(listOf(Dice(2, 20, 1, low = true)))),
    SavedRoll("Best 3 of 4d6", Roll(listOf(Dice(4, 6, 3)))),
    SavedRoll("2d6 + d8", Roll(listOf(Dice(2, 6), Dice(1, 8)))),
)

/** The roll as text, for whatever the buttons cannot say, and the rolls that were saved. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Rolls(vm: ChancesViewModel, accent: Accent, enabled: Boolean, onRoll: () -> Unit) {
    val m = vm.dice
    var text by rememberSaveable { mutableStateOf("${m.roll}") }
    var naming by rememberSaveable { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<SavedRoll?>(null) }
    val read = Roll.parse(text)
    // The buttons change it too. What is typed stays as it was typed, as long as it means the same.
    LaunchedEffect(m.roll) { if (Roll.parse(text) != m.roll) text = "${m.roll}" }
    fun use(roll: Roll) { m.take(roll); text = "$roll" }

    OutlinedTextField(
        text, { new -> text = new.take(40); Roll.parse(text)?.let(m::take) }, Modifier.fillMaxWidth(),
        enabled = enabled, singleLine = true, isError = read == null,
        label = { Text("Your own roll") },
        supportingText = {
            Text(if (read == null) "Not a roll yet. Up to $MOST_DICE dice, such as 2d6+d8+3" else "2d6+d8+3 mixes dice. 4d6kh3 keeps the best 3 of 4, and kl the worst.")
        },
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false, keyboardType = KeyboardType.Ascii, imeAction = ImeAction.Go),
        keyboardActions = KeyboardActions(onGo = { if (read != null) onRoll() }),
    )
    if (naming) {
        var name by rememberSaveable { mutableStateOf("") }
        val taken = vm.rolls.any { it.name.equals(name.trim(), ignoreCase = true) }
        fun save() { if (name.isNotBlank()) { vm.saveRoll(name.trim(), m.roll); naming = false } }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                name, { name = it.take(24) }, Modifier.weight(1f),
                label = { Text(if (taken) "Name (replaces that roll)" else "Name of the roll") }, singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { save() }),
            )
            FilledTonalIconButton(
                onClick = { save() }, enabled = name.isNotBlank(), modifier = Modifier.size(56.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = accent.container(), contentColor = accent.onContainer()),
            ) { Icon(Icons.Rounded.Check, "Save the roll") }
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (naming || (vm.rolls + Starters).none { it.roll == m.roll }) AssistChip(
            onClick = { naming = !naming }, enabled = enabled && read != null,
            label = { Text(if (naming) "Do not save" else "Save this one") },
            leadingIcon = { Icon(Icons.Rounded.BookmarkAdd, null, Modifier.size(18.dp), tint = accent.onSurface()) },
        )
        vm.rolls.forEach { saved ->
            SavedChip(saved.name, "Delete the roll ${saved.name}", enabled, saved.roll == m.roll, onDelete = { deleting = saved }) { use(saved.roll) }
        }
        Starters.filter { s -> vm.rolls.none { it.roll == s.roll } }.forEach { AssistChip(onClick = { use(it.roll) }, enabled = enabled, label = { Text(it.name) }) }
    }

    deleting?.let { saved ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete ${saved.name}?") },
            text = { Text("${saved.roll}", style = MaterialTheme.typography.bodyLarge) },
            confirmButton = { TextButton(onClick = { vm.deleteRoll(saved); deleting = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
        )
    }
}
