package com.blur.notch.notificationbar.debug

import android.content.BroadcastReceiver
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.util.Log
import com.blur.notch.notificationbar.data.preferences.BillingEntitlementRecord
import com.blur.notch.notificationbar.data.premium.EntitlementManager
import com.blur.notch.notificationbar.data.premium.EntitlementOverrideHook
import com.blur.notch.notificationbar.data.premium.EntitlementSnapshot
import com.blur.notch.notificationbar.data.premium.RewardedAccessSnapshot
import com.blur.notch.notificationbar.data.premium.TrialSnapshot

private const val TAG = "DebugEntitlement"
private const val PREFS = "debug_entitlement_override"
private const val KEY_MODE = "mode"
private const val DAY = 24L * 60 * 60 * 1000

/** adb shell am broadcast -a com.blur.notch.DEBUG_ENTITLEMENT --es mode PRO_SUB -n com.blur.notch.notificationbar/.debug.DebugEntitlementReceiver */
object DebugEntitlementOverride {
    enum class Mode { NONE, FREE, TRIAL, PRO_SUB, LIFETIME, EXPIRED, OFFLINE }

    fun install(context: Context) {
        val stored = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_MODE, null)
        apply(Mode.entries.firstOrNull { it.name == stored } ?: Mode.NONE)
    }

    fun set(context: Context, mode: Mode) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_MODE, mode.name).apply()
        apply(mode)
    }

    private fun apply(mode: Mode) {
        EntitlementOverrideHook.snapshot.value = snapshotFor(mode, System.currentTimeMillis())
        Log.i(TAG, "mode=$mode snapshot=${EntitlementOverrideHook.snapshot.value}")
    }

    private fun snapshotFor(mode: Mode, now: Long): EntitlementSnapshot? {
        val noTrial = TrialSnapshot()
        val noReward = RewardedAccessSnapshot()
        fun paid(record: BillingEntitlementRecord, trial: TrialSnapshot = noTrial) =
            EntitlementManager.reconcile(record, trial, noReward)
        return when (mode) {
            Mode.NONE -> null
            Mode.FREE -> paid(BillingEntitlementRecord())
            Mode.TRIAL -> paid(
                BillingEntitlementRecord(),
                TrialSnapshot(
                    isActive = true, startTimeMillis = now, expiresAtMillis = now + 7 * DAY,
                    durationDays = 7, remainingHours = 7 * 24, remainingDays = 7,
                ),
            )
            Mode.PRO_SUB -> paid(
                BillingEntitlementRecord(
                    isPaidPro = true, proExpiresAt = now + 30 * DAY, proSource = "debug", planId = "yearly",
                    productId = "blurnotch_yearly", lastVerifiedAt = now, isAutoRenewing = true,
                ),
            )
            Mode.LIFETIME -> paid(
                BillingEntitlementRecord(
                    isPaidPro = true, proSource = "debug", planId = "lifetime", productId = "blurnotch_lifetime",
                    isLifetime = true, lastVerifiedAt = now,
                ),
            )
            // Paid subscription whose period ended: reconcile drops it to Free.
            Mode.EXPIRED -> paid(
                BillingEntitlementRecord(
                    isPaidPro = true, proExpiresAt = now - DAY, proSource = "debug", planId = "monthly",
                    productId = "blurnotch_monthly", lastVerifiedAt = now - DAY, reconciliationState = "expired",
                ),
            )
            // Paid but unverified for longer than the 7-day offline grace: isPro with a past expiry, so inactive.
            Mode.OFFLINE -> paid(
                BillingEntitlementRecord(
                    isPaidPro = true, proSource = "debug", planId = "yearly", productId = "blurnotch_yearly",
                    lastVerifiedAt = now - 8 * DAY, isAutoRenewing = true, reconciliationState = "offline",
                ),
            )
        }
    }
}

class DebugEntitlementReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val raw = intent.getStringExtra("mode")?.trim()?.uppercase()
        val mode = DebugEntitlementOverride.Mode.entries.firstOrNull { it.name == raw }
        if (mode == null) {
            Log.w(TAG, "unknown mode '$raw'; use ${DebugEntitlementOverride.Mode.entries.joinToString()}")
            return
        }
        DebugEntitlementOverride.set(context.applicationContext, mode)
    }
}

// Runs before Application.onCreate so a persisted mode is live before anyone reads entitlements.
class DebugEntitlementInstaller : ContentProvider() {
    override fun onCreate(): Boolean {
        context?.let(DebugEntitlementOverride::install)
        return true
    }

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
}
