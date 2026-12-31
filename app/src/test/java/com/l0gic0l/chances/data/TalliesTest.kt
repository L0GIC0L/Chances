package com.l0gic0l.chances.data

import com.l0gic0l.chances.tools.Tool
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TalliesTest {
    private fun all(tool: Tool, vararg results: String, detail: String = "") = results.map { HistoryEntry(0, tool, it, detail, 0) }

    @Test
    fun aCoinShouldLandHalfTheTime() {
        val g = tallies(all(Tool.Coin, "Heads", "Heads", "Tails")).single()
        assertEquals(listOf(Tally("Heads", 2, 0.5), Tally("Tails", 1, 0.5)), g.rows)
        assertEquals(1, tallies(all(Tool.Coin, "Heads")).single().rows.last().run { count + 1 })
    }

    @Test
    fun rollsOfTheSameDiceBelongTogether() {
        val groups = tallies(all(Tool.Dice, "Total 7 (2d6)", "Total 7 (2d6)", "4 on a d6", "Total 12 (2d6)", "77 on a d100", "nonsense"))
        assertEquals(listOf("2d6" to 3, "d6" to 1, "d100" to 1), groups.map { it.title to it.total })
        assertEquals((2..12).map { "$it" }, groups[0].rows.map { it.label })
        assertEquals(2, groups[0].rows[5].count); assertEquals(6 / 36.0, groups[0].rows[5].share!!, 1e-9)
        assertEquals("only what came up of a hundred", listOf("77"), groups[2].rows.map { it.label })
        assertEquals(0.01, groups[2].rows[0].share!!, 1e-9)
        val best = tallies(all(Tool.Dice, "Total 20 (2d20kh1)", "Total -1 (d4-2)", "Total 9 (2d6")).associateBy { it.title }
        assertEquals(setOf("2d20kh1", "d4-2"), best.keys)
        assertEquals(39 / 400.0, best.getValue("2d20kh1").rows.last().share!!, 1e-9)
        assertEquals(listOf("-1", "0", "1", "2"), best.getValue("d4-2").rows.map { it.label })
    }

    @Test
    fun totalsAddUp() {
        for (text in listOf("d2", "3d6", "6d100", "12d100kl5", "2d20kh1+3d4-2")) assertEquals(text, 1.0, Roll.parse(text)!!.shares().values.sum(), 1e-9)
    }

    @Test
    fun strawsAndNames() {
        val straws = tallies(all(Tool.Straws, "Straw 2 drew short", detail = "4 straws")).single()
        assertEquals("4 straws", straws.title); assertEquals(4, straws.rows.size); assertEquals(0.25, straws.rows[1].share!!, 1e-9)
        val wheel = tallies(all(Tool.Wheel, "Pizza", "Curry", "Curry")).single()
        assertEquals(listOf(Tally("Curry", 2, null), Tally("Pizza", 1, null)), wheel.rows)
        assertTrue(tallies(emptyList()).isEmpty())
    }

    @Test
    fun teamsAreFair() {
        val larger = IntArray(3)
        val pairs = IntArray(2)
        val random = Random(4)
        repeat(6_000) {
            val dealt = TeamsModel.deal(7, 3, random)
            assertEquals((0..6).toList(), dealt.map { it.first }.sorted())
            val sizes = (0..2).map { t -> dealt.count { it.second == t } }
            assertEquals(listOf(2, 2, 3), sizes.sorted())
            larger[sizes.indexOf(3)]++
            val team = dealt.toMap()
            pairs[if (team[0] == team[1]) 0 else 1]++
        }
        assertTrue("every team is the larger one as often", larger.all { it in 1_850..2_150 })
        val (cases, of) = TeamsModel.together(7, 3)
        assertEquals(10L to 42L, cases to of)
        assertEquals(cases / of.toDouble(), pairs[0] / 6_000.0, 0.03)
        assertEquals(0L, TeamsModel.together(4, 4).first)
    }
}
