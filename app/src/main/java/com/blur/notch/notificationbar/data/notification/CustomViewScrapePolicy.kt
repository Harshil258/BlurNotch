package com.blur.notch.notificationbar.data.notification

/**
 * P1-2 (Motu `L()` / `dt2`): when to inflate an app's custom RemoteViews, and how much of it to read.
 * Inflation is costly and runs app layout code, so it is gated hard and cached per post.
 */
object CustomViewScrapePolicy {
    /** Motu keeps 50 scraped posts, keyed `key@postTime` (a repost gets a new postTime). */
    const val CACHE_SIZE = 50
    /** Past this the post goes on without scraped copy; the scrape still finishes and fills the cache. */
    const val TIME_BUDGET_MS = 150L
    const val MAX_VIEWS = 200
    const val MAX_TEXTS = 12

    fun cacheKey(key: String, postTime: Long): String = "$key@$postTime"

    /**
     * Clock posts always (their countdown lives in a custom Chronometer); anything else only when it is
     * ongoing, comes from a non-system app and carries no standard title/text extras.
     */
    fun shouldScrape(
        hasCustomView: Boolean,
        clock: Boolean,
        ongoing: Boolean,
        hasStandardText: Boolean,
        systemApp: Boolean,
    ): Boolean = hasCustomView && (clock || (ongoing && !hasStandardText && !systemApp))

    /** A determinate ProgressBar reading, or null (indeterminate / no max). */
    fun progress(progress: Int, max: Int, indeterminate: Boolean): Pair<Int, Int>? =
        if (indeterminate || max <= 0) null else progress.coerceIn(0, max) to max

    /** W3-CUSTOM-BUTTONS: at most this many tappable buttons are lifted out of a custom layout. */
    const val MAX_BUTTONS = 3
    private const val MAX_BUTTON_LABEL = 24

    /**
     * Picks the island's buttons from a custom layout's clickable views, in layout order: labelled
     * (text, else content description), deduplicated case-insensitively, trimmed, at most [MAX_BUTTONS].
     */
    fun <T> buttons(candidates: List<Triple<String?, String?, T>>): List<Pair<String, T>> {
        val seen = HashSet<String>()
        return candidates.mapNotNull { (text, description, target) ->
            val label = (text?.trim()?.ifEmpty { null } ?: description?.trim()?.ifEmpty { null })
                ?.take(MAX_BUTTON_LABEL) ?: return@mapNotNull null
            if (seen.add(label.lowercase())) label to target else null
        }.take(MAX_BUTTONS)
    }
}
