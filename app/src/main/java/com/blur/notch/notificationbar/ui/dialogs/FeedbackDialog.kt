package com.blur.notch.notificationbar.ui.dialogs

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.kit.AppDialogActions
import com.blur.notch.notificationbar.ui.kit.AppSheet
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.blur.notch.notificationbar.data.support.FeedbackPolicy
import com.blur.notch.notificationbar.R
import androidx.compose.ui.res.stringResource
import androidx.annotation.StringRes

// ponytail: `label` stays English for the support email; `labelRes` is what the UI shows.
enum class FeedbackType(val label: String, @StringRes val labelRes: Int) {
    BUG("Bug", R.string.w4m_fbdlg_type_bug),
    FEATURE("Idea", R.string.w4m_fbdlg_type_idea),
    GENERAL("Praise", R.string.w4m_fbdlg_type_praise)
}

@Composable
fun FeedbackDialog(
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var selectedRating by remember { mutableIntStateOf(0) }
    var selectedCategory by remember { mutableStateOf(FeedbackType.FEATURE) }
    var feedbackComment by remember { mutableStateOf("") }
    var composerUnavailable by remember { mutableStateOf(false) }
    val canSubmit = FeedbackPolicy.canSubmit(selectedRating, feedbackComment)

    AppSheet(
        onDismiss = onDismiss,
        title = stringResource(R.string.w4m_feedback_title),
        subtitle = stringResource(R.string.w4m_fbdlg_subtitle),
        actions = {
            AppDialogActions(
                primary = stringResource(R.string.w4m_fbdlg_send),
                primaryEnabled = canSubmit,
                onPrimary = {
                    composerUnavailable = !sendFeedbackEmail(context, selectedRating, selectedCategory, feedbackComment)
                    if (!composerUnavailable) onDismiss()
                },
                secondary = stringResource(R.string.w4m_fbdlg_cancel),
                onSecondary = onDismiss
            )
        }
    ) {
        AppText(
            text = stringResource(R.string.w4m_fbdlg_rate),
            style = AppTheme.typography.bodySmall,
            color = AppTheme.colors.textSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(AppTheme.spacing.md))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm, Alignment.CenterHorizontally)
        ) {
            for (star in 1..5) {
                val isSelected = star <= selectedRating
                val scale by animateFloatAsState(
                    targetValue = if (isSelected) 1.1f else 1f,
                    animationSpec = spring(dampingRatio = 0.5f),
                    label = "star_scale"
                )
                PillIcon(
                    glyph = PillGlyph.Star,
                    tint = if (isSelected) AppTheme.colors.pro else AppTheme.colors.disabled,
                    size = 32.dp,
                    modifier = Modifier
                        .scale(scale)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { selectedRating = star }
                )
            }
        }

        Spacer(modifier = Modifier.height(AppTheme.spacing.xl))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
        ) {
            FeedbackType.entries.forEach { category ->
                val isSelected = selectedCategory == category
                val shape = RoundedCornerShape(AppTheme.radius.md)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(shape)
                        .background(
                            if (isSelected) AppTheme.colors.accent.copy(alpha = 0.14f)
                            else AppTheme.colors.surfaceVariant
                        )
                        .border(
                            0.5.dp,
                            if (isSelected) AppTheme.colors.accent.copy(alpha = 0.5f) else AppTheme.colors.border,
                            shape
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) { selectedCategory = category },
                    contentAlignment = Alignment.Center
                ) {
                    AppText(
                        text = stringResource(category.labelRes),
                        style = AppTheme.typography.button,
                        color = if (isSelected) AppTheme.colors.accent else AppTheme.colors.textSecondary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(AppTheme.radius.lg))
                .background(AppTheme.colors.surfaceElevated)
                .border(0.5.dp, AppTheme.colors.border, RoundedCornerShape(AppTheme.radius.lg))
                .padding(AppTheme.spacing.lg)
        ) {
            if (feedbackComment.isEmpty()) {
                AppText(
                    text = stringResource(R.string.w4m_fbdlg_hint),
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.textTertiary
                )
            }
            BasicTextField(
                value = feedbackComment,
                onValueChange = { feedbackComment = FeedbackPolicy.trimComment(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 72.dp),
                textStyle = AppTheme.typography.bodySmall.copy(color = AppTheme.colors.textPrimary),
                cursorBrush = SolidColor(AppTheme.colors.accent)
            )
        }

        AppText(
            text = stringResource(R.string.w4m_fbdlg_count, feedbackComment.length, FeedbackPolicy.maxCommentLength),
            style = AppTheme.typography.caption,
            color = AppTheme.colors.textTertiary,
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth().padding(top = AppTheme.spacing.xs)
        )

        if (composerUnavailable) {
            Spacer(modifier = Modifier.height(AppTheme.spacing.sm))
            AppText(
                text = stringResource(R.string.w4m_fbdlg_no_email),
                style = AppTheme.typography.caption,
                color = AppTheme.colors.warning,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun sendFeedbackEmail(
    context: Context,
    rating: Int,
    category: FeedbackType,
    comment: String
): Boolean {
    val subject = "[${category.label}] Blur notch notification bar feedback"
    val body = buildString {
        appendLine("Rating: $rating/5")
        appendLine("Category: ${category.label}")
        appendLine()
        appendLine("Comment:")
        appendLine(comment.ifBlank { "No additional comment provided." })
        appendLine()
        appendLine("--- Device ---")
        appendLine("Device: ${Build.MANUFACTURER} ${Build.MODEL}")
        appendLine("Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})")
        appendLine("App: Blur notch notification bar")
    }

    val intent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:")
        putExtra(Intent.EXTRA_SUBJECT, subject)
        putExtra(Intent.EXTRA_TEXT, body)
    }

    try {
        context.startActivity(intent)
        return true
    } catch (e: Exception) {
        val fallback = Intent(Intent.ACTION_SEND).apply {
            type = "message/rfc822"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        try {
            context.startActivity(Intent.createChooser(fallback, context.getString(R.string.w4m_feedback_title)))
            return true
        } catch (ignored: Exception) {
            return false
        }
    }
}
