package com.blur.notch.notificationbar.data.model

/** D-99: gesture actions added after the Motu audit; stored as plain keys in the gesture preferences. */
object GestureActionCatalog {
    const val HOME = "HOME"
    const val POWER_MENU = "POWER_MENU"
    const val ASSISTANT = "ASSISTANT"
    const val PLAY_PAUSE = "PLAY_PAUSE"
    const val NEXT_TRACK = "NEXT_TRACK"
    const val PREVIOUS_TRACK = "PREVIOUS_TRACK"
    const val OPEN_APP = "OPEN_APP"
    /** P1-6: 5-minute timer in the clock app (its notification becomes the timer island). */
    const val QUICK_TIMER = "QUICK_TIMER"
    const val QUICK_TIMER_SECONDS = 300
    /** P2-4: pause media after [SLEEP_TIMER_MINUTES]; a second use cancels. */
    const val SLEEP_TIMER = "SLEEP_TIMER"
    const val SLEEP_TIMER_MINUTES = 30
    /** P1-7: hide the island until the screen next turns off. */
    const val HIDE_FOR_NOW = "HIDE_FOR_NOW"
    /** P1-7: mute / unmute media volume. */
    const val MUTE = "MUTE"
    /** P2-5: broadcast [TASKER_INTENT] (extra [TASKER_EXTRA_GESTURE]) for a Tasker / MacroDroid "Intent received" profile. */
    const val TASKER = "TASKER"
    const val TASKER_INTENT = "com.blur.notch.notificationbar.GESTURE"
    const val TASKER_EXTRA_GESTURE = "gesture"
    private const val OPEN_APP_PREFIX = "$OPEN_APP:"
    private val packagePattern = Regex("""^[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z][A-Za-z0-9_]*)+$""")

    fun openApp(packageName: String): String = OPEN_APP_PREFIX + packageName

    fun openAppPackage(action: String): String? =
        action.takeIf { it.startsWith(OPEN_APP_PREFIX) }?.removePrefix(OPEN_APP_PREFIX)?.takeIf(packagePattern::matches)
}
