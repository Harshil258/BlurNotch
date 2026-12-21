package com.blur.notch.notificationbar.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.kit.AppCheckList
import com.blur.notch.notificationbar.ui.kit.AppHero
import com.blur.notch.notificationbar.ui.kit.AppHeroText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.kit.AppDialog
import com.blur.notch.notificationbar.ui.kit.AppDialogActions
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.blur.notch.notificationbar.R
import androidx.compose.ui.res.stringResource

@Composable
fun PrivacyRespectDialog(
    onDismiss: () -> Unit,
    onProceed: () -> Unit
) {
    AppDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.w4m_setup_privacy_title),
        subtitle = stringResource(R.string.w4m_setup_privacy_subtitle),
        glyph = PillGlyph.Lock,
        actions = {
            AppDialogActions(primary = stringResource(R.string.w4m_setup_understand), onPrimary = onProceed, secondary = stringResource(R.string.upsell_not_now), onSecondary = onDismiss)
        }
    ) {
        AppCheckList(
            listOf(
                stringResource(R.string.w4m_setup_privacy_p1),
                stringResource(R.string.w4m_setup_privacy_p2),
                stringResource(R.string.w4m_setup_privacy_p3)
            )
        )
    }
}

@Composable
fun SetupCompleteDialog(
    onDismiss: () -> Unit,
    onContinue: () -> Unit
) {
    val success = AppTheme.colors.success
    AppDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.w4m_setup_done_title),
        glow = success,
        hero = {
            AppHero(glow = success, burstOnEnter = true) {
                Box(
                    modifier = Modifier
                        .size(AppTheme.size.buttonLarge + AppTheme.spacing.lg)
                        .clip(CircleShape)
                        .background(success),
                    contentAlignment = Alignment.Center
                ) {
                    PillIcon(glyph = PillGlyph.Check, tint = AppTheme.colors.onAccent, size = AppTheme.size.icon + AppTheme.spacing.md)
                }
            }
            AppHeroText(
                title = stringResource(R.string.w4m_setup_done_title),
                subtitle = stringResource(R.string.w4m_setup_done_subtitle)
            )
        },
        actions = { AppDialogActions(primary = stringResource(R.string.onb_get_started), onPrimary = onContinue) }
    )
}

@Composable
fun QuickSetupPromptDialog(
    onCalibrateNow: () -> Unit,
    onSkipToHome: () -> Unit
) {
    AppDialog(
        onDismiss = onSkipToHome,
        title = stringResource(R.string.w4m_setup_calibrate_title),
        subtitle = stringResource(R.string.w4m_setup_calibrate_subtitle),
        glyph = PillGlyph.Controls,
        actions = {
            AppDialogActions(primary = stringResource(R.string.w4m_setup_calibrate), onPrimary = onCalibrateNow, secondary = stringResource(R.string.w4m_dlg_later), onSecondary = onSkipToHome)
        }
    )
}
