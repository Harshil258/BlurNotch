package com.blur.notch.notificationbar.data.liveactivity

import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.data.model.LiveActivityKind
import com.blur.notch.notificationbar.data.model.NotificationInfo

/**
 * Converts only authoritative ongoing notification payloads into live
 * activities. The mapper is deliberately pure so source-specific heuristics
 * stay out of the overlay and are easy to replace with app integrations later.
 */
object NotificationLiveActivityMapper {

    // D-79: every update carries the source's buttons; Maps re-posts identical copy every few seconds and a
    // dropped duplicate used to leave the island without "End Route".
    fun map(notification: NotificationInfo): LiveActivityInfo? = mapKind(notification)?.let { activity ->
        activity.copy(
            sourceNotificationId = activity.sourceNotificationId ?: notification.id,
            sourceActions = activity.sourceActions.ifEmpty { notification.actions.filterNot { it.isReply } },
            sourceActionId = activity.sourceActionId ?: LiveActivitySourceActionPolicy.primaryActionId(notification),
            sourceHasContentIntent = activity.sourceHasContentIntent || notification.hasContentIntent,
            sourcePackage = activity.sourcePackage ?: notification.packageName,
            progressSegments = activity.progressSegments.ifEmpty { notification.progressSegments },
            progressPoints = activity.progressPoints.ifEmpty { notification.progressPoints },
            trackerIconPath = activity.trackerIconPath ?: notification.progressTrackerIconPath
        )
    }

