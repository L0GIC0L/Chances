package com.l0gic0l.chances.tile

import android.os.Build
import android.os.Handler
import android.os.Looper
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.l0gic0l.chances.R
import kotlin.random.Random

/** A coin in the Quick Settings. It lands right there, without the app, and so it is not part of the history. */
class CoinTile : TileService() {
    private val hand = Handler(Looper.getMainLooper())
    private var flying = false

    override fun onStartListening() { if (!flying) show(null) }

    override fun onStopListening() { hand.removeCallbacksAndMessages(null); flying = false }

    override fun onClick() {
        if (flying) return
        flying = true
        show("In the air", lit = true)
        hand.postDelayed({
            flying = false
            show(if (Random.nextBoolean()) "Heads" else "Tails", lit = true)
        }, 700)
    }

    /** What the coin says stands under its name, or in place of it where Android has no second line. */
    private fun show(says: String?, lit: Boolean = false) {
        val tile = qsTile ?: return
        val name = getString(R.string.tile_coin)
        if (Build.VERSION.SDK_INT >= 29) { tile.label = says ?: name; tile.subtitle = if (says == null) null else name } else tile.label = says ?: name
        tile.contentDescription = says ?: name
        tile.state = if (lit) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
        tile.updateTile()
    }
}
