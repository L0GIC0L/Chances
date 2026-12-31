package com.l0gic0l.chances.tools

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.InputChip
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.l0gic0l.chances.data.ChancesViewModel
import com.l0gic0l.chances.data.Options
import com.l0gic0l.chances.data.SavedList
import com.l0gic0l.chances.ui.theme.Accent
import com.l0gic0l.chances.ui.theme.corner

/** Lists to begin with. */
private val Starters = listOf(
    SavedList("Dinner", listOf("Pizza", "Sushi", "Tacos", "Ramen", "Curry", "Burgers")),
    SavedList("Yes / No", listOf("Yes", "No", "Yes", "No")),
    SavedList("Chores", listOf("Dishes", "Laundry", "Vacuum", "Trash", "Bathroom")),
    SavedList("Movie", listOf("Comedy", "Thriller", "Sci-fi", "Romance", "Animated", "Horror", "Documentary")),
)

/** Whether whoever is picked goes out, and who is out already. */
@Composable
fun KnockoutRow(options: Options, accent: Accent, enabled: Boolean) {
    ListItem(
        headlineContent = { Text("Knock-out") },
        supportingContent = {
            Text(
                when {
                    !options.knockout -> "Whoever is picked can be picked again"
                    options.out.isEmpty() -> "Whoever is picked is out next time"
                    else -> "Out: ${options.out.joinToString(", ")}"
                },
                maxLines = 3, overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (options.out.isNotEmpty()) TextButton(onClick = { options.bringBack() }, enabled = enabled) { Text("Bring back") }
                Switch(
                    options.knockout,
                    { on -> options.knockout = on; if (!on) options.bringBack() },
                    enabled = enabled,
                    colors = SwitchDefaults.colors(checkedTrackColor = accent.fill(), checkedThumbColor = accent.onFill()),
                )
            }
        },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
        modifier = Modifier.clip(corner(24.dp)),
    )
}

/** Saved lists, which the wheel and Decide share, those to begin with, and saving the one that stands there. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Lists(vm: ChancesViewModel, options: Options, accent: Accent, enabled: Boolean, starters: Boolean = true, onUsed: () -> Unit) {
    var naming by rememberSaveable { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<SavedList?>(null) }
    val begin = if (starters) Starters else emptyList()
    fun use(list: SavedList) { options.use(list.options, list.weights); onUsed() }

    Text("Lists", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    if (naming) {
        var name by rememberSaveable { mutableStateOf("") }
        val taken = vm.lists.any { it.name.equals(name.trim(), ignoreCase = true) }
        fun save() { if (name.isNotBlank()) { vm.saveList(name.trim(), options.everybody, options.weights.orEmpty().toMap()); naming = false } }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                name, { name = it.take(24) }, Modifier.weight(1f),
                label = { Text(if (taken) "Name (replaces that list)" else "Name of the list") }, singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { save() }),
            )
            FilledTonalIconButton(
                onClick = { save() }, enabled = name.isNotBlank(), modifier = Modifier.size(56.dp),
                colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = accent.container(), contentColor = accent.onContainer()),
            ) { Icon(Icons.Rounded.Check, "Save the list") }
        }
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        val now = options.everybody
        if ((vm.lists + begin).none { it.options.sorted() == now.sorted() && (options.weights == null || options.weights.orEmpty().toMap() == it.weights) }) AssistChip(
            onClick = { naming = !naming }, enabled = enabled,
            label = { Text(if (naming) "Do not save" else "Save this one") },
            leadingIcon = { Icon(Icons.Rounded.BookmarkAdd, null, Modifier.size(18.dp), tint = accent.onSurface()) },
        )
        vm.lists.forEach { list ->
            SavedChip(list.name, "Delete the list ${list.name}", enabled, onDelete = { deleting = list }) { use(list) }
        }
        begin.filter { s -> vm.lists.none { it.name.equals(s.name, ignoreCase = true) } }.forEach { list ->
            AssistChip(onClick = { use(list) }, enabled = enabled, label = { Text(list.name) })
        }
    }

    deleting?.let { list ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Delete ${list.name}?") },
            text = { Text(list.options.joinToString(", "), maxLines = 4, overflow = TextOverflow.Ellipsis) },
            confirmButton = { TextButton(onClick = { vm.deleteList(list); deleting = null }) { Text("Delete") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
        )
    }
}

/** Something under a [name], to use with a touch, or to delete with a touch on its cross. */
@Composable
internal fun SavedChip(name: String, delete: String, enabled: Boolean, selected: Boolean = false, onDelete: () -> Unit, onUse: () -> Unit) {
    val touch = LocalViewConfiguration.current
    InputChip(
        selected = selected, enabled = enabled, onClick = onUse,
        label = { Text(name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        trailingIcon = {
            // Android makes small things easier to hit by reaching beyond them, and the cross would then take the touches on a short name.
            CompositionLocalProvider(LocalViewConfiguration provides remember(touch) { object : ViewConfiguration by touch { override val minimumTouchTargetSize = DpSize.Zero } }) {
                Icon(Icons.Rounded.Close, delete, Modifier.clip(CircleShape).clickable(enabled, onClick = onDelete).size(32.dp).padding(7.dp))
            }
        },
    )
}
