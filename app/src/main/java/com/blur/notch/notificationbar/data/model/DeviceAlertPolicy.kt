package com.blur.notch.notificationbar.data.model

/** Permissionless device alerts (Motu parity, D-98): edge rules only; the monitors own the broadcasts. */
object DeviceAlertPolicy {
    private const val BATTERY_STATUS_FULL = 5
    private const val BLUETOOTH_LOW_PERCENT = 20

    enum class PackageChange { INSTALLED, REMOVED }

    /** True from the first full reading until unplugged, so a 100/99 % bounce alerts once. */
    fun fullLatched(wasFull: Boolean, status: Int, percent: Int, plugged: Boolean): Boolean =
        plugged && (wasFull || status == BATTERY_STATUS_FULL || percent >= 100)

    /** Latched at or below 20 %, re-armed above it; an unknown level keeps the latch. */
    fun bluetoothLow(level: Int, wasLow: Boolean): Boolean =
        if (level !in 0..100) wasLow else level <= BLUETOOTH_LOW_PERCENT

    /** Updates (REPLACING) are not installs; PACKAGE_REMOVED also fires on updates, so only FULLY_REMOVED counts. */
    fun packageChange(action: String?, replacing: Boolean): PackageChange? = when (action) {
        "android.intent.action.PACKAGE_ADDED" -> PackageChange.INSTALLED.takeUnless { replacing }
        "android.intent.action.PACKAGE_FULLY_REMOVED" -> PackageChange.REMOVED
        else -> null
    }

    /** P1-9: ServiceState.state → true in service, false no service (out of service / emergency only), null = radio off. */
    fun signalInService(serviceState: Int): Boolean? = when (serviceState) {
        0 -> true
        1, 2 -> false
        else -> null
    }

    /** Alert only on a real change between two known readings; airplane mode (null) resets without alerting. */
    fun signalChanged(previous: Boolean?, next: Boolean?): Boolean = previous != null && next != null && previous != next

    enum class UsbMode { FILE_TRANSFER, PHOTOS, TETHERING, MIDI, CHARGING }

    /** P2-6: USB_STATE function extras → the label shown with "USB connected". */
    fun usbMode(mtp: Boolean, ptp: Boolean, rndis: Boolean, midi: Boolean): UsbMode = when {
        mtp -> UsbMode.FILE_TRANSFER
        ptp -> UsbMode.PHOTOS
        rndis -> UsbMode.TETHERING
        midi -> UsbMode.MIDI
        else -> UsbMode.CHARGING
    }

    data class UsbDeviceChange(val attached: Boolean, val name: String?)

    /**
     * P2-6: USB_DEVICE_ATTACHED reaches activities only, so attach/detach is a diff of UsbManager.deviceList
     * (deviceName → productName). Null baseline = first read, never an alert; one change per diff.
     */
    fun usbDeviceChange(previous: Map<String, String?>?, current: Map<String, String?>): UsbDeviceChange? {
        if (previous == null) return null
        (current.keys - previous.keys).firstOrNull()?.let { return UsbDeviceChange(true, current[it]?.trim()?.takeIf(String::isNotEmpty)) }
        (previous.keys - current.keys).firstOrNull()?.let { return UsbDeviceChange(false, previous[it]?.trim()?.takeIf(String::isNotEmpty)) }
        return null
    }

    /** An uninstalled app has no label left to read: use the one cached while it was installed, or skip the alert. */
    fun removedLabel(packageName: String, cachedLabel: String?): String? =
        cachedLabel?.trim()?.takeIf { it.isNotEmpty() && it != packageName }

    fun rotationLocked(accelerometerRotation: Int): Boolean = accelerometerRotation == 0

    // D-123 (P1-8): camera / mic in-use dots are privacy signals, so they still show during Do Not Disturb.
    private val DND_PASS = setOf("CAMERA", "MICROPHONE")

    /** Device alerts wait out Do Not Disturb when [quietInDnd] is on (default). [alertName] = SystemEventType.name. */
    fun passesDnd(alertName: String, dndOn: Boolean, quietInDnd: Boolean): Boolean =
        !dndOn || !quietInDnd || alertName in DND_PASS

    /** W3: per-alert "Only when unlocked" (default off). [onlyUnlocked] holds SystemEventType names held back while locked. */
    fun passesLock(alertName: String, locked: Boolean, onlyUnlocked: Set<String>): Boolean =
        !locked || alertName !in onlyUnlocked
}
