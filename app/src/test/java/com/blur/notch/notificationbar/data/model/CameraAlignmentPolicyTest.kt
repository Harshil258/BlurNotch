package com.blur.notch.notificationbar.data.model

import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CameraAlignmentPolicyTest {
    // 1080 px wide at 2.625 (411 dp), status bar 136 px.
    private fun classify(vararg holes: IslandCutout) =
        CameraAlignmentPolicy.classify(holes.toList(), 1080, 136, 2.625f)

    @Test fun classifiesTheTopEdgeCutout() {
        assertEquals(CameraCutoutKind.NONE, classify())
        assertEquals(CameraCutoutKind.CENTRE_HOLE, classify(IslandCutout(513, 0, 567, 100))) // 20.6 dp punch hole
        assertEquals(CameraCutoutKind.LEFT_HOLE, classify(IslandCutout(80, 0, 140, 100)))
        assertEquals(CameraCutoutKind.RIGHT_HOLE, classify(IslandCutout(900, 0, 1062, 90))) // pill cutout on the right
        assertEquals(CameraCutoutKind.WIDE_NOTCH, classify(IslandCutout(400, 0, 680, 120))) // 106.7 dp notch
        assertEquals(CameraCutoutKind.NONE, classify(IslandCutout(0, 1000, 60, 1100))) // not on the top edge
    }

    @Test fun xRangeMatchesThePlacementClamp() {
        // 393 dp, centred anchor, 125.33 idle pill, 12 dp edge: left edge 12..255.67 against a natural 133.84.
        assertEquals(-121..121, CameraAlignmentPolicy.xOffsetRange(393f, 196.5f, 125.33f, 12f))
        // Right hole at 338 dp: the edge clamp already holds the pill 19.7 dp left of it, so right of 0 does nothing.
        assertEquals(-263..0, CameraAlignmentPolicy.xOffsetRange(393f, 338f, 125.33f, 12f))
    }

    @Test fun presetsTargetTypicalHolesAndKeepADetectedMatch() {
        val left = CameraAlignmentPolicy.preset(CameraCutoutKind.LEFT_HOLE, CameraCutoutKind.NONE, 393f, 196.5f, 125.33f, null, 11)
        assertEquals(-153, left.x) // 0.11 x 393 = 43.2 dp centre
        assertEquals(11, left.y)
        assertEquals(-146, CameraAlignmentPolicy.preset(CameraCutoutKind.LEFT_HOLE, CameraCutoutKind.LEFT_HOLE, 393f, 196.5f, 125.33f, 9f, 11, 50.5f).x) // the real hole
        assertEquals(153, CameraAlignmentPolicy.preset(CameraCutoutKind.RIGHT_HOLE, CameraCutoutKind.NONE, 393f, 196.5f, 125.33f, null, 11).x)
        val notch = CameraAlignmentPolicy.preset(CameraCutoutKind.WIDE_NOTCH, CameraCutoutKind.WIDE_NOTCH, 393f, 196.5f, 125.33f, 140f, 11)
        assertEquals(0, notch.y)
        assertEquals(1.181f, notch.widthScale!!, 0.001f) // (140 + 8) / 125.33
        assertEquals(1.2f, CameraAlignmentPolicy.preset(CameraCutoutKind.WIDE_NOTCH, CameraCutoutKind.NONE, 393f, 196.5f, 125.33f, null, 11).widthScale!!, 0.001f)
    }

    @Test fun tipLastsThreeDays() {
        val day = 24L * 60 * 60 * 1000
        assertFalse(CameraAlignmentPolicy.showTip(null, 10 * day))
        assertTrue(CameraAlignmentPolicy.showTip(day, day + 2 * day))
        assertFalse(CameraAlignmentPolicy.showTip(day, day + 3 * day))
    }

    @Test fun sideCamerasKeepTheIslandCentredByDefault() {
        fun auto(left: Int, right: Int, follow: Boolean = false) =
            IslandPlacementPolicy.automaticCenterX(listOf(IslandCutout(left, 0, right, 100)), 1080, 136, follow)
        assertEquals(null, auto(900, 1062))
        assertEquals(null, auto(80, 140))
        assertEquals(538, auto(490, 587)) // Pixel 6 Pro: a near-centre hole is followed exactly
        assertEquals(981, auto(900, 1062, follow = true)) // dot over the camera
        val placed = IslandPlacementPolicy.resolve(1080, 2340, 344, 117, 0, 28, false, 136, 28, 10, emptyList(), auto(900, 1062))
        assertEquals(0, placed.centerOffsetX)
    }

    @Test fun aWideIslandStaysOnTheCentre() {
        // Charging is 776 px wide on a 1080 px screen; it used to sit 45 px left to avoid the status icons.
        listOf(344, 608, 776, 1039).forEach { width ->
            val placed = IslandPlacementPolicy.resolve(1080, 2340, width, 117, 0, 18, false, 136, 28, 10, emptyList(), 540)
            assertTrue("width $width", placed.centerOffsetX in -1..1) // an odd width rounds by one pixel
        }
    }

    @Test fun aRightCameraIslandStopsAtTheEdge() {
        // A right hole at 338 of 393 with a 125 pill: clamped to the 12 edge, it still covers the hole (256..381).
        val placed = IslandPlacementPolicy.resolve(393, 850, 125, 37, 0, 11, false, 28, 12, 4, emptyList(), 338)
        assertEquals(256 + 62 - 196, placed.centerOffsetX)
    }

    @Test fun displayKeyIgnoresRotation() {
        assertEquals("1080x2424", AuroraPreferences.displayKey(1080, 2424))
        assertEquals("1080x2424", AuroraPreferences.displayKey(2424, 1080))
    }
}
