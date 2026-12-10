package com.blur.notch.notificationbar.data.premium

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdAccessPolicyTest {
    private val open = AdAccess(adsEnabled = true, canRequestAds = true, adFree = false)

    @Test
    fun freeUserCanRequestEveryConfiguredFormat() {
        AdFormat.entries.forEach { format ->
            assertTrue(AdAccessPolicy.allows(format, open))
        }
    }

    @Test
    fun paidAdRemovalBlocksEveryFormatIncludingOptionalRewards() {
        val paid = open.copy(adFree = true)
        AdFormat.entries.forEach { format ->
            assertFalse(AdAccessPolicy.allows(format, paid))
        }
    }

    @Test
    fun adsStayClosedUntilConsentAndTheReleaseSwitchAllowThem() {
        assertFalse(AdAccessPolicy.allows(AdFormat.BANNER, open.copy(canRequestAds = false)))
        assertFalse(AdAccessPolicy.allows(AdFormat.INTERSTITIAL, open.copy(adsEnabled = false)))
        assertFalse(AdAccessPolicy.allows(AdFormat.APP_OPEN, AdAccess()))
    }

    @Test
    fun paidSnapshotIsTheOnlyAdRemovalSource() {
        val paid = EntitlementSnapshot(
            source = EntitlementSource.LIFETIME,
            isPro = true,
            isAdFree = true
        )
        val trial = EntitlementSnapshot(
            source = EntitlementSource.INSTALL_TRIAL,
            isPro = true,
            isAdFree = false,
            isTrial = true
        )
        assertTrue(paid.isAdFreePaidUser)
        assertFalse(trial.isAdFreePaidUser)
    }
}
