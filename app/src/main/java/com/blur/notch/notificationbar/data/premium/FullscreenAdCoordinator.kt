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
    val adsStartFromScreen: Int = 0,
    val adsGraceSessions: Int = 3,
    val paywallCooldownMillis: Long = 300_000L,
    // M-21 (D-142): calendar grace on top of the session grace; no ad within this long of first install.
    val adsGraceMillis: Long = 48L * 60L * 60L * 1000L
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
            adsStartFromScreen = config.adsStartFromScreen,
            adsGraceSessions = config.adsGraceSessions,
            paywallCooldownMillis = config.adsAfterPaywallCooldownSeconds * 1000L,
            adsGraceMillis = config.adsGraceHours.coerceAtLeast(0) * 3_600_000L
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
    val rewardedToday: Int = 0,
    val tasksSinceInterstitial: Int = 0,
    val lastPaywallAt: Long = 0L,
    // Not persisted: PackageManager's firstInstallTime, 0 when unknown (then only the session grace applies).
    val installedAt: Long = 0L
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

    /** D-101: no ad of any format in the first [FullscreenAdLimits.adsGraceSessions] sessions. */
    fun adsAllowedInSession(sessions: Int, limits: FullscreenAdLimits): Boolean = sessions > limits.adsGraceSessions

    /** M-21 (D-142): both graces must have passed: N sessions AND [FullscreenAdLimits.adsGraceMillis] since install. */
    fun adsAllowed(sessions: Int, installedAt: Long, nowMillis: Long, limits: FullscreenAdLimits): Boolean =
        adsAllowedInSession(sessions, limits) && !inInstallGrace(installedAt, nowMillis, limits)

    fun inInstallGrace(installedAt: Long, nowMillis: Long, limits: FullscreenAdLimits): Boolean =
        installedAt > 0L && nowMillis >= installedAt && nowMillis - installedAt < limits.adsGraceMillis

    /** D-101: the task-complete interstitial needs N completed tasks since the last one (AdMob: ≤1 per 2 actions). */
    fun isTaskInterstitialDue(history: FullscreenAdHistory, limits: FullscreenAdLimits): Boolean =
        limits.interstitialEvery > 0 && history.tasksSinceInterstitial >= limits.interstitialEvery

    fun interstitialSkipReason(
        history: FullscreenAdHistory,
        limits: FullscreenAdLimits,
        nowMillis: Long,
        today: Long
    ): AdSkipReason? = when {
        history.sessions <= maxOf(limits.interstitialGraceSessions, limits.adsGraceSessions) ||
            inInstallGrace(history.installedAt, nowMillis, limits) -> AdSkipReason.FIRST_SESSION
        history.lastPaywallAt > 0L && nowMillis - history.lastPaywallAt < limits.paywallCooldownMillis -> AdSkipReason.PAYWALL_COOLDOWN
        history.interstitialsOn(today) >= limits.interstitialDailyCap -> AdSkipReason.CAP_DAILY
        nowMillis - history.lastFullscreenAt < limits.cooldownMillis ||
            nowMillis - history.lastInterstitialAt < limits.interstitialMinIntervalMillis -> AdSkipReason.COOLDOWN
        else -> null
    }

    fun appOpenSkipReason(history: FullscreenAdHistory, limits: FullscreenAdLimits, nowMillis: Long): AdSkipReason? = when {
        history.sessions <= maxOf(limits.appOpenGraceSessions, limits.adsGraceSessions) ||
            inInstallGrace(history.installedAt, nowMillis, limits) -> AdSkipReason.FIRST_SESSION
        history.lastPaywallAt > 0L && nowMillis - history.lastPaywallAt < limits.paywallCooldownMillis -> AdSkipReason.PAYWALL_COOLDOWN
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
                tabSwitches = 0,
                tasksSinceInterstitial = 0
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
    private val limitsRef = AtomicReference(FullscreenAdLimits())
    val limits: FullscreenAdLimits get() = limitsRef.get()
    @Volatile
    var demoRunning = false
    @Volatile
    private var backgroundedAt = 0L
    @Volatile
    private var suppressNextAppOpen = false
    @Volatile
    private var interruptedThisSession = false
    @Volatile
    private var installedAt = 0L

    fun tryAcquire(owner: Any): Boolean = showing.compareAndSet(null, owner)

    fun release(owner: Any) {
        showing.compareAndSet(owner, null)
    }

    fun isShowing(): Boolean = showing.get() != null

    fun init(context: Context) {
        if (store == null) store = context.applicationContext.getSharedPreferences("ad_frequency", Context.MODE_PRIVATE)
        if (installedAt == 0L) installedAt = runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).firstInstallTime
        }.getOrDefault(0L)
    }

    fun updateLimits(config: ReleaseRuntimeConfig) {
        limitsRef.set(FullscreenAdLimits.from(config))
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

    /** A finished task (style applied, preset saved): the only moment an interstitial may follow (D-101). */
    @Synchronized
    fun onTaskCompleted() = edit { it.copy(tasksSinceInterstitial = it.tasksSinceInterstitial + 1) }

    @Synchronized
    fun isTaskInterstitialDue(): Boolean = FullscreenAdPolicy.isTaskInterstitialDue(history(), limits)

    /** Paywall shown or purchase started: full-screen ads wait [FullscreenAdLimits.paywallCooldownMillis]. */
    @Synchronized
    fun onPaywallShown(nowMillis: Long = System.currentTimeMillis()) = edit { it.copy(lastPaywallAt = nowMillis) }

    @Synchronized
    fun adsAllowedInSession(nowMillis: Long = System.currentTimeMillis()): Boolean =
        FullscreenAdPolicy.adsAllowed(history().sessions, installedAt, nowMillis, limits)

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
    fun recordShown(format: AdFormat, nowMillis: Long = System.currentTimeMillis()) {
        // Interstitial frequency is governed purely by Remote Config caps and cooldowns, not a 1-per-session lock.
        edit { FullscreenAdPolicy.recordShown(it, format, nowMillis, FullscreenAdPolicy.localDay(nowMillis)) }
    }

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
            rewardedToday = prefs.getInt("rewarded_today", 0),
            tasksSinceInterstitial = prefs.getInt("tasks_since_interstitial", 0),
            lastPaywallAt = prefs.getLong("last_paywall_at", 0L),
            installedAt = installedAt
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
            .putInt("tasks_since_interstitial", next.tasksSinceInterstitial)
            .putLong("last_paywall_at", next.lastPaywallAt)
            .apply()
    }
}
