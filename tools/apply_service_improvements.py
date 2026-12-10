import os

# 1. Update IslandOverlayService.kt
overlay_path = r"app\src\main\java\com\blur\notch\notificationbar\service\IslandOverlayService.kt"
with open(overlay_path, "r", encoding="utf-8") as f:
    overlay_content = f.read()

target_overlay = """                                        ActionUtilityAction.EDIT -> startActivity(
                                            Intent(applicationContext, MainActivity::class.java)
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                .putExtra(MainActivity.EXTRA_OPEN_ACTION_ISLAND_EDITOR, true)
                                        )"""

replacement_overlay = """                                        ActionUtilityAction.EDIT -> startActivity(
                                            Intent(applicationContext, MainActivity::class.java)
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                                .putExtra(MainActivity.EXTRA_OPEN_ACTION_ISLAND_EDITOR, true)
                                        )
                                        ActionUtilityAction.BACK -> performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK)
                                        ActionUtilityAction.RECENTS -> performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS)
                                        ActionUtilityAction.NOTIFICATIONS -> performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS)
                                        ActionUtilityAction.QUICK_SETTINGS -> performGlobalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS)
                                        ActionUtilityAction.POWER_DIALOG -> performGlobalAction(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)"""

# Normalize newlines for replacement
overlay_content_norm = overlay_content.replace("\r\n", "\n")
target_overlay_norm = target_overlay.replace("\r\n", "\n")
replacement_overlay_norm = replacement_overlay.replace("\r\n", "\n")

if target_overlay_norm in overlay_content_norm:
    overlay_content_norm = overlay_content_norm.replace(target_overlay_norm, replacement_overlay_norm, 1)
    with open(overlay_path, "w", encoding="utf-8", newline="\n") as f:
        f.write(overlay_content_norm)
    print("Successfully updated IslandOverlayService.kt")
else:
    print("Warning: target_overlay not found in IslandOverlayService.kt")

# 2. Update NotificationLiveActivityMapper.kt
mapper_path = r"app\src\main\java\com\blur\notch\notificationbar\data\liveactivity\NotificationLiveActivityMapper.kt"
with open(mapper_path, "r", encoding="utf-8") as f:
    mapper_content = f.read()

mapper_content_norm = mapper_content.replace("\r\n", "\n")

target_mapper = """            return LiveActivityInfo(
                id = notification.id,
                kind = LiveActivityKind.DELIVERY,
                title = notification.title.ifBlank { notification.appName },
                subtitle = notification.text.ifBlank { "Delivery in progress" },
                progress = progress,
                isExpanded = false,
                entityName = restaurantName,
                secondaryText = notification.text,
                statusBadgeText = status,
                primaryMetric = eta,
                secondaryMetric = notification.subText ?: "Delivery Partner",
                actionPhoneNumber = phoneAction,
                isLiveSource = true
            )
        }

        return null"""

replacement_mapper = """            return LiveActivityInfo(
                id = notification.id,
                kind = LiveActivityKind.DELIVERY,
                title = notification.title.ifBlank { notification.appName },
                subtitle = notification.text.ifBlank { "Delivery in progress" },
                progress = progress,
                isExpanded = false,
                entityName = restaurantName,
                secondaryText = notification.text,
                statusBadgeText = status,
                primaryMetric = eta,
                secondaryMetric = notification.subText ?: "Delivery Partner",
                actionPhoneNumber = phoneAction,
                isLiveSource = true
            )
        }

        val isDownload = (downloadPackages.any(packageName::contains) ||
            downloadWords.any(searchableText::contains) ||
            notification.channelId.contains("download", ignoreCase = true)) &&
            (notification.progressMax > 0 || notification.isProgressIndeterminate)

        if (isDownload) {
            val progress = notification.progressFraction()
            val percentText = progress?.let { "${(it * 100).toInt()}%" } ?: ""
            val speedOrEta = notification.subText ?: notification.text
            return LiveActivityInfo(
                id = notification.id,
                kind = LiveActivityKind.DOWNLOAD,
                title = notification.title.ifBlank { notification.appName },
                subtitle = speedOrEta.ifBlank { "Download in progress" },
                progress = progress,
                isExpanded = false,
                entityName = notification.appName,
                secondaryText = percentText,
                statusBadgeText = if (notification.isProgressIndeterminate) "DOWNLOADING" else percentText,
                isLiveSource = true
            )
        }

        return null"""

