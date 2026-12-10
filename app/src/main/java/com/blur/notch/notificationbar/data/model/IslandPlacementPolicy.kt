package com.blur.notch.notificationbar.data.model

/** Public display-cutout rectangles in screen pixels; no device-name exceptions. */
data class IslandCutout(val left: Int, val top: Int, val right: Int, val bottom: Int)
data class IslandPlacement(val centerOffsetX: Int, val top: Int)

object IslandPlacementPolicy {
    /**
     * Content never occupies physical camera pixels. Expanded controls sit below
     * the status bar; compact content moves below only an intersecting cutout.
     * Calibration is in dp and is converted once at the Android boundary.
     */
    fun resolve(
        screenWidth: Int, screenHeight: Int, bodyWidth: Int, bodyHeight: Int,
        requestedX: Int, requestedY: Int, expanded: Boolean, statusBarBottom: Int,
        edge: Int, clearance: Int, cutouts: List<IslandCutout>, anchorCenterX: Int? = null, endReserve: Int = 0
    ): IslandPlacement {
        val width = bodyWidth.coerceIn(0, screenWidth.coerceAtLeast(0))
        val minLeft = edge.coerceAtMost((screenWidth - width) / 2).coerceAtLeast(0)
        val maxLeft = (screenWidth - width - edge).coerceAtLeast((screenWidth - width) / 2)
        val left = ((anchorCenterX?.minus(width / 2) ?: ((screenWidth - width) / 2)) + requestedX)
            .coerceIn(minLeft, maxLeft)
            .coerceAtMost((screenWidth - width - endReserve).coerceAtLeast(minLeft))
        var top = maxOf(requestedY, if (expanded) statusBarBottom + clearance else 0)
        cutouts.sortedBy { it.top }.forEach { hole ->
            if (left < hole.right + clearance && left + width > hole.left - clearance &&
                top < hole.bottom + clearance && top + bodyHeight > hole.top - clearance) {
                top = hole.bottom + clearance
            }
        }
        top = top.coerceIn(0, (screenHeight - bodyHeight).coerceAtLeast(0))
        return IslandPlacement(left + width / 2 - screenWidth / 2, top)
    }

    /** #3: the right-side status icons (battery, privacy dot) keep 72 dp of the 393 dp reference, scaled. */
    fun statusIconsReserve(screenWidth: Int): Int = screenWidth * STATUS_ICONS_RESERVE_DP / REFERENCE_WIDTH_DP

    /** D-90: an island placed right of 60% (a right camera) owns that corner, so the status-icon reserve drops. */
    fun endReserveFor(screenWidth: Int, requestedCenterX: Int): Int =
        if (requestedCenterX * 5 > screenWidth * 3) 0 else statusIconsReserve(screenWidth)

    /** #3: false when the split group (pill + detached circle) centred on [centerX] would reach the status icons. */
    fun companionFits(screenWidth: Int, centerX: Int, splitWidth: Int): Boolean =
        centerX + (splitWidth + 1) / 2 <= screenWidth - statusIconsReserve(screenWidth)

    private const val STATUS_ICONS_RESERVE_DP = 72
    private const val REFERENCE_WIDTH_DP = 393

    /** The camera cutout on the top edge; null when the top edge has none, e.g. landscape. */
    fun topCutout(cutouts: List<IslandCutout>, screenWidth: Int, statusBarBottom: Int): IslandCutout? =
        cutouts.filter { it.top <= 0 && it.bottom <= statusBarBottom.coerceAtLeast(1) && it.right - it.left < screenWidth / 2 }
            .minByOrNull { it.top }

    /** Centre X of the camera hole on the top edge; null (screen centre) when the top edge has none, e.g. landscape. */
    fun topCutoutCenterX(cutouts: List<IslandCutout>, screenWidth: Int, statusBarBottom: Int): Int? =
        topCutout(cutouts, screenWidth, statusBarBottom)?.let { (it.left + it.right) / 2 }
}

/** D-85: the foreground app is fullscreen when it covers the display and no status bar window is shown. */
object ForegroundFullscreenPolicy {
    fun isFullscreen(displayWidth: Int, displayHeight: Int, appBounds: IslandCutout?, statusBarShown: Boolean): Boolean =
        appBounds != null && !statusBarShown && appBounds.left <= 0 && appBounds.top <= 0 &&
            appBounds.right >= displayWidth && appBounds.bottom >= displayHeight

    /** #2: the pulled-down shade or Quick Settings is a top-anchored system window taller than half the display. */
    fun coversShade(displayHeight: Int, bounds: IslandCutout): Boolean =
        bounds.top <= 0 && bounds.bottom - bounds.top > displayHeight / 2

    fun isShadeTitle(title: CharSequence?): Boolean =
        title != null && SHADE_TITLES.any { title.contains(it, ignoreCase = true) }

    private val SHADE_TITLES = listOf("notification shade", "notificationshade", "quick settings", "statusbar")

    /** A system window hugging the top edge, shorter than a quarter of the display, is the status bar. */
    fun isStatusBar(displayWidth: Int, displayHeight: Int, bounds: IslandCutout): Boolean =
        bounds.top <= 0 && bounds.bottom - bounds.top in 1 until displayHeight / 4 &&
            bounds.right - bounds.left >= displayWidth / 2
}

/** #8: landscape never follows the side camera; a call, navigation or recording keeps a top-centre dot, the rest hides. */
object LandscapeIslandPolicy {
    enum class Mode { NORMAL, DOT, HIDDEN }

    private val DOT_KINDS = setOf(LiveActivityKind.NAVIGATION, LiveActivityKind.SCREEN_RECORDING, LiveActivityKind.VOICE_MEMO)

    fun mode(landscape: Boolean, state: IslandState): Mode = when {
        !landscape || state is IslandState.IncomingCall -> Mode.NORMAL
        state is IslandState.OngoingCall -> Mode.DOT
        state is IslandState.LiveActivity && state.activity.kind in DOT_KINDS -> Mode.DOT
        else -> Mode.HIDDEN
    }
}
