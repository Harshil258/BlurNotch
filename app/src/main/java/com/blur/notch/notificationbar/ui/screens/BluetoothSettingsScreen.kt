package com.blur.notch.notificationbar.ui.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.BlurNotchPill
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.kit.AppButton
import com.blur.notch.notificationbar.ui.kit.AppFootnote
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppSectionSpacer
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppStage
import com.blur.notch.notificationbar.ui.kit.AppStatusPill
import com.blur.notch.notificationbar.ui.kit.AppTopBar
import com.blur.notch.notificationbar.ui.motion.appReveal
import com.blur.notch.notificationbar.ui.theme.AppTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.padding

@Composable
fun BluetoothSettingsScreen(
    onBack: () -> Unit,
    onStyleIsland: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isExpandedPreview by remember { mutableStateOf(true) }
    var isSimulating by remember { mutableStateOf(false) }

    val bluetoothManager = remember {
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    }
    val bluetoothAdapter: BluetoothAdapter? = remember { bluetoothManager?.adapter }
    val isBtEnabled = bluetoothAdapter?.isEnabled == true

    val stageTargetHeight = if (isExpandedPreview) 156.dp else 116.dp

    AppScreen(
        topBar = {
            AppTopBar(
                title = "Bluetooth & earbuds",
                subtitle = "Earbud connection and battery",
                onBack = onBack
            )
        }
    ) {
        AppStage(
            modifier = Modifier.appReveal(1),
            caption = if (isExpandedPreview) "Expanded · tap to toggle" else "Compact · tap to toggle",
            targetHeight = stageTargetHeight
        ) {
            UserIslandStyle {
                BlurNotchPill(
                    state = if (isExpandedPreview) IslandDemoState.EarbudsConnected
                    else IslandDemoState.BluetoothConnected,
                    onTap = { isExpandedPreview = !isExpandedPreview }
                )
            }
        }

        AppSectionSpacer()
        StyleThisIslandCard(onClick = onStyleIsland, modifier = Modifier.appReveal(2))
        AppSectionSpacer()

        AppSectionTitle("Status")
        AppListCard(modifier = Modifier.appReveal(2)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppText(
                    text = "Bluetooth",
                    style = AppTheme.typography.body,
                    color = AppTheme.colors.textPrimary
                )
                AppStatusPill(
                    text = if (isBtEnabled) "On" else "Off",
                    color = if (isBtEnabled) AppTheme.colors.success else AppTheme.colors.textTertiary
                )
            }
        }

        AppSectionSpacer()

        AppButton(
            text = if (isSimulating) "Connecting earbuds…" else "Test earbuds connection",
            glyph = PillGlyph.Earbuds,
            enabled = !isSimulating,
            onClick = {
                scope.launch {
                    isSimulating = true
                    isExpandedPreview = true
                    delay(3000)
                    isSimulating = false
                }
            }
        )
        AppFootnote("Detects Bluetooth headphones and headsets automatically.")
    }
}
