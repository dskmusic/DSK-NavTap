package com.dskmusic.navtap

import android.accessibilityservice.AccessibilityService
import android.app.ActivityManager
import android.app.KeyguardManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.view.Display
import android.graphics.Bitmap
import android.os.Build
import android.media.AudioManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import android.widget.Toast
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.inputmethod.InputMethodManager

// Zones over the navigation bar; each gesture runs the action chosen in the options.
class NavTapService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    // Saved so that a restart (HyperOS kills the app easily) does not forget the last two apps.
    private val prefs by lazy { getSharedPreferences("history", MODE_PRIVATE) }
    private val taskRootGetter by lazy {
        runCatching { UsageEvents.Event::class.java.getMethod("getTaskRootPackageName") }.getOrNull()
    }
    private val history by lazy {
        AppHistory(prefs.getString("apps", null)?.split(',').orEmpty().filter { it.isNotEmpty() })
    }
    private val zones = mutableMapOf<Zone, ZoneView>()
    private var detecting = false
    private val settings by lazy { Settings(this) }
    // A field on purpose: SharedPreferences only holds listeners weakly.
    private val redraw = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        update()
        zones.values.forEach { it.invalidate() }
    }
    private var torchOn = false
    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchId) torchOn = enabled
        }
    }
    private val torchId by lazy {
        val cameras = getSystemService(CameraManager::class.java)
        cameras.cameraIdList.firstOrNull {
            val c = cameras.getCameraCharacteristics(it)
            c[CameraCharacteristics.FLASH_INFO_AVAILABLE] == true &&
                c[CameraCharacteristics.LENS_FACING] == CameraCharacteristics.LENS_FACING_BACK
        }
    }

    // ponytail: polling because no callback reaches a window drawn above the nav bar when an
    // app goes fullscreen (tried insets listener and a probe window). Stops with the screen off.
    private val poll = object : Runnable {
        override fun run() {
            update()
            handler.postDelayed(this, 120)
        }
    }

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            handler.removeCallbacks(poll)
            if (intent.action == Intent.ACTION_SCREEN_OFF) update() else handler.post(poll)
        }
    }

    override fun onServiceConnected() {
        running = true
        instance = this
        update()
        settings.prefs.registerOnSharedPreferenceChangeListener(redraw)
        handler.post(poll)
        getSystemService(CameraManager::class.java).registerTorchCallback(torchCallback, handler)
        registerReceiver(screenReceiver, IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        })
    }

    private fun layoutParams(zone: Zone): WindowManager.LayoutParams {
        val metrics = getSystemService(WindowManager::class.java).currentWindowMetrics
        val screen = metrics.bounds
        val nav = metrics.windowInsets
            .getInsetsIgnoringVisibility(WindowInsets.Type.navigationBars()).bottom
        var flags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
        if (hidden()) flags = flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
        val (left, width) = settings.layout.span(zone, screen.width())
        return WindowManager.LayoutParams(
            width, nav,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            flags, PixelFormat.TRANSLUCENT,
        ).apply {
            gravity = Gravity.TOP or Gravity.LEFT
            x = left
            y = screen.height() - nav
            fitInsetsTypes = 0 // otherwise the system pushes the window above the bar
            layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        }
    }

    private fun hidden(): Boolean {
        val metrics = getSystemService(WindowManager::class.java).currentWindowMetrics
        return !settings.enabled || metrics.bounds.width() > metrics.bounds.height() ||
            !metrics.windowInsets.isVisible(WindowInsets.Type.navigationBars()) ||
            getSystemService(KeyguardManager::class.java).isKeyguardLocked ||
            // Pinned app: unpinning is holding Back + Recents, which our zones would swallow.
            getSystemService(ActivityManager::class.java).lockTaskModeState != ActivityManager.LOCK_TASK_MODE_NONE
    }

    /** Adds, moves, hides and removes the zone windows to match the options and the screen. */
    private fun update() {
        val manager = getSystemService(WindowManager::class.java)
        val visibility = if (hidden() || detecting) View.INVISIBLE else View.VISIBLE
        for (zone in Zone.entries) {
            var view = zones[zone]
            if (!settings.zoneOn(zone)) {
                view?.let { manager.removeView(it); zones.remove(zone) }
                continue
            }
            val new = layoutParams(zone)
            if (view == null) {
                view = ZoneView(this, zone, settings, ::run)
                zones[zone] = view
                manager.addView(view, new)
            } else {
                val old = view.layoutParams as WindowManager.LayoutParams
                if (old.flags != new.flags || old.x != new.x || old.y != new.y ||
                    old.width != new.width || old.height != new.height
                ) manager.updateViewLayout(view, new)
            }
            view.visibility = visibility
        }
    }

    /** Looks at the navigation bar once, on request, and moves the zones onto its buttons. */
    fun detectLayout(done: (String) -> Unit) {
        if (hidden()) return done(tr("Turn NavTap on and hold the phone upright, with the bar visible.", "Activa NavTap y ponte en vertical, con la barra visible."))
        detecting = true
        update() // our own marks must not be in the picture
        fun finish(message: String) {
            detecting = false
            update()
            done(message)
        }
        handler.postDelayed({
            takeScreenshot(Display.DEFAULT_DISPLAY, mainExecutor, object : TakeScreenshotCallback {
                override fun onSuccess(result: ScreenshotResult) {
                    val buffer = result.hardwareBuffer
                    val shot = Bitmap.wrapHardwareBuffer(buffer, result.colorSpace)
                        ?.copy(Bitmap.Config.ARGB_8888, false)
                    buffer.close()
                    val nav = getSystemService(WindowManager::class.java).currentWindowMetrics
                        .windowInsets.getInsets(WindowInsets.Type.navigationBars()).bottom
                    val found = shot?.takeIf { nav in 1 until it.height }?.let {
                        val pixels = IntArray(it.width * nav)
                        it.getPixels(pixels, 0, it.width, 0, it.height - nav, it.width, nav)
                        Layout.detect(pixels, it.width, nav)
                    }
                    if (found != null) settings.layout = found.snapped(shot.width, nav)
                    finish(
                        if (found != null) tr("Done: zones placed over the buttons.", "Listo: zona colocada sobre los botones.")
                        else tr("Could not recognise the three buttons. Adjust by hand.", "No he reconocido los tres botones. Ajusta a mano."),
                    )
                }

                override fun onFailure(errorCode: Int) =
                    finish(tr("Android did not allow looking at the bar (error $errorCode).", "Android no ha dejado mirar la barra (error $errorCode)."))
            })
        }, 250)
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        update()
    }

    private fun run(zone: Zone, gesture: Gesture) {
        val stored = settings.action(zone, gesture)
        Log.i(TAG, "$zone $gesture -> ${stored.substringBefore('\n')}")
        perform(stored)
    }

    private fun perform(stored: String) {
        when (val action = Action.of(stored)) {
            Action.NONE -> {}
            Action.RECENTS -> openRecents()
            Action.LAST_APP -> openLastApp()
            Action.HOME -> performGlobalAction(GLOBAL_ACTION_HOME)
            Action.BACK -> performGlobalAction(GLOBAL_ACTION_BACK)
            Action.OPEN_APP -> launch(stored.removePrefix(Action.APP_PREFIX))
            // Shortcuts, webs and contacts are all a stored intent.
            Action.SHORTCUT, Action.SYSTEM_PAGE, Action.WEB, Action.CONTACT -> runCatching {
                Intent.parseUri(stored.substringAfter('\n'), Intent.URI_INTENT_SCHEME)
            }.getOrNull()?.let { SystemActions.start(this, it) }
            Action.TORCH -> toggleTorch()
            Action.SCREENSHOT -> performGlobalAction(GLOBAL_ACTION_TAKE_SCREENSHOT)
            Action.LOCK -> performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)
            Action.NOTIFICATIONS -> performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS)
            Action.QUICK_SETTINGS -> performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS)
            Action.SPLIT_SCREEN -> performGlobalAction(GLOBAL_ACTION_TOGGLE_SPLIT_SCREEN)
            Action.POWER_MENU -> performGlobalAction(GLOBAL_ACTION_POWER_DIALOG)
            Action.PLAY_PAUSE -> mediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            Action.NEXT_TRACK -> mediaKey(KeyEvent.KEYCODE_MEDIA_NEXT)
            Action.PREVIOUS_TRACK -> mediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            Action.MUTE -> getSystemService(AudioManager::class.java).adjustStreamVolume(
                AudioManager.STREAM_MUSIC, AudioManager.ADJUST_TOGGLE_MUTE, AudioManager.FLAG_SHOW_UI,
            )
            // The phone may refuse a setting; a crash here would leave the service dead.
            else -> runCatching { SystemActions.run(this, action) }.onFailure {
                Log.w(TAG, "$action failed", it)
                Toast.makeText(this, tr("This phone does not allow: ${action.label}", "Este móvil no permite: ${action.label}"), Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun mediaKey(code: Int) {
        val audio = getSystemService(AudioManager::class.java)
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, code))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, code))
    }

    private fun launch(pkg: String): Boolean {
        val intent = packageManager.getLaunchIntentForPackage(pkg) ?: return false
        return try {
            startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            true
        } catch (e: Exception) {
            Log.w(TAG, "launch failed", e)
            false
        }
    }

    private fun openLastApp() {
        val target = history.target()
        if (target != null && launch(target)) {
            // Remember the switch at once: quick repeats must not wait for the window event.
            history.app(target)
            saveHistory()
        } else {
            // Home screen or nothing to switch to: behave like a normal recents press.
            openRecents()
        }
    }

    private fun saveHistory() =
        prefs.edit().putString("apps", history.apps.joinToString(",")).apply()

    private fun toggleTorch() {
        val id = torchId ?: return
        try {
            getSystemService(CameraManager::class.java).setTorchMode(id, !torchOn)
        } catch (e: Exception) {
            Log.w(TAG, "torch failed", e) // e.g. camera in use
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        val pkg = event.packageName?.toString() ?: return
        val cls = event.className?.toString() ?: return
        Log.i(TAG, "event $pkg $cls")
        // Apps resuming an old task often report a view class, not the activity, so any window
        // counts. Keyboards are the exception: only their real activities do.
        val isKeyboard = getSystemService(InputMethodManager::class.java)
            .enabledInputMethodList.any { it.packageName == pkg }
        if (isKeyboard && !isActivity(pkg, cls)) return
        val home = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
        when {
            packageManager.queryIntentActivities(home, 0)
                .any { it.priority >= 0 && it.activityInfo.packageName == pkg } -> // skips Settings FallbackHome
                history.home()
            pkg == packageName || packageManager.getLaunchIntentForPackage(pkg) == null ->
                if (isActivity(pkg, cls)) history.other() else return
            else -> history.app(taskOwner(pkg))
        }
        saveHistory()
        Log.i(TAG, "window $pkg -> $history")
    }

    /**
     * The app whose task [pkg] is showing in. Web-app wrappers (Chrome Remote Desktop) and in-app
     * browser tabs run Chrome inside their own task, so the window's package alone is wrong.
     * Needs usage access; without it, or without the hidden getter, [pkg] is returned.
     */
    private fun taskOwner(pkg: String): String {
        val now = System.currentTimeMillis()
        // ponytail: rereads the last hour on every app switch; cache per package if it ever lags.
        val events = getSystemService(UsageStatsManager::class.java).queryEvents(now - 3_600_000, now)
        val event = UsageEvents.Event()
        var owner: String? = null
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED && event.packageName == pkg) {
                owner = runCatching { taskRootGetter?.invoke(event) as String? }.getOrNull()
            }
        }
        return owner?.takeIf { packageManager.getLaunchIntentForPackage(it) != null } ?: pkg
    }

    private fun isActivity(pkg: String, cls: String) = try {
        packageManager.getActivityInfo(ComponentName(pkg, cls), 0)
        true
    } catch (e: PackageManager.NameNotFoundException) {
        false
    }

    // HyperOS sends no events from its recents screen, so after opening it we look for ourselves.
    // This is the only screen whose content NavTap reads.
    private var recentsDeadline = 0L
    private var seenCards: List<String>? = null
    private var sawRecents = false
    private var lastSeen = 0L
    private val watchRecents = object : Runnable {
        override fun run() {
            val titles = recentsTitles()
            if (titles != null) {
                sawRecents = true
                lastSeen = SystemClock.uptimeMillis()
                // Twice the same: the opening or closing animation is over.
                if (titles == seenCards) applyRecents(titles) else Log.i(TAG, "cards $titles")
                seenCards = titles
            } else if (sawRecents && SystemClock.uptimeMillis() - lastSeen > 600) {
                return
            }
            if (SystemClock.uptimeMillis() < recentsDeadline) handler.postDelayed(this, 70) // only while recents is open
        }
    }

    private fun openRecents() {
        performGlobalAction(GLOBAL_ACTION_RECENTS)
        handler.removeCallbacks(watchRecents)
        recentsDeadline = SystemClock.uptimeMillis() + 30_000
        seenCards = null
        sawRecents = false
        handler.postDelayed(watchRecents, 300)
    }

    /** Titles of the visible cards, or null when the recents screen is not in front. */
    private fun recentsTitles(): List<String>? {
        // With no events from recents, Android would keep serving its cached copy of the cards.
        if (Build.VERSION.SDK_INT >= 33) clearCache()
        val root = rootInActiveWindow ?: return null
        if (root.packageName?.toString() != RECENTS_PACKAGE) return null
        val titles = mutableListOf<String>()
        var isRecents = false
        fun walk(node: AccessibilityNodeInfo) {
            if (node.viewIdResourceName == "$RECENTS_PACKAGE:id/clearAnimView") isRecents = true
            // Cards are described as "<app name>,Desbloqueado".
            val description = node.contentDescription?.toString().orEmpty()
            if (',' in description) titles += description.substringBeforeLast(',')
            for (i in 0 until node.childCount) node.getChild(i)?.let(::walk)
        }
        walk(root)
        return titles.takeIf { isRecents }
    }

    private fun applyRecents(titles: List<String>) {
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val names = packageManager.queryIntentActivities(launcher, 0)
            .groupBy({ it.loadLabel(packageManager).toString() }, { it.activityInfo.packageName })
        val cards = titles.mapNotNull { names[it]?.toSet() }
        // An unreadable screen must not wipe the history: only a really empty one does.
        if (cards.isEmpty() && titles.isNotEmpty()) return
        val before = history.apps.toList()
        history.keepRecents(cards)
        if (before != history.apps) {
            Log.i(TAG, "recents $titles -> $history")
            saveHistory()
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        running = false
        handler.removeCallbacksAndMessages(null)
        if (instance != null) {
            instance = null
            unregisterReceiver(screenReceiver)
            getSystemService(CameraManager::class.java).unregisterTorchCallback(torchCallback)
        }
        val manager = getSystemService(WindowManager::class.java)
        zones.values.forEach { manager.removeView(it) }
        zones.clear()
        super.onDestroy()
    }

    companion object {
        var running = false
            private set
        var instance: NavTapService? = null
            private set
        private const val TAG = "NavTap"
        private const val RECENTS_PACKAGE = "com.miui.home"
    }
}
