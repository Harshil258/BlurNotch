package com.blur.notch.notificationbar.ui.dialogs

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.kit.AppCheckList
import com.blur.notch.notificationbar.ui.kit.AppDialog
import com.blur.notch.notificationbar.ui.kit.AppDialogActions
import com.blur.notch.notificationbar.ui.motion.appReveal
import com.blur.notch.notificationbar.R
import androidx.compose.ui.res.stringResource

/** Blocking update prompt: cannot be dismissed. */
@Composable
fun ForceUpdateDialog(
    onUpdateClick: () -> Unit,
    versionCode: Int? = null,
    notes: List<String> = emptyList()
) {
    AppDialog(
        onDismiss = {},
        title = stringResource(R.string.w4m_update_required_title),
        subtitle = notes.firstOrNull()
            ?: versionCode?.let { stringResource(R.string.w4m_update_required_version, it) }
            ?: stringResource(R.string.w4m_update_required_body),
        glyph = PillGlyph.Sparkles,
        dismissOnOutsideTap = false,
        actions = { AppDialogActions(primary = stringResource(R.string.w4m_update_action), onPrimary = onUpdateClick) }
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
            stringResource(R.string.w4m_update_change1),
            stringResource(R.string.w4m_update_change2),
            stringResource(R.string.w4m_update_change3)
        )
    }

    AppDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.w4m_update_available_title),
        subtitle = versionCode?.let { stringResource(R.string.w4m_update_available_version, it) } ?: stringResource(R.string.w4m_update_available_body),
        glyph = PillGlyph.Sparkles,
        actions = {
            AppDialogActions(
                primary = stringResource(R.string.w4m_update_action),
                onPrimary = onUpdateClick,
                secondary = stringResource(R.string.w4m_dlg_later),
                onSecondary = onDismiss
            )
        }
    ) {
        AppCheckList(visibleChanges, modifier = Modifier.appReveal(1))
    }
}
