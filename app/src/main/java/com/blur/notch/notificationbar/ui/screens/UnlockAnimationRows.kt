package com.blur.notch.notificationbar.ui.screens

import androidx.compose.foundation.background
import com.blur.notch.notificationbar.ui.kit.AppOptionCard
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.data.premium.Entitlements
import com.blur.notch.notificationbar.data.premium.Feature
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.island.system.FaceScanCard
import com.blur.notch.notificationbar.ui.island.system.FaceScanStyles
import com.blur.notch.notificationbar.ui.kit.AppStage
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion
import com.blur.notch.notificationbar.ui.theme.AppTheme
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
    val scanStyle by preferences.unlockScanStyle.collectAsState(initial = FaceScanStyles.SWEEP)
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
        trailingLabel = if (canUse) null else stringResource(R.string.pro_mark),
        onCheckedChange = { on ->
            if (on && !canUse) showLock = true else scope.launch { preferences.setUnlockScan(on) }
        }
    )
    // P2-2 style picker: live preview on the stage + one illustrated card per look (Pro, with the scan).
    if (unlockOn) {
        AppRowDivider()
        Column(
            Modifier.fillMaxWidth().padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
        ) {
            AppText(text = stringResource(R.string.unlock_scan_style_title), style = AppTheme.typography.body)
            AppStage(caption = stringResource(R.string.unlock_scan_style_caption, stringResource(scanStyleLabel(scanStyle))), targetHeight = 104.dp) {
                com.blur.notch.notificationbar.ui.components.BlurNotchPill(
                    state = com.blur.notch.notificationbar.ui.components.IslandDemoState.FaceUnlockCompact,
                    liveActivityInfo = com.blur.notch.notificationbar.data.model.LiveActivityInfo(
                        id = "unlock_scan_preview",
                        kind = com.blur.notch.notificationbar.data.model.LiveActivityKind.FACE_UNLOCK,
                        title = "",
                        subtitle = scanStyle,
                        sourceStyle = com.blur.notch.notificationbar.ui.island.system.FACE_SCAN_STYLE
                    )
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)) {
                FaceScanStyles.ALL.forEach { style ->
                    ScanStyleCard(
                        style = style,
                        selected = style == FaceScanStyles.orDefault(scanStyle),
                        locked = !canUse,
                        modifier = Modifier.weight(1f),
                        onClick = { if (!canUse) showLock = true else scope.launch { preferences.setUnlockScanStyle(style) } }
                    )
                }
            }
        }
    }
    // P2-10: lock morph, free, default off.
    val lockMorphOn by preferences.lockMorph.collectAsState(initial = false)
    AppRowDivider()
    AppToggleRow(
        title = stringResource(R.string.settings_lock_morph_title),
        subtitle = stringResource(R.string.settings_lock_morph_subtitle),
        glyph = PillGlyph.Lock,
        checked = lockMorphOn,
        onCheckedChange = { scope.launch { preferences.setLockMorph(it) } }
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

private fun scanStyleLabel(style: String): Int = when (FaceScanStyles.orDefault(style)) {
    FaceScanStyles.RING -> R.string.unlock_scan_style_ring
    FaceScanStyles.DOTS -> R.string.unlock_scan_style_dots
    else -> R.string.unlock_scan_style_sweep
}

/** Illustrated option card: the look itself (static mini) + its name (W3-OptionCard primitive). */
@Composable
private fun ScanStyleCard(style: String, selected: Boolean, locked: Boolean, modifier: Modifier, onClick: () -> Unit) {
    AppOptionCard(
        title = stringResource(scanStyleLabel(style)) + if (locked) " · " + stringResource(R.string.pro_mark) else "",
        selected = selected,
        onClick = onClick,
        modifier = modifier
    ) {
        Box(Modifier.size(52.dp).clip(RoundedCornerShape(AppTheme.radius.lg)).background(Color.Black), contentAlignment = Alignment.Center) {
            CompositionLocalProvider(LocalReducedMotion provides true) { FaceScanCard(style = style, glyphSize = 36.dp) }
        }
    }
}
