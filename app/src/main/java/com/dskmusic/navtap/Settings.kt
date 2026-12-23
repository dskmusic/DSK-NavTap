package com.dskmusic.navtap

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color

enum class Shape(private val en: String, private val es: String) {
    SQUARE("Square", "Cuadrado"),
    CIRCLE("Circle", "Círculo"),
    RING("Ring", "Anillo"),
    DOT("Dot", "Punto"),
    TRIANGLE("Triangle", "Triángulo");

    val label get() = tr(en, es)
}

/** User options, with their defaults in one place. */
class Settings(context: Context) {
    val prefs: SharedPreferences = context.getSharedPreferences("settings", Context.MODE_PRIVATE)

    /** "auto", "es" or "en". */
    var language
        get() = prefs.getString("language", "auto")!!
        set(value) = prefs.edit().putString("language", value).apply()

    /** "auto", "light", "dark" or "oled". */
    var theme
        get() = prefs.getString("theme", "auto")!!
        set(value) = prefs.edit().putString("theme", value).apply()

    var enabled
        get() = prefs.getBoolean(ENABLED, true)
        set(value) = prefs.edit().putBoolean(ENABLED, value).apply()

    // The recents keys carry no prefix: they predate the other zones.
    private fun key(zone: Zone, gesture: Gesture) =
        if (zone == Zone.RECENTS) gesture.name else "${zone.name}.${gesture.name}"

    fun action(zone: Zone, gesture: Gesture): String =
        prefs.getString(key(zone, gesture), null) ?: zone.default(gesture).name

    fun setAction(zone: Zone, gesture: Gesture, stored: String) =
        prefs.edit().putString(key(zone, gesture), stored).apply()

    fun zoneOn(zone: Zone) = prefs.getBoolean("zone.${zone.name}", zone == Zone.RECENTS)

    fun setZoneOn(zone: Zone, on: Boolean) = prefs.edit().putBoolean("zone.${zone.name}", on).apply()

    fun markOn(zone: Zone) = prefs.getBoolean(
        "mark.${zone.name}",
        zone == Zone.RECENTS && prefs.getBoolean("show", true),
    )

    fun setMarkOn(zone: Zone, on: Boolean) = prefs.edit().putBoolean("mark.${zone.name}", on).apply()

    var layout: Layout
        get() {
            val d = Layout.DEFAULT
            val found = Layout(
                prefs.getFloat("cx.recents", d.recents), prefs.getFloat("cx.home", d.home),
                prefs.getFloat("cx.back", d.back), prefs.getFloat("cy", d.y),
            )
            return if (onRight) found.mirrored() else found
        }
        set(value) = prefs.edit().putFloat("cx.recents", value.recents)
            .putFloat("cx.home", value.home).putFloat("cx.back", value.back)
            .putFloat("cy", value.y).putBoolean(ON_RIGHT, false).apply()

    fun resetLayout() {
        val edit = prefs.edit()
        listOf("cx.recents", "cx.home", "cx.back", "cy", ON_RIGHT, OFFSET_X, OFFSET_Y).forEach { edit.remove(it) }
        Zone.entries.forEach { edit.remove("$OFFSET_X.${it.name}").remove("$OFFSET_Y.${it.name}") }
        edit.apply()
    }

    val onRight get() = prefs.getBoolean(ON_RIGHT, false)
    // Each zone may override the general look; a null zone reads or writes the general one.
    private fun keyFor(key: String, zone: Zone?) =
        if (zone != null && prefs.contains("$key.${zone.name}")) "$key.${zone.name}" else key

    fun color(zone: Zone?) = prefs.getInt(
        keyFor(COLOR, zone),
        Color.rgb(prefs.getInt("red", 255), prefs.getInt("green", 0), prefs.getInt("blue", 0)),
    )

    fun shape(zone: Zone?) =
        Shape.entries[prefs.getInt(keyFor(SHAPE, zone), 0).coerceIn(0, Shape.entries.lastIndex)]

    fun opacity(zone: Zone?) = prefs.getInt(keyFor(OPACITY, zone), 60) // percent

    fun markDp(zone: Zone?) = prefs.getInt(keyFor(SIZE, zone), 15)

    /** Screen pixels from the icon centre: the general move for null, the extra one for a zone. */
    fun offset(key: String, zone: Zone?) =
        prefs.getInt(if (zone == null) key else "$key.${zone.name}", 0)

    /** A general look replaces the per-zone ones; general moves add up with them instead. */
    fun putLook(key: String, zone: Zone?, value: Int) {
        val edit = prefs.edit()
        if (zone != null) edit.putInt("$key.${zone.name}", value)
        else {
            edit.putInt(key, value)
            if (key != OFFSET_X && key != OFFSET_Y) Zone.entries.forEach { edit.remove("$key.${it.name}") }
        }
        edit.apply()
    }

    fun clearLook(zone: Zone) {
        val edit = prefs.edit()
        listOf(COLOR, SHAPE, OPACITY, SIZE, OFFSET_X, OFFSET_Y).forEach { edit.remove("$it.${zone.name}") }
        edit.apply()
    }

    val doubleTapMs get() = prefs.getInt(DOUBLE_TAP, 180)
    val longPressMs get() = prefs.getInt(LONG_PRESS_MS, 400)

    companion object {
        const val ENABLED = "enabled"
        const val ON_RIGHT = "onRight"
        const val COLOR = "color"
        const val SHAPE = "shape"
        const val OPACITY = "opacity"
        const val SIZE = "size"
        const val OFFSET_X = "offsetXpx"
        const val OFFSET_Y = "offsetYpx"
        const val DOUBLE_TAP = "doubleTap"
        const val LONG_PRESS_MS = "longPressMs"
    }
}
