package com.blur.notch.notificationbar.data.model

import com.blur.notch.notificationbar.data.premium.EntitlementSource
import com.blur.notch.notificationbar.data.premium.Feature
import com.blur.notch.notificationbar.data.premium.FeatureTryEndedPolicy
import com.blur.notch.notificationbar.data.premium.PaywallPlans
import com.blur.notch.notificationbar.data.premium.StyleGate
import com.blur.notch.notificationbar.data.premium.isProFeatureId
import com.blur.notch.notificationbar.data.release.ReleaseRuntimeConfig
import com.blur.notch.notificationbar.data.style.BuiltInPresets
import com.blur.notch.notificationbar.data.style.IslandFont
import com.blur.notch.notificationbar.data.style.IslandStyle
import com.blur.notch.notificationbar.data.style.ResolvedIslandStyle
import com.blur.notch.notificationbar.data.style.StyleDocument
import com.blur.notch.notificationbar.service.monitors.FaceScanPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class P2PoliciesTest {
    private val hour = 3_600_000L
    private val now = 1_000L * hour

    @Test
    fun tryEndedSheetOncePerGrantRecentOnlyNeverForPro() {
        val grants = mapOf("quick_control" to now - hour, "sound_settings" to now - 2 * hour, "compact_music" to now + hour)
        assertEquals("quick_control", FeatureTryEndedPolicy.due(grants, emptyMap(), isProActive = false, nowMillis = now))
        assertEquals("sound_settings", FeatureTryEndedPolicy.due(grants, mapOf("quick_control" to now - hour), false, now))
        assertNull(FeatureTryEndedPolicy.due(grants, emptyMap(), isProActive = true, nowMillis = now))
        assertNull(FeatureTryEndedPolicy.due(mapOf("quick_control" to now - 8 * 24 * hour), emptyMap(), false, now))
        // A new grant of the same feature ends later: acknowledged end of the old grant does not hide it.
        assertEquals("quick_control", FeatureTryEndedPolicy.due(mapOf("quick_control" to now - hour), mapOf("quick_control" to now - 50 * hour), false, now))
    }

    @Test
    fun lifetimeSwitchOnlyForSubscribersWithAPricedLifetime() {
        assertTrue(PaywallPlans.lifetimeUpgradeOffered(EntitlementSource.YEARLY, lifetimePriced = true))
        assertTrue(PaywallPlans.lifetimeUpgradeOffered(EntitlementSource.MONTHLY, lifetimePriced = true))
        assertFalse(PaywallPlans.lifetimeUpgradeOffered(EntitlementSource.YEARLY, lifetimePriced = false))
        assertFalse(PaywallPlans.lifetimeUpgradeOffered(EntitlementSource.LIFETIME, lifetimePriced = true))
        assertFalse(PaywallPlans.lifetimeUpgradeOffered(EntitlementSource.INSTALL_TRIAL, lifetimePriced = true))
    }

    @Test
    fun faceScanNeedsEveryCondition() {
        assertTrue(FaceScanPolicy.shouldScan(true, true, true, true, true, true, true))
        assertFalse(FaceScanPolicy.shouldScan(false, true, true, true, true, true, true))
        assertFalse(FaceScanPolicy.shouldScan(true, false, true, true, true, true, true))
        assertFalse(FaceScanPolicy.shouldScan(true, true, false, true, true, true, true))
        assertFalse(FaceScanPolicy.shouldScan(true, true, true, true, true, false, true))
    }

    @Test
    fun newFeaturesAreProByDefault() {
        val config = ReleaseRuntimeConfig()
        listOf(Feature.CALENDAR_COUNTDOWN, Feature.UNLOCK_SCAN, Feature.STYLE_FONT).forEach {
            assertTrue(it.id, isProFeatureId(it.id, config))
        }
    }

    @Test
    fun typefaceIsProAndStripsToInter() {
        assertEquals(IslandFont.INTER, ResolvedIslandStyle.of(IslandStyle()).font)
        assertEquals(IslandFont.MONO, ResolvedIslandStyle.of(IslandStyle().merge(IslandStyle(font = IslandFont.MONO))).font)
        val doc = StyleDocument(global = IslandStyle(font = IslandFont.CONDENSED))
        assertTrue(Feature.STYLE_FONT in StyleGate.required(doc))
        assertFalse(Feature.STYLE_FONT in StyleGate.required(StyleDocument(global = IslandStyle(font = IslandFont.INTER))))
        assertEquals(IslandFont.INTER, StyleGate.strip(doc, { false }).global.font)
        assertEquals(IslandFont.CONDENSED, StyleGate.strip(doc, { true }).global.font)
    }

    @Test
    fun materialYouIsFreeAndUsesNoProControls() {
        val preset = BuiltInPresets.materialYou(0xFF1B2A6B.toInt(), 0xFFB8C4FF.toInt())
        assertFalse(preset.pro)
        assertFalse(preset.preset.id in BuiltInPresets.proIds)
        assertTrue(StyleGate.required(preset.preset.global).isEmpty())
        assertTrue("bi_terminal" in BuiltInPresets.proIds)
    }
}

