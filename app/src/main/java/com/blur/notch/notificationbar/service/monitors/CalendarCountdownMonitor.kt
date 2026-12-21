package com.blur.notch.notificationbar.service.monitors

import android.Manifest
import android.app.PendingIntent
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.CalendarContract
import android.text.format.DateFormat
import com.blur.notch.notificationbar.data.calendar.CalendarCountdownPolicy
import com.blur.notch.notificationbar.data.calendar.CalendarEvent
import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.data.model.LiveActivityKind
import com.blur.notch.notificationbar.data.model.NotificationActionInfo
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.data.premium.Entitlements
import com.blur.notch.notificationbar.data.premium.Feature
import com.blur.notch.notificationbar.service.IslandStateManager
import com.blur.notch.notificationbar.service.NotificationActionRegistry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * D-132: posts the next meeting as a live activity. Runs only while the user turned it on, holds READ_CALENDAR and
 * can use [Feature.CALENDAR_COUNTDOWN]; reads the calendar once a minute, on-device only. Started by the
 * notification listener (always bound while the island works) so it needs no service of its own.
 */
object CalendarCountdownMonitor {
    private const val ACTIVITY_ID = "calendar-countdown"
    private const val TICK_MS = 60_000L
    private var job: Job? = null
    private var posted = false

    fun start(context: Context, scope: CoroutineScope) {
        if (job?.isActive == true) return
        val app = context.applicationContext
        val preferences = AuroraPreferences(app)
        val entitlements = Entitlements.getInstance(app)
        job = scope.launch {
            preferences.calendarCountdown.collectLatest { on ->
                while (on) {
                    val allowed = app.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED &&
                        entitlements.canUseResolved(Feature.CALENDAR_COUNTDOWN)
                    val now = System.currentTimeMillis()
                    val event = if (allowed) withContext(Dispatchers.IO) { read(app, now) }?.let { CalendarCountdownPolicy.pick(it, now) } else null
                    if (event != null) post(app, event, now) else clear()
                    delay(TICK_MS)
                }
                clear()
            }
        }
    }

    fun stop() {
        job?.cancel(); job = null
        clear()
    }

    private fun clear() {
        if (!posted) return
        posted = false
        IslandStateManager.clearLiveActivity(ACTIVITY_ID)
    }

    private fun read(context: Context, now: Long): List<CalendarEvent>? = runCatching {
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon()
            .appendPath((now - CalendarCountdownPolicy.GRACE_MILLIS * 2).toString())
            .appendPath((now + CalendarCountdownPolicy.LEAD_MILLIS).toString()).build()
        val columns = arrayOf(
            CalendarContract.Instances.EVENT_ID, CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN,
            CalendarContract.Instances.END, CalendarContract.Instances.SELF_ATTENDEE_STATUS,
            CalendarContract.Instances.EVENT_LOCATION, CalendarContract.Instances.DESCRIPTION,
        )
        context.contentResolver.query(uri, columns, "${CalendarContract.Instances.ALL_DAY} = 0", null,
            "${CalendarContract.Instances.BEGIN} ASC")?.use { c ->
            buildList {
                while (c.moveToNext()) add(
                    CalendarEvent(
                        eventId = c.getLong(0), title = c.getString(1).orEmpty(), begin = c.getLong(2), end = c.getLong(3),
                        declined = c.getInt(4) == CalendarContract.Attendees.ATTENDEE_STATUS_DECLINED,
                        location = c.getString(5), description = c.getString(6),
                    )
                )
            }
        }
    }.getOrNull()

    private fun post(context: Context, event: CalendarEvent, now: Long) {
        val eventUri = ContentUris.withAppendedId(CalendarContract.Events.CONTENT_URI, event.eventId)
        val openIntent = Intent(Intent.ACTION_VIEW, eventUri)
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, event.begin)
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, event.end)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val calendarPackage = context.packageManager.resolveActivity(openIntent, 0)?.activityInfo?.packageName
        val sourceId = "$ACTIVITY_ID|${calendarPackage ?: context.packageName}|${event.eventId}"
        val link = CalendarCountdownPolicy.meetingLink(event.location, event.description)
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val targets = buildMap {
            put("open", NotificationActionRegistry.Target(PendingIntent.getActivity(context, 7101, openIntent, flags)))
            if (link != null) {
                val joinIntent = Intent(Intent.ACTION_VIEW, Uri.parse(link)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                put("join", NotificationActionRegistry.Target(PendingIntent.getActivity(context, 7102, joinIntent, flags)))
            }
        }
        NotificationActionRegistry.replace(sourceId, targets)
        val time = DateFormat.format(if (DateFormat.is24HourFormat(context)) "H:mm" else "h:mm a", event.begin).toString()
        val started = now >= event.begin
        IslandStateManager.postLiveActivity(
            LiveActivityInfo(
                id = ACTIVITY_ID,
                kind = LiveActivityKind.LIVE_UPDATE,
                title = event.title.ifBlank { "Event" },
                subtitle = if (started) "Started at $time" else "Starts at $time",
                progress = CalendarCountdownPolicy.progress(event.begin, now),
                primaryMetric = CalendarCountdownPolicy.metric(event.begin, now),
                expiresAtMillis = CalendarCountdownPolicy.showUntil(event),
                sourceNotificationId = sourceId,
                sourceActionId = if (link != null) "join" else "open",
                sourceActions = buildList {
                    if (link != null) add(NotificationActionInfo(id = "join", label = "Join"))
                    add(NotificationActionInfo(id = "open", label = "Open"))
                },
                sourceHasContentIntent = true,
                sourcePackage = calendarPackage,
                isLiveSource = true,
            )
        )
        posted = true
    }
}
