package com.blur.notch.notificationbar.data.premium

import java.text.NumberFormat
import java.util.Currency
import java.util.Locale
import kotlin.math.roundToInt

/** Raw Play pricing for one plan; [billingPeriod] is ISO 8601 and null for one-time products. */
data class PlanPricing(
    val priceMicros: Long,
    val currencyCode: String,
    val billingPeriod: String?,
    val trialPeriod: String?
)

object PaywallPricing {

    fun of(plan: FormattedPlanDetails): PlanPricing? {
        val details = plan.productDetails ?: return null
        details.oneTimePurchaseOfferDetails?.let {
            return PlanPricing(it.priceAmountMicros, it.priceCurrencyCode, null, null)
        }
        val offers = details.subscriptionOfferDetails ?: return null
        val offer = offers.firstOrNull { it.offerToken == plan.offerToken } ?: offers.firstOrNull() ?: return null
        val phases = offer.pricingPhases.pricingPhaseList
        val recurring = phases.lastOrNull() ?: return null
        val trial = phases.firstOrNull { it.priceAmountMicros == 0L }
        return PlanPricing(recurring.priceAmountMicros, recurring.priceCurrencyCode, recurring.billingPeriod, trial?.billingPeriod)
    }

    private val periodRegex = Regex("""P(\d+)([DWMY])""")

    private fun parse(iso: String?): Pair<Int, Char>? {
        val match = periodRegex.matchEntire(iso ?: return null) ?: return null
        return match.groupValues[1].toInt() to match.groupValues[2][0]
    }

    fun weeksIn(iso: String?): Double? = parse(iso)?.let { (count, unit) ->
        when (unit) {
            'D' -> count / 7.0
            'W' -> count.toDouble()
            'M' -> count * 52 / 12.0
            else -> count * 52.0
        }
    }?.takeIf { it > 0 }

    fun weeklyMicros(priceMicros: Long, iso: String?): Long? =
        weeksIn(iso)?.let { (priceMicros / it).toLong() }

    /** Saving of [plan] against paying the weekly price for the same span; null when there is none to show. */
    fun savePercent(plan: PlanPricing, weekly: PlanPricing?): Int? {
        if (weekly == null || weekly.currencyCode != plan.currencyCode) return null
        val planWeeks = weeksIn(plan.billingPeriod) ?: return null
        val weeklyRate = weeklyMicros(weekly.priceMicros, weekly.billingPeriod) ?: return null
        val full = weeklyRate * planWeeks
        if (full <= 0) return null
        return ((1 - plan.priceMicros / full) * 100).roundToInt().takeIf { it in 1..99 }
    }

    fun periodLabel(iso: String?): String? = parse(iso)?.let { (count, unit) ->
        val word = when (unit) {
            'D' -> "day"
            'W' -> "week"
            'M' -> "month"
            else -> "year"
        }
        if (count == 1) word else "$count ${word}s"
    }

    fun trialLabel(iso: String?): String? = parse(iso)?.let { (count, unit) ->
        when (unit) {
            'D' -> plural(count, "day")
            'W' -> plural(count * 7, "day")
            'M' -> plural(count, "month")
            else -> plural(count, "year")
        }
    }

    fun formatMicros(micros: Long, currencyCode: String, locale: Locale = Locale.getDefault()): String =
        NumberFormat.getCurrencyInstance(locale).apply {
            currency = Currency.getInstance(currencyCode)
        }.format(micros / 1_000_000.0)

    private fun plural(count: Int, word: String) = "$count $word${if (count == 1) "" else "s"}"
}
