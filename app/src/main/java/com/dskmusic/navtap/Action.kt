package com.dskmusic.navtap

import android.content.Context

enum class Group(private val en: String, private val es: String) {
    NAV("Navigation", "Navegación"),
    OPEN("Open", "Abrir"),
    SYSTEM("System", "Sistema"),
    MEDIA("Media", "Multimedia");

    val label get() = tr(en, es)
}

/** What a gesture can do. Stored as the enum name, or with a prefix when it needs a target. */
enum class Action(private val en: String, private val es: String, val group: Group) {
    NONE("None", "Nada", Group.NAV),
    RECENTS("Recents (multitasking)", "Recientes (multitarea)", Group.NAV),
    LAST_APP("Last app", "Última app", Group.NAV),
    HOME("Home", "Inicio", Group.NAV),
    BACK("Back", "Atrás", Group.NAV),
    SPLIT_SCREEN("Split screen", "Pantalla dividida", Group.NAV),
    OPEN_APP("Open an app…", "Abrir una app…", Group.OPEN),
    SHORTCUT("App shortcut…", "Acceso directo de una app…", Group.OPEN),
    SYSTEM_PAGE("Open a phone setting…", "Abrir un ajuste del móvil…", Group.OPEN),
    WEB("Open a website…", "Abrir una web…", Group.OPEN),
    CONTACT("Call a contact…", "Llamar a un contacto…", Group.OPEN),
    ASSISTANT("Voice assistant", "Asistente de voz", Group.OPEN),
    CAMERA("Camera", "Cámara", Group.OPEN),
    RECORDER("Voice recorder", "Grabadora", Group.OPEN),
    TIMER("Timer", "Temporizador", Group.OPEN),
    CALCULATOR("Calculator", "Calculadora", Group.OPEN),
    TORCH("Torch", "Linterna", Group.SYSTEM),
    BRIGHTNESS_UP("Brightness up", "Subir brillo", Group.SYSTEM),
    BRIGHTNESS_DOWN("Brightness down", "Bajar brillo", Group.SYSTEM),
    ROTATION("Auto-rotate on/off", "Rotación automática sí/no", Group.SYSTEM),
    DND("Do not disturb on/off", "No molestar sí/no", Group.SYSTEM),
    RINGER("Sound / vibrate / silent", "Sonido / vibración / silencio", Group.SYSTEM),
    SCREENSHOT("Screenshot", "Captura de pantalla", Group.SYSTEM),
    LOCK("Lock screen", "Bloquear pantalla", Group.SYSTEM),
    NOTIFICATIONS("Notifications", "Notificaciones", Group.SYSTEM),
    QUICK_SETTINGS("Quick settings", "Ajustes rápidos", Group.SYSTEM),
    POWER_MENU("Power menu", "Menú de apagado", Group.SYSTEM),
    VOLUME_UP("Volume up", "Subir volumen", Group.MEDIA),
    VOLUME_DOWN("Volume down", "Bajar volumen", Group.MEDIA),
    PLAY_PAUSE("Play / pause", "Reproducir / pausa", Group.MEDIA),
    NEXT_TRACK("Next track", "Siguiente canción", Group.MEDIA),
    PREVIOUS_TRACK("Previous track", "Canción anterior", Group.MEDIA),
    MUTE("Mute media", "Silenciar multimedia", Group.MEDIA);

    val label get() = tr(en, es)

    companion object {
        const val APP_PREFIX = "APP:"

        /** Followed by the label, a newline and an intent URI (shortcuts, webs, contacts). */
        const val LINK_PREFIX = "LINK:"

        fun of(stored: String): Action = when {
            stored.startsWith(APP_PREFIX) -> OPEN_APP
            stored.startsWith(LINK_PREFIX) -> SHORTCUT
            else -> entries.find { it.name == stored } ?: NONE
        }

        fun describe(context: Context, stored: String): String {
            if (stored.startsWith(LINK_PREFIX)) {
                return stored.removePrefix(LINK_PREFIX).substringBefore('\n')
            }
            if (!stored.startsWith(APP_PREFIX)) return of(stored).label
            val packages = context.packageManager
            val name = runCatching {
                packages.getApplicationInfo(stored.removePrefix(APP_PREFIX), 0).loadLabel(packages)
            }.getOrDefault(tr("app not installed", "app no instalada"))
            return tr("Open $name", "Abrir $name")
        }
    }
}

enum class Gesture(private val en: String, private val es: String) {
    TAP("Single tap", "Un toque"),
    DOUBLE_TAP("Double tap", "Doble toque"),
    TRIPLE_TAP("Triple tap", "Triple toque"),
    LONG_PRESS("Long press", "Mantener pulsado"),
    SWIPE_UP("Swipe up", "Deslizar hacia arriba");

    val label get() = tr(en, es)
}
