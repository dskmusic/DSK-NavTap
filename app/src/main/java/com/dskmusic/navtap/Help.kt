package com.dskmusic.navtap

/** Help sections as title and text. The first one is highlighted. */
fun helpSections(): List<Pair<String, String>> = listOf(
    tr("Why does this app exist?", "¿Para qué existe esta app?") to tr(
        "After updating to HyperOS 4, anyone using a third-party launcher (Nova and others) loses " +
            "the quick way to jump between their last two apps. NavTap fills that gap: double tap " +
            "the recents button and you are back in the previous app.",
        "Al actualizar a HyperOS 4, quien usa un launcher de terceros (Nova y otros) se queda sin " +
            "la forma rápida de saltar entre las dos últimas apps. NavTap cubre ese hueco: toca dos " +
            "veces el botón de multitarea y vuelves a la app anterior.",
    ),
    tr("How it works", "Cómo funciona") to tr(
        "NavTap puts invisible zones over the three navigation buttons and runs what you chose " +
            "for each gesture. It needs no root and has no Internet permission: nothing leaves your phone.",
        "NavTap pone zonas invisibles sobre los tres botones de navegación y ejecuta lo que hayas " +
            "elegido para cada gesto. No necesita root ni tiene permiso de Internet: nada sale de tu móvil.",
    ),
    tr("First steps", "Primeros pasos") to tr(
        "1. Open Permissions and fix everything in red, starting with Restricted settings.\n" +
            "2. Open General position and tap Detect automatically.\n" +
            "3. Double tap the recents button.",
        "1. Entra en Permisos y arregla todo lo que esté en rojo, empezando por Ajustes restringidos.\n" +
            "2. Entra en Posición general y pulsa Detectar automáticamente.\n" +
            "3. Toca dos veces el botón de multitarea.",
    ),
    tr("Gestures", "Gestos") to tr(
        "Out of the box, on the recents button: tap opens recents, double tap goes to the last app " +
            "and long press toggles the torch.\n\nIn Buttons and gestures you can turn on more zones " +
            "(Home, Back and the two empty ends of the bar) and give each gesture its own action. If " +
            "double and triple tap are set to None, a single tap answers at once.",
        "De fábrica, en el botón de multitarea: un toque abre recientes, doble toque va a la última " +
            "app y mantener pulsado enciende la linterna.\n\nEn Botones y gestos puedes activar más " +
            "zonas (Inicio, Atrás y los dos huecos de los extremos) y dar a cada gesto su acción. Si " +
            "doble y triple toque están en Nada, un toque responde al instante.",
    ),
    tr("The marks", "Las marcas") to tr(
        "The coloured mark shows where NavTap is active. Change its colour, shape, size and opacity " +
            "for all buttons or just one, or hide them all: gestures keep working.",
        "La marca de color indica dónde está activo NavTap. Cambia su color, forma, tamaño y " +
            "opacidad en todos los botones o en uno solo, o escóndelas todas: los gestos siguen funcionando.",
    ),
    tr("When it hides", "Cuándo se oculta") to tr(
        "In landscape, in full screen apps, on the lock screen and while an app is pinned.",
        "En horizontal, en apps a pantalla completa, en la pantalla de bloqueo y con una app fijada.",
    ),
    tr("What NavTap can see", "Qué puede ver NavTap") to tr(
        "The only screen content it reads is the recents screen, to skip apps you have closed. " +
            "It takes a screenshot only when you tap Detect automatically, looks at the navigation " +
            "bar and discards it.",
        "El único contenido de pantalla que lee es el de recientes, para saltarse las apps que has " +
            "cerrado. Solo hace una captura cuando pulsas Detectar automáticamente: mira la barra de " +
            "navegación y la descarta.",
    ),
    tr("If it stops working", "Si deja de funcionar") to tr(
        "HyperOS sometimes stops background services. Turn DSK NavTap off and on again in " +
            "Accessibility. Force stopping the app always turns that permission off.",
        "HyperOS a veces para los servicios en segundo plano. Apaga y enciende DSK NavTap en " +
            "Accesibilidad. Forzar la detención de la app siempre quita ese permiso.",
    ),
)
