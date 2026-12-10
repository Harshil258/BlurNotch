package com.blur.notch.notificationbar.ui.dialogs

import androidx.compose.runtime.Composable
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.kit.AppCheckList
import com.blur.notch.notificationbar.ui.kit.AppDialog
import com.blur.notch.notificationbar.ui.kit.AppDialogActions

@Composable
fun SensitiveContentDialog(
    onDismiss: () -> Unit,
    onEnableMasking: () -> Unit
) {
    AppDialog(
        onDismiss = onDismiss,
        title = "Hide private content when locked?",
        subtitle = "Codes and message previews stay hidden until you unlock.",
        glyph = PillGlyph.Shield,
        actions = {
            AppDialogActions(
                primary = "Hide",
                onPrimary = onEnableMasking,
                secondary = "Not now",
                onSecondary = onDismiss
            )
        }
    ) {
        AppCheckList(
            listOf(
                "Hides one-time and banking codes",
                "Shows \"Notification received\" instead of the preview",
                "Full text appears as soon as you unlock"
            )
        )
    }
}
