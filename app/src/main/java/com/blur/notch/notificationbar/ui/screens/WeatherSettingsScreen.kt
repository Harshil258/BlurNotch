package com.blur.notch.notificationbar.ui.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.BlurNotchPill
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.kit.AppButton
import com.blur.notch.notificationbar.ui.kit.AppFootnote
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppSectionSpacer
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppStage
import com.blur.notch.notificationbar.ui.kit.AppToggleRow
import com.blur.notch.notificationbar.ui.kit.AppTopBar
import com.blur.notch.notificationbar.ui.motion.appReveal
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun WeatherSettingsScreen(
    onBack: () -> Unit,
    onStyleIsland: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferences = remember { AuroraPreferences(context) }

    val weatherEnabled by preferences.weatherEnabled.collectAsState(initial = true)

    var isExpandedPreview by remember { mutableStateOf(true) }
    var isSimulating by remember { mutableStateOf(false) }

    val stageTargetHeight = if (isExpandedPreview) 156.dp else 116.dp

    AppScreen(
        topBar = {
            AppTopBar(
                title = "Live weather",
                subtitle = "Forecast and temperature",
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
                    state = if (isExpandedPreview) IslandDemoState.WeatherExpanded
                    else IslandDemoState.Minimal,
                    onTap = { isExpandedPreview = !isExpandedPreview }
                )
            }
        }

        AppSectionSpacer()
        StyleThisIslandCard(onClick = onStyleIsland, modifier = Modifier.appReveal(2))
        AppSectionSpacer()

        AppSectionTitle("Display")
        AppListCard(modifier = Modifier.appReveal(3)) {
            AppToggleRow(
                title = "Show weather",
                subtitle = "Temperature and conditions",
                glyph = PillGlyph.Sparkles,
                checked = weatherEnabled,
                onCheckedChange = { scope.launch { preferences.setWeatherEnabled(it) } }
            )
        }

        AppSectionSpacer()

        AppButton(
            text = if (isSimulating) "Updating weather…" else "Refresh weather preview",
            glyph = PillGlyph.Reset,
            enabled = !isSimulating,
            onClick = {
                scope.launch {
                    isSimulating = true
                    delay(2000)
                    isSimulating = false
                }
            }
        )
        AppFootnote("Your location is only used to fetch the forecast.")
    }
}
