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

@Composable
fun PrivacyRespectDialog(
    onDismiss: () -> Unit,
    onProceed: () -> Unit
) {
    AppDialog(
        onDismiss = onDismiss,
        title = "Your privacy comes first",
        subtitle = "Overlay and accessibility access only draw the island above your apps.",
        glyph = PillGlyph.Lock,
        actions = {
            AppDialogActions(primary = "I understand", onPrimary = onProceed, secondary = "Not now", onSecondary = onDismiss)
        }
    ) {
        AppCheckList(
            listOf(
                "We never read passwords, keystrokes, chats or payment details",
                "Everything is processed on your device",
                "The island never shows ads"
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
        title = "You're all set",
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
                title = "You're all set",
                subtitle = "Every permission is in place. Your island is live and ready for alerts."
            )
        },
        actions = { AppDialogActions(primary = "Get started", onPrimary = onContinue) }
    )
}

@Composable
fun QuickSetupPromptDialog(
    onCalibrateNow: () -> Unit,
    onSkipToHome: () -> Unit
) {
    AppDialog(
        onDismiss = onSkipToHome,
        title = "Fit the island to your camera?",
        subtitle = "Adjust its position and size so it sits right around your front camera.",
        glyph = PillGlyph.Controls,
        actions = {
            AppDialogActions(primary = "Calibrate", onPrimary = onCalibrateNow, secondary = "Later", onSecondary = onSkipToHome)
        }
    )
}
