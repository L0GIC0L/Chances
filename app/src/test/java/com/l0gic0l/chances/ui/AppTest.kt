package com.l0gic0l.chances.ui

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.l0gic0l.chances.data.AccentColor
import com.l0gic0l.chances.data.AppColors
import com.l0gic0l.chances.data.ChancesViewModel
import com.l0gic0l.chances.data.Corners
import com.l0gic0l.chances.data.PaletteStyle
import com.l0gic0l.chances.data.ThemeMode
import com.l0gic0l.chances.data.UiPrefs
import com.l0gic0l.chances.tools.Tool
import com.l0gic0l.chances.ui.adaptive.Fold
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** The settings, in the whole app. Leaves pictures in /screenshots, as ScreenshotTest does. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xhdpi")
class AppTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var model: ChancesViewModel

    private fun open(prefs: UiPrefs = UiPrefs(theme = ThemeMode.LIGHT, dynamicColor = false), fold: Fold = Fold()) {
        model = ChancesViewModel(compose.activity.application)
        model.changeLook { prefs }
        compose.setContent { ChancesApp(model, fold) }
        compose.waitForIdle()
    }

    /** Opens a tool that may be further down in the gallery. */
    private fun goTo(tool: String) {
        compose.onNode(hasScrollToNodeAction()).performScrollToNode(hasText(tool))
        go(tool)
    }

    private fun go(text: String) {
        compose.onAllNodesWithText(text).onFirst().performClick()
        compose.waitForIdle()
    }

    private fun picture(name: String) {
        val dir = File(System.getProperty("screenshots.dir") ?: "screenshots").apply { mkdirs() }
        val image = compose.onRoot().captureToImage().asAndroidBitmap()
        File(dir, "$name.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun tour(name: String, prefs: UiPrefs) {
        open(prefs)
        model.record(Tool.Coin, "Heads", "1 in 2 · 50.0%")
        model.record(Tool.Dice, "Total 9 (2d6)", "4 + 5")
        model.record(Tool.Wheel, "Ramen", "6 options")
        go("History")
        picture("$name-history")
        go("Settings")
        picture("$name-settings")
        go("Look")
        picture("$name-look")
    }

    @Test fun light() = tour("app-light", UiPrefs(theme = ThemeMode.LIGHT, dynamicColor = false))

    @Test fun dark() = tour("app-dark", UiPrefs(theme = ThemeMode.DARK, dynamicColor = false))

    @Test fun gold() = tour("app-gold", UiPrefs(theme = ThemeMode.DARK, colors = AppColors.NAVY_GOLD))

    @Test fun another() = tour("app-another", UiPrefs(theme = ThemeMode.DARK, dynamicColor = false, pureBlack = true, accent = AccentColor.GREEN, palette = PaletteStyle.PLAYFUL, corners = Corners.SHARP))

    @Test
    fun materialYouIsTheDefault() = assertEquals(AppColors.MATERIAL_YOU, ChancesViewModel(compose.activity.application).look.colors)

    @Test
    fun settingsChangeTheLookAndAreKept() {
        open()
        go("Settings")
        go("Look")
        compose.onNodeWithText("Dark").performScrollTo().performClick()
        compose.onNodeWithText("Navy and gold").performScrollTo().performClick()
        compose.onNodeWithText("Sharp").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(UiPrefs(theme = ThemeMode.DARK, colors = AppColors.NAVY_GOLD, dynamicColor = false, corners = Corners.SHARP), model.look)
        // As after the app was closed.
        assertEquals(model.look, ChancesViewModel(compose.activity.application).look)
    }

    @Test
    fun navyAndGoldTurnsTheOtherColorsOff() {
        open(UiPrefs(theme = ThemeMode.LIGHT, colors = AppColors.NAVY_GOLD, dynamicColor = false))
        go("Settings")
        go("Look")
        compose.onNodeWithContentDescription("Teal").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("Playful").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("Material You").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Teal").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(AccentColor.TEAL, model.look.accent)
    }

    @Test
    fun accentsWaitForDynamicColorToGoOff() {
        open(UiPrefs(theme = ThemeMode.LIGHT))
        go("Settings")
        go("Look")
        compose.onNodeWithContentDescription("Teal").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("Dynamic color").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Teal").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(AccentColor.TEAL, model.look.accent)
    }

    @Test
    fun theSearchFindsASettingAndChangesIt() {
        open()
        go("Settings")
        go("Search settings")
        compose.onNode(hasSetTextAction()).performTextInput("reduce mot")
        compose.onNodeWithText("Reduce motion").performClick()
        compose.waitForIdle()
        assertTrue(model.look.reduceMotion)
        picture("app-light-search")
    }

    @Test
    fun aToolWorksWithReduceMotion() {
        open(UiPrefs(theme = ThemeMode.LIGHT, dynamicColor = false, reduceMotion = true))
        go("Coin Toss")
        go("Flip")
        compose.waitUntil(10_000) { model.history.isNotEmpty() }
        compose.waitForIdle()
        assertEquals(1, model.coin.heads + model.coin.tails)
    }

    @Test
    fun aRollIsWrittenSavedAndThrown() {
        open(UiPrefs(theme = ThemeMode.LIGHT, dynamicColor = false, reduceMotion = true))
        go("Dice")
        val field = compose.onNode(hasSetTextAction() and hasText("Your own roll"))
        field.performScrollTo().performTextReplacement("4d6kh3+d8+")
        compose.onNodeWithText("Not a roll yet", substring = true).assertExists()
        assertEquals("an unfinished roll changes nothing", "2d6", "${model.dice.roll}")
        field.performTextReplacement("4d6kh3 + 1d8 + 2")
        compose.waitForIdle()
        assertEquals("4d6kh3+d8+2", "${model.dice.roll}"); assertEquals(5, model.dice.values.size)
        compose.onNodeWithText("Save this one").performScrollTo().performClick()
        compose.onNode(hasSetTextAction() and hasText("Name of the roll")).performScrollTo().performTextInput("Hero")
        compose.onNodeWithContentDescription("Save the roll").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Best of two d20").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals("2d20kh1", "${model.dice.roll}")
        compose.onNode(hasSetTextAction() and hasText("2d20kh1")).assertExists()
        compose.onNodeWithText("Hero").performScrollTo().performClick()
        compose.onNodeWithText("Roll").performScrollTo().performClick()
        compose.waitUntil(10_000) { model.history.isNotEmpty() }
        compose.waitForIdle()
        assertEquals("Total ${model.dice.roll.total(model.dice.values)} (4d6kh3+d8+2)", model.history[0].result)
        picture("app-light-roll")
        compose.onNodeWithText("d20").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals("the bonus stays", "5d20+2", "${model.dice.roll}")
        compose.onNodeWithContentDescription("Delete the roll Hero").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Delete").performClick()
        compose.waitForIdle()
        assertTrue(model.rolls.isEmpty())
    }

    @Test
    fun aListIsSavedOnTheWheelAndUsedInDecide() {
        open(UiPrefs(theme = ThemeMode.LIGHT, dynamicColor = false, reduceMotion = true))
        model.wheel.use(listOf("Ann", "Ben", "Cleo"))
        go("Wheel")
        compose.onNodeWithText("Save this one").performScrollTo().performClick()
        compose.onNode(hasSetTextAction() and hasText("Name of the list")).performScrollTo().performTextInput("Friends")
        compose.onNodeWithContentDescription("Save the list").performClick()
        compose.waitForIdle()
        picture("app-light-lists")
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
        goTo("Decide")
        compose.onNodeWithText("Friends").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(listOf("Ann", "Ben", "Cleo"), model.picker.entries.toList())
    }

    @Test
    fun anOracleOfOnesOwnAnswers() {
        open(UiPrefs(theme = ThemeMode.LIGHT, dynamicColor = false, reduceMotion = true))
        goTo("Oracle")
        compose.onNodeWithText("Make your own").performScrollTo().performClick()
        compose.onNode(hasSetTextAction() and hasText("Name of the oracle")).performScrollTo().performTextInput("Grandma")
        compose.onNodeWithContentDescription("Make the oracle").performClick()
        compose.waitForIdle()
        assertEquals("Grandma", model.oracle.own)
        for (answer in listOf("Eat something first", "Take a coat")) {
            compose.onNode(hasSetTextAction() and hasText("Add an answer")).performScrollTo().performTextInput(answer)
            compose.onNodeWithContentDescription("Add the answer").performClick()
            compose.waitForIdle()
        }
        for (answer in listOf("Yes", "No", "Maybe")) {
            compose.onNodeWithContentDescription("Remove the answer $answer").performScrollTo().performClick()
            compose.waitForIdle()
        }
        assertEquals(listOf("Eat something first", "Take a coat"), model.oracles.single().options)
        picture("app-light-oracle")
        compose.onNodeWithText("Ask the oracle").performScrollTo().performClick()
        compose.waitUntil(10_000) { model.history.isNotEmpty() }
        compose.waitForIdle()
        assertTrue(model.oracle.answer in model.oracles.single().options)
        assertEquals(com.l0gic0l.chances.data.odds(1, 2), model.oracle.result!!.detail)
        picture("app-light-oracle-answer")
        compose.onNodeWithText("The old one").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(null, model.oracle.own)
    }

    /** Two options may be called the same. */
    @Test
    fun decideOrdersOptionsOfTheSameName() {
        open(UiPrefs(theme = ThemeMode.LIGHT, dynamicColor = false, reduceMotion = true))
        model.picker.use(listOf("Yes", "No", "Yes", "No"))
        goTo("Decide")
        compose.onNodeWithText("Random order").performScrollTo().performClick()
        compose.waitUntil(10_000) { model.history.isNotEmpty() }
        assertEquals(4, model.picker.order.size)
    }

    @Test
    fun resetAsksFirstAndKeepsTheHistory() {
        open()
        model.record(Tool.Coin, "Heads", "")
        go("Settings")
        go("About and reset")
        go("Reset settings")
        compose.onNodeWithText("Reset").performClick()
        compose.waitForIdle()
        assertEquals(UiPrefs(), model.look)
        assertEquals(1, model.history.size)
    }

    @Test
    fun backGoesThroughSettingsToTheTools() {
        open()
        go("Settings")
        go("Motion")
        picture("app-light-motion")
        fun back() = compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }.also { compose.waitForIdle() }
        back()
        compose.onNodeWithText("Search settings").assertIsDisplayed()
        back()
        compose.onNodeWithText("Coin Toss").assertIsDisplayed()
    }

    @Test
    fun theAboutDialogOpensFromSettings() {
        open()
        go("Settings")
        go("About and reset")
        go("About Chances")
        compose.onNodeWithText("Source code").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w841dp-h701dp-xhdpi")
    fun historyKeepsClearOfAHingeInTheMiddle() {
        // 841 dp at two pixels each, with a hinge of 20 pixels.
        val hinge = Rect(831f, 0f, 851f, 1402f)
        open(fold = Fold(book = true, hinge = hinge))
        model.record(Tool.Coin, "Heads", "1 in 2")
        go("History")
        assertTrue(compose.onNodeWithText("Heads").fetchSemanticsNode().boundsInWindow.left >= hinge.right)
        picture("app-book-history")
        go("Settings")
        go("Look")
        picture("app-book-look")
    }

    @Test
    @Config(qualifiers = "w701dp-h841dp-xhdpi")
    fun settingsKeepClearOfAHingeAcross() {
        val hinge = Rect(0f, 831f, 1402f, 851f)
        open(fold = Fold(tabletop = true, hinge = hinge))
        go("Settings")
        go("Look")
        val rows = compose.onAllNodes(hasScrollAction()).fetchSemanticsNodes().maxOf { it.boundsInWindow.top }
        assertTrue("$rows", rows >= hinge.bottom)
        picture("app-tabletop-look")
    }

    @Test
    fun aShortcutOpensAToolAndSetsItGoing() {
        open(UiPrefs(theme = ThemeMode.LIGHT, dynamicColor = false, reduceMotion = true))
        go("Settings")
        for ((n, tool) in listOf(Tool.Coin, Tool.Dice, Tool.Wheel, Tool.Number).withIndex()) {
            compose.runOnUiThread { model.asked = tool }
            // The page slides in before the tool goes, so let it come to rest first.
            repeat(4) { compose.waitForIdle(); compose.mainClock.advanceTimeBy(1000) }
            compose.waitUntil("$tool went off", 15_000) { model.history.size > n }
            assertEquals(tool, model.history.first().tool)
        }
        compose.waitForIdle()
        assertEquals("each only once", 4, model.history.size)
        assertEquals(null, model.asked)
    }

    @Test
    fun aBiggerSliceCountsInTheOdds() {
        open(UiPrefs(theme = ThemeMode.LIGHT, dynamicColor = false, reduceMotion = true))
        model.wheel.use(listOf("Ann", "Ben", "Cleo"))
        go("Wheel")
        repeat(2) { compose.onNodeWithText("Ben", substring = true).performScrollTo().performClick(); compose.waitForIdle() }
        compose.onNodeWithText("Ben ×3").assertExists()
        // Decide shares the lists but not the slices, and this one is not saved yet.
        compose.onNodeWithText("Save this one").assertExists()
        compose.runOnUiThread { model.asked = Tool.Wheel }
        repeat(8) { compose.waitForIdle(); compose.mainClock.advanceTimeBy(1000) }
        compose.waitUntil("the wheel stands", 15_000) { model.wheel.result != null }
        compose.waitForIdle()
        picture("app-light-weights")
        val got = model.wheel.result!!
        assertEquals(if (got.headline == "Ben") com.l0gic0l.chances.data.odds(3, 5) else com.l0gic0l.chances.data.odds(1, 5), got.detail)
    }
}
