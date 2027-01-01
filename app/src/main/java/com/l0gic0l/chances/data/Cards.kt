package com.l0gic0l.chances.data

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

private val SuitSigns = listOf("\u2660\uFE0E", "\u2665\uFE0E", "\u2666\uFE0E", "\u2663\uFE0E")
private val SuitNames = listOf("Spades", "Hearts", "Diamonds", "Clubs")
private val RankNames = listOf("", "Ace", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten", "Jack", "Queen", "King")

/** The most cards of one draw that still fit on the table. */
const val MOST_CARDS = 10

/** A [rank] from 1, the ace, to 13, the king. The two jokers have the rank 0, one black and one red. */
data class PlayingCard(val rank: Int, val suit: Int) {
    val joker get() = rank == 0
    val red get() = suit == 1 || suit == 2

    val rankSign get() = when (rank) { 0 -> ""; 1 -> "A"; 11 -> "J"; 12 -> "Q"; 13 -> "K"; else -> "$rank" }
    val suitSign get() = SuitSigns[suit]

    val name get() = if (joker) (if (red) "Red joker" else "Black joker") else "${RankNames[rank]} of ${SuitNames[suit]}"

    /** Short enough for ten of them in one line or two. */
    val sign get() = if (joker) name else "$rankSign$suitSign"

    /** Its place in a new deck, by which it is kept. */
    val number get() = if (joker) 52 + suit else suit * 13 + rank - 1

    companion object {
        fun of(number: Int) = if (number >= 52) PlayingCard(0, number - 52) else PlayingCard(number % 13 + 1, number / 13)

        fun deck(jokers: Boolean): List<PlayingCard> = (0 until if (jokers) 54 else 52).map(::of)
    }
}

private val Names = PlayingCard.deck(jokers = true).flatMap { listOf(it.sign to it.name, it.name to it.name) }.toMap()

/** What the history says of a draw: one card by its name, several by their signs. */
fun List<PlayingCard>.text() = singleOrNull()?.name ?: joinToString("  ") { it.sign }

/** The names of the cards in what [text] wrote. */
fun cardNames(text: String): List<String> = text.split("  ").mapNotNull { Names[it] }

/** How many different hands of [cards] a deck of [deck] can give, whatever order they come in. */
fun hands(deck: Int, cards: Int): Long = (1..cards).fold(1L) { n, i -> n * (deck - cards + i) / i }

class CardsModel {
    /** Cards in one draw. */
    var hand by mutableStateOf(1)
    var jokers by mutableStateOf(false)
        private set
    val deck = mutableStateListOf<PlayingCard>().apply { addAll(PlayingCard.deck(false).shuffled()) }
    val drawn = mutableStateListOf<PlayingCard>()

    /** How many of [drawn] came with the last draw. */
    var latest by mutableStateOf(0)
    var result by mutableStateOf<ResultInfo?>(null)

    val whole get() = deck.size + drawn.size

    /** Takes a hand off the deck, or what is left of it. */
    fun draw(): List<PlayingCard> {
        val cards = List(minOf(hand, deck.size)) { deck.removeAt(deck.lastIndex) }
        drawn.addAll(cards)
        latest = cards.size
        return cards
    }

    fun reset(jokers: Boolean = this.jokers) = lay(PlayingCard.deck(jokers).shuffled(), emptyList(), 0)

    /** Every card once, or it is no deck and everything stays as it is. */
    fun lay(deck: List<PlayingCard>, drawn: List<PlayingCard>, latest: Int) {
        val numbers = (deck + drawn).map { it.number }.sorted()
        if (numbers != (0 until 52).toList() && numbers != (0 until 54).toList()) return
        jokers = numbers.size > 52
        this.deck.clear(); this.deck.addAll(deck)
        this.drawn.clear(); this.drawn.addAll(drawn)
        this.latest = latest.coerceIn(minOf(1, drawn.size), minOf(MOST_CARDS, drawn.size))
        result = null
    }
}
