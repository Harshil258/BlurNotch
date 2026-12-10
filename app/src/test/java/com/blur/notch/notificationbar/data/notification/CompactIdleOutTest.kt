package com.blur.notch.notificationbar.data.notification

import com.blur.notch.notificationbar.data.model.IslandState
import com.blur.notch.notificationbar.data.model.NotificationInfo
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.components.resolveOverlayDemoState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CompactIdleOutTest {
    private val engine = IslandBehaviorEngine()
    private val now = 10_000L

    private fun info(id: String, ongoing: Boolean = false, priority: Boolean = false) = NotificationInfo(
        id = id, packageName = "com.chat", appName = "Chat", title = "A", text = "hi",
        isOngoing = ongoing, isPriority = priority
    )

    private fun settledCompact(n: NotificationInfo): IslandBehaviorDecision {
        var s = engine.reduce(IslandBehaviorState(), IslandEngineEvent.IngestNotification(n), now).state
        s = engine.reduce(s, IslandEngineEvent.PreviewReadable(s.activeToken), now).state
        return engine.reduce(s, IslandEngineEvent.PreviewTimeout(s.activeToken), now)
    }

    @Test
    fun previewTimeout_schedulesIdleOut_andIdleKeepsQueue() {
        val collapsed = settledCompact(info("a"))
        val idle = collapsed.effects.filterIsInstance<IslandSideEffect.StartCompactIdleTimer>().single()
        assertEquals(5_000L, idle.durationMs)
        val out = engine.reduce(collapsed.state, IslandEngineEvent.CompactIdleTimeout(idle.token), now + 5_000)
        assertEquals("compact_idle_out_queue_kept", out.reason)
        assertEquals(IslandPresentationTarget.IDLE, out.state.targetPresentation)
        assertEquals(1, out.state.queue.notifications.size)
        assertTrue(out.effects.none { it is IslandSideEffect.CancelAndroidNotification })
    }

    @Test
    fun tapAfterIdleOut_reopensQueue() {
        val collapsed = settledCompact(info("a"))
        val token = collapsed.effects.filterIsInstance<IslandSideEffect.StartCompactIdleTimer>().single().token
        val idled = engine.reduce(collapsed.state, IslandEngineEvent.CompactIdleTimeout(token), now).state
        assertEquals(IslandDomainAction.ExpandNotification, engine.reduce(idled, IslandEngineEvent.TapCompact, now).action)
    }

    @Test
    fun newArrival_invalidatesIdleToken() {
        val collapsed = settledCompact(info("a"))
        val token = collapsed.effects.filterIsInstance<IslandSideEffect.StartCompactIdleTimer>().single().token
        val next = engine.reduce(collapsed.state, IslandEngineEvent.IngestNotification(info("b")), now).state
        assertEquals("stale_compact_idle_ignored", engine.reduce(next, IslandEngineEvent.CompactIdleTimeout(token), now).reason)
    }

    @Test
    fun ongoingItem_isExemptFromIdleOut() {
        assertTrue(settledCompact(info("live", ongoing = true)).effects.none { it is IslandSideEffect.StartCompactIdleTimer })
    }

    @Test
    fun badge_singlePriorityIsCompact_twoAreStacked() {
        assertEquals(IslandDemoState.NotificationCompact,
            resolveOverlayDemoState(IslandState.Notification(listOf(info("a", priority = true))), unseenCount = 5))
        assertEquals(IslandDemoState.NotificationStacked,
            resolveOverlayDemoState(IslandState.Notification(listOf(info("a"), info("b")))))
        assertEquals(IslandDemoState.Idle, resolveOverlayDemoState(IslandState.Notification(emptyList()), unseenCount = 3))
    }

    @Test
    fun p20_stressSameKeyChurn_neverDuplicates() {
        var s = IslandBehaviorState()
        repeat(200) { i ->
            val event = when (i % 3) {
                0 -> IslandEngineEvent.IngestNotification(info("k"))
                1 -> IslandEngineEvent.UpdateNotification(info("k").copy(text = "t$i"))
                else -> IslandEngineEvent.RemoveNotification("k")
            }
            s = engine.reduce(s, event, now + i).state
            assertTrue(s.queue.notifications.count { it.id == "k" } <= 1)
        }
    }
}
