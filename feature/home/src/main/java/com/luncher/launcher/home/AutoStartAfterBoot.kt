package com.luncher.launcher.home

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings

/**
 * Auto-run after boot (Nyawit TV), the home screen's half: shortly after the home screen is
 * created following a boot, open the app named by the `package` key of the `autostart`
 * SharedPreferences — the same file the app's BootReceiver reads (keep the keys in step) —
 * once per boot: the boot count is stamped in those preferences, so coming back to the home
 * screen later in the same boot does not open it again. No key, nothing happens.
 */
internal object AutoStartAfterBoot {

    private const val FILE = "autostart"
    private const val KEY_PACKAGE = "package"
    private const val KEY_BOOT = "boot_count"

    /** Time for the home screen to settle before the chosen app covers it. */
    private const val DELAY_MS = 2_500L

    fun launchAfterBoot(activity: Activity) {
        val preferences = activity.getSharedPreferences(FILE, Context.MODE_PRIVATE)
        val target = preferences.getString(KEY_PACKAGE, null)?.takeIf { it.isNotBlank() } ?: return
        val boot = bootCount(activity)
        if (boot >= 0) {
            if (preferences.getInt(KEY_BOOT, -1) == boot) return
            preferences.edit().putInt(KEY_BOOT, boot).apply()
        }
        Handler(Looper.getMainLooper()).postDelayed({ launch(activity, target) }, DELAY_MS)
    }

    private fun bootCount(activity: Activity): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            Settings.Global.getInt(activity.contentResolver, Settings.Global.BOOT_COUNT, -1)
        } else {
            -1
        }

    private fun launch(context: Context, target: String) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
            .setPackage(target)
            .takeIf { pm.resolveActivity(it, 0) != null }
            ?: pm.getLaunchIntentForPackage(target)
            ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            // The chosen app is gone or cannot be opened; the home screen simply stays.
        }
    }
}
