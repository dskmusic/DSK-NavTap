package com.dskmusic.navtap

import android.service.quicksettings.Tile
import android.service.quicksettings.TileService

/** Quick settings tile that pauses the zone, giving the recents button back to the system. */
class PauseTile : TileService() {
    private val settings by lazy { Settings(this) }

    private fun show() {
        qsTile?.apply {
            label = "NavTap"
            state = if (settings.enabled) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            updateTile()
        }
    }

    override fun onStartListening() = show()

    override fun onClick() {
        settings.enabled = !settings.enabled
        show()
    }
}
