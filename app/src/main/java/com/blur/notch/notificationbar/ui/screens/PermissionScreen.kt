package com.blur.notch.notificationbar.ui.screens

import android.Manifest
import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.blur.notch.notificationbar.MainActivity
import com.blur.notch.notificationbar.data.analytics.AnalyticsEventNames
import com.blur.notch.notificationbar.data.analytics.AnalyticsParamNames
import com.blur.notch.notificationbar.data.analytics.AnalyticsTracker
import com.blur.notch.notificationbar.data.analytics.FirebaseAnalyticsTracker
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.service.AutoStartManager
import com.blur.notch.notificationbar.service.BackButtonManager
import com.blur.notch.notificationbar.service.CallScreeningRole
import com.blur.notch.notificationbar.service.PermissionUtils
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.dialogs.AccessibilityDisclosureSheet
import com.blur.notch.notificationbar.ui.dialogs.PermissionExplanationSheet
import com.blur.notch.notificationbar.ui.kit.AppButton
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
import com.blur.notch.notificationbar.ui.kit.AppCard
import com.blur.notch.notificationbar.ui.kit.AppFootnote
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppNavRow
import com.blur.notch.notificationbar.ui.kit.AppProgressBar
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppSectionSpacer
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppStatusPill
import com.blur.notch.notificationbar.ui.kit.AppTextButton
import com.blur.notch.notificationbar.ui.kit.AppTopBar
import com.blur.notch.notificationbar.ui.theme.AppTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class PermissionItemData(
    val id: String,
    val title: String,
    val description: String,
    val glyph: PillGlyph,
    val isGranted: Boolean,
    val isRequired: Boolean = true,
    /** How the data is used, shown in the disclosure. */
    val privacyDetail: String,
    val why: String = description,
    val accesses: List<String> = emptyList(),
    val disclosureTitle: String = title
)

/**
 * First-run setup requires only Accessibility and Notification access; everything else is a
 * recommended row, also asked in context by the feature that needs it. Skip still finishes setup.
 */
