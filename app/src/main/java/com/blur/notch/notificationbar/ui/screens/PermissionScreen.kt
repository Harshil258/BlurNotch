package com.blur.notch.notificationbar.ui.screens

import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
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
import androidx.compose.ui.platform.LocalResources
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
    val res = LocalResources.current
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
                if (!skipped) postSetupDemo(context)
                onContinue()
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                setupError = res.getString(R.string.w4s_couldn_t_save_setup_please_try)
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
                title = stringResource(R.string.w4s_allow_permissions),
                subtitle = stringResource(R.string.w4s_needed_for_the_island_to_work),
                onBack = onBack,
                trailing = if (allRequired) null else {
                    { AppTextButton(text = stringResource(R.string.onb_skip), onClick = { finishSetup(skipped = true) }, color = AppTheme.colors.textSecondary) }
                }
            )
        },
        bottomAction = {
            setupError?.let { AppFootnote(it) }
            if (keepRunningStep != null) {
                AppFootnote(stringResource(R.string.w4s_optional_stops_android_from_closing_the))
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
                    text = stringResource(R.string.upsell_not_now),
                    onClick = { keepRunningSkipped = true },
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                    color = AppTheme.colors.textSecondary
                )
            } else {
                AppButton(
                    text = when {
                        isFinishing -> stringResource(R.string.w4s_starting)
                        nextMissing != null -> stringResource(R.string.w4s_allow_2, nextMissing.title.lowercase())
                        else -> stringResource(R.string.calendar_prime_allow)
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
                        text = if (allRequired) stringResource(R.string.w4s_you_re_all_set) else stringResource(R.string.w4s_of_allowed, grantedRequired, required.size),
                        style = AppTheme.typography.h3,
                        color = AppTheme.colors.textPrimary
                    )
                    Spacer(Modifier.height(AppTheme.spacing.xs))
                    AppText(
                        text = if (allRequired) stringResource(R.string.w4s_the_island_is_ready_extras_below)
                        else stringResource(R.string.w4s_allow_both_so_the_island_can),
                        style = AppTheme.typography.bodySmall,
                        color = AppTheme.colors.textSecondary
                    )
                }
                Spacer(Modifier.width(AppTheme.spacing.md))
                AppStatusPill(
                    text = if (allRequired) stringResource(R.string.w4s_ready) else stringResource(R.string.w4s_setup),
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
        AppSectionTitle(stringResource(R.string.w4s_required))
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
            AppSectionTitle(stringResource(R.string.w4s_recommended))
            AppListCard {
                recommended.forEachIndexed { index, item ->
                    if (index > 0) AppRowDivider()
                    PermissionRow(item = item, onClick = { explanationPermission = item })
                }
            }
            AppFootnote(stringResource(R.string.w4s_these_unlock_extra_features_you_can))
        }

        AppSectionSpacer()
        AppFootnote(stringResource(R.string.w4s_notifications_calls_and_contacts_are_pro))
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
    id = "notification", title = context.getString(R.string.w4s_notification_access), glyph = PillGlyph.Bell,
    description = context.getString(R.string.w4s_shows_messages_music_and_calls_in),
    why = context.getString(R.string.w4s_lets_blur_notch_show_your_notifications),
    accesses = listOf(
        context.getString(R.string.w4s_title_text_app_icon_and_buttons),
        context.getString(R.string.w4s_music_details_song_artist_artwork_and),
        context.getString(R.string.w4s_call_notifications_from_apps_like_whatsa)
    ),
    isGranted = PermissionUtils.isNotificationListenerEnabled(context),
    privacyDetail = context.getString(R.string.w4s_blur_notch_reads_new_notifications_in)
)

// Shared with Call settings, which asks for these in context.
internal fun phoneCallsItem(context: Context) = PermissionItemData(
    id = "telecom", title = context.getString(R.string.w4s_phone_calls), glyph = PillGlyph.Phone, isRequired = false,
    description = context.getString(R.string.w4s_shows_calls_in_the_island_answer),
    why = context.getString(R.string.w4s_lets_the_island_show_incoming_and),
    accesses = listOf(
        context.getString(R.string.w4s_whether_a_call_is_ringing_active),
        context.getString(R.string.w4s_placing_a_call_when_you_tap),
        context.getString(R.string.w4s_answering_or_ending_a_call_when)
    ),
    isGranted = PermissionUtils.isPhoneGranted(context),
    privacyDetail = context.getString(R.string.w4s_calls_are_never_recorded_recent_calls)
)

