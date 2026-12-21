package com.blur.notch.notificationbar.service.health

import android.content.Context
import com.blur.notch.notificationbar.service.PermissionUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class IslandHealthIssue(val label: String) {
    ACCESSIBILITY("the Accessibility service"),
    NOTIFICATIONS("Notification access")
}

data class IslandHealthSnapshot(
    val accessibilityEnabled: Boolean = true,
    val accessibilityConnected: Boolean = true,
    val listenerEnabled: Boolean = true,
    val listenerConnected: Boolean = true,
    val overlayPermission: Boolean = true,
    val batteryExempt: Boolean = true,
    val wasHealthy: Boolean = false,
    /** D-100: stops and OS restarts in the last 7 days (IslandHealthLog). */
    val stopsThisWeek: Int = 0
) {
    val issue: IslandHealthIssue?
        get() = when {
            !accessibilityEnabled || !accessibilityConnected -> IslandHealthIssue.ACCESSIBILITY
            !listenerEnabled || !listenerConnected -> IslandHealthIssue.NOTIFICATIONS
            else -> null
        }

    // Only a setup that once worked can be "turned off by Android"; first-run setup is the activation card's job.
    val stoppedIssue: IslandHealthIssue? get() = issue.takeIf { wasHealthy }
}

object IslandHealth {
    private const val PREFS = "island_health"
    private const val KEY_WAS_HEALTHY = "was_healthy"

    private val _state = MutableStateFlow(IslandHealthSnapshot())
    val state: StateFlow<IslandHealthSnapshot> = _state.asStateFlow()

    fun refresh(context: Context): IslandHealthSnapshot {
        val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val snapshot = IslandHealthSnapshot(
            accessibilityEnabled = PermissionUtils.isAccessibilityServiceEnabled(context),
            accessibilityConnected = PermissionUtils.isAccessibilityServiceWorking(context),
            listenerEnabled = PermissionUtils.isNotificationListenerEnabled(context),
            listenerConnected = PermissionUtils.isNotificationListenerWorking(context),
            overlayPermission = PermissionUtils.canDrawOverlays(context),
            batteryExempt = PermissionUtils.isBatteryRequirementMet(context),
            wasHealthy = prefs.getBoolean(KEY_WAS_HEALTHY, false),
            stopsThisWeek = IslandHealthLog.stopsThisWeek(context)
        ).let { s ->
            if (s.issue == null && !s.wasHealthy) {
                prefs.edit().putBoolean(KEY_WAS_HEALTHY, true).apply()
                s.copy(wasHealthy = true)
            } else s
        }
        _state.value = snapshot
        return snapshot
    }
}