@Composable
fun PermissionScreen(
    onContinue: () -> Unit = {},
    onBack: () -> Unit = {},
    analyticsTracker: AnalyticsTracker = FirebaseAnalyticsTracker(LocalContext.current)
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val preferences = remember { AuroraPreferences(context) }
    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    // Bumped on every resume, result and broadcast; all grant reads below key off it.
    var tick by remember { mutableIntStateOf(0) }
    fun refresh() { tick++ }

    var isMonitoringAccessibility by remember { mutableStateOf(false) }
    var triedAccessibility by remember { mutableStateOf(false) }
    var isMonitoringNotification by remember { mutableStateOf(false) }
    var explanationPermission by remember { mutableStateOf<PermissionItemData?>(null) }
    var isFinishing by remember { mutableStateOf(false) }
    var setupError by remember { mutableStateOf<String?>(null) }
    val askedRuntime = remember { mutableSetOf<String>() }
    // R-26: battery and auto-start are offered once as a skippable step after the required pair.
    var keepRunningOffered by remember { mutableStateOf(emptySet<String>()) }
    var keepRunningSkipped by remember { mutableStateOf(false) }
    val autoStartAvailable = remember { AutoStartManager.isAutoStartAvailable(context) }

    LaunchedEffect(Unit) { analyticsTracker.logEvent(AnalyticsEventNames.PERMISSION_FLOW_STARTED) }

    BackHandler(enabled = BackButtonManager.isBackButtonDisabled()) {}

    val runtimeLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { refresh() }
    val activityLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { refresh() }

    fun activateIfCoreReady() {
        if (PermissionUtils.areCorePermissionsGranted(context)) {
            scope.launch { preferences.setIslandEnabled(true) }
            PermissionUtils.sendPermissionsChangedBroadcast(context)
        }
    }

    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refresh()
                activateIfCoreReady()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context?, intent: Intent?) = refresh()
        }
        ContextCompat.registerReceiver(
            context, receiver, IntentFilter(PermissionUtils.ACTION_PERMISSIONS_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED
        )
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { context.unregisterReceiver(receiver) }
        }
    }

    // Settings screens give no result for these two; poll briefly and bring the app back once on.
    LaunchedEffect(isMonitoringAccessibility, isMonitoringNotification) {
        while (isMonitoringAccessibility || isMonitoringNotification) {
            delay(500)
            val done = (isMonitoringAccessibility && PermissionUtils.isAccessibilityServiceEnabled(context)) ||
                (isMonitoringNotification && PermissionUtils.isNotificationListenerEnabled(context))
            if (done) {
                isMonitoringAccessibility = false
                isMonitoringNotification = false
                PermissionUtils.isAwaitingAccessibilityReturn = false
                PermissionUtils.isAwaitingNotificationReturn = false
                BackButtonManager.disableBackButtonFor(2000L)
                activateIfCoreReady()
                context.startActivity(
                    Intent(context, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        .putExtra("permission_auto_resumed", true)
                )
                refresh()
            }
        }
    }

    // Battery and service connection states lag a moment after returning from Settings.
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            repeat(6) { delay(500); refresh() }
        }
    }

    val permissions = remember(tick) { buildPermissions(context, autoStartAvailable) }
    val required = permissions.filter { it.isRequired }
    val recommended = permissions.filterNot { it.isRequired }
    val grantedRequired = required.count { it.isGranted }
    val allRequired = grantedRequired == required.size
    val accessibilityWorking = remember(tick) { PermissionUtils.isAccessibilityServiceWorking(context) }
    val notificationWorking = remember(tick) { PermissionUtils.isNotificationListenerWorking(context) }

    fun requestRuntime(id: String, perms: List<String>) {
        val permanentlyDenied = id in askedRuntime && activity != null &&
            perms.any { !PermissionUtils.hasRuntime(context, it) && !ActivityCompat.shouldShowRequestPermissionRationale(activity, it) }
        if (permanentlyDenied) {
            PermissionUtils.openAppDetails(context)
        } else {
            askedRuntime += id
            runtimeLauncher.launch(perms.toTypedArray())
        }
    }

    fun requestPermission(id: String) {
        analyticsTracker.logEvent(
            AnalyticsEventNames.PERMISSION_RESULT,
            mapOf(AnalyticsParamNames.PERMISSION_TYPE to id, AnalyticsParamNames.ACTION to "requested")
        )
        when (id) {
            "accessibility" -> {
                triedAccessibility = true
                isMonitoringAccessibility = true
                PermissionUtils.openAccessibilitySettings(context) { isMonitoringAccessibility = true }
            }
            "notification" -> {
                isMonitoringNotification = true
                PermissionUtils.openNotificationListenerSettings(context) { isMonitoringNotification = true }
            }
            "battery" -> {
                PermissionUtils.markBatteryPrompted(context)
                PermissionUtils.openBatteryOptimizationSettings(context)
            }
            "overlay" -> PermissionUtils.openOverlaySettings(context)
            "telecom" -> requestRuntime(id, PermissionUtils.phonePermissions)
            "contacts" -> requestRuntime(id, listOf(Manifest.permission.READ_CONTACTS))
            "post_notifications" -> requestRuntime(id, listOf(Manifest.permission.POST_NOTIFICATIONS))
            "bluetooth" -> requestRuntime(id, listOf(Manifest.permission.BLUETOOTH_CONNECT))
            "calendar" -> requestRuntime(id, listOf(Manifest.permission.READ_CALENDAR))
            "screening" -> CallScreeningRole.requestIntent(context)?.let(activityLauncher::launch)
            "dnd" -> PermissionUtils.openSpecialAccess(context, Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS, withPackage = false)
            "write_settings" -> PermissionUtils.openSpecialAccess(context, Settings.ACTION_MANAGE_WRITE_SETTINGS, withPackage = true)
            "autostart" -> {
                AutoStartManager.openAutoStart(context)
                refresh()
            }
        }
    }

    fun finishSetup(skipped: Boolean = false) {
        if (isFinishing) return
        if (!skipped) analyticsTracker.logEvent(AnalyticsEventNames.ISLAND_ACTIVATION_STARTED)
        isFinishing = true
        setupError = null
        scope.launch {
            try {
                preferences.setIslandEnabled(true)
                preferences.setSetupDone(true)
                if (!skipped) postSetupDemo()
                onContinue()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                setupError = "Couldn't save setup. Please try again."
            } finally {
                isFinishing = false
            }
        }
    }

    val nextMissing = required.firstOrNull { !it.isGranted }
    val keepRunningStep = if (nextMissing != null || keepRunningSkipped) null else recommended.firstOrNull {
        (it.id == "battery" || it.id == "autostart") && !it.isGranted && it.id !in keepRunningOffered
    }

    AppScreen(
        topBar = {
            AppTopBar(
                title = "Allow permissions",
                subtitle = "Needed for the island to work",
                onBack = onBack,
                trailing = if (allRequired) null else {
                    { AppTextButton(text = "Skip", onClick = { finishSetup(skipped = true) }, color = AppTheme.colors.textSecondary) }
                }
            )
        },
        bottomAction = {
            setupError?.let { AppFootnote(it) }
            if (keepRunningStep != null) {
                AppFootnote("Optional: stops Android from closing the island to save battery.")
                AppButton(
                    text = keepRunningStep.title,
                    glyph = keepRunningStep.glyph,
                    enabled = !isFinishing,
                    onClick = {
                        keepRunningOffered = keepRunningOffered + keepRunningStep.id
                        explanationPermission = keepRunningStep
                    }
                )
                AppTextButton(
                    text = "Not now",
                    onClick = { keepRunningSkipped = true },
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    color = AppTheme.colors.textSecondary
                )
            } else {
                AppButton(
                    text = when {
                        isFinishing -> "Starting…"
                        nextMissing != null -> "Allow ${nextMissing.title.lowercase()}"
                        else -> "Continue"
                    },
                    glyph = if (nextMissing == null) PillGlyph.Check else nextMissing.glyph,
                    enabled = !isFinishing,
                    onClick = { nextMissing?.let { explanationPermission = it } ?: finishSetup() }
                )
            }
        }
    ) {
        AppCard {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    AppText(
                        text = if (allRequired) "You're all set" else "$grantedRequired of ${required.size} allowed",
                        style = AppTheme.typography.h3,
                        color = AppTheme.colors.textPrimary
                    )
                    Spacer(Modifier.height(AppTheme.spacing.xs))
                    AppText(
                        text = if (allRequired) "The island is ready. Extras below are optional."
                        else "Allow both so the island can show notifications in every app.",
                        style = AppTheme.typography.bodySmall,
                        color = AppTheme.colors.textSecondary
                    )
                }
                Spacer(Modifier.width(AppTheme.spacing.md))
                AppStatusPill(
                    text = if (allRequired) "Ready" else "Setup",
                    color = if (allRequired) AppTheme.colors.success else AppTheme.colors.warning
                )
            }
            Spacer(Modifier.height(AppTheme.spacing.lg))
            AppProgressBar(
                progress = grantedRequired / required.size.toFloat(),
                color = if (allRequired) AppTheme.colors.success else AppTheme.colors.accent
            )
        }

        AppSectionSpacer()
        AppSectionTitle("Required")
        AppListCard {
            required.forEachIndexed { index, item ->
                if (index > 0) AppRowDivider()
                PermissionRow(
                    item = item,
                    isWorking = when (item.id) {
                        "accessibility" -> accessibilityWorking
                        "notification" -> notificationWorking
                        else -> item.isGranted
                    },
                    onClick = { explanationPermission = item }
                )
            }
        }
        val installer = remember {
            runCatching {
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R) {
                    context.packageManager.getInstallSourceInfo(context.packageName).installingPackageName
                } else {
                    @Suppress("DEPRECATION") context.packageManager.getInstallerPackageName(context.packageName)
                }
            }.getOrNull()
        }
        if (com.blur.notch.notificationbar.data.support.RestrictedSettingsHint.shows(
                android.os.Build.VERSION.SDK_INT, triedAccessibility,
                remember(tick) { PermissionUtils.isAccessibilityServiceEnabled(context) }, installer
            )
        ) {
            AppFootnote(androidx.compose.ui.res.stringResource(com.blur.notch.notificationbar.R.string.setup_restricted_settings_hint))
        }

        if (recommended.isNotEmpty()) {
            AppSectionSpacer()
            AppSectionTitle("Recommended")
            AppListCard {
                recommended.forEachIndexed { index, item ->
                    if (index > 0) AppRowDivider()
                    PermissionRow(item = item, onClick = { explanationPermission = item })
                }
            }
            AppFootnote("These unlock extra features. You can turn them on later in Settings.")
        }

        AppSectionSpacer()
        AppFootnote("Notifications, calls and contacts are processed on your phone and never uploaded. Blur Notch uses Firebase for anonymous usage stats and crash reports, and Google AdMob for ads.")
    }

    explanationPermission?.let { permission ->
        if (permission.id == "accessibility") {
            AccessibilityDisclosureSheet(
                isGranted = permission.isGranted,
                onDismiss = {
                    analyticsTracker.logEvent(
                        AnalyticsEventNames.PERMISSION_RESULT,
                        mapOf(AnalyticsParamNames.PERMISSION_TYPE to permission.id, AnalyticsParamNames.ACTION to "declined")
                    )
                    explanationPermission = null
                },
                onAgree = {
                    requestPermission(permission.id)
                    explanationPermission = null
                }
            )
        } else {
            PermissionExplanationSheet(
                permission = permission,
                onDismiss = { explanationPermission = null },
                onGrantClick = {
                    requestPermission(permission.id)
                    explanationPermission = null
                }
            )
        }
    }
}

