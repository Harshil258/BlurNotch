package com.blur.notch.notificationbar.ui.island.primitives

import com.blur.notch.notificationbar.ui.island.tokens.IslandReferenceTokens
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun ReferenceSquircleAvatar(
    initials: String,
    modifier: Modifier = Modifier,
    size: Dp = IslandReferenceTokens.CompactAvatarSize,
    cornerRadius: Dp = IslandReferenceTokens.SquircleCornerRadius,
    gradientColors: List<Color> = listOf(Color(0xFF5E5CE6), Color(0xFFBF5AF2)),
    badgeColor: Color? = null
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(cornerRadius))
            .background(Brush.linearGradient(gradientColors))
            .border(0.5.dp, Color(0x33FFFFFF), RoundedCornerShape(cornerRadius)),
        contentAlignment = Alignment.Center
    ) {
        val fontSize = if (size <= 24.dp) 10.sp else if (size <= 32.dp) 12.sp else 18.sp
        Text(
            text = initials.take(2).uppercase(),
            color = Color.White,
            fontSize = fontSize,
            fontWeight = FontWeight.Bold
        )

        if (badgeColor != null) {
            Box(
                modifier = Modifier
                    .size(size * 0.35f)
                    .align(Alignment.BottomEnd)
                    .clip(RoundedCornerShape(50))
                    .background(badgeColor)
                    .border(1.dp, Color.Black, RoundedCornerShape(50))
            )
        }
    }
}
