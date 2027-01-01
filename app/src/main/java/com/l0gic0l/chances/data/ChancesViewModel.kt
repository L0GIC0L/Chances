package com.l0gic0l.chances.data

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.l0gic0l.chances.tools.Tool
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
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
    var roll by mutableStateOf(Roll(2, 6))
        private set
    /** What lies on the table, in the order of [Roll.sides]. */
    val values = mutableStateListOf(3, 5)

    /** Lays out the dice for [next]. What lies there already stays where it can. */
    fun take(next: Roll) {
        if (next == roll) return
        val lay = next.sides.mapIndexed { i, sides -> values.getOrNull(i)?.coerceAtMost(sides) ?: Random.nextInt(1, sides + 1) }
        roll = next
        values.clear(); values.addAll(lay)
    }

    var result by mutableStateOf<ResultInfo?>(null)
}

class StrawsModel {
    var count by mutableIntStateOf(4)
    var shortId by mutableIntStateOf(Random.nextInt(4))
    /** slots[strawId] = horizontal position of that straw. */
    val slots = mutableStateListOf(0, 1, 2, 3)
    val revealed = mutableStateListOf<Int>()

    /** [count] straws in a row, with a new short one. */
    fun deal(count: Int) {
        this.count = count
        shortId = Random.nextInt(count)
        slots.clear(); slots.addAll(0 until count)
        revealed.clear()
    }
    var result by mutableStateOf<ResultInfo?>(null)
}

/** Options of which chance picks one. */
interface Options {
    val entries: MutableList<String>
    /** Which of [entries] was picked last. */
    var winner: Int?
    /** Whoever is picked is out from the next time on, until one is left. */
    var knockout: Boolean
    /** Those who are out, in the order they went. */
    val out: MutableList<String>
    /** How many times as big the slices of some options are, by name. What is not in it counts once. Null where all are alike. */
    val weights: MutableMap<String, Int>? get() = null

    fun weight(name: String): Int = weights?.get(name) ?: 1

    /** Twice as big, three times, and so on, and after the biggest back to once. */
    fun grow(name: String) {
        val all = weights ?: return
        // Whoever goes out next still does.
        if (!knockout) winner = null
        if (weight(name) >= MOST_WEIGHT) all.remove(name) else all[name] = weight(name) + 1
    }

    fun remove(at: Int) {
        val name = entries.removeAt(at)
        winner = null
        if (name !in everybody) weights?.remove(name)
    }

    /** Before the next pick: takes the last one out or, when that would leave only one, brings everybody back. */
    fun nextRound() {
        val w = winner
        winner = null
        if (!knockout || w == null || w !in entries.indices) return
        if (entries.size > 2) out.add(entries.removeAt(w)) else bringBack()
    }

    fun bringBack() {
        winner = null
        entries.addAll(out)
        out.clear()
    }

    fun use(list: List<String>, weights: Map<String, Int> = emptyMap()) {
        winner = null
        out.clear()
        entries.clear(); entries.addAll(list.take(MOST_OPTIONS))
        this.weights?.let { all -> all.clear(); all.putAll(weights.filterKeys { name -> name in entries }) }
    }

    /** All of them, also those who are out. */
    val everybody: List<String> get() = entries + out
}

class WheelModel : Options {
    override val entries = mutableStateListOf("Pizza", "Sushi", "Tacos", "Ramen", "Curry", "Burgers")
    override val weights = mutableStateMapOf<String, Int>()
    var rotation by mutableStateOf(0f)
    override var winner by mutableStateOf<Int?>(null)
    override var knockout by mutableStateOf(false)
    override val out = mutableStateListOf<String>()
    var result by mutableStateOf<ResultInfo?>(null)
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
    /** What stands in the window, or null before the first question. */
    var answer by mutableStateOf<String?>(null)
    /** The name of the user's own oracle that answers, or null for the one that comes with the app. */
    var own by mutableStateOf<String?>(null)
        private set

    /** Lets another oracle answer, which has said nothing yet. */
    fun choose(own: String?) { if (own != this.own) { this.own = own; answer = null; result = null } }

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

class PickerModel : Options {
    override val entries = mutableStateListOf("Movie night", "Board games", "Walk in the park", "Cook something new", "Karaoke")
    override var winner by mutableStateOf<Int?>(null)
    override var knockout by mutableStateOf(false)
    override val out = mutableStateListOf<String>()
    val order = mutableStateListOf<String>()
    var result by mutableStateOf<ResultInfo?>(null)
}

/** Names that are dealt into teams. Nobody is ever out here, so [knockout] stays off. */
class TeamsModel : Options {
    override val entries = mutableStateListOf("Ann", "Ben", "Cleo", "Dan", "Eva", "Finn")
    override var winner by mutableStateOf<Int?>(null)
    override var knockout = false
    override val out = mutableListOf<String>()
    var count by mutableIntStateOf(2)
    /** Who has been dealt so far, in that order: the place in [entries] and the team. */
    val dealt = mutableStateListOf<Pair<Int, Int>>()
    var result by mutableStateOf<ResultInfo?>(null)

    override fun use(list: List<String>, weights: Map<String, Int>) { super.use(list, weights); gather() }

