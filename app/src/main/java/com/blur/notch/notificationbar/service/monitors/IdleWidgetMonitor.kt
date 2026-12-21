package com.blur.notch.notificationbar.service.monitors

import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.ui.island.system.IdleWidgetInfo
import com.blur.notch.notificationbar.ui.island.system.IdleWidgetKind
import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.TrafficStats
import android.os.SystemClock
import android.provider.CalendarContract
import android.text.format.DateFormat
import android.text.format.DateUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * D-37 idle widgets: opt-in (empty set = off, nothing runs). Every [TURN_MS] the next enabled widget
 * that has something to say takes the idle pill; unread, DND, alarm and net speed sit out when empty.
 * The calendar is read once per hour (the hourly tick) and only with READ_CALENDAR already granted.
 */
class IdleWidgetMonitor(
    context: Context,
    private val scope: CoroutineScope,
    private val unreadCount: StateFlow<Int>,
) {
    private val appContext = context.applicationContext
    private val preferences = AuroraPreferences(appContext)
    private val _widget = MutableStateFlow<IdleWidgetInfo?>(null)
    val widget: StateFlow<IdleWidgetInfo?> = _widget.asStateFlow()
    private var job: Job? = null

    private var nextEvent: Pair<String, Long>? = null
    private var calendarReadAt = 0L
    private var lastBytes = Pair(TrafficStats.getTotalRxBytes(), TrafficStats.getTotalTxBytes())
    private var lastBytesAt = SystemClock.elapsedRealtime()
    private var speedShown = false

    fun start() {
        if (job != null) return
        job = scope.launch {
            preferences.ensureIdleClockAndDateOff()
            preferences.idleWidgets.collectLatest { names ->
                val kinds = IdleWidgetKind.entries.filter { it.name in names }
                if (kinds.isEmpty()) { _widget.value = null; return@collectLatest }
                var turn = 0
                while (true) {
                    val ready = withContext(Dispatchers.IO) { kinds.mapNotNull(::read) }
                    _widget.value = ready.getOrNull(turn++ % ready.size.coerceAtLeast(1))
                    delay(TURN_MS)
                }
            }
        }
    }

    fun close() {
        job?.cancel(); job = null
        _widget.value = null
    }

    private fun read(kind: IdleWidgetKind): IdleWidgetInfo? = when (kind) {
        IdleWidgetKind.CLOCK -> time(System.currentTimeMillis()).let { IdleWidgetInfo(kind, it) }
        IdleWidgetKind.DATE -> {
            val now = System.currentTimeMillis()
            val weekday = DateFormat.format("EEE", now).toString().uppercase(Locale.getDefault())
            val event = upcomingEvent(now)
            if (event != null) IdleWidgetInfo(kind, time(event.second), weekday, description = "${event.first} ${time(event.second)}")
            else IdleWidgetInfo(kind, DateFormat.format("d", now).toString(), weekday,
                description = DateUtils.formatDateTime(appContext, now, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_WEEKDAY))
        }
        IdleWidgetKind.ALARM -> appContext.getSystemService(AlarmManager::class.java)?.nextAlarmClock?.triggerTime
            ?.takeIf { it - System.currentTimeMillis() in 0..DateUtils.DAY_IN_MILLIS }
            ?.let { IdleWidgetInfo(kind, time(it)) }
        IdleWidgetKind.NET_SPEED -> netSpeed()
        IdleWidgetKind.UNREAD -> unreadCount.value.takeIf { it > 0 }?.let { IdleWidgetInfo(kind, if (it > 99) "99+" else "$it") }
        IdleWidgetKind.DND -> appContext.getSystemService(NotificationManager::class.java)?.currentInterruptionFilter
            ?.takeIf { it != NotificationManager.INTERRUPTION_FILTER_ALL && it != NotificationManager.INTERRUPTION_FILTER_UNKNOWN }
            ?.let { IdleWidgetInfo(kind, com.blur.notch.notificationbar.ui.localization.AppLocaleContext.wrap(appContext).getString(R.string.island_value_on), description = com.blur.notch.notificationbar.ui.localization.AppLocaleContext.wrap(appContext).getString(R.string.idle_widget_dnd)) }
    }

    private fun time(millis: Long) = DateFormat.format(if (DateFormat.is24HourFormat(appContext)) "H:mm" else "h:mm", millis).toString()

    /** Busier direction over the last turn; shows from 50 KB/s, hides below 80 % of that so it does not flicker. */
    private fun netSpeed(): IdleWidgetInfo? {
        val now = SystemClock.elapsedRealtime()
        val bytes = Pair(TrafficStats.getTotalRxBytes(), TrafficStats.getTotalTxBytes())
        val seconds = ((now - lastBytesAt) / 1000f).coerceAtLeast(1f)
        val down = ((bytes.first - lastBytes.first) / seconds).toLong()
        val up = ((bytes.second - lastBytes.second) / seconds).toLong()
        lastBytes = bytes; lastBytesAt = now
        val speed = maxOf(down, up)
        speedShown = if (speedShown) speed * 100 >= SPEED_THRESHOLD * 80 else speed >= SPEED_THRESHOLD
        if (!speedShown) return null
        val text = if (speed >= 1_000_000) String.format(Locale.getDefault(), "%.1fM", speed / 1_000_000f) else "${speed / 1000}K"
        return IdleWidgetInfo(IdleWidgetKind.NET_SPEED, text, down = down >= up, description = "$text B/s")
    }

    private fun upcomingEvent(now: Long): Pair<String, Long>? {
        if (appContext.checkSelfPermission(Manifest.permission.READ_CALENDAR) != PackageManager.PERMISSION_GRANTED) return null
        val cached = nextEvent
        if (now - calendarReadAt < DateUtils.HOUR_IN_MILLIS && (cached == null || cached.second > now)) return cached
        calendarReadAt = now
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon()
            .appendPath(now.toString()).appendPath((now + DateUtils.DAY_IN_MILLIS).toString()).build()
        nextEvent = runCatching {
            appContext.contentResolver.query(uri, arrayOf(CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN),
                "${CalendarContract.Instances.ALL_DAY} = 0 AND ${CalendarContract.Instances.BEGIN} >= ?", arrayOf(now.toString()),
                "${CalendarContract.Instances.BEGIN} ASC")?.use { c -> if (c.moveToFirst()) c.getString(0).orEmpty() to c.getLong(1) else null }
        }.getOrNull()
        return nextEvent
    }

    private companion object {
        const val TURN_MS = 6_000L
        const val SPEED_THRESHOLD = 50_000L
    }
}