// Shared by setup and Notification settings so every route to Notification access shows the same disclosure.
internal fun notificationAccessItem(context: Context) = PermissionItemData(
    id = "notification", title = "Notification access", glyph = PillGlyph.Bell,
    description = "Shows messages, music and calls in the island.",
    why = "Lets Blur Notch show your notifications, music and app calls inside the island, and reply or tap their buttons from there.",
    accesses = listOf(
        "Title, text, app icon and buttons of your notifications",
        "Music details (song, artist, artwork) and playback controls",
        "Call notifications from apps like WhatsApp"
    ),
    isGranted = PermissionUtils.isNotificationListenerEnabled(context),
    privacyDetail = "Blur Notch reads new notifications in the background, also while the app is closed, only to show them in the island. Their content stays on your phone: it is not stored after you dismiss them and is never uploaded or shared, including with our analytics (Firebase) and advertising (Google AdMob) partners."
)

// Shared with Call settings, which asks for these in context.
internal fun phoneCallsItem(context: Context) = PermissionItemData(
    id = "telecom", title = "Phone calls", glyph = PillGlyph.Phone, isRequired = false,
    description = "Shows calls in the island; answer or call back.",
    why = "Lets the island show incoming and ongoing calls, answer or end them from the island, and call back from the after-call screen.",
    accesses = listOf(
        "Whether a call is ringing, active or ended, and the caller's number",
        "Placing a call when you tap Call back or a contact shortcut",
        "Answering or ending a call when you tap those buttons"
    ),
    isGranted = PermissionUtils.isPhoneGranted(context),
    privacyDetail = "Calls are never recorded. Recent calls are kept in a list on your phone only, which you can clear in Call settings."
)

