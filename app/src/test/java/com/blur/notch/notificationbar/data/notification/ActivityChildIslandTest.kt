package com.blur.notch.notificationbar.data.notification

import com.blur.notch.notificationbar.data.model.NotificationInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** PD-026 / C06 / UX-C11: a message arriving while the user reads expanded music becomes a child, not a takeover. */
class ActivityChildIslandTest {
    private val engine = IslandBehaviorEngine()
    private fun n(id: String) = NotificationInfo(id = id, packageName = "p.$id", appName = "Chat", title = id, text = "hi", timestamp = 1L)

    @Test fun messageDuringUserExpandedMusicSpawnsChildAndKeepsQueue() {
        var s = IslandBehaviorState(queue = NotificationQueueState())
        s = engine.reduce(s, IslandEngineEvent.ActivityExpandedByUser(true), 1_000L).state
        assertEquals(IslandInteractionOwnership.USER_EXPANDED, s.ownership)
        val d = engine.reduce(s, IslandEngineEvent.IngestNotification(n("m1"), autoExpand = true), 1_100L)
        assertEquals(listOf("m1"), d.state.childNotices.map { it.key })
        assertEquals(1, d.state.queue.notifications.size)
        val collapsed = engine.reduce(d.state, IslandEngineEvent.ActivityExpandedByUser(false), 1_200L).state
        assertTrue("children merge visually on collapse", collapsed.childNotices.isEmpty())
        assertEquals("queue untouched", 1, collapsed.queue.notifications.size)
    }

    @Test fun activityExpandNeverStealsAnActiveReply() {
        val s = IslandBehaviorState(queue = NotificationQueueState(), ownership = IslandInteractionOwnership.REPLY_ACTIVE)
        assertEquals(IslandInteractionOwnership.REPLY_ACTIVE,
            engine.reduce(s, IslandEngineEvent.ActivityExpandedByUser(true), 1L).state.ownership)
    }
}
