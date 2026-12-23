package com.dskmusic.navtap

import android.content.Context
import android.content.res.Configuration

/** Colours of the settings screens. */
data class Palette(
    val dark: Boolean,
    val background: Int,
    val card: Int,
    val text: Int,
    val secondary: Int,
    val note: Int,
    val ok: Int,
    val warn: Int,
    val error: Int,
) {
    companion object {
        private fun rgb(value: Long) = (0xFF000000 or value).toInt()

        private val DARK = Palette(
            true, rgb(0x101218), rgb(0x20232E), rgb(0xFFFFFF), rgb(0x96A0B9), rgb(0x888888),
            rgb(0x64DC78), rgb(0xFFEB3B), rgb(0xFF6E6E),
        )
        private val OLED = DARK.copy(background = rgb(0x000000), card = rgb(0x0F1014))
        private val LIGHT = Palette(
            false, rgb(0xF2F3F7), rgb(0xFFFFFF), rgb(0x15171E), rgb(0x525A70), rgb(0x6B6F7A),
            rgb(0x1B7F35), rgb(0x8A6100), rgb(0xC62828),
        )

        /** [theme] is "auto", "light", "dark" or "oled". */
        fun of(context: Context, theme: String) = when (theme) {
            "light" -> LIGHT
            "dark" -> DARK
            "oled" -> OLED
            else -> {
                val night = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
                if (night == Configuration.UI_MODE_NIGHT_YES) DARK else LIGHT
            }
        }
    }
}
