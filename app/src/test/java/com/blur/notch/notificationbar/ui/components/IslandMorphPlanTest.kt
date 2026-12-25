package com.blur.notch.notificationbar.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class IslandMorphPlanTest {
    @Test fun domainStripsPresentationSuffix() {
        assertEquals("Music", IslandDemoState.MusicCompact.morphDomain())
        assertEquals("Music", IslandDemoState.MusicExpanded.morphDomain())
    }
}
