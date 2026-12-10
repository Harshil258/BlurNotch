package com.blur.notch.notificationbar.service

import com.blur.notch.notificationbar.BuildConfig
import android.app.Notification
import android.content.Context
import android.os.Build
import android.os.Bundle
import android.os.Parcelable
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Executors

// Debug-only JSONL dump of every notification event the island sees.
// Pull: adb pull /sdcard/Android/data/<appId>/files/island_debug/
object NotificationDebugRecorder {
    private const val MAX_BYTES = 5L * 1024 * 1024
    private val io = Executors.newSingleThreadExecutor()

    private data class RankingSnapshot(val importance: Int, val matchesFilter: Boolean, val suspended: Boolean)

    fun posted(context: Context, sbn: StatusBarNotification, ranking: NotificationListenerService.Ranking?) =
        record(context, "posted", sbn, ranking, removalReason = null)

    fun removed(context: Context, sbn: StatusBarNotification, reason: Int) =
        record(context, "removed", sbn, ranking = null, removalReason = reason)

    private fun record(
        context: Context,
        event: String,
        sbn: StatusBarNotification,
        ranking: NotificationListenerService.Ranking?,
        removalReason: Int?
    ) {
        if (!BuildConfig.DEBUG) return
        val dir = context.getExternalFilesDir("island_debug") ?: return
        // Ranking objects are reused by the caller; copy the values before leaving this thread.
        val rank = ranking?.let {
            RankingSnapshot(
                it.importance,
                it.matchesInterruptionFilter(),
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && it.isSuspended
            )
        }
        val at = System.currentTimeMillis()
        io.execute {
            runCatching {
                val line = runCatching { toJson(event, at, sbn, rank, removalReason).toString() }
                    .getOrElse { JSONObject().put("event", event).put("error", it.message).toString() }
                val file = File(dir, "notifications.jsonl")
                if (file.length() > MAX_BYTES) file.renameTo(File(dir, "notifications.old.jsonl"))
                file.appendText(line + "\n")
            }
        }
    }

    private fun toJson(event: String, at: Long, sbn: StatusBarNotification, rank: RankingSnapshot?, removalReason: Int?): JSONObject {
        val n = sbn.notification
        return JSONObject()
            .put("event", event)
            .put("at", at)
            .put("key", sbn.key)
            .put("pkg", sbn.packageName)
            .put("user", sbn.user?.toString())
            .put("id", sbn.id)
            .put("tag", sbn.tag)
            .put("postTime", sbn.postTime)
            .put("when", n.`when`)
            .put("ongoing", sbn.isOngoing)
            .put("clearable", sbn.isClearable)
            .put("groupKey", sbn.groupKey)
            .put("group", n.group)
            .put("isGroupSummary", n.flags and Notification.FLAG_GROUP_SUMMARY != 0)
            .put("flags", n.flags)
            .put("category", n.category)
            .put("channel", if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) n.channelId else null)
            .put("priority", @Suppress("DEPRECATION") n.priority)
            .put("visibility", n.visibility)
            .put("hasPublicVersion", n.publicVersion != null)
            .put("hasContentIntent", n.contentIntent != null)
            .put("hasFullScreenIntent", n.fullScreenIntent != null)
            .put("bubble", n.flags and Notification.FLAG_BUBBLE != 0)
            .put("hasBubbleMetadata", Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && n.bubbleMetadata != null)
            .put("hasCustomView", @Suppress("DEPRECATION") (n.contentView != null || n.bigContentView != null))
            .put("removalReason", removalReason)
            .put("ranking", rank?.let {
                JSONObject().put("importance", it.importance)
                    .put("matchesInterruptionFilter", it.matchesFilter)
                    .put("isSuspended", it.suspended)
            })
            .put("actions", JSONArray().apply {
                n.actions?.forEach { a ->
                    put(JSONObject()
                        .put("title", a.title?.toString())
                        .put("remoteInputs", a.remoteInputs?.size ?: 0)
                        .put("choices", a.remoteInputs?.sumOf { it.choices?.size ?: 0 } ?: 0)
                        .put("semantic", if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) a.semanticAction else null)
                        .put("contextual", Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && a.isContextual))
                }
            })
            .put("senders", JSONArray().apply {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    @Suppress("DEPRECATION")
                    n.extras?.getParcelableArray(Notification.EXTRA_MESSAGES)?.filterIsInstance<Bundle>()?.forEach { m ->
                        @Suppress("DEPRECATION")
                        put(m.getParcelable<android.app.Person>("sender_person")?.name?.toString() ?: m.getCharSequence("sender")?.toString())
                    }
                }
            })
            .put("extras", bundleToJson(n.extras, depth = 0))
    }

    private fun bundleToJson(bundle: Bundle?, depth: Int): JSONObject {
        val out = JSONObject()
        if (bundle == null || depth > 3) return out
        for (k in bundle.keySet()) {
            @Suppress("DEPRECATION") val v = runCatching { bundle.get(k) }.getOrNull()
            out.put(k, valueToJson(v, depth))
        }
        return out
    }

    private fun valueToJson(v: Any?, depth: Int): Any? = when (v) {
        null -> JSONObject.NULL
        is Bundle -> bundleToJson(v, depth + 1)
        is CharSequence, is Number, is Boolean -> v.toString()
        is Array<*> -> JSONArray().apply { v.forEach { put(valueToJson(it, depth + 1)) } }
        is List<*> -> JSONArray().apply { v.forEach { put(valueToJson(it, depth + 1)) } }
        is IntArray -> JSONArray(v.toList())
        is LongArray -> JSONArray(v.toList())
        is Parcelable -> "<${v.javaClass.simpleName}>"
        else -> "<${v.javaClass.simpleName}> $v".take(300)
    }
}
