package com.blur.notch.notificationbar.service

import android.app.ActivityOptions
import android.app.PendingIntent
import android.os.Build
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.os.Bundle
import java.util.concurrent.ConcurrentHashMap
import com.blur.notch.notificationbar.data.notification.NotificationActionDispatch
import com.blur.notch.notificationbar.data.notification.NotificationDispatchOutcome

/**
 * Keeps notification action intents outside of Compose. The listener owns the
 * platform objects; the island only receives a stable action id and asks this
 * registry to execute it.
 */
object NotificationActionRegistry {
    data class Target(
        val pendingIntent: PendingIntent,
        val remoteInputs: List<RemoteInput> = emptyList()
    )

    private val actions = ConcurrentHashMap<String, Map<String, Target>>()
    private val nextActionVersion = java.util.concurrent.atomic.AtomicLong()

    /** Reuse only the same slot AND actual PendingIntent identity, never a hash. */
    fun idFor(notificationId: String, index: Int, intent: PendingIntent): String {
        val prefix = "$index:"
        return actions[notificationId]?.entries?.firstOrNull {
            it.key.startsWith(prefix) && it.value.pendingIntent == intent
        }?.key ?: "$prefix${nextActionVersion.incrementAndGet()}"
    }

    fun replace(notificationId: String, intents: Map<String, Target>) {
        if (intents.isEmpty()) actions.remove(notificationId)
        else actions[notificationId] = intents
    }

    fun send(notificationId: String, actionId: String): Boolean {
        val target = actions[notificationId]?.get(actionId) ?: return false
        return (NotificationActionDispatch.attempt(true) {
            target.pendingIntent.send(null, 0, null, null, null, null, backgroundStartOptions())
        } ==
            NotificationDispatchOutcome.HANDED_TO_APP).also { sent ->
            if (!sent) removeAction(notificationId, actionId, target) else actedAt[notificationId] = System.currentTimeMillis()
        }
    }

    private val actedAt = ConcurrentHashMap<String, Long>()

    /** The app cancelling right after the user acted from the island is the user's dismissal, not a retraction (D-79). */
    fun actedRecently(notificationId: String, withinMs: Long = 10_000L): Boolean =
        actedAt[notificationId]?.let { System.currentTimeMillis() - it <= withinMs } == true

    fun hasReplyTarget(notificationId: String, actionId: String): Boolean =
        actions[notificationId]?.get(actionId)?.remoteInputs?.any { it.allowFreeFormInput } == true

    fun sendReply(
        context: Context,
        notificationId: String,
        actionId: String,
        reply: String
    ): Boolean {
        val target = actions[notificationId]?.get(actionId) ?: return false
        val textInputs = target.remoteInputs.filter { it.allowFreeFormInput }
        if (textInputs.isEmpty() || reply.isBlank()) return false

        val results = Bundle().apply {
            textInputs.forEach { input ->
                putCharSequence(input.resultKey, reply)
            }
        }
        val fillInIntent = Intent()
        RemoteInput.addResultsToIntent(textInputs.toTypedArray(), fillInIntent, results)
        return (NotificationActionDispatch.attempt(true) {
            target.pendingIntent.send(context, 0, fillInIntent, null, null, null, backgroundStartOptions())
        } == NotificationDispatchOutcome.HANDED_TO_APP).also { sent ->
            if (!sent) removeAction(notificationId, actionId, target) else actedAt[notificationId] = System.currentTimeMillis()
        }
    }

    // Android 14+ silently drops activity starts from a PendingIntent sent by a background
    // service unless the sender opts in; the overlay holds SYSTEM_ALERT_WINDOW so it may.
    fun backgroundStartOptions(): Bundle? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ActivityOptions.makeBasic()
                .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                .toBundle()
        } else null

    fun remove(notificationId: String) {
        actions.remove(notificationId)
    }

    fun clear() {
        actions.clear()
        actedAt.clear()
    }

    private fun removeAction(notificationId: String, actionId: String, failedTarget: Target) {
        actions.computeIfPresent(notificationId) { _, current ->
            if (current[actionId] !== failedTarget) current
            else (current - actionId).takeIf { it.isNotEmpty() }
        }
    }
}
