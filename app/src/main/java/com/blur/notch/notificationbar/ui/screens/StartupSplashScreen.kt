package com.blur.notch.notificationbar.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.ui.components.AppText
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.kit.AppBackground
import com.blur.notch.notificationbar.ui.kit.AppHero
import com.blur.notch.notificationbar.ui.motion.rememberBreathing
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.blur.notch.notificationbar.R
import androidx.compose.ui.res.stringResource

/** Branded startup surface shown while persisted routing is being resolved. */
@Composable
fun StartupSplashScreen() {
    val breath by rememberBreathing(min = 0.94f, max = 1f, durationMillis = 2400)

    AppBackground {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Short-lived surface: no pop-in, or the mark can leave before it appears.
            AppHero(glow = AppTheme.colors.accent, popIn = false) {
                Box(
                    modifier = Modifier
                        .size(AppTheme.size.heroArt)
                        .graphicsLayer {
                            scaleX = breath
                            scaleY = breath
                            alpha = 0.7f + 0.3f * (breath - 0.94f) / 0.06f
                        }
                        .background(AppTheme.colors.textPrimary, RoundedCornerShape(AppTheme.radius.xl + 4.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    PillIcon(
                        glyph = PillGlyph.Notch,
                        tint = AppTheme.colors.background,
                        size = 42.dp
                    )
                }
            }

            Spacer(modifier = Modifier.height(AppTheme.spacing.xl))
            AppText(
                text = stringResource(R.string.app_name),
                style = AppTheme.typography.h1,
                color = AppTheme.colors.textPrimary
            )
            Spacer(modifier = Modifier.height(AppTheme.spacing.xs))
            AppText(
                text = stringResource(R.string.w4m_splash_tagline),
                style = AppTheme.typography.bodySmall,
                color = AppTheme.colors.textSecondary
            )
        }
    }
}
