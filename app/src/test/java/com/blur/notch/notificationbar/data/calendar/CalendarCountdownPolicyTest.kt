package com.blur.notch.notificationbar.data.calendar

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CalendarCountdownPolicyTest {
    private val min = 60_000L
    private val now = 1_000_000_000L

    private fun event(id: Long, beginIn: Long, length: Long = 30 * min, declined: Boolean = false) =
        CalendarEvent(id, "E$id", now + beginIn, now + beginIn + length, declined, null, null)

    @Test
    fun findsMeetingLinksAndTrimsPunctuation() {
        assertEquals("https://meet.google.com/abc-defg-hij", CalendarCountdownPolicy.meetingLink(null, "Join: https://meet.google.com/abc-defg-hij."))
        assertEquals("https://us02web.zoom.us/j/123456?pwd=x", CalendarCountdownPolicy.meetingLink("(https://us02web.zoom.us/j/123456?pwd=x)", null))
        assertEquals(
            "https://teams.microsoft.com/l/meetup-join/19%3ameeting",
            CalendarCountdownPolicy.meetingLink("Room 4", "<https://teams.microsoft.com/l/meetup-join/19%3ameeting>"),
        )
        assertNull(CalendarCountdownPolicy.meetingLink("Room 4", "https://example.com/agenda"))
    }

    @Test
    fun picksEarliestEventInsideTheWindowAndSkipsDeclined() {
        val tooFar = event(1, 16 * min)
        val declined = event(2, 5 * min, declined = true)
        val soon = event(3, 10 * min)
        val sooner = event(4, 2 * min)
        assertEquals(4L, CalendarCountdownPolicy.pick(listOf(tooFar, declined, soon, sooner), now)?.eventId)
        assertNull(CalendarCountdownPolicy.pick(listOf(tooFar, declined), now))
    }

    @Test
    fun staysFiveMinutesAfterStartOrUntilAShortEventEnds() {
        assertEquals(3L, CalendarCountdownPolicy.pick(listOf(event(3, -4 * min)), now)?.eventId)
        assertNull(CalendarCountdownPolicy.pick(listOf(event(3, -6 * min)), now))
        assertNull(CalendarCountdownPolicy.pick(listOf(event(3, -3 * min, length = 2 * min)), now))
    }

    @Test
    fun metricRoundsUpAndSaysNowOnceStarted() {
        assertEquals("10m", CalendarCountdownPolicy.metric(now + 9 * min + 1, now))
        assertEquals("1m", CalendarCountdownPolicy.metric(now + 1_000, now))
        assertEquals("Now", CalendarCountdownPolicy.metric(now, now))
        assertEquals(0f, CalendarCountdownPolicy.progress(now + 15 * min, now), 0.001f)
        assertEquals(1f, CalendarCountdownPolicy.progress(now - min, now), 0.001f)
    }
}
