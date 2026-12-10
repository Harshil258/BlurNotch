package com.blur.notch.notificationbar.data.notification

import com.blur.notch.notificationbar.data.model.NotificationInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationReducerTest {
    private val reducer = NotificationReducer()

    private fun notification(id: String, priority: Boolean, time: Long) = NotificationInfo(
        id = id,
        packageName = "test.$id",
        appName = id,
        title = id,
        text = "message",
        timestamp = time,
        isPriority = priority
    )

    @Test
    fun newestFirstDeterminesQueueOrderRegardlessOfPriority() {
        var state = NotificationQueueState()
        // normal item with newer timestamp 20
        state = reducer.reduce(state, NotificationEvent.Posted(notification("normal", false, 20)))
        // priority item with older timestamp 10
        state = reducer.reduce(state, NotificationEvent.Posted(notification("priority", true, 10)))

        // UX-C03: Newest first -> normal (20) precedes priority (10)
        assertEquals(listOf("normal", "priority"), state.notifications.map { it.id })
        assertEquals("normal", state.activeNotificationId)

        // Posting a priority item with newer timestamp 30 makes it active and head of queue
        state = reducer.reduce(state, NotificationEvent.Posted(notification("urgent", true, 30)))
        assertEquals(listOf("urgent", "normal", "priority"), state.notifications.map { it.id })
        assertEquals("urgent", state.activeNotificationId)
    }

    @Test
    fun deterministicTieBreakingForEqualTimestamps() {
        var state = NotificationQueueState()
        state = reducer.reduce(state, NotificationEvent.Posted(notification("item_a", false, 100)))
        state = reducer.reduce(state, NotificationEvent.Posted(notification("item_b", false, 100)))

        // Equal timestamps broken deterministically by ID descending
        assertEquals(listOf("item_b", "item_a"), state.notifications.map { it.id })
    }

    @Test
    fun repostReplacesTheSameNotification() {
        var state = NotificationQueueState()
        state = reducer.reduce(state, NotificationEvent.Posted(notification("download", false, 20)))
        state = reducer.reduce(state, NotificationEvent.Posted(notification("download", false, 30)))

        assertEquals(1, state.notifications.size)
        assertEquals(30L, state.notifications.single().timestamp)
    }

    @Test
    fun removalRestoresTheNextNotification() {
        var state = NotificationQueueState()
        state = reducer.reduce(state, NotificationEvent.Posted(notification("one", false, 20)))
        state = reducer.reduce(state, NotificationEvent.Posted(notification("two", false, 30)))
        state = reducer.reduce(state, NotificationEvent.Removed("two"))

        assertEquals(listOf("one"), state.notifications.map { it.id })
        assertEquals("one", state.activeNotificationId)
        assertTrue(state.activeNotification != null)
    }

    @Test
    fun removingAnotherNotificationPreservesExpandedSelection() {
        var state = NotificationQueueState()
        state = reducer.reduce(state, NotificationEvent.Posted(notification("first", false, 10)))
        state = reducer.reduce(state, NotificationEvent.Posted(notification("middle", false, 20)))
        state = reducer.reduce(state, NotificationEvent.Posted(notification("last", false, 30)))
        state = reducer.reduce(state, NotificationEvent.Selected("middle"))

        state = reducer.reduce(state, NotificationEvent.Removed("last"))

        assertEquals("middle", state.activeNotificationId)
    }

    @Test
    fun removingSelectedNotificationChoosesNearestSurvivor() {
        var state = NotificationQueueState()
        state = reducer.reduce(state, NotificationEvent.Posted(notification("first", false, 10)))
        state = reducer.reduce(state, NotificationEvent.Posted(notification("middle", false, 20)))
        state = reducer.reduce(state, NotificationEvent.Posted(notification("last", false, 30)))
        state = reducer.reduce(state, NotificationEvent.Selected("middle"))

        state = reducer.reduce(state, NotificationEvent.Removed("middle"))

        assertEquals("first", state.activeNotificationId)
    }

    @Test
    fun sameSenderWithDifferentAndroidKeysRemainsTwoSources() {
        var state = NotificationQueueState()
        val action = com.blur.notch.notificationbar.data.model.NotificationActionInfo(id = "reply", label = "Reply", isReply = true)
        val initial = notification("msg1", false, 100).copy(
            packageName = "com.whatsapp",
            title = "Alice",
            text = "Hey there",
            actions = listOf(action)
        )
        state = reducer.reduce(state, NotificationEvent.Posted(initial))

        // WhatsApp sends follow-up with different key or empty actions
        val update = notification("msg2", false, 110).copy(
            packageName = "com.whatsapp",
            title = "Alice",
            text = "Are you free?",
            actions = emptyList() // Omitted in sub-update
        )
        state = reducer.reduce(state, NotificationEvent.Posted(update))

        assertEquals(2, state.notifications.size)
        assertEquals(listOf("msg2", "msg1"), state.notifications.map { it.id })
    }

    @Test
    fun exactUpdateRemovesActionsNoLongerExposedBySource() {
        val action = com.blur.notch.notificationbar.data.model.NotificationActionInfo(
            id = "reply",
            label = "Reply",
            isReply = true
        )
        var state = reducer.reduce(
            NotificationQueueState(),
            NotificationEvent.Posted(notification("message", false, 100).copy(actions = listOf(action)))
        )

        state = reducer.reduce(
            state,
            NotificationEvent.Posted(notification("message", false, 110).copy(actions = emptyList()))
        )

        assertTrue(state.notifications.single().actions.isEmpty())
    }

    @Test
    fun dismissActiveRemovesActiveAndAdvancesToNext() {
        var state = NotificationQueueState()
        state = reducer.reduce(state, NotificationEvent.Posted(notification("first", false, 10)))
        state = reducer.reduce(state, NotificationEvent.Posted(notification("second", false, 20)))

        assertEquals("second", state.activeNotificationId)
        state = reducer.reduce(state, NotificationEvent.DismissActive)

        assertEquals(listOf("first"), state.notifications.map { it.id })
        assertEquals("first", state.activeNotificationId)
    }

    @Test
    fun queuePagingNextAndPreviousCycles() {
        var state = NotificationQueueState()
        state = reducer.reduce(state, NotificationEvent.Posted(notification("a", false, 10)))
        state = reducer.reduce(state, NotificationEvent.Posted(notification("b", false, 20)))
        state = reducer.reduce(state, NotificationEvent.Posted(notification("c", false, 30)))

        // Initial active is newest: "c" (order: c, b, a)
        assertEquals("c", state.activeNotificationId)

        // Next moves to b
        state = reducer.reduce(state, NotificationEvent.Next)
        assertEquals("b", state.activeNotificationId)

        // Next moves to a
        state = reducer.reduce(state, NotificationEvent.Next)
        assertEquals("a", state.activeNotificationId)

        // Next wraps around to c
        state = reducer.reduce(state, NotificationEvent.Next)
        assertEquals("c", state.activeNotificationId)

        // Previous moves to a
        state = reducer.reduce(state, NotificationEvent.Previous)
        assertEquals("a", state.activeNotificationId)
    }

    @Test
    fun ongoingSilentUpdateUpdatesInPlaceWithoutOverridingActiveNotification() {
        var state = NotificationQueueState()
        state = reducer.reduce(state, NotificationEvent.Posted(notification("activeChat", true, 50)))
        val download = notification("dl", false, 40).copy(
            isOngoing = true,
            progress = 10,
            progressMax = 100
        )
        state = reducer.reduce(state, NotificationEvent.Posted(download))

        // Set active to the active chat
        state = reducer.reduce(state, NotificationEvent.Selected("activeChat"))
        assertEquals("activeChat", state.activeNotificationId)

        // Silent progress update for download
        val downloadProgress = download.copy(progress = 50)
        state = reducer.reduce(state, NotificationEvent.Posted(downloadProgress, isSilentUpdate = true))

        assertEquals("activeChat", state.activeNotificationId)
        val updatedDl = state.notifications.first { it.id == "dl" }
        assertEquals(50, updatedDl.progress)
    }

    @Test
    fun silentPostAddsNotificationWithoutChangingExpandedSelection() {
        var state = NotificationQueueState()
        state = reducer.reduce(state, NotificationEvent.Posted(notification("first", false, 10)))
        state = reducer.reduce(state, NotificationEvent.Posted(notification("selected", false, 20)))
        state = reducer.reduce(state, NotificationEvent.Selected("first"))

        state = reducer.reduce(
            state,
            NotificationEvent.Posted(
                notification = notification("new", false, 30),
                isSilentUpdate = true
            )
        )

        assertEquals("first", state.activeNotificationId)
        assertEquals(listOf("new", "selected", "first"), state.notifications.map { it.id })
    }

    @Test
    fun queueCapPreservesSelectedPageAndOngoingWork() {
        var state = NotificationQueueState()
        repeat(NotificationReducer.MAX_NOTIFICATIONS) { index ->
            state = reducer.reduce(
                state,
                NotificationEvent.Posted(notification("item-$index", false, index.toLong()))
            )
        }
        state = reducer.reduce(state, NotificationEvent.Selected("item-0"))
        val ongoing = notification("navigation", true, 100).copy(isOngoing = true)

        state = reducer.reduce(
            state,
            NotificationEvent.Posted(ongoing, isSilentUpdate = true)
        )

        assertEquals(NotificationReducer.MAX_NOTIFICATIONS, state.notifications.size)
        assertEquals("item-0", state.activeNotificationId)
        assertTrue(state.notifications.any { it.id == "navigation" })
        assertTrue(state.notifications.any { it.id == "item-0" })
    }

    @Test
    fun childNotificationReplacesGroupSummaryWithoutDuplication() {
        val summary = notification("summary", false, 10).copy(
            packageName = "test.messages",
            groupKey = "messages",
            isGroupSummary = true
        )
        val child = notification("child", false, 20).copy(packageName = "test.messages", groupKey = "messages")
        var state = reducer.reduce(NotificationQueueState(), NotificationEvent.Posted(summary))

        state = reducer.reduce(state, NotificationEvent.Posted(child))

        assertEquals(listOf("child"), state.notifications.map { it.id })
    }

    @Test
    fun lateGroupSummaryIsIgnoredWhenChildrenAlreadyExist() {
        val child = notification("child", false, 20).copy(packageName = "test.messages", groupKey = "messages")
        val summary = notification("summary", false, 30).copy(
            packageName = "test.messages",
            groupKey = "messages",
            isGroupSummary = true
        )
        var state = reducer.reduce(NotificationQueueState(), NotificationEvent.Posted(child))

        state = reducer.reduce(state, NotificationEvent.Posted(summary))

        assertEquals(listOf("child"), state.notifications.map { it.id })
    }

    @Test
    fun presentationExpiryDoesNotEvictActiveNotificationFromQueue() {
        var state = NotificationQueueState()
        state = reducer.reduce(state, NotificationEvent.Posted(notification("whatsapp_msg", false, 10)))
        assertEquals(1, state.notifications.size)
        assertEquals("whatsapp_msg", state.activeNotificationId)

        // Heads-up display presentation expires after timeout
        state = reducer.reduce(state, NotificationEvent.Expired("whatsapp_msg"))

        // Monotonic retention: notification must remain in queue until dismissed by source or user
        assertEquals(1, state.notifications.size)
        assertEquals("whatsapp_msg", state.activeNotificationId)
    }
}
