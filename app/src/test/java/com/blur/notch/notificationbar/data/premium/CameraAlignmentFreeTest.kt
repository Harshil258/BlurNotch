package com.blur.notch.notificationbar.data.premium

import com.blur.notch.notificationbar.data.release.ReleaseRuntimeConfig
import com.blur.notch.notificationbar.data.style.IslandFill
import com.blur.notch.notificationbar.data.style.IslandStyle
import com.blur.notch.notificationbar.data.style.StyleDocument
import com.blur.notch.notificationbar.data.style.StyleFamily
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** D-90: camera alignment (offset + idle size) is never Pro. */
class CameraAlignmentFreeTest {
    @Test fun remoteConfigCannotGateTheHorizontalOffset() {
        val config = ReleaseRuntimeConfig(premiumFeatures = listOf(Feature.DISPLAY_HORIZONTAL_OFFSET.id))
        assertFalse(isProFeatureId(Feature.DISPLAY_HORIZONTAL_OFFSET.id, config))
    }

    @Test fun idleSizeOverrideIsFreeButOtherIdleFieldsAreNot() {
        val fit = StyleDocument(overrides = mapOf(StyleFamily.IDLE to IslandStyle(widthScale = 1.1f, pillHeightScale = 0.95f)))
        assertTrue(StyleGate.required(fit).isEmpty())
        val styled = StyleDocument(overrides = mapOf(StyleFamily.IDLE to IslandStyle(widthScale = 1.1f, fill = IslandFill.Solid(0xFF101010.toInt()))))
        assertTrue(Feature.STYLE_PER_FAMILY in StyleGate.required(styled))
    }

    @Test fun losingProKeepsTheIdleFit() {
        val doc = StyleDocument(overrides = mapOf(
            StyleFamily.IDLE to IslandStyle(widthScale = 1.1f, fill = IslandFill.Solid(0xFF101010.toInt())),
            StyleFamily.CALLS to IslandStyle(cornerScale = 0.8f),
        ))
        val stripped = StyleGate.strip(doc, canUse = { false })
        assertEquals(mapOf(StyleFamily.IDLE to IslandStyle(widthScale = 1.1f)), stripped.overrides)
    }
}
