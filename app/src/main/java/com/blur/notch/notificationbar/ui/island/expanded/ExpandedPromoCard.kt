package com.blur.notch.notificationbar.ui.island.expanded

import androidx.compose.ui.res.stringResource
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.ui.theme.IslandReferenceFonts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.rememberLottieComposition

private val WelcomePlaceholderBrush = Brush.verticalGradient(listOf(Color(0xFFF6F2FF), Color(0xFFE6F4FF)))

// First-run welcome (D-31): a dark island card that previews what the island does, one premium CTA.
@Composable
fun WelcomeIslandCard(
    onGo: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    nudge: com.blur.notch.notificationbar.data.engagement.IslandNudge? = null
) {
    val kit = com.blur.notch.notificationbar.ui.island.kit.IslandAccent
    IslandExpandedScaffold(
        title = nudge?.title ?: stringResource(R.string.w4i_i_promo_title),
        subtitle = if (nudge != null) null else stringResource(R.string.w4i_i_promo_subtitle),
        modifier = modifier,
        leading = {
            com.blur.notch.notificationbar.ui.island.kit.IslandGlyphTile(
                if (nudge != null) com.blur.notch.notificationbar.ui.components.PillGlyph.Bell
                else com.blur.notch.notificationbar.ui.components.PillGlyph.Sparkles,
                kit.purple,
                brand = true
            )
        },
        onClose = onClose,
        body = {
            if (nudge != null) {
                IslandLine(
                    nudge.body,
                    com.blur.notch.notificationbar.ui.island.tokens.IslandType.body,
                    maxLines = 3
                )
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = androidx.compose.foundation.layout.Arrangement.SpaceEvenly) {
                    for ((g, label, c) in listOf(
                        Triple(com.blur.notch.notificationbar.ui.components.PillGlyph.Music, stringResource(R.string.w4i_i_music), kit.purple),
                        Triple(com.blur.notch.notificationbar.ui.components.PillGlyph.Phone, stringResource(R.string.w4i_i_calls), kit.green),
                        Triple(com.blur.notch.notificationbar.ui.components.PillGlyph.Bell, stringResource(R.string.w4i_i_alerts), kit.orange)
                    )) {
                        androidx.compose.foundation.layout.Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(com.blur.notch.notificationbar.ui.island.tokens.IslandLayout.textGap * 2)
                        ) {
                            com.blur.notch.notificationbar.ui.island.kit.IslandGlyphTile(g, c)
                            IslandLine(label, com.blur.notch.notificationbar.ui.island.tokens.IslandType.caption)
                        }
                    }
                }
            }
        },
        actions = {
            com.blur.notch.notificationbar.ui.island.kit.IslandTextButton(stringResource(R.string.w4i_i_later), onClose, Modifier.weight(1f))
            com.blur.notch.notificationbar.ui.island.kit.IslandButton(
                nudge?.button?.ifBlank { stringResource(R.string.nudge_open) } ?: stringResource(R.string.w4i_i_customize),
                onGo,
                Modifier.weight(1f),
                com.blur.notch.notificationbar.ui.island.kit.IslandButtonStyle.Premium
            )
        }
    )
}
