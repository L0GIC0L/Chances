package com.l0gic0l.chances.data

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import com.l0gic0l.chances.tools.Tool
import kotlin.random.Random

data class HistoryEntry(val id: Long, val tool: Tool, val result: String, val detail: String, val time: Long)

/** What the result card shows. [id] changes on every new result so the card re-animates. */
data class ResultInfo(val headline: String, val detail: String, val id: Long = System.nanoTime())

class CoinModel {
    var headsUp by mutableStateOf(true)
    var heads by mutableIntStateOf(0)
    var tails by mutableIntStateOf(0)
    var streak by mutableIntStateOf(0)
    var result by mutableStateOf<ResultInfo?>(null)
}

class DiceModel {
    var sides by mutableIntStateOf(6)
    var count by mutableIntStateOf(2)
    val values = mutableStateListOf(3, 5)
    var result by mutableStateOf<ResultInfo?>(null)
}

class StrawsModel {
    var count by mutableIntStateOf(4)
    var shortId by mutableIntStateOf(Random.nextInt(4))
    /** slots[strawId] = horizontal position of that straw. */
    val slots = mutableStateListOf(0, 1, 2, 3)
    val revealed = mutableStateListOf<Int>()
    var result by mutableStateOf<ResultInfo?>(null)
}

class WheelModel {
    val entries = mutableStateListOf("Pizza", "Sushi", "Tacos", "Ramen", "Curry", "Burgers")
    var rotation by mutableStateOf(0f)
    var winner by mutableStateOf<Int?>(null)
    var result by mutableStateOf<ResultInfo?>(null)
}

data class PlayingCard(val rank: Int, val suit: Int)

class CardsModel {
    val deck = mutableStateListOf<PlayingCard>().apply { addAll(freshDeck()) }
    val drawn = mutableStateListOf<PlayingCard>()
    var result by mutableStateOf<ResultInfo?>(null)

    fun reset() {
        deck.clear(); deck.addAll(freshDeck()); drawn.clear(); result = null
    }

    companion object {
        fun freshDeck(): List<PlayingCard> =
            (0 until 4).flatMap { s -> (1..13).map { PlayingCard(it, s) } }.shuffled()
    }
}

class NumberModel {
    var min by mutableStateOf("1")
    var max by mutableStateOf("100")
    var value by mutableStateOf(42L)
    var noRepeats by mutableStateOf(false)
    val used = mutableStateListOf<Long>()
    var result by mutableStateOf<ResultInfo?>(null)
}

class OracleModel {
    var question by mutableStateOf("")
    var answer by mutableIntStateOf(-1)
    var result by mutableStateOf<ResultInfo?>(null)
}

class RpsModel {
    var you by mutableIntStateOf(0)
    var chance by mutableIntStateOf(0)
    var draws by mutableIntStateOf(0)
    var yourPick by mutableIntStateOf(-1)
    var chancePick by mutableIntStateOf(-1)
    var result by mutableStateOf<ResultInfo?>(null)
}

class PickerModel {
    val entries = mutableStateListOf("Movie night", "Board games", "Walk in the park", "Cook something new", "Karaoke")
    var winner by mutableStateOf<Int?>(null)
    val order = mutableStateListOf<String>()
    var result by mutableStateOf<ResultInfo?>(null)
}

class ChancesViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("chances", Context.MODE_PRIVATE)

    private val lookStore = LookStore(prefs)

    /** The look and motion chosen in Settings. */
    var look by mutableStateOf(lookStore.load())
        private set

    fun changeLook(change: UiPrefs.() -> UiPrefs) {
        look = look.change()
        lookStore.save(look)
    }

    val history = mutableStateListOf<HistoryEntry>()
    private var nextId = 0L

    fun record(tool: Tool, result: String, detail: String) {
        history.add(0, HistoryEntry(nextId++, tool, result, detail, System.currentTimeMillis()))
        if (history.size > 200) history.removeAt(history.lastIndex)
    }

    fun clearHistory() = history.clear()

    val coin = CoinModel()
    val dice = DiceModel()
    val straws = StrawsModel()
    val wheel = WheelModel()
    val cards = CardsModel()
    val number = NumberModel()
    val oracle = OracleModel()
    val rps = RpsModel()
    val picker = PickerModel()
}

/** "1 in 6 · 16.7%" */
fun odds(favourable: Long, total: Long): String {
    if (total <= 0) return ""
    val pct = favourable * 100.0 / total
    val pctText = when {
        pct >= 10 -> "%.1f%%".format(pct)
        pct >= 0.1 -> "%.2f%%".format(pct)
        else -> "%.4f%%".format(pct)
    }
    return if (favourable == 1L) "1 in %,d · %s".format(total, pctText)
    else {
        val g = gcd(favourable, total)
        "%,d in %,d · %s".format(favourable / g, total / g, pctText)
    }
}

private tailrec fun gcd(a: Long, b: Long): Long = if (b == 0L) a else gcd(b, a % b)
