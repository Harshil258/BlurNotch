package com.blur.notch.notificationbar.data.model

import com.blur.notch.notificationbar.data.liveactivity.LiveActivityAlertSettings
import com.blur.notch.notificationbar.data.liveactivity.countOn
import com.blur.notch.notificationbar.data.liveactivity.deviceAlertsOn
import com.blur.notch.notificationbar.data.liveactivity.liveFamiliesOn
import com.blur.notch.notificationbar.data.support.FeedbackPolicy
import com.blur.notch.notificationbar.data.support.RestrictedSettingsHint
import com.blur.notch.notificationbar.service.health.IslandHealthSnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class P1PoliciesTest {
    @Test
    fun deviceAlertsWaitOutDndButPrivacyDotsPass() {
        assertFalse(DeviceAlertPolicy.passesDnd("WIFI", dndOn = true, quietInDnd = true))
        assertTrue(DeviceAlertPolicy.passesDnd("CAMERA", dndOn = true, quietInDnd = true))
        assertTrue(DeviceAlertPolicy.passesDnd("WIFI", dndOn = false, quietInDnd = true))
        assertTrue(DeviceAlertPolicy.passesDnd("WIFI", dndOn = true, quietInDnd = false))
    }

    @Test
    fun restrictedSettingsHintOnlyForSideloadsAfterAFailedTry() {
        assertTrue(RestrictedSettingsHint.shows(33, triedAccessibility = true, accessibilityOn = false, installer = null))
        assertFalse(RestrictedSettingsHint.shows(33, true, false, "com.android.vending"))
        assertFalse(RestrictedSettingsHint.shows(32, true, false, null))
        assertFalse(RestrictedSettingsHint.shows(34, false, false, null))
        assertFalse(RestrictedSettingsHint.shows(34, true, true, null))
    }

    @Test
    fun featureCountsReflectSwitches() {
        val defaults = LiveActivityAlertSettings()
        assertEquals(7 to 7, defaults.liveFamiliesOn())
        assertEquals(11 to 14, defaults.deviceAlertsOn()) // + no-signal alert (P1-9, default on), USB device (P2-6, off)
        assertEquals(6 to 7, defaults.copy(timer = false).liveFamiliesOn())
        assertEquals(1 to 2, listOf(true, false).countOn())
    }

    @Test
    fun supportEmailCarriesIslandHealth() {
        val text = FeedbackPolicy.diagnostics(IslandHealthSnapshot(listenerConnected = false, stopsThisWeek = 3))
        assertTrue(text.contains("Notification access: on yes, running no"))
        assertTrue(text.contains("Stops this week: 3"))
    }
}
