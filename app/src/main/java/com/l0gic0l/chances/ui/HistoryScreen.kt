package com.l0gic0l.chances.ui

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.l0gic0l.chances.data.ChancesViewModel
import com.l0gic0l.chances.tools.Tool
import com.l0gic0l.chances.tools.accent
import com.l0gic0l.chances.ui.adaptive.HingeSplit
import com.l0gic0l.chances.ui.adaptive.currentFold
import com.l0gic0l.chances.ui.components.PolygonShape
import com.l0gic0l.chances.ui.components.Polygons
import com.l0gic0l.chances.ui.components.ShapeBadge
import com.l0gic0l.chances.ui.expressive.arriving
import com.l0gic0l.chances.ui.expressive.stackShape

/** Every result so far, newest first. On a foldable half open the hinge runs between the title and the results. */
@Composable
fun HistoryScreen(vm: ChancesViewModel) {
    val fold = currentFold()
    val room = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
    if (fold.halfOpen) {
        HingeSplit(fold.book, fold.hinge, room, first = { m -> Box(m) { HistoryTitle(vm) } }, second = { m -> Box(m) { HistoryResults(vm) } })
    } else {
        Column(room) {
            HistoryTitle(vm)
            HistoryResults(vm)
        }
    }
}

@Composable
private fun HistoryTitle(vm: ChancesViewModel) {
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("History", style = MaterialTheme.typography.displaySmall, modifier = Modifier.weight(1f))
        if (vm.history.isNotEmpty()) {
            IconButton(onClick = { vm.clearHistory() }) { Icon(Icons.Rounded.DeleteSweep, "Clear history") }
        }
    }
}

@Composable
private fun HistoryResults(vm: ChancesViewModel) {
    if (vm.history.isEmpty()) {
        Column(Modifier.fillMaxSize().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            ShapeBadge(Icons.Rounded.History, Tool.Coin.accent, Modifier.size(96.dp), PolygonShape(Polygons.cookie9))
            Spacer(Modifier.height(20.dp))
            Text("Nothing left to chance yet", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Text("Every flip, roll and draw shows up here.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
        return
    }
    LazyColumn(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        itemsIndexed(vm.history, key = { _, e -> e.id }) { i, e ->
            Surface(
                Modifier.fillMaxWidth().animateItem().arriving(i),
                shape = stackShape(i, vm.history.size),
                color = MaterialTheme.colorScheme.surfaceContainer,
            ) {
                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    ShapeBadge(e.tool.icon, e.tool.accent, Modifier.size(48.dp), PolygonShape(e.tool.polygon()))
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(e.result, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${e.tool.title} · ${e.detail}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(
                        DateUtils.getRelativeTimeSpanString(e.time, System.currentTimeMillis(), DateUtils.SECOND_IN_MILLIS).toString(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
