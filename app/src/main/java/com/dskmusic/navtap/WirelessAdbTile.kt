package com.dskmusic.navtap

import android.app.PendingIntent
import android.content.Intent
import android.os.Build
import android.provider.Settings
import android.provider.Settings.Global
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import android.util.Log

/**
 * Quick settings tile for wireless debugging. Toggles it directly if this was run once from a PC:
 * adb shell pm grant com.dskmusic.navtap android.permission.WRITE_SECURE_SETTINGS
 * Without that permission it opens the system screen where the switch is.
 */
class WirelessAdbTile : TileService() {
    private fun enabled() =
        runCatching { Global.getInt(contentResolver, KEY, 0) == 1 }
            .onFailure { Log.w("NavTap", "cannot read $KEY", it) }
            .getOrDefault(false)

    private fun show(on: Boolean) {
        qsTile?.apply {
            label = tr("WiFi debugging", "Depuración WiFi")
            state = if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            updateTile()
        }
    }

    override fun onStartListening() = show(enabled())

    override fun onClick() {
        val on = !enabled()
        try {
            Global.putInt(contentResolver, KEY, if (on) 1 else 0)
            show(on)
        } catch (e: SecurityException) {
            openSettings()
        }
    }

    private fun openSettings() {
        // The extra scrolls to and highlights the wireless debugging row.
        val intent = Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS)
            .putExtra(":settings:fragment_args_key", "toggle_adb_wireless")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(
                PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE),
            )
        } else {
            @Suppress("DEPRECATION", "StartActivityAndCollapseDeprecated")
            startActivityAndCollapse(intent)
        }
    }

    private companion object { const val KEY = "adb_wifi_enabled" }
}
