package com.blur.notch.notificationbar.data.premium

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import com.android.billingclient.api.AcknowledgePurchaseParams
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.data.analytics.AnalyticsTracker
import com.blur.notch.notificationbar.data.analytics.BillingCrashlyticsReporter
import com.blur.notch.notificationbar.data.analytics.BillingDiagnosticReporter
import com.blur.notch.notificationbar.data.analytics.FirebaseAnalyticsTracker
import com.blur.notch.notificationbar.data.analytics.SubscriptionConversionTracker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import com.blur.notch.notificationbar.data.style.IslandStyleRepository
import com.blur.notch.notificationbar.data.style.StyleTrial

/**
 * D-105: whether a stored Play record still grants paid Pro. Play keeps a subscription in grace period
 * in queryPurchases (we stay entitled) and drops it on account hold (the next reconcile revokes it);
 * between reconciles a verified subscription stays paid for 7 days so offline users keep Pro.
 */
object PaidAccessPolicy {
    const val OFFLINE_GRACE_MILLIS = 7 * 24 * 60 * 60 * 1000L
    private const val LEGACY_GRACE_MILLIS = 72 * 60 * 60 * 1000L

    fun isPaid(
        enabled: Boolean,
        source: String,
        isLifetime: Boolean,
        expiresAt: Long?,
        lastVerifiedAt: Long?,
        nowMillis: Long
    ): Boolean = enabled && source != "rewarded_pass" && when {
        isLifetime -> true
        expiresAt != null -> expiresAt > nowMillis
        source.startsWith("play_billing") && (lastVerifiedAt ?: 0L) > 0L -> nowMillis - lastVerifiedAt!! <= OFFLINE_GRACE_MILLIS
        source == "play_billing" || source == "legacy" -> nowMillis - (lastVerifiedAt ?: nowMillis) <= LEGACY_GRACE_MILLIS
        else -> false
    }
}

data class PremiumBillingPlan(
    val planId: String,
    val productId: String,
    val productType: String,
    val defaultTitle: String,
    val defaultPrice: String,
    val defaultNote: String,
    val badge: String? = null
)

/** Formatted, UI-ready plan details reflecting localized store currency and trial terms. */
data class FormattedPlanDetails(
    val id: String,
    val title: String,
    val price: String,
    val note: String,
    val badge: String? = null,
    val freeTrialPeriod: String? = null,
    val productDetails: ProductDetails? = null,
    val offerToken: String? = null,
    // D-104: a real Play intro offer on this plan (e.g. first year cheaper); null when Play has none.
    val introPrice: String? = null,
    val introOfferToken: String? = null,
    val introPhase: PaywallPricing.Phase? = null
)

class PremiumBillingCatalog(
    plans: List<PremiumBillingPlan> = defaultPremiumBillingPlans()
) {
    private val plansById = plans.associateBy { it.planId }
    private val plansByProductId = plans.associateBy { it.productId }
    val allPlans: List<PremiumBillingPlan> = plans

    fun plan(planId: String): PremiumBillingPlan? = plansById[planId]
    fun planByProductId(productId: String): PremiumBillingPlan? = plansByProductId[productId]

    companion object {
        fun default(): PremiumBillingCatalog = PremiumBillingCatalog()

        fun fromConfig(config: com.blur.notch.notificationbar.data.release.ReleaseRuntimeConfig): PremiumBillingCatalog =
            PremiumBillingCatalog(defaultPremiumBillingPlans().map { plan ->
                val remoteId = when (plan.planId) {
                    "weekly" -> config.weeklyPlanId
                    "monthly" -> config.monthlyPlanId
                    "yearly" -> config.yearlyPlanId
                    "lifetime" -> config.lifetimePlanId
                    else -> ""
                }.trim()
                if (remoteId.isBlank()) plan else plan.copy(productId = remoteId)
            })
    }
}

