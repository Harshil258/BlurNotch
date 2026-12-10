package com.blur.notch.notificationbar.data.premium

import android.content.Context
import android.content.SharedPreferences
import com.blur.notch.notificationbar.data.analytics.AdSkipReason
import com.blur.notch.notificationbar.data.release.ReleaseRuntimeConfig
import java.util.TimeZone
import java.util.concurrent.atomic.AtomicReference

/** Every full-screen threshold, overridable from Remote Config (see docs/ADS_MONETIZATION.md). */
data class FullscreenAdLimits(
    val cooldownMillis: Long = 60_000L,
    val interstitialEvery: Int = 4,
    val interstitialMinIntervalMillis: Long = 90_000L,
    val interstitialDailyCap: Int = 6,
    val interstitialGraceSessions: Int = 1,
    val appOpenMinBackgroundMillis: Long = 30_000L,
    val appOpenMinIntervalMillis: Long = 4L * 60L * 60L * 1000L,
    val appOpenGraceSessions: Int = 2,
    val rewardedDailyCap: Int = 3,
    val adsStartFromScreen: Int = 0
) {
    companion object {
        fun from(config: ReleaseRuntimeConfig) = FullscreenAdLimits(
            cooldownMillis = config.fullscreenCooldownSeconds * 1000L,
            interstitialEvery = config.screenCounterForInterstitial,
            interstitialMinIntervalMillis = config.interstitialMinIntervalSeconds * 1000L,
            interstitialDailyCap = config.interstitialDailyCap,
            interstitialGraceSessions = config.interstitialGraceSessions,
            appOpenMinBackgroundMillis = config.appOpenMinBackgroundSeconds * 1000L,
            appOpenMinIntervalMillis = config.appOpenMinIntervalMinutes * 60_000L,
            appOpenGraceSessions = config.appOpenGraceSessions,
            rewardedDailyCap = config.rewardedDailyCap,
            adsStartFromScreen = config.adsStartFromScreen
        )
    }
}

data class FullscreenAdHistory(
    val sessions: Int = 0,
    val tabSwitches: Int = 0,
    val lastFullscreenAt: Long = 0L,
    val lastInterstitialAt: Long = 0L,
    val lastAppOpenAt: Long = 0L,
    val day: Long = 0L,
    val interstitialsToday: Int = 0,
    val rewardedToday: Int = 0
) {
    fun interstitialsOn(today: Long) = if (day == today) interstitialsToday else 0
    fun rewardedOn(today: Long) = if (day == today) rewardedToday else 0
}

/** Pure caps; [FullscreenAdCoordinator] feeds it the persisted history. A null reason means "show". */
object FullscreenAdPolicy {
    fun isTabInterstitialDue(history: FullscreenAdHistory, limits: FullscreenAdLimits): Boolean =
        limits.interstitialEvery > 0 && history.tabSwitches >= maxOf(
            limits.interstitialEvery,
            if (history.lastInterstitialAt == 0L) limits.adsStartFromScreen else 0
        )

    fun interstitialSkipReason(
        history: FullscreenAdHistory,
        limits: FullscreenAdLimits,
        nowMillis: Long,
        today: Long
    ): AdSkipReason? = when {
        history.sessions <= limits.interstitialGraceSessions -> AdSkipReason.FIRST_SESSION
        history.interstitialsOn(today) >= limits.interstitialDailyCap -> AdSkipReason.CAP_DAILY
        nowMillis - history.lastFullscreenAt < limits.cooldownMillis ||
            nowMillis - history.lastInterstitialAt < limits.interstitialMinIntervalMillis -> AdSkipReason.COOLDOWN
        else -> null
    }

    fun appOpenSkipReason(history: FullscreenAdHistory, limits: FullscreenAdLimits, nowMillis: Long): AdSkipReason? = when {
        history.sessions <= limits.appOpenGraceSessions -> AdSkipReason.FIRST_SESSION
        nowMillis - history.lastAppOpenAt < limits.appOpenMinIntervalMillis ||
            nowMillis - history.lastFullscreenAt < limits.cooldownMillis -> AdSkipReason.COOLDOWN
        else -> null
    }

    // Rewarded is user-initiated, so it skips the shared cooldown but still starts one.
    fun rewardedSkipReason(history: FullscreenAdHistory, limits: FullscreenAdLimits, today: Long): AdSkipReason? =
        if (history.rewardedOn(today) >= limits.rewardedDailyCap) AdSkipReason.CAP_DAILY else null

    fun recordShown(history: FullscreenAdHistory, format: AdFormat, nowMillis: Long, today: Long): FullscreenAdHistory {
        val sameDay = history.day == today
        val base = history.copy(
            lastFullscreenAt = nowMillis,
            day = today,
            interstitialsToday = if (sameDay) history.interstitialsToday else 0,
            rewardedToday = if (sameDay) history.rewardedToday else 0
        )
        return when (format) {
            AdFormat.INTERSTITIAL -> base.copy(
                lastInterstitialAt = nowMillis,
                interstitialsToday = base.interstitialsToday + 1,
                tabSwitches = 0
            )
            AdFormat.APP_OPEN -> base.copy(lastAppOpenAt = nowMillis)
            AdFormat.REWARDED, AdFormat.REWARDED_INTERSTITIAL -> base.copy(rewardedToday = base.rewardedToday + 1)
            AdFormat.BANNER, AdFormat.NATIVE -> history
        }
    }

    fun localDay(nowMillis: Long): Long =
        (nowMillis + TimeZone.getDefault().getOffset(nowMillis)) / 86_400_000L
}