    private fun mapKind(notification: NotificationInfo): LiveActivityInfo? {
        // Android 17 Clock groups several running timers into one non-ongoing MetricStyle notification.
        val timerPaused = notification.actions.any {
            it.label.equals("Resume", ignoreCase = true) || it.label.equals("Start", ignoreCase = true)
        }
        val runningClockTimer = notification.category == "timer" && (notification.showChronometer || timerPaused)

        val packageName = notification.packageName.lowercase()
        val searchableText = listOf(
            notification.appName,
            notification.title,
            notification.text,
            notification.category
        ).joinToString(" ").lowercase()

        val stopwatchActions = notification.actions
        val stopwatchPaused = stopwatchActions.any {
            it.label.equals("Resume", ignoreCase = true) || it.label.equals("Start", ignoreCase = true)
        }
        val hasStopwatchState = stopwatchPaused || stopwatchActions.any { it.label.equals("Pause", ignoreCase = true) }
        if (notification.category == "stopwatch" && (notification.isOngoing || notification.showChronometer || hasStopwatchState)) {
            return LiveActivityInfo(
                id = notification.id,
                kind = LiveActivityKind.STOPWATCH,
                title = notification.title.ifBlank { "Stopwatch" },
                subtitle = notification.text,
                showChronometer = notification.showChronometer,
                chronometerBaseElapsedRealtime = notification.chronometerBaseElapsedRealtime,
                chronometerCountDown = false,
                isRunning = !stopwatchPaused,
                sourceActions = stopwatchActions,
                isLiveSource = true,
            )
        }

        if (!notification.isOngoing && !runningClockTimer) return mapTransfer(notification, packageName, searchableText)

        // A firing (finished, counting-up) timer is the alarm-style alert, not a running 0:00 timer.
        if (notification.category == "timer" ||
            (notification.category == "alarm" && notification.showChronometer && notification.chronometerCountDown &&
                !notification.channelId.contains("firing", ignoreCase = true))
        ) {
            return LiveActivityInfo(
                id = notification.id,
                kind = LiveActivityKind.TIMER,
                title = notification.title.ifBlank { "Timer" },
                subtitle = notification.text,
                showChronometer = notification.showChronometer,
                chronometerBaseElapsedRealtime = notification.chronometerBaseElapsedRealtime,
                chronometerCountDown = notification.chronometerCountDown,
                isRunning = !timerPaused,
                sourceActions = notification.actions,
                isExpanded = false,
                isLiveSource = true
            )
        }

        if (notification.category == "alarm") {
            return LiveActivityInfo(
                id = notification.id,
                kind = LiveActivityKind.ALARM,
                title = notification.title.ifBlank { if (notification.channelId.contains("firing", true) || notification.channelId.contains("timer", true)) "Timer" else "Alarm" },
                subtitle = notification.text,
                sourceActions = notification.actions,
                isExpanded = false,
                isLiveSource = true
            )
        }

        val isNavigation = notification.category == "navigation" ||
            (navigationPackages.any(packageName::contains) &&
                navigationWords.any(searchableText::contains))

        val isTransit = transitPackages.any(packageName::contains) &&
            transitRegex.containsMatchIn(searchableText) && !drivingRegex.containsMatchIn(searchableText)
        val isFlight = flightPackages.any(packageName::contains) &&
            flightWords.any(searchableText::contains)
        val cricketContext = listOf("cricket", "cricbuzz", "ipl", "bcci").any(searchableText::contains) ||
            packageName.contains("cricbuzz") || packageName.contains("cricket")
        val hasCricketScore = Regex("""\b\d{1,3}/\d{1,2}\b""").containsMatchIn(searchableText)
        val isCricketScore = cricketContext &&
            (hasCricketScore || sportsWords.any(searchableText::contains))
        val isSports = isCricketScore || (sportsPackages.any(packageName::contains) &&
            (sportsWords.any(searchableText::contains) || Regex("""\b\d+\s*[-–]\s*\d+\b""").containsMatchIn(searchableText)))
        val isSatellite = satellitePackages.any(packageName::contains) &&
            satelliteWords.any(searchableText::contains)
        val isLocator = findMyPackages.any(packageName::contains) &&
            findMyWords.any(searchableText::contains)
        val isHandoff = handoffPackages.any(packageName::contains) &&
            handoffWords.any(searchableText::contains)
        val isScreenMirroring = mirroringPackages.any(packageName::contains) &&
            mirroringWords.any(searchableText::contains)

        if (isSatellite) {
            return LiveActivityInfo(
                id = notification.id,
                kind = LiveActivityKind.SATELLITE,
                title = notification.title.ifBlank { "Satellite connection" },
                subtitle = notification.text.ifBlank { "Emergency connectivity" },
                isExpanded = false,
                isLiveSource = true
            )
        }

        if (isLocator) {
            return LiveActivityInfo(
                id = notification.id,
                kind = LiveActivityKind.FIND_MY,
                title = notification.title.ifBlank { "Locator" },
                subtitle = notification.text.ifBlank { "Device location update" },
                isExpanded = false,
                isLiveSource = true
            )
        }

        if (isHandoff) {
            return LiveActivityInfo(
                id = notification.id,
                kind = LiveActivityKind.MOVED_TO_PHONE,
                title = notification.title.ifBlank { "Continue on this phone" },
                subtitle = notification.text.ifBlank { "Handoff in progress" },
                isExpanded = false,
                isLiveSource = true
            )
        }

        if (isScreenMirroring) {
            return LiveActivityInfo(
                id = notification.id,
                kind = LiveActivityKind.SCREEN_MIRRORING_ALERT,
                title = notification.title.ifBlank { "Screen mirroring" },
                subtitle = notification.text.ifBlank { "Casting is active" },
                isExpanded = false,
                isLiveSource = true
            )
        }

        if (ReferenceRecordingNotificationCatalog.isScreenRecordingSource(
                notification.packageName,
                notification.channelId
            ) || (packageName in recordingPackages &&
                recordingWords.any(searchableText::contains))
        ) {
            // The recorder's follow-up "saved" notification: a short banner with its image as the thumbnail.
            if (!notification.isOngoing && "saved" in searchableText) {
                val duration = Regex("""\b(\d{1,2}):(\d{2})\b""").find(searchableText)
                    ?.destructured?.let { (m, sec) -> m.toLong() * 60 + sec.toLong() }
                return LiveActivityInfo(
                    id = notification.id,
                    kind = LiveActivityKind.SCREEN_RECORDING,
                    title = notification.title,
                    subtitle = notification.text,
                    isRunning = false,
                    isExpanded = true,
                    expandedByUser = false,
                    expiresAtMillis = System.currentTimeMillis() + RECORDING_SAVED_HOLD_MS,
                    sourceImagePath = notification.picturePath ?: notification.imagePath,
                    sourceStyle = RECORDING_SAVED_STYLE,
                    primaryMetric = duration?.toString(),
                    isLiveSource = true
                )
            }
            return LiveActivityInfo(
                id = notification.id,
                kind = LiveActivityKind.SCREEN_RECORDING,
                title = notification.title.ifBlank { "Screen Recording" },
                subtitle = notification.text.ifBlank { "Recording in progress" },
                showChronometer = notification.showChronometer || notification.timestamp > 0L,
                chronometerBaseElapsedRealtime = recordingBase(notification),
                isExpanded = false,
                isLiveSource = true
            )
        }

        if (ReferenceRecordingNotificationCatalog.isVoiceRecordingSource(
                notification.packageName,
                notification.channelId
            ) || (voiceRecorderPackages.any(packageName::contains) &&
                voiceRecordingWords.any(searchableText::contains))
        ) {
            return LiveActivityInfo(
                id = notification.id,
                kind = LiveActivityKind.VOICE_MEMO,
                title = notification.title.ifBlank { "Voice Memo" },
                subtitle = notification.text.ifBlank { "Recording in progress" },
                showChronometer = notification.showChronometer || notification.timestamp > 0L,
                chronometerBaseElapsedRealtime = recordingBase(notification),
                isExpanded = false,
                isLiveSource = true
            )
        }

        if (sharePackages.any(packageName::contains) &&
            shareWords.any(searchableText::contains)
        ) {
            return LiveActivityInfo(
                id = notification.id,
                kind = LiveActivityKind.AIR_DROP,
                title = notification.title.ifBlank { "Quick Share" },
                subtitle = notification.text.ifBlank { "Transfer in progress" },
                progress = notification.progressFraction(),
                isExpanded = false,
                isLiveSource = true
            )
        }

        if (isTransit) {
            return LiveActivityInfo(
                id = notification.id,
                kind = LiveActivityKind.TRANSIT_ROUTE_ALERT,
                title = notification.title.ifBlank { "Transit route" },
                subtitle = notification.text.ifBlank { "Transit in progress" },
                progress = notification.progressFraction(),
                isExpanded = false,
                isLiveSource = true
            )
        }

        if (isFlight) {
            val statusText = when {
                "landed" in searchableText -> "LANDED"
                "boarding" in searchableText -> "BOARDING"
                "cancelled" in searchableText || "canceled" in searchableText -> "CANCELLED"
                "delayed" in searchableText -> "DELAYED"
                "on time" in searchableText -> "ON TIME"
                else -> null // never claim a status the airline did not send
            }
            val flightNumber = Regex("""\b([A-Z]{2}|[A-Z]\d|\d[A-Z])\s*\d{2,4}\b""")
                .find(notification.title)?.value?.uppercase()
                ?: notification.title.substringBefore(" to ").removePrefix("Flight").trim().takeIf { it.isNotBlank() }
                ?: notification.title.ifBlank { "Flight" }

            return LiveActivityInfo(
                id = notification.id,
                kind = LiveActivityKind.FLIGHT,
                title = notification.title.ifBlank { "Flight in progress" },
                subtitle = notification.text.ifBlank { "Flight status" },
                progress = notification.progressFraction(),
                isExpanded = false,
                entityName = flightNumber,
                secondaryText = notification.text,
                statusBadgeText = statusText,
                isLiveSource = true
            )
        }

        if (isSports) {
            val cricketScore = if (isCricketScore) {
                Regex("""\b\d{1,3}/\d{1,2}\b""").find(searchableText)?.value
            } else null
            val scoreMatch = Regex("""\b\d+\s*[-–]\s*\d+\b""").find(notification.title)
                ?: Regex("""\b\d+\s*[-–]\s*\d+\b""").find(notification.text)
            val score = cricketScore ?: scoreMatch?.value
            val overs = if (isCricketScore) {
                Regex("""\b\d{1,3}/\d{1,2}\s*\((\d+(?:\.\d+)?)\)""")
                    .find(searchableText)?.groupValues?.getOrNull(1)
                    ?: Regex("""\b(\d+(?:\.\d+)?)\s*overs?\b""")
                        .find(searchableText)?.groupValues?.getOrNull(1)
            } else null
            return LiveActivityInfo(
                id = notification.id,
                kind = LiveActivityKind.SPORTS,
                title = notification.title.ifBlank { "Live match" },
                subtitle = notification.text.ifBlank { "Score update" },
                progress = notification.progressFraction(),
                isExpanded = false,
                entityName = notification.title,
                secondaryText = notification.text,
                statusBadgeText = "LIVE",
                primaryMetric = score,
                secondaryMetric = overs,
                sourceStyle = when {
                    isCricketScore -> "cricket"
                    listOf("basketball", "nba", "wnba").any(searchableText::contains) -> "basketball"
                    else -> "football"
                },
                isLiveSource = true
            )
        }

        if (isNavigation) {
            val maneuver = extractNavigationManeuver(searchableText)
            // Google Maps (ProgressStyle) sends the instruction as title and "Arrive 2:56 PM" as subText, no distance.
            val distance = extractDistance(notification.title) ?: extractDistance(notification.text)
                ?: notification.sourceShortCriticalText?.let(::extractDistance)
            val instruction = notification.title.ifBlank { notification.text }.ifBlank { notification.appName }
            val arrival = notification.subText?.ifBlank { null } ?: notification.text.ifBlank { null }?.takeUnless { it == instruction }

            return LiveActivityInfo(
                id = notification.id,
                kind = LiveActivityKind.NAVIGATION,
                title = instruction,
                subtitle = arrival ?: "Navigation in progress",
                progress = notification.progressFraction(),
                isExpanded = false,
                entityName = instruction,
                secondaryText = notification.expandedText,
                statusBadgeText = distance?.let { "IN ${it.uppercase()}" },
                primaryMetric = distance,
                secondaryMetric = arrival,
                maneuverType = maneuver,
                isLiveSource = true
            )
        }

        // W3-WORKOUT (D-95 signal-first): a running workout needs a live signal (count-up chronometer, progress or
        // short critical text); CATEGORY_WORKOUT or a fitness package is only the hint. Reuses the stopwatch /
        // Live Update layouts, no new family.
        val hasLiveSignal = notification.showChronometer || notification.progressMax > 0 ||
            !notification.sourceShortCriticalText.isNullOrBlank()
        if (hasLiveSignal && (notification.category == CATEGORY_WORKOUT || packageName in workoutPackages)) {
            if (!notification.showChronometer || notification.chronometerCountDown) {
                return mapLiveUpdate(notification).copy(sourceStyle = WORKOUT_STYLE)
            }
            val title = notification.title.ifBlank { notification.appName }
            return LiveActivityInfo(
                id = notification.id,
                kind = LiveActivityKind.STOPWATCH,
                title = title,
                subtitle = notification.text,
                showChronometer = true,
                chronometerBaseElapsedRealtime = notification.chronometerBaseElapsedRealtime,
                chronometerCountDown = false,
                isRunning = !stopwatchPaused,
                entityName = notification.appName,
                primaryMetric = notification.sourceShortCriticalText?.trim()?.ifBlank { null },
                sourceStyle = WORKOUT_STYLE,
                isLiveSource = true,
            )
        }

        // W3-TRANSPORT: Android's CATEGORY_TRANSPORT ("transport") means media playback controls, not vehicles,
        // so trips are recognised by the ride package hint plus a trip signal below (RIDE layout).
        // D-109: package lists are a secondary signal (D-95 signal-first); the ongoing post must also read like a trip.
        val isRide = packageName in ridePackages && (rideWords.any(searchableText::contains) ||
            notification.progressMax > 0 || notification.showChronometer || !notification.sourceShortCriticalText.isNullOrBlank())
        if (isRide) {
            val title = notification.title.ifBlank { notification.appName }
            return LiveActivityInfo(
                id = notification.id,
                kind = LiveActivityKind.RIDE,
                title = title,
                subtitle = notification.text.ifBlank { notification.expandedText },
                progress = notification.progressFraction(),
                entityName = title,
                secondaryText = notification.expandedText.takeUnless { it.isBlank() || it == notification.text },
                primaryMetric = notification.sourceShortCriticalText?.trim()?.ifBlank { null } ?: extractDeliveryEta(searchableText),
                secondaryMetric = notification.subText,
                actionPhoneNumber = notification.actions.firstOrNull { it.label.contains("call", ignoreCase = true) }?.id,
                sourceImagePath = notification.picturePath ?: notification.imagePath,
                isLiveSource = true
            )
        }

        val isDelivery = (deliveryPackages.any(packageName::contains) || packageName in deliveryAppPackages) &&
            deliveryWords.any(searchableText::contains)
        val isBlinkitDelivery = packageName == "com.grofers.customerapp" &&
            notification.channelId.equals("live_order_updates", ignoreCase = true)
        if (isDelivery || isBlinkitDelivery) {
            val status = extractDeliveryStatus(searchableText)
            val eta = extractDeliveryEta(searchableText)
            val phoneAction = if (isBlinkitDelivery) null else {
                notification.actions.firstOrNull { it.label.contains("call", ignoreCase = true) }?.id
            }
            val progress = if (isBlinkitDelivery) {
                if (notification.progressMax > 0) {
                    (notification.progress.toFloat() / notification.progressMax).coerceIn(0f, 1f)
                } else 1f
            } else if (status == "DELIVERED") 1.0f else notification.progressFraction()
            val restaurantName = if (isBlinkitDelivery) notification.title.ifBlank { notification.appName }
                else notification.title.substringBefore(" order", "").trim()
                    .takeUnless { it.isBlank() || it.substringAfterLast(' ').lowercase() in setOf("your", "the", "my", "an", "new", "this") }
                    ?: notification.title.ifBlank { notification.appName }

            return LiveActivityInfo(
                id = notification.id,
                kind = LiveActivityKind.DELIVERY,
                title = restaurantName,
                subtitle = notification.text.ifBlank { notification.expandedText },
                progress = progress,
                isExpanded = false,
                entityName = restaurantName,
                secondaryText = if (isBlinkitDelivery) notification.subText ?: notification.expandedText else notification.text,
                statusBadgeText = if (isBlinkitDelivery) null else status,
                primaryMetric = if (isBlinkitDelivery) notification.sourceShortCriticalText?.takeIf { it.isNotBlank() }
                    ?: if (notification.progressMax > 0 && progress != null && progress > 0.9f) "<1 min" else "Arrived"
                    else eta,
                secondaryMetric = if (isBlinkitDelivery) null else notification.subText ?: "Delivery Partner",
                actionPhoneNumber = phoneAction,
                // Delivered ends the activity (#15): done state for 2 s, then the pager.
                isRunning = isBlinkitDelivery || status != "DELIVERED" || futureDelivery.containsMatchIn(searchableText),
                sourceImagePath = notification.picturePath ?: notification.imagePath,
                sourceStyle = if (isBlinkitDelivery) "blinkit" else null,
                isLiveSource = true
            )
        }

        return mapTransfer(notification, packageName, searchableText)
            ?: notification.takeIf { it.isPromotedOngoing }?.let(::mapLiveUpdate)
    }

