package com.blur.notch.notificationbar.data.model

/** Shared shell bounds; width calibration never scales text, height or targets. */
object IslandGeometryConstraints {
    fun shellWidth(
        preferred: Float,
        minimum: Float,
        windowWidth: Float,
        sideInset: Float,
        companionWidth: Float,
        profileMaximum: Float,
    ): Float {
        val budget = (windowWidth - sideInset * 2 - companionWidth)
            .coerceIn(1f, profileMaximum.coerceAtLeast(1f))
        return maxOf(preferred, minimum).coerceIn(1f, budget)
    }

    fun expandedWidth(windowWidth: Float, margin: Float, maximum: Float): Float =
        (windowWidth - margin * 2).coerceAtLeast(0f).coerceAtMost(maximum)
    fun compactWidth(requested: Float, windowWidth: Float, reservedSide: Float,
                     companionWidth: Float, maximum: Float): Float =
        requested.coerceAtLeast(0f).coerceAtMost(
            (windowWidth - reservedSide * 2 - companionWidth).coerceAtLeast(0f).coerceAtMost(maximum)
        )
}
