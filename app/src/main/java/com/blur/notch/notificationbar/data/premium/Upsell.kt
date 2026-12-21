package com.blur.notch.notificationbar.data.premium

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

private const val HOUR_MILLIS = 3_600_000L

/** A finished task (style applied, preset saved): feeds the task-complete interstitial and the post-delight card. */
fun recordTaskCompleted(context: Context) {
    FullscreenAdCoordinator.onTaskCompleted()
    UpsellStore(context).recordTaskCompleted()
}

/** How a locked feature can be tried for a day (D-102). */
enum class TryOffer { FREE, REWARDED, NONE }

object FeatureTryPolicy {
    const val MAX_TRY_MILLIS = 24 * HOUR_MILLIS

    /** Also false when more than 24 h remain: the clock was set back before the grant, so it can't stretch a try. */
    fun isActive(expiresAt: Long?, nowMillis: Long): Boolean =
        expiresAt != null && nowMillis < expiresAt && expiresAt - nowMillis <= MAX_TRY_MILLIS

    fun expiresAt(nowMillis: Long, hours: Int): Long = nowMillis + (hours * HOUR_MILLIS).coerceAtMost(MAX_TRY_MILLIS)

    /** Earliest still-active try end after [nowMillis]; when to re-evaluate gates. Null = nothing pending. */
    fun nextExpiry(grants: Map<String, Long>, nowMillis: Long): Long? =
        grants.values.filter { isActive(it, nowMillis) }.minOrNull()

    /** First try of each feature is free; later ones need an opt-in rewarded ad; none while one is running. */
    fun offer(enabled: Boolean, active: Boolean, freeUsed: Boolean, rewardedAvailable: Boolean): TryOffer = when {
        !enabled || active -> TryOffer.NONE
        !freeUsed -> TryOffer.FREE
        rewardedAvailable -> TryOffer.REWARDED
        else -> TryOffer.NONE
    }
}

/** D-130: once per grant, after a 24 h try ends, offer that feature (not the whole catalogue). Stale ends (> 7 days) stay quiet. */
object FeatureTryEndedPolicy {
    const val RECENT_MILLIS = 7 * 24 * HOUR_MILLIS

    fun due(grants: Map<String, Long>, acknowledged: Map<String, Long>, isProActive: Boolean, nowMillis: Long): String? {
        if (isProActive) return null
        return grants.entries
            .filter { (id, until) -> nowMillis >= until && nowMillis - until <= RECENT_MILLIS && acknowledged[id] != until }
            .maxByOrNull { it.value }?.key
    }
}

/** Per-feature 24 h grants. Read-time only: when a grant ends, the feature simply locks again (D-88 strip-on-read). */
object FeatureTrials {
    private val grants = MutableStateFlow<Map<String, Long>>(emptyMap())
    val active: StateFlow<Map<String, Long>> = grants.asStateFlow()

    /** Emits now and again at each active try's end, so open gates re-lock without a grant change. */
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val changes: Flow<Unit> = grants.flatMapLatest { map ->
        flow {
            emit(Unit)
            while (true) {
                val now = clockNow(System.currentTimeMillis())
                val next = FeatureTryPolicy.nextExpiry(map, now) ?: break
                delay(next - now)
                emit(Unit)
            }
        }
    }

    @Volatile
    private var prefs: SharedPreferences? = null

    // ponytail: wall-clock high-water mark blocks clock-rollback; a reboot-proof monotonic source is the upgrade if needed.
    @Volatile
    private var highWater = 0L

    private fun clockNow(nowMillis: Long): Long {
        if (nowMillis > highWater) {
            val persist = nowMillis - highWater > 60_000L
            highWater = nowMillis
            if (persist) prefs?.edit()?.putLong("clock_hw", nowMillis)?.apply()
        }
        return highWater
    }

    fun init(context: Context) {
        if (prefs != null) return
        val store = context.applicationContext.getSharedPreferences("feature_try", Context.MODE_PRIVATE)
        prefs = store
        highWater = maxOf(highWater, store.getLong("clock_hw", 0L))
        grants.value = store.all.mapNotNull { (key, value) ->
            if (key.startsWith("until_") && value is Long) key.removePrefix("until_") to value else null
        }.toMap()
    }

    fun isActive(featureId: String, nowMillis: Long = System.currentTimeMillis()): Boolean =
        FeatureTryPolicy.isActive(grants.value[featureId], clockNow(nowMillis))

    fun expiresAt(featureId: String): Long? = grants.value[featureId]

    fun freeTryUsed(featureId: String): Boolean = prefs?.getBoolean("free_$featureId", false) ?: true

    fun acknowledgedEnds(): Map<String, Long> = prefs?.all.orEmpty().mapNotNull { (key, value) ->
        if (key.startsWith("ack_") && value is Long) key.removePrefix("ack_") to value else null
    }.toMap()

    fun acknowledgeEnd(featureId: String) {
        val until = grants.value[featureId] ?: return
        prefs?.edit()?.putLong("ack_$featureId", until)?.apply()
    }

