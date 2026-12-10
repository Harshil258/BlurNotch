package com.blur.notch.notificationbar.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.blur.notch.notificationbar.ui.motion.pressScale
import com.blur.notch.notificationbar.ui.theme.AppTheme
import com.blur.notch.notificationbar.ui.theme.IslandColors

/**
 * Semantic taxonomy for Blur notch notification bar actions (Blur notch notification bar V6D Specification).
 * Every action must communicate purpose, priority, and genuine platform capability.
 */
enum class IslandActionStyle {
    /** Best next action (e.g. verified Redial, Reply). High-contrast tinted capsule. */
    Primary,

    /** Secondary affordance (e.g. Open app, secondary messaging). Subdued but clearly enabled. */
    Secondary,

    /** Ringing call accept. Prominent green circular action with white glyph. */
    Positive,

    /** Decline/end call, stop active recording. Prominent red circular or capsule action. */
    Destructive,

    /** Dismiss/Done or quiet overflow. Quiet background, legible neutral text. */
    Tertiary,

    /** Toggle control (mute/speaker/video). Reflects confirmed hardware state. */
    Toggle,

    /** Informational status (not a button). No clickable affordance or fake chevron. */
    Passive,

    /** Overflow for additional supported actions when space is constrained. */
    Overflow
}

/** Semantic color accents for actions and status badges. */
enum class IslandSemanticAccent {
    Blue,
    Green,
    Red,
    Cyan,
    Orange,
    Neutral
}

/** Legacy call sites route through the kit so every island action has one look (D-28/D-31). */
@Composable
fun IslandActionPill(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    glyph: PillGlyph? = null,
    style: IslandActionStyle = IslandActionStyle.Primary,
    accent: IslandSemanticAccent? = null,
    contentDescription: String? = null,
    enabled: Boolean = true,
    fillWidth: Boolean = true
) {
    if (style == IslandActionStyle.Passive) {
        com.blur.notch.notificationbar.ui.island.kit.IslandBadge(label, IslandColors.TextSecondary, modifier)
        return
    }
    val kit = when {
        style == IslandActionStyle.Destructive || accent == IslandSemanticAccent.Red -> com.blur.notch.notificationbar.ui.island.kit.IslandButtonStyle.Destructive
        style == IslandActionStyle.Primary -> com.blur.notch.notificationbar.ui.island.kit.IslandButtonStyle.Primary
        style == IslandActionStyle.Positive -> com.blur.notch.notificationbar.ui.island.kit.IslandButtonStyle.Tinted
        else -> com.blur.notch.notificationbar.ui.island.kit.IslandButtonStyle.Neutral
    }
    // Close is a control, never a button label glyph.
    val shownGlyph = glyph?.takeUnless { it == PillGlyph.Close }
    com.blur.notch.notificationbar.ui.island.kit.IslandButton(
        label = label, onClick = { if (enabled) onClick() },
        modifier = modifier.semantics { if (contentDescription != null) this.contentDescription = contentDescription },
        style = kit, glyph = shownGlyph, accent = com.blur.notch.notificationbar.ui.island.kit.IslandAccent.green, fillWidth = fillWidth
    )
}

/** Legacy round action routed through the kit's IslandRoundControl. */
@Composable
fun IslandIconAction(
    glyph: PillGlyph,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: IslandActionStyle = IslandActionStyle.Secondary,
    visualSize: Dp = 44.dp,
    contentDescription: String,
    isActiveToggle: Boolean = false,
    enabled: Boolean = true
) {
    val (fill, tint) = when {
        style == IslandActionStyle.Positive -> com.blur.notch.notificationbar.ui.island.kit.IslandAccent.green to Color.White
        style == IslandActionStyle.Destructive -> com.blur.notch.notificationbar.ui.island.kit.IslandAccent.red to Color.White
        style == IslandActionStyle.Toggle && isActiveToggle -> Color.White to Color.Black
        else -> com.blur.notch.notificationbar.ui.island.tokens.IslandLayout.controlFill to Color.White
    }
    com.blur.notch.notificationbar.ui.island.expanded.IslandRoundControl(glyph, { if (enabled) onClick() }, contentDescription, modifier,
        size = visualSize, fill = fill, tint = tint)
}

/**
 * Standard horizontal control container for Blur notch notification bar actions.
 * Enforces consistent 8dp gaps and alignment without vertical layout breakage.
 */
@Composable
fun IslandControlRow(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(8.dp),
    verticalAlignment: Alignment.Vertical = Alignment.CenterVertically,
    content: @Composable RowScope.() -> Unit
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = horizontalArrangement,
        verticalAlignment = verticalAlignment,
        content = content
    )
}

/**
 * Safe, conservative platform action capability resolver.
 * Replaces dangerous getOrDefault(true) fallbacks with verifiable Intent checks.
 */
object IslandActionCapability {
    fun canDial(context: Context, phoneNumber: String?): Boolean {
        if (phoneNumber.isNullOrBlank() || !phoneNumber.any(Char::isDigit)) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phoneNumber"))
            context.packageManager.queryIntentActivities(intent, 0).isNotEmpty()
        }.getOrDefault(false)
    }

    fun canSendSms(context: Context, phoneNumber: String?): Boolean {
        if (phoneNumber.isNullOrBlank() || !phoneNumber.any(Char::isDigit)) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$phoneNumber"))
            context.packageManager.queryIntentActivities(intent, 0).isNotEmpty()
        }.getOrDefault(false)
    }

    fun canOpenSettings(context: Context, action: String = Settings.ACTION_SETTINGS): Boolean {
        return runCatching {
            val intent = Intent(action)
            context.packageManager.queryIntentActivities(intent, 0).isNotEmpty()
        }.getOrDefault(false)
    }
}

private data class ActionStyleColors(
    val bg: Color,
    val textColor: Color,
    val glyphTint: Color,
    val borderStroke: BorderDef?
)

private data class BorderDef(val width: Dp, val brush: Brush)

private fun accentToColor(accent: IslandSemanticAccent): Color = when (accent) {
    IslandSemanticAccent.Blue -> Color(0xFF0A84FF)
    IslandSemanticAccent.Green -> IslandColors.CapsuleGreen
    IslandSemanticAccent.Red -> IslandColors.CapsuleRed
    IslandSemanticAccent.Cyan -> IslandColors.CapsuleCyan
    IslandSemanticAccent.Orange -> Color(0xFFFB8B28)
    IslandSemanticAccent.Neutral -> Color.White
}
