package com.blur.notch.notificationbar.service

import com.blur.notch.notificationbar.data.model.IslandState
import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.data.model.LiveActivityKind
import com.blur.notch.notificationbar.data.model.MusicTrack
import com.blur.notch.notificationbar.data.model.NotificationInfo
import com.blur.notch.notificationbar.data.notification.NotificationEventKind
import com.blur.notch.notificationbar.data.notification.NotificationEventPolicy
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** D-95: the compact count always equals the island-eligible sources still in the shade. */
@OptIn(ExperimentalCoroutinesApi::class)
class CompactCountStalenessTest {

    private val scope = TestScope(StandardTestDispatcher())
    private val shade = linkedMapOf<String, NotificationInfo>()

    @Before
    fun setUp() {
        IslandStateManager.resetForTesting()
        IslandStateManager.setScopeForTesting(scope)
    }

    @After
    fun tearDown() = IslandStateManager.resetForTesting()

    private fun chat(id: String, pkg: String, group: String, summary: Boolean = false, t: Long = System.currentTimeMillis()) =
        NotificationInfo(
            id = id, packageName = pkg, appName = pkg.substringAfterLast('.'), title = "Alex",
            text = "Message $id", timestamp = t, groupKey = "$pkg|$group", isGroupSummary = summary,
            importance = 4, category = "msg"
        )

    private fun sending(text: String) = NotificationInfo(
        id = SENDING, packageName = "com.aifivetech.aimess.app.debug", appName = "AIMESS Debug",
        title = "Sending messages…", text = text, isOngoing = true, isClearable = false,
        isProgressIndeterminate = true, importance = 2, category = "progress"
    )

    /** Same gating as the listener: quiet channel, no auto expand for ongoing progress. */
    private fun post(n: NotificationInfo) {
        shade[n.id] = n
        val quiet = n.importance < 3
        val ongoingProgress = n.isOngoing && (n.progressMax > 0 || n.isProgressIndeterminate)
        val eligible = NotificationEventPolicy.evaluate(n).kind != NotificationEventKind.IGNORED
        if (!eligible) {
            IslandStateManager.removeNotification(n.id)
            return
        }
        IslandStateManager.postNotification(
            n.copy(suppressAutomaticPresentation = quiet), autoExpand = !quiet && !ongoingProgress,
            displaySeconds = 4, displayMs = 3500L
        )
        scope.runCurrent()
    }

    private fun remove(id: String, retracted: Boolean) {
        shade.remove(id)
        IslandStateManager.removeNotificationDebounced(id, retracted)
        scope.runCurrent()
    }

    private fun advance(ms: Long) {
        scope.advanceTimeBy(ms)
        scope.runCurrent()
    }

    private fun shownIds(): List<String>? = when (val s = IslandStateManager.currentState.value) {
        is IslandState.Notification -> s.notifications.map { it.id }
        is IslandState.NotificationWithMusic -> s.notifications.map { it.id }
        else -> null
    }

    /** Eligible shade sources; a group summary never counts next to its own children. */
    private fun expectedIds(): Set<String> {
        val eligible = shade.values.filter { NotificationEventPolicy.evaluate(it).kind != NotificationEventKind.IGNORED }
        return eligible.filterNot { s ->
            s.isGroupSummary && eligible.any { !it.isGroupSummary && it.packageName == s.packageName && it.groupKey == s.groupKey }
        }.mapTo(mutableSetOf()) { it.id }
    }

    private fun assertCount(step: String) {
        val reading = (IslandStateManager.currentState.value as? IslandState.Notification)?.let { it.isExpanded && it.expandedByUser } == true
        val cleared = if (reading) IslandStateManager.clearedNotificationIds.value else emptySet()
        val queue = IslandStateManager.notificationSourceIds()
        assertEquals("$step: queue", expectedIds() + cleared, queue)
        shownIds()?.let { assertEquals("$step: shown count", queue, it.toSet()) }
    }

    private fun settleOwnerQueue() {
        post(chat("a1", "com.chat.one", "g1", t = 1))
        post(chat("s1", "com.chat.one", "g1", summary = true, t = 2))
        post(chat("a2", "com.chat.one", "g1", t = 3))
        post(chat("b1", "com.chat.two", "g2", t = 4))
        post(chat("s2", "com.chat.two", "g2", summary = true, t = 5))
        post(chat("m1", "com.mail.app", "inbox", t = 6))
        post(chat("m2", "com.mail.app", "inbox", t = 7))
        advance(4_000)
        assertCount("settled")
    }

    @Test
    fun ownerTimeline_removalsAndSilentProgressKeepCompactCountExact() {
        settleOwnerQueue()
        remove("a1", retracted = false)
        remove("s1", retracted = true)
        remove("a2", retracted = true)
        advance(3_500)
        assertCount("first removals")
        post(sending("Sending 1 message"))
        assertCount("silent progress")
        assertTrue("silent progress never queued", SENDING !in IslandStateManager.notificationSourceIds())
        repeat(4) { i ->
            post(sending("Sending ${i + 2} messages"))
            advance(1_000)
        }
        remove("b1", retracted = false)
        remove("s2", retracted = true)
        advance(3_500)
        assertCount("second removals")
        advance(10_000)
        assertCount("idle")
        remove(SENDING, retracted = true)
        advance(400)
        IslandStateManager.openNotifications()
        assertCount("reopened")
        assertEquals(setOf("m1", "m2"), shownIds()?.toSet())
    }

