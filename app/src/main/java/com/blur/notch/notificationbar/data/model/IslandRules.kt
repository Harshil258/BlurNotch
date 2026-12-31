package com.blur.notch.notificationbar.data.model

/** Pure user visibility rules for when the island should show or step aside (B2). */
data class IslandVisibilityRules(
    val callsOnLock: Boolean = true,
    val hideInGames: Boolean = true,
    val callsInGames: Boolean = true,
    val cameraAside: Boolean = true,
    val keepInLandscape: Boolean = false
)

object IslandRules {
    fun shouldHideForRules(
        state: IslandState,
        locked: Boolean,
        inGame: Boolean,
        cameraBusy: Boolean,
        landscape: Boolean,
        landscapeHideAll: Boolean,
        rules: IslandVisibilityRules
    ): Boolean {
        val isCall = state is IslandState.IncomingCall || state is IslandState.OngoingCall
        val isAlarm = (state as? IslandState.LiveActivity)?.activity?.kind == LiveActivityKind.ALARM
        if (locked && isCall && !rules.callsOnLock) return true
        if (inGame && rules.hideInGames && !(isCall && rules.callsInGames) && !isAlarm) return true
        if (cameraBusy && rules.cameraAside && !isCall && !isAlarm) return true
        if (landscape && !rules.keepInLandscape && landscapeHideAll && !isCall && !isAlarm) return true
        return false
    }
}
