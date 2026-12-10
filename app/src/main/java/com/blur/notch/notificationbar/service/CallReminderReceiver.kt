package com.blur.notch.notificationbar.service

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.data.callend.CallReminders
import com.blur.notch.notificationbar.ui.callend.CallEndActivity

/** Posts the call-back reminder set from the after-call screen. */
class CallReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(EXTRA_REMINDER_ID, -1L)
        val reminder = CallReminders.find(context, id) ?: return
        CallReminders.remove(context, id)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return

        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Call-back reminders", NotificationManager.IMPORTANCE_HIGH)
            )
        }
        val who = reminder.name.ifBlank { reminder.phone }
        val open = PendingIntent.getActivity(
            context, id.toInt(),
            CallEndActivity.intent(context, reminder.phone, reminder.name),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val call = PendingIntent.getActivity(
            context, id.toInt() + 1,
            Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", reminder.phone, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(reminder.message.ifBlank { "Call back $who" })
            .setContentText(who)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(open)
            .addAction(0, "Call", call)
            .build()
        manager.notify(id.toInt(), notification)
    }

    companion object {
        const val EXTRA_REMINDER_ID = "reminder_id"
        private const val CHANNEL_ID = "call_back_reminders"
    }
}
