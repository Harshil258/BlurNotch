package com.blur.notch.notificationbar.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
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
    val question: String,
    val answer: String,
    val category: String
)

// A getter so the rewarded pass length follows Remote Config.
private val FAQ_ITEMS get() = listOf(
    FaqItem(
        id = "how_it_works",
        category = "General",
        question = "How does the island work?",
        answer = "Blur notch notification bar draws a small floating island around your front camera. It shows notifications, music, calls and charging, and gives you quick controls."
    ),
    FaqItem(
        id = "accessibility_need",
        category = "Permissions",
        question = "Why does Blur notch notification bar need Accessibility?",
        answer = "Accessibility lets the island sit above other apps and hide in full-screen apps. What it reads stays on this device; keystrokes are not collected."
    ),
    FaqItem(
        id = "notification_need",
        category = "Permissions",
        question = "Why does Blur notch notification bar need notification access?",
        answer = "Notification access lets Blur notch notification bar show message previews, app icons and music controls in the island."
    ),
    FaqItem(
        id = "battery_drain",
        category = "Battery",
        question = "Will the island drain my battery?",
        answer = "The island reacts to events instead of checking constantly, so it uses little power while idle."
    ),
    FaqItem(
        id = "oem_kill",
        category = "Battery",
        question = "Why does the island stop after a while?",
        answer = "Some phones close background apps when the screen turns off. Open Keep alive and battery in Settings and turn off battery optimization for Blur notch notification bar."
    ),
    FaqItem(
        id = "size_calibration",
        category = "Customization",
        question = "How do I line the island up with my camera?",
        answer = "Open Notch alignment and use the controls to adjust the island's position. Size, shape and colour live in the Style Studio."
    ),
    FaqItem(
        id = "pro_passes",
        category = "Pro",
        question = "Can I try Pro features for free?",
        answer = "Yes. Watch a short video to unlock Pro for ${RewardedPassPolicy.durationLabel(AppReleaseRuntimeConfig.current().rewardedPassHours.coerceIn(1, 168))}."
    ),
    FaqItem(
        id = "privacy_assurance",
        category = "Privacy",
        question = "Is my notification or caller data collected?",
        answer = "No. Notification text, contact names and caller details stay on your device."
    ),
    // P1-12: a truthful "what we read" answer and the common complaints Motu's FAQ covers.
    FaqItem(
        id = "what_we_read",
        category = "Privacy",
        question = "What does the app read, and what leaves my phone?",
        answer = "It reads notifications (to show them on the island), which app is open (to hide the island in it and in full screen), media playback and, if you allow it, caller names from your contacts. All of that stays on this phone. What leaves: ads from Google AdMob in the free version, and anonymous usage stats and crash reports through Firebase. Pro removes the ads. A backup file you save stays wherever you put it. If you turn on Online lyrics (off by default), the title, artist and length of the song playing are sent to lrclib.net to fetch its lyrics; nothing else is sent."
    ),
    FaqItem(
        id = "bank_app_warning",
        category = "Permissions",
        question = "My bank app warns about an Accessibility app. Is that safe?",
        answer = "Some bank apps warn about every app that uses Accessibility. Blur Notch only uses it to see which app is in front and to draw the island; it never reads what you type and never taps for you. If the bank app refuses to open, pause the island from the quick settings tile while you bank."
    ),
    FaqItem(
        id = "restricted_setting",
        category = "Permissions",
        question = "The Accessibility switch is greyed out",
        answer = "Android 13 and later restrict this for apps installed outside the Play Store. Open Settings > Apps > Blur Notch, tap the three-dot menu, choose Allow restricted settings, then turn the service on again."
    ),
    FaqItem(
        id = "burn_in",
        category = "Battery",
        question = "Can the island burn in on an OLED screen?",
        answer = "The resting pill is black over the camera area, which OLED pixels draw as off. Live content moves and times out, and the island hides while the screen is off, so burn-in is unlikely. Turn off idle widgets if you keep the screen on for hours."
    )
)

private val FAQ_CATEGORIES = listOf("All", "General", "Permissions", "Battery", "Customization", "Pro", "Privacy")

@Composable
fun FAQScreen(
    onBack: () -> Unit,
    onNavigateFeedback: () -> Unit = {}
) {
    var selectedCategoryIndex by remember { mutableStateOf(0) }
    val expandedStates = remember { mutableStateMapOf<String, Boolean>() }
    val selectedCategory = FAQ_CATEGORIES[selectedCategoryIndex]
    val filteredItems = remember(selectedCategory) {
        if (selectedCategory == "All") FAQ_ITEMS else FAQ_ITEMS.filter { it.category == selectedCategory }
    }

    AppScreen(
        topBar = { AppTopBar(title = "Help and FAQ", onBack = onBack) }
    ) {
        AppSectionTitle("Topics")
        AppScrollableTabs(
            options = FAQ_CATEGORIES,
            selectedIndex = selectedCategoryIndex,
            onOptionSelected = { selectedCategoryIndex = it },
            modifier = Modifier.fillMaxWidth()
        )
        AppSectionSpacer()

        AppSectionTitle("Questions")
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
                            text = item.question,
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
                                text = item.answer,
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
            text = "Contact support",
            onClick = onNavigateFeedback,
            style = AppButtonStyle.Secondary
        )
        AppFootnote("Still have questions? Send us a message.")
        com.blur.notch.notificationbar.ui.components.QuietBannerPlacement(
            placement = com.blur.notch.notificationbar.data.premium.AdPlacements.FAQ_BANNER
        )
        AppSectionSpacer()
    }
}
