package com.blur.notch.notificationbar.data.model

import com.blur.notch.notificationbar.R
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable

/** Persisted system actions that can appear in the expanded Action Island. */
enum class ActionSystemTile(
    val storageKey: String,
    @StringRes val titleRes: Int
) {
    WIFI("wifi", R.string.qc_tile_wifi),
    BLUETOOTH("bluetooth", R.string.qc_tile_bluetooth),
    MOBILE_DATA("mobile_data", R.string.qc_tile_mobile_data),
    TORCH("torch", R.string.qc_tile_torch),
    LOCATION("location", R.string.qc_tile_location),
    ROTATION_LOCK("rotation_lock", R.string.qc_tile_rotation_lock),
    AIRPLANE_MODE("airplane_mode", R.string.qc_tile_airplane_mode),
    DO_NOT_DISTURB("do_not_disturb", R.string.qc_tile_do_not_disturb),
    HOTSPOT("hotspot", R.string.qc_tile_hotspot),
    SCREENSHOT("screenshot", R.string.qc_tile_screenshot),
    DARK_MODE("dark_mode", R.string.qc_tile_dark_mode),
    AUTO_BRIGHTNESS("auto_brightness", R.string.qc_tile_auto_brightness),
    POWER_SAVER("power_saver", R.string.qc_tile_power_saver),
    SYNC("sync", R.string.qc_tile_sync),
    NFC("nfc", R.string.qc_tile_nfc),
    RINGER_SILENT("ringer_silent", R.string.qc_tile_ringer_silent),
    RINGER_VIBRATE("ringer_vibrate", R.string.qc_tile_ringer_vibrate)
}

/**
 * Describes whether a system tile can be changed in-process on this Android
 * version, or must hand control to the platform settings surface.
 */
enum class ActionTileExecutionPath {
    Direct,
    SettingsFallback
}

object ActionTileExecutionPolicy {
    fun wifi(apiLevel: Int): ActionTileExecutionPath =
        if (apiLevel < 29) ActionTileExecutionPath.Direct
        else ActionTileExecutionPath.SettingsFallback

    fun writableSystemSetting(canWriteSettings: Boolean): ActionTileExecutionPath =
        if (canWriteSettings) ActionTileExecutionPath.Direct
        else ActionTileExecutionPath.SettingsFallback
}

enum class ActionUtilityAction {
    LOCK,
    SETTINGS,
    CAMERA,
    EDIT,
    VOLUME_DOWN,
    VOLUME_UP,
    STANDBY,
    BRIGHTNESS_DOWN,
    BRIGHTNESS_UP,
    BACK,
    RECENTS,
    NOTIFICATIONS,
    QUICK_SETTINGS,
    POWER_DIALOG,
    CALL_HISTORY,
    ASK_AI
}

/** App-owned action presets exposed through the customizable Action Island. */
enum class ActionCustomPreset(
    val actionId: String,
    val title: String,
    @StringRes val titleRes: Int,
    val iconKey: String
) {
    OPEN_SETTINGS("open_settings", "Settings", R.string.qc_open_settings, "settings"),
    OPEN_CAMERA("open_camera", "Camera", R.string.qc_open_camera, "camera"),
    OPEN_NOTIFICATIONS("open_notifications", "Notifications", R.string.qc_open_notifications, "bell"),
    OPEN_CALENDAR("open_calendar", "Calendar", R.string.qc_open_calendar, "calendar")
}

@Immutable
data class ActionCustomShortcut(
    val actionId: String,
    val label: String,
    val iconKey: String,
    val order: Int
)

@Immutable
data class ActionAppShortcut(
    val packageName: String,
    val appName: String,
    val order: Int,
    val isEnabled: Boolean = true
)

@Immutable
data class ActionContactShortcut(
    val contactId: String,
    val name: String,
    val phoneNumber: String,
    val photoUri: String? = null,
    val order: Int,
    val isEnabled: Boolean = true
)

@Immutable
data class ActionIslandConfig(
    val isEnabled: Boolean = true,
    val systemTiles: List<ActionSystemTile> = defaultActionSystemTiles,
    val apps: List<ActionAppShortcut> = emptyList(),
    val contacts: List<ActionContactShortcut> = emptyList(),
    val customActions: List<ActionCustomShortcut> = emptyList(),
    val maxApps: Int = 8,
    val maxContacts: Int = 6,
    val maxCustomActions: Int = 4
)

@Immutable
data class InstalledAppInfo(
    val packageName: String,
    val appName: String,
    val isSystemApp: Boolean
)

@Immutable
data class DeviceContactInfo(
    val contactId: String,
    val name: String,
    val phoneNumber: String,
    val photoUri: String?
)

/**
 * Read-only snapshot used by the overlay so a quick-control chip reflects the device,
 * instead of being styled as active merely because it is configured.
 * A null value means the tile is an action-only control (for example Screenshot).
 */
@Immutable
data class ActionSystemSnapshot(
    val values: Map<ActionSystemTile, Boolean?> = emptyMap()
) {
    fun stateOf(tile: ActionSystemTile): Boolean? = values[tile]
}

val defaultActionSystemTiles: List<ActionSystemTile> = listOf(
    ActionSystemTile.WIFI,
    ActionSystemTile.BLUETOOTH,
    ActionSystemTile.MOBILE_DATA,
    ActionSystemTile.TORCH,
    ActionSystemTile.LOCATION,
    ActionSystemTile.DO_NOT_DISTURB
)
