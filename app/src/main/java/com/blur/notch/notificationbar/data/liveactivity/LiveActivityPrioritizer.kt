package com.blur.notch.notificationbar.data.liveactivity

import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.data.model.LiveActivityKind
import com.blur.notch.notificationbar.data.model.displayPriority

/** Selects the one activity that can occupy the single visible island surface. */
object LiveActivityPrioritizer {
    fun primary(activities: Collection<LiveActivityInfo>, now: Long = System.currentTimeMillis()): LiveActivityInfo? =
        ordered(activities, now).firstOrNull()

    /** Highest rank first; ties go to the newest. */
    fun ordered(activities: Collection<LiveActivityInfo>, now: Long = System.currentTimeMillis()): List<LiveActivityInfo> =
        activities
            .filter { it.expiresAtMillis == null || it.expiresAtMillis > now }
            .sortedWith(compareByDescending<LiveActivityInfo> { rank(it.kind) }.thenByDescending { it.startedAtMillis })

    // D-85: (call) > navigation > timer/stopwatch > recording > (music) > download > Live Update; the rest keep their display rank.
    fun rank(kind: LiveActivityKind): Int = when (kind) {
        LiveActivityKind.TIMER, LiveActivityKind.STOPWATCH -> 97
        LiveActivityKind.VOICE_MEMO, LiveActivityKind.SCREEN_RECORDING -> 94
        else -> kind.displayPriority
    }
}
