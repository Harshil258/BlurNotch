package com.blur.notch.notificationbar.data.premium

import com.blur.notch.notificationbar.data.release.ReleaseRuntimeConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpsellPolicyTest {
    private val hour = 3_600_000L
    private val now = 1_000L * hour

    @Test
    fun featureTryIsFreeOnceThenRewardedThenNone() {
        assertEquals(TryOffer.FREE, FeatureTryPolicy.offer(enabled = true, active = false, freeUsed = false, rewardedAvailable = false))
        assertEquals(TryOffer.REWARDED, FeatureTryPolicy.offer(enabled = true, active = false, freeUsed = true, rewardedAvailable = true))
        assertEquals(TryOffer.NONE, FeatureTryPolicy.offer(enabled = true, active = false, freeUsed = true, rewardedAvailable = false))
        assertEquals(TryOffer.NONE, FeatureTryPolicy.offer(enabled = true, active = true, freeUsed = false, rewardedAvailable = true))
        assertEquals(TryOffer.NONE, FeatureTryPolicy.offer(enabled = false, active = false, freeUsed = false, rewardedAvailable = true))
    }

    @Test
    fun featureTryLastsExactly24Hours() {
        val until = FeatureTryPolicy.expiresAt(now, 24)
        assertTrue(FeatureTryPolicy.isActive(until, now + 24 * hour - 1))
        assertFalse(FeatureTryPolicy.isActive(until, now + 24 * hour))
        assertFalse(FeatureTryPolicy.isActive(null, now))
    }

    @Test
    fun nextExpiryIsEarliestActiveEndAndClockRollbackCannotExtend() {
        val a = FeatureTryPolicy.expiresAt(now, 24)
        val b = FeatureTryPolicy.expiresAt(now + 2 * hour, 24)
        val grants = mapOf("a" to a, "b" to b, "old" to now - hour)
        assertEquals(a, FeatureTryPolicy.nextExpiry(grants, now + hour))
        assertEquals(b, FeatureTryPolicy.nextExpiry(grants, a)) // a ended: re-evaluate at b
        assertNull(FeatureTryPolicy.nextExpiry(grants, b))
        // Clock set back before the grant: > 24 h left looks forged, so the try is off, and never > 24 h long.
        assertFalse(FeatureTryPolicy.isActive(a, now - hour))
        assertEquals(now + 24 * hour, FeatureTryPolicy.expiresAt(now, 72))
    }

    @Test
    fun aFeatureTryUnlocksOnlyThatFeatureAndNeverAdFree() {
        val free = EntitlementSnapshot(isResolved = true)
        val config = ReleaseRuntimeConfig()
        assertFalse(canUseFeature(Feature.SOUND_SETTINGS, free, config))
        assertTrue(canUseFeature(Feature.SOUND_SETTINGS, free, config, tried = true))
        assertFalse(canUseFeature(Feature.AD_FREE, free, config, tried = true))
    }

    @Test
    fun themeCallEndOffAndCloseAfterAreFreeByDefault() {
        val config = ReleaseRuntimeConfig()
        assertFalse(isProFeatureId(Feature.THEME_SETTINGS.id, config))
        assertFalse(isProFeatureId(Feature.CALL_END_DISABLE.id, config))
        assertFalse(isProFeatureId(Feature.NOTIFICATION_DURATION.id, config))
        assertTrue(isProFeatureId(Feature.CALL_END_CUSTOMIZATION.id, config))
        assertTrue(isProFeatureId(Feature.SOUND_SETTINGS.id, config))
    }

    private fun notice(expiresAt: Long, welcome: Boolean = false, ending: Boolean = false, expiry: Boolean = false, paid: Boolean = false) =
        TrialNoticePolicy.notice(paid, expiresAt, now, welcome, ending, expiry)

    @Test
    fun trialNoticeWelcomesThenWarnsAtT24ThenShowsExpiryOnce() {
        assertEquals(TrialNotice.WELCOME, notice(now + 5 * 24 * hour))
        assertEquals(TrialNotice.NONE, notice(now + 5 * 24 * hour, welcome = true))
        assertEquals(TrialNotice.ENDING_SOON, notice(now + 23 * hour, welcome = true))
        assertEquals(TrialNotice.NONE, notice(now + 23 * hour, ending = true))
        assertEquals(TrialNotice.EXPIRED, notice(now - 1))
        assertEquals(TrialNotice.NONE, notice(now - 1, expiry = true))
        assertEquals(TrialNotice.NONE, notice(now + 23 * hour, paid = true))
        assertEquals(TrialNotice.NONE, notice(0L))
    }

    private fun card(
        pro: Boolean = false, last: Long = 0L, count: Int = 0, tasks: Int = 1, atLast: Int = 0,
        age: Int = 3, intro: Boolean = false, introShown: Boolean = false
    ) = UpsellPolicy.nextCard(pro, now, age, last, count, 72, tasks, atLast, intro, introShown)

    @Test
    fun postDelightNeedsANewTaskAnd72HourCooldownAndLifetimeCap() {
        assertEquals(UpsellCard.POST_DELIGHT, card())
        assertNull(card(tasks = 0))
        assertNull(card(last = now - 71 * hour))
        assertEquals(UpsellCard.POST_DELIGHT, card(last = now - 72 * hour, tasks = 2, atLast = 1))
        assertNull(card(count = UpsellPolicy.MAX_LIFETIME_CARDS))
        assertNull(card(pro = true))
    }

    @Test
    fun introOfferOnlyFromDay14WhenPlayHasOneAndOnlyOnce() {
        assertEquals(UpsellCard.INTRO_OFFER, card(age = 14, intro = true, tasks = 0))
        assertNull(card(age = 13, intro = true, tasks = 0))
        assertNull(card(age = 20, intro = false, tasks = 0))
        assertNull(card(age = 20, intro = true, introShown = true, tasks = 0))
    }
}
