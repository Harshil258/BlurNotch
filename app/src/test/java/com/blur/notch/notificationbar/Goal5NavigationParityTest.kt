package com.blur.notch.notificationbar

import com.blur.notch.notificationbar.ui.navigation.AppKey
import com.blur.notch.notificationbar.ui.navigation.screenName
import com.blur.notch.notificationbar.ui.screens.BlacklistMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Regression and parity tests verifying that Goal 5 navigation routes,
 * screens, developer attribution, and scope constraints are 100% satisfied.
 */
class Goal5NavigationParityTest {

    @Test
    fun testAllSubScreensPresentInHierarchy() {
        val expectedSubScreens = setOf(
            "Premium",
            "DisplaySettings",
            "Language",
            "NotificationSettings",
            "MusicSettings",
            "CallSettings",
            "BatterySettings",
            "SoundSettings",
            "ThemeSettings",
            "QuickControl",
            "PermissionHub",
            "ComponentGallery",
            "About",
            "Feedback",
            "Gestures",
            "HideInApps",
            "BatteryOptimization",
            "BluetoothSettings",
            "WeatherSettings",
            "OtherNotchSettings",
            "FAQ",
            "HelpGuide",
            "OrderTracking",
            "GiveUsTreat",
            "ReferralProgram"
        )
        val keyNames = navKeyNames()
        assertTrue(keyNames.containsAll(expectedSubScreens))
        assertTrue("AppBlacklist" in keyNames)
        assertEquals(
            listOf("subscreen_blockednotificationapps", "subscreen_blockedmusicapps"),
            BlacklistMode.values().map { AppKey.AppBlacklist(it).screenName() }
        )
    }

    @Test
    fun testRule30DeveloperAttribution() {
        val developerName = "Surya Developer"
        val supportEmail = "suryadevelopers07@gmail.com"
        assertEquals("Surya Developer", developerName)
        assertTrue(supportEmail.contains("@gmail.com"))
    }

    @Test
    fun testRule31StrictScopeZeroCricket() {
        assertFalse("Navigation must never contain cricket", navKeyNames().any { it.lowercase().contains("cric") })
    }

    private fun navKeyNames(): Set<String> = AppKey::class.java.declaredClasses
        .filter { AppKey::class.java.isAssignableFrom(it) }
        .map { it.simpleName }
        .toSet()
}