internal fun contactsItem(context: Context) = PermissionItemData(
    id = "contacts", title = context.getString(R.string.w4s_contacts), glyph = PillGlyph.SharedSession, isRequired = false,
    description = context.getString(R.string.w4s_shows_who_is_calling_instead_of),
    why = context.getString(R.string.w4s_lets_blur_notch_show_the_caller),
    accesses = listOf(context.getString(R.string.w4s_the_name_photo_and_email_address)),
    isGranted = PermissionUtils.isContactsGranted(context),
    privacyDetail = context.getString(R.string.w4s_blur_notch_looks_up_only_the)
)

private fun buildPermissions(context: Context, autoStartAvailable: Boolean): List<PermissionItemData> = buildList {
    add(PermissionItemData(
        id = "accessibility", title = context.getString(R.string.w4s_accessibility_service), glyph = PillGlyph.Sparkles,
        description = context.getString(R.string.w4s_shows_the_island_over_the_camera),
        isGranted = PermissionUtils.isAccessibilityServiceEnabled(context),
        // Disclosed by AccessibilityDisclosureSheet, not the shared permission sheet.
        privacyDetail = ""
    ))
    add(notificationAccessItem(context))
    add(PermissionItemData(
        id = "battery", title = context.getString(R.string.w4s_keep_running_in_background), glyph = PillGlyph.Battery, isRequired = false,
        disclosureTitle = context.getString(R.string.w4s_run_in_the_background),
        description = context.getString(R.string.w4s_stops_your_phone_from_closing_the),
        why = context.getString(R.string.w4s_android_and_many_phone_makers_stop),
        isGranted = PermissionUtils.isBatteryRequirementMet(context),
        privacyDetail = context.getString(R.string.w4s_no_personal_data_is_involved_the)
    ))
    add(PermissionItemData(
        id = "overlay", title = context.getString(R.string.w4s_display_over_apps), glyph = PillGlyph.Expand, isRequired = false,
        description = context.getString(R.string.w4s_opens_the_after_call_screen_when),
        why = context.getString(R.string.w4s_lets_blur_notch_open_its_own),
        isGranted = PermissionUtils.canDrawOverlays(context),
        privacyDetail = context.getString(R.string.w4s_only_blur_notch_s_own_screens)
    ))
    add(phoneCallsItem(context))
    add(contactsItem(context))
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        add(PermissionItemData(
            id = "post_notifications", title = context.getString(R.string.notif_section_alerts), glyph = PillGlyph.Bell, isRequired = false,
            disclosureTitle = context.getString(R.string.w4s_send_notifications),
            description = context.getString(R.string.w4s_call_back_reminders_and_setup_alerts),
            why = context.getString(R.string.w4s_lets_blur_notch_remind_you_to),
            isGranted = PermissionUtils.isPostNotificationsGranted(context),
            privacyDetail = context.getString(R.string.w4s_only_reminders_you_set_and_status)
        ))
    }

    if (autoStartAvailable) {
        add(PermissionItemData(
            id = "autostart", title = context.getString(R.string.w4s_auto_start), glyph = PillGlyph.Power, isRequired = false,
            description = context.getString(R.string.w4s_brings_the_island_back_after_a),
            why = context.getString(R.string.w4s_can_block_apps_from_starting_by, AutoStartManager.getOemName().ifBlank { context.getString(R.string.w4s_your_phone) }),
            // OEMs expose no grant API, so this can never show as on.
            isGranted = false,
            privacyDetail = context.getString(R.string.w4s_no_personal_data_is_involved_this)
        ))
    }
    if (CallScreeningRole.isAvailable(context)) {
        add(PermissionItemData(
            id = "screening", title = context.getString(R.string.w4s_call_blocking), glyph = PillGlyph.Shield, isRequired = false,
            disclosureTitle = context.getString(R.string.w4s_call_screening_app),
            description = context.getString(R.string.w4s_rejects_numbers_you_block),
            why = context.getString(R.string.w4s_lets_blur_notch_reject_calls_from),
            accesses = listOf(context.getString(R.string.w4s_the_number_of_each_incoming_call)),
            isGranted = CallScreeningRole.isHeld(context),
            privacyDetail = context.getString(R.string.w4s_only_numbers_you_blocked_yourself_are)
        ))
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        add(PermissionItemData(
            id = "bluetooth", title = context.getString(R.string.w4s_nearby_devices), glyph = PillGlyph.Bluetooth, isRequired = false,
            description = context.getString(R.string.w4s_shows_earbuds_and_their_battery),
            why = context.getString(R.string.w4s_lets_the_island_show_when_your),
            accesses = listOf(context.getString(R.string.w4s_name_and_battery_level_of_connected)),
            isGranted = PermissionUtils.hasRuntime(context, Manifest.permission.BLUETOOTH_CONNECT),
            privacyDetail = context.getString(R.string.w4s_blur_notch_does_not_scan_for)
        ))
    }
    add(PermissionItemData(
        id = "calendar", title = context.getString(R.string.w4s_calendar), glyph = PillGlyph.Timer, isRequired = false,
        description = context.getString(R.string.w4s_shows_your_next_event_in_the),
        why = context.getString(R.string.w4s_lets_the_idle_island_show_your),
        accesses = listOf(context.getString(R.string.w4s_titles_and_times_of_today_s)),
        isGranted = PermissionUtils.hasRuntime(context, Manifest.permission.READ_CALENDAR),
        privacyDetail = context.getString(R.string.w4s_calendar_data_is_read_on_your)
    ))
    add(PermissionItemData(
        id = "dnd", title = context.getString(R.string.idle_widget_dnd), glyph = PillGlyph.Moon, isRequired = false,
        disclosureTitle = context.getString(R.string.w4s_do_not_disturb_access),
        description = context.getString(R.string.w4s_lets_the_silent_toggle_switch_do),
        why = context.getString(R.string.w4s_lets_the_silent_toggle_in_quick),
        isGranted = context.getSystemService(android.app.NotificationManager::class.java)?.isNotificationPolicyAccessGranted == true,
        privacyDetail = context.getString(R.string.w4s_do_not_disturb_only_changes_when)
    ))
    add(PermissionItemData(
        id = "write_settings", title = context.getString(R.string.w4s_system_settings), glyph = PillGlyph.SunMax, isRequired = false,
        disclosureTitle = context.getString(R.string.w4s_modify_system_settings),
        description = context.getString(R.string.w4s_lets_quick_controls_change_brightness_an),
        why = context.getString(R.string.w4s_lets_the_brightness_and_auto_rotate),
        isGranted = Settings.System.canWrite(context),
        privacyDetail = context.getString(R.string.w4s_a_setting_only_changes_when_you)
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
            item.id == "autostart" -> stringResource(R.string.w4s_open)
            ready -> stringResource(R.string.island_value_on)
            item.isGranted -> stringResource(R.string.w4s_connecting)
            else -> stringResource(R.string.w4s_allow)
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
private fun postSetupDemo(context: Context) {
    val seconds = 10L
    com.blur.notch.notificationbar.service.IslandStateManager.postLiveActivity(
        com.blur.notch.notificationbar.data.model.LiveActivityInfo(
            id = "setup-demo",
            kind = com.blur.notch.notificationbar.data.model.LiveActivityKind.TIMER,
            title = context.getString(R.string.w4s_you_re_all_set),
            subtitle = context.getString(R.string.w4s_this_is_a_live_activity),
            showChronometer = true,
            chronometerBaseElapsedRealtime = android.os.SystemClock.elapsedRealtime() + seconds * 1000L,
            chronometerCountDown = true,
            expiresAtMillis = System.currentTimeMillis() + seconds * 1000L + 500L,
        )
    )
}
