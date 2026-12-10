package com.blur.notch.notificationbar.ui.island.compact

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.layout
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.blur.notch.notificationbar.data.liveactivity.ActivityLiveValue
import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.data.model.LiveActivityKind
import com.blur.notch.notificationbar.ui.components.PackageIcon
import com.blur.notch.notificationbar.ui.components.PillIslandSpec
import com.blur.notch.notificationbar.service.IslandStateManager
import com.blur.notch.notificationbar.ui.island.kit.IslandAccent
import com.blur.notch.notificationbar.ui.island.kit.IslandDoneMorph
import com.blur.notch.notificationbar.ui.island.kit.IslandProgressRing
import com.blur.notch.notificationbar.ui.island.kit.IslandWingText
import com.blur.notch.notificationbar.ui.island.kit.compactClampedDensity
import com.blur.notch.notificationbar.ui.island.tokens.IslandLayout
import com.blur.notch.notificationbar.ui.island.tokens.IslandType

/** #9 live value of the second activity: a clock (timer, stopwatch, recording) or a progress ring (download, Live Update). */
@Immutable
internal data class CompanionBubbleContent(
    val text: String? = null,
    val accent: Color = Color.White,
    val recordingDot: Boolean = false,
    val ring: Float? = null,
    val packageName: String? = null,
    val done: Boolean = false,
)

internal object CompanionBubblePolicy {
    private val RecordingDot = 6.dp
    private val DotGap = 3.dp

    /** [live] is the manager's ticking value (clock / percent); [info], when passed, adds the app icon and the done state. */
    fun content(kind: LiveActivityKind?, info: LiveActivityInfo?, live: ActivityLiveValue?): CompanionBubbleContent? {
        val value = live?.takeIf { it.kind == kind && (info == null || it.id == info.id) }
        val progress = (value?.progress ?: info?.progress)?.takeIf { it in 0f..1f }
        val pkg = info?.sourcePackage
        return when (kind) {
            LiveActivityKind.TIMER, LiveActivityKind.ALARM, LiveActivityKind.STOPWATCH ->
                value?.text?.let { CompanionBubbleContent(it, IslandAccent.orange) }
            LiveActivityKind.SCREEN_RECORDING, LiveActivityKind.VOICE_MEMO ->
                value?.text?.let { CompanionBubbleContent(it, IslandAccent.red, recordingDot = true) }
            LiveActivityKind.DOWNLOAD, LiveActivityKind.AIR_DROP ->
                progress?.let { CompanionBubbleContent(ring = it, accent = IslandAccent.blue, packageName = pkg) }
            LiveActivityKind.LIVE_UPDATE -> when {
                info != null && !info.isRunning && progress == 1f -> CompanionBubbleContent(done = true)
                value?.text != null && progress == null -> CompanionBubbleContent(value.text)
                progress != null -> CompanionBubbleContent(ring = progress, accent = IslandAccent.blue, packageName = pkg)
                else -> null
            }
            else -> null
        }
    }

    fun needsWide(content: CompanionBubbleContent?, measurer: TextMeasurer, density: Density): Boolean {
        val text = content?.text ?: return false
        val textWidth = with(density) {
            measurer.measure(text, IslandType.bubbleValue, maxLines = 1, softWrap = false, density = density).size.width.toDp()
        }
        val dot = if (content.recordingDot) RecordingDot + DotGap else 0.dp
        return textWidth + dot + IslandLayout.bubbleInset * 2 > PillIslandSpec.pillHeight.dp
    }

    fun dotSize(): Dp = RecordingDot
    fun dotGap(): Dp = DotGap
}

/** Reads L's per-second [IslandStateManager.companionLiveValue] as State, so only the circle recomposes per tick. */
@Composable
internal fun rememberCompanionBubbleContent(kind: LiveActivityKind?, info: LiveActivityInfo?): State<CompanionBubbleContent?> {
    val live = IslandStateManager.companionLiveValue.collectAsState()
    return remember(kind, info) { derivedStateOf { if (kind == null) null else CompanionBubblePolicy.content(kind, info, live.value) } }
}

/** 36.67·scale circle; 45·scale oval only while the text needs it. */
@Composable
internal fun rememberCompanionBubbleWidth(content: State<CompanionBubbleContent?>): Dp {
    val measurer = rememberTextMeasurer()
    val density = compactClampedDensity()
    val wide by remember(measurer, density) {
        derivedStateOf { CompanionBubblePolicy.needsWide(content.value, measurer, density) }
    }
    return (if (wide) PillIslandSpec.companionWideWidth else PillIslandSpec.pillHeight).dp
}

@Composable
internal fun CompanionLiveBubble(
    content: State<CompanionBubbleContent?>,
    kind: LiveActivityKind?,
    width: Dp,
    glyphSize: Dp = IslandLayout.bubbleGlyph,
) {
    val value = content.value
    val glyph: @Composable () -> Unit = { ActivityGlyph(kind, size = glyphSize) }
    when {
        value == null -> glyph()
        value.done -> IslandDoneMorph(true, size = PillIslandSpec.pillHeight.dp - IslandLayout.bubbleInset * 2) { glyph() }
        value.ring != null -> Box(contentAlignment = Alignment.Center) {
            IslandProgressRing(value.ring, value.accent, size = PillIslandSpec.pillHeight.dp - IslandLayout.bubbleInset * 2)
            if (value.packageName != null) PackageIcon(value.packageName,
                Modifier.size(IslandLayout.compactTrailingGlyph).clip(CircleShape), contentDescription = null)
            else glyph()
        }
        value.text != null -> Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(CompanionBubblePolicy.dotGap())
        ) {
            if (value.recordingDot) Box(Modifier.size(CompanionBubblePolicy.dotSize()).clip(CircleShape).background(value.accent))
            val dot = if (value.recordingDot) CompanionBubblePolicy.dotSize() + CompanionBubblePolicy.dotGap() else 0.dp
            IslandWingText(
                value.text, IslandType.bubbleValue.copy(color = value.accent),
                maxWidth = width - IslandLayout.bubbleInset * 2 - dot, icon = if (value.recordingDot) null else glyph
            )
        }
        else -> glyph()
    }
}

/** Second activity when pill + circle would not fit: an 18 dp glyph badge on the pill's top-end corner, taking no width. */
@Composable
internal fun CompanionCornerBadge(kind: LiveActivityKind) {
    Box(
        Modifier
            .layout { measurable, constraints ->
                val p = measurable.measure(constraints)
                layout(0, p.height) { p.placeRelative(-p.width / 2, 0) }
            }
            .size(IslandLayout.badgeHeight)
            .clip(CircleShape)
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) { ActivityGlyph(kind, size = IslandLayout.badgeHeight) }
}
