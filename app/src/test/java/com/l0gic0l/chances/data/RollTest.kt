package com.l0gic0l.chances.data

import com.l0gic0l.chances.tools.sumText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RollTest {
    private fun roll(text: String) = Roll.parse(text)!!

    @Test
    fun readsWhatPlayersWrite() {
        for ((text, plain) in listOf(
            "2d6" to "2d6", "D20" to "d20", "1d20" to "d20", " 2d6 + 1d8 + 3 " to "2d6+d8+3", "4d6k3" to "4d6kh3", "4d6 best 3" to "4d6kh3",
            "2d20 worst 1" to "2d20kl1", "d%" to "d100", "3+d4-1+2" to "d4+4", "2d6kl2" to "2d6", "d8-5" to "d8-5", "2d6+2d6" to "2d6+2d6",
        )) {
            assertEquals(plain, "${roll(text)}")
            assertEquals("it can be read again", roll(text), roll(plain))
        }
        for (text in listOf("", "7", "2d", "d", "2d1", "d101", "0d6", "13d6", "7d6+6d6", "4d6kh5", "4d6kh0", "2d6d8", "-d6", "2d6+", "d6+1000", "2x6", "99999d6")) assertNull(text, Roll.parse(text))
    }

    @Test
    fun onlyTheBestOrTheWorstCount() {
        assertEquals(14 + 4 + 2, roll("4d6kh3+d8+2").total(listOf(1, 6, 5, 3, 4)))
        assertEquals("6 + 5 + 3 + 4 + 2, without 1", sumText(roll("4d6kh3+d8+2"), listOf(1, 6, 5, 3, 4)))
        assertEquals(setOf(1), roll("2d20kl1").dropped(listOf(3, 17)))
        assertEquals("of two alike one still counts", 9, roll("2d20kh1").total(listOf(9, 9)))
        assertEquals("3 \u2212 5", sumText(roll("d8-5"), listOf(3)))
    }

    /** Every way the dice can fall, counted one by one. */
    @Test
    fun oddsAreThoseOfCounting() {
        for (text in listOf("2d6", "4d6kh3", "4d6kl2", "2d20kh1", "3d4kl1+2d6-3", "5d3kh2+d10")) {
            val roll = roll(text)
            val sides = roll.sides
            val counts = mutableMapOf<Int, Int>()
            var all = 0
            val values = MutableList(sides.size) { 1 }
            while (true) {
                all++
                counts.merge(roll.total(values), 1, Int::plus)
                val i = values.indices.firstOrNull { values[it] < sides[it] } ?: break
                for (j in 0 until i) values[j] = 1
                values[i]++
            }
            val shares = roll.shares().filterValues { it > 1e-12 }
            assertEquals(text, counts.keys, shares.keys)
            for ((total, n) in counts) assertEquals("$text: $total", n / all.toDouble(), shares.getValue(total), 1e-12)
        }
        assertEquals("1 in 6 · 16.7%".takeLast(5), roll("2d6").oddsOf(7).takeLast(5))
        assertEquals("39 in 400", roll("2d20kh1").oddsOf(20).substringBefore(" ·"))
        assertEquals("about 1 in", roll("12d100").oddsOf(12).take(10))
    }
}
