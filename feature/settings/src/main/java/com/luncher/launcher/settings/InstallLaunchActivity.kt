package com.luncher.launcher.settings

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.os.Bundle
import android.widget.Toast

/**
 * Where an update's install session reports back (UpdateActivity's commit callback): a
 * pending user action is handed to the system installer's own confirmation screen; any
 * other status just finishes — failures with this update's install-failed text.
 */
class InstallLaunchActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirm: Intent? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                } else {
                    intent.getParcelableExtra(Intent.EXTRA_INTENT)
                }
                if (confirm != null) startActivity(confirm)
            }
            PackageInstaller.STATUS_SUCCESS -> {
                // Installed; the system replaces this process, nothing left to say here.
            }
            else -> Toast.makeText(
                this,
                getString(R.string.update_install_failed, status),
                Toast.LENGTH_LONG,
            ).show()
        }
        finish()
    }
}
