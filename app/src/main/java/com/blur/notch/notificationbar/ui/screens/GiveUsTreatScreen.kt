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

private data class TreatTier(
    val id: String,
    val title: String,
    val price: String,
    val glyph: PillGlyph,
    val description: String
)

private val TREAT_TIERS = listOf(
    TreatTier("treat_coffee", "Coffee", "$1.99", PillGlyph.Heart, "A small thank-you"),
    TreatTier("treat_pizza", "Pizza", "$4.99", PillGlyph.Star, "Helps fund new updates"),
    TreatTier("treat_feast", "Feast", "$9.99", PillGlyph.Sparkles, "Our biggest thank-you")
)

@Composable
fun GiveUsTreatScreen(
    onBack: () -> Unit
) {
    var selectedTier by remember { mutableStateOf<TreatTier?>(null) }

    AppScreen(
        topBar = {
            AppTopBar(
                title = "Give us a treat",
                subtitle = "Blur notch notification bar is made by one independent developer",
                onBack = onBack
            )
        }
    ) {
        AppSectionTitle("Choose a treat")
        AppListCard {
            TREAT_TIERS.forEachIndexed { index, tier ->
                if (index > 0) AppRowDivider()
                AppNavRow(
                    title = tier.title,
                    subtitle = tier.description,
                    value = tier.price,
                    glyph = tier.glyph,
                    accent = AppTheme.colors.pro,
                    onClick = { selectedTier = tier }
                )
            }
        }
        AppFootnote("Tips help pay for new features and fixes.")
        AppSectionSpacer()
    }

    selectedTier?.let { tier ->
        AppDialog(
            onDismiss = { selectedTier = null },
            title = "Thank you",
            subtitle = "Thanks for the ${tier.title.lowercase()} (${tier.price}). It means a lot.",
            glyph = tier.glyph,
            accent = AppTheme.colors.pro,
            actions = { AppDialogActions(primary = "Done", onPrimary = { selectedTier = null }) }
        )
    }
}
