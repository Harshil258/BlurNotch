package com.blur.notch.notificationbar.data.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OverlaySystemSurfacePolicyTest {

    @Test
    fun ownOverlayIsNeverSuppressed() {
        assertFalse(
            OverlaySystemSurfacePolicy.shouldSuppress(
                systemWindow = true,
                focusedPackage = "com.example.visible",
                ownOverlay = true,
                appHidePackages = setOf("com.example.game")
            )
        )
    }

    @Test
    fun systemWindowOrSystemUiSuppressesOverlay() {
        assertTrue(
            OverlaySystemSurfacePolicy.shouldSuppress(
                systemWindow = true,
                focusedPackage = "com.example.app",
                ownOverlay = false
            )
        )
        assertTrue(
            OverlaySystemSurfacePolicy.shouldSuppress(
                systemWindow = false,
                focusedPackage = "com.android.systemui",
                ownOverlay = false
            )
        )
        assertTrue(
            OverlaySystemSurfacePolicy.shouldSuppress(
                systemWindow = false,
                focusedPackage = "com.google.android.permissioncontroller",
                ownOverlay = false
            )
        )
    }

    @Test
    fun appHidePackagesSuppressesWhenPackageMatches() {
        val blacklistedPackages = setOf("com.netflix.mediaclient", "com.google.android.youtube", "com.tencent.ig")

        // In blacklisted package -> suppressed
        assertTrue(
            OverlaySystemSurfacePolicy.shouldSuppress(
                systemWindow = false,
                focusedPackage = "com.netflix.mediaclient",
                ownOverlay = false,
                appHidePackages = blacklistedPackages
            )
        )

        // Non-blacklisted package -> not suppressed
        assertFalse(
            OverlaySystemSurfacePolicy.shouldSuppress(
                systemWindow = false,
                focusedPackage = "com.whatsapp",
                ownOverlay = false,
                appHidePackages = blacklistedPackages
            )
        )

        // Null package -> not suppressed by blacklist
        assertFalse(
            OverlaySystemSurfacePolicy.shouldSuppress(
                systemWindow = false,
                focusedPackage = null,
                ownOverlay = false,
                appHidePackages = blacklistedPackages
            )
        )
    }

    @Test
    fun appHideUsesActiveRootPackageAndDoesNotUseStaleEventFallback() {
        val hidden = setOf("com.example.hidden")
        assertTrue(
            OverlaySystemSurfacePolicy.shouldSuppress(
                systemWindow = false,
                focusedPackage = "com.android.systemui",
                ownOverlay = false,
                appHidePackages = hidden,
                appHidePackage = "com.example.hidden"
            )
        )
        assertFalse(
            OverlaySystemSurfacePolicy.shouldSuppress(
                systemWindow = false,
                focusedPackage = "com.example.hidden",
                ownOverlay = false,
                appHidePackages = hidden,
                appHidePackage = null
            )
        )
    }
}
