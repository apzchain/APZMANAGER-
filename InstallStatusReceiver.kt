package com.apz.manager.installer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.widget.Toast

/**
 * Receives the final status from Android's PackageInstaller.
 * Installation still requires the user's approval in the system UI.
 */
class InstallStatusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val status = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        val message = intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE).orEmpty()
        val text = when (status) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION")
                val confirmation = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                confirmation?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                if (confirmation != null) context.startActivity(confirmation)
                "برای ادامه نصب، تأیید سیستم لازم است."
            }
            PackageInstaller.STATUS_SUCCESS -> "نصب با موفقیت انجام شد."
            else -> "نصب ناموفق بود: ${message.ifBlank { "خطای PackageInstaller" }}"
        }
        Toast.makeText(context, text, Toast.LENGTH_LONG).show()
    }
}
