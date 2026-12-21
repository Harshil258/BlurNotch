package com.blur.notch.notificationbar.ui.theme

import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.ui.components.applyTo
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.blur.notch.notificationbar.data.style.IslandFont

/** Official Inter4.1 static files. No runtime font download or API26-only variation requirement. */
object IslandReferenceFonts {
    val Text = FontFamily(
        Font(R.font.aurora_inter_text_light, FontWeight.Light),
        Font(R.font.aurora_inter_text_regular, FontWeight.Normal),
        Font(R.font.aurora_inter_text_medium, FontWeight.Medium),
        Font(R.font.aurora_inter_text_semibold, FontWeight.SemiBold),
        Font(R.font.aurora_inter_text_bold, FontWeight.Bold)
    )
    val Display = FontFamily(
        Font(R.font.aurora_inter_display_light, FontWeight.Light),
        Font(R.font.aurora_inter_display_regular, FontWeight.Normal),
        Font(R.font.aurora_inter_display_medium, FontWeight.Medium),
        Font(R.font.aurora_inter_display_semibold, FontWeight.SemiBold),
        Font(R.font.aurora_inter_display_bold, FontWeight.Bold)
    )

    // Exact font files shipped by the reference layout 6.61 (res/font/pill_*).
    val PillFontRegular = FontFamily(Font(R.font.pill_reg))
    val PillFontMedium = FontFamily(Font(R.font.pill_medium))
    val PillFontSemiBold = FontFamily(Font(R.font.pill_semi_bold))
    val PillFontBold = FontFamily(Font(R.font.pill_bold))

    // DigitalClock.java font pager order: elma_sansa, bruno_ace_sc, major_mono_regular, poiret_one.
    val StandByClockFonts = listOf(
        FontFamily(Font(R.font.elma_sansa)),
        FontFamily(Font(R.font.bruno_ace_sc)),
        FontFamily(Font(R.font.major_mono_regular)),
        FontFamily(Font(R.font.poiret_one))
    )
}

private val CondensedFamily = FontFamily(android.graphics.Typeface.create("sans-serif-condensed", android.graphics.Typeface.NORMAL))

/** D-135: the island's body family for a style typeface. */
internal fun IslandFont.textFamily(): FontFamily = when (this) {
    IslandFont.INTER -> IslandReferenceFonts.Text
    IslandFont.SYSTEM -> FontFamily.Default
    IslandFont.CONDENSED -> CondensedFamily
    IslandFont.MONO -> FontFamily.Monospace
}

internal fun IslandFont.displayFamily(): FontFamily = if (this == IslandFont.INTER) IslandReferenceFonts.Display else textFamily()

internal fun AppTypographyTokens.withIslandReferenceFonts(
    weight: com.blur.notch.notificationbar.data.style.IslandTextWeight =
        com.blur.notch.notificationbar.data.style.IslandTextWeight.MEDIUM,
    font: IslandFont = IslandFont.INTER,
): AppTypographyTokens {
    fun androidx.compose.ui.text.TextStyle.text() = copy(fontFamily = font.textFamily(),
        fontWeight = weight.applyTo(fontWeight),
        platformStyle = PlatformTextStyle(includeFontPadding = false))
    fun androidx.compose.ui.text.TextStyle.display() = text().copy(fontFamily = font.displayFamily())
    return copy(h1 = h1.display(), h2 = h2.display(), h3 = h3.display(),
        body = body.text(), bodySmall = bodySmall.text(), button = button.text(), caption = caption.text(),
        islandTitle = islandTitle.text(), islandSubtitle = islandSubtitle.text(),
        islandTime = islandTime.text().copy(fontFeatureSettings = "tnum"),
        islandBadge = islandBadge.text(), islandAction = islandAction.text(), badge = badge.text())
}
