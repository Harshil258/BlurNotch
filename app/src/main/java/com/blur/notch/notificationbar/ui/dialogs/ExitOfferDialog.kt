package com.blur.notch.notificationbar.ui.dialogs

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
import com.blur.notch.notificationbar.ui.kit.AppDialog
import com.blur.notch.notificationbar.ui.kit.AppDialogActions
import com.blur.notch.notificationbar.ui.kit.AppHeroArt
import com.blur.notch.notificationbar.ui.kit.AppHeroText
import com.blur.notch.notificationbar.ui.theme.AppTheme

/** [yearlySavePercent] is the real Play saving or null. D-142 (M-16): the rewarded all-Pro pass option is gone. */
@Composable
fun ExitOfferDialog(
    yearlySavePercent: Int?,
    onDismiss: () -> Unit,
    onSeePlans: () -> Unit
) {
    val subtitle = yearlySavePercent?.let { stringResource(R.string.w4m_exitoffer_yearly_saves, it) }
        ?: stringResource(R.string.w4m_exitoffer_lifetime)
    val title = stringResource(R.string.w4m_exitoffer_title)
    AppDialog(
        onDismiss = onDismiss,
        title = title,
        glow = AppTheme.colors.pro,
        hero = {
            AppHeroArt(art = R.drawable.art_hero_gift)
            AppHeroText(pill = stringResource(R.string.pro_mark), title = title, subtitle = subtitle)
        },
        actions = {
            AppDialogActions(
                primary = stringResource(R.string.upsell_see_plans),
                primaryStyle = AppButtonStyle.Pro,
                primaryGlyph = PillGlyph.Crown,
                onPrimary = onSeePlans,
                secondary = stringResource(R.string.w4m_exitoffer_maybe_later),
                onSecondary = onDismiss
            )
        }
    )
}
