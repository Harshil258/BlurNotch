package com.blur.notch.notificationbar.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppRowDivider
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppSectionSpacer
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppSegmented
import com.blur.notch.notificationbar.ui.kit.AppStage
import com.blur.notch.notificationbar.ui.kit.AppInfoRow
import com.blur.notch.notificationbar.ui.kit.AppFootnote
import com.blur.notch.notificationbar.ui.kit.AppTopBar
import com.blur.notch.notificationbar.ui.theme.AppTheme

private data class DeliveryAppItem(
    val packageName: String,
    val appName: String,
    val category: String,
    val glyph: PillGlyph,
    val brandColor: Color
)

private val SUPPORTED_DELIVERY_APPS = listOf(
    DeliveryAppItem("in.swiggy.android", "Swiggy", "Food and grocery", PillGlyph.Controls, Color(0xFFFC8019)),
    DeliveryAppItem("com.application.zomato", "Zomato", "Food delivery", PillGlyph.Controls, Color(0xFFE23744)),
    DeliveryAppItem("com.ubercab.eats", "Uber Eats", "Food delivery", PillGlyph.Location, Color(0xFF06C167)),
    DeliveryAppItem("com.deliveroo.orderapp", "Deliveroo", "Food delivery", PillGlyph.Controls, Color(0xFF00CDBC)),
    DeliveryAppItem("com.amazon.mShop.android.shopping", "Amazon", "Packages", PillGlyph.Check, Color(0xFFFF9900)),
    DeliveryAppItem("com.dd.doordash", "DoorDash", "Food delivery", PillGlyph.Location, Color(0xFFFF3008))
)

@Composable
fun OrderTrackingSettingsScreen(
    onBack: () -> Unit,
    onStyleIsland: () -> Unit = {}
) {
    var activeStageIndex by remember { mutableIntStateOf(2) }

    val stages = listOf(
        "Placed" to "Order confirmed",
        "Cooking" to "Being prepared",
        "On way" to "Arriving in 11 min",
        "Done" to "Delivered"
    )
    val brand = SUPPORTED_DELIVERY_APPS.first().brandColor

    AppScreen(
        topBar = { AppTopBar(title = "Order tracking", onBack = onBack) }
    ) {
        AppSectionTitle("Preview")
        AppStage {
            Row(
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = AppTheme.spacing.xl)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(AppTheme.radius.pill))
                    .background(Color.Black)
                    .padding(horizontal = AppTheme.spacing.lg, vertical = AppTheme.spacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier.size(28.dp).clip(CircleShape).background(brand),
                        contentAlignment = Alignment.Center
                    ) {
                        PillIcon(glyph = PillGlyph.Controls, tint = Color.White, size = 14.dp)
                    }
                    Spacer(Modifier.width(AppTheme.spacing.sm))
                    Column {
                        AppText("Swiggy", style = AppTheme.typography.islandTitle, color = Color.White, maxLines = 1)
                        AppText(stages[activeStageIndex].second, style = AppTheme.typography.islandSubtitle, color = brand, maxLines = 1)
                    }
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(AppTheme.radius.pill))
                        .background(Color.White.copy(alpha = 0.15f))
                        .padding(horizontal = AppTheme.spacing.sm, vertical = AppTheme.spacing.xs)
                ) {
                    AppText(
                        if (activeStageIndex == 3) "Done" else "11m",
                        style = AppTheme.typography.islandBadge,
                        color = Color.White
                    )
                }
            }
        }
        Spacer(Modifier.height(AppTheme.spacing.md))
        AppSegmented(
            options = stages.map { it.first },
            selectedIndex = activeStageIndex,
            onOptionSelected = { activeStageIndex = it }
        )
        AppSectionSpacer()

        StyleThisIslandCard(onClick = onStyleIsland)
        AppSectionSpacer()

        AppSectionTitle("Delivery apps")
        AppListCard {
            SUPPORTED_DELIVERY_APPS.forEachIndexed { index, app ->
                AppInfoRow(title = app.appName, value = app.category)
                if (index < SUPPORTED_DELIVERY_APPS.lastIndex) AppRowDivider()
            }
        }
        AppFootnote("Delivery updates from these apps show in the island automatically.")
        AppSectionSpacer()
    }
}
