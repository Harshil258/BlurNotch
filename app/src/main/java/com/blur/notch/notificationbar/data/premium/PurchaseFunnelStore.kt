package com.blur.notch.notificationbar.data.premium

import android.content.Context
import java.time.LocalDate

/** Remembers the welcome gift and which calendar day already showed a funnel. */
class PurchaseFunnelStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun welcomeSeen(): Boolean = preferences.getBoolean(KEY_WELCOME, false)

    fun lastShownDay(): String? = preferences.getString(KEY_DAY, null)

    fun exitOfferShownOn(day: LocalDate): Boolean = preferences.getString(KEY_EXIT_OFFER_DAY, null) == day.toString()

    fun markExitOfferShown(day: LocalDate) {
        preferences.edit().putString(KEY_EXIT_OFFER_DAY, day.toString()).apply()
    }

    fun markShown(day: LocalDate, funnel: PurchaseFunnel) {
        preferences.edit()
            .putString(KEY_DAY, day.toString())
            .putString(KEY_ID, funnel.id.name)
            .apply {
                if (funnel.id == PurchaseFunnelId.Welcome) putBoolean(KEY_WELCOME, true)
            }
            .apply()
    }

    private companion object {
        const val FILE = "blurnotch_purchase_funnels"
        const val KEY_WELCOME = "welcome_seen"
        const val KEY_DAY = "last_shown_day"
        const val KEY_ID = "last_shown_id"
        const val KEY_EXIT_OFFER_DAY = "exit_offer_day"
    }
}
