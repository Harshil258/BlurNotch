package com.blur.notch.notificationbar.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

/** W2-Home: one sales surface per Home visit, trial/expiry > upsell card > ad. */
class HomeSalesPolicyTest {
    @Test
    fun trialBeatsUpsellAndAd() {
        assertEquals(HomeSalesSurface.TRIAL, HomeSalesPolicy.pick(trialDue = true, upsellDue = true))
        assertEquals(HomeSalesSurface.TRIAL, HomeSalesPolicy.pick(trialDue = true, upsellDue = false))
    }

    @Test
    fun upsellBeatsAd() {
        assertEquals(HomeSalesSurface.UPSELL, HomeSalesPolicy.pick(trialDue = false, upsellDue = true))
    }

    @Test
    fun adOnlyWhenNothingElseIsDue() {
        assertEquals(HomeSalesSurface.AD, HomeSalesPolicy.pick(trialDue = false, upsellDue = false))
    }
}
