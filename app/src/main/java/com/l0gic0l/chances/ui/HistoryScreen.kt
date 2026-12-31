package com.l0gic0l.chances.ui

import android.text.format.DateUtils
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.l0gic0l.chances.data.ChancesViewModel
import com.l0gic0l.chances.data.HistoryEntry
import com.l0gic0l.chances.data.TallyGroup
import com.l0gic0l.chances.data.tallies
import com.l0gic0l.chances.tools.Tool
import com.l0gic0l.chances.tools.accent
import com.l0gic0l.chances.ui.adaptive.HingeSplit
import com.l0gic0l.chances.ui.adaptive.currentFold
import com.l0gic0l.chances.ui.components.PolygonShape
import com.l0gic0l.chances.ui.components.Polygons
import com.l0gic0l.chances.ui.components.ShapeBadge
import com.l0gic0l.chances.ui.components.shareText
import com.l0gic0l.chances.ui.expressive.arriving
import com.l0gic0l.chances.ui.expressive.stackShape
import com.l0gic0l.chances.ui.theme.Accent
import com.l0gic0l.chances.ui.theme.corner

/** Every result so far, newest first. On a foldable half open the hinge runs between the title and the results. */
@Composable
fun HistoryScreen(vm: ChancesViewModel) {
    val fold = currentFold()
    var picked by rememberSaveable { mutableStateOf<String?>(null) }
    // Once the results of a tool are cleared there is nothing left to narrow down to.
    val only = Tool.byId(picked)?.takeIf { t -> vm.history.any { it.tool == t } }
    val shown = if (only == null) vm.history else vm.history.filter { it.tool == only }
    val pick = { t: Tool? -> picked = t?.id }
    val room = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
    if (fold.halfOpen) {
        HingeSplit(fold.book, fold.hinge, room, first = { m -> Box(m) { HistoryTitle(vm, shown, only, pick) } }, second = { m -> Box(m) { HistoryResults(vm, shown, only) } })
    } else {
        Column(room) {
            HistoryTitle(vm, shown, only, pick)
            HistoryResults(vm, shown, only)
        }
    }
}

@Composable
private fun HistoryTitle(vm: ChancesViewModel, shown: List<HistoryEntry>, only: Tool?, onPick: (Tool?) -> Unit) = Column {
    val context = LocalContext.current
    Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("History", style = MaterialTheme.typography.displaySmall, modifier = Modifier.weight(1f))
        if (vm.history.isNotEmpty()) {
            IconButton(onClick = { context.shareText(shown.joinToString("\n") { "${DateUtils.formatDateTime(context, it.time, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_ALL)}  ${it.tool.title}: ${it.result} (${it.detail})" }) }) { Icon(Icons.Rounded.Share, "Share the history") }
            IconButton(onClick = { vm.clearHistory(only) }) { Icon(Icons.Rounded.DeleteSweep, if (only == null) "Clear history" else "Clear the results of ${only.title}") }
        }
    }
    val used = Tool.entries.filter { t -> vm.history.any { it.tool == t } }
    if (used.size > 1) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 20.dp, end = 20.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(only == null, { onPick(null) }, { Text("All") })
        used.forEach { t -> FilterChip(only == t, { onPick(if (only == t) null else t) }, { Text(t.title) }, leadingIcon = { Icon(t.icon, null, Modifier.size(18.dp)) }) }
    }
}

@Composable
private fun HistoryResults(vm: ChancesViewModel, shown: List<HistoryEntry>, only: Tool?) {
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
        val kind = only ?: shown.first().tool.takeIf { t -> shown.all { it.tool == t } }
        if (kind != null) items(tallies(shown), key = { "tally ${it.title}" }) { Tallies(it, kind.accent) }
        itemsIndexed(shown, key = { _, e -> e.id }) { i, e ->
            Surface(
                Modifier.fillMaxWidth().animateItem().arriving(i),
                shape = stackShape(i, shown.size),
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

/** How often each result came up, as a bar, against how often it should have, as a line. */
@Composable
private fun Tallies(group: TallyGroup, accent: Accent) {
    Surface(Modifier.fillMaxWidth().padding(bottom = 12.dp), shape = corner(24.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(group.title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                Text("${group.total} in all", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            val expected = group.rows.any { it.share != null }
            // The longest bar or line ends at the right edge.
            val most = group.rows.maxOf { maxOf(it.count / group.total.toDouble(), it.share ?: 0.0) }
            val line = MaterialTheme.colorScheme.onSurface
            val bar = accent.fill()
            val back = MaterialTheme.colorScheme.surfaceContainerHighest
            for (r in group.rows) {
                val share = r.count / group.total.toDouble()
                Row(
                    Modifier.clearAndSetSemantics { contentDescription = "${r.label}: ${r.count}, ${percent(share)}" + (r.share?.let { ", expected ${percent(it)}" } ?: "") },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(r.label, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.width(if (group.rows.all { it.label.length <= 3 }) 36.dp else 104.dp))
                    Canvas(Modifier.weight(1f).height(16.dp)) {
                        val round = CornerRadius(size.height / 2)
                        drawRoundRect(back, cornerRadius = round)
                        if (r.count > 0) drawRoundRect(bar, size = Size((size.width * (share / most).toFloat()).coerceAtLeast(size.height), size.height), cornerRadius = round)
                        r.share?.let { val x = (size.width * (it / most).toFloat()).coerceAtMost(size.width - 1.dp.toPx()); drawLine(line, Offset(x, 0f), Offset(x, size.height), 2.dp.toPx()) }
                    }
                    Text("${r.count} · ${percent(share)}", style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.End, modifier = Modifier.width(84.dp))
                }
            }
            if (expected) Text(
                if (group.total < 30) "The line is what chance promises in the long run. After so few it is often far off." else "The line is what chance promises in the long run.",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun percent(share: Double) = "%.0f%%".format(share * 100)
