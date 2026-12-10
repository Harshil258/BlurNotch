package com.blur.notch.notificationbar.ui.dialogs

import androidx.compose.runtime.Composable
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.data.premium.RewardedPassPolicy
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
import com.blur.notch.notificationbar.ui.kit.AppDialog
import com.blur.notch.notificationbar.ui.kit.AppDialogActions
import com.blur.notch.notificationbar.ui.kit.AppHeroArt
import com.blur.notch.notificationbar.ui.kit.AppHeroText
import com.blur.notch.notificationbar.ui.theme.AppTheme

/** [passHours] null hides the rewarded option; [yearlySavePercent] is the real Play saving or null. */
@Composable
fun ExitOfferDialog(
    passHours: Int?,
    yearlySavePercent: Int?,
    onDismiss: () -> Unit,
    onWatchAdFreePass: () -> Unit,
    onSeePlans: () -> Unit
) {
    val pass = passHours?.let(RewardedPassPolicy::durationLabel)
    val subtitle = listOfNotNull(
        pass?.let { "Watch one short ad for $it of Pro features." },
        yearlySavePercent?.let { "Yearly saves $it% over shorter plans." }
            ?: "Or pay once with Lifetime and keep Pro."
    ).joinToString(" ")
    AppDialog(
        onDismiss = onDismiss,
        title = "Before you go",
        glow = AppTheme.colors.pro,
        hero = {
            AppHeroArt(art = R.drawable.art_hero_gift)
            AppHeroText(
                pill = if (pass != null) "FREE PASS" else "PRO",
                title = "Before you go",
                subtitle = subtitle
            )
        },
        actions = {
            if (pass != null) {
                AppDialogActions(
                    primary = "Watch an ad · $pass of Pro",
                    primaryStyle = AppButtonStyle.Pro,
                    primaryGlyph = PillGlyph.Play,
                    onPrimary = onWatchAdFreePass,
                    secondary = "See plans",
                    onSecondary = onSeePlans,
                    tertiary = "Maybe later",
                    onTertiary = onDismiss
                )
            } else {
                AppDialogActions(
                    primary = "See plans",
                    primaryStyle = AppButtonStyle.Pro,
                    primaryGlyph = PillGlyph.Crown,
                    onPrimary = onSeePlans,
                    secondary = "Maybe later",
                    onSecondary = onDismiss
                )
            }
        }
    )
}
