package com.blur.notch.notificationbar.data.premium

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PaywallPricingTest {

    private val weekly = PlanPricing(39_000_000, "INR", "P1W", null)

    @Test
    fun yearlySavingIsAgainstWeeklyTimes52() {
        val yearly = PlanPricing(999_000_000, "INR", "P1Y", null)
        assertEquals(51, PaywallPricing.savePercent(yearly, weekly))
    }

    @Test
    fun noSavingWithoutWeeklyOrWhenPricier() {
        val yearly = PlanPricing(999_000_000, "INR", "P1Y", null)
        assertNull(PaywallPricing.savePercent(yearly, null))
        assertNull(PaywallPricing.savePercent(PlanPricing(3_000_000_000, "INR", "P1Y", null), weekly))
        assertNull(PaywallPricing.savePercent(yearly, weekly.copy(currencyCode = "USD")))
    }

    @Test
    fun weeklyEquivalentAndLabels() {
        assertEquals(1_000_000L, PaywallPricing.weeklyMicros(52_000_000, "P1Y"))
        assertEquals("\$1.00", PaywallPricing.formatMicros(1_000_000, "USD", Locale.US))
        assertEquals("year", PaywallPricing.periodLabel("P1Y"))
        assertEquals("3 months", PaywallPricing.periodLabel("P3M"))
        assertEquals("7 days", PaywallPricing.trialLabel("P1W"))
        assertEquals("3 days", PaywallPricing.trialLabel("P3D"))
        assertNull(PaywallPricing.periodLabel(null))
    }
}
