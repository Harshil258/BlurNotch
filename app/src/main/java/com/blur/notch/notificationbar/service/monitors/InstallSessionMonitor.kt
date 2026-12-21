package com.blur.notch.notificationbar.service.monitors

import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.data.liveactivity.NotificationLiveActivityMapper
import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.data.model.LiveActivityKind
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.service.IslandStateManager
import android.content.Context
import android.content.pm.PackageInstaller
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * App-install progress from PackageInstaller sessions we can see (package visibility applies).
 * Play Store sessions are skipped: its own progress notification already maps to the same island.
 */
class InstallSessionMonitor(context: Context, private val scope: CoroutineScope) {
    private val appContext = context.applicationContext
    private val installer = appContext.packageManager.packageInstaller
    private val preferences = AuroraPreferences(appContext)
    private val labels = mutableMapOf<Int, String>()
    private var started = false

    private val callback = object : PackageInstaller.SessionCallback() {
        override fun onCreated(sessionId: Int) = Unit
        override fun onBadgingChanged(sessionId: Int) = Unit
        override fun onActiveChanged(sessionId: Int, active: Boolean) = Unit
        override fun onProgressChanged(sessionId: Int, progress: Float) {
            val info = runCatching { installer.getSessionInfo(sessionId) }.getOrNull() ?: return
            if (info.installerPackageName == PLAY_STORE) return
            val label = info.appLabel?.toString()?.ifBlank { null } ?: info.appPackageName ?: return
            labels[sessionId] = label
            // D-109: the installer (another store) is the source, so its progress steps aside while that store is in front.
            post(sessionId, label, progress.coerceIn(0f, 0.99f), com.blur.notch.notificationbar.ui.localization.AppLocaleContext.wrap(appContext).getString(R.string.island_value_installing), info.installerPackageName)
        }

        override fun onFinished(sessionId: Int, success: Boolean) {
            val label = labels.remove(sessionId) ?: return
            // Done at 100 % lingers 2 s (lingerMillis); a failure just clears.
            if (success) post(sessionId, label, 1f, com.blur.notch.notificationbar.ui.localization.AppLocaleContext.wrap(appContext).getString(R.string.island_value_installed))
            else IslandStateManager.clearLiveActivity(id(sessionId))
        }
    }

    fun start() {
        if (started) return
        started = true
        installer.registerSessionCallback(callback, Handler(Looper.getMainLooper()))
    }

    fun close() {
        if (!started) return
        started = false
        installer.unregisterSessionCallback(callback)
        labels.keys.forEach { IslandStateManager.clearLiveActivity(id(it)) }
        labels.clear()
    }

    private fun post(sessionId: Int, label: String, progress: Float, status: String, installer: String? = null) {
        scope.launch {
            if (!preferences.liveActivityAlertSettings.first().transfers) return@launch
            IslandStateManager.postLiveActivity(
                LiveActivityInfo(
                    id = id(sessionId),
                    kind = LiveActivityKind.DOWNLOAD,
                    title = label,
                    subtitle = status,
                    progress = progress,
                    sourceStyle = NotificationLiveActivityMapper.TRANSFER_INSTALL,
                    sourcePackage = installer,
                    isLiveSource = true
                )
            )
        }
    }

    private fun id(sessionId: Int) = "install-session-$sessionId"

    private companion object {
        const val PLAY_STORE = "com.android.vending"
    }
}
