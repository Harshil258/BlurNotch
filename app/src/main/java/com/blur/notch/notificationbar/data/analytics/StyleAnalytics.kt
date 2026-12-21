package com.blur.notch.notificationbar.data.analytics

import android.content.Context
import com.blur.notch.notificationbar.data.style.StyleFamily

/** Island Style Studio funnel. Consent is enforced by Firebase collection state, as for every other event. */
object StyleAnalytics {
    private const val GLOBAL = "global"
    private const val USER_PRESET = "user"
    private const val NO_PRESET = "custom"
    private const val MAX_ID_LENGTH = 36
    private val SAFE_ID = Regex("[a-z0-9_]+")

    @Volatile
    private var tracker: AnalyticsTracker? = null

    private fun tracker(context: Context): AnalyticsTracker =
        tracker ?: synchronized(this) {
            tracker ?: FirebaseAnalyticsTracker(context.applicationContext).also { tracker = it }
        }

    private fun log(context: Context, event: AnalyticsEvent) = tracker(context).logEvent(event)

    fun studioOpened(context: Context, source: String) =
        log(context, AnalyticsEvent.StyleStudioOpened(token(source)))

    fun editorOpened(context: Context, family: StyleFamily?) =
        log(context, AnalyticsEvent.StyleEditorOpened(familyName(family)))

    fun fieldCommitted(context: Context, family: StyleFamily?, field: String, bucket: String) =
        log(context, AnalyticsEvent.StyleFieldCommitted(familyName(family), token(field), token(bucket)))

    fun applied(context: Context, scope: String, presetId: String?, overrideCount: Int, proFields: Int) =
        log(
            context,
            AnalyticsEvent.StyleApplied(token(scope), presetId(presetId), countBucket(overrideCount), countBucket(proFields))
        )

    fun reset(context: Context, scope: String) = log(context, AnalyticsEvent.StyleReset(token(scope)))

    fun presetApplied(context: Context, presetId: String, source: String, pro: Boolean) =
        log(context, AnalyticsEvent.PresetApplied(presetId(presetId), token(source), if (pro) "pro" else "free"))

    fun presetSaved(context: Context, count: Int) =
        log(context, AnalyticsEvent.PresetSaved(countBucket(count)))

    fun presetExported(context: Context, method: String) =
        log(context, AnalyticsEvent.PresetExported(token(method)))

    fun presetImported(context: Context, result: String) =
        log(context, AnalyticsEvent.PresetImported(token(result)))

    fun trialStarted(context: Context, feature: String, presetId: String?) =
        log(context, AnalyticsEvent.StyleTrialStarted(token(feature), presetId(presetId)))

    fun trialEnded(context: Context, outcome: String, seconds: Long) =
        log(context, AnalyticsEvent.StyleTrialEnded(token(outcome), secondsBucket(seconds)))

    fun trialCardView(context: Context, card: String) = log(context, AnalyticsEvent.TrialCardView(token(card)))

    fun upsellCard(context: Context, card: String, action: String) =
        log(context, AnalyticsEvent.UpsellCardAction(token(card), token(action)))

    fun featureTryStarted(context: Context, feature: String, kind: String) =
        log(context, AnalyticsEvent.FeatureTryStarted(token(feature), token(kind)))

    fun gateHit(context: Context, feature: String, surface: String) =
        log(context, AnalyticsEvent.PremiumGateHit(token(feature), token(surface)))

    fun paywallViewed(context: Context, trigger: String, feature: String?) {
        com.blur.notch.notificationbar.data.premium.FullscreenAdCoordinator.onPaywallShown()
        val params = AnalyticsEvent.PaywallViewed(CONTEXTUAL_SOURCE, token(trigger), feature?.let(::token))
            .toParameterMap() + AdAnalytics.attributionParams()
        tracker(context).logEvent(AnalyticsEventNames.PAYWALL_VIEWED, params)
    }

    fun setActivePreset(context: Context, presetId: String?, customFamilies: Int) {
        val t = tracker(context)
        t.setUserProperty(AnalyticsUserProperties.NOTCH_PRESET, presetId(presetId))
        t.setUserProperty(AnalyticsUserProperties.STYLE_CUSTOM_FAMILIES, familiesBucket(customFamilies))
    }

    private const val CONTEXTUAL_SOURCE = "contextual_paywall"

    private fun familyName(family: StyleFamily?) = family?.name?.lowercase() ?: GLOBAL

    // Built-in ids pass through; anything user-shaped collapses to "user" so names never reach GA4.
    private fun presetId(id: String?): String {
        if (id.isNullOrBlank()) return NO_PRESET
        val normalized = id.lowercase()
        return if (normalized.length <= MAX_ID_LENGTH && SAFE_ID.matches(normalized)) normalized else USER_PRESET
    }

    private fun token(value: String) = value.lowercase().take(MAX_ID_LENGTH)

    internal fun countBucket(count: Int) = when {
        count <= 0 -> "0"
        count == 1 -> "1"
        count <= 3 -> "2-3"
        count <= 7 -> "4-7"
        else -> "8+"
    }

    internal fun secondsBucket(seconds: Long) = when {
        seconds < 10 -> "0-9"
        seconds < 30 -> "10-29"
        seconds < 60 -> "30-59"
        seconds < 180 -> "60-179"
        else -> "180+"
    }

    internal fun familiesBucket(count: Int) = when {
        count <= 0 -> "0"
        count <= 3 -> "1-3"
        else -> "4+"
    }
}
