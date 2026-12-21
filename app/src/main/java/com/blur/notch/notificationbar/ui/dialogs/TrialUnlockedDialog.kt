package com.blur.notch.notificationbar.ui.dialogs

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.ui.kit.AppCheckList
import com.blur.notch.notificationbar.ui.kit.AppDialog
import com.blur.notch.notificationbar.ui.kit.AppDialogActions
import com.blur.notch.notificationbar.ui.kit.AppHeroArt
import com.blur.notch.notificationbar.ui.kit.AppHeroText
import com.blur.notch.notificationbar.ui.kit.AppInfoRow
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.motion.appReveal
import com.blur.notch.notificationbar.ui.theme.AppTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@Composable
fun TrialUnlockedDialog(
    remainingDays: Int = 7,
    onDismiss: () -> Unit,
    onExplore: () -> Unit = onDismiss
) {
    val endsOn = remember(remainingDays) {
        SimpleDateFormat("EEE, MMM d", Locale.getDefault())
            .format(Date(System.currentTimeMillis() + TimeUnit.DAYS.toMillis(remainingDays.toLong())))
    }
    val trialTitle = pluralStringResource(R.plurals.w4m_trial_title, remainingDays, remainingDays)
    AppDialog(
        onDismiss = onDismiss,
        title = trialTitle,
        glow = AppTheme.colors.pro,
        hero = {
            AppHeroArt(art = R.drawable.art_hero_crown, burstOnEnter = true)
            AppHeroText(
                pill = stringResource(R.string.w4m_trial_pill),
                pillDot = true,
                title = trialTitle,
                subtitle = stringResource(R.string.w4m_trial_subtitle)
            )
        },
        actions = { AppDialogActions(primary = stringResource(R.string.w4m_trial_start_exploring), onPrimary = onExplore) }
    ) {
        AppListCard(modifier = Modifier.appReveal(1)) {
            AppInfoRow(title = stringResource(R.string.w4m_trial_today), value = stringResource(R.string.w4m_trial_all_pro_on), valueColor = AppTheme.colors.pro)
            AppInfoRow(title = stringResource(R.string.w4m_trial_ends), value = endsOn)
        }
        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))
        AppCheckList(
            listOf(
                stringResource(R.string.w4m_trial_no_ads),
                stringResource(R.string.w4m_trial_custom_colours),
                stringResource(R.string.w4m_trial_every_style),
                stringResource(R.string.w4m_trial_gestures)
            ),
            modifier = Modifier.appReveal(2)
        )
    }
}
