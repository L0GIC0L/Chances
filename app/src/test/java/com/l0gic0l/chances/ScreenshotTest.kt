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
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.l0gic0l.chances.data.ChancesViewModel
import com.l0gic0l.chances.tools.Tool
import com.l0gic0l.chances.ui.ChancesApp
import com.l0gic0l.chances.ui.ToolHost
import com.l0gic0l.chances.ui.theme.ChancesTheme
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

    protected fun show(dark: Boolean = true, content: @Composable () -> Unit) {
        rule.mainClock.autoAdvance = false
        rule.setContent { ChancesTheme(darkTheme = dark) { Surface { content() } } }
        rule.mainClock.advanceTimeBy(1200)
    }

    protected fun snap(name: String) {
        val dir = File(System.getProperty("screenshots.dir") ?: "screenshots").apply { mkdirs() }
        val bmp = rule.onRoot().captureToImage().asAndroidBitmap()
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    protected fun tool(t: Tool, prefix: String, dark: Boolean = true, action: String? = null, midMs: Long = 0) {
        show(dark) { ToolHost(t, vm, onBack = {}) }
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
    @Test fun gallery() { show { ChancesApp(vm) }; snap("phone-gallery") }
    @Test fun galleryLight() { show(dark = false) { ChancesApp(vm) }; snap("phone-gallery-light") }
    @Test fun coin() = tool(Tool.Coin, "phone", action = "Flip", midMs = 700)
    @Test fun dice() = tool(Tool.Dice, "phone", action = "Roll", midMs = 600)
    @Test fun straws() = tool(Tool.Straws, "phone", action = "Reveal all", midMs = 400)
    @Test fun wheel() = tool(Tool.Wheel, "phone", action = "Spin", midMs = 1500)
    @Test fun cards() = tool(Tool.Cards, "phone", action = "Draw", midMs = 400)
    @Test fun number() = tool(Tool.Number, "phone", action = "Draw a number", midMs = 900)
    @Test fun oracle() = tool(Tool.Oracle, "phone", action = "Ask the oracle", midMs = 1200)
    @Test fun rps() = tool(Tool.Rps, "phone", action = "Paper", midMs = 700)
    @Test fun picker() = tool(Tool.Picker, "phone", action = "Decide", midMs = 900)
    @Test fun coinLight() = tool(Tool.Coin, "phone-light", dark = false)
    @Test fun wheelLight() = tool(Tool.Wheel, "phone-light", dark = false)
    @Test fun diceLight() = tool(Tool.Dice, "phone-light", dark = false)
}

/** Pixel Fold inner screen, unfolded. */
@Config(qualifiers = "w841dp-h701dp-xhdpi")
class UnfoldedScreens : ScreenshotBase() {
    @Test fun app() { show { ChancesApp(vm) }; snap("unfolded-app") }
    @Test fun appWithTool() {
        show { ChancesApp(vm) }
        rule.onNodeWithText("Wheel").performClick()
        rule.mainClock.advanceTimeBy(1500)
        snap("unfolded-wheel")
    }
    @Test fun dice() = tool(Tool.Dice, "unfolded")
}
