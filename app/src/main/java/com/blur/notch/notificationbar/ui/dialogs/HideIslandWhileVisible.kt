package com.blur.notch.notificationbar.ui.dialogs

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.blur.notch.notificationbar.service.IslandStateManager

// The island hides over our paywalls only while they are on screen; a backgrounded sheet must not hide it system-wide.
@Composable
fun HideIslandWhileVisible() = HoldWhileStarted(IslandStateManager::setPaywallActive)

// D-90: calibration look only while the alignment screen is started; a backgrounded screen must not leave it on.
@Composable
fun CalibrateIslandWhileVisible() = HoldWhileStarted(IslandStateManager::setCalibrationActive)

@Composable
private fun HoldWhileStarted(setHold: (Boolean) -> Unit) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        var held = false
        fun hold(on: Boolean) {
            if (held == on) return
            held = on
            setHold(on)
        }
        val observer = LifecycleEventObserver { _, _ -> hold(lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
            hold(false)
        }
    }
}
