package com.blur.notch.notificationbar.data.premium

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.MonthDay

/**
 * One purchase surface at a time, in the same order as the reference offer router:
 * an unseen welcome gift, then the holiday whose window contains today, then Sunday,
 * Friday, then the exclusive fallback. Prices stay on the Play product. This catalog
 * does not invent a discount percent.
 */
enum class PurchaseFunnelId {
    Welcome,
    NewYear,
    MakarSankranti,
    RepublicDay,
    Valentine,
    PresidentsDay,
    LunarNewYear,
    Holi,
    Patrick,
    EidFitr,
    Ascension,
    EidAdha,
    Muharram,
    IndiaIndependence,
    IndonesiaIndependence,
    RakshaBandhan,
    Janmashtami,
    BrazilIndependence,
    Christmas,
    SuperSunday,
    SuperFriday,
    Exclusive
}

data class PurchaseFunnel(
    val id: PurchaseFunnelId,
    val title: String,
    val message: String,
    val planId: String = "lifetime",
    val requiresReveal: Boolean = false
)

object PurchaseFunnelCatalog {

    fun select(today: LocalDate, welcomeSeen: Boolean): PurchaseFunnel {
        if (!welcomeSeen) return welcome
        holiday(today)?.let { return it }
        return when (today.dayOfWeek) {
            DayOfWeek.SUNDAY -> sunday
            DayOfWeek.FRIDAY -> friday
            else -> exclusive
        }
    }

    private fun holiday(today: LocalDate): PurchaseFunnel? {
        val monthDay = MonthDay.from(today)
        fixed.firstOrNull { it.monthDay == monthDay }?.funnel?.let { return it }
        return movable[today]
    }

    private data class FixedHoliday(val monthDay: MonthDay, val funnel: PurchaseFunnel)

    private val welcome = PurchaseFunnel(
        id = PurchaseFunnelId.Welcome,
        title = "Welcome gift",
        message = "Your first lifetime plan is ready. Google Play shows the price before you pay."
    )

    private val exclusive = PurchaseFunnel(
        id = PurchaseFunnelId.Exclusive,
        title = "Exclusive lifetime plan",
        message = "No holiday offer is open today. You can still buy lifetime access at the Play price."
    )

    private val sunday = PurchaseFunnel(
        id = PurchaseFunnelId.SuperSunday,
        title = "Sunday lifetime plan",
        message = "Sunday opens the lifetime plan. The charge is the price shown by Google Play."
    )

    private val friday = PurchaseFunnel(
        id = PurchaseFunnelId.SuperFriday,
        title = "Friday reveal",
        message = "Reveal Friday's lifetime plan, then continue in Google Play.",
        requiresReveal = true
    )

    private fun offer(id: PurchaseFunnelId, title: String) = PurchaseFunnel(
        id = id,
        title = title,
        message = "This plan is open today. Google Play shows the price before you confirm."
    )

    private val fixed = listOf(
        FixedHoliday(MonthDay.of(1, 1), offer(PurchaseFunnelId.NewYear, "New Year plan")),
        FixedHoliday(MonthDay.of(1, 14), offer(PurchaseFunnelId.MakarSankranti, "January lifetime plan")),
        FixedHoliday(MonthDay.of(1, 26), offer(PurchaseFunnelId.RepublicDay, "Republic Day plan")),
        FixedHoliday(MonthDay.of(2, 14), offer(PurchaseFunnelId.Valentine, "Valentine plan")),
        FixedHoliday(MonthDay.of(2, 16), offer(PurchaseFunnelId.PresidentsDay, "Presidents Day plan")),
        FixedHoliday(MonthDay.of(3, 17), offer(PurchaseFunnelId.Patrick, "March lifetime plan")),
        FixedHoliday(MonthDay.of(8, 15), offer(PurchaseFunnelId.IndiaIndependence, "Independence Day plan")),
        FixedHoliday(MonthDay.of(8, 17), offer(PurchaseFunnelId.IndonesiaIndependence, "August lifetime plan")),
        FixedHoliday(MonthDay.of(9, 7), offer(PurchaseFunnelId.BrazilIndependence, "September lifetime plan")),
        FixedHoliday(MonthDay.of(12, 25), offer(PurchaseFunnelId.Christmas, "Christmas plan"))
    )

    /** Dates that move by year. 2026 only; other years fall through to Sunday, Friday, or exclusive. */
    private val movable = mapOf(
        LocalDate.of(2026, 2, 17) to offer(PurchaseFunnelId.LunarNewYear, "Lunar New Year plan"),
        LocalDate.of(2026, 3, 4) to offer(PurchaseFunnelId.Holi, "Holi plan"),
        LocalDate.of(2026, 3, 20) to offer(PurchaseFunnelId.EidFitr, "Eid plan"),
        LocalDate.of(2026, 5, 14) to offer(PurchaseFunnelId.Ascension, "Ascension plan"),
        LocalDate.of(2026, 5, 27) to offer(PurchaseFunnelId.EidAdha, "Eid plan"),
        LocalDate.of(2026, 6, 16) to offer(PurchaseFunnelId.Muharram, "Muharram plan"),
        LocalDate.of(2026, 8, 28) to offer(PurchaseFunnelId.RakshaBandhan, "Raksha Bandhan plan"),
        LocalDate.of(2026, 9, 4) to offer(PurchaseFunnelId.Janmashtami, "Janmashtami plan")
    )
}
