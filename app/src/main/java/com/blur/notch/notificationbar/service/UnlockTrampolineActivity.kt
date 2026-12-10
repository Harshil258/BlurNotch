package com.blur.notch.notificationbar.service

import android.app.Activity
import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager

/** Invisible: shows the bouncer over the lock screen, then opens the child's source and finishes. */
class UnlockTrampolineActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val notificationId = intent.getStringExtra(EXTRA_NOTIFICATION_ID)
        val keyguard = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        if (notificationId == null || keyguard == null || !keyguard.isKeyguardLocked) {
            openAndFinish(notificationId)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            keyguard.requestDismissKeyguard(this, object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() = openAndFinish(notificationId)
                override fun onDismissCancelled() = finish()
                override fun onDismissError() = finish()
            })
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD)
            openAndFinish(notificationId)
        }
    }

    private fun openAndFinish(notificationId: String?) {
        notificationId?.let { NotificationActionRegistry.send(it, "open") }
        finish()
    }

    companion object {
        private const val EXTRA_NOTIFICATION_ID = "notification_id"

        fun intent(context: Context, notificationId: String): Intent =
            Intent(context, UnlockTrampolineActivity::class.java)
                .putExtra(EXTRA_NOTIFICATION_ID, notificationId)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
    }
}
