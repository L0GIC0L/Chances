package com.l0gic0l.chances.data

import android.app.Application
import android.content.Context
import android.os.Looper
import androidx.compose.runtime.snapshots.Snapshot
import androidx.core.content.edit
import androidx.test.core.app.ApplicationProvider
import com.l0gic0l.chances.tools.Tool
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import java.time.Duration

/** What is still there after the app was closed. */
@RunWith(RobolectricTestRunner::class)
class KeptTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()
    private val vm by lazy { ChancesViewModel(app) }

    @Test
    fun everythingComesBack() {
        vm.record(Tool.Coin, "Heads", "1 in 2")
        vm.record(Tool.Dice, "Total 9 (2d6)", "4 + 5")
        vm.coin.heads = 3; vm.coin.tails = 1; vm.coin.streak = 2; vm.coin.headsUp = false
        vm.dice.take(Roll.parse("2d20+d8-1")!!); vm.saveRoll("Fireball", Roll(8, 6)); vm.dice.values.clear(); vm.dice.values.addAll(listOf(20, 1, 7))
        vm.straws.deal(7)
        vm.wheel.use(listOf("Ann", "Ben", "Cleo")); vm.wheel.knockout = true; vm.wheel.winner = 1; vm.wheel.nextRound()
        vm.picker.use(listOf("Yes", "No"))
        vm.cards.reset(jokers = true); vm.cards.hand = 3
        val hand = vm.cards.draw()
        val deck = vm.cards.deck.toList()
        vm.number.max = "49"; vm.number.noRepeats = true; vm.number.used.addAll(listOf(7L, 13L))
        vm.rps.you = 4
        vm.teams.use(listOf("Ann", "Ben", "Cleo")); vm.teams.count = 3; vm.teams.dealt.addAll(listOf(2 to 0, 0 to 2, 1 to 1))
        vm.keep()

        val back = ChancesViewModel(app)
        assertEquals(listOf("Total 9 (2d6)", "Heads"), back.history.map { it.result })
        assertEquals(2, back.history.map { it.id }.toSet().size)
        assertEquals(listOf(3, 1, 2), back.coin.run { listOf(heads, tails, streak) })
        assertEquals(false, back.coin.headsUp)
        assertEquals(listOf(20, 1, 7), back.dice.values.toList())
        assertEquals("2d20+d8-1", "${back.dice.roll}"); assertEquals(listOf(SavedRoll("Fireball", Roll(8, 6))), back.rolls.toList())
        assertEquals(7, back.straws.slots.size); assertTrue(back.straws.shortId in 0..6)
        assertEquals(listOf("Ann", "Cleo"), back.wheel.entries.toList())
        assertEquals(listOf("Ben"), back.wheel.out.toList()); assertTrue(back.wheel.knockout)
        assertEquals(listOf("Yes", "No"), back.picker.entries.toList())
        assertEquals(deck, back.cards.deck.toList()); assertEquals(hand, back.cards.drawn.toList())
        assertTrue(back.cards.jokers); assertEquals(3 to 3, back.cards.hand to back.cards.latest)
        assertEquals("49", back.number.max); assertEquals(listOf(7L, 13L), back.number.used.toList())
        assertEquals(4, back.rps.you)
        assertEquals(listOf(listOf("Cleo"), listOf("Ben"), listOf("Ann")), (0..2).map { back.teams.team(it) })
    }

    @Test
    fun aChangeIsWrittenByItself() {
        vm.record(Tool.Coin, "Heads", "")
        vm.wheel.entries.add("Soup")
        Snapshot.sendApplyNotifications()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(2))
        val back = ChancesViewModel(app)
        assertEquals("Heads", back.history.single().result)
        assertTrue("Soup" in back.wheel.entries)
    }

    @Test
    fun listsAreSavedOncePerNameAndCanGo() {
        vm.saveList("Friends", listOf("Ann", "Ben"))
        vm.saveList("friends", listOf("Ann", "Ben", "Cleo"))
        vm.saveList("Bars", listOf("Red", "Blue"))
        assertEquals(listOf("Bars", "friends"), ChancesViewModel(app).lists.map { it.name })
        vm.deleteList(vm.lists.first())
        assertEquals(listOf("Ann", "Ben", "Cleo"), ChancesViewModel(app).lists.single().options)
    }

    @Test
    fun oraclesAreKeptAndTheOneThatAnswersToo() {
        vm.saveOracle("Grandma", listOf("Eat first", "Ask your father"))
        vm.saveOracle("Cat", listOf("No", "Meow"))
        vm.oracle.choose("Grandma")
        vm.saveOracle("grandma", listOf("Eat first", "Ask your father", "Take a coat"))
        assertEquals("the one that answers was replaced", "grandma", vm.oracle.own)
        vm.keep()
        val back = ChancesViewModel(app)
        assertEquals(listOf("Cat", "grandma"), back.oracles.map { it.name })
        assertEquals("grandma", back.oracle.own); assertTrue(back.lists.isEmpty())
        back.deleteOracle(back.oracles.last()); back.keep()
        assertEquals(null, back.oracle.own)
        assertEquals(null, ChancesViewModel(app).oracle.own)
    }

    @Test
    fun whatCannotBeReadIsLeftOut() {
        app.getSharedPreferences("chances", Context.MODE_PRIVATE).edit {
            putString("kept_history", """[{"tool":"tarot","result":"x"},{"tool":"coin","result":"Tails","time":5}, 3]""")
            putString("kept_lists", "nonsense")
            putString("kept_tools", """{"dice":{"sides":6,"values":[9]},"cards":{"drawn":[1,1],"deck":[]},"wheel":{"options":["one"]},"straws":{"count":99}}""")
        }
        assertEquals("Tails", vm.history.single().result)
        assertTrue(vm.lists.isEmpty())
        assertEquals(2, vm.dice.values.size); assertEquals(52, vm.cards.deck.size)
        assertEquals(6, vm.wheel.entries.size); assertEquals(4, vm.straws.count)
    }

    @Test
    fun knockoutGoesOnUntilOneIsLeftAndThenAllAreBack() {
        val w = vm.wheel
        w.use(listOf("a", "b", "c")); w.knockout = true
        w.winner = 0; w.nextRound()
        assertEquals(listOf("b", "c"), w.entries.toList())
        w.winner = 1; w.nextRound()
        assertEquals(setOf("a", "b", "c"), w.entries.toSet()); assertTrue(w.out.isEmpty())
        w.knockout = false; w.winner = 0; w.nextRound()
        assertEquals(3, w.entries.size)
    }

    @Test
    fun theSizesOfTheSlicesAreKept() {
        vm.wheel.use(listOf("Ann", "Ben", "Cleo"), mapOf("Ben" to 3, "Nobody" to 2))
        assertEquals(mapOf("Ben" to 3), vm.wheel.weights.toMap())
        // Also while somebody is out.
        vm.wheel.knockout = true; vm.wheel.winner = 1; vm.wheel.nextRound()
        vm.saveList("Friends", vm.wheel.everybody, vm.wheel.weights.toMap())
        vm.keep()
        val back = ChancesViewModel(app)
        assertEquals(mapOf("Ben" to 3), back.wheel.weights.toMap())
        assertEquals(mapOf("Ben" to 3), back.lists.single().weights)
        back.wheel.use(listOf("Ann", "Cleo"))
        assertTrue(back.wheel.weights.isEmpty())
        // Decide has no slices.
        back.picker.use(back.lists.single().options, back.lists.single().weights)
        assertEquals(1, back.picker.weight("Ben"))
    }

    @Test
    fun aSliceGrowsAndStartsAgain() {
        val w = vm.wheel
        w.use(listOf("a", "b", "b"))
        assertEquals(listOf(2, 3, 4, 5, 1), (1..5).map { w.grow("b"); w.weight("b") })
        w.grow("b"); w.remove(2)
        assertEquals("the other b is still there", 2, w.weight("b"))
        w.remove(1)
        assertEquals(1, w.weight("b"))
        w.use(listOf("a", "b", "c")); w.knockout = true; w.winner = 0
        w.grow("b"); w.nextRound()
        assertEquals("who was picked still goes out", listOf("a"), w.out.toList())
    }
}
