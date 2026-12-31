package com.blur.notch.notificationbar.service

import com.blur.notch.notificationbar.data.model.IslandState
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first

/**
 * Pure gate for the one-time Welcome island card (B3 / H2).
 * Ensures the card never appears over setup/permission pages or while camera alignment is pending/active.
 */
object WelcomeGate {
    fun canShow(
        welcomeShown: Boolean,
        homeReached: Boolean,
        alignmentPending: Boolean,
        calibrationActive: Boolean,
        islandState: IslandState,
        windowAttached: Boolean
    ): Boolean =
        !welcomeShown &&
            homeReached &&
            !alignmentPending &&
            !calibrationActive &&
            windowAttached &&
            (islandState is IslandState.Hidden || islandState is IslandState.Minimal)

    suspend fun awaitAndPostWelcome(
        welcomeShown: Flow<Boolean>,
        homeReached: Flow<Boolean>,
        alignmentPending: Flow<Boolean>,
        calibrationActive: Flow<Boolean>,
        currentState: Flow<IslandState>,
        isWindowAttached: () -> Boolean,
        settleDelayMs: Long = 500L,
        markShown: suspend () -> Unit,
        postWelcome: () -> Unit
    ): Boolean {
        if (welcomeShown.first()) return false
        while (true) {
            combine(
                welcomeShown,
                homeReached,
                alignmentPending,
                calibrationActive,
                currentState
            ) { shown, home, pending, calibrating, state ->
                if (shown) null
                else canShow(
                    welcomeShown = false,
                    homeReached = home,
                    alignmentPending = pending,
                    calibrationActive = calibrating,
                    islandState = state,
                    windowAttached = isWindowAttached()
                )
            }.filter { it != false }.first().let { ready ->
                if (ready == null) return false
            }
            // Let a same-frame transition (e.g. Home immediately pushing CameraAlignment) acquire its hold.
            if (settleDelayMs > 0L) delay(settleDelayMs)
            val stillReady = canShow(
                welcomeShown = welcomeShown.first(),
                homeReached = homeReached.first(),
                alignmentPending = alignmentPending.first(),
                calibrationActive = calibrationActive.first(),
                islandState = currentState.first(),
                windowAttached = isWindowAttached()
            )
            if (!stillReady) continue
            markShown()
            postWelcome()
            return true
        }
    }
}
