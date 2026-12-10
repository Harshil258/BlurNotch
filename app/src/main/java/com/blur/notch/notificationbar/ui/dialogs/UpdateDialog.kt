package com.blur.notch.notificationbar.ui.dialogs

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.kit.AppCheckList
import com.blur.notch.notificationbar.ui.kit.AppDialog
import com.blur.notch.notificationbar.ui.kit.AppDialogActions
import com.blur.notch.notificationbar.ui.motion.appReveal

/** Blocking update prompt: cannot be dismissed. */
@Composable
fun ForceUpdateDialog(
    onUpdateClick: () -> Unit,
    versionCode: Int? = null,
    notes: List<String> = emptyList()
) {
    AppDialog(
        onDismiss = {},
        title = "Update required",
        subtitle = notes.firstOrNull()
            ?: versionCode?.let { "Version $it or newer keeps the island showing alerts." }
            ?: "This version can stop the island from showing alerts. Update to continue.",
        glyph = PillGlyph.Sparkles,
        dismissOnOutsideTap = false,
        actions = { AppDialogActions(primary = "Update", onPrimary = onUpdateClick) }
    )
}

/** Optional update prompt with a changelog. */
@Composable
fun SoftUpdateDialog(
    onUpdateClick: () -> Unit,
    onDismiss: () -> Unit,
    versionCode: Int? = null,
    changes: List<String> = emptyList()
) {
    val visibleChanges = changes.ifEmpty {
        listOf(
            "Redesigned interface across every screen",
            "Smoother island expand and collapse",
            "Fixes for notification previews"
        )
    }

    AppDialog(
        onDismiss = onDismiss,
        title = "Update available",
        subtitle = versionCode?.let { "Version $it is ready on Google Play." } ?: "A new version is ready on Google Play.",
        glyph = PillGlyph.Sparkles,
        actions = {
            AppDialogActions(
                primary = "Update",
                onPrimary = onUpdateClick,
                secondary = "Later",
                onSecondary = onDismiss
            )
        }
    ) {
        AppCheckList(visibleChanges, modifier = Modifier.appReveal(1))
    }
}
