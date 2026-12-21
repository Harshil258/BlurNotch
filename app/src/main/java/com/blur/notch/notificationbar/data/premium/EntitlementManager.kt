package com.blur.notch.notificationbar.data.premium

import android.content.Context
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.data.preferences.BillingEntitlementRecord
import com.blur.notch.notificationbar.data.release.ReleaseRuntimeConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/**
 * Entitlement tier source identifying how Pro status was granted.
 */
enum class EntitlementSource(val serializedName: String) {
    FREE("free"),
    INSTALL_TRIAL("install_trial"),
    REWARDED_ACCESS("rewarded_access"),
    WEEKLY("weekly"),
    MONTHLY("monthly"),
    YEARLY("yearly"),
    LIFETIME("lifetime");

    companion object {
        fun fromString(value: String): EntitlementSource {
            return entries.firstOrNull { it.serializedName.equals(value, ignoreCase = true) } ?: FREE
        }
    }
}

/**
 * Verified user entitlement snapshot.
 * Authoritative single source of truth for free vs pro status.
 */
data class EntitlementSnapshot(
    val source: EntitlementSource = EntitlementSource.FREE,
    val isPro: Boolean = false,
    val isAdFree: Boolean = false,
    val expiresAtMillis: Long? = null,
    val isPendingPayment: Boolean = false,
    val isTrial: Boolean = false,
    val isRewarded: Boolean = false,
    val remainingDays: Int = 0,
    val planDisplayName: String = "Free",
    val isAutoRenewing: Boolean = false,
    val reconciliationState: String = "verified",
    // False only for the placeholder before DataStore loads, so nobody treats "unknown" as "free".
    val isResolved: Boolean = false
) {
    val isExpired: Boolean
        get() = expiresAtMillis != null && System.currentTimeMillis() > expiresAtMillis

    val isActive: Boolean
        get() = isPro && !isExpired && !isPendingPayment

    val isAdFreePaidUser: Boolean
        get() = isAdFree && isPro && !isExpired && !isPendingPayment
}

/** Release never sets this; the debug source set installs a QA snapshot (DebugEntitlementOverride). */
object EntitlementOverrideHook {
    val snapshot = MutableStateFlow<EntitlementSnapshot?>(null)
}

/**
 * Centralized Entitlement Manager coordinating DataStore, Google Play Billing,
 * 7-day install trial, and rewarded ad passes into a single reactive StateFlow.
 */
