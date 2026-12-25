package com.blur.notch.notificationbar.data.model

/** Identifies presentations explicitly opened by the user and therefore sticky. */
object IslandPresentationOwnershipPolicy {

    fun isUserOwned(state: IslandState): Boolean = when (state) {
        is IslandState.ActionControl -> true
        is IslandState.Notification -> state.isExpanded && state.expandedByUser
        is IslandState.Music -> state.isExpanded
        is IslandState.LiveActivity -> state.activity.isExpanded && state.activity.expandedByUser && !state.activity.kind.isTransientAlert
        is IslandState.RingerMode -> state.isExpanded
        else -> false
    }

    /** Closes on an outside tap and after "Close after" (D-108): user-owned cards and the opened call card. */
    fun closesWhenLeft(state: IslandState): Boolean =
        isUserOwned(state) || (state is IslandState.OngoingCall && state.isExpanded)

    fun canAutoCollapse(activity: LiveActivityInfo): Boolean =
        activity.isExpanded && !activity.expandedByUser && activity.kind != LiveActivityKind.ALARM

    /** Low-priority system confirmations must wait behind calls and live ongoing work. */
    fun blocksTransient(state: IslandState): Boolean = isUserOwned(state) ||
        // F-082: a message being read outranks a status HUD.
        (state is IslandState.Notification && state.isExpanded) ||
        state is IslandState.IncomingCall ||
        state is IslandState.OngoingCall ||
        (state is IslandState.LiveActivity && !state.activity.kind.isTransientAlert)
}