    // D-86 #4: a promoted ongoing source no family claims; the compact is never empty (app icon + title fallback).
    private fun mapLiveUpdate(notification: NotificationInfo): LiveActivityInfo {
        val nowElapsed = android.os.SystemClock.elapsedRealtime()
        val countdownBase = if (notification.showChronometer) {
            notification.chronometerBaseElapsedRealtime.takeIf {
                notification.chronometerCountDown && it - nowElapsed >= LiveUpdatePolicy.MIN_COUNTDOWN_MS
            }
        } else if (notification.showWhen) {
            LiveUpdatePolicy.countdownBase(notification.whenMillis, System.currentTimeMillis(), nowElapsed)
        } else null
        val countUp = notification.showChronometer && !notification.chronometerCountDown &&
            notification.chronometerBaseElapsedRealtime > 0L
        val title = notification.title.ifBlank { notification.text }.ifBlank { notification.appName }
        return LiveActivityInfo(
            id = notification.id,
            kind = LiveActivityKind.LIVE_UPDATE,
            title = title,
            subtitle = notification.text.takeUnless { it.isBlank() || it == title }
                ?: notification.subText?.ifBlank { null } ?: "Updating…",
            progress = notification.progressFraction().takeUnless { notification.isProgressIndeterminate },
            showChronometer = countdownBase != null || countUp,
            chronometerBaseElapsedRealtime = countdownBase ?: notification.chronometerBaseElapsedRealtime,
            chronometerCountDown = countdownBase != null,
            entityName = notification.appName,
            secondaryText = notification.subText,
            primaryMetric = notification.sourceShortCriticalText?.trim()?.ifBlank { null },
            sourceImagePath = notification.picturePath ?: notification.imagePath,
            isLiveSource = true
        )
    }

