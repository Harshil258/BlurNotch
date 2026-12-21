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
import androidx.compose.ui.platform.LocalResources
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
import com.blur.notch.notificationbar.R
import androidx.compose.ui.res.stringResource

@Composable
fun ReferralProgramScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val res = LocalResources.current
    val clipboardManager = LocalClipboardManager.current
    val myReferralCode = "BLURPRO-889"
    var inputCode by remember { mutableStateOf("") }
    var codeRedeemed by remember { mutableStateOf(false) }
    var feedbackMessage by remember { mutableStateOf<Int?>(null) }

    AppScreen(
        topBar = {
            AppTopBar(
                title = stringResource(R.string.w4m_referral_title),
                subtitle = stringResource(R.string.w4m_referral_subtitle),
                onBack = onBack
            )
        }
    ) {
        AppSectionTitle(stringResource(R.string.w4m_referral_your_code))
        AppListCard {
            AppInfoRow(title = stringResource(R.string.w4m_referral_invite_code), value = myReferralCode, valueColor = AppTheme.colors.accent)
        }
        Spacer(modifier = Modifier.height(AppTheme.spacing.md))
        AppButton(
            text = stringResource(R.string.w4m_referral_share),
            glyph = PillGlyph.Link,
            onClick = {
                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                    putExtra(
                        Intent.EXTRA_TEXT,
                        res.getString(R.string.w4m_referral_share_text, myReferralCode, "https://play.google.com/store/apps/details?id=${context.packageName}")
                    )
                    type = "text/plain"
                }
                context.startActivity(Intent.createChooser(sendIntent, res.getString(R.string.w4m_referral_chooser)))
            }
        )
        Spacer(modifier = Modifier.height(AppTheme.spacing.sm))
        AppButton(
            text = stringResource(R.string.w4m_referral_copy),
            style = AppButtonStyle.Secondary,
            onClick = {
                clipboardManager.setText(AnnotatedString(myReferralCode))
                feedbackMessage = R.string.w4m_referral_copied
            }
        )

        AppSectionSpacer()
        AppSectionTitle(stringResource(R.string.w4m_referral_have_code))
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
                        text = stringResource(R.string.w4m_referral_hint),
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
            text = stringResource(if (codeRedeemed) R.string.w4m_referral_redeemed else R.string.w4m_referral_redeem),
            enabled = inputCode.isNotBlank() && !codeRedeemed,
            onClick = {
                codeRedeemed = true
                feedbackMessage = R.string.w4m_referral_redeemed_msg
            }
        )

        feedbackMessage?.let { AppFootnote(stringResource(it)) }
        AppSectionSpacer()
    }
}
