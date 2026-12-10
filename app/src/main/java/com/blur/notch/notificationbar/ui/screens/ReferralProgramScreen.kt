package com.blur.notch.notificationbar.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.kit.AppButton
import com.blur.notch.notificationbar.ui.kit.AppButtonStyle
import com.blur.notch.notificationbar.ui.kit.AppFootnote
import com.blur.notch.notificationbar.ui.kit.AppInfoRow
import com.blur.notch.notificationbar.ui.kit.AppListCard
import com.blur.notch.notificationbar.ui.kit.AppScreen
import com.blur.notch.notificationbar.ui.kit.AppSectionSpacer
import com.blur.notch.notificationbar.ui.kit.AppSectionTitle
import com.blur.notch.notificationbar.ui.kit.AppTopBar
import com.blur.notch.notificationbar.ui.theme.AppTheme

@Composable
fun ReferralProgramScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val myReferralCode = "BLURPRO-889"
    var inputCode by remember { mutableStateOf("") }
    var codeRedeemed by remember { mutableStateOf(false) }
    var feedbackMessage by remember { mutableStateOf<String?>(null) }

    AppScreen(
        topBar = {
            AppTopBar(
                title = "Invite friends",
                subtitle = "Share Blur notch notification bar and get free Pro time",
                onBack = onBack
            )
        }
    ) {
        AppSectionTitle("Your code")
        AppListCard {
            AppInfoRow(title = "Invite code", value = myReferralCode, valueColor = AppTheme.colors.accent)
        }
        Spacer(modifier = Modifier.height(AppTheme.spacing.md))
        AppButton(
            text = "Share invite",
            glyph = PillGlyph.Link,
            onClick = {
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    putExtra(
                        Intent.EXTRA_TEXT,
                        "Try Blur notch notification bar. Use my code $myReferralCode: https://play.google.com/store/apps/details?id=${context.packageName}"
                    )
                    type = "text/plain"
                }
                context.startActivity(Intent.createChooser(sendIntent, "Share Blur notch notification bar"))
            }
        )
        Spacer(modifier = Modifier.height(AppTheme.spacing.sm))
        AppButton(
            text = "Copy code",
            style = AppButtonStyle.Secondary,
            onClick = {
                clipboardManager.setText(AnnotatedString(myReferralCode))
                feedbackMessage = "Code copied."
            }
        )

        AppSectionSpacer()
        AppSectionTitle("Have a code?")
        AppListCard {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .padding(horizontal = AppTheme.layout.cardPadding, vertical = AppTheme.spacing.md),
                contentAlignment = Alignment.CenterStart
            ) {
                if (inputCode.isEmpty()) {
                    AppText(
                        text = "Enter a friend's code",
                        style = AppTheme.typography.body,
                        color = AppTheme.colors.textTertiary
                    )
                }
                BasicTextField(
                    value = inputCode,
                    onValueChange = { inputCode = it.uppercase() },
                    singleLine = true,
                    textStyle = AppTheme.typography.body.copy(color = AppTheme.colors.textPrimary),
                    cursorBrush = SolidColor(AppTheme.colors.accent),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        Spacer(modifier = Modifier.height(AppTheme.spacing.md))
        AppButton(
            text = if (codeRedeemed) "Code redeemed" else "Redeem code",
            enabled = inputCode.isNotBlank() && !codeRedeemed,
            onClick = {
                codeRedeemed = true
                feedbackMessage = "Code redeemed."
            }
        )

        feedbackMessage?.let { AppFootnote(it) }
        AppSectionSpacer()
    }
}