    private fun mapTransfer(notification: NotificationInfo, packageName: String, searchableText: String): LiveActivityInfo? {
        val actions = notification.actions.filterNot { it.isReply }
        val resume = actions.any { it.label.equals("Resume", ignoreCase = true) }
        val pause = actions.any { it.label.equals("Pause", ignoreCase = true) }
        val cancel = actions.any { it.label.equals("Cancel", ignoreCase = true) }
        // Firebase App Distribution and others post the running progress bar without FLAG_ONGOING (Pixel 6 Pro log, D-77).
        val progressActive = notification.isProgressIndeterminate ||
            (notification.progressMax > 0 && notification.progress < notification.progressMax)
        val isDownload = (downloadPackages.any(packageName::contains) ||
            downloadWords.any(searchableText::contains) ||
            notification.channelId.contains("download", ignoreCase = true)) &&
            ((notification.isOngoing && (notification.progressMax > 0 || notification.isProgressIndeterminate || (pause && cancel))) ||
                progressActive || (resume && cancel))

        if (isDownload) {
            val progress = notification.progressFraction().takeUnless { notification.isProgressIndeterminate }
            val transferStyle = transferStyles.firstOrNull { (_, words) -> words.any(searchableText::contains) }?.first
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
                isRunning = !resume,
                sourceActions = actions,
                secondaryText = percentText,
                statusBadgeText = if (notification.isProgressIndeterminate) "DOWNLOADING" else percentText,
                sourceStyle = transferStyle,
                isLiveSource = true
            )
        }

