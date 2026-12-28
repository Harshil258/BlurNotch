package com.blur.notch.notificationbar.data.model

/** Semantic destinations for gestures; the service performs the Android side effects. */
enum class IslandInteractionAction {
    NONE,
    OPEN_QUICK_CONTROLS,
    OPEN_NOTIFICATIONS,
    OPEN_NEXT_NOTIFICATION,
    OPEN_MUSIC,
    TOGGLE_EXPANSION,
    OPEN_SETTINGS,
    TORCH_OFF,
    PIN_PREVIEW,
    OPEN_SOURCE,
    OPEN_COMPANION,
    CUSTOM_ACTION,
    SHOW_CARD_MENU
}

/** D-85: tap = primary intent, long press / swipe down = expand, swipe up = collapse. */
object IslandInteractionPolicy {

    const val QUICK_CONTROLS = "QUICK_CONTROLS"
    private const val LEGACY_EXPAND_COLLAPSE = "EXPAND_COLLAPSE"
    const val TAP_OPEN_APP = "OPEN_APP"
    const val TAP_EXPAND = "EXPAND"

    /** Idle has nothing to expand: the legacy stored default means Quick Controls. */
    fun idleGestureAction(stored: String): String = if (stored == LEGACY_EXPAND_COLLAPSE) QUICK_CONTROLS else stored

    /** #11: with "Expand" chosen, tap does what long press does on a compact surface; idle and expanded are unchanged. */
    fun mainTap(state: IslandState, tapExpands: Boolean = false): IslandInteractionAction {
        val tap = defaultTap(state)
        val expand = mainExpand(state)
        return if (tapExpands && state !is IslandState.Minimal && tap != IslandInteractionAction.NONE &&
            expand != IslandInteractionAction.NONE) expand else tap
    }

    private fun defaultTap(state: IslandState): IslandInteractionAction = when (state) {
        is IslandState.Minimal -> IslandInteractionAction.CUSTOM_ACTION
        is IslandState.Notification -> when {
            state.isExpanded -> IslandInteractionAction.NONE
            state.notifications.size > 1 -> IslandInteractionAction.OPEN_NOTIFICATIONS
            else -> IslandInteractionAction.OPEN_SOURCE
        }
        is IslandState.NotificationWithMusic ->
            if (!state.isPlaying && state.notifications.size > 1) IslandInteractionAction.OPEN_NOTIFICATIONS
            else IslandInteractionAction.OPEN_SOURCE
        is IslandState.Music,
        is IslandState.OngoingCall -> IslandInteractionAction.OPEN_SOURCE
        is IslandState.LiveActivity -> when {
            state.activity.kind.isGestureInert() -> IslandInteractionAction.NONE
            // vendor 446894: the flashlight card tap turns the torch off.
            state.activity.kind == LiveActivityKind.FLASHLIGHT && state.activity.isExpanded -> IslandInteractionAction.TORCH_OFF
            else -> IslandInteractionAction.OPEN_SOURCE
        }
        is IslandState.Hidden,
        is IslandState.IncomingCall,
        is IslandState.CallSummary,
        is IslandState.ActionControl,
        is IslandState.RingerMode,
        is IslandState.Charging,
        is IslandState.RingerVolume,
        is IslandState.MediaVolume,
        is IslandState.BluetoothDevice,
        is IslandState.Welcome,
        is IslandState.PremiumExpiry -> IslandInteractionAction.NONE
    }

    /** Long press and swipe down on a compact surface. */
    fun mainExpand(state: IslandState): IslandInteractionAction = when {
        state.presentationMode == IslandPresentationMode.EXPANDED -> IslandInteractionAction.NONE
        state is IslandState.Notification -> IslandInteractionAction.OPEN_NOTIFICATIONS
        state is IslandState.NotificationWithMusic ->
            if (state.isPlaying) IslandInteractionAction.OPEN_MUSIC else IslandInteractionAction.OPEN_NOTIFICATIONS
        state is IslandState.Music -> IslandInteractionAction.OPEN_MUSIC
        state is IslandState.OngoingCall || state is IslandState.RingerMode -> IslandInteractionAction.TOGGLE_EXPANSION
        state is IslandState.LiveActivity ->
            if (state.activity.kind.isGestureInert()) IslandInteractionAction.NONE else IslandInteractionAction.TOGGLE_EXPANSION
        else -> IslandInteractionAction.NONE
    }

