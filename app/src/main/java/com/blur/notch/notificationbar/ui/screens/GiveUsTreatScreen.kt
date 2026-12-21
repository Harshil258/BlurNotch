package com.blur.notch.notificationbar.ui.screens

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.kit.AppButton
import com.blur.notch.notificationbar.ui.kit.AppDialog
import com.blur.notch.notificationbar.ui.kit.AppDialogActions
import com.blur.notch.notificationbar.ui.kit.AppFootnote
import com.blur.notch.notificationbar.ui.kit.AppInfoRow
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppNavRow
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppSectionSpacer
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppTopBar
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.blur.notch.notificationbar.R
import androidx.compose.ui.res.stringResource
import androidx.annotation.StringRes

private data class TreatTier(
    val id: String,
    @StringRes val title: Int,
    val price: String,
    val glyph: PillGlyph,
    @StringRes val description: Int
)

private val TREAT_TIERS = listOf(
    TreatTier("treat_coffee", R.string.w4m_treat_coffee, "$1.99", PillGlyph.Heart, R.string.w4m_treat_coffee_desc),
    TreatTier("treat_pizza", R.string.w4m_treat_pizza, "$4.99", PillGlyph.Star, R.string.w4m_treat_pizza_desc),
    TreatTier("treat_feast", R.string.w4m_treat_feast, "$9.99", PillGlyph.Sparkles, R.string.w4m_treat_feast_desc)
)

@Composable
fun GiveUsTreatScreen(
    onBack: () -> Unit
) {
    var selectedTier by remember { mutableStateOf<TreatTier?>(null) }

    AppScreen(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.w4m_treat_title),
                subtitle = stringResource(R.string.w4m_treat_subtitle),
                onBack = onBack
            )
        }
    ) {
        AppSectionTitle(stringResource(R.string.w4m_treat_choose))
        AppListCard {
            TREAT_TIERS.forEachIndexed { index, tier ->
                if (index > 0) AppRowDivider()
                AppNavRow(
                    title = stringResource(tier.title),
                    subtitle = stringResource(tier.description),
                    value = tier.price,
                    glyph = tier.glyph,
                    accent = AppTheme.colors.pro,
                    onClick = { selectedTier = tier }
                )
            }
        }
        AppFootnote(stringResource(R.string.w4m_treat_footnote))
        AppSectionSpacer()
    }

    selectedTier?.let { tier ->
        AppDialog(
            onDismiss = { selectedTier = null },
            title = stringResource(R.string.w4m_treat_thanks_title),
            subtitle = stringResource(R.string.w4m_treat_thanks_body, stringResource(tier.title).lowercase(), tier.price),
            glyph = tier.glyph,
            accent = AppTheme.colors.pro,
            actions = { AppDialogActions(primary = stringResource(R.string.w4m_treat_done), onPrimary = { selectedTier = null }) }
        )
    }
}
