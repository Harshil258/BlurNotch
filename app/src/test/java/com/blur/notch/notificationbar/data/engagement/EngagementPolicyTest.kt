package com.blur.notch.notificationbar.data.engagement

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EngagementPolicyTest {
    private val now = 100L * EngagementPolicy.DAY
    private val baseFacts = UserFacts(
        daysInstalled = 20,
        daysSinceOpen = 0,
        setupDone = true,
        isPro = false,
        visited = emptySet()
    )

    @Test
    fun parseBlankValidBrokenAndOverCapJson() {
        assertEquals(EngagementConfig(), EngagementPolicy.parse(""))
        assertFalse(EngagementPolicy.parse("{broken json").enabled)
        assertFalse(EngagementPolicy.parse("").islandTipsEnabled)
        assertTrue(EngagementPolicy.parse("""{"islandTipsEnabled":true}""").islandTipsEnabled)

        val overCap = EngagementPolicy.parse("""{"enabled":true,"dailyCap":99,"weeklyCap":99,"quietStartHour":23,"quietEndHour":4}""")
        assertTrue(overCap.enabled)
        assertTrue(EngagementPolicy.isQuiet(22, overCap))
        assertTrue(EngagementPolicy.isQuiet(7, overCap))
        assertFalse(EngagementPolicy.isQuiet(12, overCap))

        val twoToday = listOf(Shown("a", now - 1000), Shown("b", now - 2000))
        assertFalse(EngagementPolicy.allowed(overCap, userOn = true, hour = 12, now = now, history = twoToday))
    }

    @Test
    fun defaultOptInOffAndCapsBlockDelivery() {
        val cfg = EngagementConfig()
        assertFalse(EngagementPolicy.allowed(cfg, userOn = false, hour = 12, now = now, history = emptyList()))
        assertFalse(EngagementPolicy.allowed(cfg, userOn = true, hour = 21, now = now, history = emptyList()))
        assertTrue(EngagementPolicy.allowed(cfg, userOn = true, hour = 14, now = now, history = emptyList()))

        val oneToday = listOf(Shown("setup", now - 60_000))
        assertFalse(EngagementPolicy.allowed(cfg, userOn = true, hour = 14, now = now, history = oneToday))

        val threeThisWeek = listOf(
            Shown("a", now - 2 * EngagementPolicy.DAY),
            Shown("b", now - 3 * EngagementPolicy.DAY),
            Shown("c", now - 4 * EngagementPolicy.DAY)
        )
        assertFalse(EngagementPolicy.allowed(cfg, userOn = true, hour = 14, now = now, history = threeThisWeek))
    }

    @Test
    fun rulesRespectCooldownMaxShowsAndProExclusion() {
        val cfg = EngagementConfig()
        val first = EngagementPolicy.nextRule(cfg, baseFacts, now, emptyList())
        assertEquals("controls", first?.id)

        val onCooldown = listOf(Shown("controls", now - EngagementPolicy.DAY))
        val second = EngagementPolicy.nextRule(cfg, baseFacts, now, onCooldown)
        assertEquals("plans", second?.id)

        val proFacts = baseFacts.copy(isPro = true, visited = setOf("quick_control"))
        assertNull(EngagementPolicy.nextRule(cfg, proFacts, now, emptyList()))

        val maxed = listOf(
            Shown("controls", now - 40 * EngagementPolicy.DAY),
            Shown("controls", now - 30 * EngagementPolicy.DAY),
            Shown("controls", now - 20 * EngagementPolicy.DAY)
        )
        val afterMax = EngagementPolicy.nextRule(cfg, baseFacts, now, maxed)
        assertEquals("plans", afterMax?.id)
    }

    @Test
    fun campaignFiltersDuplicatesProSalesAndUnknownDestinations() {
        val offer = mapOf(
            "nx_id" to "camp_1",
            "type" to "offer",
            "title" to "Pro plans",
            "body" to "Remove ads",
            "dest" to "https://evil.example"
        )
        assertNull(EngagementPolicy.campaign(offer, isPro = true, history = emptyList()))
        val parsed = EngagementPolicy.campaign(offer, isPro = false, history = emptyList())
        assertNotNull(parsed)
        assertEquals("home", parsed?.dest)
        assertTrue(parsed?.isSales == true)
        assertNull(EngagementPolicy.campaign(offer, isPro = false, history = listOf(Shown("camp_1", now))))
    }

    @Test
    fun topicsRespectOptInAndDebugFlag() {
        assertTrue(EngagementPolicy.topics(baseFacts, userOn = false, debug = true).isEmpty())
        val debugTopics = EngagementPolicy.topics(baseFacts, userOn = true, debug = true)
        assertTrue("nx_all" in debugTopics)
        assertTrue("nx_free" in debugTopics)
        assertTrue("nx_test" in debugTopics)
        val prodPro = EngagementPolicy.topics(baseFacts.copy(isPro = true), userOn = true, debug = false)
        assertTrue("nx_pro" in prodPro)
        assertFalse("nx_test" in prodPro)
        assertFalse("nx_free" in prodPro)

        val unresolvedFresh = EngagementPolicy.topics(
            baseFacts.copy(isPro = true, entitlementResolved = false),
            userOn = true,
            debug = false,
            currentTopics = emptySet()
        )
        assertFalse("nx_free" in unresolvedFresh)
        assertFalse("nx_pro" in unresolvedFresh)

        val unresolvedKeepFree = EngagementPolicy.topics(
            baseFacts.copy(isPro = true, entitlementResolved = false),
            userOn = true,
            debug = false,
            currentTopics = setOf("nx_all", "nx_free")
        )
        assertTrue("nx_free" in unresolvedKeepFree)
        assertFalse("nx_pro" in unresolvedKeepFree)
        assertNull(EngagementPolicy.nextRule(EngagementConfig(), baseFacts.copy(isPro = true, entitlementResolved = false, visited = setOf("quick_control")), now, emptyList()))
    }
}