if target_mapper.replace("\r\n", "\n") in mapper_content_norm:
    mapper_content_norm = mapper_content_norm.replace(target_mapper.replace("\r\n", "\n"), replacement_mapper.replace("\r\n", "\n"), 1)
    
    # Also add downloadPackages and downloadWords definitions
    extra_sets = """    private val downloadPackages = setOf(
        "com.android.providers.downloads",
        "com.android.chrome",
        "org.mozilla.firefox",
        "com.brave.browser",
        "com.google.android.apps.docs",
        "com.microsoft.skydrive",
        "com.xiaomi.mipicks",
        "com.heytap.market",
        "com.indus.appstore",
        "com.android.vending",
        "mega.privacy.android.app"
    )

    private val downloadWords = setOf(
        "downloading",
        "download",
        "transferring",
        "uploading",
        "upload",
        "installing"
    )

    private val navigationPackages = setOf("""
    
    mapper_content_norm = mapper_content_norm.replace("    private val navigationPackages = setOf(", extra_sets, 1)

    with open(mapper_path, "w", encoding="utf-8", newline="\n") as f:
        f.write(mapper_content_norm)
    print("Successfully updated NotificationLiveActivityMapper.kt")
else:
    print("Warning: target_mapper not found in NotificationLiveActivityMapper.kt")

# 3. Update NotificationEventPolicy.kt
policy_path = r"app\src\main\java\com\blur\notch\notificationbar\data\notification\NotificationEventPolicy.kt"
with open(policy_path, "r", encoding="utf-8") as f:
    policy_content = f.read()

policy_content_norm = policy_content.replace("\r\n", "\n")

target_policy = """        val progressComplete = !source.isProgressIndeterminate && source.progressMax > 0 && source.progress >= source.progressMax
        val live = progressActive || (source.isOngoing && !progressComplete && (recognizedActivity ||
            source.showChronometer || source.chronometerBaseElapsedRealtime > 0 ||
            source.category in setOf("navigation", "timer", "stopwatch", "call", "transport")))
        return when {"""

replacement_policy = """        val progressComplete = !source.isProgressIndeterminate && source.progressMax > 0 && source.progress >= source.progressMax

        // Reference app echo suppression: WhatsApp outgoing messages & Telegram container summaries
        val isSelfMessageEcho = source.packageName.contains("whatsapp") &&
            (source.text.contains(": You", ignoreCase = true) ||
             source.text.contains("：You") ||
             source.text.contains("− You") ||
             source.title.equals("You", ignoreCase = true))

        val isContainerSummaryOnly = source.packageName == "org.telegram.messenger" &&
            source.actions.isEmpty() &&
            source.text.contains("new messages from", ignoreCase = true)

        if (isSelfMessageEcho || isContainerSummaryOnly) {
            return NotificationEventDecision(NotificationEventKind.IGNORED, "self_echo_or_container_summary")
        }

        val live = progressActive || (source.isOngoing && !progressComplete && (recognizedActivity ||
            source.showChronometer || source.chronometerBaseElapsedRealtime > 0 ||
            source.category in setOf("navigation", "timer", "stopwatch", "call", "transport")))
        return when {"""

if target_policy.replace("\r\n", "\n") in policy_content_norm:
    policy_content_norm = policy_content_norm.replace(target_policy.replace("\r\n", "\n"), replacement_policy.replace("\r\n", "\n"), 1)
    with open(policy_path, "w", encoding="utf-8", newline="\n") as f:
        f.write(policy_content_norm)
    print("Successfully updated NotificationEventPolicy.kt")
else:
    print("Warning: target_policy not found in NotificationEventPolicy.kt")