class GestureRuleEngineTest {
    private val play = GestureRule("LONG_PRESS", listOf(RuleCondition(RuleConditionKind.MUSIC_PLAYING)), "PLAY_PAUSE")
    private val night = GestureRule(
        "LONG_PRESS",
        listOf(RuleCondition(RuleConditionKind.TIME_BETWEEN, fromMinute = 22 * 60, toMinute = 7 * 60), RuleCondition(RuleConditionKind.CHARGING, negate = true)),
        "FLASHLIGHT",
    )

    @Test
    fun firstMatchingRuleWinsElseFallback() {
        val rules = listOf(play, night)
        assertEquals("PLAY_PAUSE", GestureRuleEngine.resolve(rules, "LONG_PRESS", RuleContext(musicPlaying = true, minuteOfDay = 23 * 60), "QUICK_CONTROLS"))
        assertEquals("FLASHLIGHT", GestureRuleEngine.resolve(rules, "LONG_PRESS", RuleContext(minuteOfDay = 23 * 60), "QUICK_CONTROLS"))
        assertEquals("QUICK_CONTROLS", GestureRuleEngine.resolve(rules, "LONG_PRESS", RuleContext(charging = true, minuteOfDay = 23 * 60), "QUICK_CONTROLS"))
        assertEquals("QUICK_CONTROLS", GestureRuleEngine.resolve(rules, "SINGLE_TAP", RuleContext(musicPlaying = true), "QUICK_CONTROLS"))
        assertEquals("QUICK_CONTROLS", GestureRuleEngine.resolve(listOf(play.copy(enabled = false)), "LONG_PRESS", RuleContext(musicPlaying = true), "QUICK_CONTROLS"))
    }

    @Test
    fun timeWindowWrapsMidnight() {
        val c = RuleCondition(RuleConditionKind.TIME_BETWEEN, fromMinute = 22 * 60, toMinute = 7 * 60)
        assertTrue(GestureRuleEngine.matches(c, RuleContext(minuteOfDay = 30)))
        assertFalse(GestureRuleEngine.matches(c, RuleContext(minuteOfDay = 12 * 60)))
        assertTrue(GestureRuleEngine.matches(RuleCondition(RuleConditionKind.TIME_BETWEEN, fromMinute = 9 * 60, toMinute = 17 * 60), RuleContext(minuteOfDay = 10 * 60)))
    }
}

class AutoBackupPolicyTest {
    @Test
    fun keepsNewestFiveOfOurOwnFilesOnly() {
        val names = (1..7).map { "blur-notch-auto-2026120$it.json" } + "holiday.jpg" + "blur-notch-backup.json"
        assertEquals(listOf("blur-notch-auto-20261202.json", "blur-notch-auto-20261201.json"),
            com.blur.notch.notificationbar.data.preferences.AutoBackupPolicy.toDelete(names))
        assertEquals("blur-notch-auto-19700101.json", com.blur.notch.notificationbar.data.preferences.AutoBackupPolicy.fileName(0L))
    }
}

class RulesAndStaysForTest {
    @Test
    fun firstRuleFreeMoreNeedPro() {
        val r = GestureRule("SWIPE_LEFT", listOf(RuleCondition(RuleConditionKind.MUSIC_PLAYING)), "NEXT_TRACK")
        assertTrue(GestureRuleEngine.canAdd(0, pro = false))
        assertFalse(GestureRuleEngine.canAdd(1, pro = false))
        assertTrue(GestureRuleEngine.canAdd(5, pro = true))
        assertEquals(1, GestureRuleEngine.usable(listOf(r, r.copy(action = "HOME")), pro = false).size)
        assertEquals(2, GestureRuleEngine.usable(listOf(r, r.copy(action = "HOME")), pro = true).size)
        assertTrue(isProFeatureId(Feature.GESTURE_RULES.id, ReleaseRuntimeConfig()))
    }

    @Test
    fun negatedConditionAndDisabledRule() {
        val notPlaying = GestureRule("LONG_PRESS", listOf(RuleCondition(RuleConditionKind.MUSIC_PLAYING, negate = true)), "HOME")
        assertEquals("HOME", GestureRuleEngine.resolve(listOf(notPlaying), "LONG_PRESS", RuleContext(musicPlaying = false), "X"))
        assertEquals("X", GestureRuleEngine.resolve(listOf(notPlaying), "LONG_PRESS", RuleContext(musicPlaying = true), "X"))
        assertEquals("X", GestureRuleEngine.resolve(listOf(notPlaying.copy(enabled = false)), "LONG_PRESS", RuleContext(), "X"))
    }

    @Test
    fun staysForDefaultKeepsCalibratedTimes() {
        val S = com.blur.notch.notificationbar.data.style.AlertStaysFor
        assertNull(S.millis(com.blur.notch.notificationbar.data.style.IslandStyleSheet.Default))
        assertEquals(2000L, S.durationFor(LiveActivityKind.SYSTEM_EVENT, null))
        assertEquals(6000L, S.durationFor(LiveActivityKind.SYSTEM_EVENT, 6000L))
        assertEquals(1500L, S.durationFor(LiveActivityKind.FACE_UNLOCK, 6000L))
    }
}
