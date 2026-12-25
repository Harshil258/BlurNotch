package com.blur.notch.notificationbar.ui.screens

import com.blur.notch.notificationbar.data.model.DummyData
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.Lifecycle
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.ui.components.QuietBannerPlacement
import com.blur.notch.notificationbar.data.premium.AdPlacements
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.BlurNotchPill
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.dialogs.CallHistorySheet
import com.blur.notch.notificationbar.data.model.CallDirection
import com.blur.notch.notificationbar.data.model.CallRecord
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.data.premium.Entitlements
import com.blur.notch.notificationbar.data.premium.Feature
import com.blur.notch.notificationbar.data.repository.CallHistoryRepository
import com.blur.notch.notificationbar.service.AutoStartOem
import com.blur.notch.notificationbar.service.AutoStartSettings
import com.blur.notch.notificationbar.service.CallActionLauncher
import com.blur.notch.notificationbar.service.CallScreeningRole
import com.blur.notch.notificationbar.service.PermissionUtils
import com.blur.notch.notificationbar.ui.kit.AppFootnote
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppNavRow
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppSectionSpacer
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppStage
import com.blur.notch.notificationbar.ui.kit.AppToggleRow
import com.blur.notch.notificationbar.ui.kit.AppTopBar
import com.blur.notch.notificationbar.ui.motion.appReveal
import com.blur.notch.notificationbar.ui.theme.AppTheme
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

private val CALL_SUMMARY_PRESETS = listOf(4, 6, 12, 20, 30)

