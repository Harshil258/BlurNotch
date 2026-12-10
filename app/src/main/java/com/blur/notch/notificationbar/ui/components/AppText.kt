package com.blur.notch.notificationbar.ui.components

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.blur.notch.notificationbar.ui.localization.appString

/**
 * Universal token-driven Text composable.
 * Every text in the app uses this component with an AppTheme.typography token,
 * ensuring 100% adaptability and global token switching.
 */
@Composable
fun AppText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = AppTheme.typography.body,
    fontSize: TextUnit = TextUnit.Unspecified,
    color: Color = Color.Unspecified,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    fontWeight: FontWeight? = null,
    fontFamily: androidx.compose.ui.text.font.FontFamily? = null,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    lineHeight: TextUnit = TextUnit.Unspecified
) {
    val resolvedColor = when {
        color != Color.Unspecified -> color
        style.color != Color.Unspecified -> style.color
        else -> AppTheme.colors.textPrimary
    }
    var finalStyle = style.copy(color = resolvedColor)

    if (fontSize != TextUnit.Unspecified) {
        finalStyle = finalStyle.copy(fontSize = fontSize)
    }
    if (textAlign != null) {
        finalStyle = finalStyle.copy(textAlign = textAlign)
    }
    if (fontWeight != null) {
        finalStyle = finalStyle.copy(fontWeight = fontWeight)
    }
    if (fontFamily != null) {
        finalStyle = finalStyle.copy(fontFamily = fontFamily)
    }
    if (letterSpacing != TextUnit.Unspecified) {
        finalStyle = finalStyle.copy(letterSpacing = letterSpacing)
    }
    if (lineHeight != TextUnit.Unspecified) {
        finalStyle = finalStyle.copy(lineHeight = lineHeight)
    }

    BasicText(
        text = appString(text),
        modifier = modifier,
        style = finalStyle,
        maxLines = maxLines,
        overflow = overflow
    )
}
