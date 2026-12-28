package com.blur.notch.notificationbar.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blur.notch.notificationbar.ui.theme.AppTheme

/** A still picture of the island showing one feature: icon, camera, sample value. Decorative; the text says the same. */
@Composable
fun MiniIsland(glyph: PillGlyph?, tint: Color = Color.White, value: String = "", off: Boolean = false) {
    Row(
        Modifier
            .clearAndSetSemantics {}
            .alpha(if (off) 0.45f else 1f)
            .size(width = 124.dp, height = 24.dp)
            .background(Color.Black, CircleShape)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.weight(1f)) { if (glyph != null) PillIcon(glyph = glyph, tint = tint, size = 14.dp) }
        Box(Modifier.size(10.dp).background(Color(0xFF26262A), CircleShape))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            AppText(text = value, style = AppTheme.typography.caption.copy(fontSize = 11.sp), color = tint, maxLines = 1)
        }
    }
}

/** What a tap leads to: the island with a finger ring, then either an app window or the island's card. */
@Composable
fun TapResultArt(expand: Boolean) {
    val line = AppTheme.colors.textSecondary.copy(alpha = 0.35f)
    Column(
        Modifier.clearAndSetSemantics {},
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Box(Modifier.size(width = 56.dp, height = 16.dp).background(Color.Black, CircleShape))
            Box(Modifier.size(22.dp).border(2.dp, AppTheme.colors.accent, CircleShape))
        }
        if (expand) {
            Column(
                Modifier.width(96.dp).height(64.dp).background(Color.Black, RoundedCornerShape(18.dp)).padding(10.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(20.dp).background(AppTheme.colors.accent, RoundedCornerShape(6.dp)))
                    Box(Modifier.size(width = 40.dp, height = 5.dp).background(Color.White, CircleShape))
                }
                Box(Modifier.fillMaxWidth().height(10.dp).background(Color(0xFF3A3A3C), CircleShape))
            }
        } else {
            // A full phone screen: the app has taken over.
            Column(
                Modifier.width(48.dp).height(64.dp)
                    .background(AppTheme.colors.surface, RoundedCornerShape(8.dp))
                    .border(2.dp, line, RoundedCornerShape(8.dp))
                    .padding(6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(Modifier.fillMaxWidth().height(10.dp).background(AppTheme.colors.accent, RoundedCornerShape(3.dp)))
                repeat(3) { Box(Modifier.fillMaxWidth().height(5.dp).background(line, CircleShape)) }
            }
        }
        Spacer(Modifier.height(0.dp))
    }
}
