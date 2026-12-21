package com.blur.notch.notificationbar.data.media

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** Expanded music card: track swipes and the album-art tint (Motu parity, D-109 bundle). */
object MusicCardPolicy {
    const val SWIPE_DP = 56f
    private const val DOMINANCE = 1.5f
    /** Cap on the tint colour; the scrim alpha ([scrimAlpha]) then lifts until text over a white cover keeps 4.5:1. */
    const val MAX_CARD_TINT_LUMINANCE = 0.05

    /**
     * 1 = next (swipe toward the start edge: left, or right in RTL), -1 = previous, 0 = not a track swipe.
     * A finger held past the long-press timeout before it moved is the hold-to-slide volume gesture, never a skip.
     */
    fun swipe(dx: Float, dy: Float, thresholdPx: Float, heldBeforeMoveMs: Long = 0L, longPressMs: Long = 500L, rtl: Boolean = false): Int {
        if (heldBeforeMoveMs >= longPressMs) return 0
        if (abs(dx) <= thresholdPx || abs(dx) <= DOMINANCE * abs(dy)) return 0
        val next = if (dx < 0f) 1 else -1
        return if (rtl) -next else next
    }

    private val likeWords = Regex("""(?i)(like|favou?rite|heart|thumbs?_?up|love|save to|add to (your )?library)""")
    private val negativeWords = Regex("""(?i)(dislike|thumbs?_?down)""")
    private val likedWords = Regex("""(?i)(unlike|remove|liked|unfavou?rite)""")

    /** [liked] = the action undoes a like ("Remove from Liked Songs"), so the heart shows filled. */
    data class LikeAction(val action: String, val liked: Boolean)

    /**
     * P1-10: the player's own "like" among its custom actions (Spotify, YouTube Music, Deezer…), as (action, name) pairs.
     * ponytail: name matching.
     */
    fun likeAction(actions: List<Pair<String, String>>): LikeAction? =
        actions.firstOrNull { (action, name) ->
            val text = "$action $name"
            likeWords.containsMatchIn(text) && !negativeWords.containsMatchIn(text)
        }?.let { (action, name) -> LikeAction(action, likedWords.containsMatchIn("$action $name")) }

    // P1-10: PlaybackStateCompat action bits and mode values (kept here so the policy stays JVM-testable).
    const val ACTION_SET_REPEAT_MODE = 1L shl 18
    const val ACTION_SET_SHUFFLE_MODE = 1L shl 21
    const val MODE_NONE = 0
    const val SHUFFLE_ALL = 1
    const val REPEAT_ONE = 1
    const val REPEAT_ALL = 2

    /**
     * Shuffle / repeat mode to show: the session's own mode when it reports one (>= 0), "off" when it only advertises
     * the action, null (control hidden) when the player has neither.
     */
    fun shownMode(actions: Long, actionBit: Long, sessionMode: Int?): Int? = when {
        sessionMode != null && sessionMode >= 0 -> sessionMode
        actions and actionBit != 0L -> MODE_NONE
        else -> null
    }

    fun nextShuffleMode(mode: Int): Int = if (mode == MODE_NONE) SHUFFLE_ALL else MODE_NONE

    /** off -> all -> one -> off (group counts as on). */
    fun nextRepeatMode(mode: Int): Int = when (mode) {
        MODE_NONE -> REPEAT_ALL
        REPEAT_ALL -> REPEAT_ONE
        else -> MODE_NONE
    }

    /** Most colourful reasonably bright pixel of a downscaled cover; null for an empty sample. */
    fun pickAccent(pixels: IntArray): Int? {
        if (pixels.isEmpty()) return null
        return pixels.maxByOrNull { p ->
            val r = (p shr 16 and 0xFF) / 255f; val g = (p shr 8 and 0xFF) / 255f; val b = (p and 0xFF) / 255f
            val hi = max(r, max(g, b)); val lo = min(r, min(g, b))
            val saturation = if (hi == 0f) 0f else (hi - lo) / hi
            saturation * hi + if (hi > 0.15f) 0.01f else 0f
        }
    }

    fun cardTint(argb: Int): Int {
        var r = argb shr 16 and 0xFF; var g = argb shr 8 and 0xFF; var b = argb and 0xFF
        while (luminance(rgb(r, g, b)) > MAX_CARD_TINT_LUMINANCE) {
            r = (r * 0.85f).toInt(); g = (g * 0.85f).toInt(); b = (b * 0.85f).toInt()
        }
        return rgb(r, g, b)
    }

    /** The dimmest text on the card: the 60 % white artist line. */
    const val TEXT_ALPHA = 0.6f
    private const val MIN_CONTRAST = 4.5

    /**
     * Contrast of [textAlpha] white text over the worst cover (pure white) under the scrim, all over the black island:
     * per channel bg = artAlpha * ((1 - a) * 1 + a * tint), text = textAlpha + (1 - textAlpha) * bg (sRGB blending).
     */
    fun worstCaseTextContrast(tint: Int, scrimAlpha: Float, artAlpha: Float, textAlpha: Float = TEXT_ALPHA): Double {
        fun bg(c: Int) = artAlpha * ((1f - scrimAlpha) + scrimAlpha * (c / 255f))
        fun pack(r: Float, g: Float, b: Float) = rgb((r * 255).toInt().coerceIn(0, 255), (g * 255).toInt().coerceIn(0, 255), (b * 255).toInt().coerceIn(0, 255))
        val (r, g, b) = Triple(bg(tint shr 16 and 0xFF), bg(tint shr 8 and 0xFF), bg(tint and 0xFF))
        val back = luminance(pack(r, g, b))
        val text = luminance(pack(textAlpha + (1 - textAlpha) * r, textAlpha + (1 - textAlpha) * g, textAlpha + (1 - textAlpha) * b))
        return (text + 0.05) / (back + 0.05)
    }

    /** Smallest scrim alpha from [floor] (in 0.05 steps) that keeps the artist line >= 4.5:1 over a white cover. */
    fun scrimAlpha(tint: Int, artAlpha: Float, floor: Float): Float {
        var a = floor
        while (a < 1f && worstCaseTextContrast(tint, a, artAlpha) < MIN_CONTRAST) a = (a + 0.05f).coerceAtMost(1f)
        return a
    }

    fun contrastWithWhite(argb: Int): Double = 1.05 / (luminance(argb) + 0.05)

    /** WCAG relative luminance. */
    fun luminance(argb: Int): Double {
        fun channel(c: Int): Double = (c / 255.0).let { if (it <= 0.03928) it / 12.92 else ((it + 0.055) / 1.055).pow(2.4) }
        return 0.2126 * channel(argb shr 16 and 0xFF) + 0.7152 * channel(argb shr 8 and 0xFF) + 0.0722 * channel(argb and 0xFF)
    }

    private fun rgb(r: Int, g: Int, b: Int): Int = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
}
