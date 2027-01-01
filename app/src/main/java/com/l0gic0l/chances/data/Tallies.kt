package com.l0gic0l.chances.data

import com.l0gic0l.chances.tools.Tool

/** How often [label] came up, and which [share] of all it should have in the long run, where that is known. */
data class Tally(val label: String, val count: Int, val share: Double?)

/** Results of the same kind, such as all rolls of 2d6. */
data class TallyGroup(val title: String, val total: Int, val rows: List<Tally>)

private val OneDie = Regex("""(\d+) on a d(\d+)""")
private val MoreDice = Regex("""Total (-?\d+) \((.+)\)""")
private val Straw = Regex("""Straw (\d+) drew short""")
private val Straws = Regex("""(\d+) straws""")

/** Everything that can come up is listed up to this many; beyond it only what did. */
private const val MOST_ROWS = 20

private fun totals(roll: Roll): Map<String, Double> = roll.shares().mapKeys { "${it.key}" }

/** What came up how often in [entries], all of one tool. The kind with the most results comes first. */
fun tallies(entries: List<HistoryEntry>): List<TallyGroup> = when (entries.firstOrNull()?.tool) {
    Tool.Coin -> listOf(group("Flips", entries.map { it.result }, listOf("Heads", "Tails").associateWith { 0.5 }))
    Tool.Rps -> listOf(group("Rounds", entries.map { it.result }, listOf("You win!", "Draw", "Chance wins").associateWith { 1 / 3.0 }))
    Tool.Dice -> grouped(entries) { e ->
        MoreDice.matchEntire(e.result)?.destructured?.let { (total, text) -> Roll.parse(text)?.let { roll -> Kind("$roll") { totals(roll) } to total } }
            ?: OneDie.matchEntire(e.result)?.destructured?.let { (value, sides) -> Roll.parse("d$sides")?.let { roll -> Kind("$roll") { totals(roll) } to value } }
    }
    Tool.Straws -> grouped(entries) { e ->
        val straw = Straw.matchEntire(e.result)?.groupValues?.get(1)
        val of = Straws.matchEntire(e.detail)?.groupValues?.get(1)?.toInt()
        if (straw == null || of == null || of !in 2..100) null else Kind("$of straws") { (1..of).associate { "$it" to 1.0 / of } } to straw
    }
    // By card, as the same hand hardly ever comes twice.
    Tool.Cards -> listOf(group("Cards", entries.flatMap { cardNames(it.result) }, emptyMap()))
    null -> emptyList()
    // Of a list nobody knows any more what else stood in it.
    else -> listOf(group("Results", entries.map { it.result }, emptyMap()))
}

private class Kind(val title: String, val shares: () -> Map<String, Double>)

private fun grouped(entries: List<HistoryEntry>, read: (HistoryEntry) -> Pair<Kind, String>?): List<TallyGroup> =
    entries.mapNotNull(read).groupBy { it.first.title }.map { (title, all) -> group(title, all.map { it.second }, all.first().first.shares()) }.sortedByDescending { it.total }

private fun group(title: String, results: List<String>, shares: Map<String, Double>): TallyGroup {
    val counts = results.groupingBy { it }.eachCount()
    val rows = if (shares.isNotEmpty() && shares.size <= MOST_ROWS) shares.map { (label, share) -> Tally(label, counts[label] ?: 0, share) }
        else counts.entries.sortedByDescending { it.value }.take(MOST_ROWS).map { Tally(it.key, it.value, shares[it.key]) }
    return TallyGroup(title, results.size, rows)
}
