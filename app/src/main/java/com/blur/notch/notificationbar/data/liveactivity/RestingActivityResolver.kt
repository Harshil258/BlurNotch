package com.blur.notch.notificationbar.data.liveactivity

import com.blur.notch.notificationbar.data.model.IslandState
import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.data.model.LiveActivityKind
import com.blur.notch.notificationbar.data.model.isTransientAlert
import com.blur.notch.notificationbar.data.model.MusicTrack

internal data class RestingActivityContract(
    val primaryId: String,
    val primaryKind: LiveActivityKind,
    val companionId: String?,
    val companionKind: LiveActivityKind?,
    val iconOnly: Boolean,
    val mediaPackage: String?
) {
    companion object {
        fun from(rest: IslandState.LiveActivity) = RestingActivityContract(
            rest.activity.id, rest.activity.kind, rest.companion?.id, rest.companion?.kind, rest.iconOnly, rest.mediaCompanion?.packageName
        )
    }
}

internal object RestingActivityResolver {
    enum class Reason { CURRENT_SOURCES, ORIGIN_VALID, USER_PREFERENCE, SOURCES_CHANGED, NO_ONGOING_SOURCE }

    data class Resolution(val surface: IslandState.LiveActivity?, val reason: Reason)

    fun resolve(
        sources: Collection<LiveActivityInfo>,
        nowMillis: Long,
        origin: RestingActivityContract? = null,
        iconOnlyTimer: Boolean = false,
        media: MusicTrack? = null,
        preferredPrimaryId: String? = null
    ): Resolution {
        val ongoing = sources.filterNot { it.kind.isTransientAlert }
        if (ongoing.isEmpty()) return Resolution(null, Reason.NO_ONGOING_SOURCE)

        if (origin != null) {
            val originPrimary = ongoing.firstOrNull { it.id == origin.primaryId }
            val originCompanion = origin.companionId?.let { cid -> ongoing.firstOrNull { it.id == cid } }
            val originMediaValid = origin.mediaPackage != null && media?.packageName == origin.mediaPackage

            // Case 1: Both origin primary and origin companion are still active (REST-01..06, TR-B02..04, TR-B07, REST-12)
            if (originPrimary != null && origin.companionId != null && originCompanion != null) {
                val surface = IslandState.LiveActivity(
                    activity = originPrimary.copy(isExpanded = false, expandedByUser = false),
                    companion = originCompanion.copy(isExpanded = false, expandedByUser = false),
                    iconOnly = origin.iconOnly && originPrimary.kind == LiveActivityKind.TIMER,
                    mediaCompanion = null
                )
                return Resolution(surface, Reason.ORIGIN_VALID)
            }

            // Case 2: Origin primary and media companion are still active (TR-B11)
            if (originPrimary != null && origin.companionId == null && originMediaValid) {
                val surface = IslandState.LiveActivity(
                    activity = originPrimary.copy(isExpanded = false, expandedByUser = false),
                    companion = null,
                    iconOnly = origin.iconOnly && originPrimary.kind == LiveActivityKind.TIMER,
                    mediaCompanion = media
                )
                return Resolution(surface, Reason.ORIGIN_VALID)
            }

            // Case 3: Origin primary alone (no companion) is still active and no other activity began (REST-10, REST-11)
            if (originPrimary != null && origin.companionId == null && origin.mediaPackage == null) {
                val otherOngoing = ongoing.filter { it.id != originPrimary.id && it.kind != LiveActivityKind.HOTSPOT }
                if (otherOngoing.isEmpty() && media == null) {
                    val surface = IslandState.LiveActivity(
                        activity = originPrimary.copy(isExpanded = false, expandedByUser = false),
                        companion = null,
                        iconOnly = origin.iconOnly && originPrimary.kind == LiveActivityKind.TIMER,
                        mediaCompanion = null
                    )
                    return Resolution(surface, Reason.ORIGIN_VALID)
                }
            }
        }

        val primary = preferredPrimaryId?.let { id -> ongoing.firstOrNull { it.id == id } }
            ?: LiveActivityPrioritizer.primary(ongoing, nowMillis)
            ?: return Resolution(null, Reason.NO_ONGOING_SOURCE)
        val surface = compact(primary, ongoing, nowMillis, iconOnlyTimer, media)
        val reason = if (origin == null) Reason.CURRENT_SOURCES else Reason.SOURCES_CHANGED
        return Resolution(surface, reason)
    }

    fun compact(
        primary: LiveActivityInfo,
        sources: Collection<LiveActivityInfo>,
        nowMillis: Long,
        iconOnlyTimer: Boolean = false,
        media: MusicTrack? = null
    ): IslandState.LiveActivity {
        val companion = LiveActivityPrioritizer.primary(sources.filter {
            it.id != primary.id && !it.kind.isTransientAlert && it.kind != LiveActivityKind.HOTSPOT
        }, nowMillis)
        return IslandState.LiveActivity(
            activity = primary.copy(isExpanded = false, expandedByUser = false),
            companion = companion,
            iconOnly = iconOnlyTimer && primary.kind == LiveActivityKind.TIMER,
            mediaCompanion = media.takeIf { companion == null && !primary.kind.isTransientAlert }
        )
    }
}
