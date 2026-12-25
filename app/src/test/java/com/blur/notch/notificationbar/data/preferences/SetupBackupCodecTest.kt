package com.blur.notch.notificationbar.data.preferences

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SetupBackupCodecTest {
    private val prefs: Map<String, Any?> = mapOf(
        "island_enabled" to true,
        "vertical_offset" to 11,
        "camera_alignment_eligible_at" to 5L,
        "width_scale" to 1.25f,
        "theme_mode" to "dark",
        "idle_widgets" to setOf("CLOCK", "NET_SPEED"),
        "island_style_doc" to "{\"v\":1}",
        "pro_active" to true,
        "pro_purchase_token" to "secret",
        "trial_expires_at" to 99L,
        "reward_premium_expiry" to 1L,
        "onboarding_completed" to true,
    )

    @Test
    fun roundTripKeepsSettingsAndDropsPurchaseAndSetupState() {
        val result = SetupBackupCodec.decode(SetupBackupCodec.encode(prefs, exportedAt = 1L))
        val values = (result as SetupBackupCodec.Result.Ok).values
        assertEquals(true, values["island_enabled"])
        assertEquals(11, values["vertical_offset"])
        assertEquals(1.25f, values["width_scale"])
        assertEquals("dark", values["theme_mode"])
        assertEquals(setOf("CLOCK", "NET_SPEED"), values["idle_widgets"])
        assertEquals("{\"v\":1}", values["island_style_doc"])
        listOf("pro_active", "pro_purchase_token", "trial_expires_at", "reward_premium_expiry", "onboarding_completed", "camera_alignment_eligible_at")
            .forEach { assertFalse(it, it in values) }
    }

    @Test
    fun tamperedFileCannotGrantPro() {
        val json = """{"format":"${SetupBackupCodec.FORMAT}","version":1,"settings":{"pro_active":{"t":"b","v":true},"theme_mode":{"t":"s","v":"light"}}}"""
        val values = (SetupBackupCodec.decode(json) as SetupBackupCodec.Result.Ok).values
        assertEquals(mapOf("theme_mode" to "light"), values)
    }

    @Test
    fun rejectsForeignAndNewerFiles() {
        assertTrue(SetupBackupCodec.decode("not json") is SetupBackupCodec.Result.NotABackup)
        assertTrue(SetupBackupCodec.decode("""{"format":"other","version":1,"settings":{}}""") is SetupBackupCodec.Result.NotABackup)
        assertTrue(SetupBackupCodec.decode("""{"format":"${SetupBackupCodec.FORMAT}","version":99,"settings":{}}""") is SetupBackupCodec.Result.NewerVersion)
    }

    @Test
    fun restoreDropsTypeMismatchesAndUnknownKeys() {
        val expected = mapOf("island_enabled" to Boolean::class, "vertical_offset" to Int::class, "idle_widgets" to Set::class)
        val values = mapOf(
            "island_enabled" to "yes",
            "vertical_offset" to 7,
            "idle_widgets" to setOf("CLOCK"),
            "not_a_setting" to true,
            "pro_active" to true,
        )
        assertEquals(
            mapOf("vertical_offset" to 7, "idle_widgets" to setOf("CLOCK")),
            SetupBackupCodec.restorable(values) { expected[it] ?: if (it == "pro_active") Boolean::class else null },
        )
    }

    @Test
    fun wrongTypedValueIsSkippedNotCrashing() {
        val json = """{"format":"${SetupBackupCodec.FORMAT}","version":1,"settings":{"vertical_offset":{"t":"i","v":"x"},"auto_expand":{"t":"b","v":false}}}"""
        val values = (SetupBackupCodec.decode(json) as SetupBackupCodec.Result.Ok).values
        assertEquals(mapOf("auto_expand" to false), values)
    }

    @org.junit.Test
    fun quickControlKeysTravelInTheBackup() {
        val text = SetupBackupCodec.encode(mapOf("qc/apps" to "a", "qc/enabled" to false), 1L)
        val back = SetupBackupCodec.decode(text) as SetupBackupCodec.Result.Ok
        org.junit.Assert.assertEquals(mapOf("qc/apps" to "a", "qc/enabled" to false), back.values)
    }
}