@Composable
fun CallSettingsScreen(
    onBack: () -> Unit,
    onNavigateToPremium: () -> Unit,
    onStyleIsland: () -> Unit = {}
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val repository = remember { CallHistoryRepository(context) }
    val preferences = remember { AuroraPreferences(context) }
    val callRecords by repository.records.collectAsState(initial = emptyList())
    val callBannerEnabled by preferences.callBannerEnabled.collectAsState(initial = true)
    val callTimerEnabled by preferences.callTimerEnabled.collectAsState(initial = true)
    val callSummaryEnabled by preferences.callSummaryEnabled.collectAsState(initial = true)
    val entitlements = remember { Entitlements.getInstance(context) }
    val callCustomizationPro by remember { entitlements.canUseFlow(Feature.CALL_END_CUSTOMIZATION) }
        .collectAsState(initial = entitlements.canUse(Feature.CALL_END_CUSTOMIZATION))
    val callSummarySeconds by preferences.callSummarySeconds.collectAsState(initial = AuroraPreferences.DEFAULT_CALL_SUMMARY_SECONDS)
    val effectiveCallSummaryEnabled = callSummaryEnabled
    val scope = rememberCoroutineScope()
    var showLock by remember { mutableStateOf(false) }
    val screeningAvailable = remember { CallScreeningRole.isAvailable(context) }
    var screeningHeld by remember { mutableStateOf(CallScreeningRole.isHeld(context)) }
    val screeningLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) {
        screeningHeld = CallScreeningRole.isHeld(context)
    }
    // Phone and contacts are optional at setup (D-85); asked here in context, each behind its own disclosure (D-94).
    var callDisclosure by remember { mutableStateOf<PermissionItemData?>(null) }
    // Opened from a visible row, never on arrival (D-144).
    var permissionTick by remember { mutableIntStateOf(0) }
    val missingAccess = remember(permissionTick) { listOf(phoneCallsItem(context), contactsItem(context)).filterNot { it.isGranted } }
    val askedAccess = remember { mutableSetOf<String>() }
    val callPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissionTick++ }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { permissionTick++ }
    var isExpandedCall by remember { mutableStateOf(true) }

    var showCallHistorySheet by remember { mutableStateOf(false) }

    val stageTargetHeight = 116.dp

    AppScreen(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.w4s_phone_calls),
                subtitle = stringResource(R.string.w4s_caller_banner_and_call_timer),
                onBack = onBack
            )
        }
    ) {
        AppStage(
            modifier = Modifier.appReveal(1),
            targetHeight = stageTargetHeight
        ) {
            UserIslandStyle {
                BlurNotchPill(
                    state = if (isExpandedCall) IslandDemoState.CallExpanded else IslandDemoState.CallCompact,
                    callContact = DummyData.sampleContacts.first(),
                    callDurationSeconds = 84L,
                    onExpandedChange = { isExpandedCall = it }
                )
            }
        }

        PreviewSizeSwitch(isExpandedCall) { isExpandedCall = it }

        if (missingAccess.isNotEmpty()) {
            AppSectionSpacer()
            AppSectionTitle(stringResource(R.string.w4s_allow_permissions))
            AppListCard {
                missingAccess.forEachIndexed { index, item ->
                    if (index > 0) AppRowDivider()
                    AppNavRow(
                        title = item.title,
                        subtitle = item.description,
                        value = stringResource(R.string.w4s_allow),
                        glyph = item.glyph,
                        onClick = { callDisclosure = item }
                    )
                }
            }
        }

        AppSectionSpacer()
        StyleThisIslandCard(onClick = onStyleIsland, modifier = Modifier.appReveal(2))
        AppSectionSpacer()

        AppSectionTitle(stringResource(R.string.w4s_during_a_call))
        AppListCard(modifier = Modifier.appReveal(2)) {
            AppToggleRow(
                title = stringResource(R.string.w4s_incoming_call_banner),
                subtitle = stringResource(R.string.w4s_caller_name_photo_answer_and_decline),
                glyph = PillGlyph.Phone,
                checked = callBannerEnabled,
                onCheckedChange = { scope.launch { preferences.setCallBannerEnabled(it) } }
            )
            AppRowDivider()
            AppToggleRow(
                title = stringResource(R.string.w4s_call_duration_timer),
                subtitle = stringResource(R.string.w4s_live_ticking_timer_while_the_call),
                glyph = PillGlyph.Timer,
                checked = callTimerEnabled,
                onCheckedChange = { scope.launch { preferences.setCallTimerEnabled(it) } }
            )
            AppRowDivider()
            AppToggleRow(
                title = stringResource(R.string.w4s_after_call_screen),
                subtitle = stringResource(R.string.w4s_call_back_reply_remind_or_block),
                glyph = PillGlyph.History,
                checked = effectiveCallSummaryEnabled,
                onCheckedChange = { checked ->
                    scope.launch { preferences.setCallSummaryEnabled(checked) }
                }
            )
            if (effectiveCallSummaryEnabled) {
                AppRowDivider()
                if (callCustomizationPro) {
                    CloseTimePicker(
                        title = stringResource(R.string.w4s_call_summary_timeout),
                        seconds = callSummarySeconds,
                        presets = CALL_SUMMARY_PRESETS,
                        onChange = { scope.launch { preferences.setCallSummarySeconds(it) } }
                    )
                } else {
                    AppNavRow(
                        title = stringResource(R.string.w4s_call_summary_timeout),
                        subtitle = stringResource(R.string.call_summary_time_sub),
                        value = stringResource(R.string.settings_close_after_value, AuroraPreferences.DEFAULT_CALL_SUMMARY_SECONDS),
                        glyph = PillGlyph.Timer,
                        pro = true,
                        onClick = { showLock = true }
                    )
                }
            }
        }

        if (effectiveCallSummaryEnabled && callCustomizationPro) AppFootnote(stringResource(R.string.call_summary_time_sub))

        if (screeningAvailable || screeningHeld) {
            AppSectionSpacer()

            AppSectionTitle(stringResource(R.string.w4s_caller_identity))
            AppListCard(modifier = Modifier.appReveal(3)) {
                AppNavRow(
                    title = stringResource(R.string.w4s_call_screening_role),
                    subtitle = stringResource(
                        if (screeningHeld) R.string.w4s_shows_caller_details_more_reliably else R.string.w4s_show_caller_details_more_reliably
                    ),
                    value = stringResource(if (screeningHeld) R.string.w4s_enabled else R.string.w4s_optional),
                    glyph = PillGlyph.Shield,
                    accent = if (screeningHeld) AppTheme.colors.success else null,
                    onClick = {
                        CallScreeningRole.requestIntent(context)?.let(screeningLauncher::launch)
                    }
                )
            }
        }

        val oem = remember { AutoStartSettings.oemForDevice() }
        val isOemSupported = remember { AutoStartSettings.isSupported(context) }
        if (isOemSupported && oem != AutoStartOem.OTHER) {
            AppSectionSpacer()
            AppSectionTitle(stringResource(R.string.w4s_background_reliability))
            AppListCard(modifier = Modifier.appReveal(4)) {
                AppNavRow(
                    title = stringResource(R.string.w4s_background_protection_2, oem.displayName),
                    subtitle = stringResource(R.string.w4s_keep_call_detection_running_in_the),
                    glyph = PillGlyph.Battery,
                    value = stringResource(R.string.w4s_configure),
                    onClick = { AutoStartSettings.open(context) }
                )
            }
        }

        AppSectionSpacer()

        AppListCard {
            AppNavRow(
                title = stringResource(R.string.w4s_call_history),
                value = callRecords.size.toString(),
                glyph = PillGlyph.History,
                onClick = { showCallHistorySheet = true }
            )
            // Needs a real call to show; no row until there is one.
            callRecords.firstOrNull()?.let { latest ->
                AppRowDivider()
                AppNavRow(
                    title = stringResource(R.string.w4s_after_call_screen),
                    value = stringResource(R.string.settings_preview),
                    glyph = PillGlyph.Phone,
                    onClick = {
                        context.startActivity(com.blur.notch.notificationbar.ui.callend.CallEndActivity.intent(context, latest))
                    }
                )
            }
        }
        AppFootnote(stringResource(R.string.w4s_call_records_stay_on_this_device))
        QuietBannerPlacement(
            placement = AdPlacements.CALL_SETTINGS_BANNER,
            modifier = Modifier.padding(top = AppTheme.spacing.lg)
        )
    }

    if (showCallHistorySheet) {
        CallHistorySheet(
            records = callRecords,
            onDismiss = { showCallHistorySheet = false },
            onCallClick = { CallActionLauncher.openCall(context, it) },
            onClearHistory = { scope.launch { repository.clear() } }
        )
    }

    callDisclosure?.let { item ->
        com.blur.notch.notificationbar.ui.dialogs.PermissionExplanationSheet(
            permission = item,
            onDismiss = { callDisclosure = null },
            onGrantClick = {
                callDisclosure = null
                val perms = if (item.id == "contacts") listOf(android.Manifest.permission.READ_CONTACTS) else PermissionUtils.phonePermissions
                val activity = context as? android.app.Activity
                // Android shows no dialog after a permanent "Don't allow"; its settings page is the only way left.
                val blocked = item.id in askedAccess && activity != null && perms.any {
                    !PermissionUtils.hasRuntime(context, it) &&
                        !androidx.core.app.ActivityCompat.shouldShowRequestPermissionRationale(activity, it)
                }
                askedAccess += item.id
                if (blocked) PermissionUtils.openAppDetails(context) else callPermissionLauncher.launch(perms.toTypedArray())
            }
        )
    }
    if (showLock) {
        com.blur.notch.notificationbar.ui.dialogs.LockedFeaturePaywall(
            feature = com.blur.notch.notificationbar.data.premium.Feature.CALL_END_CUSTOMIZATION,
            surface = "call_settings",
            onUnlockPro = onNavigateToPremium,
            onDismiss = { showLock = false }
        )
    }
}