/** Single owner of full-screen decisions: one ad at a time, shared cooldown, caps, session grace, demo/blocked suppression. */
object FullscreenAdCoordinator {
    private val showing = AtomicReference<Any?>(null)
    @Volatile
    private var store: SharedPreferences? = null
    @Volatile
    var limits = FullscreenAdLimits()
        private set
    @Volatile
    var demoRunning = false
    @Volatile
    private var backgroundedAt = 0L
    @Volatile
    private var suppressNextAppOpen = false
    @Volatile
    private var interruptedThisSession = false

    fun tryAcquire(owner: Any): Boolean = showing.compareAndSet(null, owner)

    fun release(owner: Any) {
        showing.compareAndSet(owner, null)
    }

    fun isShowing(): Boolean = showing.get() != null

    fun init(context: Context) {
        if (store == null) store = context.applicationContext.getSharedPreferences("ad_frequency", Context.MODE_PRIVATE)
    }

    fun updateLimits(config: ReleaseRuntimeConfig) {
        limits = FullscreenAdLimits.from(config)
    }

    @Synchronized
    // Per-session switch count: a returning user never gets an interstitial on the first tap.
    fun onSessionStart() {
        interruptedThisSession = false
        edit { it.copy(sessions = it.sessions + 1, tabSwitches = 0) }
    }

    @Synchronized
    fun sessionCount(): Int = history().sessions

    // One interruption per session across the purchase sheet, rating prompt, tab interstitial and exit dialog.
    fun canInterrupt(): Boolean = !interruptedThisSession

    fun markInterrupted() {
        interruptedThisSession = true
    }

    @Synchronized
    fun onTabSwitch() = edit { it.copy(tabSwitches = it.tabSwitches + 1) }

    fun onBackground(nowMillis: Long = System.currentTimeMillis()) {
        backgroundedAt = nowMillis
    }

    /** How long the app was in the background. */
    fun onForeground(nowMillis: Long = System.currentTimeMillis()): Long =
        if (backgroundedAt == 0L) 0L else nowMillis - backgroundedAt

    /** Our own outside trips (the Play purchase sheet) must not come back to an app-open ad. */
    fun suppressNextAppOpen() {
        suppressNextAppOpen = true
    }

    @Synchronized
    fun resetTabSwitches() = edit { it.copy(tabSwitches = 0) }

    @Synchronized
    fun isTabInterstitialDue(): Boolean = FullscreenAdPolicy.isTabInterstitialDue(history(), limits)

    @Synchronized
    fun interstitialSkipReason(nowMillis: Long = System.currentTimeMillis()): AdSkipReason? = when {
        demoRunning -> AdSkipReason.DEMO_RUNNING
        store == null || isShowing() -> AdSkipReason.NOT_READY
        else -> FullscreenAdPolicy.interstitialSkipReason(history(), limits, nowMillis, FullscreenAdPolicy.localDay(nowMillis))
    }

    /** A warm resume after a real trip away (not our own Play purchase sheet) is an app-open opportunity. */
    @Synchronized
    fun isAppOpenOpportunity(backgroundMillis: Long): Boolean {
        val suppressed = suppressNextAppOpen
        suppressNextAppOpen = false
        return !suppressed && backgroundMillis >= limits.appOpenMinBackgroundMillis
    }

    @Synchronized
    fun appOpenSkipReason(nowMillis: Long = System.currentTimeMillis()): AdSkipReason? = when {
        store == null || isShowing() -> AdSkipReason.NOT_READY
        else -> FullscreenAdPolicy.appOpenSkipReason(history(), limits, nowMillis)
    }

    @Synchronized
    fun rewardedSkipReason(nowMillis: Long = System.currentTimeMillis()): AdSkipReason? =
        if (store == null) AdSkipReason.NOT_READY
        else FullscreenAdPolicy.rewardedSkipReason(history(), limits, FullscreenAdPolicy.localDay(nowMillis))

    @Synchronized
    fun recordShown(format: AdFormat, nowMillis: Long = System.currentTimeMillis()) =
        edit { FullscreenAdPolicy.recordShown(it, format, nowMillis, FullscreenAdPolicy.localDay(nowMillis)) }

    private fun history(): FullscreenAdHistory {
        val prefs = store ?: return FullscreenAdHistory()
        return FullscreenAdHistory(
            sessions = prefs.getInt("sessions", 0),
            tabSwitches = prefs.getInt("tab_switches", 0),
            lastFullscreenAt = prefs.getLong("last_fullscreen_at", 0L),
            lastInterstitialAt = prefs.getLong("last_shown_millis", 0L),
            lastAppOpenAt = prefs.getLong("last_app_open_at", 0L),
            day = prefs.getLong("day", 0L),
            interstitialsToday = prefs.getInt("interstitials_today", 0),
            rewardedToday = prefs.getInt("rewarded_today", 0)
        )
    }

    private fun edit(change: (FullscreenAdHistory) -> FullscreenAdHistory) {
        val prefs = store ?: return
        val next = change(history())
        prefs.edit()
            .putInt("sessions", next.sessions)
            .putInt("tab_switches", next.tabSwitches)
            .putLong("last_fullscreen_at", next.lastFullscreenAt)
            .putLong("last_shown_millis", next.lastInterstitialAt)
            .putLong("last_app_open_at", next.lastAppOpenAt)
            .putLong("day", next.day)
            .putInt("interstitials_today", next.interstitialsToday)
            .putInt("rewarded_today", next.rewardedToday)
            .apply()
    }
}
