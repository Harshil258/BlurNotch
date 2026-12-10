package com.blur.notch.notificationbar.data.premium

import com.blur.notch.notificationbar.data.release.ReleaseRuntimeConfig

/** Plan order, visibility and copy shared by every paywall surface (D-88: Lifetime hero, weekly off by default). */
object PaywallPlans {
    const val LIFETIME = "lifetime"
    const val YEARLY = "yearly"
    const val MONTHLY = "monthly"
    const val WEEKLY = "weekly"

    private val order = listOf(LIFETIME, YEARLY, MONTHLY, WEEKLY)
    val primaryIds = setOf(LIFETIME, YEARLY)

    fun isEnabled(planId: String, config: ReleaseRuntimeConfig): Boolean = when (planId) {
        WEEKLY -> config.premiumWeeklyEnabled
        MONTHLY -> config.premiumMonthlyEnabled
        YEARLY -> config.premiumYearlyEnabled
        LIFETIME -> config.premiumLifetimeEnabled
        else -> true
    }

    fun visible(plans: List<FormattedPlanDetails>, config: ReleaseRuntimeConfig): List<FormattedPlanDetails> =
        plans.filter { isEnabled(it.id, config) }.sortedBy { order.indexOf(it.id).let { i -> if (i < 0) order.size else i } }

    fun defaultSelection(visible: List<FormattedPlanDetails>): FormattedPlanDetails? =
        visible.firstOrNull { it.id == LIFETIME } ?: visible.firstOrNull { it.id == YEARLY } ?: visible.firstOrNull()

    /** Yearly saving against the cheapest shorter plan the user can see; null when none applies. */
    fun yearlySavePercent(pricing: Map<String, PlanPricing?>): Int? {
        val yearly = pricing[YEARLY] ?: return null
        return PaywallPricing.savePercent(yearly, pricing[MONTHLY]) ?: PaywallPricing.savePercent(yearly, pricing[WEEKLY])
    }

    fun badge(planId: String, pricing: Map<String, PlanPricing?>): String? = when (planId) {
        LIFETIME -> "Best value · Pay once"
        YEARLY -> yearlySavePercent(pricing)?.let { "Save $it%" }
        else -> null
    }

    fun ctaLabel(plan: FormattedPlanDetails?, pricing: PlanPricing?): String = when {
        plan == null || pricing == null -> "Continue"
        pricing.billingPeriod == null -> "Pay once, keep Pro forever"
        pricing.trialPeriod != null -> "Start free trial"
        else -> "Subscribe ${plan.title.lowercase()}"
    }
}
