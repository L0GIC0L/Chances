package com.l0gic0l.chances

import android.app.Application
import android.content.Intent
import android.os.Looper
import android.service.quicksettings.Tile
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import com.l0gic0l.chances.data.ChancesViewModel
import com.l0gic0l.chances.tile.CoinTile
import com.l0gic0l.chances.tools.Tool
import java.time.Duration
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.xmlpull.v1.XmlPullParser

@RunWith(RobolectricTestRunner::class)
class ShortcutTest {
    private val app: Application = ApplicationProvider.getApplicationContext()

    /** Every shortcut on the icon names a tool, and an activity that takes it. */
    @Test
    fun theShortcutsLeadSomewhere() {
        val ns = "http://schemas.android.com/apk/res/android"
        val tools = mutableListOf<String>()
        app.resources.getXml(R.xml.shortcuts).use { x ->
            while (x.next() != XmlPullParser.END_DOCUMENT) if (x.eventType == XmlPullParser.START_TAG) when (x.name) {
                "intent" -> {
                    assertEquals(MainActivity.GO, x.getAttributeValue(ns, "action"))
                    assertEquals(app.packageName, x.getAttributeValue(ns, "targetPackage"))
                    assertEquals(MainActivity::class.java.name, x.getAttributeValue(ns, "targetClass"))
                }
                "extra" -> tools += x.getAttributeValue(ns, "value")
            }
        }
        assertEquals(listOf(Tool.Coin, Tool.Dice, Tool.Wheel, Tool.Number), tools.map { Tool.byId(it) })
    }

    @Test
    fun theActivityTakesTheTool() {
        val opened = Robolectric.buildActivity(MainActivity::class.java, Intent(MainActivity.GO).putExtra("tool", "dice")).create()
        fun model() = ViewModelProvider(opened.get())[ChancesViewModel::class.java]
        assertEquals(Tool.Dice, model().asked)
        opened.newIntent(Intent(MainActivity.GO).putExtra("tool", "coin"))
        assertEquals(Tool.Coin, model().asked)
        model().asked = null
        opened.newIntent(Intent(Intent.ACTION_MAIN))
        opened.newIntent(Intent(MainActivity.GO).putExtra("tool", "nonsense"))
        assertNull(model().asked)
        opened.destroy()
    }

    @Test
    fun theTileFlipsWithoutTheApp() {
        val service = Robolectric.setupService(CoinTile::class.java)
        service.onStartListening()
        val tile = service.qsTile
        assertEquals("Flip a coin", tile.label.toString())
        val seen = (1..40).map {
            service.onClick(); service.onClick()
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
            assertEquals(Tile.STATE_ACTIVE, tile.state)
            tile.label.toString()
        }
        assertTrue(seen.toSet() == setOf("Heads", "Tails"))
        service.onStopListening(); service.onStartListening()
        assertEquals("Flip a coin", tile.label.toString())
    }
}
