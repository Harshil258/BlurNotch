package com.blur.notch.notificationbar.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.kit.AppDialogActions
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppSheet
import com.blur.notch.notificationbar.ui.theme.AppTheme

private data class AccessibilityUse(val glyph: PillGlyph, val title: String, val detail: String)

private val accessibilityUses = listOf(
    AccessibilityUse(
        PillGlyph.Notch,
        "Show the island over every app",
        "Android only lets an accessibility service draw above the status bar, other apps and the lock screen. This is how the island sits around your front camera."
    ),
    AccessibilityUse(
        PillGlyph.Expand,
        "Hide the island when it would get in the way",
        "The API tells Blur Notch which app is in front and which windows are on screen. Blur Notch uses this only to step aside on the notification shade, permission and other system screens, full-screen videos and games, and apps you add to Hide in apps. It also hides a download, ride, call or song while you are in the app that shows it (you can turn this off in Notifications)."
    ),
    AccessibilityUse(
        PillGlyph.Sparkles,
        "Quick controls shortcuts",
        "When you tap a Quick controls shortcut, or use an island gesture you set up in Gestures, Blur Notch runs that one action: Back, Home, Recent apps, notification shade, Quick settings, power menu, lock screen or screenshot. Android saves the screenshot; Blur Notch never sees it."
    )
)

private val accessibilityData = listOf(
    "The package name of the app in front (for example, com.android.chrome)",
    "The type, position and size of the windows on screen, and the title of Android's own windows (for example, the notification shade)"
)

private val accessibilityNever = listOf(
    "Read the text, images or other content inside any app or window",
    "Read what you type or which keys you press, including passwords and messages",
    "Tap, swipe or type for you, or change your settings",
    "Run any action you did not start yourself"
)

/**
 * Play prominent disclosure for the AccessibilityService API (D-84). Every path to the system
 * Accessibility settings must pass through this sheet and its explicit "Agree".
 */
@Composable
fun AccessibilityDisclosureSheet(
    isGranted: Boolean,
    onDismiss: () -> Unit,
    onAgree: () -> Unit
) {
    AppSheet(
        onDismiss = onDismiss,
        title = "Accessibility Service API",
        subtitle = "Required to show the island",
        glyph = PillGlyph.Notch,
        actions = {
            AppDialogActions(
                primary = if (isGranted) "Open settings" else "Agree",
                onPrimary = onAgree,
                secondary = "Not now",
                onSecondary = onDismiss
            )
        }
    ) {
        Column(
            Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md)
        ) {
            AppText(
                "Blur Notch uses Android's AccessibilityService API to show the Dynamic Island around your front camera. Blur Notch is not an accessibility tool. It uses this API only for the three features below, and the island cannot appear without it.",
                style = AppTheme.typography.body,
                color = AppTheme.colors.textPrimary
            )

            Heading("Why Blur Notch needs it")
            AppListCard {
                accessibilityUses.forEachIndexed { index, use ->
                    if (index > 0) AppRowDivider()
                    UseRow(use)
                }
            }

            Heading("Data the API gives Blur Notch")
            BulletCard(accessibilityData, PillGlyph.Check, AppTheme.colors.textSecondary)

            Heading("What Blur Notch never does")
            BulletCard(accessibilityNever, PillGlyph.Close, AppTheme.colors.error)

            Heading("How this data is used and shared")
            Body(
                "It is used only on your phone, at the moment it arrives, to run the features above. It is not saved or logged, and it is never sent to us or shared with anyone, including our analytics (Firebase) and advertising (Google AdMob) partners."
            )

            Heading("Your choice")
            Body(
                "Tap Agree to open Android's Accessibility settings, then open Installed apps › Blur Notch and turn it on. Leave the accessibility shortcut off. If you tap Not now, the island will not appear, but the rest of the app keeps working and you can come back here at any time. You can turn Blur Notch off whenever you like in Settings › Accessibility."
            )
        }
    }
}

@Composable
private fun UseRow(use: AccessibilityUse) {
    Row(Modifier.fillMaxWidth().padding(AppTheme.layout.cardPadding)) {
        PillIcon(glyph = use.glyph, tint = AppTheme.colors.accent, size = AppTheme.size.iconSmall)
        Spacer(Modifier.width(AppTheme.spacing.md))
        Column(verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.xxs)) {
            AppText(use.title, style = AppTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = AppTheme.colors.textPrimary)
            AppText(use.detail, style = AppTheme.typography.caption, color = AppTheme.colors.textSecondary)
        }
    }
}

@Composable
private fun BulletCard(items: List<String>, glyph: PillGlyph, tint: Color) {
    AppListCard {
        Column(
            Modifier.fillMaxWidth().padding(AppTheme.layout.cardPadding),
            verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
        ) {
            items.forEach { item ->
                Row {
                    PillIcon(glyph = glyph, tint = tint, size = AppTheme.size.iconSmall)
                    Spacer(Modifier.width(AppTheme.spacing.sm))
                    AppText(item, style = AppTheme.typography.bodySmall, color = AppTheme.colors.textSecondary)
                }
            }
        }
    }
}

@Composable
private fun Heading(text: String) {
    AppText(text, style = AppTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = AppTheme.colors.textPrimary)
}

@Composable
private fun Body(text: String) {
    AppText(text, style = AppTheme.typography.bodySmall, color = AppTheme.colors.textSecondary)
}
