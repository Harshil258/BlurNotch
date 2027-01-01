package com.blur.notch.notificationbar.data.release

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.google.android.gms.tasks.Task
import com.google.firebase.FirebaseApp
import com.google.firebase.remoteconfig.ConfigUpdate
import com.google.firebase.remoteconfig.ConfigUpdateListener
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.FirebaseRemoteConfigException
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Production-grade Firebase Remote Config provider matching reference project architecture.
 * Fetches "adsdetailsnew", "premium_config", and "engagement_config" parameters with an
 * 8-second caller wait, local SharedPreferences cache fallback, background completion apply,
 * and a real-time config update listener so updates propagate live without restarting.
 */
class FirebaseRemoteConfigRuntimeProvider(
    private val context: Context,
    private val isDebug: Boolean,
    initial: ReleaseRuntimeConfig = ReleaseRuntimeConfig(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.IO
) : ReleaseRuntimeConfigProvider {

    companion object {
        private const val TAG = "RemoteConfigManager"
        const val PARAM_ADS_DETAILS = "adsdetailsnew"
        const val PARAM_PREMIUM_CONFIG = "premium_config"
        const val PARAM_ENGAGEMENT_CONFIG = "engagement_config"
        private const val PREFS_CACHE = "aurora_remote_config_cache"
        private const val KEY_CACHED_ADS_JSON = "cached_ads_details_json"
        private const val KEY_CACHED_PREMIUM_JSON = "cached_premium_config_json"
        private const val KEY_CACHED_ENGAGEMENT_JSON = "cached_engagement_config_json"
        private const val KEY_LAST_FETCH_TIME = "last_fetch_timestamp"
        private const val FETCH_TIMEOUT_MS = 8_000L
        private const val SDK_FETCH_TIMEOUT_SECONDS = 15L
    }

    private val preferences: SharedPreferences =
        context.getSharedPreferences(PREFS_CACHE, Context.MODE_PRIVATE)
    private val stateLock = Any()

    private val snapshot = MutableStateFlow(loadCachedOrDefault(initial))
    override val config: StateFlow<ReleaseRuntimeConfig> = snapshot.asStateFlow()

    private val _lastRefreshError = MutableStateFlow<String?>(null)
    override val lastRefreshError: StateFlow<String?> = _lastRefreshError.asStateFlow()

    @Volatile
    private var configSettingsApplied = false

    @Volatile
    private var configUpdateListenerRegistered = false

    @Volatile
    private var activeFetchTask: Task<Boolean>? = null

    private val remoteConfig: FirebaseRemoteConfig? by lazy {
        try {
            if (FirebaseApp.getApps(context).isEmpty()) {
                Log.w(TAG, "FirebaseApp is not initialized; Remote Config disabled")
                null
            } else {
                FirebaseRemoteConfig.getInstance()
            }
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to initialize FirebaseRemoteConfig: ${e.message}", e)
            null
        }
    }

    override fun hasCachedConfig(): Boolean =
        !preferences.getString(KEY_CACHED_ADS_JSON, null).isNullOrBlank()

    override suspend fun refresh(): Unit = withContext(dispatcher) {
        val rc = remoteConfig ?: run {
            _lastRefreshError.value = "Firebase Remote Config is not initialized"
            return@withContext
        }

        try {
            registerConfigUpdateListenerIfNeeded(rc)

            if (!configSettingsApplied) {
                val settings = FirebaseRemoteConfigSettings.Builder()
                    .setMinimumFetchIntervalInSeconds(if (isDebug) 0L else 3600L)
                    .setFetchTimeoutInSeconds(SDK_FETCH_TIMEOUT_SECONDS)
                    .build()
                val applied = withTimeoutOrNull(FETCH_TIMEOUT_MS) {
                    rc.setConfigSettingsAsync(settings).await()
                    true
                }
                if (applied == true) {
                    configSettingsApplied = true
                }
            }

            // Share a single in-flight fetch across MainActivity and MainContainerScreen.
            val fetchTask = synchronized(stateLock) {
                activeFetchTask ?: rc.fetchAndActivate().also { task ->
                    activeFetchTask = task
                    task.addOnCompleteListener { completed ->
                        synchronized(stateLock) {
                            if (activeFetchTask === task) activeFetchTask = null
                        }
                        if (completed.isSuccessful) {
                            // Runs even after the 8s caller timeout so late responses update live.
                            applyActivatedValues(rc, source = "fetch")
                        } else {
                            val error = completed.exception
                            Log.w(TAG, "Remote config fetch completed with error: ${error?.message}")
                            _lastRefreshError.value = error?.message ?: "Remote config fetch failed"
                        }
                    }
                }
            }

            val fetchSuccess = withTimeoutOrNull(FETCH_TIMEOUT_MS) {
                fetchTask.await()
            }

            if (fetchSuccess == true || fetchSuccess == false) {
                applyActivatedValues(rc, source = "fetch_await")
            } else {
                // Still read whatever Firebase has already activated on disk while the fetch finishes in background.
                val appliedDisk = applyActivatedValues(rc, source = "timeout_activated")
                Log.w(
                    TAG,
                    "Remote config fetch timed out after ${FETCH_TIMEOUT_MS}ms; appliedActivated=$appliedDisk, waiting for background completion"
                )
                _lastRefreshError.value = "Remote config fetch timed out"
            }
        } catch (e: Throwable) {
            Log.e(TAG, "Remote config fetch failed: ${e.message}", e)
            _lastRefreshError.value = e.message ?: "Remote config fetch failed"
            applyActivatedValues(rc, source = "error_activated")
        }
    }

    private fun registerConfigUpdateListenerIfNeeded(rc: FirebaseRemoteConfig) {
        synchronized(stateLock) {
            if (configUpdateListenerRegistered) return
            configUpdateListenerRegistered = true
        }
        runCatching {
            rc.addOnConfigUpdateListener(object : ConfigUpdateListener {
                override fun onUpdate(configUpdate: ConfigUpdate) {
                    rc.activate().addOnCompleteListener { task ->
                        if (task.isSuccessful) {
                            applyActivatedValues(rc, source = "realtime_update")
                        }
                    }
                }

                override fun onError(error: FirebaseRemoteConfigException) {
                    Log.w(TAG, "Realtime config update error: ${error.message}")
                }
            })
        }.onFailure { error ->
            synchronized(stateLock) { configUpdateListenerRegistered = false }
            Log.w(TAG, "Failed to register realtime config update listener: ${error.message}")
        }
    }

    private fun applyActivatedValues(rc: FirebaseRemoteConfig, source: String): Boolean = synchronized(stateLock) {
        val adsDetailsJson = runCatching { rc.getString(PARAM_ADS_DETAILS) }.getOrDefault("")
        val premiumConfigJson = runCatching { rc.getString(PARAM_PREMIUM_CONFIG) }.getOrDefault("")
        val engagementJson = runCatching { rc.getString(PARAM_ENGAGEMENT_CONFIG) }.getOrDefault("")

        if (adsDetailsJson.isBlank() && premiumConfigJson.isBlank() && engagementJson.isBlank()) {
            return@synchronized false
        }

        // Start adsTestMode from isDebug so release builds always follow Remote Config false/true live.
        var current = snapshot.value.copy(adsTestMode = isDebug)
        var updated = false

        if (adsDetailsJson.isNotBlank()) {
            runCatching {
                ReleaseRuntimeConfigDecoder.decode(adsDetailsJson, current)
            }.onSuccess { decoded ->
                current = if (isDebug) decoded.copy(adsTestMode = true) else decoded
                saveCachedJson(KEY_CACHED_ADS_JSON, adsDetailsJson)
                updated = true
            }.onFailure { error ->
                Log.e(TAG, "Error decoding adsdetailsnew JSON", error)
            }
        }

        if (premiumConfigJson.isNotBlank()) {
            runCatching {
                ReleaseRuntimeConfigDecoder.decode(premiumConfigJson, current)
            }.onSuccess { decoded ->
                current = if (isDebug) decoded.copy(adsTestMode = true) else decoded
                saveCachedJson(KEY_CACHED_PREMIUM_JSON, premiumConfigJson)
                updated = true
            }.onFailure { error ->
                Log.e(TAG, "Error decoding premium_config JSON", error)
            }
        }

        if (engagementJson.isNotBlank()) {
            current = current.copy(engagementConfigJson = engagementJson)
            saveCachedJson(KEY_CACHED_ENGAGEMENT_JSON, engagementJson)
            updated = true
        }

        if (updated) {
            snapshot.value = current
            _lastRefreshError.value = null
            Log.d(
                TAG,
                "Remote config applied ($source): adsEnabled=${current.adsEnabled}, adsTestMode=${current.adsTestMode}, " +
                    "graceSessions=${current.adsGraceSessions}, graceHours=${current.adsGraceHours}"
            )
        }
        updated
    }

    private fun loadCachedOrDefault(fallback: ReleaseRuntimeConfig): ReleaseRuntimeConfig {
        val base = listOf(KEY_CACHED_ADS_JSON, KEY_CACHED_PREMIUM_JSON).fold(fallback) { current, key ->
            val cached = preferences.getString(key, null)
            if (cached.isNullOrBlank()) current
            else runCatching { ReleaseRuntimeConfigDecoder.decode(cached, current) }
                .onFailure { Log.w(TAG, "Failed to decode cached $key, keeping defaults", it) }
                .getOrDefault(current)
        }
        val pinned = if (isDebug) base.copy(adsTestMode = true) else base
        val cachedEngagement = preferences.getString(KEY_CACHED_ENGAGEMENT_JSON, null).orEmpty()
        return if (cachedEngagement.isNotBlank()) pinned.copy(engagementConfigJson = cachedEngagement) else pinned
    }

    private fun saveCachedJson(key: String, json: String) {
        preferences.edit()
            .putString(key, json)
            .putLong(KEY_LAST_FETCH_TIME, System.currentTimeMillis())
            .apply()
    }
}
