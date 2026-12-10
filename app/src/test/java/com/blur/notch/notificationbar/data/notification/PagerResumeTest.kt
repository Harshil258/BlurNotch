package com.blur.notch.notificationbar.data.notification

import com.blur.notch.notificationbar.data.model.NotificationInfo
import org.junit.Assert.assertEquals
import org.junit.Test

class PagerResumeTest {
    private val engine = IslandBehaviorEngine()
    private fun item(id: String, at: Long) = NotificationInfo(id, "demo", "Demo", id, "text", timestamp = at)

    private fun sixQueued(): IslandBehaviorState {
        var s = IslandBehaviorState()
        (1..6).forEach { s = engine.reduce(s, IslandEngineEvent.IngestNotification(item("n$it", it * 1000L), autoExpand = false), it * 10L).state }
        return s
    }

    @Test
    fun reopeningAfterIdleResumesOnThePageTheUserWasReading() {
        var s = engine.reduce(sixQueued(), IslandEngineEvent.TapCompact, 100).state
        s = engine.reduce(s, IslandEngineEvent.SelectPage("n3"), 200).state
        s = engine.reduce(s, IslandEngineEvent.OutsideTap, 300).state
        s = engine.reduce(s, IslandEngineEvent.TapCompact, 300 + 10 * 60_000L).state
        assertEquals("n3", s.selectedKey)
    }

    @Test
    fun aNewArrivalSinceClosingOpensTheNewestInstead() {
        var s = engine.reduce(sixQueued(), IslandEngineEvent.TapCompact, 100).state
        s = engine.reduce(s, IslandEngineEvent.SelectPage("n3"), 200).state
        s = engine.reduce(s, IslandEngineEvent.SwipeUp, 300).state
        s = engine.reduce(s, IslandEngineEvent.IngestNotification(item("n7", 9000L), autoExpand = false), 400).state
        s = engine.reduce(s, IslandEngineEvent.TapCompact, 500).state
        assertEquals("n7", s.selectedKey)
    }
}
