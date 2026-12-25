package com.blur.notch.notificationbar.data.model

import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt

enum class CameraCutoutKind(val analyticsName: String) {
    NONE("none"), CENTRE_HOLE("centre_hole"), LEFT_HOLE("left_hole"), RIGHT_HOLE("right_hole"), WIDE_NOTCH("wide_notch")
}

data class CameraAlignmentPreset(val x: Int, val y: Int, val widthScale: Float?, val heightScale: Float?)

/** D-90: "Line up with your camera". All lengths in dp unless named Px. */
object CameraAlignmentPolicy {
    const val TIP_WINDOW_MS = 3L * 24 * 60 * 60 * 1000
    const val WIDE_NOTCH_DP = 48f
    const val MIN_Y = 0
    const val MAX_Y = 80
    const val MIN_WIDTH_SCALE = 0.8f
    const val MAX_WIDTH_SCALE = 1.2f
    const val MIN_HEIGHT_SCALE = 0.9f
    const val MAX_HEIGHT_SCALE = 1.15f
    // Typical side punch-hole centres: ~11% of the width from the edge (43 dp on a 393 dp phone).
    private const val SIDE_HOLE_FRACTION = 0.11f

    fun showTip(eligibleAtMillis: Long?, nowMillis: Long): Boolean =
        eligibleAtMillis != null && eligibleAtMillis > 0 && nowMillis - eligibleAtMillis in 0 until TIP_WINDOW_MS

    fun classify(cutouts: List<IslandCutout>, screenWidthPx: Int, statusBarBottomPx: Int, density: Float): CameraCutoutKind {
        val hole = IslandPlacementPolicy.topCutout(cutouts, screenWidthPx, statusBarBottomPx) ?: return CameraCutoutKind.NONE
        val centre = (hole.left + hole.right) / 2f / screenWidthPx.coerceAtLeast(1)
        return when {
            centre < 0.4f -> CameraCutoutKind.LEFT_HOLE
            centre > 0.6f -> CameraCutoutKind.RIGHT_HOLE
            hole.right - hole.left >= WIDE_NOTCH_DP * density -> CameraCutoutKind.WIDE_NOTCH
            else -> CameraCutoutKind.CENTRE_HOLE
        }
    }

    /** X offsets that still move the pill (the edge clamp of [IslandPlacementPolicy.resolve]); 0 (automatic) is always allowed. */
    fun xOffsetRange(screenWidth: Float, anchorX: Float, pillWidth: Float, edge: Float): IntRange {
        val width = pillWidth.coerceIn(0f, screenWidth.coerceAtLeast(0f))
        val minLeft = edge.coerceAtMost((screenWidth - width) / 2).coerceAtLeast(0f)
        val maxLeft = (screenWidth - width - edge).coerceAtLeast((screenWidth - width) / 2)
        val naturalLeft = anchorX - width / 2
        val low = ceil(minLeft - naturalLeft).toInt()
        val high = floor(maxLeft - naturalLeft).toInt()
        return minOf(low, 0)..maxOf(high, 0)
    }

    /** One tap per cutout shape; a detected cutout of the same kind targets its real centre, [holeCenterX]. */
    fun preset(
        kind: CameraCutoutKind, detected: CameraCutoutKind, screenWidth: Float, anchorX: Float,
        idleWidth: Float, detectedWidth: Float?, defaultY: Int, holeCenterX: Float? = null,
    ): CameraAlignmentPreset {
        val target = holeCenterX?.takeIf { kind == detected } ?: when (kind) {
            CameraCutoutKind.LEFT_HOLE -> screenWidth * SIDE_HOLE_FRACTION
            CameraCutoutKind.RIGHT_HOLE -> screenWidth * (1 - SIDE_HOLE_FRACTION)
            else -> screenWidth / 2
        }
        val x = (target - anchorX).roundToInt()
        if (kind != CameraCutoutKind.WIDE_NOTCH) return CameraAlignmentPreset(x, defaultY, null, null)
        // A notch starts at the top edge: the pill hugs it and covers its width plus 4 dp each side.
        val width = detectedWidth?.takeIf { detected == CameraCutoutKind.WIDE_NOTCH }
            ?.let { ((it + 8f) / idleWidth).coerceIn(MIN_WIDTH_SCALE, MAX_WIDTH_SCALE) } ?: MAX_WIDTH_SCALE
        return CameraAlignmentPreset(x, MIN_Y, width, null)
    }
}
