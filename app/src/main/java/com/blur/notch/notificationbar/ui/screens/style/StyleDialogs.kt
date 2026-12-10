package com.blur.notch.notificationbar.ui.screens.style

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
                    putExtra(Intent.EXTRA_SUBJECT, "Blur Notch island style: ${preset.name}")
                    putExtra(Intent.EXTRA_TEXT, text)
                },
                "Share island style",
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
    AppDialog(
        onDismiss = onDismiss,
        title = "Save as preset",
        subtitle = "Name this look so you can switch back to it anytime.",
        glyph = PillGlyph.Palette,
        actions = {
            AppDialogActions(
                primary = "Save",
                onPrimary = {
                    onSave(name.trim().ifEmpty { "My look" })
                    onDismiss()
                },
                secondary = "Cancel",
                onSecondary = onDismiss,
            )
        },
    ) {
        StyleTextField(
            value = name,
            onValueChange = { name = it.take(MAX_PRESET_NAME) },
            placeholder = "My look",
            label = "Preset name",
            singleLine = true,
        )
    }
}

@Composable
internal fun DeletePresetDialog(name: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AppDialog(
        onDismiss = onDismiss,
        title = "Delete \"$name\"?",
        subtitle = "This removes the saved preset. Your current island style stays as it is.",
        glyph = PillGlyph.Trash,
        accent = AppTheme.colors.error,
        actions = {
            AppDialogActions(
                primary = "Delete",
                primaryStyle = AppButtonStyle.Destructive,
                onPrimary = {
                    onConfirm()
                    onDismiss()
                },
                secondary = "Cancel",
                onSecondary = onDismiss,
            )
        },
    )
}

@Composable
internal fun DiscardChangesDialog(onDismiss: () -> Unit, onDiscard: () -> Unit) {
    AppDialog(
        onDismiss = onDismiss,
        title = "Discard changes?",
        subtitle = "Your edits haven't been applied to the island yet.",
        actions = {
            AppDialogActions(
                primary = "Keep editing",
                onPrimary = onDismiss,
                secondary = "Discard",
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
    val clipText = remember { context.clipboardStyleText() }
    var text by rememberSaveable { mutableStateOf(clipText.orEmpty()) }
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var decoded by remember { mutableStateOf<StylePreset?>(null) }
    val preset = decoded

    AppDialog(
        onDismiss = onDismiss,
        title = preset?.name ?: "Import a style",
        subtitle = if (preset == null) "Paste a style someone shared with you." else "Preview the imported look.",
        glyph = PillGlyph.Link,
        actions = {
            if (preset == null) {
                AppDialogActions(
                    primary = "Preview",
                    primaryEnabled = text.isNotBlank(),
                    onPrimary = {
                        StyleCodec.decode(text)
                            .onSuccess {
                                decoded = it
                                StyleAnalytics.presetImported(context, "ok")
                            }
                            .onFailure {
                                error = "This doesn't look like a Blur Notch style. Check that you copied all of it."
                                StyleAnalytics.presetImported(context, "invalid")
                            }
                    },
                    secondary = "Cancel",
                    onSecondary = onDismiss,
                )
            } else {
                AppDialogActions(
                    primary = "Apply to island",
                    onPrimary = {
                        onDismiss()
                        onApply(preset)
                    },
                    secondary = "Save to My presets",
                    onSecondary = {
                        onDismiss()
                        onSave(preset)
                    },
                    tertiary = "Cancel",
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
                label = "Style text",
                singleLine = false,
            )
            if (clipText != null && text == clipText) {
                Spacer(Modifier.height(AppTheme.spacing.xs))
                AppText("Pasted from your clipboard", style = AppTheme.typography.caption, color = AppTheme.colors.textTertiary)
            }
            error?.let {
                Spacer(Modifier.height(AppTheme.spacing.sm))
                AppText(it, style = AppTheme.typography.caption, color = AppTheme.colors.error)
            }
        } else {
            val sheet = remember(preset) { IslandStyleSheet.resolve(preset.global, preset.overrides) }
            AppStage(caption = "Imported style", targetHeight = AppTheme.size.hero) {
                StyleIslandPreview(state = IslandDemoState.MusicCompact, sheet = sheet, description = "Preview of ${preset.name}")
            }
        }
    }
}

private fun Context.clipboardStyleText(): String? = runCatching {
    val clipboard = getSystemService(ClipboardManager::class.java) ?: return null
    val text = clipboard.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this)?.toString()
    text?.takeIf { it.contains(StyleCodec.PREFIX) && it.length <= StyleCodec.MAX_BYTES }
}.getOrNull()
