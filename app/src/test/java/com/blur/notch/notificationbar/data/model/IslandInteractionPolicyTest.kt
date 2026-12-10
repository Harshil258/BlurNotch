package com.blur.notch.notificationbar.data.model

import org.junit.Assert.assertEquals
import org.junit.Test

class IslandInteractionPolicyTest {

    @Test
    fun mainAndCompanionOwnDifferentSourcesInMusicNotificationSplit() {
        val playing = IslandState.NotificationWithMusic(
            notifications = listOf(notification("one")),
            track = MusicTrack("Song", "Artist"),
            isPlaying = true
        )
        assertEquals(IslandInteractionAction.OPEN_SOURCE, IslandInteractionPolicy.mainTap(playing))
        assertEquals(IslandInteractionAction.OPEN_MUSIC, IslandInteractionPolicy.mainExpand(playing))
        assertEquals(IslandInteractionAction.OPEN_NOTIFICATIONS, IslandInteractionPolicy.companionTap(playing))

        val paused = playing.copy(isPlaying = false)
        assertEquals(IslandInteractionAction.OPEN_SOURCE, IslandInteractionPolicy.mainTap(paused))
        assertEquals(IslandInteractionAction.OPEN_NOTIFICATIONS, IslandInteractionPolicy.mainExpand(paused))
        assertEquals(IslandInteractionAction.OPEN_SOURCE, IslandInteractionPolicy.companionTap(paused))
        val pausedStack = paused.copy(notifications = listOf(notification("one"), notification("two")))
        assertEquals(IslandInteractionAction.OPEN_NOTIFICATIONS, IslandInteractionPolicy.mainTap(pausedStack))
    }

    @Test
    fun stackedCompanionOpensNextNotificationInPager() {
        val state = IslandState.Notification(
            notifications = listOf(notification("one"), notification("two"))
        )
        assertEquals(
            IslandInteractionAction.OPEN_NEXT_NOTIFICATION,
            IslandInteractionPolicy.companionTap(state)
        )
    }

    // D-85: tap opens the source, a stacked tap opens the pager, idle tap runs the Gestures action.
    @Test
    fun singleTapOpensSourceStackOpensPagerAndIdleRunsCustomAction() {
        val music = IslandState.Music(MusicTrack("Song", "Artist"))
        assertEquals(IslandInteractionAction.OPEN_SOURCE, IslandInteractionPolicy.mainTap(music))

        val notification = IslandState.Notification(listOf(notification("one")))
        assertEquals(IslandInteractionAction.OPEN_SOURCE, IslandInteractionPolicy.mainTap(notification))
        val stacked = IslandState.Notification(listOf(notification("one"), notification("two")))
        assertEquals(IslandInteractionAction.OPEN_NOTIFICATIONS, IslandInteractionPolicy.mainTap(stacked))

        val minimal = IslandState.Minimal
        assertEquals(IslandInteractionAction.CUSTOM_ACTION, IslandInteractionPolicy.mainTap(minimal))
    }

    @Test
    fun longPressRunsIdleCustomActionAndOpensActionIsland() {
        assertEquals(IslandInteractionAction.CUSTOM_ACTION, IslandInteractionPolicy.mainLongPress(IslandState.Minimal))

        val music = IslandState.Music(MusicTrack("Song", "Artist"))
        assertEquals(IslandInteractionAction.OPEN_QUICK_CONTROLS, IslandInteractionPolicy.mainLongPress(music))
        assertEquals(IslandInteractionAction.NONE, IslandInteractionPolicy.mainLongPress(music.copy(isExpanded = true)))
        val timer = IslandState.LiveActivity(LiveActivityInfo("t", LiveActivityKind.TIMER, "Timer"))
        assertEquals(IslandInteractionAction.OPEN_QUICK_CONTROLS, IslandInteractionPolicy.mainLongPress(timer))

        val notification = IslandState.Notification(listOf(notification("one")))
        assertEquals(IslandInteractionAction.OPEN_QUICK_CONTROLS, IslandInteractionPolicy.mainLongPress(notification))

        assertEquals(IslandInteractionAction.OPEN_QUICK_CONTROLS, IslandInteractionPolicy.mainLongPress(IslandState.Charging(50)))
    }

