package com.dskmusic.navtap

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Nothing to do: Android restarts the accessibility service by itself. Declaring that the app
 * starts on boot is what HyperOS looks at for its autostart list.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {}
}