        return null
    }

    private fun NotificationInfo.progressFraction(): Float? =
        progressMax.takeIf { it > 0 }
            ?.let { (progress.toFloat() / it.toFloat()).coerceIn(0f, 1f) }

    private val downloadPackages = setOf(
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
        "installing",
        "backing up",
        "backup"
    )

    /** Picks the transfer renderer; checked in order so "backup upload" reads as a backup. */
    private val transferStyles = listOf(
        TRANSFER_BACKUP to listOf("backing up", "backup"),
        TRANSFER_UPLOAD to listOf("uploading", "upload"),
        TRANSFER_INSTALL to listOf("installing")
    )

    const val TRANSFER_UPLOAD = "upload"
    const val TRANSFER_BACKUP = "backup"
    const val TRANSFER_INSTALL = "install"
    const val RECORDING_SAVED_STYLE = "saved"
    private const val RECORDING_SAVED_HOLD_MS = 3000L

    private val navigationPackages = setOf(
        "com.google.android.apps.maps",
        "com.waze",
        "com.here.app.maps",
        "ru.yandex.yandexmaps"
    )

    private val navigationWords = setOf(
        "turn-by-turn",
        "navigation",
        "directions",
        "continue straight",
        "route"
    )

    private val transitPackages = setOf(
        "com.google.android.apps.maps",
        "com.citymapper.app.release",
        "com.thetransitapp.droid",
        "de.hafas.android.db"
    )

    private val transitWords = setOf(
        "transit",
        "bus",
        "train",
        "metro",
        "subway",
        "tram",
        "platform",
        "departure",
        "arrives"
    )

    // Whole words: "Columbus Ave" and "Business Loop" are streets, not buses.
    private val transitRegex = Regex(transitWords.joinToString("|", """\b(?:""", """)s?\b"""))

    // A manoeuvre is road guidance even when the street is called "Metro Rd" or "Bus Stand Rd".
    private val drivingRegex = Regex(
        """\b(?:turn (?:left|right)|(?:keep|bear) (?:left|right)|merge|roundabout|u-turn|onto|(?:take (?:the )?)?exit|head (?:north|south|east|west)\w*|continue (?:on|straight))\b"""
    )

    private val flightPackages = setOf(
        "com.google.android.googlequicksearchbox",
        "com.flightaware.android.flightaware",
        "com.flightradar24free",
        "com.flightyapp.flighty",
        "delta",
        "united",
        "american",
        "airline",
        "flight"
    )

    private val flightWords = setOf(
        "flight",
        "boarding",
        "boarding pass",
        "gate",
        "takeoff",
        "take off",
        "landing",
        "departing",
        "arriving"
    )

    private val sportsPackages = setOf(
        "com.espn.score_center",
        "com.google.android.googlequicksearchbox",
        "com.onefootball",
        "com.fotmob.android",
        "fotmob",
        "sofascore",
        "espn",
        "onefootball"
    )

    private val sportsWords = setOf(
        "live score",
        "match is live",
        "halftime",
        "quarter",
        "inning",
        "final score",
        " vs ",
        "score update"
    )

    private val recordingWords = setOf(
        "screen recording",
        "screen recorder",
        "recording screen"
    )

    private val recordingPackages = setOf(
        "android",
        "com.android.systemui",
        "com.google.android.apps.recorder",
        "com.samsung.android.app.smartcapture",
        "com.miui.screenrecorder"
    )

    private val voiceRecorderPackages = setOf(
        "com.google.android.apps.recorder",
        "com.sec.android.app.voicenote",
        "com.miui.voicerecorder",
        "com.android.soundrecorder"
    )

    private val voiceRecordingWords = setOf(
        "recording",
        "recording audio",
        "voice memo",
        "voice recorder"
    )

    private val sharePackages = setOf(
        "com.google.android.gms",
        "com.samsung.android.app.sharelive"
    )

    private val shareWords = setOf(
        "nearby share",
        "quick share"
    )

    private val satellitePackages = setOf(
        "com.android.phone",
        "com.android.systemui",
        "com.google.android.dialer",
        "com.samsung.android.dialer"
    )

    private val satelliteWords = setOf(
        "satellite",
        "emergency satellite",
        "satellite connection",
        "via satellite"
    )

    private val findMyPackages = setOf(
        "com.google.android.apps.adm",
        "com.google.android.gms",
        "com.samsung.android.fmm"
    )

    private val findMyWords = setOf(
        "find my device",
        "device located",
        "device location",
        "nearby tracker",
        "item found"
    )

    private val handoffPackages = setOf(
        "com.microsoft.appmanager",
        "com.microsoft.windowsintune.companyportal",
        "com.samsung.android.mdx.quickboard",
        "com.samsung.android.bixby.agent"
    )

    private val handoffWords = setOf(
        "continue on phone",
        "continue on iphone",
        "moved to iphone",
        "pick up on your phone",
        "handoff"
    )

    private val mirroringPackages = setOf(
        "com.android.systemui",
        "com.google.android.gms",
        "com.google.android.apps.chromecast.app",
        "com.samsung.android.smartmirroring",
        "com.samsung.android.smartview"
    )

    private val mirroringWords = setOf(
        "screen mirroring",
        "screen cast",
        "screencast",
        "casting screen",
        "cast screen",
        "stop casting",
        "screen sharing"
    )

    // "ubercab" was dropped: com.ubercab is the ride app; Uber Eats is com.ubercab.eats below.
    private val deliveryPackages = setOf(
        "swiggy",
        "zomato",
        "ubereats",
        "doordash",
        "wolt"
    )

    // Motu 1.3.9 allowlists (lower-cased; matched exactly).
    private val ridePackages = setOf(
        "com.ubercab", "com.taxis99", "ee.mtakso.client", "me.lyft.android", "com.grabtaxi.passenger", "com.cabify.rider",
        "com.olacabs.customer", "sinet.startup.indriver", "ru.yandex.taxi", "com.careem.acma", "com.didiglobal.passenger",
        "com.gojek.app", "com.freenow.android", "taxi.android.client", "com.indriver.app",
        // W3-RAPIDO: Play Store id of Rapido (bike taxi / auto / cab). Not in Motu's list; widely known public id.
        "com.rapido.passenger"
    )

    const val WORKOUT_STYLE = "workout"
    private const val CATEGORY_WORKOUT = "workout" // Notification.CATEGORY_WORKOUT, API 31

    // W3-WORKOUT package hints (Play Store ids): Strava, Google Fit, Samsung Health. Hint only, never sufficient alone.
    private val workoutPackages = setOf("com.strava", "com.google.android.apps.fitness", "com.sec.android.app.shealth")

    private val deliveryAppPackages = setOf(
        "br.com.brainweb.ifood", "com.ubercab.eats", "com.dd.doordash", "com.grubhub.android", "com.deliveroo.orderapp",
        "com.global.foodpanda.android", "com.glovo", "com.grability.rappi", "com.instacart.client", "com.justeat.app.uk",
        "com.takeaway.android", "com.application.zomato", "in.swiggy.android", "com.wolt.android", "com.postmates.android",
        "com.amazon.mshop.android.shopping", "com.mercadolibre", "com.shopee.br", "com.aliexpress.buyer", "com.einnovation.temu",
        "com.zzkko",
        // W3-ZEPTO: Play Store id of Zepto (quick commerce). Not in Motu's list; widely known public id.
        "com.zeptoconsumerapp"
    )

    private val rideWords = setOf(
        "driver", "pickup", "pick-up", "pick up", "arriving", "arrived", "trip", "ride", "on the way", "min away",
        "en route", "captain", "your cab", "heading to"
    )

    private val deliveryWords = setOf(
        "delivery in progress",
        "out for delivery",
        "arriving soon",
        "order is on the way",
        "delivered",
        "arriving",
        "order",
        "meal"
    )

    private fun extractNavigationManeuver(text: String): String {
        val lower = text.lowercase()
        return when {
            "turn right" in lower || "sharp right" in lower || "bear right" in lower || "keep right" in lower || "exit right" in lower -> "right"
            "turn left" in lower || "sharp left" in lower || "bear left" in lower || "keep left" in lower || "exit left" in lower -> "left"
            "roundabout" in lower || "rotary" in lower -> "roundabout"
            "u-turn" in lower || "uturn" in lower -> "uturn"
            "merge" in lower -> "merge"
            else -> "straight"
        }
    }

    private val elapsedText = Regex("""(?<![\d:])(?:(\d{1,2}):)?(\d{1,2}):(\d{2})(?![\d:]|\s*[AaPp][Mm])""")

    // Every re-post has a new postTime, so the elapsed time written in the copy wins over it.
    private fun recordingBase(n: NotificationInfo): Long {
        if (n.chronometerBaseElapsedRealtime > 0L) return n.chronometerBaseElapsedRealtime
        val now = android.os.SystemClock.elapsedRealtime()
        elapsedText.find("${n.title} ${n.text}")?.destructured?.let { (h, m, s) ->
            return (now - ((h.toLongOrNull() ?: 0L) * 3600L + m.toLong() * 60L + s.toLong()) * 1000L).coerceAtLeast(1L)
        }
        return if (n.timestamp > 0L) now - (System.currentTimeMillis() - n.timestamp).coerceAtLeast(0L) else 0L
    }

    private fun extractDistance(text: String): String? {
        val match = Regex("""(?<![\d.,])\d+(?:[.,]\d+)*\s*(m|km|ft|mi|miles|meters|feet)\b""", RegexOption.IGNORE_CASE).find(text)
        return match?.value
    }

    private fun extractDeliveryEta(text: String): String? {
        val match = Regex("""\b(arriving in \d+\s*(?:mins|min|m|minutes)?|\d+\s*(?:mins|min|m|minutes))\b""", RegexOption.IGNORE_CASE).find(text)
        return match?.value
    }

    private val futureDelivery = Regex("""(will|to) be delivered|delivered (in|by)""")

    private fun extractDeliveryStatus(text: String): String? {
        val lower = text.lowercase()
        return when {
            "cancelled" in lower || "canceled" in lower -> "CANCELLED"
            "delivered" in lower && !futureDelivery.containsMatchIn(lower) -> "DELIVERED"
            "out for delivery" in lower -> "OUT FOR DELIVERY"
            "almost there" in lower || "arriving soon" in lower || "arriving" in lower -> "ARRIVING"
            "picked up" in lower -> "PICKED UP"
            "preparing" in lower || "kitchen" in lower -> "PREPARING"
            "on the way" in lower || "on its way" in lower || "en route" in lower -> "ON THE WAY"
            else -> null // never claim a status the shop did not send
        }
    }
}

