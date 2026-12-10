package com.blur.notch.notificationbar.data.liveactivity

import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.data.model.LiveActivityKind

/** Maps the Android satellite modem's enabled signal into our app-owned model. */
fun satelliteActivityFor(enabled: Boolean): LiveActivityInfo? = if (enabled) {
    LiveActivityInfo(
        id = "system-satellite",
        kind = LiveActivityKind.SATELLITE,
        title = "Satellite",
        subtitle = "Satellite connection ready",
        isExpanded = false
    )
} else {
    null
}
