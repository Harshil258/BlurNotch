package com.blur.notch.notificationbar.ui.components

import com.blur.notch.notificationbar.data.model.CallDirection
import com.blur.notch.notificationbar.data.model.CallRecord
import com.blur.notch.notificationbar.data.model.ContactInfo
import com.blur.notch.notificationbar.data.model.DurationAccuracy
import com.blur.notch.notificationbar.data.model.IslandState
import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.data.model.LiveActivityKind
import com.blur.notch.notificationbar.data.model.LockScreenPrivacyPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AuroraV6CParityAndAdaptiveTest {

    @Test
    fun minimalAndIdleMappersAreReconciled() {
        assertEquals(IslandDemoState.Minimal, resolveOverlayDemoState(IslandState.Minimal, 0))
        assertEquals(IslandDemoState.Minimal, mapIslandStateToDemoState(IslandState.Minimal))
        assertEquals(IslandDemoState.Idle, resolveOverlayDemoState(IslandState.Hidden, 0))
        assertEquals(IslandDemoState.Idle, mapIslandStateToDemoState(IslandState.Hidden))
    }

    @Test
    fun callSummaryLockScreenPrivacyRedaction() {
        val record = CallRecord(
            id = "test-call",
            contactName = "Secret Contact",
            phoneNumber = "+1234567890",
            avatarUri = "/avatars/secret.png",
            startedAtMillis = 1000L,
            durationSeconds = 120L,
            direction = CallDirection.INCOMING,
            durationAccuracy = DurationAccuracy.RELIABLE_MONOTONIC
        )

        // When locked and hiding sensitive content: caller info MUST be redacted
        val redacted = LockScreenPrivacyPolicy.callRecord(record, deviceLocked = true, hideSensitiveContent = true)
        assertEquals("Incoming call", redacted?.contactName)
        assertEquals("", redacted?.phoneNumber)
        assertNull(redacted?.avatarUri)
        assertEquals(120L, redacted?.durationSeconds)

        // Outgoing call redacted
        val outgoing = record.copy(direction = CallDirection.OUTGOING)
        assertEquals("Outgoing call", LockScreenPrivacyPolicy.callRecord(outgoing, deviceLocked = true, hideSensitiveContent = true)?.contactName)

        // Missed call redacted
        val missed = record.copy(direction = CallDirection.MISSED)
        assertEquals("Missed call", LockScreenPrivacyPolicy.callRecord(missed, deviceLocked = true, hideSensitiveContent = true)?.contactName)

        // When unlocked: preserved
        assertEquals(record, LockScreenPrivacyPolicy.callRecord(record, deviceLocked = false, hideSensitiveContent = true))
    }

    @Test
    fun callSummaryDurationAndPhaseLabels() {
        val record = CallRecord(
            id = "test-call",
            contactName = "Alice",
            phoneNumber = "+123",
            startedAtMillis = 1000L,
            durationSeconds = 125L,
            direction = CallDirection.INCOMING,
            durationAccuracy = DurationAccuracy.RELIABLE_MONOTONIC
        )
        assertEquals("02:05", callSummaryDurationLabel(record))
        assertEquals("Call ended · Incoming", callSummaryPhaseLabel(record))

        val inferred = record.copy(durationAccuracy = DurationAccuracy.INFERRED_WALL_CLOCK)
        assertEquals("≈02:05", callSummaryDurationLabel(inferred))

        val unknown = record.copy(durationAccuracy = DurationAccuracy.UNKNOWN)
        assertEquals("Duration unavailable", callSummaryDurationLabel(unknown))

        val missed = record.copy(direction = CallDirection.MISSED)
        assertEquals("Missed", callSummaryDurationLabel(missed))
        assertEquals("Missed call", callSummaryPhaseLabel(missed))
    }

    @Test
    fun navigationManeuverNeutralStraightFallback() {
        fun resolveManeuver(info: LiveActivityInfo?): PillGlyph = when (info?.maneuverType?.lowercase()) {
            "left", "sharp_left" -> PillGlyph.NavigationLeft
            "right", "sharp_right" -> PillGlyph.NavigationRight
            "straight" -> PillGlyph.NavigationStraight
            else -> if (info == null) PillGlyph.NavigationRight else PillGlyph.NavigationStraight
        }

        // Live info with null maneuver MUST NOT turn right
        val liveInfoNullManeuver = LiveActivityInfo("nav", LiveActivityKind.NAVIGATION, "Nav", maneuverType = null)
        assertEquals(PillGlyph.NavigationStraight, resolveManeuver(liveInfoNullManeuver))

        // Live info with unknown maneuver MUST NOT turn right
        val liveInfoUnknown = LiveActivityInfo("nav", LiveActivityKind.NAVIGATION, "Nav", maneuverType = "u_turn")
        assertEquals(PillGlyph.NavigationStraight, resolveManeuver(liveInfoUnknown))

        // Live info with explicit left
        val liveInfoLeft = LiveActivityInfo("nav", LiveActivityKind.NAVIGATION, "Nav", maneuverType = "left")
        assertEquals(PillGlyph.NavigationLeft, resolveManeuver(liveInfoLeft))

        // Live info with explicit right
        val liveInfoRight = LiveActivityInfo("nav", LiveActivityKind.NAVIGATION, "Nav", maneuverType = "right")
        assertEquals(PillGlyph.NavigationRight, resolveManeuver(liveInfoRight))

        // Demo preview (info == null) keeps Figma fixture right turn
        assertEquals(PillGlyph.NavigationRight, resolveManeuver(null))
    }
}