    // D-93: tap opens the large state, long press opens the Action Island; long press on an open card keeps its menu.
    @Suppress("UNUSED_PARAMETER")
    fun mainLongPress(state: IslandState, tapExpands: Boolean = false): IslandInteractionAction = when {
        state is IslandState.Minimal -> IslandInteractionAction.CUSTOM_ACTION
        // R-08: a card the user opened gets its menu; an auto preview pins (D-33).
        state is IslandState.Notification && state.isExpanded ->
            if (state.expandedByUser) IslandInteractionAction.SHOW_CARD_MENU else IslandInteractionAction.PIN_PREVIEW
        state is IslandState.LiveActivity && state.activity.isExpanded && state.activity.expandedByUser &&
            !state.activity.kind.isGestureInert() -> IslandInteractionAction.SHOW_CARD_MENU
        state.presentationMode == IslandPresentationMode.COMPACT && state !is IslandState.IncomingCall &&
            state !is IslandState.Hidden && state !is IslandState.ActionControl -> IslandInteractionAction.OPEN_QUICK_CONTROLS
        else -> mainExpand(state)
    }

    /** The side bubble follows the same Open app / Expand choice as the main island. */
    fun companionTap(state: IslandState, tapExpands: Boolean = false): IslandInteractionAction = when (state) {
        is IslandState.LiveActivity ->
            if (state.companion == null && state.mediaCompanion == null) mainTap(state, tapExpands)
            else if (tapExpands) IslandInteractionAction.OPEN_COMPANION else IslandInteractionAction.OPEN_SOURCE
        is IslandState.Notification -> if (!state.isExpanded && state.notifications.size > 1) {
            IslandInteractionAction.OPEN_NEXT_NOTIFICATION
        } else {
            mainTap(state, tapExpands)
        }
        is IslandState.NotificationWithMusic -> if (state.isPlaying || tapExpands) {
            IslandInteractionAction.OPEN_NOTIFICATIONS
        } else {
            IslandInteractionAction.OPEN_SOURCE
        }
        is IslandState.Music,
        is IslandState.OngoingCall -> mainTap(state, tapExpands)
        else -> IslandInteractionAction.NONE
    }

    fun companionLongPress(state: IslandState): IslandInteractionAction =
        if (state is IslandState.LiveActivity && (state.companion != null || state.mediaCompanion != null)) {
            IslandInteractionAction.OPEN_COMPANION
        } else {
            mainLongPress(state)
        }

    /** #7: a horizontal swipe cycles to the companion until it comes back to one already shown; then it hides them all. */
    fun cyclesActivity(companionId: String?, shownIds: Set<String>): Boolean = companionId != null && companionId !in shownIds

    fun swipeCyclesActivity(state: IslandState): Boolean = state is IslandState.LiveActivity &&
        state.presentationMode == IslandPresentationMode.COMPACT && !state.activity.kind.isGestureInert()

    private fun LiveActivityKind.isGestureInert() = this == LiveActivityKind.HOTSPOT || this == LiveActivityKind.FACE_UNLOCK
}

/** D-33: Quick Controls stays open for in-place toggles; anything that leaves the screen, or turns the torch off, collapses it. */
object ActionCollapsePolicy {
    fun shouldCollapse(leftScreen: Boolean, tile: ActionSystemTile? = null, torchWasOn: Boolean = false): Boolean =
        leftScreen || (tile == ActionSystemTile.TORCH && torchWasOn)
}

