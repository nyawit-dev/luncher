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
        val leanback = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        val component = pm.queryIntentActivities(leanback, 0)
            .firstOrNull { it.activityInfo.packageName == target }
            ?.let { ComponentName(target, it.activityInfo.name) }
        val intent = component?.let { Intent().setComponent(it) }
            ?.takeIf { pm.resolveActivity(it, 0) != null }
            ?: pm.getLaunchIntentForPackage(target)
            ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }
}
