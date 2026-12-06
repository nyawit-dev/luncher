package com.luncher.launcher.settings

import android.Manifest
import android.accounts.AccountManager
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

/**
 * Nyawit TV top-bar account: the Google account signed in on this box, from AccountManager.
 * Signed in: the account name with a manage action into the system account settings (the only
 * place an account can be removed from; Android gives no app a sign-out API for other types).
 * Signed out: a sign-in action into the system add-account flow. Until the GET_ACCOUNTS
 * permission is granted, the screen only asks for it and says why.
 */
class AccountActivity : Activity() {

    private enum class Mode { PERMISSION, SIGNED_IN, SIGNED_OUT }

    private lateinit var avatar: TextView
    private lateinit var name: TextView
    private lateinit var sub: TextView
    private lateinit var button: TextView
    private var mode = Mode.PERMISSION

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            val pad = dp(40)
            setPadding(pad, pad, pad, pad)
        }
        avatar = TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(dp(72), dp(72))
            gravity = Gravity.CENTER
            textSize = 30f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            background = getDrawable(R.drawable.account_avatar_background)
        }
        name = TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(20) }
            gravity = Gravity.CENTER
            textSize = 24f
            setTextColor(Color.WHITE)
        }
        sub = TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(8) }
            gravity = Gravity.CENTER
            textSize = 16f
            setTextColor(Color.argb(179, 255, 255, 255))
        }
        button = TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT,
            ).apply { topMargin = dp(28) }
            gravity = Gravity.CENTER
            textSize = 17f
            setTextColor(Color.WHITE)
            background = getDrawable(R.drawable.account_button_selector)
            isFocusable = true
            setPadding(dp(22), dp(12), dp(22), dp(12))
            setOnClickListener { onAction() }
        }
        root.addView(avatar)
        root.addView(name)
        root.addView(sub)
        root.addView(button)
        setContentView(root)
        refresh()
        button.post { button.requestFocus() }
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun refresh() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
            checkSelfPermission(Manifest.permission.GET_ACCOUNTS) != PackageManager.PERMISSION_GRANTED
        ) {
            mode = Mode.PERMISSION
            avatar.text = "?"
            name.textSize = 20f
            name.text = getString(R.string.account_permission_off)
            sub.text = ""
            button.text = getString(R.string.account_allow)
            return
        }
        val account = AccountManager.get(this).getAccountsByType("com.google").firstOrNull()
        if (account == null) {
            mode = Mode.SIGNED_OUT
            avatar.text = "?"
            name.textSize = 24f
            name.text = getString(R.string.account_not_signed_in)
            sub.text = getString(R.string.account_google)
            button.text = getString(R.string.account_sign_in)
        } else {
            mode = Mode.SIGNED_IN
            avatar.text = account.name.firstOrNull()?.uppercaseChar()?.toString() ?: "?"
            name.textSize = 24f
            name.text = account.name
            sub.text = getString(R.string.account_google)
            button.text = getString(R.string.account_manage)
        }
    }

    private fun onAction() {
        when (mode) {
            Mode.PERMISSION ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    requestPermissions(arrayOf(Manifest.permission.GET_ACCOUNTS), REQUEST_ACCOUNTS)
                }
            Mode.SIGNED_IN -> openSystemAccounts(
                listOf(Settings.ACTION_SYNC_SETTINGS, Settings.ACTION_SETTINGS),
            )
            Mode.SIGNED_OUT -> openSystemAccounts(
                listOf("android.settings.ADD_ACCOUNT_SETTINGS", Settings.ACTION_SYNC_SETTINGS, Settings.ACTION_SETTINGS),
            )
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQUEST_ACCOUNTS) refresh()
    }

    private fun openSystemAccounts(actions: List<String>) {
        for (action in actions) {
            try {
                startActivity(Intent(action))
                return
            } catch (e: Exception) {
                // Try the next system entry point.
            }
        }
        Toast.makeText(this, R.string.settings_system_unavailable, Toast.LENGTH_SHORT).show()
    }

    private companion object {
        const val REQUEST_ACCOUNTS = 1
    }
}
