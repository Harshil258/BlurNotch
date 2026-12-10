package com.blur.notch.notificationbar.data.notification

/** Shared notification-display choices used by Settings and the listener. */
object NotificationDisplayDurationPolicy {
    const val DEFAULT_SECONDS = 5
    val options: List<Int> = listOf(2, 3, 5, 8, 10)
    /** Reference-compatible free choices; extended durations require Pro. */
    val freeOptions: Set<Int> = setOf(3, 5)

    /** D-85: preview 3.5 s, then compact 5 s (engine compactIdleMs). */
    const val D85_PREVIEW_MS = 3_500L

    // The expanded-delay slider starts at its 5 s default; the default (or less) means the D-85 3.5 s preview.
    fun expandedPreviewMs(sliderSeconds: Int): Long =
        if (sliderSeconds <= DEFAULT_SECONDS) D85_PREVIEW_MS else sliderSeconds * 1000L

    fun sanitize(seconds: Int): Int =
        seconds.takeIf { it in options } ?: DEFAULT_SECONDS

    private const val LONG_TEXT_CHARS = 80
    private const val CHARS_PER_EXTRA_SECOND = 60
    private const val LONG_TEXT_CAP_MS = 6000L

    /** D-85: long text earns ~1 s per 60 chars beyond 80, never past 6 s (or the user's longer setting). */
    fun previewMs(baseMs: Long, textLength: Int): Long {
        if (textLength <= LONG_TEXT_CHARS) return baseMs
        val extraSeconds = (textLength - LONG_TEXT_CHARS + CHARS_PER_EXTRA_SECOND - 1) / CHARS_PER_EXTRA_SECOND
        return minOf(baseMs + extraSeconds * 1000L, maxOf(baseMs, LONG_TEXT_CAP_MS))
    }
}
