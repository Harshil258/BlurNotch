package com.blur.notch.notificationbar.ui.dialogs

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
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
    AppDialog(
        onDismiss = onDismiss,
        title = "Your $remainingDays-day trial is on",
        glow = AppTheme.colors.pro,
        hero = {
            AppHeroArt(art = R.drawable.art_hero_crown, burstOnEnter = true)
            AppHeroText(
                pill = "PRO TRIAL",
                pillDot = true,
                title = "Your $remainingDays-day trial is on",
                subtitle = "Every Pro feature is unlocked on this device. No payment needed."
            )
        },
        actions = { AppDialogActions(primary = "Start exploring", onPrimary = onExplore) }
    ) {
        AppListCard(modifier = Modifier.appReveal(1)) {
            AppInfoRow(title = "Today", value = "All Pro on", valueColor = AppTheme.colors.pro)
            AppInfoRow(title = "Trial ends", value = endsOn)
        }
        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))
        AppCheckList(
            listOf(
                "No ads",
                "Custom colours and border glow",
                "Every compact and expanded style",
                "Gestures and multi-action shortcuts"
            ),
            modifier = Modifier.appReveal(2)
        )
    }
}
