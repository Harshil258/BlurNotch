package com.blur.notch.notificationbar.ui.screens

import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.data.model.AppLanguage
import com.blur.notch.notificationbar.data.model.AppLanguages
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.kit.AppButton
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
import com.blur.notch.notificationbar.ui.kit.AppChip
import com.blur.notch.notificationbar.ui.kit.AppFootnote
import com.blur.notch.notificationbar.ui.kit.AppGlyphBadge
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppSearchField
import com.blur.notch.notificationbar.ui.kit.AppSectionSpacer
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppTopBar
import com.blur.notch.notificationbar.ui.localization.AppLocalization
import com.blur.notch.notificationbar.ui.motion.appReveal
import com.blur.notch.notificationbar.ui.theme.AppTheme
import kotlinx.coroutines.launch

@Composable
fun LanguageScreen(
    onBack: () -> Unit,
    onComplete: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferences = remember { AuroraPreferences(context) }

    val savedLanguage by preferences.languageCode.collectAsState(initial = "en")
    var query by remember { mutableStateOf("") }

    val results = remember(query) { AppLanguages.search(query) }
    val current = AppLanguages.byCode(savedLanguage) ?: AppLanguages.all.first()

    fun select(language: AppLanguage) {
        scope.launch { preferences.setLanguageCode(language.code) }
    }

    AppScreen(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.w4s_language),
                subtitle = stringResource(R.string.w4s_choose_the_app_s_language),
                onBack = onBack,
                showBack = onComplete == null
            )
        },
        bottomAction = if (onComplete != null) ({
            AppButton(text = stringResource(R.string.calendar_prime_allow), glyph = PillGlyph.Check, onClick = {
                scope.launch {
                    preferences.setLanguageSelectionCompleted(true)
                    onComplete()
                }
            })
        }) else null
    ) {
        AppSectionTitle(stringResource(R.string.w4s_current))
        AppListCard(modifier = Modifier.appReveal(1)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AppGlyphBadge(glyph = PillGlyph.Globe, tint = AppTheme.colors.accent)
                Spacer(modifier = Modifier.width(AppTheme.spacing.md))
                Column(modifier = Modifier.weight(1f)) {
                    AppText(
                        text = current.name,
                        style = AppTheme.typography.body,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    AppText(
                        text = "${current.english} · ${current.region}",
                        style = AppTheme.typography.bodySmall,
                        color = AppTheme.colors.textSecondary,
                        maxLines = 1
                    )
                }
            }
        }

        AppSectionSpacer()

        AnimatedVisibility(
            visible = query.isEmpty(),
            enter = fadeIn(),
            exit = fadeOut() + shrinkVertically()
        ) {
            Column {
                AppSectionTitle(stringResource(R.string.w4s_suggested))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm)
                ) {
                    AppLanguages.suggested.forEach { language ->
                        AppChip(
                            label = language.name,
                            selected = language.code == savedLanguage,
                            onClick = { select(language) }
                        )
                    }
                }
                AppSectionSpacer()
            }
        }

        AppSearchField(
            query = query,
            onQueryChange = { query = it },
            placeholder = stringResource(R.string.w4s_search_languages),
            modifier = Modifier.appReveal(2)
        )

        Spacer(modifier = Modifier.height(AppTheme.spacing.lg))

        AppSectionTitle(if (query.isEmpty()) stringResource(R.string.w4s_all_languages) else stringResource(R.string.w4s_results))

        if (results.isEmpty()) {
            AppListCard {
                AppText(
                    text = stringResource(R.string.w4s_no_match_for_try_the_english, query),
                    style = AppTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary,
                    modifier = Modifier.padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md)
                )
            }
            Spacer(modifier = Modifier.height(AppTheme.spacing.md))
            AppButton(
                text = stringResource(R.string.w4s_clear_search),
                onClick = { query = "" },
                style = AppButtonStyle.Secondary
            )
        } else {
            AppListCard(modifier = Modifier.appReveal(3)) {
                results.forEachIndexed { index, language ->
                    LanguageRow(
                        language = language,
                        selected = language.code == savedLanguage,
                        onClick = { select(language) }
                    )
                    if (index < results.lastIndex) AppRowDivider()
                }
            }
        }

        AppFootnote(
            if (AppLocalization.translatedLocaleCodes.contains(savedLanguage)) {
                stringResource(R.string.w4s_some_system_names_stay_in_their)
            } else {
                stringResource(R.string.w4s_this_language_isn_t_translated_yet)
            }
        )
    }
}

@Composable
private fun LanguageRow(
    language: AppLanguage,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            AppText(
                text = language.name,
                style = AppTheme.typography.body,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            AppText(
                text = language.english,
                style = AppTheme.typography.bodySmall,
                color = AppTheme.colors.textSecondary,
                maxLines = 1
            )
        }
        if (selected) {
            PillIcon(glyph = PillGlyph.Check, tint = AppTheme.colors.accent, size = AppTheme.layout.iconSmall)
        }
    }
}
