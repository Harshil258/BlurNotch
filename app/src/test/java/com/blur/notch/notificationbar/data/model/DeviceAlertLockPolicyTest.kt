package com.blur.notch.notificationbar.data.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceAlertLockPolicyTest {
    @Test
    fun onlyListedAlertsWaitForUnlock() {
        val only = setOf("WIFI")
        assertFalse(DeviceAlertPolicy.passesLock("WIFI", locked = true, onlyUnlocked = only))
        assertTrue(DeviceAlertPolicy.passesLock("WIFI", locked = false, onlyUnlocked = only))
        assertTrue(DeviceAlertPolicy.passesLock("USB", locked = true, onlyUnlocked = only))
        assertTrue(DeviceAlertPolicy.passesLock("WIFI", locked = true, onlyUnlocked = emptySet()))
    }
}
