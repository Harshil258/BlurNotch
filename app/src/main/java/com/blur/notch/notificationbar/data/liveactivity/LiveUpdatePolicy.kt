package com.blur.notch.notificationbar.data.liveactivity

import com.blur.notch.notificationbar.data.model.LiveProgressSegment

/** Android 16 Live Update (promoted ongoing) rules, D-86 #4. */
object LiveUpdatePolicy {
    const val FLAG_PROMOTED_ONGOING = 0x00040000
    const val MIN_COUNTDOWN_MS = 2 * 60 * 1000L

    fun isPromoted(flags: Int, requestPromoted: Boolean, ongoing: Boolean): Boolean =
        flags and FLAG_PROMOTED_ONGOING != 0 || (requestPromoted && ongoing)

    private const val MIUI_FOCUS = "miui.focus.param"
    private const val SAMSUNG_ONGOING_PREFIX = "android.ongoingActivityNoti"

    /** D-109: HyperOS focus notifications and Samsung Now Bar ongoing activities are live on any API level. */
    fun isOemPromoted(extraKeys: Collection<String>, ongoing: Boolean): Boolean =
        ongoing && extraKeys.any { it == MIUI_FOCUS || it.startsWith(SAMSUNG_ONGOING_PREFIX) }

    // Key names unverified on a real payload (F-010): `android.ongoingActivityNoti*Progress` and `*ProgressMax`.
    fun samsungProgress(extras: Map<String, Any?>): Pair<Int, Int>? {
        val ints = extras.filterKeys { it.startsWith(SAMSUNG_ONGOING_PREFIX) }.mapNotNull { (k, v) -> (v as? Int)?.let { k to it } }
        val max = ints.firstOrNull { (k, _) -> k.contains("progress", true) && k.endsWith("max", true) }?.second
        val value = ints.firstOrNull { (k, _) -> k.endsWith("progress", true) }?.second
        return if (max != null && max > 0 && value != null) value.coerceIn(0, max) to max else null
    }

    fun isOemLiveKey(key: String): Boolean = key == MIUI_FOCUS || key.startsWith(SAMSUNG_ONGOING_PREFIX)

    /** Elapsed-realtime target of a `when` countdown, only when it is at least 2 min ahead. */
    fun countdownBase(targetWallMillis: Long, nowWallMillis: Long, nowElapsedMillis: Long): Long? =
        (targetWallMillis - nowWallMillis).takeIf { it >= MIN_COUNTDOWN_MS }?.let { nowElapsedMillis + it }

    // ProgressStyle may omit EXTRA_PROGRESS_MAX; the track length is the sum of its segments.
    fun progressMax(declaredMax: Int, segments: List<LiveProgressSegment>): Int =
        declaredMax.takeIf { it > 0 } ?: segments.sumOf { it.length.coerceAtLeast(0) }
}
