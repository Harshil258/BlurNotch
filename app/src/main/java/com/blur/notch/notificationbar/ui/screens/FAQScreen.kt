package com.blur.notch.notificationbar.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.data.premium.RewardedPassPolicy
import com.blur.notch.notificationbar.data.release.AppReleaseRuntimeConfig
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.kit.AppButton
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
import com.blur.notch.notificationbar.ui.kit.AppFootnote
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppScrollableTabs
import com.blur.notch.notificationbar.ui.kit.AppSectionSpacer
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppTopBar
import com.blur.notch.notificationbar.ui.theme.AppTheme

private data class FaqItem(
    val id: String,
    @StringRes val category: Int,
    @StringRes val question: Int,
    @StringRes val answer: Int,
    // A lambda so the rewarded pass length follows Remote Config.
    val answerArg: (() -> String)? = null
)

private val FAQ_ITEMS = listOf(
    FaqItem("how_it_works", R.string.w4m_faq_cat_general, R.string.w4m_faq_how_it_works_q, R.string.w4m_faq_how_it_works_a),
    FaqItem("accessibility_need", R.string.w4m_faq_cat_permissions, R.string.w4m_faq_accessibility_need_q, R.string.w4m_faq_accessibility_need_a),
    FaqItem("notification_need", R.string.w4m_faq_cat_permissions, R.string.w4m_faq_notification_need_q, R.string.w4m_faq_notification_need_a),
    FaqItem("battery_drain", R.string.w4m_faq_cat_battery, R.string.w4m_faq_battery_drain_q, R.string.w4m_faq_battery_drain_a),
    FaqItem("oem_kill", R.string.w4m_faq_cat_battery, R.string.w4m_faq_oem_kill_q, R.string.w4m_faq_oem_kill_a),
    FaqItem("size_calibration", R.string.w4m_faq_cat_customization, R.string.w4m_faq_size_calibration_q, R.string.w4m_faq_size_calibration_a),
    FaqItem("pro_passes", R.string.w4m_faq_cat_pro, R.string.w4m_faq_pro_passes_q, R.string.w4m_faq_pro_passes_a, answerArg = { RewardedPassPolicy.durationLabel(AppReleaseRuntimeConfig.current().rewardedPassHours.coerceIn(1, 168)) }),
    FaqItem("privacy_assurance", R.string.w4m_faq_cat_privacy, R.string.w4m_faq_privacy_assurance_q, R.string.w4m_faq_privacy_assurance_a),
    FaqItem("what_we_read", R.string.w4m_faq_cat_privacy, R.string.w4m_faq_what_we_read_q, R.string.w4m_faq_what_we_read_a),
    FaqItem("bank_app_warning", R.string.w4m_faq_cat_permissions, R.string.w4m_faq_bank_app_warning_q, R.string.w4m_faq_bank_app_warning_a),
    FaqItem("restricted_setting", R.string.w4m_faq_cat_permissions, R.string.w4m_faq_restricted_setting_q, R.string.w4m_faq_restricted_setting_a),
    FaqItem("burn_in", R.string.w4m_faq_cat_battery, R.string.w4m_faq_burn_in_q, R.string.w4m_faq_burn_in_a)
)

private val FAQ_CATEGORIES = listOf(
    R.string.w4m_faq_cat_all, R.string.w4m_faq_cat_general, R.string.w4m_faq_cat_permissions, R.string.w4m_faq_cat_battery,
    R.string.w4m_faq_cat_customization, R.string.w4m_faq_cat_pro, R.string.w4m_faq_cat_privacy
)

@Composable
fun FAQScreen(
    onBack: () -> Unit,
    onNavigateFeedback: () -> Unit = {}
) {
    var selectedCategoryIndex by remember { mutableStateOf(0) }
    val expandedStates = remember { mutableStateMapOf<String, Boolean>() }
    val selectedCategory = FAQ_CATEGORIES[selectedCategoryIndex]
    val filteredItems = remember(selectedCategory) {
        if (selectedCategory == R.string.w4m_faq_cat_all) FAQ_ITEMS else FAQ_ITEMS.filter { it.category == selectedCategory }
    }

    val categoryLabels = FAQ_CATEGORIES.map { stringResource(it) }

    AppScreen(
        topBar = { AppTopBar(title = stringResource(R.string.w4m_faq_title), onBack = onBack) }
    ) {
        AppSectionTitle(stringResource(R.string.w4m_faq_topics))
        AppScrollableTabs(
            options = categoryLabels,
            selectedIndex = selectedCategoryIndex,
            onOptionSelected = { selectedCategoryIndex = it },
            modifier = Modifier.fillMaxWidth()
        )
        AppSectionSpacer()

        AppSectionTitle(stringResource(R.string.w4m_faq_questions))
        AppListCard {
            filteredItems.forEachIndexed { index, item ->
                if (index > 0) AppRowDivider()
                val isExpanded = expandedStates[item.id] == true
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .clickable(role = Role.Button) { expandedStates[item.id] = !isExpanded }
                        .padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppText(
                            text = stringResource(item.question),
                            style = AppTheme.typography.body,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(AppTheme.spacing.sm))
                        PillIcon(
                            glyph = PillGlyph.ChevronRight,
                            tint = AppTheme.colors.textTertiary,
                            size = AppTheme.layout.iconSmall,
                            modifier = Modifier.rotate(if (isExpanded) 90f else 0f)
                        )
                    }
                    AnimatedVisibility(
                        visible = isExpanded,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically()
                    ) {
                        Column {
                            Spacer(modifier = Modifier.height(AppTheme.spacing.sm))
                            AppText(
                                text = item.answerArg?.let { stringResource(item.answer, it()) } ?: stringResource(item.answer),
                                style = AppTheme.typography.bodySmall,
                                color = AppTheme.colors.textSecondary
                            )
                        }
                    }
                }
            }
        }

        AppSectionSpacer()
        AppButton(
            text = stringResource(R.string.w4m_faq_contact),
            onClick = onNavigateFeedback,
            style = AppButtonStyle.Secondary
        )
        AppFootnote(stringResource(R.string.w4m_faq_footnote))
        com.blur.notch.notificationbar.ui.components.QuietBannerPlacement(
            placement = com.blur.notch.notificationbar.data.premium.AdPlacements.FAQ_BANNER
        )
        AppSectionSpacer()
    }
}
