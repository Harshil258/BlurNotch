package com.blur.notch.notificationbar.data.model

import android.content.pm.ApplicationInfo
import android.os.Build

/** Pure user visibility rules for when the island should show or step aside (B2). */
data class IslandVisibilityRules(
    val callsOnLock: Boolean = true,
    val hideInGames: Boolean = true,
    val callsInGames: Boolean = true,
    val cameraAside: Boolean = true,
    val keepInLandscape: Boolean = false
)

/** Live signals feeding [IslandRules.shouldHideForRules] independently of privacy-dot prefs. */
data class IslandRuntimeSignals(
    val inGame: Boolean = false,
    val cameraBusy: Boolean = false
)

object IslandRules {
    @Suppress("DEPRECATION")
    fun isGameCategory(category: Int, flags: Int, sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
        if (sdkInt >= Build.VERSION_CODES.O) category == ApplicationInfo.CATEGORY_GAME
        else (flags and ApplicationInfo.FLAG_IS_GAME) != 0

    fun shouldHideForRules(
        state: IslandState,
        locked: Boolean,
        signals: IslandRuntimeSignals,
        landscape: Boolean,
        landscapeHideAll: Boolean,
        rules: IslandVisibilityRules
    ): Boolean = shouldHideForRules(
        state = state,
        locked = locked,
        inGame = signals.inGame,
        cameraBusy = signals.cameraBusy,
        landscape = landscape,
        landscapeHideAll = landscapeHideAll,
        rules = rules
    )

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
        val kind = (state as? IslandState.LiveActivity)?.activity?.kind
        val isAlarm = kind == LiveActivityKind.ALARM
        val isPrivacyDot = kind == LiveActivityKind.PRIVACY_INDICATOR
        if (locked && isCall && !rules.callsOnLock) return true
        // D-162: privacy indicators (camera/mic dot) are safety indicators and never step aside for camera or games.
        if (isPrivacyDot) return false
        if (!locked && inGame && rules.hideInGames && !(isCall && rules.callsInGames) && !isAlarm) return true
        if (cameraBusy && rules.cameraAside && !isCall && !isAlarm) return true
        if (landscape && !rules.keepInLandscape && landscapeHideAll && !isCall && !isAlarm) return true
        return false
    }
}
