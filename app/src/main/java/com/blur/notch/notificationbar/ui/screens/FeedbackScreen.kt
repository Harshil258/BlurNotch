package com.blur.notch.notificationbar.ui.screens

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

enum class FeedbackCategory(val label: String, val glyph: PillGlyph) {
    BUG("Report a bug", PillGlyph.Info),
    FEATURE("Suggest a feature", PillGlyph.Sparkles),
    GENERAL("General feedback", PillGlyph.Check),
    SUPPORT("Get support", PillGlyph.Phone)
}

@Composable
fun FeedbackScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var selectedRating by remember { mutableIntStateOf(0) }
    var selectedCategory by remember { mutableStateOf(FeedbackCategory.FEATURE) }
    var feedbackText by remember { mutableStateOf("") }
    var submissionStatus by remember { mutableStateOf<String?>(null) }
    val versionName = remember(context) {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "unknown"
    }

    AppScreen(
        screenName = "feedback",
        topBar = {
            AppTopBar(
                title = "Send feedback",
                subtitle = "Tell us what to fix or add",
                onBack = onBack
            )
        }
    ) {
        AppSectionTitle("Rating")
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
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clickable(role = Role.Button) { selectedRating = star }
                                .semantics { contentDescription = "$star star" },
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
                    text = if (selectedRating == 0) "Optional" else "$selectedRating of 5 stars",
                    style = AppTheme.typography.caption,
                    color = AppTheme.colors.textSecondary
                )
            }
        }

        AppSectionSpacer()
        AppSectionTitle("Category")
        AppListCard {
            FeedbackCategory.entries.forEachIndexed { index, category ->
                if (index > 0) AppRowDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clickable(role = Role.RadioButton) { selectedCategory = category }
                        .padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppGlyphBadge(glyph = category.glyph, tint = AppTheme.colors.accent)
                    Spacer(modifier = Modifier.width(AppTheme.spacing.md))
                    AppText(
                        text = category.label,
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
        AppSectionTitle("Message")
        AppListCard {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp)
                    .padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md)
            ) {
                if (feedbackText.isEmpty()) {
                    AppText(
                        text = "Describe what happened or what you'd like added",
                        style = AppTheme.typography.body,
                        color = AppTheme.colors.textTertiary
                    )
                }
                BasicTextField(
                    value = feedbackText,
                    onValueChange = { if (it.length <= 1000) feedbackText = it },
                    textStyle = AppTheme.typography.body.copy(color = AppTheme.colors.textPrimary),
                    cursorBrush = SolidColor(AppTheme.colors.accent),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        AppFootnote("Device, app version and island status (permissions, stops this week) are added to your email. You can edit them before sending. ${feedbackText.length}/1000")

        AppSectionSpacer()
        AppButton(
            text = "Send feedback",
            glyph = PillGlyph.Forward,
            style = AppButtonStyle.Primary,
            enabled = feedbackText.isNotBlank(),
            onClick = {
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

                val chooser = Intent.createChooser(emailIntent, "Send feedback")
                chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

                try {
                    context.startActivity(chooser)
                    submissionStatus = "Finish sending in your email app."
                } catch (_: Exception) {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                    clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("Blur notch notification bar feedback", "$feedbackText\n$deviceInfo"))
                    submissionStatus = "No email app found. Your message was copied to clipboard."
                    Toast.makeText(context, "No email app found. Message copied.", Toast.LENGTH_LONG).show()
                }
            }
        )

        submissionStatus?.let { status ->
            Spacer(modifier = Modifier.height(AppTheme.spacing.sm))
            AppFootnote(status)
        }

        AppFootnote("Feedback is sent via your email app.")
    }
}
