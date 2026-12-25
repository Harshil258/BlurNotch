package com.blur.notch.notificationbar.ui.components.live

import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.ui.components.IslandImage
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.rememberSourceImage
import com.blur.notch.notificationbar.ui.island.compact.CompactLiveValuePill
import com.blur.notch.notificationbar.ui.island.expanded.IslandExpandedScaffold
import com.blur.notch.notificationbar.ui.island.expanded.IslandLine
import com.blur.notch.notificationbar.ui.island.kit.IslandAccent
import com.blur.notch.notificationbar.ui.island.kit.IslandBadge
import com.blur.notch.notificationbar.ui.island.kit.IslandButton
import com.blur.notch.notificationbar.ui.island.kit.IslandButtonStyle
import com.blur.notch.notificationbar.ui.island.kit.IslandGlyphTile
import com.blur.notch.notificationbar.ui.island.kit.IslandProgressBar
import com.blur.notch.notificationbar.ui.island.tokens.IslandLayout
import com.blur.notch.notificationbar.ui.island.tokens.IslandType
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color

internal enum class DeliveryPhase { Active, Delivered, Failed, Canceled }

internal fun deliveryPhase(badge: String?, progress: Float?): DeliveryPhase {
    val b = badge.orEmpty().uppercase()
    return when {
        "CANCEL" in b -> DeliveryPhase.Canceled
        "FAIL" in b -> DeliveryPhase.Failed
        "DELIVERED" in b || (badge == null && progress != null && progress >= 1f) -> DeliveryPhase.Delivered
        else -> DeliveryPhase.Active
    }
}

private val DeliveryPhase.accent: Color get() = when (this) {
    DeliveryPhase.Active -> IslandAccent.orange
    DeliveryPhase.Delivered -> IslandAccent.green
    DeliveryPhase.Failed -> IslandAccent.red
    DeliveryPhase.Canceled -> IslandType.subtitle.color
}

private val DeliveryPhase.glyph: PillGlyph get() = when (this) {
    DeliveryPhase.Active -> PillGlyph.Car
    DeliveryPhase.Delivered -> PillGlyph.Check
    DeliveryPhase.Failed, DeliveryPhase.Canceled -> PillGlyph.Close
}

// "Arrives in 12 min" -> "12 min"; values without a number (e.g. "Arriving soon") are not an ETA.
internal fun shortEta(value: String?): String? =
    value?.takeIf { it.any(Char::isDigit) }?.let { Regex("""<?\d+\s*(?:minutes?|mins?|m|hours?|hrs?|h)\b""", RegexOption.IGNORE_CASE).find(it)?.value ?: it }

private val Milestones = listOf("Packed" to 0.01f, "On the way" to 0.4f, "Delivered" to 1f)

@Composable
fun DeliveryIslandExpanded(
    info: LiveActivityInfo?,
    title: String = "",
    subtitle: String = "",
    progressOverride: Float? = null,
    onCallAction: () -> Unit = {},
) {
    val badge = info?.statusBadgeText?.ifBlank { null }
    val progress = (info?.progress ?: progressOverride)?.coerceIn(0f, 1f)
    val phase = deliveryPhase(badge, progress)
    val accent = phase.accent
    val name = info?.entityName?.ifBlank { null } ?: info?.title?.ifBlank { null } ?: title.ifBlank { "Delivery" }
    val eta = if (phase == DeliveryPhase.Active) shortEta(info?.primaryMetric) else null
    val statusLine = listOf(info?.subtitle, info?.secondaryText, subtitle).firstOrNull { line ->
        !line.isNullOrBlank() && !line.equals(badge, true) && !line.equals(name, true) && line != eta
    }
    val driver = info?.secondaryMetric?.ifBlank { null }
    val canCall = phase == DeliveryPhase.Active && !info?.actionPhoneNumber.isNullOrBlank()
    IslandExpandedScaffold(
        title = name,
        subtitle = statusLine,
        titleBadge = if (badge == null) null else {{ IslandBadge(badge, accent) }},
        leading = {
            IslandImage(rememberSourceImage(info?.sourceImagePath), name, Modifier.size(IslandLayout.avatar).clip(CircleShape)) {
                IslandGlyphTile(phase.glyph, accent)
            }
        },
        trailing = if (eta == null) null else {{ IslandLine(eta, IslandType.value.copy(color = accent)) }},
        body = if (progress == null || phase == DeliveryPhase.Canceled) null else {{
            IslandProgressBar(progress, accent)
            if (phase != DeliveryPhase.Failed && info?.kind != com.blur.notch.notificationbar.data.model.LiveActivityKind.RIDE) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Milestones.forEach { (label, at) ->
                    IslandLine(label, if (progress >= at) IslandType.caption.copy(color = accent) else IslandType.caption)
                }
            }
            if (driver != null && !canCall) IslandLine(driver, IslandType.caption)
        }},
        actions = if (!canCall) null else {{
            IslandButton(
                label = driver?.substringBefore(" ·")?.let { "Call $it" } ?: "Call",
                onClick = onCallAction, modifier = Modifier.weight(1f),
                style = IslandButtonStyle.Tinted, glyph = PillGlyph.Phone, accent = IslandAccent.green
            )
        }}
    )
}

@Composable
fun DeliveryIslandCompact(info: LiveActivityInfo?, title: String = "") {
    val badge = info?.statusBadgeText?.ifBlank { null }
    val phase = deliveryPhase(badge, info?.progress)
    val value = (if (phase == DeliveryPhase.Active) shortEta(info?.primaryMetric) else null)
        ?: badge?.lowercase()?.replaceFirstChar(Char::uppercase)
        ?: info?.primaryMetric?.ifBlank { null } ?: title.ifBlank { null }
    CompactLiveValuePill(phase.glyph, phase.accent, value)
}
