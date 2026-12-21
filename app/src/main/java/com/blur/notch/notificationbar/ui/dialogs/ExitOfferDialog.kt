package com.blur.notch.notificationbar.ui.dialogs

import androidx.compose.runtime.Composable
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
    val subtitle = yearlySavePercent?.let { "Yearly saves $it% over shorter plans." }
        ?: "Or pay once with Lifetime and keep Pro."
    AppDialog(
        onDismiss = onDismiss,
        title = "Before you go",
        glow = AppTheme.colors.pro,
        hero = {
            AppHeroArt(art = R.drawable.art_hero_gift)
            AppHeroText(pill = "PRO", title = "Before you go", subtitle = subtitle)
        },
        actions = {
            AppDialogActions(
                primary = "See plans",
                primaryStyle = AppButtonStyle.Pro,
                primaryGlyph = PillGlyph.Crown,
                onPrimary = onSeePlans,
                secondary = "Maybe later",
                onSecondary = onDismiss
            )
        }
    )
}