fun defaultPremiumBillingPlans(): List<PremiumBillingPlan> = listOf(
    PremiumBillingPlan("weekly", "blurnotch_weekly", BillingClient.ProductType.SUBS, "Weekly", "₹39", "Billed every week"),
    PremiumBillingPlan("monthly", "blurnotch_monthly", BillingClient.ProductType.SUBS, "Monthly", "₹59", "Billed every month"),
    PremiumBillingPlan("yearly", "blurnotch_yearly", BillingClient.ProductType.SUBS, "Yearly", "₹99", "Billed once a year", "Most popular"),
    PremiumBillingPlan("lifetime", "blurnotch_lifetime", BillingClient.ProductType.INAPP, "Lifetime", "₹149", "One-time payment", "Lifetime access")
)

/**
 * Production-grade Google Play Billing Gateway for Blur notch notification bar Pro.
 * Pre-fetches localized pricing, manages subscription lifecycles, safely handles pending purchases,
 * and enforces transparent Google Play subscription management.
 */
class PlayBillingPremiumAccessGateway private constructor(
    context: Context,
    private val fixedCatalog: PremiumBillingCatalog? = null,
    private val analyticsTracker: AnalyticsTracker = FirebaseAnalyticsTracker(context),
    private val diagnosticReporter: BillingDiagnosticReporter = BillingCrashlyticsReporter(analyticsTracker),
    private val conversionTracker: SubscriptionConversionTracker = SubscriptionConversionTracker(analyticsTracker)
) : PremiumAccessGateway {

    companion object {
        @Volatile
        private var instance: PlayBillingPremiumAccessGateway? = null

        /** One app-scoped BillingClient shared by every paywall surface. */
        fun getInstance(context: Context): PlayBillingPremiumAccessGateway =
            instance ?: synchronized(this) {
                instance ?: PlayBillingPremiumAccessGateway(context.applicationContext).also { instance = it }
            }
    }

    /** Set by MainActivity while resumed; the billing sheet needs a live Activity. */
    @Volatile
    var foregroundActivity: java.lang.ref.WeakReference<Activity>? = null

    private val catalog: PremiumBillingCatalog
        get() = fixedCatalog ?: PremiumBillingCatalog.fromConfig(com.blur.notch.notificationbar.data.release.AppReleaseRuntimeConfig.current())

    private val hostContext = context
    private val appContext = context.applicationContext
    private val preferences = AuroraPreferences(appContext)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var billingClient: BillingClient? = null
    private var pendingPlanId: String? = null
    private var pendingActivity: Activity? = null
    private var pendingOfferToken: String? = null
    private var restorePending = false
    private var connectionRetryCount = 0

    private val _status = MutableStateFlow<String?>(null)
    val status: StateFlow<String?> = _status.asStateFlow()

    init {
        scope.launch {
            runCatching {
                preferences.recordedTransactionIds.first().forEach { id ->
                    conversionTracker.markTransactionRecorded(id)
                }
            }
        }
    }

    private val _plans = MutableStateFlow<List<FormattedPlanDetails>>(
        catalog.allPlans.map { plan ->
            FormattedPlanDetails(
                id = plan.planId,
                title = plan.defaultTitle,
                price = plan.defaultPrice,
                note = plan.defaultNote,
                badge = plan.badge
            )
        }
    )
    val plans: StateFlow<List<FormattedPlanDetails>> = _plans.asStateFlow()

    private val cachedProductDetails = mutableMapOf<String, ProductDetails>()

    private var priceRequest = 0
    private val _unavailablePlans = MutableStateFlow<Set<String>>(emptySet())
    val unavailablePlans = _unavailablePlans.asStateFlow()

    private val purchasesUpdatedListener = PurchasesUpdatedListener { result, purchases ->
        when (result.responseCode) {
            BillingClient.BillingResponseCode.OK -> {
                purchases.orEmpty().forEach { handlePurchase(it, newPurchase = true) }
            }
            BillingClient.BillingResponseCode.USER_CANCELED -> {
                conversionTracker.trackPurchaseCanceled(pendingPlanId ?: "unknown")
                reportStatus("Purchase cancelled.")
            }
            BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED -> {
                reportStatus("Item already owned. Restoring access…")
                restorePurchases()
            }
            else -> {
                val planId = pendingPlanId ?: "unknown"
                val message = result.debugMessage.ifBlank { "Google Play could not complete the purchase." }
                conversionTracker.trackPurchaseFailed(planId, result.responseCode, message)
                diagnosticReporter.onPurchaseFailed(result.responseCode, message, planId)
                reportStatus(message)
            }
        }
    }

    init {
        connect()
    }

    override fun startPurchase(planId: String): PremiumAccessResult = startPurchase(planId, null)

    /** [offerToken] picks a specific Play offer (the Day-14 intro offer); null = the regular price. */
    fun startPurchase(planId: String, offerToken: String?): PremiumAccessResult {
        pendingOfferToken = offerToken
        val plan = catalog.plan(planId)
            ?: return PremiumAccessResult.Unavailable("This premium plan is not configured.")
        val activity = foregroundActivity?.get() ?: hostContext.findActivity()
            ?: return PremiumAccessResult.Unavailable("Premium purchases require an active app screen.")

        val formattedPlan = _plans.value.firstOrNull { it.id == planId }
        if (formattedPlan != null) {
            conversionTracker.trackCheckoutStarted(formattedPlan)
        }

        pendingPlanId = planId
        pendingActivity = activity
        FullscreenAdCoordinator.onPaywallShown()

        val client = billingClient
        if (client?.isReady == true) {
            launchBillingFlowForPlan(client, plan, activity)
        } else {
            connect()
        }
        return PremiumAccessResult.Started("Opening Google Play…")
    }

    override fun showRewardedPass(): PremiumAccessResult = PremiumAccessResult.Unavailable(
        "Rewarded ads are not configured in this build yet."
    )

    override fun restorePurchases(): PremiumAccessResult {
        conversionTracker.trackSubscriptionRestored()
        val client = billingClient
        if (client?.isReady == true) {
            queryOwnedPurchases(client)
        } else {
            restorePending = true
            connect()
        }
        return PremiumAccessResult.Started("Checking Google Play purchases…")
    }

    /** Silent foreground reconcile: owned & PURCHASED keeps Pro (and refreshes the offline grace), absent revokes it. */
    fun reconcilePurchases() {
        val client = billingClient
        if (client?.isReady == true) queryOwnedPurchases(client, silent = true) else connect()
    }

    /**
     * D-105: Play's own payment-declined / grace-period message (TRANSACTIONAL). After the user fixes
     * the payment, reconcile so the entitlement flips back without a restart. Grace period keeps the
     * purchase in queryPurchases (still entitled); account hold drops it (revoked on reconcile).
     */
    fun showInAppMessages(activity: Activity) {
        val client = billingClient?.takeIf { it.isReady } ?: return
        val params = com.android.billingclient.api.InAppMessageParams.newBuilder()
            .addInAppMessageCategoryToShow(com.android.billingclient.api.InAppMessageParams.InAppMessageCategoryId.TRANSACTIONAL)
            .build()
        runCatching {
            client.showInAppMessages(activity, params) { result ->
                if (result.responseCode == com.android.billingclient.api.InAppMessageResult.InAppMessageResponseCode.SUBSCRIPTION_STATUS_UPDATED) {
                    reconcilePurchases()
                }
            }
        }
    }

    fun clearStatus() {
        _status.value = null
    }

    fun trackPaywallViewed(source: String) {
        FullscreenAdCoordinator.onPaywallShown()
        conversionTracker.trackPaywallViewed(source)
    }

    fun trackPlanSelected(plan: FormattedPlanDetails) {
        conversionTracker.trackPlanSelected(plan)
    }

    fun openManageSubscription(context: Context) {
        try {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse("https://play.google.com/store/account/subscriptions?package=${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            val fallback = Intent(Intent.ACTION_VIEW).apply {
                data = Uri.parse("https://play.google.com/store/account/subscriptions")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
        }
    }

    fun close() {
        pendingPlanId = null
        pendingActivity = null
        restorePending = false
        billingClient?.endConnection()
        billingClient = null
        scope.coroutineContext.cancel()
    }

    private fun connect() {
        // A second startConnection while connecting is an error in Billing 8; the first callback serves both.
        if (billingClient?.isReady == true || billingClient?.connectionState == BillingClient.ConnectionState.CONNECTING) return
        val client = billingClient ?: BillingClient.newBuilder(appContext)
            .setListener(purchasesUpdatedListener)
            .enablePendingPurchases(
                PendingPurchasesParams.newBuilder()
                    .enableOneTimeProducts()
                    .enablePrepaidPlans()
                    .build()
            )
            .build()
            .also { billingClient = it }

        client.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(result: BillingResult) {
                if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                    connectionRetryCount++
                    diagnosticReporter.onConnectionFailed(
                        responseCode = result.responseCode,
                        debugMessage = result.debugMessage,
                        purchaseFlowActive = pendingPlanId != null
                    )
                    reportStatus(result.debugMessage.ifBlank { "Google Play Billing is unavailable." })
                    // The tap is over: a later silent reconnect must not open the purchase sheet by itself.
                    pendingPlanId = null
                    pendingActivity = null
                    pendingOfferToken = null
                    return
                }

                if (connectionRetryCount > 0) {
                    diagnosticReporter.onConnectionRestored(connectionRetryCount)
                }
                connectionRetryCount = 0

                // Eagerly prefetch localized pricing for all catalog plans
                queryAllProductDetails(client)

                // Authoritatively reconcile owned purchases on connection setup
                val silent = !restorePending
                restorePending = false
                queryOwnedPurchases(client, silent)

                pendingPlanId?.let { planId ->
                    catalog.plan(planId)?.let { plan ->
                        pendingActivity?.let { activity ->
                            launchBillingFlowForPlan(client, plan, activity)
                        }
                    }
                }
            }

            override fun onBillingServiceDisconnected() {
                connectionRetryCount++
                val isPurchaseActive = pendingPlanId != null
                diagnosticReporter.onConnectionLost(
                    failureType = "service_disconnected",
                    retryAttempt = connectionRetryCount,
                    purchaseFlowActive = isPurchaseActive
                )
                reportStatus("Google Play Billing disconnected. Reconnecting…")
                scope.launch {
                    delay(2000L.coerceAtLeast(1000L * connectionRetryCount.coerceAtMost(5)))
                    connect()
                }
            }
        })
    }

    fun refreshPrices() {
        val client = billingClient
        if (client?.isReady == true) {
            queryAllProductDetails(client)
        } else if (client?.connectionState != BillingClient.ConnectionState.CONNECTING) {
            connect()
        }
    }

    private fun queryAllProductDetails(client: BillingClient) {
        val request = ++priceRequest
        _unavailablePlans.value = emptySet()
        val plans = catalog.allPlans
        cachedProductDetails.keys.retainAll(plans.map { it.productId }.toSet())
        updateFormattedPlans()
        plans.groupBy { it.productType }.values.forEach { group ->
            queryPrices(client, group, request, retry = true)
        }
    }

    private fun queryPrices(
        client: BillingClient,
        plans: List<PremiumBillingPlan>,
        request: Int,
        retry: Boolean
    ) {
        val products = plans.distinctBy { it.productId }.map { plan ->
            QueryProductDetailsParams.Product.newBuilder()
                .setProductId(plan.productId)
                .setProductType(plan.productType)
                .build()
        }
        client.queryProductDetailsAsync(
            QueryProductDetailsParams.newBuilder().setProductList(products).build()
        ) { result, response ->
            scope.launch(Dispatchers.Main.immediate) {
                if (request != priceRequest) return@launch
                val success = result.responseCode == BillingClient.BillingResponseCode.OK
                val fetched = response.productDetailsList.associateBy { it.productId }
                val missing = plans.filter { plan ->
                    val details = fetched[plan.productId]
                    if (success && details != null && details.hasPrice()) {
                        cachedProductDetails[plan.productId] = details
                        false
                    } else {
                        if (success) cachedProductDetails.remove(plan.productId)
                        true
                    }
                }
                updateFormattedPlans()
                if (missing.isEmpty()) return@launch
                if (retry && client.isReady) {
                    delay(1500)
                    if (request == priceRequest && client.isReady) {
                        queryPrices(client, missing, request, retry = false)
                    }
                    return@launch
                }
                _unavailablePlans.value += missing.map { it.planId }
                for (plan in missing) {
                    val unfetched = response.unfetchedProductList.firstOrNull { it.productId == plan.productId }
                    val reason = when {
                        !success -> result.debugMessage
                        unfetched != null -> "unfetched status " + unfetched.statusCode
                        else -> "No eligible price returned"
                    }
                    diagnosticReporter.onProductQueryFailed(result.responseCode, "${plan.productId}: $reason")
                }
            }
        }
    }

    private fun ProductDetails.SubscriptionOfferDetails.isEligible() =
        offerToken.isNotBlank() && pricingPhases.pricingPhaseList.lastOrNull()?.formattedPrice?.isNotBlank() == true

    private fun ProductDetails.eligibleOffer() = regularOffer(this)

    private fun ProductDetails.hasPrice() = when (productType) {
        BillingClient.ProductType.SUBS -> eligibleOffer() != null
        else -> !oneTimePurchaseOfferDetails?.formattedPrice.isNullOrBlank()
    }

    private fun updateFormattedPlans() {
        val updated = catalog.allPlans.map { plan ->
            val details = cachedProductDetails[plan.productId]
            if (details != null) {
                when (plan.productType) {
                    BillingClient.ProductType.SUBS -> {
                        val offer = regularOffer(details)
                        val intro = introOffer(details)
                        val pricingPhase = offer?.pricingPhases?.pricingPhaseList?.lastOrNull()
                        val trialPhase = offer?.pricingPhases?.pricingPhaseList?.firstOrNull {
                            it.priceAmountMicros == 0L
                        }
                        val trialText = trialPhase?.let {
                            "Free trial: ${it.billingPeriod}"
                        }
                        FormattedPlanDetails(
                            id = plan.planId,
                            title = plan.defaultTitle,
                            price = pricingPhase?.formattedPrice ?: plan.defaultPrice,
                            note = plan.defaultNote,
                            badge = plan.badge,
                            freeTrialPeriod = trialText,
                            productDetails = details,
                            offerToken = offer?.offerToken,
                            introPrice = intro?.second?.formattedPrice,
                            introOfferToken = intro?.first?.offerToken,
                            introPhase = intro?.second
                        )
                    }
                    BillingClient.ProductType.INAPP -> {
                        val oneTime = details.oneTimePurchaseOfferDetails
                        FormattedPlanDetails(
                            id = plan.planId,
                            title = plan.defaultTitle,
                            price = oneTime?.formattedPrice ?: plan.defaultPrice,
                            note = plan.defaultNote,
                            badge = plan.badge,
                            productDetails = details
                        )
                    }
                    else -> FormattedPlanDetails(
                        id = plan.planId,
                        title = plan.defaultTitle,
                        price = plan.defaultPrice,
                        note = plan.defaultNote,
                        badge = plan.badge
                    )
                }
            } else {
                FormattedPlanDetails(
                    id = plan.planId,
                    title = plan.defaultTitle,
                    price = plan.defaultPrice,
                    note = plan.defaultNote,
                    badge = plan.badge
                )
            }
        }
        _plans.value = updated
    }

    private fun launchBillingFlowForPlan(
        client: BillingClient,
        plan: PremiumBillingPlan,
        activity: Activity
    ) {
        val cached = cachedProductDetails[plan.productId]
        if (cached != null) {
            launchFlowWithDetails(client, plan, cached, activity)
        } else {
            val product = QueryProductDetailsParams.Product.newBuilder()
                .setProductId(plan.productId)
                .setProductType(plan.productType)
                .build()
            client.queryProductDetailsAsync(
                QueryProductDetailsParams.newBuilder().setProductList(listOf(product)).build()
            ) { result, response ->
                if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                    reportStatus(result.debugMessage.ifBlank { "Premium products are unavailable." })
                    return@queryProductDetailsAsync
                }
                val details = response.productDetailsList.firstOrNull()
                if (details == null || !details.hasPrice()) {
                    reportStatus("This premium plan is not available in Google Play yet.")
                    return@queryProductDetailsAsync
                }
                cachedProductDetails[details.productId] = details
                updateFormattedPlans()
                launchFlowWithDetails(client, plan, details, activity)
            }
        }
    }

    private fun launchFlowWithDetails(
        client: BillingClient,
        plan: PremiumBillingPlan,
        details: ProductDetails,
        activity: Activity
    ) {
        val flowProduct = BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(details)

        if (plan.productType == BillingClient.ProductType.SUBS) {
            val offerToken = pendingOfferToken
                ?.takeIf { token -> details.subscriptionOfferDetails.orEmpty().any { it.offerToken == token } }
                ?: regularOffer(details)?.offerToken
            if (offerToken == null) {
                reportStatus("No eligible offer is available for this plan.")
                return
            }
            flowProduct.setOfferToken(offerToken)
        } else {
            details.oneTimePurchaseOfferDetails?.offerToken?.takeIf { it.isNotBlank() }?.let {
                flowProduct.setOfferToken(it)
            }
        }

        FullscreenAdCoordinator.suppressNextAppOpen()
        client.launchBillingFlow(
            activity,
            BillingFlowParams.newBuilder()
                .setProductDetailsParamsList(listOf(flowProduct.build()))
                .build()
        )
        pendingPlanId = null
        pendingActivity = null
        pendingOfferToken = null
    }

    private fun phasesOf(offer: ProductDetails.SubscriptionOfferDetails) = offer.pricingPhases.pricingPhaseList.map {
        PaywallPricing.Phase(it.priceAmountMicros, it.billingPeriod, it.formattedPrice, it.billingCycleCount)
    }

    // The regular paywall never charges an intro price it does not show.
    private fun regularOffer(details: ProductDetails) = details.subscriptionOfferDetails.orEmpty().filter { it.isEligible() }
        .let { offers -> offers.firstOrNull { PaywallPricing.introPhase(phasesOf(it)) == null } ?: offers.firstOrNull() }

    private fun introOffer(details: ProductDetails) = details.subscriptionOfferDetails.orEmpty().filter { it.isEligible() }
        .firstNotNullOfOrNull { offer -> PaywallPricing.introPhase(phasesOf(offer))?.let { offer to it } }

    private fun queryOwnedPurchases(client: BillingClient, silent: Boolean = false) {
        val owned = java.util.Collections.synchronizedList(mutableListOf<Purchase>())
        val types = listOf(BillingClient.ProductType.SUBS, BillingClient.ProductType.INAPP)
        var completedQueries = 0
        var allSuccess = true

        types.forEach { type ->
            client.queryPurchasesAsync(
                QueryPurchasesParams.newBuilder().setProductType(type).build()
            ) { result, purchases ->
                completedQueries++
                if (result.responseCode == BillingClient.BillingResponseCode.OK) {
                    owned += purchases.filter { it.purchaseState == Purchase.PurchaseState.PURCHASED }
                } else {
                    allSuccess = false
                }

                if (completedQueries == types.size) {
                    // One record is kept, so one purchase writes it: Lifetime wins over a subscription still running.
                    val primary = owned.firstOrNull(::isLifetime) ?: owned.firstOrNull()
                    owned.forEach { if (it !== primary) acknowledge(it) }
                    primary?.let { handlePurchase(it, silent, keepLifetime = !allSuccess) }
                    if (primary == null && allSuccess) {
                        scope.launch {
                            preferences.revokeProEntitlement()
                        }
                        if (!silent) reportStatus("No active purchases found for this Google Play account.")
                    } else if (primary != null && !silent) {
                        reportStatus("Purchases restored successfully.")
                    }
                }
            }
        }
    }

    private fun isLifetime(purchase: Purchase): Boolean {
        val productId = purchase.products.firstOrNull().orEmpty()
        return catalog.planByProductId(productId)?.productType == BillingClient.ProductType.INAPP || productId.contains("lifetime")
    }

    /** Failure needs no message: the next reconcile finds the purchase unacknowledged and tries again. */
    private fun acknowledge(purchase: Purchase) {
        if (purchase.isAcknowledged) return
        billingClient?.acknowledgePurchase(
            AcknowledgePurchaseParams.newBuilder().setPurchaseToken(purchase.purchaseToken).build()
        ) { result ->
            if (result.responseCode != BillingClient.BillingResponseCode.OK) {
                android.util.Log.w("PlayBilling", "acknowledge failed code=${result.responseCode}")
            }
        }
    }

    private fun handlePurchase(purchase: Purchase, silent: Boolean = false, newPurchase: Boolean = false, keepLifetime: Boolean = true) {
        when (purchase.purchaseState) {
            Purchase.PurchaseState.PENDING -> {
                val productId = purchase.products.firstOrNull() ?: ""
                val plan = catalog.planByProductId(productId) ?: catalog.plan(pendingPlanId ?: "")
                val planId = plan?.planId ?: pendingPlanId ?: "unknown"
                conversionTracker.trackPurchasePending(planId)
                reportStatus("Payment is pending bank verification. Premium will activate once payment settles.")
                return
            }
            Purchase.PurchaseState.PURCHASED -> {
                // Paid means Pro now; a dropped connection may delay only the acknowledgement.
                persistEntitlement(purchase, silent, newPurchase, keepLifetime)
                acknowledge(purchase)
            }
            else -> Unit
        }
    }

    private fun persistEntitlement(purchase: Purchase, silent: Boolean, newPurchase: Boolean, keepLifetime: Boolean) {
        scope.launch {
            val styleTrial = if (newPurchase) IslandStyleRepository.getInstance(appContext).trial.first() else null
            val productId = purchase.products.firstOrNull() ?: ""
            val plan = catalog.planByProductId(productId) ?: catalog.plan(pendingPlanId ?: "")
            val planId = plan?.planId ?: if (productId.contains("lifetime")) "lifetime" else "weekly"
            val isLifetime = plan?.productType == BillingClient.ProductType.INAPP || planId == "lifetime" || productId.contains("lifetime")
            val isAutoRenewing = purchase.isAutoRenewing
            val purchaseToken = purchase.purchaseToken
            val orderId = purchase.orderId

            preferences.setVerifiedBillingEntitlement(
                planId = planId,
                productId = productId,
                isLifetime = isLifetime,
                purchaseToken = purchaseToken,
                orderId = orderId,
                isAutoRenewing = isAutoRenewing,
                expiresAt = null,
                lastVerifiedAt = System.currentTimeMillis(),
                keepLifetime = keepLifetime
            )

            val formattedPlan = _plans.value.firstOrNull { it.id == planId }
            val wasRecorded = conversionTracker.trackVerifiedPurchase(purchase, formattedPlan)
            if (wasRecorded) {
                val txId = purchase.orderId?.takeIf { it.isNotBlank() } ?: purchase.purchaseToken.takeLast(16)
                preferences.recordTransactionId(txId)
            }
            if (!silent) {
                diagnosticReporter.onPurchaseRecovered(planId)
                reportStatus("Premium is active on this Google Play account.")
            }
            styleTrial?.let { keepTrialStyle(it) }
        }
    }

    // A purchase made during a style trial keeps the tried look; ended first so apply() does not log "cancelled".
    private suspend fun keepTrialStyle(trial: StyleTrial) {
        withTimeoutOrNull(10_000L) { Entitlements.getInstance(appContext).snapshot.first { it.isResolved && it.isActive } }
            ?: return
        val repository = IslandStyleRepository.getInstance(appContext)
        repository.endTrial("converted")
        val doc = trial.document
        repository.apply(doc.global, doc.overrides, doc.activePresetId)
    }

    private fun reportStatus(message: String) {
        _status.value = message
    }

    private fun Context.findActivity(): Activity? {
        var current: Context = this
        while (current is ContextWrapper) {
            if (current is Activity) return current
            current = current.baseContext
        }
        return current as? Activity
    }
}
