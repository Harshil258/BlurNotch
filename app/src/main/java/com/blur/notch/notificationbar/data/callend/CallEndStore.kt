package com.blur.notch.notificationbar.data.callend

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.blur.notch.notificationbar.service.CallReminderReceiver
import org.json.JSONArray
import org.json.JSONObject

/** Last ten digits, so "+91 98765 43210" and "09876543210" match. */
object CallNumbers {
    fun key(number: String): String = number.filter(Char::isDigit).takeLast(10)

    fun isDialable(number: String): Boolean = key(number).length >= 3
}

/** Numbers the user blocked from the after-call screen; the call screening service rejects them. */
class CallBlocklist(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("call_blocklist", Context.MODE_PRIVATE)

    fun all(): List<String> = prefs.getStringSet(KEY, emptySet()).orEmpty().sorted()

    fun isBlocked(number: String): Boolean {
        val key = CallNumbers.key(number)
        return key.isNotEmpty() && all().any { CallNumbers.key(it) == key }
    }

    fun setBlocked(number: String, blocked: Boolean) {
        val key = CallNumbers.key(number)
        if (key.isEmpty()) return
        val next = all().filterNot { CallNumbers.key(it) == key }.toMutableSet()
        if (blocked) next += number.trim()
        prefs.edit().putStringSet(KEY, next).apply()
    }

    private companion object {
        const val KEY = "numbers"
    }
}

data class CallReminder(
    val id: Long,
    val phone: String,
    val name: String,
    val message: String,
    val triggerAtMillis: Long
)

/** Call-back reminders: persisted for the list and reboots, fired by [CallReminderReceiver]. */
object CallReminders {
    private const val PREFS = "call_end_reminders"
    private const val KEY = "items"

    fun all(context: Context): List<CallReminder> {
        val raw = prefs(context).getString(KEY, null) ?: return emptyList()
        val array = runCatching { JSONArray(raw) }.getOrNull() ?: return emptyList()
        return (0 until array.length()).mapNotNull { i ->
            val o = array.optJSONObject(i) ?: return@mapNotNull null
            CallReminder(
                id = o.optLong("id"),
                phone = o.optString("phone"),
                name = o.optString("name"),
                message = o.optString("message"),
                triggerAtMillis = o.optLong("triggerAt")
            )
        }.sortedBy { it.triggerAtMillis }
    }

    fun find(context: Context, id: Long): CallReminder? = all(context).firstOrNull { it.id == id }

    fun schedule(context: Context, reminder: CallReminder) {
        write(context, all(context).filterNot { it.id == reminder.id } + reminder)
        arm(context, reminder)
    }

    fun cancel(context: Context, id: Long) {
        write(context, all(context).filterNot { it.id == id })
        alarmManager(context).cancel(pendingIntent(context, id))
    }

    /** Alarms do not survive a reboot; re-arm the ones still in the future and drop the rest. */
    fun rearmAll(context: Context) {
        val now = System.currentTimeMillis()
        val (future, past) = all(context).partition { it.triggerAtMillis > now }
        if (past.isNotEmpty()) write(context, future)
        future.forEach { arm(context, it) }
    }

    fun remove(context: Context, id: Long) = write(context, all(context).filterNot { it.id == id })

    private fun arm(context: Context, reminder: CallReminder) {
        val manager = alarmManager(context)
        val intent = pendingIntent(context, reminder.id)
        // Exact alarms need a special permission on Android 12+; without it the reminder may fire a few minutes late.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !manager.canScheduleExactAlarms()) {
            manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.triggerAtMillis, intent)
        } else {
            manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.triggerAtMillis, intent)
        }
    }

    private fun pendingIntent(context: Context, id: Long): PendingIntent = PendingIntent.getBroadcast(
        context.applicationContext,
        id.toInt(),
        Intent(context.applicationContext, CallReminderReceiver::class.java)
            .putExtra(CallReminderReceiver.EXTRA_REMINDER_ID, id),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    private fun write(context: Context, items: List<CallReminder>) {
        val array = JSONArray()
        items.forEach {
            array.put(
                JSONObject()
                    .put("id", it.id)
                    .put("phone", it.phone)
                    .put("name", it.name)
                    .put("message", it.message)
                    .put("triggerAt", it.triggerAtMillis)
            )
        }
        prefs(context).edit().putString(KEY, array.toString()).apply()
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    private fun alarmManager(context: Context) =
        context.applicationContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
}
