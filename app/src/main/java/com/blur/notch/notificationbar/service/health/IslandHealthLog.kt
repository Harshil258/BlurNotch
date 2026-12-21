package com.blur.notch.notificationbar.service.health

import android.content.Context
import android.os.SystemClock
import kotlin.math.abs

/**
 * D-100: when Android stopped or restarted the island. START = a normal start (boot, update, first enable);
 * RESTART = the accessibility service rebound in the same boot and install (the OS killed it); STOPPED = an
 * unbind, a listener disconnect or the paused notice. Kept on the phone only, last [MAX_ENTRIES].
 */
object IslandHealthLog {
    enum class Kind { START, RESTART, STOPPED }
    data class Entry(val kind: Kind, val atMillis: Long, val reason: String = "")

    private const val PREFS = "island_health"
    private const val KEY_LOG = "stop_log"
    private const val KEY_BOOT = "last_boot_at"
    private const val KEY_INSTALL = "last_install_at"
    private const val SAME_BOOT_MS = 60_000L
    private const val BURST_MS = 120_000L
    const val REASON_USER_DISABLED = "user_disabled"
    const val DAY_MS = 86_400_000L
    const val WEEK_MS = 7 * DAY_MS
    private const val MAX_ENTRIES = 60

    fun classifyConnect(previousBootAt: Long?, previousInstallAt: Long?, bootAt: Long, installAt: Long): Kind =
        if (previousBootAt != null && abs(previousBootAt - bootAt) <= SAME_BOOT_MS && previousInstallAt == installAt) Kind.RESTART
        else Kind.START

    /**
     * Stops in the window; a stop and its restart within 2 min are one event. The user turning the island off
     * ([REASON_USER_DISABLED]) and the RESTART when they turn it back on are not Android stopping it.
     */
    fun stopsWithin(entries: List<Entry>, nowMillis: Long, windowMillis: Long = WEEK_MS): Int {
        var count = 0
        var lastAt = Long.MIN_VALUE
        var userOff = false
        entries.filter { it.atMillis in (nowMillis - windowMillis + 1)..nowMillis }
            .sortedBy { it.atMillis }
            .forEach {
                val skip = it.kind == Kind.START || it.reason == REASON_USER_DISABLED || (userOff && it.kind == Kind.RESTART)
                userOff = it.reason == REASON_USER_DISABLED
                if (skip) return@forEach
                if (lastAt == Long.MIN_VALUE || it.atMillis - lastAt > BURST_MS) count++
                lastAt = it.atMillis
            }
        return count
    }

    fun encode(entries: List<Entry>): String = entries.joinToString("\n") {
        "${it.kind.name},${it.atMillis},${it.reason.replace(Regex("[,\\n\\r]"), " ").trim()}"
    }

    fun decode(raw: String?): List<Entry> = raw.orEmpty().lineSequence().mapNotNull { line ->
        val parts = line.split(',', limit = 3)
        val kind = parts.getOrNull(0)?.let { name -> Kind.entries.firstOrNull { it.name == name } } ?: return@mapNotNull null
        val at = parts.getOrNull(1)?.toLongOrNull() ?: return@mapNotNull null
        Entry(kind, at, parts.getOrNull(2).orEmpty())
    }.toList()

    fun recordConnect(context: Context) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        val bootAt = now - SystemClock.elapsedRealtime()
        val installAt = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime
        }.getOrDefault(0L)
        val kind = classifyConnect(
            prefs.getLong(KEY_BOOT, -1L).takeIf { it >= 0L }, prefs.getLong(KEY_INSTALL, -1L).takeIf { it >= 0L }, bootAt, installAt
        )
        prefs.edit().putLong(KEY_BOOT, bootAt).putLong(KEY_INSTALL, installAt).apply()
        append(context, Entry(kind, now, if (kind == Kind.RESTART) "service_rebound" else ""))
    }

    fun recordStop(context: Context, reason: String) = append(context, Entry(Kind.STOPPED, System.currentTimeMillis(), reason))

    fun stopsThisWeek(context: Context): Int = stopsWithin(read(context), System.currentTimeMillis())

    /** W3: Home's "Stopped 2× in 24 h" row. */
    fun stopsLastDay(context: Context): Int = stopsWithin(read(context), System.currentTimeMillis(), DAY_MS)

    /** W3: "Clear history" on Home's stop detail. Boot/install markers stay so the next connect is still classified. */
    @Synchronized
    fun clear(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_LOG).apply()
    }

    private fun read(context: Context): List<Entry> =
        decode(context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_LOG, null))

    @Synchronized
    private fun append(context: Context, entry: Entry) {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cutoff = entry.atMillis - WEEK_MS
        val kept = (decode(prefs.getString(KEY_LOG, null)) + entry).filter { it.atMillis > cutoff }.takeLast(MAX_ENTRIES)
        prefs.edit().putString(KEY_LOG, encode(kept)).apply()
    }
}
