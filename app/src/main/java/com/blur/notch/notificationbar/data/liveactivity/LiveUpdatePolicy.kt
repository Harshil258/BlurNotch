package com.blur.notch.notificationbar.data.liveactivity

import com.blur.notch.notificationbar.data.model.LiveProgressSegment

/** Android 16 Live Update (promoted ongoing) rules, D-86 #4. */
object LiveUpdatePolicy {
    const val FLAG_PROMOTED_ONGOING = 0x00040000
    const val MIN_COUNTDOWN_MS = 2 * 60 * 1000L

    fun isPromoted(flags: Int, requestPromoted: Boolean, ongoing: Boolean): Boolean =
        flags and FLAG_PROMOTED_ONGOING != 0 || (requestPromoted && ongoing)

    /** Elapsed-realtime target of a `when` countdown, only when it is at least 2 min ahead. */
    fun countdownBase(targetWallMillis: Long, nowWallMillis: Long, nowElapsedMillis: Long): Long? =
        (targetWallMillis - nowWallMillis).takeIf { it >= MIN_COUNTDOWN_MS }?.let { nowElapsedMillis + it }

    // ProgressStyle may omit EXTRA_PROGRESS_MAX; the track length is the sum of its segments.
    fun progressMax(declaredMax: Int, segments: List<LiveProgressSegment>): Int =
        declaredMax.takeIf { it > 0 } ?: segments.sumOf { it.length.coerceAtLeast(0) }
}