internal fun contactsItem(context: Context) = PermissionItemData(
    id = "contacts", title = "Contacts", glyph = PillGlyph.Phone, isRequired = false,
    description = "Shows who is calling instead of a number.",
    why = "Lets Blur Notch show the caller's name and photo instead of a number, and find their email address for Send email on the after-call screen.",
    accesses = listOf("The name, photo and email address saved for the number that is calling you"),
    isGranted = PermissionUtils.isContactsGranted(context),
    privacyDetail = "Blur Notch looks up only the number of a call, on your phone. Your address book is never copied, uploaded or shared. Favourite contacts in Quick controls use Android's contact picker and do not need this permission."
)

private fun buildPermissions(context: Context, autoStartAvailable: Boolean): List<PermissionItemData> = buildList {
    add(PermissionItemData(
        id = "accessibility", title = "Accessibility service", glyph = PillGlyph.Sparkles,
        description = "Shows the island over the camera in every app.",
        isGranted = PermissionUtils.isAccessibilityServiceEnabled(context),
        // Disclosed by AccessibilityDisclosureSheet, not the shared permission sheet.
        privacyDetail = ""
    ))
    add(notificationAccessItem(context))
    add(PermissionItemData(
        id = "battery", title = "Keep running in background", glyph = PillGlyph.Battery, isRequired = false,
        disclosureTitle = "Run in the background",
        description = "Stops your phone from closing the island.",
        why = "Android and many phone makers stop background apps to save battery, which makes the island disappear. This opens the battery list, where you turn off battery limits for Blur Notch.",
        isGranted = PermissionUtils.isBatteryRequirementMet(context),
        privacyDetail = "No personal data is involved. The island service already uses very little battery."
    ))
    add(PermissionItemData(
        id = "overlay", title = "Display over apps", glyph = PillGlyph.Expand, isRequired = false,
        description = "Opens the after-call screen when a call ends.",
        why = "Lets Blur Notch open its own screens on top of other apps, such as the after-call screen right after you hang up.",
        isGranted = PermissionUtils.canDrawOverlays(context),
        privacyDetail = "Only Blur Notch's own screens are shown. This permission cannot see the content of other apps."
    ))
    add(phoneCallsItem(context))
    add(contactsItem(context))
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        add(PermissionItemData(
            id = "post_notifications", title = "Alerts", glyph = PillGlyph.Bell, isRequired = false,
            disclosureTitle = "Send notifications",
            description = "Call-back reminders and setup alerts.",
            why = "Lets Blur Notch remind you to call someone back and tell you if the island stops and needs attention.",
            isGranted = PermissionUtils.isPostNotificationsGranted(context),
            privacyDetail = "Only reminders you set and status alerts. No promotional notifications."
        ))
    }

    if (autoStartAvailable) {
        add(PermissionItemData(
            id = "autostart", title = "Auto-start", glyph = PillGlyph.Power, isRequired = false,
            description = "Brings the island back after a restart.",
            why = "${AutoStartManager.getOemName().ifBlank { "Your phone" }} can block apps from starting by themselves. This opens your phone's settings so you can allow auto-start for Blur Notch.",
            // OEMs expose no grant API, so this can never show as on.
            isGranted = false,
            privacyDetail = "No personal data is involved. This only lets the island restart after your phone restarts or closes it."
        ))
    }
    if (CallScreeningRole.isAvailable(context)) {
        add(PermissionItemData(
            id = "screening", title = "Call blocking", glyph = PillGlyph.Shield, isRequired = false,
            disclosureTitle = "Call screening app",
            description = "Rejects numbers you block.",
            why = "Lets Blur Notch reject calls from numbers you block on the after-call screen.",
            accesses = listOf("The number of each incoming call"),
            isGranted = CallScreeningRole.isHeld(context),
            privacyDetail = "Only numbers you blocked yourself are rejected. Every other call rings normally, and nothing is shared."
        ))
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        add(PermissionItemData(
            id = "bluetooth", title = "Nearby devices", glyph = PillGlyph.Bluetooth, isRequired = false,
            description = "Shows earbuds and their battery.",
            why = "Lets the island show when your earbuds or headphones connect, with their battery level.",
            accesses = listOf("Name and battery level of connected Bluetooth devices"),
            isGranted = PermissionUtils.hasRuntime(context, Manifest.permission.BLUETOOTH_CONNECT),
            privacyDetail = "Blur Notch does not scan for devices or use your location. Device details stay on your phone."
        ))
    }
    add(PermissionItemData(
        id = "calendar", title = "Calendar", glyph = PillGlyph.Timer, isRequired = false,
        description = "Shows your next event in the idle island.",
        why = "Lets the idle island show your next event of the day.",
        accesses = listOf("Titles and times of today's events"),
        isGranted = PermissionUtils.hasRuntime(context, Manifest.permission.READ_CALENDAR),
        privacyDetail = "Calendar data is read on your phone only and never uploaded or shared."
    ))
    add(PermissionItemData(
        id = "dnd", title = "Do Not Disturb", glyph = PillGlyph.Moon, isRequired = false,
        disclosureTitle = "Do Not Disturb access",
        description = "Lets the silent toggle switch Do Not Disturb.",
        why = "Lets the silent toggle in Quick Controls turn Do Not Disturb on and off.",
        isGranted = context.getSystemService(android.app.NotificationManager::class.java)?.isNotificationPolicyAccessGranted == true,
        privacyDetail = "Do Not Disturb only changes when you tap the toggle."
    ))
    add(PermissionItemData(
        id = "write_settings", title = "System settings", glyph = PillGlyph.SunMax, isRequired = false,
        disclosureTitle = "Modify system settings",
        description = "Lets Quick Controls change brightness and rotation.",
        why = "Lets the brightness and auto-rotate controls in Quick Controls change those settings.",
        isGranted = Settings.System.canWrite(context),
        privacyDetail = "A setting only changes when you use its control."
    ))
}

