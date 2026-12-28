package com.blur.notch.notificationbar.ui.island.kit

import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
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
        // The perks row below already says what Pro gives; a subtitle repeating it was cut off.
        hoursRemaining == null -> null to null
        hoursRemaining <= 0 -> (stringResource(R.string.w4i_i_trial_ended) to IslandAccent.red) to stringResource(R.string.w4i_i_pro_paused)
        else -> (stringResource(R.string.w4i_i_hours_left, hoursRemaining) to IslandAccent.orange) to stringResource(R.string.w4i_i_pro_pause_in, hoursRemaining)
    }
    val passLabel = RewardedPassPolicy.durationLabel(AppReleaseRuntimeConfig.current().rewardedPassHours.coerceIn(1, 168))
    IslandExpandedScaffold(
        modifier = modifier,
        title = "Blur Notch Pro",
        titleBadge = {
            if (badge == null) IslandBadge("PRO", IslandAccent.purple, filled = IslandAccent.premium)
            else IslandBadge(badge.first, badge.second)
        },
        subtitle = subtitle,
        leading = { IslandGlyphTile(PillGlyph.Crown, IslandAccent.purple, brand = true) },
        onClose = onDismiss,
        body = {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                IslandPerk(stringResource(R.string.w4i_i_style_studio))
                IslandPerk(stringResource(R.string.w4i_i_pro_presets))
                IslandPerk(stringResource(R.string.w4i_i_no_ads))
            }
        },
        actions = {
            IslandButton(stringResource(R.string.w4i_i_unlock_pro), onUnlock, Modifier.weight(1f), IslandButtonStyle.Premium, PillGlyph.Crown)
            if (onWatchAd != null) IslandButton(stringResource(R.string.w4i_i_get_pass_free, passLabel), onWatchAd, Modifier.weight(1f), IslandButtonStyle.Neutral, PillGlyph.Play)
            else IslandTextButton(stringResource(R.string.upsell_not_now), onDismiss)
        }
    )
}
