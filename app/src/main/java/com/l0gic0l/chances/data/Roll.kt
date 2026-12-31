package com.l0gic0l.chances.data

import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToLong

/** As many dice as fit on the table and can still be read. */
const val MOST_DICE = 12

/** The largest number that can be added to a roll, or taken from it. */
const val MOST_BONUS = 999

/** [count] dice with [sides], of which only the best [keep] count, or the worst if [low]. */
data class Dice(val count: Int, val sides: Int, val keep: Int = count, val low: Boolean = false) {
    override fun toString() = (if (count == 1) "" else "$count") + "d$sides" + if (keep == count) "" else (if (low) "kl" else "kh") + keep
}

/** A roll as players write it: 2d6+d8+3, or 4d6kh3 for the best three of four. */
data class Roll(val dice: List<Dice>, val bonus: Int = 0) {
    constructor(count: Int, sides: Int) : this(listOf(Dice(count, sides)))

    /** How many sides each die on the table has. */
    val sides: List<Int> get() = dice.flatMap { d -> List(d.count) { d.sides } }
    /** One kind of dice of which all count, so that there is nothing to it but how many. */
    val simple: Boolean get() = dice.size == 1 && dice[0].keep == dice[0].count
    val most: Int get() = dice.sumOf { it.keep * it.sides } + bonus

    /** Which of the [values] on the table do not count. */
    fun dropped(values: List<Int>): Set<Int> {
        var from = 0
        return dice.flatMapTo(mutableSetOf()) { d ->
            val mine = (from until from + d.count).filter { it in values.indices }
            from += d.count
            mine.sortedBy { if (d.low) values[it] else -values[it] }.drop(d.keep)
        }
    }

    fun total(values: List<Int>): Int = dropped(values).let { out -> values.filterIndexed { i, _ -> i !in out }.sum() } + bonus

    /** How likely each total is. */
    fun shares(): Map<Int, Double> {
        var all = doubleArrayOf(1.0)
        for (d in dice) {
            val one = d.shares()
            val next = DoubleArray(all.size + one.size - 1)
            for (a in all.indices) if (all[a] > 0) for (b in one.indices) next[a + b] += all[a] * one[b]
            all = next
        }
        return all.indices.filter { all[it] > 0 }.associate { it + bonus to all[it] }
    }

    /** How likely [total] is, in words. */
    fun oddsOf(total: Int): String {
        val share = shares()[total] ?: return ""
        val cases = dice.fold(1.0) { n, d -> n * d.sides.toDouble().pow(d.count) }
        // Beyond this the cases can no longer be told apart exactly.
        return if (cases < 1e12) odds((share * cases).roundToLong(), cases.toLong()) else "about 1 in %,d".format((1 / share).coerceAtMost(1e18).roundToLong())
    }

    override fun toString() = dice.joinToString("+") + if (bonus > 0) "+$bonus" else if (bonus < 0) "$bonus" else ""

    companion object {
        private val Part = Regex("""([+-]?)(?:(\d{0,3})d(\d{1,3}|%)(?:(kh|kl|k)(\d{1,3}))?|(\d{1,4}))""")

        /** Reads what a player wrote. Null if it is no roll, or one that does not fit on the table. */
        fun parse(text: String): Roll? {
            val words = text.lowercase().filterNot { it.isWhitespace() }.replace("best", "kh").replace("worst", "kl")
            val dice = mutableListOf<Dice>()
            var bonus = 0
            var at = 0
            while (at < words.length) {
                val m = Part.matchAt(words, at) ?: return null
                val (sign, count, sides, kind, keep, number) = m.destructured
                if (at > 0 && sign.isEmpty()) return null
                at = m.range.last + 1
                if (number.isNotEmpty()) { bonus += if (sign == "-") -number.toInt() else number.toInt(); continue }
                if (sign == "-") return null
                val n = if (count.isEmpty()) 1 else count.toInt()
                val s = if (sides == "%") 100 else sides.toInt()
                val k = if (keep.isEmpty()) n else keep.toInt()
                if (n < 1 || s !in 2..100 || k !in 1..n) return null
                dice += Dice(n, s, k, kind == "kl" && k < n)
            }
            return if (dice.isEmpty() || dice.sumOf { it.count } > MOST_DICE || abs(bonus) > MOST_BONUS) null else Roll(dice, bonus)
        }
    }
}

/** How likely each sum of the dice that count is, by the sum. */
private fun Dice.shares(): DoubleArray {
    // From the highest face down: how many of the dice that are left show it. The highest come first, so the first [keep] are those that count.
    var states = Array(count + 1) { DoubleArray(keep * sides + 1) }
    states[count][0] = 1.0
    for (face in sides downTo 1) {
        val next = Array(count + 1) { DoubleArray(keep * sides + 1) }
        for (left in 0..count) for (sum in states[left].indices) {
            val p = states[left][sum]
            if (p == 0.0) continue
            val room = (keep - (count - left)).coerceAtLeast(0)
            var ways = 1.0
            for (show in 0..left) {
                next[left - show][sum + minOf(show, room) * face] += p * ways * (1.0 / face).pow(show) * (1 - 1.0 / face).pow(left - show)
                ways = ways * (left - show) / (show + 1)
            }
        }
        states = next
    }
    // The worst are the best seen from the other side of the dice.
    return if (!low) states[0] else DoubleArray(keep * sides + 1) { sum -> states[0].getOrElse(keep * (sides + 1) - sum) { 0.0 } }
}

/** A roll under a name, to be thrown again. */
data class SavedRoll(val name: String, val roll: Roll)
