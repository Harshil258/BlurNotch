package com.blur.notch.notificationbar.data.analytics

import android.content.Context
import android.util.Log
import com.blur.notch.notificationbar.data.premium.AdConsentSnapshot
import com.blur.notch.notificationbar.data.premium.AdConsentStatus
import com.google.firebase.analytics.FirebaseAnalytics

data class ConsentDecision(
    val analyticsStorage: Boolean,
    val adStorage: Boolean,
    val adUserData: Boolean,
    val adPersonalization: Boolean
)

/** Maps the UMP (IAB TCF) choice and the in-app Analytics switch to Google Consent Mode. */
object AnalyticsConsentPolicy {
    // TCF purposes are 1-based: 1 store on device, 3+4 personalised ads, 7 measure ad performance.
    private fun granted(purposeConsents: String, purpose: Int) = purposeConsents.getOrNull(purpose - 1) == '1'

    fun decide(
        gdprApplies: Boolean,
        purposeConsents: String,
        canRequestAds: Boolean,
        analyticsOptIn: Boolean
    ): ConsentDecision {
        val storage = !gdprApplies || granted(purposeConsents, 1)
        val adStorage = canRequestAds && storage
        return ConsentDecision(
            analyticsStorage = analyticsOptIn && storage,
            adStorage = adStorage,
            adUserData = adStorage && (!gdprApplies || granted(purposeConsents, 7)),
            adPersonalization = adStorage && (!gdprApplies || (granted(purposeConsents, 3) && granted(purposeConsents, 4)))
        )
    }
}

/** Consent defaults to denied in the manifest; only a finished UMP flow and the user's switch grant it. */
class AnalyticsConsentManager(context: Context) {

    private val appContext = context.applicationContext
    private val firebaseAnalytics: FirebaseAnalytics? = runCatching { FirebaseAnalytics.getInstance(appContext) }
        .onFailure { Log.w(TAG, "Failed to get FirebaseAnalytics instance: ${it.message}") }
        .getOrNull()
    private val store = appContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun isAnalyticsOptedIn(): Boolean = store.getBoolean(KEY_OPT_IN, true)

    fun setAnalyticsOptedIn(enabled: Boolean, snapshot: AdConsentSnapshot) {
        store.edit().putBoolean(KEY_OPT_IN, enabled).apply()
        apply(snapshot)
    }

    fun apply(snapshot: AdConsentSnapshot) {
        val optIn = isAnalyticsOptedIn()
        runCatching { firebaseAnalytics?.setAnalyticsCollectionEnabled(optIn) }
        if (snapshot.status != AdConsentStatus.READY) return
        // UMP writes the TCF strings to the default shared preferences.
        val tcf = appContext.getSharedPreferences("${appContext.packageName}_preferences", Context.MODE_PRIVATE)
        val decision = AnalyticsConsentPolicy.decide(
            gdprApplies = tcf.getInt(TCF_GDPR_APPLIES, 0) == 1,
            purposeConsents = tcf.getString(TCF_PURPOSE_CONSENTS, null).orEmpty(),
            canRequestAds = snapshot.canRequestAds,
            analyticsOptIn = optIn
        )
        updateConsent(decision)
    }

    private fun updateConsent(decision: ConsentDecision) {
        fun status(granted: Boolean) =
            if (granted) FirebaseAnalytics.ConsentStatus.GRANTED else FirebaseAnalytics.ConsentStatus.DENIED
        val consentMap = mapOf(
            FirebaseAnalytics.ConsentType.ANALYTICS_STORAGE to status(decision.analyticsStorage),
            FirebaseAnalytics.ConsentType.AD_STORAGE to status(decision.adStorage),
            FirebaseAnalytics.ConsentType.AD_USER_DATA to status(decision.adUserData),
            FirebaseAnalytics.ConsentType.AD_PERSONALIZATION to status(decision.adPersonalization)
        )
        runCatching { firebaseAnalytics?.setConsent(consentMap) }
            .onFailure { Log.w(TAG, "Error applying consent: ${it.message}") }
    }

    companion object {
        private const val TAG = "AnalyticsConsent"
        private const val FILE = "analytics_consent"
        private const val KEY_OPT_IN = "analytics_opt_in"
        private const val TCF_GDPR_APPLIES = "IABTCF_gdprApplies"
        private const val TCF_PURPOSE_CONSENTS = "IABTCF_PurposeConsents"
    }
}
