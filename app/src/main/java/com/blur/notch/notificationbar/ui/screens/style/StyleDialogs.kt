package com.blur.notch.notificationbar.ui.screens.style

import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import com.blur.notch.notificationbar.data.analytics.StyleAnalytics
import com.blur.notch.notificationbar.data.style.IslandStyleSheet
import com.blur.notch.notificationbar.data.style.StyleCodec
import com.blur.notch.notificationbar.data.style.StylePreset
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.IslandDemoState
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
import com.blur.notch.notificationbar.ui.kit.AppDialog
import com.blur.notch.notificationbar.ui.kit.AppDialogActions
import com.blur.notch.notificationbar.ui.kit.AppStage
import com.blur.notch.notificationbar.ui.theme.AppTheme

private const val MAX_PRESET_NAME = 24

internal fun Context.styleToast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

internal fun Context.shareStylePreset(preset: StylePreset, method: String) {
    val text = StyleCodec.encode(preset)
    runCatching {
        startActivity(
            Intent.createChooser(
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, getString(R.string.w4h_share_style_subject, preset.name))
                    putExtra(Intent.EXTRA_TEXT, text)
                },
                getString(R.string.style_share_chooser),
            )
        )
    }.onSuccess { StyleAnalytics.presetExported(this, method) }
}

@Composable
private fun StyleTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    label: String,
    singleLine: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(AppTheme.radius.lg)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(AppTheme.colors.surfaceElevated)
            .border(AppTheme.stroke.hairline, AppTheme.colors.border, shape)
            .padding(AppTheme.spacing.lg)
    ) {
        if (value.isEmpty()) {
            AppText(text = placeholder, style = AppTheme.typography.bodySmall, color = AppTheme.colors.textTertiary)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            singleLine = singleLine,
            maxLines = if (singleLine) 1 else 6,
            keyboardOptions = KeyboardOptions(
                capitalization = if (singleLine) KeyboardCapitalization.Words else KeyboardCapitalization.None,
                imeAction = ImeAction.Done,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = label },
            textStyle = AppTheme.typography.bodySmall.copy(color = AppTheme.colors.textPrimary),
            cursorBrush = SolidColor(AppTheme.colors.accent),
        )
    }
}

@Composable
internal fun PresetNameDialog(onDismiss: () -> Unit, onSave: (String) -> Unit, initial: String = "") {
    var name by rememberSaveable { mutableStateOf(initial) }
    val defaultName = stringResource(R.string.style_preset_default_name)
    AppDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.style_save_as_preset),
        subtitle = stringResource(R.string.style_save_dialog_subtitle),
        glyph = PillGlyph.Palette,
        actions = {
            AppDialogActions(
                primary = stringResource(R.string.w4h_save),
                onPrimary = {
                    onSave(name.trim().ifEmpty { defaultName })
                    onDismiss()
                },
                secondary = stringResource(R.string.w4h_cancel),
                onSecondary = onDismiss,
            )
        },
    ) {
        StyleTextField(
            value = name,
            onValueChange = { name = it.take(MAX_PRESET_NAME) },
            placeholder = defaultName,
            label = stringResource(R.string.style_preset_name),
            singleLine = true,
        )
    }
}

@Composable
internal fun DeletePresetDialog(name: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AppDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.style_delete_title, name),
        subtitle = stringResource(R.string.style_delete_subtitle),
        glyph = PillGlyph.Trash,
        accent = AppTheme.colors.error,
        actions = {
            AppDialogActions(
                primary = stringResource(R.string.w4h_delete),
                primaryStyle = AppButtonStyle.Destructive,
                onPrimary = {
                    onConfirm()
                    onDismiss()
                },
                secondary = stringResource(R.string.w4h_cancel),
                onSecondary = onDismiss,
            )
        },
    )
}

