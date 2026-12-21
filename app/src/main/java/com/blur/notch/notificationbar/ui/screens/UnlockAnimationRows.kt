package com.blur.notch.notificationbar.ui.screens

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.data.premium.Entitlements
import com.blur.notch.notificationbar.data.premium.Feature
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.dialogs.LockedFeaturePaywall
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppToggleRow
import kotlinx.coroutines.launch

/** Lock screen › unlock animation (free, existed without a switch) and the D-133 face scan phase (Pro). */
@Composable
internal fun UnlockAnimationRows(onNavigateToPremium: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferences = remember { AuroraPreferences(context) }
    val entitlements = remember { Entitlements.getInstance(context) }
    val unlockOn by preferences.liveAlertFaceUnlockEnabled.collectAsState(initial = true)
    val scanOn by preferences.unlockScan.collectAsState(initial = false)
    val canUse by remember { entitlements.canUseFlow(Feature.UNLOCK_SCAN) }
        .collectAsState(initial = entitlements.canUse(Feature.UNLOCK_SCAN))
    var showLock by remember { mutableStateOf(false) }
    AppToggleRow(
        title = stringResource(R.string.unlock_animation_title),
        subtitle = stringResource(R.string.unlock_animation_subtitle),
        glyph = PillGlyph.FaceCheck,
        checked = unlockOn,
        onCheckedChange = { scope.launch { preferences.setLiveAlertFaceUnlockEnabled(it) } }
    )
    AppRowDivider()
    AppToggleRow(
        title = stringResource(R.string.unlock_scan_title),
        subtitle = stringResource(if (canUse) R.string.unlock_scan_subtitle else R.string.unlock_scan_subtitle_pro),
        glyph = PillGlyph.FaceCheck,
        checked = scanOn && canUse && unlockOn,
        enabled = unlockOn,
        trailingLabel = if (canUse) null else "PRO",
        onCheckedChange = { on ->
            if (on && !canUse) showLock = true else scope.launch { preferences.setUnlockScan(on) }
        }
    )
    if (showLock) {
        LockedFeaturePaywall(
            feature = Feature.UNLOCK_SCAN,
            surface = "unlock_scan",
            onUnlockPro = onNavigateToPremium,
            onDismiss = { showLock = false }
        )
    }
}
