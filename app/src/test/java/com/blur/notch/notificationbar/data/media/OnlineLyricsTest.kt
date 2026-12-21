package com.blur.notch.notificationbar.data.media

import com.blur.notch.notificationbar.data.model.GestureRuleEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** D-141 LRC parsing + P2-1 time-window summary (pure). */
class OnlineLyricsTest {
    private val lrc = """
        [ar:Someone]
        [00:01.50]First line
        [00:05.00][00:20.25]Chorus
        [00:10.123]
        [01:02]Late
    """.trimIndent()

    @Test fun parsesStampsSortedAndIgnoresTags() {
        val lines = LrcParser.parse(lrc)
        assertEquals(listOf(1_500L, 5_000L, 10_123L, 20_250L, 62_000L), lines.map { it.atMs })
        assertEquals("Chorus", lines[3].text)
    }

    @Test fun lineAtPicksLastStartedLine() {
        val lines = LrcParser.parse(lrc)
        assertNull(LrcParser.lineAt(lines, 1_000L))
        assertEquals("First line", LrcParser.lineAt(lines, 1_500L))
        assertEquals("Chorus", LrcParser.lineAt(lines, 9_999L))
        assertNull("blank line = instrumental gap", LrcParser.lineAt(lines, 12_000L))
        assertEquals("Late", LrcParser.lineAt(lines, 300_000L))
    }

    @Test fun emptyOrNullIsNoLyrics() {
        assertTrue(LrcParser.parse(null).isEmpty())
        assertTrue(LrcParser.parse("plain text, no stamps").isEmpty())
    }

    @Test fun urlEncodesAndSendsSecondsOnly() {
        assertEquals(
            "https://lrclib.net/api/get?artist_name=The+Weeknd&track_name=Starboy&duration=230",
            OnlineLyrics.url("The Weeknd", "Starboy", 230_400L)
        )
        assertEquals("https://lrclib.net/api/get?artist_name=A&track_name=B", OnlineLyrics.url("A", "B", 0L))
    }

    @Test fun timeWindowSummary() {
        assertEquals("22:00\u201307:00", GestureRuleEngine.windowText(22 * 60, 7 * 60))
        assertEquals("00:05\u201323:59", GestureRuleEngine.windowText(5, 23 * 60 + 59))
        assertEquals("00:00", GestureRuleEngine.clock(24 * 60))
    }
}