    @Test
    fun viewedActiveNotificationsRemainReachableByTapAndLongPress() {
        val visibility = com.blur.notch.notificationbar.data.notification.NotificationVisibilityState()
        visibility.synchronize(listOf("one", "two", "three"))
        listOf("one", "two", "three").forEach { visibility.markSeen(it) }
        val compactNotificationStack = IslandState.Notification(
            notifications = listOf(notification("one"), notification("two"), notification("three")),
            isExpanded = false,
            expandedByUser = true
        )

        assertEquals(0, visibility.unseenCount())
        assertEquals(
            IslandInteractionAction.OPEN_NOTIFICATIONS,
            IslandInteractionPolicy.mainTap(compactNotificationStack)
        )
        assertEquals(
            IslandInteractionAction.OPEN_QUICK_CONTROLS,
            IslandInteractionPolicy.mainLongPress(compactNotificationStack)
        )
        assertEquals(3, compactNotificationStack.notifications.size)
    }

    @Test
    fun expandedBackgroundTapDoesNothing() {
        val expanded = IslandState.Notification(listOf(notification("one")), isExpanded = true)
        assertEquals(IslandInteractionAction.NONE, IslandInteractionPolicy.mainTap(expanded))
        assertEquals(IslandInteractionAction.SHOW_CARD_MENU, IslandInteractionPolicy.mainLongPress(expanded.copy(expandedByUser = true)))
        assertEquals(IslandInteractionAction.PIN_PREVIEW, IslandInteractionPolicy.mainLongPress(expanded.copy(expandedByUser = false)))
    }

    @Test
    fun torchPillLongPressOpensCardAndCardTapTurnsTorchOff() {
        val pill = IslandState.LiveActivity(LiveActivityInfo("flashlight", LiveActivityKind.FLASHLIGHT, "Flashlight"))
        val card = IslandState.LiveActivity(LiveActivityInfo("flashlight", LiveActivityKind.FLASHLIGHT, "Flashlight", isExpanded = true))
        val hotspot = IslandState.LiveActivity(LiveActivityInfo("hotspot", LiveActivityKind.HOTSPOT, "Hotspot"))
        assertEquals(IslandInteractionAction.OPEN_SOURCE, IslandInteractionPolicy.mainTap(pill))
        assertEquals(IslandInteractionAction.TOGGLE_EXPANSION, IslandInteractionPolicy.mainExpand(pill))
        assertEquals(IslandInteractionAction.TORCH_OFF, IslandInteractionPolicy.mainTap(card))
        assertEquals(IslandInteractionAction.OPEN_QUICK_CONTROLS, IslandInteractionPolicy.mainLongPress(pill))
        assertEquals(IslandInteractionAction.NONE, IslandInteractionPolicy.mainTap(hotspot))
    }

    @Test
    fun actionCollapsePolicyCollapsesOnlyWhenLeavingOrTorchOff() {
        assertEquals(true, ActionCollapsePolicy.shouldCollapse(leftScreen = true))
        assertEquals(false, ActionCollapsePolicy.shouldCollapse(leftScreen = false, tile = ActionSystemTile.WIFI))
        assertEquals(true, ActionCollapsePolicy.shouldCollapse(leftScreen = true, tile = ActionSystemTile.WIFI))
        assertEquals(false, ActionCollapsePolicy.shouldCollapse(leftScreen = false, tile = ActionSystemTile.TORCH, torchWasOn = false))
        assertEquals(true, ActionCollapsePolicy.shouldCollapse(leftScreen = false, tile = ActionSystemTile.TORCH, torchWasOn = true))
    }

    private fun notification(id: String) = NotificationInfo(
        id = id,
        packageName = "test.$id",
        appName = "Messages",
        title = id,
        text = "Hello"
    )
}
