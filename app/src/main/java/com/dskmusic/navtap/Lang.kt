package com.dskmusic.navtap

import android.app.Application
import android.content.res.Configuration

// Only NavTap's own texts change language. A per-app locale would also change the app names the
// system returns, and those must keep matching the cards read in the recents screen.
object Lang {
    var spanish = false
        private set

    fun load(app: Application) {
        spanish = when (Settings(app).language) {
            "es" -> true
            "en" -> false
            else -> app.resources.configuration.locales[0].language == "es"
        }
    }
}

fun tr(en: String, es: String) = if (Lang.spanish) es else en

class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Lang.load(this)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        Lang.load(this)
    }
}
