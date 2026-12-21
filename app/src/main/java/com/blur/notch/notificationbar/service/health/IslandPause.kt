package com.blur.notch.notificationbar.service.health

import android.content.ComponentName
import android.content.Context
import android.service.quicksettings.TileService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// User pause (QS tile / Island tab): hides the island everywhere; separate from the ref-counted paywall hold.
object IslandPause {
    private const val PREFS = "island_pause"
    private const val KEY_PAUSED = "paused"

    private val _paused = MutableStateFlow(false)
    @Volatile private var loaded = false

    fun paused(context: Context): StateFlow<Boolean> {
        if (!loaded) synchronized(this) {
            if (!loaded) {
                _paused.value = prefs(context).getBoolean(KEY_PAUSED, false)
                loaded = true
            }
        }
        return _paused.asStateFlow()
    }

    fun isPaused(context: Context): Boolean = paused(context).value

    /** P1-7 "Hide for now": hidden in memory only, back at the next screen-off ([endHideForNow]); never persisted. */
    @Volatile private var hiddenForNow = false

    fun hideForNow(context: Context) {
        paused(context)
        hiddenForNow = true
        _paused.value = true
    }

    fun endHideForNow(context: Context) {
        if (!hiddenForNow) return
        hiddenForNow = false
        _paused.value = prefs(context).getBoolean(KEY_PAUSED, false)
    }

    fun set(context: Context, paused: Boolean) {
        paused(context)
        hiddenForNow = false
        prefs(context).edit().putBoolean(KEY_PAUSED, paused).apply()
        _paused.value = paused
        runCatching {
            TileService.requestListeningState(context, ComponentName(context, IslandPauseTileService::class.java))
        }
    }

    fun toggle(context: Context) = set(context, !isPaused(context))

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
