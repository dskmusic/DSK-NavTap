package com.dskmusic.navtap

import android.Manifest
import android.annotation.SuppressLint
import android.app.AppOpsManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.PowerManager
import android.os.Process
import android.provider.Settings

/** [granted] is null when HyperOS does not let the app find out. */
class Permission(
    val name: String,
    val help: String,
    val required: Boolean,
    val granted: Boolean?,
    val fix: List<Intent>,
)

private fun appDetails(context: Context) = Intent(
    Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"),
)

// Xiaomi private app-ops: 10008 autostart, 10021 open windows from background.
@SuppressLint("DiscouragedPrivateApi")
private fun miuiOp(context: Context, op: Int): Boolean? = runCatching {
    val manager = context.getSystemService(AppOpsManager::class.java)
    val check = AppOpsManager::class.java.getMethod(
        "checkOpNoThrow", Int::class.javaPrimitiveType, Int::class.javaPrimitiveType, String::class.java,
    )
    check.invoke(manager, op, Process.myUid(), context.packageName) == AppOpsManager.MODE_ALLOWED
}.getOrNull()

@SuppressLint("BatteryLife") // sideloaded app whose whole job is to stay alive
fun permissions(context: Context): List<Permission> {
    val pkg = context.packageName
    val enabled = Settings.Secure.getString(
        context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
    ).orEmpty().contains("$pkg/")
    val usage = context.getSystemService(AppOpsManager::class.java).unsafeCheckOpNoThrow(
        AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), pkg,
    ) == AppOpsManager.MODE_ALLOWED
    // Android locks some switches (autostart among them) for apps installed outside a store.
    val unrestricted = runCatching {
        context.getSystemService(AppOpsManager::class.java).unsafeCheckOpNoThrow(
            "android:access_restricted_settings", Process.myUid(), pkg,
        ) == AppOpsManager.MODE_ALLOWED
    }.getOrNull()
    return listOf(
        Permission(
            tr("Restricted settings (do this first)", "Ajustes restringidos (primero este)"),
            tr(
                "Tap to open the app info, then open the top right menu or scroll to Advanced " +
                    "settings and turn on \"Allow restricted settings\". Without it you cannot enable the rest.",
                "Pulsa, baja hasta \"Ajustes avanzados\" y activa \"Permitir ajustes " +
                    "restringidos\". Sin esto no te dejará activar los demás.",
            ),
            true, unrestricted, listOf(appDetails(context)),
        ),
        Permission(
            tr("Accessibility", "Accesibilidad"),
            if (enabled && !NavTapService.running) tr("On but stopped: turn it off and on again.", "Activada pero parada: apágala y vuelve a encenderla.")
            else tr("Turn on DSK NavTap.", "Activa DSK NavTap."),
            true, enabled && NavTapService.running,
            listOf(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)),
        ),
        Permission(
            tr("Usage access", "Acceso a datos de uso"), tr("To know which app each screen belongs to.", "Para saber a qué app pertenece cada pantalla."), true, usage,
            listOf(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)),
        ),
        Permission(
            tr("Unrestricted battery", "Batería sin restricciones"), tr("So the system does not close it.", "Para que el sistema no la cierre."), true,
            context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(pkg),
            listOf(
                Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:$pkg")),
                appDetails(context),
            ),
        ),
        Permission(
            tr("Autostart", "Inicio automático"), tr("Recommended. Turn it on for DSK NavTap.", "Recomendado. Actívalo para DSK NavTap."), false, miuiOp(context, 10008),
            listOf(
                Intent().setComponent(
                    ComponentName(
                        "com.miui.securitycenter",
                        "com.miui.permcenter.autostart.AutoStartManagementActivity",
                    ),
                ),
                appDetails(context),
            ),
        ),
        Permission(
            tr("Open windows from the background", "Abrir ventanas en segundo plano"), tr("Recommended. Under \"Other permissions\".", "Recomendado. En \"Otros permisos\"."), false,
            miuiOp(context, 10021),
            listOf(
                Intent("miui.intent.action.APP_PERM_EDITOR").putExtra("extra_pkgname", pkg),
                appDetails(context),
            ),
        ),
        Permission(
            tr("One tap wireless debugging (optional)", "Depuración WiFi en un toque (opcional)"),
            tr("Without this, the panel button opens the setting. To let it switch by itself, run once from a computer:\nadb shell pm grant $pkg android.permission.WRITE_SECURE_SETTINGS", "Sin esto, el botón del panel abre el ajuste. Para que lo cambie solo, una vez desde un PC:\nadb shell pm grant $pkg android.permission.WRITE_SECURE_SETTINGS"),
            false,
            context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) ==
                PackageManager.PERMISSION_GRANTED,
            emptyList(),
        ),
    )
}
