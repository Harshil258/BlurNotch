package com.blur.notch.notificationbar.data.liveactivity

import com.blur.notch.notificationbar.data.model.LiveActivityKind

/** User controls for notification-backed live alert families. */
data class LiveActivityAlertSettings(
    val mapsNavigation: Boolean = true,
    val alarm: Boolean = true,
    val timer: Boolean = true,
    val stopwatch: Boolean = true,
    val screenRecording: Boolean = true,
    val voiceRecording: Boolean = true,
    /** Downloads, uploads, backups and app installs. */
    val transfers: Boolean = true,
    val wifi: Boolean = true,
    val vpn: Boolean = true,
    val usb: Boolean = true,
    val headphones: Boolean = true,
    val batterySaver: Boolean = true,
    val earbudBattery: Boolean = true,
    /** D-98 permissionless alerts; installs and removals are opt-in. */
    val batteryFull: Boolean = true,
    val bluetoothLow: Boolean = true,
    val rotationLock: Boolean = true,
    val location: Boolean = true,
    val appInstalled: Boolean = false,
    val appRemoved: Boolean = false,
    /** P1-9: no signal / signal back. */
    val signal: Boolean = true,
    /** P2-6: USB device plugged in / removed (OTG keyboards, drives...); opt-in. */
    val usbDevice: Boolean = false
)

object LiveActivityAlertPolicy {
    fun isEnabled(
        kind: LiveActivityKind,
        settings: LiveActivityAlertSettings,
        sourceCategory: String? = null
    ): Boolean = when {
        kind == LiveActivityKind.TIMER && sourceCategory.equals("alarm", ignoreCase = true) -> settings.alarm
        kind == LiveActivityKind.NAVIGATION -> settings.mapsNavigation
        kind == LiveActivityKind.ALARM -> settings.alarm
        kind == LiveActivityKind.TIMER -> settings.timer
        kind == LiveActivityKind.STOPWATCH -> settings.stopwatch
        kind == LiveActivityKind.SCREEN_RECORDING -> settings.screenRecording
        kind == LiveActivityKind.VOICE_MEMO -> settings.voiceRecording
        kind == LiveActivityKind.DOWNLOAD -> settings.transfers
        else -> true
    }
}

/** P1 Features IA: (switched on, total) for the summary value on the Notifications row. */
fun LiveActivityAlertSettings.liveFamiliesOn(): Pair<Int, Int> =
    listOf(mapsNavigation, alarm, timer, stopwatch, screenRecording, voiceRecording, transfers).countOn()

fun LiveActivityAlertSettings.deviceAlertsOn(): Pair<Int, Int> = listOf(
    wifi, vpn, usb, headphones, batterySaver, earbudBattery, batteryFull, bluetoothLow, rotationLock, location,
    appInstalled, appRemoved, signal, usbDevice
).countOn()

fun List<Boolean>.countOn(): Pair<Int, Int> = count { it } to size
