package com.dskmusic.navtap

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.provider.AlarmClock
import android.provider.MediaStore
import android.provider.Settings.System
import android.provider.Settings as AndroidSettings
import android.widget.Toast

/** Actions that change the phone or open a standard screen. */
object SystemActions {
    /** The settings screen to visit before [action] can work, or null when it already can. */
    fun missingPermission(context: Context, action: Action): Intent? {
        val own = Uri.parse("package:${context.packageName}")
        return when (action) {
            Action.BRIGHTNESS_UP, Action.BRIGHTNESS_DOWN, Action.ROTATION ->
                Intent(AndroidSettings.ACTION_MANAGE_WRITE_SETTINGS, own)
                    .takeUnless { System.canWrite(context) }
            Action.DND, Action.RINGER ->
                Intent(AndroidSettings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).takeUnless {
                    context.getSystemService(NotificationManager::class.java)
                        .isNotificationPolicyAccessGranted
                }
            else -> null
        }
    }

    fun run(context: Context, action: Action) {
        missingPermission(context, action)?.let {
            toast(context, tr("Missing permission for: ${action.label}", "Falta un permiso para: ${action.label}"))
            start(context, it)
            return
        }
        val audio = context.getSystemService(AudioManager::class.java)
        when (action) {
            Action.BRIGHTNESS_UP -> brightness(context, 1)
            Action.BRIGHTNESS_DOWN -> brightness(context, -1)
            Action.ROTATION -> {
                val on = System.getInt(context.contentResolver, System.ACCELEROMETER_ROTATION, 0) == 0
                System.putInt(context.contentResolver, System.ACCELEROMETER_ROTATION, if (on) 1 else 0)
                toast(context, if (on) tr("Auto-rotate on", "Rotación automática activada") else tr("Rotation locked", "Rotación bloqueada"))
            }
            Action.DND -> {
                val manager = context.getSystemService(NotificationManager::class.java)
                val on = manager.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL
                manager.setInterruptionFilter(
                    if (on) NotificationManager.INTERRUPTION_FILTER_PRIORITY
                    else NotificationManager.INTERRUPTION_FILTER_ALL,
                )
                toast(context, if (on) tr("Do not disturb on", "No molestar activado") else tr("Do not disturb off", "No molestar desactivado"))
            }
            Action.RINGER -> {
                audio.ringerMode = when (audio.ringerMode) {
                    AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
                    AudioManager.RINGER_MODE_VIBRATE -> AudioManager.RINGER_MODE_SILENT
                    else -> AudioManager.RINGER_MODE_NORMAL
                }
                toast(
                    context,
                    when (audio.ringerMode) {
                        AudioManager.RINGER_MODE_NORMAL -> tr("Sound", "Sonido")
                        AudioManager.RINGER_MODE_VIBRATE -> tr("Vibrate", "Vibración")
                        else -> tr("Silent", "Silencio")
                    },
                )
            }
            Action.VOLUME_UP, Action.VOLUME_DOWN -> audio.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                if (action == Action.VOLUME_UP) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER,
                AudioManager.FLAG_SHOW_UI,
            )
            Action.ASSISTANT -> start(context, Intent(Intent.ACTION_VOICE_COMMAND))
            Action.CAMERA -> start(context, Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
            Action.RECORDER -> start(context, Intent(MediaStore.Audio.Media.RECORD_SOUND_ACTION))
            Action.TIMER -> start(context, Intent(AlarmClock.ACTION_SHOW_TIMERS))
            Action.CALCULATOR -> start(
                context,
                Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_CALCULATOR),
            )
            else -> {}
        }
    }

    fun start(context: Context, intent: Intent) {
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: Exception) {
            // Missing app, or a shortcut its owner does not let others launch.
            toast(context, tr("Could not open it", "No se ha podido abrir"))
        }
    }

    private fun toast(context: Context, text: String) =
        Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

    private fun brightness(context: Context, direction: Int) {
        val resolver = context.contentResolver
        // The raw scale differs a lot between phones (255, 2047, 8191...).
        val id = context.resources.getIdentifier("config_screenBrightnessSettingMaximum", "integer", "android")
        val max = if (id != 0) context.resources.getInteger(id) else 255
        val now = System.getInt(resolver, System.SCREEN_BRIGHTNESS, max / 2)
        System.putInt(resolver, System.SCREEN_BRIGHTNESS_MODE, System.SCREEN_BRIGHTNESS_MODE_MANUAL)
        System.putInt(resolver, System.SCREEN_BRIGHTNESS, (now + direction * max / 10).coerceIn(max / 100 + 1, max))
    }
}
