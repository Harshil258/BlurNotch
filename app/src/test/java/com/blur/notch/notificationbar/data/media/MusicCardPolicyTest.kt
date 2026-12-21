package com.blur.notch.notificationbar.data.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MusicCardPolicyTest {

    @Test
    fun horizontalSwipePastThresholdChangesTrack() {
        assertEquals(1, MusicCardPolicy.swipe(dx = -120f, dy = 10f, thresholdPx = 112f))
        assertEquals(-1, MusicCardPolicy.swipe(dx = 120f, dy = 10f, thresholdPx = 112f))
    }

    @Test
    fun shortOrDiagonalDragIsNotATrackSwipe() {
        assertEquals(0, MusicCardPolicy.swipe(dx = -100f, dy = 0f, thresholdPx = 112f))
        assertEquals(0, MusicCardPolicy.swipe(dx = -150f, dy = 120f, thresholdPx = 112f))
    }

    @Test
    fun cardTintKeepsWhiteTextReadable() {
        val tint = MusicCardPolicy.cardTint(0xFFFFE066.toInt())
        assertTrue(MusicCardPolicy.luminance(tint) <= MusicCardPolicy.MAX_CARD_TINT_LUMINANCE)
        assertTrue(MusicCardPolicy.contrastWithWhite(tint) >= 4.5)
        assertEquals(0xFF, tint ushr 24)
    }

    @Test
    fun accentPrefersTheMostColourfulPixel() {
        val grey = 0xFF808080.toInt(); val red = 0xFFD02020.toInt()
        assertEquals(red, MusicCardPolicy.pickAccent(intArrayOf(grey, red, grey)))
        assertNull(MusicCardPolicy.pickAccent(intArrayOf()))
    }

    // Old: swipe ignored the hold and RTL, returning 1 for both leftward cases.
    // Review fix 4: hold-then-slide is a volume slide, never a track skip; RTL mirrors like the compact pill.
    @Test
    fun reveals_bug_holdThenSlideNeverSkipsAndRtlMirrors() {
        assertEquals(0, MusicCardPolicy.swipe(dx = -120f, dy = 10f, thresholdPx = 112f, heldBeforeMoveMs = 600L, longPressMs = 500L))
        assertEquals(1, MusicCardPolicy.swipe(dx = -120f, dy = 10f, thresholdPx = 112f, heldBeforeMoveMs = 120L, longPressMs = 500L))
        assertEquals(-1, MusicCardPolicy.swipe(dx = -120f, dy = 10f, thresholdPx = 112f, rtl = true))
        assertEquals(1, MusicCardPolicy.swipe(dx = 120f, dy = 10f, thresholdPx = 112f, rtl = true))
    }

    // Old: fixed alpha 0.75 over full-alpha art (pre-API-31) = ~2.8:1 (third assertion).
    // Review fix 6: the 60 % white artist line must reach 4.5:1 over a white cover under the tinted scrim (both API paths).
    @Test
    fun reveals_bug_tintedScrimKeepsArtistLineReadableOnAWhiteCover() {
        val tint = MusicCardPolicy.cardTint(0xFFFFE066.toInt())
        val legacy = MusicCardPolicy.scrimAlpha(tint, artAlpha = 1f, floor = 0.75f)
        assertTrue(MusicCardPolicy.worstCaseTextContrast(tint, legacy, artAlpha = 1f) >= 4.5)
        val blurred = MusicCardPolicy.scrimAlpha(tint, artAlpha = 0.35f, floor = 0.55f)
        assertTrue(MusicCardPolicy.worstCaseTextContrast(tint, blurred, artAlpha = 0.35f) >= 4.5)
        // Sanity: the old fixed 0.75 alpha really is below 4.5:1 (the doc claim was false).
        assertTrue(MusicCardPolicy.worstCaseTextContrast(tint, 0.75f, artAlpha = 1f) < 4.5)
    }

    // P1-10: the player's own like action is found; a "remove from liked" action shows as liked; dislike never.
    @Test
    fun likeActionFromCustomActions() {
        assertEquals(MusicCardPolicy.LikeAction("ACTION_LIKE", liked = false),
            MusicCardPolicy.likeAction(listOf("SHUFFLE" to "Shuffle", "ACTION_LIKE" to "Like")))
        assertEquals(true, MusicCardPolicy.likeAction(listOf("toggle_fav" to "Remove from Liked Songs"))?.liked)
        assertNull(MusicCardPolicy.likeAction(listOf("thumbs_down" to "Dislike")))
        assertNull(MusicCardPolicy.likeAction(emptyList()))
    }

    @Test
    fun shuffleAndRepeatShownOnlyWhenThePlayerHasThem() {
        val P = MusicCardPolicy
        assertNull(P.shownMode(0L, P.ACTION_SET_SHUFFLE_MODE, -1))
        assertNull(P.shownMode(0L, P.ACTION_SET_SHUFFLE_MODE, null))
        assertEquals(P.MODE_NONE, P.shownMode(P.ACTION_SET_SHUFFLE_MODE, P.ACTION_SET_SHUFFLE_MODE, -1))
        assertEquals(P.REPEAT_ONE, P.shownMode(0L, P.ACTION_SET_REPEAT_MODE, P.REPEAT_ONE))
        assertEquals(P.SHUFFLE_ALL, P.nextShuffleMode(P.MODE_NONE))
        assertEquals(P.MODE_NONE, P.nextShuffleMode(P.SHUFFLE_ALL))
        assertEquals(P.REPEAT_ALL, P.nextRepeatMode(P.MODE_NONE))
        assertEquals(P.REPEAT_ONE, P.nextRepeatMode(P.REPEAT_ALL))
        assertEquals(P.MODE_NONE, P.nextRepeatMode(P.REPEAT_ONE))
    }
}
