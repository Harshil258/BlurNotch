package com.blur.notch.notificationbar.ui.components

import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.data.model.LiveActivityKind

/** Controls that are safe to expose for notification-backed activities. */
object LiveActivityControlPolicy {
    private val completionWords = setOf("stop", "end", "cancel")

    private val muteLabels = setOf("mute", "mute navigation", "mute voice guidance", "sound off")
    private val unmuteLabels = setOf("unmute", "unmute navigation", "unmute voice guidance", "sound on")
    private val endRouteLabels = setOf("end route", "stop navigation", "exit navigation", "end navigation")

    fun navigationSourceAction(activity: LiveActivityInfo?, action: IslandControlAction): com.blur.notch.notificationbar.data.model.NotificationActionInfo? {
        if (activity?.kind != LiveActivityKind.NAVIGATION || activity.sourceNotificationId == null) return null
        val labels = when (action) {
            IslandControlAction.NavigationMute -> muteLabels + unmuteLabels
            IslandControlAction.NavigationExit -> endRouteLabels
            else -> return null
        }
        return activity.sourceActions.firstOrNull { !it.isReply && it.label.trim().lowercase() in labels }
    }

    fun navigationIsMuted(activity: LiveActivityInfo?): Boolean =
        navigationSourceAction(activity, IslandControlAction.NavigationMute)?.label?.trim()?.lowercase() in unmuteLabels

    fun supports(activity: LiveActivityInfo, action: IslandControlAction): Boolean {
        if (action == IslandControlAction.NavigationMute || action == IslandControlAction.NavigationExit) {
            return navigationSourceAction(activity, action) != null
        }
        if (action in setOf(
                IslandControlAction.SportsDismiss,
                IslandControlAction.SportsRefresh,
                IslandControlAction.SportsAllMatches
            ) && activity.kind != LiveActivityKind.SPORTS
        ) return false
        if (action == IslandControlAction.SportsDismiss) return true
        if (action == IslandControlAction.SportsRefresh) {
            return activity.sourceNotificationId == null || activity.sourceActions.any { sourceAction ->
                listOf("refresh", "reload", "update").any(sourceAction.label.trim().lowercase()::contains)
            }
        }
        if (action == IslandControlAction.SportsAllMatches) {
            return activity.sourceNotificationId == null || activity.sourceHasContentIntent ||
                activity.sourceActions.any { sourceAction ->
                    listOf("all matches", "matches", "view", "open")
                        .any(sourceAction.label.trim().lowercase()::contains)
                }
        }
        if (activity.sourceNotificationId == null) return true
        val expectedKind = when (action) {
            IslandControlAction.ScreenRecordingStop -> LiveActivityKind.SCREEN_RECORDING
            IslandControlAction.VoiceMemoStop -> LiveActivityKind.VOICE_MEMO
            else -> return true
        }
        if (activity.kind != expectedKind) return true
        return activity.sourceActions.any { sourceAction ->
            val label = sourceAction.label.trim().lowercase()
            completionWords.any(label::contains)
        }
    }
}
