package com.blur.notch.notificationbar.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceAlertPolicyTest {

    @Test
    fun usbDeviceDiffNamesAttachAndDetach() {
        assertNull(DeviceAlertPolicy.usbDeviceChange(null, mapOf("/dev/bus/usb/001/002" to "Keyboard")))
        assertEquals(DeviceAlertPolicy.UsbDeviceChange(true, "Keyboard"),
            DeviceAlertPolicy.usbDeviceChange(emptyMap(), mapOf("/dev/bus/usb/001/002" to " Keyboard ")))
        assertEquals(DeviceAlertPolicy.UsbDeviceChange(false, null),
            DeviceAlertPolicy.usbDeviceChange(mapOf("a" to ""), emptyMap()))
        assertNull(DeviceAlertPolicy.usbDeviceChange(mapOf("a" to "X"), mapOf("a" to "X")))
    }

    @Test
    fun batteryFullLatchesOnceWhilePlugged() {
        val first = DeviceAlertPolicy.fullLatched(false, status = 5, percent = 100, plugged = true)
        assertTrue(first)
        assertTrue(DeviceAlertPolicy.fullLatched(first, status = 2, percent = 99, plugged = true))
        assertFalse(DeviceAlertPolicy.fullLatched(first, status = 3, percent = 99, plugged = false))
        assertFalse(DeviceAlertPolicy.fullLatched(false, status = 2, percent = 80, plugged = true))
    }

    @Test
    fun bluetoothLowAtTwentyAndRearmsAbove() {
        assertTrue(DeviceAlertPolicy.bluetoothLow(20, wasLow = false))
        assertFalse(DeviceAlertPolicy.bluetoothLow(21, wasLow = true))
        assertTrue(DeviceAlertPolicy.bluetoothLow(-1, wasLow = true))
    }

    @Test
    fun packageChangesIgnoreUpdates() {
        assertEquals(DeviceAlertPolicy.PackageChange.INSTALLED,
            DeviceAlertPolicy.packageChange("android.intent.action.PACKAGE_ADDED", replacing = false))
        assertNull(DeviceAlertPolicy.packageChange("android.intent.action.PACKAGE_ADDED", replacing = true))
        assertEquals(DeviceAlertPolicy.PackageChange.REMOVED,
            DeviceAlertPolicy.packageChange("android.intent.action.PACKAGE_FULLY_REMOVED", replacing = false))
        assertNull(DeviceAlertPolicy.packageChange("android.intent.action.PACKAGE_REMOVED", replacing = false))
    }

    @Test
    fun rotationLockIsAccelerometerOff() {
        assertTrue(DeviceAlertPolicy.rotationLocked(0))
        assertFalse(DeviceAlertPolicy.rotationLocked(1))
    }

    @Test
    fun gestureOpenAppActionCarriesAValidPackage() {
        assertEquals("com.spotify.music", GestureActionCatalog.openAppPackage(GestureActionCatalog.openApp("com.spotify.music")))
        assertNull(GestureActionCatalog.openAppPackage("OPEN_APP:../etc"))
        assertNull(GestureActionCatalog.openAppPackage("HOME"))
    }

    // Old: SystemEventMonitor emitted the package name as the value.
    // Review fix 10: an uninstalled app has no label left to read; never show its raw package name.
    @Test
    fun reveals_bug_removedAppAlertNeverShowsThePackageName() {
        assertNull(DeviceAlertPolicy.removedLabel("com.example.game", cachedLabel = null))
        assertNull(DeviceAlertPolicy.removedLabel("com.example.game", cachedLabel = "com.example.game"))
        assertEquals("Game", DeviceAlertPolicy.removedLabel("com.example.game", cachedLabel = "Game"))
    }

    // P1-9: no signal / back only between two known readings; radio off (airplane) never alerts.
    @Test
    fun signalAlertsOnlyOnRealChanges() {
        assertEquals(true, DeviceAlertPolicy.signalInService(0))
        assertEquals(false, DeviceAlertPolicy.signalInService(1))
        assertEquals(false, DeviceAlertPolicy.signalInService(2))
        assertNull(DeviceAlertPolicy.signalInService(3))
        assertTrue(DeviceAlertPolicy.signalChanged(true, false))
        assertTrue(DeviceAlertPolicy.signalChanged(false, true))
        assertFalse(DeviceAlertPolicy.signalChanged(null, false))
        assertFalse(DeviceAlertPolicy.signalChanged(true, null))
        assertFalse(DeviceAlertPolicy.signalChanged(true, true))
    }

    // P2-6: the USB alert names what the cable does.
    @Test
    fun usbModeFromStateExtras() {
        assertEquals(DeviceAlertPolicy.UsbMode.FILE_TRANSFER, DeviceAlertPolicy.usbMode(mtp = true, ptp = false, rndis = false, midi = false))
        assertEquals(DeviceAlertPolicy.UsbMode.TETHERING, DeviceAlertPolicy.usbMode(mtp = false, ptp = false, rndis = true, midi = false))
        assertEquals(DeviceAlertPolicy.UsbMode.CHARGING, DeviceAlertPolicy.usbMode(mtp = false, ptp = false, rndis = false, midi = false))
    }

    // D-133: face unlock (front camera while locked) is not a camera privacy alert.
    @Test
    fun faceUnlockIsNotCameraUse() {
        assertTrue(com.blur.notch.notificationbar.service.monitors.FaceScanPolicy.isFaceUnlock(frontCamera = true, keyguardLocked = true))
        assertFalse(com.blur.notch.notificationbar.service.monitors.FaceScanPolicy.isFaceUnlock(frontCamera = true, keyguardLocked = false))
        assertFalse(com.blur.notch.notificationbar.service.monitors.FaceScanPolicy.isFaceUnlock(frontCamera = false, keyguardLocked = true))
    }

    // D-138 hook: dispatcher sources map to the gesture names the rules store; rules survive a JSON round trip.
    @Test
    fun gestureRulesHookSourcesAndStorage() {
        assertEquals("SINGLE_TAP", GestureRuleEngine.gestureForSource("overlay_tap"))
        assertEquals("SWIPE_LEFT", GestureRuleEngine.gestureForSource("overlay_swipe_left"))
        assertNull(GestureRuleEngine.gestureForSource("overlay_companion_tap"))
        val rules = listOf(GestureRule("SINGLE_TAP", listOf(RuleCondition(RuleConditionKind.LOCKED)), GestureActionCatalog.PLAY_PAUSE))
        assertEquals(rules, GestureRuleEngine.decode(GestureRuleEngine.encode(rules)))
        assertEquals(emptyList<GestureRule>(), GestureRuleEngine.decode("not json"))
        assertEquals(GestureActionCatalog.PLAY_PAUSE,
            GestureRuleEngine.resolve(GestureRuleEngine.decode(GestureRuleEngine.encode(rules)), "SINGLE_TAP", RuleContext(locked = true), ""))
    }
}
