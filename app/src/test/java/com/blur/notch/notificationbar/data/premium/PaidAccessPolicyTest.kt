package com.blur.notch.notificationbar.data.premium

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PaidAccessPolicyTest {
    private val now = 10_000_000_000L
    private val day = 86_400_000L

    @Test
    fun verifiedSubscriptionStaysPaidThroughSevenOfflineDaysThenNeedsAReconcile() {
        assertTrue(PaidAccessPolicy.isPaid(true, "play_billing_verified", false, null, now - 6 * day, now))
        assertTrue(PaidAccessPolicy.isPaid(true, "play_billing_verified", false, null, now - 7 * day, now))
        assertFalse(PaidAccessPolicy.isPaid(true, "play_billing_verified", false, null, now - 7 * day - 1, now))
    }

    @Test
    fun lifetimeAlwaysPaidRewardedPassNeverPaidRevokedNeverPaid() {
        assertTrue(PaidAccessPolicy.isPaid(true, "play_billing_verified", true, null, null, now))
        assertFalse(PaidAccessPolicy.isPaid(true, "rewarded_pass", false, now + day, now, now))
        assertFalse(PaidAccessPolicy.isPaid(false, "play_billing_verified", true, null, now, now))
    }

    @Test
    fun explicitExpiryWins() {
        assertTrue(PaidAccessPolicy.isPaid(true, "play_billing_verified", false, now + 1, now - 30 * day, now))
        assertFalse(PaidAccessPolicy.isPaid(true, "play_billing_verified", false, now, now, now))
    }
}
