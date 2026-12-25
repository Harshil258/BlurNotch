package com.blur.notch.notificationbar.data.liveactivity

import com.blur.notch.notificationbar.data.model.LiveActivityKind
import com.blur.notch.notificationbar.data.model.NotificationInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationLiveActivityMapperTest {

    @Test
    fun mapsOngoingNavigationNotificationToNavigationActivity() {
        val activity = NotificationLiveActivityMapper.map(
            NotificationInfo(
                id = "maps-1",
                packageName = "com.google.android.apps.maps",
                appName = "Maps",
                title = "Turn right",
                text = "Continue for 400 m",
                category = "navigation",
                isOngoing = true,
                progress = 2,
                progressMax = 4
            )
        )

        assertEquals(LiveActivityKind.NAVIGATION, activity?.kind)
        assertEquals(0.5f, activity?.progress)
        assertEquals("maps-1", activity?.id)
    }

    @Test
    fun mapsDeliveryNotificationToDeliveryActivity() {
        val activity = NotificationLiveActivityMapper.map(
            NotificationInfo(
                id = "delivery-1",
                packageName = "com.swiggy.android",
                appName = "Swiggy",
                title = "Order #12",
                text = "Out for delivery",
                isOngoing = true
            )
        )

        assertEquals(LiveActivityKind.DELIVERY, activity?.kind)
        assertTrue(activity?.subtitle?.contains("delivery", ignoreCase = true) == true)
    }

    @Test
    fun mapsBlinkitLiveOrderChannelUsingSourceFieldsWithoutInventingDriverOrEta() {
        val activity = NotificationLiveActivityMapper.map(
            NotificationInfo(
                id = "blinkit-1",
                packageName = "com.grofers.customerapp",
                appName = "Blinkit",
                title = "Order packed",
                text = "Finding a delivery partner",
                expandedText = "We are finding a delivery partner",
                sourceShortCriticalText = "8 min",
                channelId = "live_order_updates",
                isOngoing = true,
                progress = 75,
                progressMax = 100,
                picturePath = "/tmp/blinkit.png"
            )
        )

        assertEquals(LiveActivityKind.DELIVERY, activity?.kind)
        assertEquals("blinkit", activity?.sourceStyle)
        assertEquals("Order packed", activity?.title)
                assertEquals("8 min", activity?.primaryMetric)
        assertEquals(0.75f, activity?.progress)
        assertEquals("/tmp/blinkit.png", activity?.sourceImagePath)
        assertEquals(null, activity?.secondaryMetric)
        assertEquals(null, activity?.actionPhoneNumber)
    }

    @Test
    fun mapsAuthoritativeClockTimerAndPreservesChronometer() {
        val activity = NotificationLiveActivityMapper.map(
            NotificationInfo(
                id = "timer-1",
                packageName = "com.google.android.deskclock",
                appName = "Clock",
                title = "Tea",
                text = "04:12",
                category = "timer",
                isOngoing = true,
                showChronometer = true,
                chronometerBaseElapsedRealtime = 42_000L,
                chronometerCountDown = true
            )
        )

        assertEquals(LiveActivityKind.TIMER, activity?.kind)
        assertEquals(42_000L, activity?.chronometerBaseElapsedRealtime)
        assertTrue(activity?.chronometerCountDown == true)
    }

    @Test
    fun mapsOngoingScreenRecordingNotification() {
        val activity = NotificationLiveActivityMapper.map(
            NotificationInfo(
                id = "recording-1",
                packageName = "android",
                appName = "System UI",
                title = "Screen recording",
                text = "Tap to stop recording",
                isOngoing = true,
                showChronometer = true
            )
        )

        assertEquals(LiveActivityKind.SCREEN_RECORDING, activity?.kind)
    }

    @Test
    fun mapsKnownVoiceRecorderNotificationOnlyForRecorderPackages() {
        val activity = NotificationLiveActivityMapper.map(
            NotificationInfo(
                id = "voice-1",
                packageName = "com.google.android.apps.recorder",
                appName = "Recorder",
                title = "Recording",
                text = "00:24",
                isOngoing = true
            )
        )

        assertEquals(LiveActivityKind.VOICE_MEMO, activity?.kind)
    }

    @Test
    fun mapsExplicitQuickShareNotificationToNearbyShareActivity() {
        val activity = NotificationLiveActivityMapper.map(
            NotificationInfo(
                id = "share-1",
                packageName = "com.google.android.gms",
                appName = "Google Play services",
                title = "Quick Share",
                text = "Sending to Pixel",
                isOngoing = true,
                progress = 3,
                progressMax = 5
            )
        )

        assertEquals(LiveActivityKind.AIR_DROP, activity?.kind)
        assertEquals(0.6f, activity?.progress)
    }

    @Test
    fun mapsStrictOptionalSystemSurfacesFromKnownNotificationSources() {
        val satellite = NotificationLiveActivityMapper.map(
            NotificationInfo(
                id = "satellite-1",
                packageName = "com.android.phone",
                appName = "Phone",
                title = "Emergency satellite connection",
                text = "Connected via satellite",
                isOngoing = true
            )
        )
        val findMy = NotificationLiveActivityMapper.map(
            NotificationInfo(
                id = "find-my-1",
                packageName = "com.google.android.apps.adm",
                appName = "Locator Device",
                title = "Locator Device",
                text = "Device located",
                isOngoing = true
            )
        )
        val handoff = NotificationLiveActivityMapper.map(
            NotificationInfo(
                id = "handoff-1",
                packageName = "com.microsoft.appmanager",
                appName = "Phone Link",
                title = "Continue on phone",
                text = "Pick up on your phone",
                isOngoing = true
            )
        )
        val mirroring = NotificationLiveActivityMapper.map(
            NotificationInfo(
                id = "mirror-1",
                packageName = "com.android.systemui",
                appName = "System UI",
                title = "Screen mirroring",
                text = "Stop casting",
                isOngoing = true
            )
        )

        assertEquals(LiveActivityKind.SATELLITE, satellite?.kind)
        assertEquals(LiveActivityKind.FIND_MY, findMy?.kind)
        assertEquals(LiveActivityKind.MOVED_TO_PHONE, handoff?.kind)
        assertEquals(LiveActivityKind.SCREEN_MIRRORING_ALERT, mirroring?.kind)
    }

    @Test
    fun doesNotPromoteOptionalSurfaceCopyFromUnknownPackage() {
        val activity = NotificationLiveActivityMapper.map(
            NotificationInfo(
                id = "ordinary-optional-copy",
                packageName = "com.example.messaging",
                appName = "Messages",
                title = "Screen mirroring guide",
                text = "Learn how to cast your screen",
                isOngoing = true
            )
        )

        assertNull(activity)
    }

    @Test
    fun doesNotPromoteNavigationRecordingOrDeliveryCopyFromUnknownPackages() {
        listOf(
            "Navigation route" to "Continue straight",
            "Screen recording guide" to "Recording screen tips",
            "Order update" to "Out for delivery"
        ).forEachIndexed { index, copy ->
            assertNull(
                NotificationLiveActivityMapper.map(
                    NotificationInfo(
                        id = "unknown-$index",
                        packageName = "com.example.messaging",
                        appName = "Messages",
                        title = copy.first,
                        text = copy.second,
                        isOngoing = true
                    )
                )
            )
        }
    }

    @Test
    fun mapsKnownTransitNotificationToTransitActivity() {
        val activity = NotificationLiveActivityMapper.map(
            NotificationInfo(
                id = "transit-1",
                packageName = "com.google.android.apps.maps",
                appName = "Maps",
                title = "Bus 42",
                text = "Arrives at platform 3 in 4 min",
                category = "navigation",
                isOngoing = true
            )
        )

        assertEquals(LiveActivityKind.TRANSIT_ROUTE_ALERT, activity?.kind)
        assertEquals("Bus 42", activity?.title)
    }

    @Test
    fun mapsKnownFlightNotificationToFlightActivity() {
        val activity = NotificationLiveActivityMapper.map(
            NotificationInfo(
                id = "flight-1",
                packageName = "com.flightaware.android.flightaware",
                appName = "FlightAware",
                title = "Flight AA 100",
                text = "Boarding at gate B14",
                isOngoing = true,
                progress = 4,
                progressMax = 10
            )
        )

        assertEquals(LiveActivityKind.FLIGHT, activity?.kind)
        assertEquals(0.4f, activity?.progress)
    }

    @Test
    fun mapsKnownSportsNotificationToSportsActivity() {
        val activity = NotificationLiveActivityMapper.map(
            NotificationInfo(
                id = "sports-1",
                packageName = "com.fotmob.android",
                appName = "FotMob",
                title = "Real Madrid vs Man City",
                text = "Score update · 2 - 1",
                isOngoing = true
            )
        )

        assertEquals(LiveActivityKind.SPORTS, activity?.kind)
        assertEquals("Real Madrid vs Man City", activity?.title)
    }

    @Test
    fun mapsCricketNotificationsToCricketStyleInsteadOfDroppingThem() {
        val activity = NotificationLiveActivityMapper.map(
            NotificationInfo(
                id = "cricket-1",
                packageName = "com.cricbuzz.android",
                appName = "Cricbuzz",
                title = "India vs Australia",
                text = "Live cricket score · IND 120/3 (15.2 overs)",
                isOngoing = true
            )
        )

        assertEquals(LiveActivityKind.SPORTS, activity?.kind)
        assertEquals("cricket", activity?.sourceStyle)
        assertEquals("120/3", activity?.primaryMetric)
        assertEquals("15.2", activity?.secondaryMetric)
    }

    @Test
    fun ignoresOrdinaryOrCompletedNotifications() {
        val notification = NotificationInfo(
            id = "ordinary",
            packageName = "com.example.app",
            appName = "Example",
            title = "Hello",
            text = "World",
            isOngoing = false
        )

        assertNull(NotificationLiveActivityMapper.map(notification))
    }

    @Test
    fun googleMapsProgressStyleUsesRealInstructionAndArrivalWithoutInventedDistance() {
        // Captured on Pixel 6 Pro (Android 16 ProgressStyle).
        val activity = NotificationLiveActivityMapper.map(
            NotificationInfo(
                id = "maps", packageName = "com.google.android.apps.maps", appName = "Maps",
                title = "Head east on Causeway Rd/Singanpor Rd", text = "", subText = "Arrive 2:56 PM",
                category = "navigation", isOngoing = true, progress = 1, progressMax = 7875
            )
        )
        assertEquals(LiveActivityKind.NAVIGATION, activity?.kind)
        assertEquals("Head east on Causeway Rd/Singanpor Rd", activity?.entityName)
        assertEquals("Arrive 2:56 PM", activity?.secondaryMetric)
        assertNull(activity?.primaryMetric)
        assertNull(activity?.statusBadgeText)
    }

    @Test
    fun navigationCarriesExitActionOnEveryUpdate() {
        val activity = NotificationLiveActivityMapper.map(
            NotificationInfo(
                id = "maps", packageName = "com.google.android.apps.maps", appName = "Maps",
                title = "Head east", text = "", subText = "Arrive 3:05 PM", category = "navigation", isOngoing = true,
                hasContentIntent = true,
                actions = listOf(com.blur.notch.notificationbar.data.model.NotificationActionInfo("exit", "Exit navigation"))
            )
        )
        assertEquals("maps", activity?.sourceNotificationId)
        assertEquals(listOf("Exit navigation"), activity?.sourceActions?.map { it.label })
        assertTrue(activity?.sourceHasContentIntent == true)
    }

    @Test
    fun nonOngoingRunningDownloadIsADownloadUntilComplete() {
        // Captured on Pixel 6 Pro: Firebase App Distribution, flags = ONLY_ALERT_ONCE, no category.
        val running = NotificationInfo(
            id = "fad", packageName = "dev.firebase.appdistribution", appName = "App Tester",
            title = "Downloading app…", text = "", channelId = "INSTALL_NOTIFICATIONS",
            isOngoing = false, progress = 42, progressMax = 100
        )
        val activity = NotificationLiveActivityMapper.map(running)
        assertEquals(LiveActivityKind.DOWNLOAD, activity?.kind)
        assertEquals(0.42f, activity?.progress)
        assertNull(NotificationLiveActivityMapper.map(running.copy(progress = 100)))
        assertNull(NotificationLiveActivityMapper.map(running.copy(title = "App download complete", progress = 100)))
        assertNull(NotificationLiveActivityMapper.map(running.copy(title = "Hello", packageName = "com.example.app", channelId = "")))
    }

    @Test
    fun firingTimerIsAlarmAndOutranksTheRunningTimer() {
        fun clock(id: String, countDown: Boolean) = NotificationLiveActivityMapper.map(
            NotificationInfo(
                id = id, packageName = "com.google.android.deskclock", appName = "Clock", title = "", text = "",
                category = "alarm", isOngoing = true, showChronometer = true,
                chronometerBaseElapsedRealtime = 1_000L, chronometerCountDown = countDown,
                channelId = if (countDown) "Timers v2" else "Firing"
            )
        )
        val running = requireNotNull(clock("running", countDown = true))
        val firing = requireNotNull(clock("firing", countDown = false))
        assertEquals(LiveActivityKind.TIMER, running.kind)
        assertEquals(LiveActivityKind.ALARM, firing.kind)
        assertEquals("Timer", firing.title)
        assertEquals("firing", LiveActivityPrioritizer.primary(listOf(running, firing))?.id)
    }

    // Fixture from island_debug/notifications.jsonl (emulator, Android 17 Clock, 2026-11-18).
    @Test
    fun capturedClockFiringAndGroupedRunningTimers() {
        val firing = NotificationInfo(
            id = "0|com.google.android.deskclock|2147483640|null|10161", packageName = "com.google.android.deskclock",
            appName = "Clock", title = "", text = "", category = "alarm", channelId = "Firing", isOngoing = true,
            showChronometer = true, chronometerBaseElapsedRealtime = 63_117_492L, chronometerCountDown = true
        )
        val running = NotificationInfo(
            id = "0|com.google.android.deskclock|2147483641|null|10161", packageName = "com.google.android.deskclock",
            appName = "Clock", title = "", text = "", category = "timer", channelId = "Timers v2", isOngoing = false,
            showChronometer = true, chronometerBaseElapsedRealtime = 63_334_264L, chronometerCountDown = true
        )
        assertEquals(LiveActivityKind.ALARM, NotificationLiveActivityMapper.map(firing)?.kind)
        assertEquals(LiveActivityKind.TIMER, NotificationLiveActivityMapper.map(running)?.kind)
        assertEquals(
            com.blur.notch.notificationbar.data.notification.NotificationEventKind.ONGOING,
            com.blur.notch.notificationbar.data.notification.NotificationEventPolicy.evaluate(running, recognizedActivity = true).kind
        )
    }

    private fun mapped(pkg: String, title: String, text: String, category: String = "general") = NotificationLiveActivityMapper.map(
        NotificationInfo(id = "t", packageName = pkg, appName = "App", title = title, text = text, category = category, isOngoing = true)
    )

    @Test
    fun streetNamesAreNotTransit() {
        listOf("Turn left onto Columbus Ave", "Continue on Business Loop").forEach {
            assertEquals(it, LiveActivityKind.NAVIGATION, mapped("com.google.android.apps.maps", it, "400 m", "navigation")?.kind)
        }
    }

    @Test
    fun aFlightWithoutAStatusClaimsNone() {
        assertNull(mapped("com.flightradar24free", "Flight AI 101", "Gate B14, free cancellation")?.takeIf { it.kind == LiveActivityKind.FLIGHT }?.statusBadgeText)
    }
}
