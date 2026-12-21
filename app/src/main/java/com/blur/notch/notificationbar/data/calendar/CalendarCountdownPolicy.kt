package com.blur.notch.notificationbar.data.calendar

import kotlin.math.ceil

/** One calendar instance as read from `CalendarContract.Instances` (no other field leaves the device or the process). */
data class CalendarEvent(
    val eventId: Long,
    val title: String,
    val begin: Long,
    val end: Long,
    val declined: Boolean,
    val location: String?,
    val description: String?,
)

/**
 * D-132 meeting countdown (Pro): the next timed event shows as a live activity from [LEAD_MILLIS] before it starts
 * until [GRACE_MILLIS] after (or its end, if sooner). Declined events never show. A Meet/Zoom/Teams/Webex/Whereby
 * link in the location or description becomes a Join button.
 */
object CalendarCountdownPolicy {
    const val LEAD_MILLIS = 15 * 60_000L
    const val GRACE_MILLIS = 5 * 60_000L

    private val linkRegex = Regex(
        """https?://(?:meet\.google\.com/[a-z0-9-]+|[\w.-]*zoom\.us/(?:j|my|w)/\S+|teams\.microsoft\.com/l/meetup-join/\S+|teams\.live\.com/meet/\S+|[\w.-]*webex\.com/\S+|whereby\.com/\S+)""",
        RegexOption.IGNORE_CASE,
    )

    fun meetingLink(vararg texts: String?): String? = texts.asSequence().filterNotNull()
        .mapNotNull { linkRegex.find(it)?.value?.trimEnd(')', '>', '.', ',', '"', '\'', ']') }
        .firstOrNull()

    fun showUntil(event: CalendarEvent): Long = minOf(event.begin + GRACE_MILLIS, event.end.coerceAtLeast(event.begin + 60_000L))

    fun pick(events: List<CalendarEvent>, nowMillis: Long): CalendarEvent? = events
        .filter { !it.declined && nowMillis >= it.begin - LEAD_MILLIS && nowMillis < showUntil(it) }
        .minByOrNull { it.begin }

    /** Compact value: whole minutes left rounded up ("9m"), or "Now" once it has started. */
    fun metric(begin: Long, nowMillis: Long): String =
        if (nowMillis >= begin) "Now" else "${ceil((begin - nowMillis) / 60_000.0).toInt().coerceAtLeast(1)}m"

    /** 0 at the start of the lead window, 1 at the start of the event. */
    fun progress(begin: Long, nowMillis: Long): Float =
        (1f - (begin - nowMillis).toFloat() / LEAD_MILLIS).coerceIn(0f, 1f)
}
