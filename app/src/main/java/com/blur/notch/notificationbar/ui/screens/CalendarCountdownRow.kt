package com.blur.notch.notificationbar.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.data.premium.Entitlements
import com.blur.notch.notificationbar.data.premium.Feature
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.dialogs.LockedFeaturePaywall
import com.blur.notch.notificationbar.ui.kit.AppDialog
import com.blur.notch.notificationbar.ui.kit.AppDialogActions
import com.blur.notch.notificationbar.ui.kit.AppToggleRow
import kotlinx.coroutines.launch

/**
 * D-132: "Meeting countdown" (Pro). Order on turn-on: Pro gate → a priming sheet that says what we read and why →
 * the system READ_CALENDAR prompt. Calendar is never asked for anywhere else. Denied twice → the row says access
 * is off and opens App info.
 */
@Composable
internal fun CalendarCountdownRow(onNavigateToPremium: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferences = remember { AuroraPreferences(context) }
    val entitlements = remember { Entitlements.getInstance(context) }
    val enabled by preferences.calendarCountdown.collectAsState(initial = false)
    val canUse by remember { entitlements.canUseFlow(Feature.CALENDAR_COUNTDOWN) }
        .collectAsState(initial = entitlements.canUse(Feature.CALENDAR_COUNTDOWN))
    fun granted() = context.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED
    var hasPermission by remember { mutableStateOf(granted()) }
    LifecycleResumeEffect(Unit) { hasPermission = granted(); onPauseOrDispose { } }
    var showLock by remember { mutableStateOf(false) }
    var showPrime by remember { mutableStateOf(false) }
    var deniedOnce by remember { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        hasPermission = ok
        if (!ok) deniedOnce = true
        scope.launch { preferences.setCalendarCountdown(ok) }
    }
    val openAppInfo = {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
    val on = enabled && canUse && hasPermission
    AppToggleRow(
        title = stringResource(R.string.calendar_countdown_title),
        subtitle = when {
            enabled && canUse && !hasPermission -> stringResource(R.string.calendar_countdown_access_off)
            !canUse -> stringResource(R.string.calendar_countdown_subtitle_pro)
            else -> stringResource(R.string.calendar_countdown_subtitle)
        },
        glyph = PillGlyph.History,
        checked = on,
        trailingLabel = if (canUse) null else stringResource(R.string.pro_mark),
        onCheckedChange = { turnOn ->
            when {
                !turnOn -> scope.launch { preferences.setCalendarCountdown(false) }
                !canUse -> showLock = true
                hasPermission -> scope.launch { preferences.setCalendarCountdown(true) }
                deniedOnce -> openAppInfo()
                else -> showPrime = true
            }
        }
    )
    if (showPrime) {
        AppDialog(
            onDismiss = { showPrime = false },
            title = stringResource(R.string.calendar_prime_title),
            subtitle = stringResource(R.string.calendar_prime_body),
            glyph = PillGlyph.History,
            actions = {
                AppDialogActions(
                    primary = stringResource(R.string.calendar_prime_allow),
                    onPrimary = {
                        showPrime = false
                        launcher.launch(Manifest.permission.READ_CALENDAR)
                    },
                    secondary = stringResource(R.string.upsell_not_now),
                    onSecondary = { showPrime = false }
                )
            }
        )
    }
    if (showLock) {
        LockedFeaturePaywall(
            feature = Feature.CALENDAR_COUNTDOWN,
            surface = "calendar_countdown",
            onUnlockPro = onNavigateToPremium,
            onDismiss = { showLock = false }
        )
    }
}
