package com.blur.notch.notificationbar.ui.components

import android.content.res.Configuration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density

// Reference sizes islands in sdp: values-swNNNdp buckets every 30dp from 330, 1sdp = bucket/300 dp.
fun referenceSdpFactor(smallestWidthDp: Int): Float =
    if (smallestWidthDp < 330) 1f else (smallestWidthDp.coerceAtMost(430) / 30 * 30) / 300f // unfolded: phone-sized island

@Composable
fun ReferenceSdpScale(enabled: Boolean, content: @Composable () -> Unit) {
    val configuration = LocalConfiguration.current
    val factor = if (enabled) referenceSdpFactor(configuration.smallestScreenWidthDp.coerceAtMost(PillIslandSpec.baselineWidthDp)) else PillIslandSpec.contentScale
    if (factor == 1f) {
        content()
        return
    }
    val density = LocalDensity.current
    val scaledDensity = remember(density, factor) { Density(density.density * factor, density.fontScale) }
    val scaledConfiguration = remember(configuration, factor) {
        Configuration(configuration).apply {
            screenWidthDp = (configuration.screenWidthDp / factor).toInt()
            screenHeightDp = (configuration.screenHeightDp / factor).toInt()
        }
    }
    CompositionLocalProvider(
        LocalDensity provides scaledDensity,
        LocalConfiguration provides scaledConfiguration,
        content = content,
    )
}
