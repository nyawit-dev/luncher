package com.luncher.launcher.autostart

import android.content.BroadcastReceiver
import android.content.Context
import android.content.ComponentName
import android.content.Intent

/**
 * Auto-run after boot (Nyawit TV): opens the app named by the `package` key of this app's
 * `autostart` SharedPreferences, if any, when the device finishes booting. Set that key to
 * choose the app, remove it to choose none. The home screen makes the same attempt once per
 * boot (feature/home's AutoStartAfterBoot; keep its preference keys in step with these), as
 * the reliable path when this receiver's start does not go through.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED && intent.action != ACTION_QUICKBOOT_POWERON) return
        val target = AutoStartLaunch.targetPackage(context) ?: return
        AutoStartLaunch.launch(context, target)
    }

    private companion object {
        /** The quick-boot broadcast some TV boxes send instead of BOOT_COMPLETED. */
        const val ACTION_QUICKBOOT_POWERON = "android.intent.action.QUICKBOOT_POWERON"
    }
}

/** The autostart choice and how the chosen app is opened. */
internal object AutoStartLaunch {

    const val FILE = "autostart"
    const val KEY_PACKAGE = "package"

    fun targetPackage(context: Context): String? =
        context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            .getString(KEY_PACKAGE, null)
            ?.takeIf { it.isNotBlank() }

    /** Opens [target]'s leanback entry point (its normal one if it has none); false if it has neither. */
    fun launch(context: Context, target: String): Boolean {
        val pm = context.packageManager
        val query = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        val component = pm.queryIntentActivities(query, 0)
            .firstOrNull { it.activityInfo.packageName == target }
            ?.let { ComponentName(target, it.activityInfo.name) }
        val leanback = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
            .addCategory(Intent.CATEGORY_DEFAULT)
            .setPackage(target)
        val candidates = listOfNotNull(
            component?.let { Intent().setComponent(it) },
            leanback,
            pm.getLaunchIntentForPackage(target),
        )
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(intent)
                return true
            } catch (e: Exception) {
                // Try the next way of opening this app.
            }
        }
        return false
    }
}
