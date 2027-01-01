package com.l0gic0l.chances.data

import com.l0gic0l.chances.tools.Tool
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CardsTest {
    @Test
    fun everyCardComesOnceAndTheLastHandIsWhatIsLeft() {
        val m = CardsModel()
        m.reset(jokers = true); m.hand = 10
        val hands = generateSequence { m.draw().takeIf { it.isNotEmpty() } }.toList()
        assertEquals(listOf(10, 10, 10, 10, 10, 4), hands.map { it.size })
        assertEquals(54, hands.flatten().toSet().size)
        assertEquals(2, hands.flatten().count { it.joker })
        m.reset(jokers = false)
        assertEquals(52, m.deck.size); assertFalse(m.deck.any { it.joker }); assertEquals(0, m.latest)
    }

    @Test
    fun cardsKeepTheirNumbers() {
        // What 1.7 and earlier wrote has to be read the same way.
        assertEquals(PlayingCard(1, 0), PlayingCard.of(0)); assertEquals(PlayingCard(13, 3), PlayingCard.of(51))
        assertEquals((0 until 54).toList(), PlayingCard.deck(true).map { it.number })
    }

    @Test
    fun whatIsNoDeckIsNotTaken() {
        val m = CardsModel()
        val before = m.deck.toList()
        m.lay(before.drop(1), emptyList(), 0); m.lay(before + before[0], emptyList(), 0); m.lay(before + PlayingCard(0, 0), emptyList(), 0)
        assertEquals(before, m.deck.toList())
        m.lay(before.drop(2), before.take(2), 99)
        assertEquals(2, m.latest)
    }

    @Test
    fun handsAreCounted() {
        assertEquals(2_598_960L, hands(52, 5)); assertEquals(52L, hands(52, 1)); assertEquals(1L, hands(4, 4))
        assertEquals(23_930_713_170L, hands(54, 10))
    }

    @Test
    fun theTallyCountsCardsAndNotHands() {
        val ace = PlayingCard(1, 1); val ten = PlayingCard(10, 3); val joker = PlayingCard(0, 1)
        val entries = listOf(listOf(ace, ten), listOf(ace), listOf(joker, ten, ace)).map { HistoryEntry(0, Tool.Cards, it.text(), "", 0) }
        val g = tallies(entries).single()
        assertEquals(6, g.total)
        assertEquals(listOf("Ace of Hearts" to 3, "Ten of Clubs" to 2, "Red joker" to 1), g.rows.map { it.label to it.count })
        assertTrue(g.rows.all { it.share == null })
    }
}
