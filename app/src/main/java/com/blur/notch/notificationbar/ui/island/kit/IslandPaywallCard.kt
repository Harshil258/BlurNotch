package com.blur.notch.notificationbar.ui.island.kit

import com.blur.notch.notificationbar.data.premium.RewardedPassPolicy
import com.blur.notch.notificationbar.data.release.AppReleaseRuntimeConfig
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.island.expanded.IslandExpandedScaffold
import com.blur.notch.notificationbar.ui.island.tokens.IslandLayout
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * The one premium surface (D-30): brand tile, honest entitlement badge, value-first perks,
 * one gradient CTA plus one secondary. [hoursRemaining] null = upsell, 0 = ended, >0 = countdown.
 */
@Composable
fun IslandPaywallCard(
    hoursRemaining: Int?,
    onUnlock: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    onWatchAd: (() -> Unit)? = null,
) {
    val (badge, subtitle) = when {
        hoursRemaining == null -> null to "Style every island, Pro presets, no ads"
        hoursRemaining <= 0 -> ("TRIAL ENDED" to IslandAccent.red) to "Your Pro styles are paused"
        else -> ("${hoursRemaining}H LEFT" to IslandAccent.orange) to "Your Pro styles pause in $hoursRemaining h"
    }
    val passLabel = RewardedPassPolicy.durationLabel(AppReleaseRuntimeConfig.current().rewardedPassHours.coerceIn(1, 168))
    IslandExpandedScaffold(
        modifier = modifier,
        title = "Blur notch notification bar Pro",
        titleBadge = {
            if (badge == null) IslandBadge("PRO", IslandAccent.purple, filled = IslandAccent.premium)
            else IslandBadge(badge.first, badge.second)
        },
        subtitle = subtitle,
        leading = { IslandGlyphTile(PillGlyph.Crown, IslandAccent.purple, brand = true) },
        onClose = onDismiss,
        body = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                IslandPerk("Style Studio")
                IslandPerk("Pro presets")
                IslandPerk("No ads")
            }
        },
        actions = {
            IslandButton("Unlock Pro", onUnlock, Modifier.weight(1f), IslandButtonStyle.Premium, PillGlyph.Crown)
            if (onWatchAd != null) IslandButton("Get $passLabel free", onWatchAd, Modifier.weight(1f), IslandButtonStyle.Neutral, PillGlyph.Play)
            else IslandTextButton("Not now", onDismiss)
        }
    )
}
