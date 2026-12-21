package com.blur.notch.notificationbar.data.liveactivity

import com.blur.notch.notificationbar.data.model.LiveActivityKind
import com.blur.notch.notificationbar.data.model.NotificationInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** W3-WORKOUT / W3-TRANSPORT / W3-RAPIDO / W3-ZEPTO (D-95 signal-first). */
class WorkoutTransportMappingTest {

    @Test
    fun runningWorkoutWithChronometerUsesTheStopwatchLayout() {
        val activity = NotificationLiveActivityMapper.map(
            post("com.strava", "Strava", "Run · 2.4 km", showChronometer = true, base = 1_000L)
        )
        assertEquals(LiveActivityKind.STOPWATCH, activity?.kind)
        assertEquals(NotificationLiveActivityMapper.WORKOUT_STYLE, activity?.sourceStyle)
        assertEquals(1_000L, activity?.chronometerBaseElapsedRealtime)
    }

    @Test
    fun workoutCategoryWithProgressUsesTheLiveUpdateLayout() {
        val activity = NotificationLiveActivityMapper.map(
            post("com.example.gym", "Gym", "Set 3 of 5", category = "workout", progressMax = 5)
        )
        assertEquals(LiveActivityKind.LIVE_UPDATE, activity?.kind)
        assertEquals(NotificationLiveActivityMapper.WORKOUT_STYLE, activity?.sourceStyle)
    }

    @Test
    fun fitnessPackageWithoutALiveSignalIsNotAWorkout() {
        val activity = NotificationLiveActivityMapper.map(post("com.google.android.apps.fitness", "Fit", "Syncing"))
        assertNotEquals(LiveActivityKind.STOPWATCH, activity?.kind)
        assertNull(activity?.sourceStyle)
    }

    @Test
    fun mediaTransportCategoryIsNeverARide() {
        val activity = NotificationLiveActivityMapper.map(
            post("com.example.player", "Player", "Song", category = "transport", showChronometer = true)
        )
        assertNotEquals(LiveActivityKind.RIDE, activity?.kind)
    }

    @Test
    fun rapidoCaptainIsARideAndZeptoIsADelivery() {
        assertEquals(
            LiveActivityKind.RIDE,
            NotificationLiveActivityMapper.map(post("com.rapido.passenger", "Rapido", "Captain is 2 min away"))?.kind
        )
        assertEquals(
            LiveActivityKind.DELIVERY,
            NotificationLiveActivityMapper.map(post("com.zeptoconsumerapp", "Zepto", "Your order is on the way"))?.kind
        )
    }

    private fun post(
        pkg: String,
        app: String,
        text: String,
        category: String = "general",
        showChronometer: Boolean = false,
        base: Long = 0L,
        progressMax: Int = 0,
    ) = NotificationInfo(
        id = "$pkg-1", packageName = pkg, appName = app, title = app, text = text, isOngoing = true,
        category = category, showChronometer = showChronometer, chronometerBaseElapsedRealtime = base,
        progressMax = progressMax,
    )
}
