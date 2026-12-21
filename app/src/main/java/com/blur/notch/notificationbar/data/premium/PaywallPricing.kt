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

    fun monthsIn(iso: String?): Double? = weeksIn(iso)?.let { it * 12 / 52.0 }

    /** "≈ ₹125 / month" for plans longer than a month (secondary line only; the billed total leads, P2). */
    fun perMonthLabel(pricing: PlanPricing, locale: Locale = Locale.getDefault()): String? {
        val months = monthsIn(pricing.billingPeriod)?.takeIf { it > 1.0 } ?: return null
        return "≈ ${formatMicros((pricing.priceMicros / months).toLong(), pricing.currencyCode, locale)} / month"
    }

    /** The actual charge first: "Billed ₹1,499 every year" / "₹2,499 once". */
    fun billedLabel(price: String, pricing: PlanPricing): String = when (val period = periodLabel(pricing.billingPeriod)) {
        null -> "$price once · nothing renews"
        else -> "Billed $price every $period"
    }

    /** One-screen terms (P1): charge, cadence, trial end date, renewal and the cancel path. */
    fun disclosure(price: String, pricing: PlanPricing?, nowMillis: Long, locale: Locale = Locale.getDefault(), intro: Phase? = null): String {
        if (pricing == null) return "Prices and payment are handled by Google Play."
        val period = periodLabel(pricing.billingPeriod) ?: return "One payment of $price. Nothing renews."
        val trialDays = trialDays(pricing.trialPeriod)
        val renew = "Renews automatically until you cancel in Google Play, at least 24 h before renewal."
        if (intro != null) {
            // Play policy: intro price, how long it lasts, then the renewal price/period, before purchase.
            val each = periodLabel(intro.billingPeriod) ?: period
            val span = if (intro.cycles <= 1) "the first $each" else "the first ${plural(intro.cycles, "billing period")} ($each each)"
            return "Introductory offer: ${intro.formattedPrice} for $span, then $price per $period. $renew"
        }
        if (trialDays == null) return "$price per $period. $renew"
        val firstCharge = java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM, locale)
            .format(java.util.Date(nowMillis + trialDays * 86_400_000L))
        return "Free for ${plural(trialDays, "day")}, then $price per $period from $firstCharge. $renew"
    }

    fun trialDays(iso: String?): Int? = parse(iso)?.let { (count, unit) ->
        when (unit) {
            'D' -> count
            'W' -> count * 7
            'M' -> count * 30
            else -> count * 365
        }
    }

    /** A paid intro phase cheaper than the recurring one (D-104 Day-14 offer); read from Play, never hardcoded. */
    data class Phase(val priceMicros: Long, val billingPeriod: String, val formattedPrice: String, val cycles: Int = 1)

    fun introPhase(phases: List<Phase>): Phase? {
        val recurring = phases.lastOrNull() ?: return null
        return phases.dropLast(1).firstOrNull { it.priceMicros in 1 until recurring.priceMicros }
    }

    private fun plural(count: Int, word: String) = "$count $word${if (count == 1) "" else "s"}"
}
