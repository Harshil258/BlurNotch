package com.blur.notch.notificationbar.ui.screens

import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.ui.components.QuietBannerPlacement
import com.blur.notch.notificationbar.data.premium.AdPlacements
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.blur.notch.notificationbar.ui.kit.AppButton
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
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
    var callDisclosuresSeen by remember { mutableStateOf(emptySet<String>()) }
    fun nextCallDisclosure() = listOf(phoneCallsItem(context), contactsItem(context))
        .firstOrNull { !it.isGranted && it.id !in callDisclosuresSeen }
    val callPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { callDisclosure = nextCallDisclosure() }
    LaunchedEffect(Unit) { callDisclosure = nextCallDisclosure() }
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
            caption = if (isExpandedCall) stringResource(R.string.onb_tap_collapse) else stringResource(R.string.onb_tap_expand),
            targetHeight = stageTargetHeight
        ) {
            UserIslandStyle {
                BlurNotchPill(
                    state = if (isExpandedCall) IslandDemoState.CallExpanded else IslandDemoState.CallCompact,
                    onTap = { isExpandedCall = !isExpandedCall }
                )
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
                AppNavRow(
                    title = stringResource(R.string.w4s_call_summary_timeout),
                    subtitle = if (callCustomizationPro) stringResource(R.string.w4s_closes_after_6_seconds) else stringResource(R.string.w4s_customize_auto_dismiss_and_quick_actions),
                    glyph = PillGlyph.Timer,
                    value = if (callCustomizationPro) "6s" else stringResource(R.string.pro_mark),
                    accent = if (callCustomizationPro) AppTheme.colors.accent else AppTheme.colors.textTertiary,
                    onClick = {
                        if (!callCustomizationPro) showLock = true
                    }
                )
            }
        }

        AppSectionSpacer()

        AppSectionTitle(stringResource(R.string.w4s_caller_identity))
        AppListCard(modifier = Modifier.appReveal(3)) {
            AppNavRow(
                title = stringResource(R.string.w4s_call_screening_role),
                subtitle = when {
                    screeningHeld -> stringResource(R.string.w4s_shows_caller_details_more_reliably)
                    screeningAvailable -> stringResource(R.string.w4s_show_caller_details_more_reliably)
                    else -> stringResource(R.string.w4s_not_available_on_this_device)
                },
                value = when {
                    screeningHeld -> stringResource(R.string.w4s_enabled)
                    screeningAvailable -> stringResource(R.string.w4s_optional)
                    else -> stringResource(R.string.w4s_unavailable)
                },
                glyph = PillGlyph.Shield,
                accent = if (screeningHeld) AppTheme.colors.success else AppTheme.colors.accent,
                onClick = {
                    CallScreeningRole.requestIntent(context)?.let(screeningLauncher::launch)
                }
            )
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

        AppSectionTitle(stringResource(R.string.settings_preview))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
        ) {
            AppButton(
                text = stringResource(R.string.w4s_after_call_screen),
                glyph = PillGlyph.Phone,
                style = AppButtonStyle.Secondary,
                fillMaxWidth = false,
                modifier = Modifier.weight(1f),
                enabled = callRecords.isNotEmpty(),
                onClick = {
                    callRecords.firstOrNull()?.let {
                        context.startActivity(com.blur.notch.notificationbar.ui.callend.CallEndActivity.intent(context, it))
                    }
                }
            )
            AppButton(
                text = stringResource(R.string.w4s_call_history),
                glyph = PillGlyph.History,
                style = AppButtonStyle.Secondary,
                fillMaxWidth = false,
                modifier = Modifier.weight(1f),
                onClick = { showCallHistorySheet = true }
            )
        }

        Spacer(modifier = Modifier.height(AppTheme.spacing.sm))

        AppButton(
            text = stringResource(R.string.w4s_test_an_incoming_call),
            glyph = PillGlyph.Phone,
            onClick = { isExpandedCall = true }
        )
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
            onDismiss = {
                callDisclosuresSeen = callDisclosuresSeen + item.id
                callDisclosure = nextCallDisclosure()
            },
            onGrantClick = {
                callDisclosuresSeen = callDisclosuresSeen + item.id
                callDisclosure = null
                val perms = if (item.id == "contacts") listOf(android.Manifest.permission.READ_CONTACTS) else PermissionUtils.phonePermissions
                callPermissionLauncher.launch(perms.toTypedArray())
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

