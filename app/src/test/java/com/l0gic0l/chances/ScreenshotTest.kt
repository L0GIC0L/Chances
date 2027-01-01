package com.l0gic0l.chances

import android.app.Application
import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.l0gic0l.chances.data.AppColors
import com.l0gic0l.chances.data.ChancesViewModel
import com.l0gic0l.chances.data.PlayingCard
import com.l0gic0l.chances.data.ThemeMode
import com.l0gic0l.chances.data.UiPrefs
import com.l0gic0l.chances.tools.Tool
import com.l0gic0l.chances.ui.ChancesApp
import com.l0gic0l.chances.ui.ToolHost
import com.l0gic0l.chances.ui.theme.ChancesTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Renders the main screens (and a few mid-animation frames) to PNGs under /screenshots so the
 * layout and animations can be reviewed without a device. Run: ./gradlew :app:testDebugUnitTest
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
abstract class ScreenshotBase {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    protected val vm by lazy { ChancesViewModel(ApplicationProvider.getApplicationContext<Application>()) }

    /** The built-in colors, as the wallpaper's are not the same everywhere. */
    private fun look(dark: Boolean, colors: AppColors) =
        UiPrefs(theme = if (dark) ThemeMode.DARK else ThemeMode.LIGHT, colors = colors, dynamicColor = false)

    private fun show(content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.setContent(content)
        rule.mainClock.advanceTimeBy(1200)
    }

    protected fun openApp(dark: Boolean = true, colors: AppColors = AppColors.MATERIAL_YOU) {
        vm.changeLook { look(dark, colors) }
        show { ChancesApp(vm) }
    }