    /** Takes everybody out of their teams, of which there are never more than names. */
    fun gather() { dealt.clear(); result = null; count = count.coerceIn(2, maxOf(2, minOf(MOST_TEAMS, entries.size))) }

    fun team(n: Int): List<String> = dealt.filter { it.second == n }.map { entries[it.first] }

    companion object {
        const val MOST_TEAMS = 6

        /** Everybody once, one after the other. Sizes differ by one at most, and chance decides which teams are the larger ones. */
        fun deal(names: Int, teams: Int, random: Random = Random): List<Pair<Int, Int>> {
            val order = (0 until teams).shuffled(random)
            return (0 until names).shuffled(random).mapIndexed { i, who -> who to order[i % teams] }
        }

        /** How likely two of [names] are to end up together, as so many cases in so many. */
        fun together(names: Int, teams: Int): Pair<Long, Long> {
            val sizes = List(teams) { names / teams + if (it < names % teams) 1 else 0 }
            return sizes.sumOf { it.toLong() * (it - 1) } to names.toLong() * (names - 1)
        }
    }
}

class ChancesViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("chances", Context.MODE_PRIVATE)

    private val lookStore = LookStore(prefs)
    private val kept = KeptStore(prefs)

    /** The look and motion chosen in Settings. */
    var look by mutableStateOf(lookStore.load())
        private set

    fun changeLook(change: UiPrefs.() -> UiPrefs) {
        look = look.change()
        lookStore.save(look)
    }

    /** The tool that a shortcut asks for, until it has been set going. */
    var asked by mutableStateOf<Tool?>(null)

    val history = mutableStateListOf<HistoryEntry>()
    private var nextId = 0L

    fun record(tool: Tool, result: String, detail: String) {
        history.add(0, HistoryEntry(nextId++, tool, result, detail, System.currentTimeMillis()))
        if (history.size > MOST_HISTORY) history.removeAt(history.lastIndex)
    }

    /** Clears the results of [only], or all of them. */
    fun clearHistory(only: Tool? = null) { history.removeAll { only == null || it.tool == only } }

    /** Lists the user has saved, in the order of their names. */
    val lists = mutableStateListOf<SavedList>()

    /** Saves [options] as [name], in place of a list that has the name already. */
    fun saveList(name: String, options: List<String>, weights: Map<String, Int> = emptyMap()) {
        lists.removeAll { it.name.equals(name, ignoreCase = true) }
        lists.add(SavedList(name, options.toList(), weights))
        lists.sortBy { it.name.lowercase() }
        kept.saveLists(lists)
    }

    fun deleteList(list: SavedList) {
        lists.remove(list)
        kept.saveLists(lists)
    }

    /** Oracles the user has made, each a list of answers, in the order of their names. */
    val oracles = mutableStateListOf<SavedList>()

    /** Saves an oracle that gives [answers] as [name], in place of one that has the name already. */
    fun saveOracle(name: String, answers: List<String>) {
        val old = oracles.filter { it.name.equals(name, ignoreCase = true) }
        oracles.removeAll(old)
        oracles.add(SavedList(name, answers.toList()))
        oracles.sortBy { it.name.lowercase() }
        if (old.any { it.name == oracle.own }) oracle.choose(name)
        kept.saveOracles(oracles)
    }

    fun deleteOracle(gone: SavedList) {
        oracles.remove(gone)
        if (oracle.own == gone.name) oracle.choose(null)
        kept.saveOracles(oracles)
    }

    /** Rolls the user has saved, in the order of their names. */
    val rolls = mutableStateListOf<SavedRoll>()

    /** Saves [roll] as [name], in place of one that has the name already. */
    fun saveRoll(name: String, roll: Roll) {
        rolls.removeAll { it.name.equals(name, ignoreCase = true) }
        rolls.add(SavedRoll(name, roll))
        rolls.sortBy { it.name.lowercase() }
        kept.saveRolls(rolls)
    }

    fun deleteRoll(roll: SavedRoll) {
        rolls.remove(roll)
        kept.saveRolls(rolls)
    }

    val coin = CoinModel()
    val dice = DiceModel()
    val straws = StrawsModel()
    val wheel = WheelModel()
    val cards = CardsModel()
    val number = NumberModel()
    val oracle = OracleModel()
    val rps = RpsModel()
    val picker = PickerModel()
    val teams = TeamsModel()

    init {
        kept.history().take(MOST_HISTORY).forEach { history.add(it.copy(id = nextId++)) }
        lists.addAll(kept.lists())
        rolls.addAll(kept.rolls())
        oracles.addAll(kept.oracles())
        restoreTools(kept.tools())
        // Whatever changes is on the disk a moment later. A wheel that spins or a name that is typed is not written at every step.
        viewModelScope.launch { snapshotFlow { KeptStore.historyText(history) }.drop(1).collectLatest { delay(SETTLED); kept.saveHistory(it) } }
        viewModelScope.launch { snapshotFlow { toolsText() }.drop(1).collectLatest { delay(SETTLED); kept.saveTools(it) } }
    }

    /** Writes everything now, as the app may not come back. */
    fun keep() {
        kept.saveHistory(KeptStore.historyText(history))
        kept.saveTools(toolsText())
    }

    private companion object {
        const val SETTLED = 400L
    }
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
