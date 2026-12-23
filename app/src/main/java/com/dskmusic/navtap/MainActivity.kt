package com.dskmusic.navtap

import android.Manifest
import android.app.Activity
import android.widget.ImageView
import android.view.Gravity
import android.graphics.Typeface
import android.view.WindowInsetsController
import android.text.method.LinkMovementMethod
import android.text.Html
import android.graphics.drawable.ColorDrawable
import android.app.AlertDialog
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS
import android.text.InputType
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import kotlin.math.abs

/** The menu and its sections: each section is this same activity with a different [PAGE]. */
class MainActivity : Activity() {
    private val settings by lazy { Settings(this) }
    private val ui by lazy { Palette.of(this, settings.theme) }
    private val dialogTheme
        get() = if (ui.dark) android.R.style.Theme_Material_Dialog_Alert
        else android.R.style.Theme_Material_Light_Dialog_Alert

    /** Language and theme this screen was built with. */
    private var builtWith = ""
    private fun lookKey() = "${Lang.spanish} ${Palette.of(this, settings.theme)}"
    private val page by lazy { intent.getStringExtra(PAGE) }
    /** Null on the general appearance page. */
    private val chosenZone by lazy { intent.getStringExtra(ZONE)?.let(Zone::valueOf) }
    private val zone get() = chosenZone ?: Zone.RECENTS
    private var preview: View? = null
    private val column by lazy {
        LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(24), dp(16), dp(32))
        }
    }

    /** The target waiting for a contact or a shortcut to be picked in another app. */
    private var picking: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        setTheme(
            if (ui.dark) android.R.style.Theme_Material_NoActionBar
            else android.R.style.Theme_Material_Light_NoActionBar,
        )
        super.onCreate(savedInstanceState)
        builtWith = lookKey()
        picking = savedInstanceState?.getString(PICKING)
        setContentView(ScrollView(this).apply {
            fitsSystemWindows = true
            setBackgroundColor(ui.background)
            addView(column)
        })
        window.setBackgroundDrawable(ColorDrawable(ui.background))
        val bars = WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
            WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
        window.insetsController?.setSystemBarsAppearance(if (ui.dark) 0 else bars, bars)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(PICKING, picking)
    }

    // Redrawn every time the screen comes back, so permissions and choices are fresh.
    override fun onResume() {
        super.onResume()
        // Language or theme changed in another page of the back stack.
        if (builtWith != lookKey()) return recreate()
        render()
        column.postDelayed(::render, 1500) // the service takes a moment to start
    }

    private fun render() {
        column.removeAllViews()
        preview = null
        when (page) {
            ZONES -> zonesPage()
            BUTTON -> buttonPage()
            MARK -> markPage()
            POSITION -> positionPage()
            PANEL -> panelPage()
            PERMISSIONS -> permissionsPage()
            OPTIONS -> optionsPage()
            HELP -> helpPage()
            ABOUT -> aboutPage()
            else -> menu()
        }
    }

    private fun complete() = permissions(this).none { it.required && it.granted == false }

    private fun menu() {
        header()
        stoppedWarning()
        if (!complete()) {
            card(tr("✘ Missing permissions", "✘ Faltan permisos"), tr("Tap here to grant them", "Toca aquí para darlos"), ui.error) { open(PERMISSIONS) }
            infoCards()
            return
        }
        toggle(tr("NavTap enabled", "NavTap activado"), settings.enabled) { settings.enabled = it }
        card(tr("Buttons and gestures", "Botones y gestos"), tr("What each zone of the bar does", "Qué hace cada zona de la barra")) { open(ZONES) }
        card(tr("Look of all marks", "Aspecto de todos"), tr("Colour, shape and size of all marks at once", "Color, forma y tamaño de todas las marcas a la vez")) { open(MARK) }
        card(tr("General position", "Posición general"), tr("Detect and move them all", "Detectar y mover todo el conjunto")) { open(POSITION) }
        card(tr("Control panel", "Panel de control"), tr("Buttons for quick settings", "Botones para los ajustes rápidos")) { open(PANEL) }
        card(tr("Permissions", "Permisos"), tr("✔ Granted", "✔ Concedidos")) { open(PERMISSIONS) }
        infoCards()
    }

    private fun infoCards() {
        card(tr("General options", "Opciones generales"), tr("Language and theme", "Idioma y tema")) { open(OPTIONS) }
    }

    /** App name with the help and about buttons on the right. */
    private fun header() = add(LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        addView(text("DSK NavTap", 26f), LinearLayout.LayoutParams(0, -2, 1f))
        fun round(symbol: String, label: String, page: String) = addView(
            text(symbol, 22f).apply {
                gravity = Gravity.CENTER
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
                background = rounded().apply { cornerRadius = dp(22).toFloat() }
                contentDescription = label
                setOnClickListener { open(page) }
            },
            LinearLayout.LayoutParams(dp(44), dp(44)).apply { leftMargin = dp(12) },
        )
        round("?", tr("Help", "Ayuda"), HELP)
        round("i", tr("About", "Acerca de"), ABOUT)
    }, 8)

    private fun choices(title: String, current: String, options: List<Pair<String, String>>, onPick: (String) -> Unit) {
        add(text(title, 15f), 16)
        options.forEach { (value, label) ->
            card((if (value == current) "● " else "○ ") + label, "") {
                onPick(value)
                Lang.load(application)
                recreate()
            }
        }
    }

    private fun optionsPage() {
        heading(tr("General options", "Opciones generales"))
        choices(
            tr("Language", "Idioma"), settings.language,
            listOf("auto" to tr("Automatic (phone language)", "Automático (el del móvil)"), "es" to "Español", "en" to "English"),
        ) { settings.language = it }
        choices(
            tr("Theme", "Tema"), settings.theme,
            listOf(
                "auto" to tr("Automatic (follows the phone)", "Automático (según el móvil)"),
                "light" to tr("Light", "Claro"),
                "dark" to tr("Dark", "Oscuro"),
                "oled" to tr("OLED (pure black)", "OLED (negro puro)"),
            ),
        ) { settings.theme = it }
    }

    private fun helpPage() {
        heading(tr("Help", "Ayuda"))
        helpSections().forEachIndexed { i, (title, body) ->
            add(LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = rounded().apply { if (i == 0) setStroke(dp(2), ui.error) }
                setPadding(dp(18), dp(14), dp(18), dp(14))
                addView(text(title, if (i == 0) 19f else 17f, if (i == 0) ui.error else ui.text))
                addView(text(body, if (i == 0) 16f else 14f, if (i == 0) ui.text else ui.secondary))
            })
        }
    }

    private fun aboutPage() {
        fun centred(view: TextView, top: Int = 6) = add(view.apply { gravity = Gravity.CENTER }, top)
        add(ImageView(this).apply {
            setImageDrawable(packageManager.getApplicationIcon(packageName))
        }, 24)
        (column.getChildAt(column.childCount - 1).layoutParams as LinearLayout.LayoutParams).apply {
            width = dp(112)
            height = dp(112)
            gravity = Gravity.CENTER_HORIZONTAL
        }
        centred(text("DSK NavTap", 30f), 16)
        val version = packageManager.getPackageInfo(packageName, 0).versionName
        centred(text(tr("Version $version", "Versión $version"), 14f, ui.secondary))
        centred(text(tr("Gestures for your navigation buttons", "Gestos para tus botones de navegación"), 16f), 12)

        // Signature card
        add(text("", 20f).apply {
            text = Html.fromHtml("Made with ❤️ by <a href=\"$WEBSITE\">DSK</a>", Html.FROM_HTML_MODE_COMPACT)
            movementMethod = LinkMovementMethod.getInstance()
            gravity = Gravity.CENTER
            background = rounded().apply { setStroke(dp(2), ui.error) }
            setPadding(dp(18), dp(20), dp(18), dp(20))
        }, 24)

        card("🌐  " + tr("DSK website", "Web de DSK"), "dskmusic.com") { web(WEBSITE) }
        card("💻  " + tr("Source code", "Código fuente"), "github.com/dskmusic/DSK-NavTap") { web(REPOSITORY) }
        card(
            "🔒  " + tr("Your privacy", "Tu privacidad"),
            tr(
                "No Internet permission, no ads, no analytics, no accounts. Nothing leaves your phone.",
                "Sin permiso de Internet, sin anuncios, sin analítica y sin cuentas. Nada sale de tu móvil.",
            ),
        ) {}
        centred(text("© 2026 DSK", 13f, ui.note), 24)
    }

    /** HyperOS may kill the service and leave the accessibility switch looking on. */
    private fun stoppedWarning() {
        val wasUsed = settings.prefs.getBoolean(WAS_RUNNING, false)
        if (NavTapService.running) {
            if (!wasUsed) settings.prefs.edit().putBoolean(WAS_RUNNING, true).apply()
        } else if (wasUsed) {
            card(
                tr("⚠ The system stopped NavTap", "⚠ El sistema ha parado NavTap"),
                tr("Tap here, then turn DSK NavTap off and on in accessibility.", "Toca aquí y apaga y enciende DSK NavTap en accesibilidad."),
                ui.error,
            ) { startActivity(Intent(ACTION_ACCESSIBILITY_SETTINGS)) }
        }
    }

    private fun zonesPage() {
        heading(tr("Buttons and gestures", "Botones y gestos"))
        Zone.entries.forEach { z ->
            val state = if (settings.zoneOn(z)) tr("On", "Activada") else tr("Off", "Desactivada")
            card(z.label, state) { open(BUTTON, z) }
        }
        pref(tr("Time between taps", "Tiempo entre toques"), Settings.DOUBLE_TAP, settings.doubleTapMs, 50, 450, " ms")
        note(tr("Below 120 ms it is hard to make the second tap in time.", "Por debajo de 120 ms es difícil llegar a tiempo al segundo toque."))
        pref(tr("Long press time", "Tiempo para mantener pulsado"), Settings.LONG_PRESS_MS, settings.longPressMs, 200, 800, " ms")
        val active = Zone.entries.filter { settings.zoneOn(it) }
        toggle(tr("Show all marks", "Mostrar todas las marcas"), active.all { settings.markOn(it) }) { on ->
            Zone.entries.forEach { settings.setMarkOn(it, on) }
        }
    }

    private fun buttonPage() {
        heading(zone.label)
        toggle(tr("Zone enabled", "Zona activada"), settings.zoneOn(zone)) {
            settings.setZoneOn(zone, it)
        }
        toggle(tr("Show its mark", "Ver su marca"), settings.markOn(zone)) { settings.setMarkOn(zone, it) }
        card(tr("Look and position of this mark", "Aspecto y posición de esta marca"), tr("Only changes this button", "Solo cambia este botón")) { open(MARK, zone) }
        if (zone == Zone.HOME || zone == Zone.BACK) {
            note(tr("With this zone on, the real button no longer gets touches: keep \"${zone.default(Gesture.TAP).label}\" assigned.", "Con la zona activada, el botón original deja de recibir toques: deja asignado \"${zone.default(Gesture.TAP).label}\"."))
        }
        Gesture.entries.forEach { gesture ->
            card(gesture.label, Action.describe(this, settings.action(zone, gesture))) { chooseAction(gesture.name, gesture.label, zone.default(gesture)) }
        }
        note(tr("If double and triple tap are set to \"None\", a single tap answers at once.", "Si doble y triple toque están en \"Nada\", un toque responde al instante."))
    }

    private fun markPage() {
        val target = chosenZone
        heading(if (target == null) tr("Look of all marks", "Aspecto de todos") else target.label)
        note(
            if (target == null) tr("What you change here applies to all marks.", "Lo que cambies aquí se aplica a todas las marcas.")
            else tr("What you change here only affects this mark.", "Lo que cambies aquí solo afecta a esta marca."),
        )
        preview = object : View(this) {
            override fun onDraw(canvas: Canvas) {
                // The recents square of the system, five times bigger, with the mark on top.
                val zoom = 5f
                val x = width / 2f
                val y = height / 2f
                val half = 23 * zoom
                val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(170, 170, 170) }
                canvas.drawRoundRect(x - half, y - half, x + half, y + half, half / 4, half / 4, paint)
                canvas.drawMark(
                    settings, target,
                    x + settings.offset(Settings.OFFSET_X, target) * zoom,
                    y + settings.offset(Settings.OFFSET_Y, target) * zoom,
                    settings.markDp(target) * resources.displayMetrics.density * zoom,
                )
            }
        }.apply { background = rounded() }
        column.addView(preview, LinearLayout.LayoutParams(-1, dp(150)).apply { topMargin = dp(12) })
        note(tr("Enlarged preview over a grey button.", "Vista ampliada sobre un botón gris."))

        add(text(tr("Colour", "Color"), 15f), 16)
        swatches(target)
        add(text(tr("Shape", "Forma"), 15f), 16)
        Shape.entries.forEach { shape ->
            val chosen = shape == settings.shape(target)
            card((if (chosen) "● " else "○ ") + shape.label, "") {
                settings.putLook(Settings.SHAPE, target, shape.ordinal)
                render()
            }
        }
        fun look(label: String, key: String, value: Int, min: Int, max: Int, unit: String) =
            slider(label, value, min, max, unit) {
                settings.putLook(key, target, it)
                preview?.invalidate()
            }
        look(tr("Size", "Tamaño"), Settings.SIZE, settings.markDp(target), 8, 47, " dp")
        look(tr("Opacity", "Opacidad"), Settings.OPACITY, settings.opacity(target), 5, 100, " %")
        if (target != null) {
            look(tr("Move sideways", "Mover a los lados"), Settings.OFFSET_X, settings.offset(Settings.OFFSET_X, target), -30, 30, " px")
            look(tr("Move up/down", "Mover arriba/abajo"), Settings.OFFSET_Y, settings.offset(Settings.OFFSET_Y, target), -20, 20, " px")
            card(tr("Match the others", "Igualar a las demás"), tr("Removes the changes of this mark only", "Quita los cambios propios de esta marca")) {
                settings.clearLook(target)
                render()
            }
        }
    }

    private fun swatches(target: Zone?) {
        val colors = listOf(
            Color.RED, Color.rgb(255, 140, 0), Color.YELLOW, Color.GREEN,
            Color.CYAN, Color.rgb(50, 120, 255), Color.MAGENTA, Color.WHITE, Color.BLACK,
        )
        fun circle(fill: GradientDrawable.() -> Unit, chosen: Boolean, onClick: () -> Unit) =
            View(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    fill()
                    // Outline always, or white and black vanish on some themes.
                    setStroke(dp(if (chosen) 3 else 1), if (chosen) ui.text else ui.note)
                }
                setOnClickListener { onClick() }
            }
        val views = colors.map { color ->
            circle({ setColor(color) }, settings.color(target) == color) {
                settings.putLook(Settings.COLOR, target, color)
                render()
            }
        } + circle({
            gradientType = GradientDrawable.SWEEP_GRADIENT
            this.colors = intArrayOf(
                Color.RED, Color.YELLOW, Color.GREEN, Color.CYAN, Color.BLUE, Color.MAGENTA, Color.RED,
            )
        }, settings.color(target) !in colors) {
            pickColor(this, dialogTheme, settings.color(target)) {
                settings.putLook(Settings.COLOR, target, it)
                render()
            }
        }
        views.chunked(5).forEach { line ->
            add(LinearLayout(this).apply {
                line.forEach {
                    addView(it, LinearLayout.LayoutParams(dp(48), dp(48)).apply { rightMargin = dp(16) })
                }
            }, 10)
        }
    }

    private fun positionPage() {
        heading(tr("Position", "Posición"))
        card(tr("Detect automatically", "Detectar automáticamente"), tr("Looks at the bottom bar once and places the zones over its buttons", "Mira la barra inferior una vez y coloca las zonas sobre sus botones")) {
            val service = NavTapService.instance
            if (service == null) toast(tr("NavTap is not running", "NavTap no está en marcha"))
            else service.detectLayout { message ->
                toast(message)
                render()
            }
        }
        card(tr("Reset", "Restablecer"), tr("Back to the factory position", "Volver a la posición de fábrica")) {
            settings.resetLayout()
            render()
        }
        toggle(tr("Recents on the right", "Multitarea a la derecha"), settings.onRight) {
            save { putBoolean(Settings.ON_RIGHT, it) }
        }
        pref(tr("Move all sideways", "Mover todas a los lados"), Settings.OFFSET_X, settings.offset(Settings.OFFSET_X, null), -30, 30, " px")
        pref(tr("Move all up/down", "Mover todas arriba/abajo"), Settings.OFFSET_Y, settings.offset(Settings.OFFSET_Y, null), -20, 20, " px")
    }

    private fun panelPage() {
        heading(tr("Control panel", "Panel de control"))
        if (Build.VERSION.SDK_INT < 33) {
            note(tr("Add them by editing the quick settings of the phone.", "Añádelos editando los ajustes rápidos del móvil."))
            return
        }
        card(tr("Add \"NavTap\"", "Añadir \"NavTap\""), tr("Pause or enable the zones", "Pausar o activar la zona")) {
            addTile(PauseTile::class.java, "NavTap", R.drawable.ic_square)
        }
        card(tr("Add \"WiFi debugging\"", "Añadir \"Depuración WiFi\""), tr("Wireless debugging", "Depuración inalámbrica")) {
            addTile(WirelessAdbTile::class.java, tr("WiFi debugging", "Depuración WiFi"), R.drawable.ic_adb)
        }
        card(tr("Add \"Developer\"", "Añadir \"Desarrollador\""), tr("Opens the developer options", "Abre las opciones de desarrollador")) {
            addTile(DevOptionsTile::class.java, tr("Developer", "Desarrollador"), R.drawable.ic_adb)
        }
    }

    private fun addTile(tile: Class<*>, label: String, icon: Int) {
        if (Build.VERSION.SDK_INT >= 33) {
            getSystemService(StatusBarManager::class.java).requestAddTileService(
                ComponentName(this, tile), label, Icon.createWithResource(this, icon), mainExecutor,
            ) {}
        }
    }

    private fun permissionsPage() {
        heading(if (complete()) tr("✔ Permissions granted", "✔ Permisos concedidos") else tr("✘ Missing permissions", "✘ Faltan permisos"))
        permissions(this).forEach { p ->
            val (mark, color) = when (p.granted) {
                true -> "✔" to ui.ok
                false -> "✘" to if (p.required) ui.error else ui.warn
                null -> "?" to ui.warn
            }
            val help = if (p.granted == true) "" else p.help
            card("$mark  ${p.name}", help, color) {
                // Some Xiaomi screens do not exist on every version: try them in order.
                p.fix.firstOrNull { runCatching { startActivity(it) }.isSuccess }
            }
        }
    }

    private fun dialog(title: String) =
        AlertDialog.Builder(this, dialogTheme).setTitle(title)

    private fun list(title: String, labels: List<String>, onPick: (Int) -> Unit) {
        dialog(title).setItems(labels.toTypedArray()) { _, i -> onPick(i) }.show()
    }

    private fun chooseAction(target: String, title: String, default: Action) {
        val groups = Action.entries.filter { it != Action.NONE }.map { it.group }.distinct()
        val top = listOf(tr("None (no action)", "Ninguna (sin acción)"), tr("Restore default (${default.label})", "Restablecer por defecto (${default.label})"))
        list(title, top + groups.map { it.label }) { g ->
            when (g) {
                0 -> assign(target, Action.NONE.name)
                1 -> picked(target, default) // asks for the permission if it needs one
                else -> {
                    val group = groups[g - top.size]
                    val actions = Action.entries.filter { it != Action.NONE && it.group == group }
                    list(group.label, actions.map { it.label }) { picked(target, actions[it]) }
                }
            }
        }
    }

    private fun stored(target: String) = settings.action(zone, Gesture.valueOf(target))

    private fun assign(target: String, stored: String) {
        settings.setAction(zone, Gesture.valueOf(target), stored)
        render()
    }

    private fun link(target: String, label: String, intent: Intent) =
        assign(target, "${Action.LINK_PREFIX}$label\n${intent.toUri(Intent.URI_INTENT_SCHEME)}")

    private fun picked(target: String, action: Action) {
        when (action) {
            Action.OPEN_APP -> chooseApp(target)
            Action.SHORTCUT -> chooseShortcut(target)
            Action.SYSTEM_PAGE -> choosePage(target)
            Action.WEB -> chooseWeb(target)
            Action.CONTACT -> {
                picking = target
                startActivityForResult(Intent(Intent.ACTION_PICK, Phone.CONTENT_URI), CONTACT)
            }
            else -> {
                assign(target, action.name)
                SystemActions.missingPermission(this, action)?.let {
                    toast(tr("Grant this permission for it to work", "Concede este permiso para que funcione"))
                    startActivity(it)
                }
            }
        }
    }

    private fun choosePage(target: String) {
        val pages = listOf(
            tr("Internet (Wi-Fi and data)", "Internet (Wi-Fi y datos)") to "android.settings.panel.action.INTERNET_CONNECTIVITY",
            "Wi-Fi" to "android.settings.WIFI_SETTINGS",
            "Bluetooth" to "android.settings.BLUETOOTH_SETTINGS",
            tr("Hotspot", "Punto de acceso") to "android.settings.TETHER_SETTINGS",
            "NFC" to "android.settings.NFC_SETTINGS",
            "VPN" to "android.settings.VPN_SETTINGS",
            tr("Airplane mode", "Modo avión") to "android.settings.AIRPLANE_MODE_SETTINGS",
            tr("Location", "Ubicación") to "android.settings.LOCATION_SOURCE_SETTINGS",
            tr("Volume", "Volumen") to "android.settings.panel.action.VOLUME",
            tr("Display", "Pantalla") to "android.settings.DISPLAY_SETTINGS",
            tr("Battery saver", "Ahorro de batería") to "android.settings.BATTERY_SAVER_SETTINGS",
            tr("Apps", "Aplicaciones") to "android.settings.APPLICATION_SETTINGS",
            tr("Developer options", "Opciones de desarrollador") to "android.settings.APPLICATION_DEVELOPMENT_SETTINGS",
            tr("Settings", "Ajustes") to "android.settings.SETTINGS",
        )
        list(tr("Open a setting", "Abrir un ajuste"), pages.map { it.first }) {
            link(target, tr("Setting: ${pages[it].first}", "Ajuste: ${pages[it].first}"), Intent(pages[it].second))
        }
    }

    private fun chooseApp(target: String) {
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = packageManager.queryIntentActivities(launcher, 0)
            .map { it.loadLabel(packageManager).toString() to it.activityInfo.packageName }
            .distinctBy { it.second }
            .sortedBy { it.first.lowercase() }
        list(tr("Open an app", "Abrir una app"), apps.map { it.first }) { assign(target, Action.APP_PREFIX + apps[it].second) }
    }

    private fun chooseShortcut(target: String) {
        val makers = packageManager.queryIntentActivities(Intent(Intent.ACTION_CREATE_SHORTCUT), 0)
            .map { it.loadLabel(packageManager).toString() to it.activityInfo }
            .sortedBy { it.first.lowercase() }
        list(tr("Shortcut", "Acceso directo"), makers.map { it.first }) { i ->
            picking = target
            val info = makers[i].second
            val intent = Intent(Intent.ACTION_CREATE_SHORTCUT)
                .setComponent(ComponentName(info.packageName, info.name))
            runCatching { startActivityForResult(intent, SHORTCUT) }
                .onFailure { toast(tr("That app does not allow it", "Esa app no lo permite")) }
        }
    }

    private fun chooseWeb(target: String) {
        val input = EditText(this).apply {
            hint = tr("example.com", "ejemplo.com")
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
        }
        dialog(tr("Open a website", "Abrir una web")).setView(input)
            .setPositiveButton(tr("Save", "Guardar")) { _, _ ->
                var url = input.text.toString().trim()
                if (url.isEmpty()) return@setPositiveButton
                if ("://" !in url) url = "https://$url"
                link(target, "Web: $url", Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            }
            .setNegativeButton(tr("Cancel", "Cancelar"), null)
            .show()
    }

    @Deprecated("Plain Activity: no result contracts without AndroidX")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        val target = picking ?: return
        picking = null
        if (resultCode != RESULT_OK || data == null) return
        if (requestCode == CONTACT) {
            val uri = data.data ?: return
            contentResolver.query(uri, arrayOf(Phone.DISPLAY_NAME, Phone.NUMBER), null, null, null)?.use {
                if (!it.moveToFirst()) return
                val direct = checkSelfPermission(Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
                val number = Uri.fromParts("tel", it.getString(1), null)
                link(target, tr("Call ${it.getString(0)}", "Llamar a ${it.getString(0)}"), Intent(if (direct) Intent.ACTION_CALL else Intent.ACTION_DIAL, number))
                if (!direct) {
                    pendingCall = target
                    requestPermissions(arrayOf(Manifest.permission.CALL_PHONE), CONTACT)
                }
            }
        } else {
            @Suppress("DEPRECATION")
            val intent = data.getParcelableExtra<Intent>(Intent.EXTRA_SHORTCUT_INTENT)
            if (intent == null) {
                toast(tr("That app did not return a shortcut", "Esa app no ha devuelto un acceso directo"))
                return
            }
            @Suppress("DEPRECATION")
            val name = data.getStringExtra(Intent.EXTRA_SHORTCUT_NAME) ?: tr("Shortcut", "Acceso directo")
            link(target, name, intent)
        }
    }

    private var pendingCall: String? = null

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, results: IntArray) {
        val target = pendingCall ?: return
        pendingCall = null
        if (results.firstOrNull() != PackageManager.PERMISSION_GRANTED) {
            toast(tr("Without the permission the dialer opens and you have to press call", "Sin el permiso se abrirá el marcador y tendrás que pulsar llamar"))
            return
        }
        // Turn the stored "dial" into a direct call.
        assign(target, stored(target).replace(Intent.ACTION_DIAL, Intent.ACTION_CALL))
    }

    private fun web(url: String) =
        SystemActions.start(this, Intent(Intent.ACTION_VIEW, Uri.parse(url)))

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_LONG).show()

    private fun save(change: android.content.SharedPreferences.Editor.() -> Unit) {
        settings.prefs.edit().apply(change).apply()
        preview?.invalidate()
    }

    private fun open(section: String, zone: Zone? = null) =
        startActivity(Intent(this, MainActivity::class.java).putExtra(PAGE, section).putExtra(ZONE, zone?.name))

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun add(view: View, top: Int = 12) = column.addView(
        view,
        LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(top) },
    )

    private fun text(value: String, size: Float, color: Int = ui.text) = TextView(this).apply {
        text = value
        textSize = size
        setTextColor(color)
    }

    private fun heading(value: String) = add(text(value, 26f), 8)

    private fun note(value: String) = add(text(value, 13f, ui.note), 6)

    private fun rounded() = GradientDrawable().apply {
        setColor(ui.card)
        cornerRadius = dp(16).toFloat()
    }

    private fun card(title: String, subtitle: String, color: Int = ui.text, onClick: () -> Unit) =
        add(LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = rounded()
            setPadding(dp(18), dp(14), dp(18), dp(14))
            addView(text(title, 17f, color))
            if (subtitle.isNotEmpty()) addView(text(subtitle, 14f, ui.secondary))
            setOnClickListener { onClick() }
        })

    private fun toggle(label: String, value: Boolean, onChange: (Boolean) -> Unit) =
        add(Switch(this).apply {
            text = label
            textSize = 17f
            setTextColor(ui.text)
            isChecked = value
            background = rounded()
            setPadding(dp(18), dp(14), dp(18), dp(14))
            setOnCheckedChangeListener { _, on -> onChange(on) }
        })

    private fun pref(label: String, key: String, value: Int, min: Int, max: Int, unit: String) =
        slider(label, value, min, max, unit) { save { putInt(key, it) } }

    private fun slider(label: String, value: Int, min: Int, max: Int, unit: String, onChange: (Int) -> Unit) {
        val caption = text("$label: $value$unit", 15f)
        add(caption, 20)
        val middle = (min + max) / 2
        val mark = Paint().apply { color = Color.GRAY; strokeWidth = dp(2).toFloat() }
        // Magnets: the middle of the bar (drawn as a tick) and every multiple of five.
        fun snap(v: Int): Int {
            val five = Math.floorDiv(v + 2, 5) * 5
            return when {
                abs(v - middle) <= maxOf(1, (max - min) / 40) -> middle
                abs(v - five) <= 1 && five in min..max -> five
                else -> v
            }
        }
        add(object : SeekBar(this) {
            override fun onDraw(canvas: Canvas) {
                val x = width / 2f
                canvas.drawLine(x, height / 2f - dp(9), x, height / 2f + dp(9), mark)
                super.onDraw(canvas)
            }
        }.apply {
            this.min = min
            this.max = max
            progress = value
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar: SeekBar, raw: Int, fromUser: Boolean) {
                    val v = if (fromUser) snap(raw) else raw
                    if (v != raw) bar.progress = v
                    caption.text = "$label: $v$unit"
                    if (fromUser) onChange(v)
                }
                override fun onStartTrackingTouch(bar: SeekBar) {}
                override fun onStopTrackingTouch(bar: SeekBar) {}
            })
        }, 4)
    }

    private companion object {
        const val PAGE = "page"
        const val ZONE = "zone"
        const val ZONES = "zones"
        const val BUTTON = "button"
        const val MARK = "mark"
        const val POSITION = "position"
        const val PANEL = "panel"
        const val PERMISSIONS = "permissions"
        const val PICKING = "picking"
        const val OPTIONS = "options"
        const val HELP = "help"
        const val ABOUT = "about"
        const val WEBSITE = "https://www.dskmusic.com/dsk_dev_redirect.php"
        const val REPOSITORY = "https://github.com/dskmusic/DSK-NavTap"
        const val WAS_RUNNING = "wasRunning"
        const val CONTACT = 1
        const val SHORTCUT = 2
    }
}