    fun grant(featureId: String, hours: Int, free: Boolean, nowMillis: Long = System.currentTimeMillis()) {
        val until = FeatureTryPolicy.expiresAt(clockNow(nowMillis), hours)
        prefs?.edit()?.putLong("until_$featureId", until)?.apply {
            if (free) putBoolean("free_$featureId", true)
        }?.apply()
        grants.value = grants.value + (featureId to until)
    }
}

/** What the reverse trial (TrialManager, D-103) shows right now. */
enum class TrialNotice { NONE, WELCOME, ENDING_SOON, EXPIRED }

object TrialNoticePolicy {
    private const val ENDING_SOON_MILLIS = 24 * HOUR_MILLIS

    fun notice(
        isPaid: Boolean,
        trialExpiresAt: Long,
        nowMillis: Long,
        welcomeSeen: Boolean,
        endingDismissed: Boolean,
        expirySheetSeen: Boolean,
    ): TrialNotice = when {
        isPaid || trialExpiresAt <= 0L -> TrialNotice.NONE
        nowMillis >= trialExpiresAt -> if (expirySheetSeen) TrialNotice.NONE else TrialNotice.EXPIRED
        trialExpiresAt - nowMillis <= ENDING_SOON_MILLIS -> if (endingDismissed) TrialNotice.NONE else TrialNotice.ENDING_SOON
        !welcomeSeen -> TrialNotice.WELCOME
        else -> TrialNotice.NONE
    }
}

/** Unsolicited upsell cards on Home: one at a time, never for Pro users (D-104). */
enum class UpsellCard { INTRO_OFFER, POST_DELIGHT }

object UpsellPolicy {
    const val MAX_LIFETIME_CARDS = 3
    const val INTRO_OFFER_MIN_DAYS = 14

    fun nextCard(
        isProActive: Boolean,
        nowMillis: Long,
        installAgeDays: Int,
        lastShownAt: Long,
        shownCount: Int,
        cooldownHours: Int,
        tasksTotal: Int,
        tasksAtLastCard: Int,
        hasIntroOffer: Boolean,
        introShown: Boolean,
    ): UpsellCard? {
        if (isProActive || shownCount >= MAX_LIFETIME_CARDS) return null
        if (lastShownAt > 0L && nowMillis - lastShownAt < cooldownHours * HOUR_MILLIS) return null
        return when {
            hasIntroOffer && !introShown && installAgeDays >= INTRO_OFFER_MIN_DAYS -> UpsellCard.INTRO_OFFER
            tasksTotal > tasksAtLastCard -> UpsellCard.POST_DELIGHT
            else -> null
        }
    }
}

/** Small persisted state behind [TrialNoticePolicy] and [UpsellPolicy]; also the Pro features used in the trial. */
class UpsellStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("upsell", Context.MODE_PRIVATE)

    val trialWelcomeSeen get() = prefs.getBoolean("trial_welcome_seen", false)
    val trialEndingDismissed get() = prefs.getBoolean("trial_ending_dismissed", false)
    val trialExpirySeen get() = prefs.getBoolean("trial_expiry_seen", false)
    val lastCardAt get() = prefs.getLong("last_card_at", 0L)
    val cardCount get() = prefs.getInt("card_count", 0)
    val tasksAtLastCard get() = prefs.getInt("tasks_at_last_card", 0)
    val introShown get() = prefs.getBoolean("intro_shown", false)
    val tasksTotal get() = prefs.getInt("tasks_total", 0)

    fun markTrialWelcomeSeen() = prefs.edit().putBoolean("trial_welcome_seen", true).apply()
    fun markTrialEndingDismissed() = prefs.edit().putBoolean("trial_ending_dismissed", true).apply()
    fun markTrialExpirySeen() = prefs.edit().putBoolean("trial_expiry_seen", true).apply()
    fun recordTaskCompleted() = prefs.edit().putInt("tasks_total", tasksTotal + 1).apply()

    fun markCardShown(card: UpsellCard, nowMillis: Long = System.currentTimeMillis()) = prefs.edit()
        .putLong("last_card_at", nowMillis)
        .putInt("card_count", cardCount + 1)
        .putInt("tasks_at_last_card", tasksTotal)
        .apply { if (card == UpsellCard.INTRO_OFFER) putBoolean("intro_shown", true) }
        .apply()

    /** The paywall's second look (ExitOfferDialog) shows at most once per 7 days. */
    fun exitOfferDue(nowMillis: Long = System.currentTimeMillis()): Boolean =
        nowMillis - prefs.getLong("exit_offer_at", 0L) >= 7 * 24 * HOUR_MILLIS

    fun markExitOfferShown(nowMillis: Long = System.currentTimeMillis()) =
        prefs.edit().putLong("exit_offer_at", nowMillis).apply()

    fun usedProFeatures(): Set<String> = prefs.getStringSet("trial_used", emptySet()).orEmpty()

    fun recordProFeatureUsed(featureId: String) {
        val used = usedProFeatures()
        if (featureId !in used) prefs.edit().putStringSet("trial_used", used + featureId).apply()
    }
}
