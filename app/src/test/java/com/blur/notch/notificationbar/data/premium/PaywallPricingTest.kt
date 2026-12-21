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

    @Test
    fun billedTotalLeadsAndPerMonthIsSecondary() {
        val yearly = PlanPricing(12_000_000, "USD", "P1Y", null)
        assertEquals("Billed \$12.00 every year", PaywallPricing.billedLabel("\$12.00", yearly))
        assertEquals("≈ \$1.00 / month", PaywallPricing.perMonthLabel(yearly, Locale.US))
        assertNull(PaywallPricing.perMonthLabel(PlanPricing(1_000_000, "USD", "P1M", null), Locale.US))
        assertEquals("\$30.00 once · nothing renews", PaywallPricing.billedLabel("\$30.00", PlanPricing(30_000_000, "USD", null, null)))
    }

    @Test
    fun introDisclosureStatesIntroPriceDurationThenRenewal() {
        val yearly = PlanPricing(12_000_000, "USD", "P1Y", null)
        val text = PaywallPricing.disclosure("\$12.00", yearly, 0L, Locale.US, PaywallPricing.Phase(7_000_000, "P1Y", "\$7.00"))
        assertEquals(
            "Introductory offer: \$7.00 for the first year, then \$12.00 per year. " +
                "Renews automatically until you cancel in Google Play, at least 24 h before renewal.",
            text
        )
    }

    @Test
    fun disclosureStatesChargeCadenceTrialEndAndCancelPath() {
        val yearly = PlanPricing(12_000_000, "USD", "P1Y", null)
        val plain = PaywallPricing.disclosure("\$12.00", yearly, 0L, Locale.US)
        assertEquals("\$12.00 per year. Renews automatically until you cancel in Google Play, at least 24 h before renewal.", plain)
        val trial = PaywallPricing.disclosure("\$12.00", yearly.copy(trialPeriod = "P1W"), 0L, Locale.US)
        assert(trial.startsWith("Free for 7 days, then \$12.00 per year from ")) { trial }
        assert(trial.endsWith("cancel in Google Play, at least 24 h before renewal.")) { trial }
        assertEquals("One payment of \$30.00. Nothing renews.", PaywallPricing.disclosure("\$30.00", PlanPricing(30_000_000, "USD", null, null), 0L))
    }

    @Test
    fun introPhaseIsAPaidCheaperFirstPhaseOnly() {
        val intro = PaywallPricing.Phase(700_000_000, "P1Y", "\$7")
        val full = PaywallPricing.Phase(1_200_000_000, "P1Y", "\$12")
        val freeTrial = PaywallPricing.Phase(0, "P1W", "Free")
        assertEquals(intro, PaywallPricing.introPhase(listOf(intro, full)))
        assertNull(PaywallPricing.introPhase(listOf(freeTrial, full)))
        assertNull(PaywallPricing.introPhase(listOf(full)))
    }

    @Test
    fun yearlyIsPreselectedUnlessRemoteConfigPicksAnother() {
        val plans = listOf("lifetime", "monthly", "yearly").map { FormattedPlanDetails(it, it, "", "") }
        assertEquals("yearly", PaywallPlans.defaultSelection(plans)?.id)
        assertEquals("lifetime", PaywallPlans.defaultSelection(plans, "lifetime")?.id)
        assertEquals("yearly", PaywallPlans.defaultSelection(plans, "bogus")?.id)
    }
}
