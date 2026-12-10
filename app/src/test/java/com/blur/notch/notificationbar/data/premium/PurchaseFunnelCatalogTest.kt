package com.blur.notch.notificationbar.data.premium

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class PurchaseFunnelCatalogTest {

    @Test
    fun unseenWelcomeBeatsAHoliday() {
        val funnel = PurchaseFunnelCatalog.select(LocalDate.of(2026, 12, 25), welcomeSeen = false)
        assertEquals(PurchaseFunnelId.Welcome, funnel.id)
    }

    @Test
    fun christmasUsesTheLifetimePlanAfterWelcome() {
        val funnel = PurchaseFunnelCatalog.select(LocalDate.of(2026, 12, 25), welcomeSeen = true)
        assertEquals(PurchaseFunnelId.Christmas, funnel.id)
        assertEquals("lifetime", funnel.planId)
    }

    @Test
    fun fridayRevealsWhenNoHolidayIsOpen() {
        val funnel = PurchaseFunnelCatalog.select(LocalDate.of(2026, 11, 27), welcomeSeen = true)
        assertEquals(PurchaseFunnelId.SuperFriday, funnel.id)
        assertEquals(true, funnel.requiresReveal)
    }

    @Test
    fun anOrdinaryDayFallsBackToTheExclusivePlan() {
        val funnel = PurchaseFunnelCatalog.select(LocalDate.of(2026, 11, 24), welcomeSeen = true)
        assertEquals(PurchaseFunnelId.Exclusive, funnel.id)
    }
}
