package com.blur.notch.notificationbar.data.notification

enum class ClockNotificationKind(val category: String, val fallbackTitle: String) {
    STOPWATCH("stopwatch", "Stopwatch"),
    TIMER("timer", "Timer"),
    ALARM("alarm", "Alarm")
}

private val referenceClockNotificationPackages = setOf(
    "com.qsstudio.clock.timer.theme",
    "hdesign.theclock",
    "com.nhstudio.alarmioss",
    "com.simplemobiletools.clock",
    "com.coloros.alarmclock",
    "com.sec.android.app.clockpackage",
    "com.sentryapplications.alarmclock",
    "ar.com.basejuegos.simplealarm",
    "com.flyr.alarmclock",
    "com.google.android.deskclock",
    "com.clock.alarm.timer",
    "com.babydola.launcherios",
    "com.urbandroid.sleep",
    "com.apalon.myclockfree",
    "com.alarm.clock.timer.alarmclock",
    "com.transsion.deskclock"
)

/**
 * Identifies Android Clock custom-notification families without binding the
 * domain model to a package name or to another application's implementation.
 */
fun classifyClockNotification(
    packageName: String,
    channelId: String?,
    hasCustomContent: Boolean,
    notificationCategory: String? = null,
    title: String? = null
): ClockNotificationKind? {
    val categoryLower = notificationCategory.orEmpty().lowercase()
    if (categoryLower == "stopwatch") return ClockNotificationKind.STOPWATCH
    if (categoryLower == "alarm" && (channelId?.contains("timer", ignoreCase = true) == true || title?.contains("timer", ignoreCase = true) == true)) {
        return ClockNotificationKind.TIMER
    }
    if (categoryLower == "alarm") return ClockNotificationKind.ALARM


    // The reference keeps an explicit package/channel catalog for clocks. A
    // generic app with an "alarm" channel must not become a clock live activity.
    if (packageName.lowercase() !in referenceClockNotificationPackages) return null

    val source = "${channelId.orEmpty().lowercase()} ${categoryLower} ${title.orEmpty().lowercase()}"
    if ("stopwatch" in source) return ClockNotificationKind.STOPWATCH
    if (!hasCustomContent && notificationCategory.isNullOrBlank()) return null
    return when {
        "timer" in source -> ClockNotificationKind.TIMER
        "alarm" in source -> ClockNotificationKind.ALARM
        else -> null
    }
}
