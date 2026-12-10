package com.blur.notch.notificationbar.service

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.text.TextUtils
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import com.blur.notch.notificationbar.data.premium.FullscreenAdCoordinator

object PermissionUtils {

    const val ACTION_PERMISSIONS_CHANGED = "com.blur.notch.notificationbar.ACTION_PERMISSIONS_CHANGED"
    private const val TAG = "PermissionUtils"

    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        val expectedComponentName = ComponentName(context, IslandOverlayService::class.java)
        val enabledServicesSetting = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val colonSplitter = TextUtils.SimpleStringSplitter(':')
        colonSplitter.setString(enabledServicesSetting)

        while (colonSplitter.hasNext()) {
            val componentNameString = colonSplitter.next()
            val enabledComponent = ComponentName.unflattenFromString(componentNameString)
            if (enabledComponent != null && enabledComponent == expectedComponentName) {
                return true
            }
        }
        return false
    }

    /**
     * Checks if accessibility permission is granted AND the service is actively
     * connected in runtime. Detects cases where permission is toggled on in settings
     * but Android has killed or frozen the service.
     */
    fun isAccessibilityServiceWorking(context: Context): Boolean {
        return isAccessibilityServiceEnabled(context) && IslandOverlayService.isServiceActuallyConnected
    }

    /**
     * Checks if the notification listener service is enabled via NotificationManagerCompat,
     * Settings.Secure fallback, or active service instance connection.
     */
    fun isNotificationListenerEnabled(context: Context): Boolean {
        // Method 1: NotificationManagerCompat (primary)
        val expected = ComponentName(context, IslandNotificationListener::class.java)
        val listeners = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
        return listeners?.split(':')?.any {
            ComponentName.unflattenFromString(it) == expected
        } == true
    }

    /**
     * Checks if notification listener is both enabled and actively running.
     */
    fun isNotificationListenerWorking(context: Context): Boolean {
        return isNotificationListenerEnabled(context) && IslandNotificationListener.instance != null
    }

    fun isBatteryOptimizationIgnored(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val powerManager = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            return powerManager?.isIgnoringBatteryOptimizations(context.packageName) == true
        }
        return true
    }

    fun areCorePermissionsGranted(context: Context): Boolean {
        return isAccessibilityServiceEnabled(context) && isNotificationListenerEnabled(context)
    }

    fun hasRuntime(context: Context, permission: String): Boolean =
        androidx.core.content.ContextCompat.checkSelfPermission(context, permission) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED

    val phonePermissions: List<String> = buildList {
        add(android.Manifest.permission.READ_PHONE_STATE)
        add(android.Manifest.permission.CALL_PHONE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) add(android.Manifest.permission.ANSWER_PHONE_CALLS)
    }

    fun isPhoneGranted(context: Context): Boolean = phonePermissions.all { hasRuntime(context, it) }

    fun isContactsGranted(context: Context): Boolean = hasRuntime(context, android.Manifest.permission.READ_CONTACTS)

    fun isPostNotificationsGranted(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            hasRuntime(context, android.Manifest.permission.POST_NOTIFICATIONS)

    fun canDrawOverlays(context: Context): Boolean = Settings.canDrawOverlays(context)

    // MIUI/HyperOS often keeps reporting "optimized" after the user allows it; one visit counts there.
    fun isBatteryRequirementMet(context: Context): Boolean =
        isBatteryOptimizationIgnored(context) ||
            (AutoStartManager.getOemName() == "MIUI / HyperOS" && setupPrefs(context).getBoolean(KEY_BATTERY_PROMPTED, false))

    fun markBatteryPrompted(context: Context) {
        setupPrefs(context).edit().putBoolean(KEY_BATTERY_PROMPTED, true).apply()
    }

    // Our own trip to system Settings must not come back to an app-open ad.
    private fun leavingForSettings() = FullscreenAdCoordinator.suppressNextAppOpen()

    fun openOverlaySettings(context: Context) =
        openSpecialAccess(context, Settings.ACTION_MANAGE_OVERLAY_PERMISSION, withPackage = true)

    fun openAppDetails(context: Context) {
        leavingForSettings()
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }
    }

    fun openSpecialAccess(context: Context, action: String, withPackage: Boolean) {
        leavingForSettings()
        val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (withPackage) intent.data = Uri.parse("package:${context.packageName}")
        runCatching { context.startActivity(intent) }.onFailure { openAppDetails(context) }
    }

    private const val KEY_BATTERY_PROMPTED = "battery_prompted"
    private fun setupPrefs(context: Context) =
        context.applicationContext.getSharedPreferences("permission_setup", Context.MODE_PRIVATE)

    fun sendPermissionsChangedBroadcast(context: Context) {
        val intent = Intent(ACTION_PERMISSIONS_CHANGED).apply {
            setPackage(context.packageName)
        }
        context.sendBroadcast(intent)
        Log.d(TAG, "Sent ACTION_PERMISSIONS_CHANGED broadcast")
    }

    @Volatile
    var isAwaitingAccessibilityReturn: Boolean = false

    @Volatile
    var isAwaitingNotificationReturn: Boolean = false

    /**
     * Direct navigation to the app's accessibility service entry in system settings,
     * attempting Samsung's dedicated service activity first, and adding fragment arguments.
     */
    fun openAccessibilitySettings(context: Context, startMonitoring: (() -> Unit)? = null) {
        isAwaitingAccessibilityReturn = true
        leavingForSettings()
        startMonitoring?.invoke()
        val showArgs = "${context.packageName}/${IslandOverlayService::class.java.name}"
        val extraFragmentKey = ":settings:fragment_args_key"
        val extraShowFragmentArgs = ":settings:show_fragment_args"

        val bundle = Bundle().apply {
            putString(extraFragmentKey, showArgs)
        }

        val samsungIntent = Intent("com.samsung.accessibility.installed_service").apply {
            putExtra(extraFragmentKey, showArgs)
            putExtra(extraShowFragmentArgs, bundle)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        if (samsungIntent.resolveActivity(context.packageManager) != null) {
            try {
                context.startActivity(samsungIntent)
                return
            } catch (e: Exception) {
                Log.w(TAG, "Failed to launch Samsung accessibility intent", e)
            }
        }

        val standardIntent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            putExtra(extraFragmentKey, showArgs)
            putExtra(extraShowFragmentArgs, bundle)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            context.startActivity(standardIntent)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to launch standard accessibility settings with args", e)
            val fallbackIntent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(fallbackIntent)
            } catch (e2: Exception) {
                Log.e(TAG, "Failed to launch accessibility fallback settings", e2)
            }
        }
    }

    /**
     * Direct navigation to notification listener settings with fragment arguments
     * pointing to our listener service.
     */
    fun openNotificationListenerSettings(context: Context, startMonitoring: (() -> Unit)? = null) {
        isAwaitingNotificationReturn = true
        leavingForSettings()
        startMonitoring?.invoke()
        val showArgs = "${context.packageName}/${IslandNotificationListener::class.java.name}"
        val extraFragmentKey = ":settings:fragment_args_key"
        val extraShowFragmentArgs = ":settings:show_fragment_args"

        val bundle = Bundle().apply {
            putString(extraFragmentKey, showArgs)
        }

        val intent = Intent("android.settings.ACTION_NOTIFICATION_LISTENER_SETTINGS").apply {
            putExtra(extraFragmentKey, showArgs)
            putExtra(extraShowFragmentArgs, bundle)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.w(TAG, "Failed to open notification settings with args", e)
            val fallbackIntent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(fallbackIntent)
            } catch (e2: Exception) {
                Log.e(TAG, "Failed to open notification fallback settings", e2)
            }
        }
    }

    // Play policy: the settings list, never the one-tap REQUEST_IGNORE_BATTERY_OPTIMIZATIONS dialog.
    fun openBatteryOptimizationSettings(context: Context) {
        leavingForSettings()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            try {
                context.startActivity(
                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            } catch (e: Exception) {
                Log.e(TAG, "Failed to open battery optimization settings", e)
                openAppDetails(context)
            }
        }
    }
}