class EntitlementManager(
    context: Context,
    scope: CoroutineScope = CoroutineScope(Dispatchers.Default)
) {
    companion object {
        @Volatile
        private var INSTANCE: EntitlementManager? = null

        fun getInstance(context: Context): EntitlementManager {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: EntitlementManager(context.applicationContext).also {
                    INSTANCE = it
                }
            }
        }

        fun reconcile(
            billing: BillingEntitlementRecord,
            trialSnapshot: TrialSnapshot,
            rewardedSnapshot: RewardedAccessSnapshot
        ): EntitlementSnapshot {
            val now = System.currentTimeMillis()

            // 1. Paid subscriptions and Lifetime purchases have absolute highest priority
            if (billing.isPaidPro) {
                val isExplicitLifetime = billing.isLifetime ||
                    billing.planId?.equals("lifetime", ignoreCase = true) == true ||
                    billing.productId?.contains("lifetime", ignoreCase = true) == true

                val isSubscriptionExpired = !isExplicitLifetime && billing.proExpiresAt != null && billing.proExpiresAt <= now

                if (!isSubscriptionExpired) {
                    val source = when {
                        isExplicitLifetime -> EntitlementSource.LIFETIME
                        billing.planId?.contains("yearly", ignoreCase = true) == true || billing.productId?.contains("yearly", ignoreCase = true) == true -> EntitlementSource.YEARLY
                        billing.planId?.contains("monthly", ignoreCase = true) == true || billing.productId?.contains("monthly", ignoreCase = true) == true -> EntitlementSource.MONTHLY
                        billing.planId?.contains("weekly", ignoreCase = true) == true || billing.productId?.contains("weekly", ignoreCase = true) == true -> EntitlementSource.WEEKLY
                        else -> EntitlementSource.WEEKLY
                    }
                    val displayName = when (source) {
                        EntitlementSource.LIFETIME -> "Lifetime"
                        EntitlementSource.YEARLY -> "Yearly"
                        EntitlementSource.MONTHLY -> "Monthly"
                        EntitlementSource.WEEKLY -> "Weekly"
                        else -> "Pro"
                    }

                    val remainingDays = when {
                        isExplicitLifetime -> 9999
                        billing.proExpiresAt != null -> (((billing.proExpiresAt - now) / (24 * 60 * 60 * 1000L)).toInt()).coerceAtLeast(0)
                        billing.lastVerifiedAt != null -> {
                            val cacheExpiry = billing.lastVerifiedAt + (7 * 24 * 60 * 60 * 1000L)
                            (((cacheExpiry - now) / (24 * 60 * 60 * 1000L)).toInt()).coerceAtLeast(0)
                        }
                        else -> 0
                    }

                    val effectiveExpiresAt = if (isExplicitLifetime) null else (billing.proExpiresAt ?: (billing.lastVerifiedAt?.let { it + 7 * 86400000L }))

                    return EntitlementSnapshot(
                        source = source,
                        isPro = true,
                        isAdFree = true,
                        expiresAtMillis = effectiveExpiresAt,
                        isPendingPayment = false,
                        isTrial = false,
                        isRewarded = false,
                        remainingDays = remainingDays,
                        planDisplayName = displayName,
                        isAutoRenewing = billing.isAutoRenewing,
                        reconciliationState = billing.reconciliationState
                    )
                }
            }

            // 2. Check temporary access: Trial vs Rewarded Pass
            val trialActive = trialSnapshot.isActive
            val rewardActive = rewardedSnapshot.isActive

            if (trialActive && rewardActive) {
                // Whichever has the later expiry date wins
                return if (rewardedSnapshot.expiresAtMillis >= trialSnapshot.expiresAtMillis) {
                    EntitlementSnapshot(
                        source = EntitlementSource.REWARDED_ACCESS,
                        isPro = true,
                        isAdFree = false,
                        expiresAtMillis = rewardedSnapshot.expiresAtMillis,
                        isPendingPayment = false,
                        isTrial = false,
                        isRewarded = true,
                        remainingDays = rewardedSnapshot.remainingDays,
                        planDisplayName = "Reward Pass",
                        reconciliationState = billing.reconciliationState
                    )
                } else {
                    EntitlementSnapshot(
                        source = EntitlementSource.INSTALL_TRIAL,
                        isPro = true,
                        isAdFree = false,
                        expiresAtMillis = trialSnapshot.expiresAtMillis,
                        isPendingPayment = false,
                        isTrial = true,
                        isRewarded = false,
                        remainingDays = trialSnapshot.remainingDays,
                        planDisplayName = "7-Day Trial",
                        reconciliationState = billing.reconciliationState
                    )
                }
            } else if (trialActive) {
                return EntitlementSnapshot(
                    source = EntitlementSource.INSTALL_TRIAL,
                    isPro = true,
                    isAdFree = false,
                    expiresAtMillis = trialSnapshot.expiresAtMillis,
                    isPendingPayment = false,
                    isTrial = true,
                    isRewarded = false,
                    remainingDays = trialSnapshot.remainingDays,
                    planDisplayName = "7-Day Trial",
                    reconciliationState = billing.reconciliationState
                )
            } else if (rewardActive) {
                return EntitlementSnapshot(
                    source = EntitlementSource.REWARDED_ACCESS,
                    isPro = true,
                    isAdFree = false,
                    expiresAtMillis = rewardedSnapshot.expiresAtMillis,
                    isPendingPayment = false,
                    isTrial = false,
                    isRewarded = true,
                    remainingDays = rewardedSnapshot.remainingDays,
                    planDisplayName = "Reward Pass",
                    reconciliationState = billing.reconciliationState
                )
            }

            // 3. Base tier: Free
            return EntitlementSnapshot(
                source = EntitlementSource.FREE,
                isPro = false,
                isAdFree = false,
                expiresAtMillis = null,
                isPendingPayment = false,
                isTrial = false,
                isRewarded = false,
                remainingDays = 0,
                planDisplayName = "Free",
                reconciliationState = billing.reconciliationState
            )
        }

        fun reconcile(
            isPaidPro: Boolean,
            proExpiresAt: Long?,
            planId: String?,
            trialSnapshot: TrialSnapshot,
            rewardedSnapshot: RewardedAccessSnapshot,
            isLifetime: Boolean = false,
            lastVerifiedAt: Long? = null,
            isAutoRenewing: Boolean = false,
            reconciliationState: String = "verified"
        ): EntitlementSnapshot = reconcile(
            billing = BillingEntitlementRecord(
                isPaidPro = isPaidPro,
                proExpiresAt = proExpiresAt,
                proSource = planId ?: "none",
                planId = planId,
                productId = null,
                isLifetime = isLifetime,
                lastVerifiedAt = lastVerifiedAt,
                isAutoRenewing = isAutoRenewing,
                reconciliationState = reconciliationState
            ),
            trialSnapshot = trialSnapshot,
            rewardedSnapshot = rewardedSnapshot
        )
    }

    private val appContext = context.applicationContext.also(FeatureTrials::init)
    private val preferences = AuroraPreferences(appContext)
    val trialManager = TrialManager(appContext, preferences)
    val rewardedAccessManager = RewardedAccessManager(appContext, preferences)

    val entitlement: StateFlow<EntitlementSnapshot> = combine(
        preferences.billingRecord,
        trialManager.trialSnapshotFlow,
        rewardedAccessManager.rewardedSnapshotFlow,
        EntitlementOverrideHook.snapshot
    ) { billing: BillingEntitlementRecord, trialSnapshot: TrialSnapshot, rewardedSnapshot: RewardedAccessSnapshot, override: EntitlementSnapshot? ->
        (override ?: reconcile(billing, trialSnapshot, rewardedSnapshot)).copy(isResolved = true)
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = EntitlementSnapshot()
    )

    internal fun reconcileEntitlement(
        billing: BillingEntitlementRecord,
        trialSnapshot: TrialSnapshot,
        rewardedSnapshot: RewardedAccessSnapshot
    ): EntitlementSnapshot = reconcile(billing, trialSnapshot, rewardedSnapshot)

    internal fun reconcileEntitlement(
        isPaidPro: Boolean,
        proExpiresAt: Long?,
        planId: String?,
        trialSnapshot: TrialSnapshot,
        rewardedSnapshot: RewardedAccessSnapshot,
        isLifetime: Boolean = false,
        lastVerifiedAt: Long? = null,
        isAutoRenewing: Boolean = false,
        reconciliationState: String = "verified"
    ): EntitlementSnapshot = reconcile(
        isPaidPro = isPaidPro,
        proExpiresAt = proExpiresAt,
        planId = planId,
        trialSnapshot = trialSnapshot,
        rewardedSnapshot = rewardedSnapshot,
        isLifetime = isLifetime,
        lastVerifiedAt = lastVerifiedAt,
        isAutoRenewing = isAutoRenewing,
        reconciliationState = reconciliationState
    )

    fun isAdFree(): Boolean {
        return entitlement.value.isAdFree
    }

    fun getSnapshot(): EntitlementSnapshot = entitlement.value
}