    @Test
    fun removalWhileReadingClearsOnlyUntilCollapse() {
        settleOwnerQueue()
        IslandStateManager.openNotifications()
        val reading = (IslandStateManager.currentState.value as IslandState.Notification).let { it.notifications[it.activeIndex].id }
        remove(reading, retracted = true)
        remove("m1".takeUnless { it == reading } ?: "m2", retracted = false)
        advance(3_500)
        assertCount("reading")
        assertTrue(reading in IslandStateManager.clearedNotificationIds.value)
        IslandStateManager.collapseExpanded()
        advance(100)
        assertCount("collapsed")
        assertTrue(IslandStateManager.clearedNotificationIds.value.isEmpty())
    }

    @Test
    fun removalUnderUserIdleCloseAndPreviewTimers() {
        post(chat("x1", "com.chat.one", "g1"))
        IslandStateManager.openNotifications()
        post(chat("x2", "com.chat.two", "g2"))
        remove("x1", retracted = true)
        advance(9_000)
        assertCount("idle closed")
        post(chat("x3", "com.chat.three", "g3"))
        remove("x2", retracted = false)
        advance(400)
        assertCount("preview")
        advance(15_000)
        assertCount("settled")
    }

    @Test
    fun removalWhileAnotherSurfaceOwnsTheIsland() {
        settleOwnerQueue()
        IslandStateManager.postMusicPlayback(MusicTrack(title = "Song", artist = "A", packageName = "com.spotify.music"), true)
        IslandStateManager.openMusic()
        remove("m1", retracted = false)
        remove("b1", retracted = true)
        remove("s2", retracted = true)
        advance(3_500)
        IslandStateManager.collapseExpanded()
        advance(100)
        assertCount("after music")
        IslandStateManager.postLiveActivity(LiveActivityInfo(id = "timer", kind = LiveActivityKind.TIMER, title = "Timer", isExpanded = true, expandedByUser = true))
        remove("m2", retracted = false)
        advance(400)
        IslandStateManager.clearLiveActivity("timer")
        advance(100)
        assertCount("after activity")
        IslandStateManager.openActionControl()
        remove("a1", retracted = false)
        advance(400)
        assertEquals(
            IslandStateManager.notificationSourceIds().size,
            (IslandStateManager.currentState.value as IslandState.ActionControl).notificationCount
        )
    }

    @Test
    fun lockedCompactShowsLiveCountNotTheLastSnapshot() {
        settleOwnerQueue()
        IslandStateManager.openNotifications()
        IslandStateManager.collapseExpanded()
        advance(100)
        IslandStateManager.onDeviceLocked()
        IslandStateManager.openNotifications()
        post(chat("late", "com.chat.late", "g9"))
        remove("m1", retracted = false)
        remove("m2", retracted = false)
        advance(400)
        assertCount("locked, card opened")
        IslandStateManager.postMusicPlayback(MusicTrack(title = "Song", artist = "A", packageName = "com.spotify.music"), true)
        IslandStateManager.openMusic()
        remove("b1", retracted = false)
        remove("s2", retracted = false)
        advance(400)
        assertCount("locked, music opened")
    }

    @Test
    fun reconcileDropsStaleItemsAndUnreadClearedIds() {
        settleOwnerQueue()
        IslandStateManager.openNotifications()
        val reading = (IslandStateManager.currentState.value as IslandState.Notification).let { it.notifications[it.activeIndex].id }
        remove(reading, retracted = true)
        advance(3_500)
        IslandStateManager.collapseExpanded()
        shade.keys.retainAll(setOf("b1", "s2"))
        IslandStateManager.reconcileNotificationSources(shade.keys + setOf("ignored_meter"))
        advance(100)
        assertCount("reconciled")
    }

    @Test
    fun silentOngoingProgressIsIgnoredButRealActivitiesStay() {
        assertEquals(NotificationEventKind.IGNORED, NotificationEventPolicy.evaluate(sending("Sending…")).kind)
        val chromeDownload = sending("50%").copy(packageName = "com.android.chrome", isProgressIndeterminate = false, progress = 5, progressMax = 10)
        assertEquals(NotificationEventKind.ONGOING, NotificationEventPolicy.evaluate(chromeDownload, recognizedActivity = true).kind)
        val nav = sending("Turn left").copy(category = "navigation", isProgressIndeterminate = false)
        assertEquals(NotificationEventKind.ONGOING, NotificationEventPolicy.evaluate(nav).kind)
        val call = sending("00:12").copy(category = "call", showChronometer = true)
        assertEquals(NotificationEventKind.ONGOING, NotificationEventPolicy.evaluate(call).kind)
        val stopwatch = sending("00:12").copy(isProgressIndeterminate = false, showChronometer = true)
        assertEquals(NotificationEventKind.ONGOING, NotificationEventPolicy.evaluate(stopwatch).kind)
        val loudUpload = sending("Uploading").copy(importance = 3)
        assertEquals(NotificationEventKind.ONGOING, NotificationEventPolicy.evaluate(loudUpload).kind)
    }

    private companion object {
        const val SENDING = "0|com.aifivetech.aimess.app.debug|7|null|10123"
    }
}
