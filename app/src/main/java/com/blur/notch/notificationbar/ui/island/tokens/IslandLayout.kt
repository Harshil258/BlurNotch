package com.blur.notch.notificationbar.ui.island.tokens

import com.blur.notch.notificationbar.ui.theme.IslandReferenceFonts
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Island layout contract (DECISIONS D-25), measured from the vendor captures in reference-captures/. */
object IslandLayout {
    val textInset = 16.dp // one edge for text, icons and buttons
    val controlInset = 16.dp
    val minInset = 14.dp
    val verticalInset = 16.dp
    val textGap = 2.dp
    val rowGap = 8.dp
    val blockGap = 12.dp
    val identityGap = 12.dp
    val leadingGlyph = 32.dp
    val avatar = 40.dp
    val roundControl = 44.dp
    val primaryControl = 52.dp
    val closeVisual = 30.dp
    val touchTarget = 48.dp
    val actionHeight = 34.dp
    val actionHorizontalPadding = 13.dp
    val actionMinWidth = 64.dp
    val actionGap = 8.dp
    val minHeight = 84.dp
    val maxHeight = 160.dp
    val artworkRadius = 10.dp
    val compactGlyph = 22.dp
    /** Visible size of a line or solid glyph beside a 22 dp app icon. */
    val compactInk = 19.dp
    // Compact wings (D-44 icon-pair profile): every compact pill without a measured specimen uses these.
    val compactLeadingInset = 7.dp
    val compactTrailingInset = 9.dp
    val compactTrailingGlyph = 18.dp
    val compactGap = 5.dp
    val compactArtwork = 24.dp
    val compactArtworkRadius = 6.dp
    val compactWaveHeight = 14.dp
    val compactDigitsTrailingInset = 10.dp // LRS alarm/timer compact: digits 10 pt from the right edge
    val bubbleGlyph = 16.dp
    val bubbleInset = 4.dp // detached circle: content clearance from the capsule edge
    val compactWingMaxWidth = 96.dp // Android 16 status chip: one wing never exceeds 96 dp
    val landscapeDot = 28.dp
    val badgeHeight = 18.dp
    val badgeHorizontalPadding = 5.dp
    val progressBar = 6.dp
    val progressPoint = 10.dp
    val progressTracker = 20.dp
    val progressSegmentGap = 2.dp
    const val DONE_CHECK_MS = 2_000L
    val rimWidth = 1.dp
    val hairline = 0.5.dp
    val legacyCardPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp) // pre-scaffold reference cards
    // Compact text stays inside the reference capsule height; expanded cards keep full font scaling.
    const val compactMaxFontScale = 1.15f
    const val expandedMaxFontScale = 1.3f
    val controlFill = Color.White.copy(alpha = 0.15f)
    val surfaceRaised = Color(0xFF1C1C1E)
}

object IslandType {
    private val base = TextStyle(
        fontFamily = IslandReferenceFonts.Text,
        color = Color.White,
        textDirection = androidx.compose.ui.text.style.TextDirection.Content,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both)
    )
    private const val TABULAR = "tnum"
    val title = base.copy(fontSize = 17.sp, lineHeight = 21.sp, fontWeight = FontWeight.SemiBold)
    val subtitle = base.copy(fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.6f))
    val body = base.copy(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal, color = Color.White.copy(alpha = 0.7f))
    val caption = base.copy(fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium, color = Color.White.copy(alpha = 0.5f))
    val status = base.copy(fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = TABULAR)
    val compactValue = base.copy(fontSize = 15.sp, lineHeight = 19.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = TABULAR)
    val value = base.copy(fontSize = 20.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = TABULAR)
    val hero = base.copy(fontSize = 34.sp, lineHeight = 38.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = TABULAR)
    val bubbleValue = base.copy(fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold, fontFeatureSettings = TABULAR)
    val compactFraction = base.copy(fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.Medium, fontFeatureSettings = TABULAR)
    val menuRow = base.copy(fontSize = 15.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium)
    val badge = base.copy(fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.3.sp)
    val action = base.copy(fontSize = 13.sp, lineHeight = 17.sp, fontWeight = FontWeight.SemiBold)
}
