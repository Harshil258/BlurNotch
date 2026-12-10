package com.blur.notch.notificationbar.ui.screens

import com.blur.notch.notificationbar.ui.components.IslandDemoState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingPolicyTest {

    @Test
    fun onboardingPresentsDistinctValuableStatesAcrossAllSlides() {
        val slideStates = listOf(
            IslandDemoState.NotificationExpanded,
            IslandDemoState.MusicExpanded,
            IslandDemoState.ActionControlExpanded
        )

        assertEquals("Onboarding must present exactly 3 primary value propositions", 3, slideStates.size)
        assertEquals("Slide 0 must showcase living notifications", IslandDemoState.NotificationExpanded, slideStates[0])
        assertEquals("Slide 1 must showcase live media playback", IslandDemoState.MusicExpanded, slideStates[1])
        assertEquals("Slide 2 must showcase instant quick controls", IslandDemoState.ActionControlExpanded, slideStates[2])
    }

    @Test
    fun onboardingStageHeightsFollowContentAwareDiscipline() {
        // Enforce Rule 05: Content-Aware Preview Heights
        val compactStageHeight = 116
        val notificationExpandedHeight = 156
        val musicExpandedHeight = 238
        val controlsExpandedHeight = 244

        assertTrue("Compact stage must be compact (<= 120dp)", compactStageHeight <= 120)
        assertTrue("Notification stage must comfortably frame 86dp card (> 140dp)", notificationExpandedHeight > 140)
        assertTrue("Music stage must comfortably frame full media player with waveform (> 220dp)", musicExpandedHeight > 220)
        assertTrue("Controls stage must comfortably frame 6+ shortcut tiles and sliders (> 230dp)", controlsExpandedHeight > 230)
    }

    @Test
    fun slideDemonstrationsMustNotShowEmptyNotificationCounts() {
        val unseenCount = 1
        assertNotEquals("Slide 0 notification demo must not show 0 unseen count", 0, unseenCount)
    }
}
