package com.blur.notch.notificationbar.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class AccessibilityForegroundPackagePolicyTest {
    @Test
    fun activeRootPackageOverridesStaleWindowEventPackage() {
        assertEquals(
            "com.example.foreground",
            AccessibilityForegroundPackagePolicy.resolve("com.android.systemui", "com.example.foreground")
        )
    }

    @Test
    fun missingOrBlankRootFallsBackToEventPackage() {
        assertEquals("com.android.systemui", AccessibilityForegroundPackagePolicy.resolve("com.android.systemui", null))
        assertEquals("com.android.systemui", AccessibilityForegroundPackagePolicy.resolve("com.android.systemui", "  "))
        assertEquals(null, AccessibilityForegroundPackagePolicy.resolve(null, null))
    }
}
