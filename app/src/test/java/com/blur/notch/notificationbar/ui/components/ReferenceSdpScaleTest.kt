package com.blur.notch.notificationbar.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class ReferenceSdpScaleTest {
    @Test
    fun matchesReferenceDimenBuckets() {
        assertEquals(1f, referenceSdpFactor(320), 0f)
        assertEquals(1.2f, referenceSdpFactor(360), 1e-6f)
        assertEquals(1.3f, referenceSdpFactor(411), 1e-6f)
        assertEquals(1.4f, referenceSdpFactor(420), 1e-6f)
    }
}
