package com.l0gic0l.chances.data

import android.content.SharedPreferences
import androidx.core.content.edit
import com.l0gic0l.chances.tools.Tool
import org.json.JSONArray
import org.json.JSONObject

/** A list of options under a name, for the wheel and Decide alike. */
data class SavedList(val name: String, val options: List<String>, val weights: Map<String, Int> = emptyMap())

/** As many options as the wheel can show and still be read. */
const val MOST_OPTIONS = 24

/** As many answers as an oracle can know, and as long as one can be to be read in its window. */
const val MOST_ANSWERS = 24
const val LONGEST_ANSWER = 24

/** How many times as big as the others a slice can be. */
const val MOST_WEIGHT = 5

/** How many results the history holds. */
const val MOST_HISTORY = 500

/**
 * Keeps what was entered and what came out when the app is closed. Anything it cannot read, as from a later version,
 * is left out, and the rest is read all the same.
 */
class KeptStore(private val file: SharedPreferences) {
    fun history(): List<HistoryEntry> = objects(HISTORY).mapNotNull { o ->
        val tool = Tool.byId(o.optString("tool")) ?: return@mapNotNull null
        HistoryEntry(0, tool, o.optString("result"), o.optString("detail"), o.optLong("time"))
    }

    fun saveHistory(text: String) = file.edit { putString(HISTORY, text) }

    fun lists(): List<SavedList> = lists(LISTS)

    fun saveLists(lists: List<SavedList>) = save(LISTS, lists)

    /** Oracles are lists too, of their answers. */
    fun oracles(): List<SavedList> = lists(ORACLES)

    fun saveOracles(oracles: List<SavedList>) = save(ORACLES, oracles)

    private fun lists(key: String): List<SavedList> = objects(key).map { o ->
        val options = o.optJSONArray("options").strings()
        SavedList(o.optString("name"), options, o.optJSONObject("weights").weights(options))
    }.filter { it.name.isNotBlank() && it.options.size >= 2 }

    private fun save(key: String, lists: List<SavedList>) = file.edit {
        putString(key, JSONArray(lists.map { JSONObject().put("name", it.name).put("options", JSONArray(it.options)).put("weights", JSONObject(it.weights)) }).toString())
    }

    fun rolls(): List<SavedRoll> = objects(ROLLS).mapNotNull { o ->
        val name = o.optString("name").ifBlank { return@mapNotNull null }
        Roll.parse(o.optString("roll"))?.let { SavedRoll(name, it) }
    }

    fun saveRolls(rolls: List<SavedRoll>) = file.edit {
        putString(ROLLS, JSONArray(rolls.map { JSONObject().put("name", it.name).put("roll", "${it.roll}") }).toString())
    }

    fun tools(): JSONObject = runCatching { JSONObject(file.getString(TOOLS, null) ?: "{}") }.getOrDefault(JSONObject())

    fun saveTools(text: String) = file.edit { putString(TOOLS, text) }

    private fun objects(key: String): List<JSONObject> = runCatching {
        val all = JSONArray(file.getString(key, null) ?: "[]")
        (0 until all.length()).mapNotNull { all.optJSONObject(it) }
    }.getOrDefault(emptyList())

    companion object {
        private const val HISTORY = "kept_history"
        private const val LISTS = "kept_lists"
        private const val ORACLES = "kept_oracles"
        private const val ROLLS = "kept_rolls"
        private const val TOOLS = "kept_tools"

        fun historyText(history: List<HistoryEntry>): String = JSONArray(
            history.map { JSONObject().put("tool", it.tool.id).put("result", it.result).put("detail", it.detail).put("time", it.time) },
        ).toString()
    }
}

private fun JSONArray?.strings(): List<String> = if (this == null) emptyList() else (0 until length()).map { optString(it) }.filter { it.isNotBlank() }

private fun JSONObject?.weights(options: List<String>): Map<String, Int> =
    if (this == null) emptyMap() else options.associateWith { optInt(it) }.filterValues { it in 2..MOST_WEIGHT }

private fun JSONArray?.longs(): List<Long> = if (this == null) emptyList() else (0 until length()).map { optLong(it) }