@Composable
private fun PermissionRow(
    item: PermissionItemData,
    onClick: () -> Unit,
    isWorking: Boolean = item.isGranted
) {
    val ready = item.isGranted && isWorking
    AppNavRow(
        title = item.title,
        subtitle = item.description,
        value = when {
            item.id == "autostart" -> "Open"
            ready -> "On"
            item.isGranted -> "Connecting…"
            else -> "Allow"
        },
        glyph = item.glyph,
        accent = if (ready) AppTheme.colors.success else null,
        onClick = onClick
    )
}

/**
 * P1-12 (D-134): the moment setup finishes, the island does one real thing: a 10-second countdown that ticks on its
 * own (system chronometer, no loop) and then leaves. People see it work before they read anything.
 */
private fun postSetupDemo() {
    val seconds = 10L
    com.blur.notch.notificationbar.service.IslandStateManager.postLiveActivity(
        com.blur.notch.notificationbar.data.model.LiveActivityInfo(
            id = "setup-demo",
            kind = com.blur.notch.notificationbar.data.model.LiveActivityKind.TIMER,
            title = "You're all set",
            subtitle = "This is a live activity",
            showChronometer = true,
            chronometerBaseElapsedRealtime = android.os.SystemClock.elapsedRealtime() + seconds * 1000L,
            chronometerCountDown = true,
            expiresAtMillis = System.currentTimeMillis() + seconds * 1000L + 500L,
        )
    )
}
