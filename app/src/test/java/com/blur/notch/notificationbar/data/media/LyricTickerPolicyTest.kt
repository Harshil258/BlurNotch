package com.blur.notch.notificationbar.data.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LyricTickerPolicyTest {
    private val flag = LyricTickerPolicy.FLAG_ALWAYS_SHOW_TICKER

    @Test
    fun playerTickerWithFlagIsTheLyricLine() {
        assertEquals("Hello from the other side", LyricTickerPolicy.line(flag, "  Hello from the other side ", "com.app", "com.app"))
    }

    @Test
    fun otherPostsAreNotLyrics() {
        assertNull(LyricTickerPolicy.line(0, "line", "com.app", "com.app"))
        assertNull(LyricTickerPolicy.line(flag, "line", "com.app", "com.other"))
        assertNull(LyricTickerPolicy.line(flag, "line", null, "com.app"))
        assertNull(LyricTickerPolicy.line(flag, "  ", "com.app", "com.app"))
    }
}
