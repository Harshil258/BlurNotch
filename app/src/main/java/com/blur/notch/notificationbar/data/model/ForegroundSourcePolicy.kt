package com.blur.notch.notificationbar.data.model

/**
 * D-109: a live activity, song or call hides while the app that posts it is in front (iPhone behaviour);
 * the lock screen and anything the user opened always show.
 */
object ForegroundSourcePolicy {
    private const val SYSTEM_UI = "com.android.systemui"

    /**
     * The shade, Quick Settings, keyboards, dialogs and our overlay never change the app in front.
     * [appWindowPackage] = package of the active/focused TYPE_APPLICATION window: our own activity there is a real
     * app switch, and a full-screen SystemUI app window (OEM recents) leaves no app in front.
     */
    fun nextForeground(previous: String?, candidate: String?, ownPackage: String, applicationWindow: Boolean, appWindowPackage: String? = null): String? {
        val pkg = candidate?.trim()?.takeIf(String::isNotEmpty) ?: return previous
        if (!applicationWindow) return previous
        if (pkg == SYSTEM_UI) return if (appWindowPackage == SYSTEM_UI) null else previous
        if (pkg == ownPackage) return if (appWindowPackage == ownPackage) ownPackage else previous
        if (pkg.endsWith(".permissioncontroller")) return previous
        return pkg
    }

    fun hides(sourcePackage: String?, foreground: String?, enabled: Boolean, locked: Boolean): Boolean =
        enabled && !locked && foreground != null && sourcePackage == foreground

    /** StatusBarNotification key is "userId|package|id|tag|uid". */
    fun packageOfKey(key: String?): String? = key?.split('|')?.getOrNull(1)?.takeIf(String::isNotEmpty)

    fun visible(
        surface: IslandState,
        foreground: String?,
        enabled: Boolean,
        locked: Boolean,
        callUiPackages: Set<String>,
        alternative: () -> IslandState
    ): IslandState {
        if (!enabled || locked || foreground == null) return surface
        fun own(pkg: String?) = pkg != null && pkg == foreground
        return when (surface) {
            is IslandState.LiveActivity -> when {
                surface.activity.isExpanded && surface.activity.expandedByUser -> surface
                own(surface.activity.sourcePackage) -> alternative()
                own(surface.companion?.sourcePackage) || own(surface.mediaCompanion?.packageName) -> surface.copy(
                    companion = surface.companion?.takeUnless { own(it.sourcePackage) },
                    mediaCompanion = surface.mediaCompanion?.takeUnless { own(it.packageName) }
                )
                else -> surface
            }
            is IslandState.Music -> if (!surface.isExpanded && own(surface.track.packageName)) alternative() else surface
            is IslandState.OngoingCall -> {
                val voip = packageOfKey(surface.sourceNotificationId)
                val inFront = if (voip != null) own(voip) else foreground in callUiPackages
                if (!surface.isExpanded && inFront) alternative() else surface
            }
            else -> surface
        }
    }
}
