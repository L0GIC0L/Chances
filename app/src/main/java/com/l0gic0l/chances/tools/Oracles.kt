package com.l0gic0l.chances.tools

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.l0gic0l.chances.data.ChancesViewModel
import com.l0gic0l.chances.data.LONGEST_ANSWER
import com.l0gic0l.chances.data.MOST_ANSWERS
import com.l0gic0l.chances.data.SavedList
import com.l0gic0l.chances.ui.theme.Accent

/** What an oracle can say before anybody has told it more. */
private val FirstAnswers = listOf("Yes", "No", "Maybe")

/** Which oracle answers: the one that comes with the app or one of the user's own, whose answers can be changed here. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun Oracles(vm: ChancesViewModel, accent: Accent, enabled: Boolean) {
    val m = vm.oracle
    var naming by rememberSaveable { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<SavedList?>(null) }

    Text("Who answers", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(m.own == null, { m.choose(null) }, { Text("The old one") }, enabled = enabled)
        vm.oracles.forEach { o ->
            SavedChip(o.name, "Delete the oracle ${o.name}", enabled, selected = m.own == o.name, onDelete = { deleting = o }) { m.choose(o.name) }
        }
        AssistChip(
            onClick = { naming = !naming }, enabled = enabled,
            label = { Text(if (naming) "Do not make one" else "Make your own") },
            leadingIcon = { Icon(Icons.Rounded.Add, null, Modifier.size(18.dp), tint = accent.onSurface()) },
        )
    }
    if (naming) {
        val taken = { name: String -> vm.oracles.any { it.name.equals(name, ignoreCase = true) } }
        Entry("Name of the oracle", "That name is taken", "Make the oracle", Icons.Rounded.Check, 24, accent, enabled, taken) { name ->
            vm.saveOracle(name, FirstAnswers)
            m.choose(name)
            naming = false
        }
    }

    vm.oracles.find { it.name == m.own }?.let { own ->
        val answers = own.options
        Text("What ${own.name} can say", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (answers.size < MOST_ANSWERS) key(own.name) {
            Entry("Add an answer", "", "Add the answer", Icons.Rounded.Add, LONGEST_ANSWER, accent, enabled, { false }) { vm.saveOracle(own.name, answers + it) }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            answers.forEachIndexed { i, answer ->
                fun remove() = vm.saveOracle(own.name, answers.filterIndexed { at, _ -> at != i })
                // One answer alone would leave nothing to chance.
                if (answers.size > 2) SavedChip(answer, "Remove the answer $answer", enabled, selected = m.answer == answer, onDelete = ::remove) {}
                else InputChip(m.answer == answer, {}, { Text(answer, maxLines = 1, overflow = TextOverflow.Ellipsis) }, enabled = enabled)
            }
        }
    }

    deleting?.let { o ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete ${o.name}?") },
            text = { Text(o.options.joinToString(", "), maxLines = 4, overflow = TextOverflow.Ellipsis) },
            confirmButton = { TextButton(onClick = { vm.deleteOracle(o); deleting = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
        )
    }
}

/** A line to write in and a button that hands over what was written, unless it is [taken]. */
@Composable
private fun Entry(
    label: String, takenLabel: String, done: String, icon: ImageVector, longest: Int, accent: Accent, enabled: Boolean,
    taken: (String) -> Boolean, onDone: (String) -> Unit,
) {
    var text by rememberSaveable { mutableStateOf("") }
    val fits = text.isNotBlank() && !taken(text.trim())
    fun go() { if (fits && enabled) { onDone(text.trim()); text = "" } }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
            text, { text = it.take(longest) }, Modifier.weight(1f),
            label = { Text(if (taken(text.trim())) takenLabel else label) }, singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { go() }),
        )
        FilledTonalIconButton(
            onClick = ::go, enabled = fits && enabled, modifier = Modifier.size(56.dp),
            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = accent.container(), contentColor = accent.onContainer()),
        ) { Icon(icon, done) }
    }
}