/** Everything that stands in the tools, as text. What is only shown for a moment, such as the last result, is not part of it. */
internal fun ChancesViewModel.toolsText(): String = JSONObject()
    .put("coin", JSONObject().put("heads", coin.heads).put("tails", coin.tails).put("streak", coin.streak).put("up", coin.headsUp))
    .put("dice", JSONObject().put("roll", "${dice.roll}").put("values", JSONArray(dice.values.toList())))
    .put("straws", JSONObject().put("count", straws.count))
    .put("wheel", options(wheel.entries, wheel.out, wheel.knockout).put("weights", JSONObject(wheel.weights.toMap())))
    .put("picker", options(picker.entries, picker.out, picker.knockout))
    .put("teams", options(teams.entries, teams.out, false).put("count", teams.count).put("dealt", JSONArray(teams.dealt.flatMap { listOf(it.first, it.second) })))
    .put("cards", JSONObject().put("drawn", JSONArray(cards.drawn.map { it.number })).put("deck", JSONArray(cards.deck.map { it.number })).put("hand", cards.hand).put("latest", cards.latest))
    .put("number", JSONObject().put("min", number.min).put("max", number.max).put("noRepeats", number.noRepeats).put("used", JSONArray(number.used.toList())))
    .put("oracle", JSONObject().put("own", oracle.own ?: ""))
    .put("rps", JSONObject().put("you", rps.you).put("chance", rps.chance).put("draws", rps.draws))
    .toString()

private fun options(entries: List<String>, out: List<String>, knockout: Boolean) =
    JSONObject().put("options", JSONArray(entries.toList())).put("out", JSONArray(out.toList())).put("knockout", knockout)

/** Puts back what [toolsText] wrote. A tool of which nothing sensible is left stays as it is when new. */
internal fun ChancesViewModel.restoreTools(all: JSONObject) {
    all.optJSONObject("coin")?.let {
        coin.heads = it.optInt("heads"); coin.tails = it.optInt("tails"); coin.streak = it.optInt("streak"); coin.headsUp = it.optBoolean("up", true)
    }
    all.optJSONObject("dice")?.let { o ->
        val values = o.optJSONArray("values").longs().map { it.toInt() }
        // Up to 1.6 all dice had the same number of sides.
        val roll = Roll.parse(o.optString("roll").ifEmpty { "${values.size}d${o.optInt("sides")}" })
        if (roll != null && values.size == roll.sides.size && values.zip(roll.sides).all { (v, sides) -> v in 1..sides }) {
            dice.take(roll)
            dice.values.clear(); dice.values.addAll(values)
        }
    }
    all.optJSONObject("straws")?.optInt("count")?.takeIf { it in 2..10 }?.let { straws.deal(it) }
    all.optJSONObject("wheel")?.let { restoreOptions(it, wheel.entries, wheel.out); wheel.knockout = it.optBoolean("knockout"); wheel.weights.putAll(it.optJSONObject("weights").weights(wheel.everybody)) }
    all.optJSONObject("picker")?.let { restoreOptions(it, picker.entries, picker.out); picker.knockout = it.optBoolean("knockout") }
    all.optJSONObject("teams")?.let { o ->
        restoreOptions(o, teams.entries, teams.out)
        teams.count = o.optInt("count", 2)
        teams.gather()
        val dealt = o.optJSONArray("dealt").longs().map { it.toInt() }.chunked(2).filter { it.size == 2 }.map { it[0] to it[1] }
        if (dealt.map { it.first }.sorted() == teams.entries.indices.toList() && dealt.all { it.second in 0 until teams.count }) teams.dealt.addAll(dealt)
    }
    all.optJSONObject("cards")?.let { o ->
        fun cards(name: String) = o.optJSONArray(name).longs().filter { it in 0..53 }.map { PlayingCard.of(it.toInt()) }
        cards.lay(cards("deck"), cards("drawn"), o.optInt("latest", 1))
        cards.hand = o.optInt("hand", 1).coerceIn(1, MOST_CARDS)
    }
    all.optJSONObject("number")?.let {
        number.min = it.optString("min", number.min); number.max = it.optString("max", number.max); number.noRepeats = it.optBoolean("noRepeats")
        number.used.addAll(it.optJSONArray("used").longs())
    }
    all.optJSONObject("oracle")?.let { o -> oracle.choose(oracles.find { it.name == o.optString("own") }?.name) }
    all.optJSONObject("rps")?.let { rps.you = it.optInt("you"); rps.chance = it.optInt("chance"); rps.draws = it.optInt("draws") }
}

private fun restoreOptions(from: JSONObject, entries: MutableList<String>, out: MutableList<String>) {
    val options = from.optJSONArray("options").strings().take(MOST_OPTIONS)
    if (options.size < 2) return
    entries.clear(); entries.addAll(options)
    out.clear(); out.addAll(from.optJSONArray("out").strings())
}
