package com.blur.notch.notificationbar.data.liveactivity

import com.blur.notch.notificationbar.data.model.LiveActivityKind
import com.blur.notch.notificationbar.data.model.defaultTransientDurationMillis
import org.junit.Assert.assertEquals
import org.junit.Test

class UnlockAnimationTimingTest {
    @Test
    fun unlockPlaysIn960msAndSnapsUnderReducedMotion() {
        assertEquals(960, UnlockAnimationTiming.animationMillis(reducedMotion = false))
        assertEquals(1300, UnlockAnimationTiming.animationMillis(reducedMotion = false, biometric = false))
        assertEquals(0, UnlockAnimationTiming.animationMillis(reducedMotion = true))
    }

    @Test
    fun lottieSpeedStretchesTheClipTo960ms() {
        assertEquals(2f, UnlockAnimationTiming.lottieSpeed(1920f), 0.0001f)
        assertEquals(1f, UnlockAnimationTiming.lottieSpeed(null), 0f)
        assertEquals(1f, UnlockAnimationTiming.lottieSpeed(0f), 0f)
    }

    @Test
    fun faceUnlockIslandStillHoldsFor1500ms() {
        assertEquals(1500L, LiveActivityKind.FACE_UNLOCK.defaultTransientDurationMillis)
    }
}
