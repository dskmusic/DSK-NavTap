package com.dskmusic.navtap

/** The touch zones along the navigation bar, with what each gesture does until changed. */
enum class Zone(private val en: String, private val es: String, private val defaults: Map<Gesture, Action> = emptyMap()) {
    RECENTS(
        "Recents", "Multitarea",
        mapOf(
            Gesture.TAP to Action.RECENTS,
            Gesture.DOUBLE_TAP to Action.LAST_APP,
            Gesture.LONG_PRESS to Action.TORCH,
        ),
    ),
    // A zone over a real button swallows it, so its defaults imitate that button.
    HOME("Home", "Inicio", mapOf(Gesture.TAP to Action.HOME, Gesture.LONG_PRESS to Action.ASSISTANT)),
    BACK("Back", "Atrás", mapOf(Gesture.TAP to Action.BACK)),
    LEFT("Left gap", "Hueco izquierdo"),
    RIGHT("Right gap", "Hueco derecho");

    val label get() = tr(en, es)

    fun default(gesture: Gesture): Action = defaults[gesture] ?: Action.NONE
}
