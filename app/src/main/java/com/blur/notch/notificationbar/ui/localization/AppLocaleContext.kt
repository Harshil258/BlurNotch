package com.blur.notch.notificationbar.ui.localization

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.StringRes
import com.blur.notch.notificationbar.data.model.AppLanguages
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import kotlinx.coroutines.flow.first
import java.util.Locale

/**
 * The in-app language (Settings → Language) for surfaces outside MainActivity: the overlay
 * service, its monitors and NotificationReplyActivity. They would otherwise follow the system
 * locale. [code] is kept current by IslandOverlayService from the language preference.
 */
object AppLocaleContext {
    @Volatile private var cached: String? = null
    @Volatile private var app: Context? = null

    var code: String
        get() = cached ?: "en"
        set(value) { cached = value }

    fun init(context: Context) { app = context.applicationContext }

    /** [base] re-configured with the chosen app locale and the fixed text size (keeps the rest of [config]). */
    fun wrap(base: Context, code: String = cached ?: load(base), config: Configuration = base.resources.configuration): Context {
        val localized = Configuration(config)
        localized.setLocale(Locale.forLanguageTag(AppLanguages.localeTag(AppLanguages.effectiveCode(code))))
        localized.fontScale = 1f
        return base.createConfigurationContext(localized)
    }

    // ponytail: one blocking DataStore read when an activity starts before the overlay service has set [code].
    private fun load(base: Context): String = runCatching {
        kotlinx.coroutines.runBlocking { AuroraPreferences(base.applicationContext ?: base).languageCode.first() }
    }.getOrDefault("en").also { cached = it }

    /** App-locale string for callers without a Context (e.g. IslandStateManager); null before [init]. */
    fun string(@StringRes id: Int, vararg args: Any): String? =
        app?.let { wrap(it).getString(id, *args) }
}
