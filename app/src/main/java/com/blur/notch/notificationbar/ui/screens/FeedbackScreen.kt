package com.blur.notch.notificationbar.ui.screens

import androidx.compose.ui.semantics.selected
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.FocusRequester
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.kit.AppButton
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
import com.blur.notch.notificationbar.ui.kit.AppFootnote
import com.blur.notch.notificationbar.ui.kit.AppGlyphBadge
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppSectionSpacer
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppTopBar
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.blur.notch.notificationbar.R
import androidx.compose.ui.res.stringResource
import androidx.annotation.StringRes
import androidx.compose.ui.res.pluralStringResource

// ponytail: `label` stays English for the support email; `labelRes` is what the UI shows.
enum class FeedbackCategory(val label: String, @StringRes val labelRes: Int, val glyph: PillGlyph) {
    BUG("Report a bug", R.string.w4m_feedback_cat_bug, PillGlyph.Info),
    FEATURE("Suggest a feature", R.string.w4m_feedback_cat_feature, PillGlyph.Sparkles),
    GENERAL("General feedback", R.string.w4m_feedback_cat_general, PillGlyph.Check),
    SUPPORT("Get support", R.string.w4m_feedback_cat_support, PillGlyph.Phone)
}

@Composable
fun FeedbackScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val res = LocalResources.current
    var selectedRating by rememberSaveable { mutableIntStateOf(0) }
    var selectedCategory by rememberSaveable { mutableStateOf(FeedbackCategory.FEATURE) }
    val messageFocus = remember { FocusRequester() }
    var feedbackText by rememberSaveable { mutableStateOf("") }
    var submissionStatus by remember { mutableStateOf<Int?>(null) }
    val versionName = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "unknown"
    }

    AppScreen(
        screenName = "feedback",
        topBar = {
            AppTopBar(
                title = stringResource(R.string.w4m_feedback_title),
                subtitle = stringResource(R.string.w4m_feedback_subtitle),
                onBack = onBack
            )
        }
    ) {
        AppSectionTitle(stringResource(R.string.w4m_feedback_rating))
        AppListCard {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xs)) {
                    for (star in 1..5) {
                        val isSelected = star <= selectedRating
                        val starDescription = pluralStringResource(R.plurals.w4m_feedback_star_cd, star, star)
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clickable(role = Role.Button) { selectedRating = star }
                                .semantics { contentDescription = starDescription; selected = star == selectedRating },
                            contentAlignment = Alignment.Center
                        ) {
                            PillIcon(
                                glyph = PillGlyph.Star,
                                tint = if (isSelected) AppTheme.colors.pro else AppTheme.colors.textTertiary,
                                size = AppTheme.layout.iconLarge
                            )
                        }
                    }
                }
                AppText(
                    text = if (selectedRating == 0) stringResource(R.string.w4m_feedback_optional) else stringResource(R.string.w4m_feedback_rating_value, selectedRating),
                    style = AppTheme.typography.caption,
                    color = AppTheme.colors.textSecondary
                )
            }
        }

        AppSectionSpacer()
        AppSectionTitle(stringResource(R.string.w4m_feedback_category))
        AppListCard {
            FeedbackCategory.entries.forEachIndexed { index, category ->
                if (index > 0) AppRowDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .selectable(selected = selectedCategory == category, role = Role.RadioButton) { selectedCategory = category }
                        .padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppGlyphBadge(glyph = category.glyph)
                    Spacer(modifier = Modifier.width(AppTheme.spacing.md))
                    AppText(
                        text = stringResource(category.labelRes),
                        style = AppTheme.typography.body,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.weight(1f)
                    )
                    if (selectedCategory == category) {
                        PillIcon(glyph = PillGlyph.Check, tint = AppTheme.colors.accent, size = AppTheme.layout.iconSmall)
                    }
                }
            }
        }

        AppSectionSpacer()
        AppSectionTitle(stringResource(R.string.w4m_feedback_message))
        AppListCard {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp)
                    .padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md)
            ) {
                if (feedbackText.isEmpty()) {
                    AppText(
                        text = stringResource(R.string.w4m_feedback_hint),
                        style = AppTheme.typography.body,
                        color = AppTheme.colors.textSecondary
                    )
                }
                BasicTextField(
                    value = feedbackText,
                    onValueChange = { if (it.length <= 1000) feedbackText = it },
                    textStyle = AppTheme.typography.body.copy(color = AppTheme.colors.textPrimary),
                    cursorBrush = SolidColor(AppTheme.colors.accent),
                    modifier = Modifier.fillMaxWidth().focusRequester(messageFocus)
                )
            }
        }
        AppFootnote(stringResource(R.string.w4m_feedback_diag_note, feedbackText.length, 1000))

        AppSectionSpacer()
        AppButton(
            text = stringResource(R.string.w4m_feedback_title),
            glyph = PillGlyph.Forward,
            style = AppButtonStyle.Primary,
            onClick = {
                if (feedbackText.isBlank()) {
                    messageFocus.requestFocus()
                    return@AppButton
                }
                val ratingStr = if (selectedRating > 0) "$selectedRating/5" else "Not provided"
                val deviceInfo = """

                    ---
                    App: Blur notch notification bar
                    Version: $versionName
                    Device: ${Build.MANUFACTURER} ${Build.MODEL}
                    Android: ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})
                    Rating: $ratingStr
                    Category: ${selectedCategory.label}
                """.trimIndent() + "\n" + com.blur.notch.notificationbar.data.support.FeedbackPolicy.diagnostics(
                    com.blur.notch.notificationbar.service.health.IslandHealth.refresh(context)
                )

                val emailIntent = Intent(Intent.ACTION_SENDTO).apply {
                    data = Uri.parse("mailto:")
                    putExtra(Intent.EXTRA_SUBJECT, "[Feedback - ${selectedCategory.label}] Blur notch notification bar")
                    putExtra(Intent.EXTRA_TEXT, "$feedbackText\n$deviceInfo")
                }

                val chooser = Intent.createChooser(emailIntent, res.getString(R.string.w4m_feedback_title))
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

                try {
                    context.startActivity(chooser)
                    submissionStatus = R.string.w4m_feedback_status_sent
                } catch (_: Exception) {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                    clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("Blur notch notification bar feedback", "$feedbackText\n$deviceInfo"))
                    submissionStatus = R.string.w4m_feedback_status_copied
                    Toast.makeText(context, R.string.w4m_feedback_toast_copied, Toast.LENGTH_LONG).show()
                }
            }
        )

        submissionStatus?.let { status ->
            Spacer(modifier = Modifier.height(AppTheme.spacing.sm))
            AppFootnote(stringResource(status))
        }

        AppFootnote(stringResource(R.string.w4m_feedback_via_email))
    }
}
