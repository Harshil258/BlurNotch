package com.blur.notch.notificationbar.data.model

/** Pure presentation redaction: lock screen and classified sensitive unlocked previews. */
object LockScreenPrivacyPolicy {

    const val LOCK_OFF = "OFF"
    const val LOCK_COMPACT = "COMPACT"
    const val LOCK_FULL = "FULL"

    /** R-02 lock-screen level: OFF shows nothing, COMPACT keeps the compact pill (calls/alarms still break through), FULL is unchanged. */
    fun lockedSurface(mode: String, deviceLocked: Boolean, surface: IslandState, lastCompact: IslandState, urgent: Boolean): IslandState = when {
        !deviceLocked || mode == LOCK_FULL -> surface
        mode == LOCK_OFF -> IslandState.Hidden
        urgent || surface.presentationMode != IslandPresentationMode.EXPANDED -> surface
        else -> lastCompact
    }

    fun compactOnly(mode: String, deviceLocked: Boolean): Boolean = deviceLocked && mode != LOCK_FULL

    fun notification(
        source: NotificationInfo,
        deviceLocked: Boolean,
        hideSensitiveContent: Boolean,
        captureActive: Boolean = false
    ): NotificationInfo {
        val classifiedSensitive = com.blur.notch.notificationbar.data.notification.NotificationPriorityPolicy.isFinancialOrOtp(source)
        val protectDuringCapture = captureActive && hideSensitiveContent
        if (!deviceLocked && !protectDuringCapture && !(hideSensitiveContent && classifiedSensitive)) return source

        // PII & Financial Safety Contract (AUR-P2-016):
        // Financial balances, transaction amounts, and account numbers must NEVER
        // be displayed on the ambient lock screen to bystanders.
        if (deviceLocked && com.blur.notch.notificationbar.data.notification.NotificationPriorityPolicy.isFinancialTransaction(source)) {
            return redacted(source, source.appName.ifBlank { "Transaction Alert" }, "Payment received", "Unlock to view transaction details")
        }
        // VISIBILITY_SECRET: the app forbids any content on the lock screen, whatever the user setting.
        if (deviceLocked && source.hideOnLock) return redacted(source, source.appName, "New notification", "Unlock to view")

        if (!classifiedSensitive && (!hideSensitiveContent || !source.isSensitive)) return source
        if (deviceLocked && !classifiedSensitive && (source.publicTitle != null || source.publicText != null)) {
            val publicText = source.publicText ?: "New notification"
            return redacted(source, source.publicTitle ?: source.appName, publicText, publicText)
        }
        return redacted(
            source,
            source.appName,
            "New notification",
            if (deviceLocked) "Unlock to view" else "Content hidden by privacy settings"
        )
    }

    /** Callers drop a SECRET source entirely while locked (no child, no preview). */
    fun hiddenOnLock(source: NotificationInfo, deviceLocked: Boolean): Boolean = deviceLocked && source.hideOnLock

    private fun redacted(source: NotificationInfo, title: String, text: String, expandedText: String): NotificationInfo =
        source.copy(
            title = title,
            text = text,
            expandedText = expandedText,
            expandedTitle = null,
            subText = null,
            infoText = null,
            inboxLines = emptyList(),
            conversationTitle = null,
            messages = emptyList(),
            sourceShortCriticalText = null,
            progressTrackerIconPath = null,
            imagePath = null,
            picturePath = null,
            actions = emptyList(),
            replyChoices = emptyList(),
            hasContentIntent = false
        )

    fun contact(
        source: ContactInfo?,
        deviceLocked: Boolean,
        hideSensitiveContent: Boolean,
        incoming: Boolean
    ): ContactInfo? {
        if (source == null || !deviceLocked || !hideSensitiveContent) return source
        return ContactInfo(
            name = if (incoming) "Incoming call" else "Active call",
            phoneNumber = "",
            avatarUri = null
        )
    }

    fun callRecord(
        source: CallRecord?,
        deviceLocked: Boolean,
        hideSensitiveContent: Boolean
    ): CallRecord? {
        if (source == null || !deviceLocked || !hideSensitiveContent) return source
        val fallbackName = when (source.direction) {
            CallDirection.INCOMING -> "Incoming call"
            CallDirection.OUTGOING -> "Outgoing call"
            CallDirection.MISSED -> "Missed call"
        }
        return source.copy(
            contactName = fallbackName,
            phoneNumber = "",
            avatarUri = null
        )
    }
}
