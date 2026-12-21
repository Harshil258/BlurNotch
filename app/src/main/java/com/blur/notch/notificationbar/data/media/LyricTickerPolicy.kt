package com.blur.notch.notificationbar.data.media

/**
 * D-124 (P2-3a): on-device lyrics from the Flyme status-bar-lyric protocol. Lyric apps post a notification
 * with Meizu's FLAG_ALWAYS_SHOW_TICKER whose ticker text is the current line. Nothing leaves the phone.
 */
object LyricTickerPolicy {
    const val FLAG_ALWAYS_SHOW_TICKER = 0x01000000
    private const val MAX_CHARS = 120

    /** The lyric line, or null when this post is not a lyric for the song now playing. */
    fun line(flags: Int, ticker: CharSequence?, playingPackage: String?, postingPackage: String): String? {
        if (flags and FLAG_ALWAYS_SHOW_TICKER == 0 || playingPackage == null) return null
        // ponytail: only the player's own ticker; third-party lyric apps (Lyricon) post under their own package
        // and are accepted when no player is matched only if owners ask (would need a package allowlist).
        if (postingPackage != playingPackage) return null
        return ticker?.toString()?.trim()?.take(MAX_CHARS)?.ifEmpty { null }
    }
}
