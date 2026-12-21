package com.blur.notch.notificationbar.data.liveactivity

import com.blur.notch.notificationbar.data.model.LiveActivityKind
import com.blur.notch.notificationbar.data.model.NotificationInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OemLiveAndRideMappingTest {

    @Test
    fun hyperOsFocusAndSamsungOngoingActivityKeysAreLive() {
        assertTrue(LiveUpdatePolicy.isOemPromoted(setOf("android.title", "miui.focus.param"), ongoing = true))
        assertTrue(LiveUpdatePolicy.isOemPromoted(setOf("android.ongoingActivityNotiChipText"), ongoing = true))
        assertFalse(LiveUpdatePolicy.isOemPromoted(setOf("miui.focus.param"), ongoing = false))
        assertFalse(LiveUpdatePolicy.isOemPromoted(setOf("android.title", "android.text"), ongoing = true))
    }

    @Test
    fun samsungProgressExtrasFillAMissingProgressBar() {
        assertEquals(40 to 100, LiveUpdatePolicy.samsungProgress(mapOf(
            "android.ongoingActivityNotiProgress" to 40, "android.ongoingActivityNotiProgressMax" to 100)))
        assertNull(LiveUpdatePolicy.samsungProgress(mapOf("android.ongoingActivityNotiProgress" to 40)))
        assertNull(LiveUpdatePolicy.samsungProgress(emptyMap()))
    }

    @Test
    fun uberRideIsARideNotADelivery() {
        val activity = NotificationLiveActivityMapper.map(ride("com.ubercab", "Uber", "Your driver is 3 min away"))
        assertEquals(LiveActivityKind.RIDE, activity?.kind)
    }

    @Test
    fun olaAndInDriverRidesAreRides() {
        assertEquals(LiveActivityKind.RIDE, NotificationLiveActivityMapper.map(ride("com.olacabs.customer", "Ola", "Driver arriving"))?.kind)
        assertEquals(LiveActivityKind.RIDE, NotificationLiveActivityMapper.map(ride("sinet.startup.inDriver", "inDrive", "Trip in progress"))?.kind)
    }

    @Test
    fun ridePackageAloneIsNotEnough() {
        // D-95 signal-first: the package is a secondary signal; an ongoing post with no ride signal is not a ride.
        val idle = ride("com.ubercab", "Uber", "Uber is running")
        assertNotEquals(LiveActivityKind.RIDE, NotificationLiveActivityMapper.map(idle)?.kind)
    }

    @Test
    fun uberEatsAndDoorDashAreDeliveries() {
        assertEquals(LiveActivityKind.DELIVERY, NotificationLiveActivityMapper.map(ride("com.ubercab.eats", "Uber Eats", "Your order is on the way"))?.kind)
        assertEquals(LiveActivityKind.DELIVERY, NotificationLiveActivityMapper.map(ride("com.dd.doordash", "DoorDash", "Out for delivery"))?.kind)
    }

    private fun ride(pkg: String, app: String, text: String) = NotificationInfo(
        id = "$pkg-1", packageName = pkg, appName = app, title = app, text = text, isOngoing = true
    )
}