@Composable
internal fun DiscardChangesDialog(onDismiss: () -> Unit, onDiscard: () -> Unit) {
    AppDialog(
        onDismiss = onDismiss,
        title = stringResource(R.string.style_discard_title),
        subtitle = stringResource(R.string.style_discard_subtitle),
        actions = {
            AppDialogActions(
                primary = stringResource(R.string.style_keep_editing),
                onPrimary = onDismiss,
                secondary = stringResource(R.string.style_discard),
                secondaryStyle = AppButtonStyle.DestructiveTonal,
                onSecondary = {
                    onDismiss()
                    onDiscard()
                },
            )
        },
    )
}

/** Paste a shared BNSTYLE text, preview it, then apply or keep it. Prefills from the clipboard when it holds one. */
@Composable
internal fun ImportStyleDialog(
    onDismiss: () -> Unit,
    onApply: (StylePreset) -> Unit,
    onSave: (StylePreset) -> Unit,
) {
    val context = LocalContext.current
    val res = LocalResources.current
    val clipText = remember { context.clipboardStyleText() }
    var text by rememberSaveable { mutableStateOf(clipText.orEmpty()) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var decoded by remember { mutableStateOf<StylePreset?>(null) }
    val preset = decoded

    AppDialog(
        onDismiss = onDismiss,
        title = preset?.name ?: stringResource(R.string.style_import_title),
        subtitle = if (preset == null) stringResource(R.string.w4h_import_paste_hint) else stringResource(R.string.w4h_import_preview_hint),
        glyph = PillGlyph.Link,
        actions = {
            if (preset == null) {
                AppDialogActions(
                    primary = stringResource(R.string.settings_preview),
                    primaryEnabled = text.isNotBlank(),
                    onPrimary = {
                        StyleCodec.decode(text)
                            .onSuccess {
                                decoded = it
                                StyleAnalytics.presetImported(context, "ok")
                            }
                            .onFailure {
                                error = res.getString(R.string.style_import_error)
                                StyleAnalytics.presetImported(context, "invalid")
                            }
                    },
                    secondary = stringResource(R.string.w4h_cancel),
                    onSecondary = onDismiss,
                )
            } else {
                AppDialogActions(
                    primary = stringResource(R.string.style_apply_to_island),
                    onPrimary = {
                        onDismiss()
                        onApply(preset)
                    },
                    secondary = stringResource(R.string.style_save_to_presets),
                    onSecondary = {
                        onDismiss()
                        onSave(preset)
                    },
                    tertiary = stringResource(R.string.w4h_cancel),
                    onTertiary = onDismiss,
                )
            }
        },
    ) {
        if (preset == null) {
            StyleTextField(
                value = text,
                onValueChange = {
                    text = it.take(StyleCodec.MAX_BYTES)
                    error = null
                },
                placeholder = "${StyleCodec.PREFIX}...",
                label = stringResource(R.string.style_style_text),
                singleLine = false,
            )
            if (clipText != null && text == clipText) {
                Spacer(Modifier.height(AppTheme.spacing.xs))
                AppText(stringResource(R.string.style_pasted), style = AppTheme.typography.caption, color = AppTheme.colors.textTertiary)
            }
            error?.let {
                Spacer(Modifier.height(AppTheme.spacing.sm))
                AppText(it, style = AppTheme.typography.caption, color = AppTheme.colors.error)
            }
        } else {
            val sheet = remember(preset) { IslandStyleSheet.resolve(preset.global, preset.overrides) }
            AppStage(caption = stringResource(R.string.style_imported), targetHeight = AppTheme.size.hero) {
                StyleIslandPreview(state = IslandDemoState.MusicCompact, sheet = sheet, description = stringResource(R.string.style_preview_of, preset.name))
            }
        }
    }
}

private fun Context.clipboardStyleText(): String? = runCatching {
    val clipboard = getSystemService(ClipboardManager::class.java) ?: return null
    val text = clipboard.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString()
    text?.takeIf { it.contains(StyleCodec.PREFIX) && it.length <= StyleCodec.MAX_BYTES }
}.getOrNull()