    protected fun snap(name: String) {
        val dir = File(System.getProperty("screenshots.dir") ?: "screenshots").apply { mkdirs() }
        val bmp = rule.onRoot().captureToImage().asAndroidBitmap()
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    protected fun tool(t: Tool, prefix: String, dark: Boolean = true, action: String? = null, midMs: Long = 0, colors: AppColors = AppColors.MATERIAL_YOU) {
        show { ChancesTheme(look(dark, colors)) { Surface { ToolHost(t, vm, onBack = {}) } } }
        snap("$prefix-${t.id}")
        if (action != null) {
            rule.onNode(hasText(action) and hasClickAction()).performClick()
            rule.mainClock.advanceTimeBy(midMs)
            snap("$prefix-${t.id}-mid")
            rule.mainClock.advanceTimeBy(7000)
            rule.mainClock.advanceTimeBy(500)
            snap("$prefix-${t.id}-done")
        }
    }
}

@Config(qualifiers = "w411dp-h914dp-xhdpi")
class PhoneScreens : ScreenshotBase() {
    @Test fun gallery() { openApp(); snap("phone-gallery") }
    @Test fun galleryLight() { openApp(dark = false); snap("phone-gallery-light") }
    @Test fun galleryGold() { openApp(colors = AppColors.NAVY_GOLD); snap("phone-gold-gallery") }
    @Test fun galleryGoldLight() { openApp(dark = false, colors = AppColors.NAVY_GOLD); snap("phone-gold-gallery-light") }
    @Test fun wheelGold() = tool(Tool.Wheel, "phone-gold", colors = AppColors.NAVY_GOLD)
    @Test fun cardsGold() = tool(Tool.Cards, "phone-gold", action = "Draw", midMs = 400, colors = AppColors.NAVY_GOLD)
    @Test fun oracleGold() = tool(Tool.Oracle, "phone-gold", action = "Ask the oracle", midMs = 1200, colors = AppColors.NAVY_GOLD)
    @Test fun coin() = tool(Tool.Coin, "phone", action = "Flip", midMs = 700)
    @Test fun dice() = tool(Tool.Dice, "phone", action = "Roll", midMs = 600)
    @Test fun straws() = tool(Tool.Straws, "phone", action = "Reveal all", midMs = 400)
    @Test fun wheel() = tool(Tool.Wheel, "phone", action = "Spin", midMs = 1500)
    @Test fun cards() = tool(Tool.Cards, "phone", action = "Draw", midMs = 400)
    @Test fun hand() {
        vm.cards.lay(PlayingCard.deck(true).filter { !it.joker || it.red }, listOf(PlayingCard(0, 0)), 1)
        vm.cards.hand = 5
        tool(Tool.Cards, "phone-hand", action = "Draw 5", midMs = 700)
    }
    @Test fun handOfTen() { vm.cards.hand = 10; tool(Tool.Cards, "phone-ten", dark = false, action = "Draw 10", midMs = 900) }
    @Test fun number() = tool(Tool.Number, "phone", action = "Draw a number", midMs = 900)
    @Test fun oracle() = tool(Tool.Oracle, "phone", action = "Ask the oracle", midMs = 1200)
    @Test fun rps() = tool(Tool.Rps, "phone", action = "Paper", midMs = 700)
    @Test fun picker() = tool(Tool.Picker, "phone", action = "Decide", midMs = 900)
    @Test fun teams() = tool(Tool.Teams, "phone", action = "Deal", midMs = 1100)
    @Test fun teamsLight() = tool(Tool.Teams, "phone-light", dark = false, action = "Deal", midMs = 1100)
    @Test fun historyOfOneTool() {
        listOf("7", "7", "8", "5", "12", "6", "9", "7").forEach { vm.record(Tool.Dice, "Total $it (2d6)", "a roll") }
        vm.record(Tool.Coin, "Heads", "1 in 2")
        openApp()
        rule.onNode(hasText("History") and hasClickAction()).performClick()
        rule.mainClock.advanceTimeBy(1500)
        snap("phone-history")
        rule.onNode(hasText("Dice") and hasClickAction()).performClick()
        rule.mainClock.advanceTimeBy(1500)
        snap("phone-history-dice")
        rule.onNodeWithText("8 in all").assertExists()
        rule.onNodeWithContentDescription("Clear the results of Dice").performClick()
        assertEquals(listOf(Tool.Coin), vm.history.map { it.tool })
    }
    @Test fun coinLight() = tool(Tool.Coin, "phone-light", dark = false)
    /** A tool growing out of its tile, and shrinking back into it without showing anything else on the way. */
    @Test fun diceOpensFromItsTile() {
        openApp()
        rule.onNodeWithText("Dice").performClick()
        rule.mainClock.advanceTimeBy(90)
        snap("phone-opening")
        rule.mainClock.advanceTimeBy(1500)
        snap("phone-opened")
        rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }
        rule.mainClock.advanceTimeBy(90)
        rule.onNodeWithText("Take a chance").assertDoesNotExist()
        snap("phone-closing")
        rule.mainClock.advanceTimeBy(1500)
        rule.onNodeWithText("Roll").assertDoesNotExist()
        snap("phone-closed")
    }

    @Test fun wheelLight() = tool(Tool.Wheel, "phone-light", dark = false)
    @Test fun cardsLight() = tool(Tool.Cards, "phone-light", dark = false, action = "Draw", midMs = 400)
    @Test fun diceLight() = tool(Tool.Dice, "phone-light", dark = false)
}

/** Pixel Fold inner screen, unfolded. */
@Config(qualifiers = "w841dp-h701dp-xhdpi")
class UnfoldedScreens : ScreenshotBase() {
    @Test fun app() { openApp(); snap("unfolded-app") }
    @Test fun appWithTool() {
        openApp()
        rule.onNodeWithText("Wheel").performClick()
        rule.mainClock.advanceTimeBy(1500)
        snap("unfolded-wheel")
    }
    @Test fun dice() = tool(Tool.Dice, "unfolded")
    @Test fun cards() = tool(Tool.Cards, "unfolded", action = "Draw", midMs = 400)
    @Test fun hand() { vm.cards.hand = 7; tool(Tool.Cards, "unfolded-hand", action = "Draw 7", midMs = 900) }
    @Test fun straws() = tool(Tool.Straws, "unfolded", action = "Reveal all", midMs = 400)
    @Test fun rps() = tool(Tool.Rps, "unfolded", action = "Paper", midMs = 700)
}
