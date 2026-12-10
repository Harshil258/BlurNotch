package com.blur.notch.notificationbar.ui.island.expanded

import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.blur.notch.notificationbar.ui.localization.appString
import androidx.compose.foundation.layout.Arrangement

import android.os.Build
import androidx.compose.ui.draw.drawWithContent
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.data.model.MusicTrack
import com.blur.notch.notificationbar.ui.components.PillGlyph
import com.blur.notch.notificationbar.ui.components.PillIcon
import com.blur.notch.notificationbar.ui.components.UriArtwork
import com.blur.notch.notificationbar.ui.components.figmaInkSize
import com.blur.notch.notificationbar.ui.icons.IslandIcon
import com.blur.notch.notificationbar.ui.icons.ReferenceMusicGlyphs
import com.blur.notch.notificationbar.ui.theme.IslandReferenceFonts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Expanded music renderer traced from the reference layout_notch_big_music.xml:
 * a black 30sdp card with a blurred album backdrop (alpha 0.6), a 50sdp album
 * thumbnail, 13sdp semibold title / 10sdp medium artist, a 15sdp scrubber with
 * 10sdp duration labels, and a five-button transport chain weighted
 * 0.2 / 0.15 / 0.3 / 0.15 / 0.2. The shell supplies the black background and
 * outer corner; this composable fills it.
 */
@Composable
fun ExpandedMusicCard(
    track: MusicTrack?,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
    onPlayPause: () -> Unit = {},
    onNext: () -> Unit = {},
    onPrevious: () -> Unit = {},
    onSeek: (Float) -> Unit = {},
    onOpenApp: (() -> Unit)? = null
) {
    val title = track?.title ?: "Music"
    val artist = track?.artist ?: ""
    val artUri = track?.albumArtUri
    val totalMs = track?.durationMs ?: 0L
    val startRatio = if (totalMs > 0) (track!!.positionMs.toFloat() / totalMs).coerceIn(0f, 1f) else 0f
    var seekProgress by remember(track) { mutableFloatStateOf(startRatio) }

    val L = com.blur.notch.notificationbar.ui.island.tokens.IslandLayout
    val T = com.blur.notch.notificationbar.ui.island.tokens.IslandType
    Box(modifier = modifier.fillMaxWidth()) {
        if (!artUri.isNullOrBlank()) {
            UriArtwork(
                uri = artUri,
                fallbackRes = R.drawable.music_default_art,
                contentDescription = null,
                // Modifier.blur is a no-op below API 31: dim the sharp art under a dark scrim instead.
                // R-19: art at 35 % under a 45 % black scrim keeps the 60 % white artist line >= 4.5:1 on bright covers.
                modifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                    Modifier.matchParentSize().blur(24.dp).alpha(0.35f).drawWithContent { drawContent(); drawRect(Color.Black.copy(alpha = 0.45f)) }
                else Modifier.matchParentSize().drawWithContent { drawContent(); drawRect(Color.Black.copy(alpha = 0.72f)) },
                contentScale = ContentScale.Crop
            )
        }
        Column(
            Modifier
                .fillMaxWidth()
                .padding(start = L.textInset, end = L.controlInset, top = L.verticalInset, bottom = L.verticalInset)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                val artShape = RoundedCornerShape(L.artworkRadius)
                if (artUri.isNullOrBlank()) Box(
                    Modifier.size(52.dp).clip(artShape).background(L.controlFill),
                    contentAlignment = Alignment.Center
                ) { PillIcon(PillGlyph.Music, tint = Color.White.copy(alpha = 0.6f), size = L.compactGlyph) }
                else UriArtwork(
                    uri = artUri,
                    fallbackRes = R.drawable.music_default_art,
                    contentDescription = null,
                    modifier = Modifier.size(52.dp).clip(artShape),
                    contentScale = ContentScale.Crop
                )
                Spacer(Modifier.width(L.identityGap))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(L.textGap)) {
                    IslandLine(title, T.title)
                    if (artist.isNotBlank()) IslandLine(artist, T.subtitle)
                }
                if (onOpenApp != null) {
                    Spacer(Modifier.width(L.rowGap))
                    IslandRoundControl(PillGlyph.Expand, onOpenApp, "Open app", size = L.closeVisual, glyphSize = L.closeVisual * 0.5f)
                }
            }
            Spacer(Modifier.height(L.blockGap))
            Row(Modifier.fillMaxWidth().padding(end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                // R-18: min widths, not fixed, so "-12:34" and "1:02:33" never ellipsize; tabular digits keep the bar still.
                IslandLine(formatDuration((seekProgress * totalMs).toLong()), T.caption.copy(fontFeatureSettings = "tnum"), Modifier.widthIn(min = 36.dp))
                MusicScrubber(
                    progress = seekProgress,
                    onProgressChange = { seekProgress = it; onSeek(it) },
                    modifier = Modifier.weight(1f).height(20.dp).padding(horizontal = 6.dp)
                )
                IslandLine("-" + formatDuration(((1f - seekProgress) * totalMs).toLong()),
                    T.caption.copy(textAlign = TextAlign.End, fontFeatureSettings = "tnum"), Modifier.widthIn(min = 40.dp))
            }
            Spacer(Modifier.height(L.rowGap))
            Row(
                Modifier.fillMaxWidth().height(L.touchTarget).padding(end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TransportCell(weight = 0.2f, label = appString("Back 15 seconds"), onClick = {
                    val next = (seekProgress - SKIP_MS / totalMs.coerceAtLeast(1L)).coerceAtLeast(0f)
                    seekProgress = next
                    onSeek(next)
                }) { TransportGlyph(PillGlyph.SkipBack15) }
                TransportCell(weight = 0.2f, label = appString("Previous"), onClick = onPrevious) { TransportGlyph(PillGlyph.Backward) }
                TransportCell(weight = 0.2f, label = appString(if (isPlaying) "Pause" else "Play"), onClick = onPlayPause) {
                    TransportGlyph(if (isPlaying) PillGlyph.Pause else PillGlyph.Play)
                }
                TransportCell(weight = 0.2f, label = appString("Next"), onClick = onNext) { TransportGlyph(PillGlyph.Forward) }
                TransportCell(weight = 0.2f, label = appString("Forward 15 seconds"), onClick = {
                    val next = (seekProgress + SKIP_MS / totalMs.coerceAtLeast(1L)).coerceAtMost(1f)
                    seekProgress = next
                    onSeek(next)
                }) { TransportGlyph(PillGlyph.SkipForward15) }
            }
        }
    }
}

private const val SKIP_MS = 15000f

// One family: every transport glyph at its native Figma ink size, so weights match.
@Composable
private fun TransportGlyph(glyph: PillGlyph) = PillIcon(glyph, tint = Color.White, size = glyph.figmaInkSize())

@Composable
private fun androidx.compose.foundation.layout.RowScope.TransportCell(
    weight: Float,
    label: String,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .weight(weight)
            .fillMaxHeight()
            .clickable(role = androidx.compose.ui.semantics.Role.Button, onClickLabel = label) { onClick() }
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

@Composable
private fun DurationLabel(text: String, modifier: Modifier = Modifier, align: TextAlign) {
    Text(
        text = text,
        color = Color.White,
        fontSize = 10.sp,
        fontWeight = FontWeight.Normal,
        fontFamily = IslandReferenceFonts.Text,
        maxLines = 1,
        textAlign = align,
        modifier = modifier.alpha(0.5f)
    )
}

@Composable
private fun MusicScrubber(
    progress: Float,
    onProgressChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var widthPx by remember { mutableFloatStateOf(0f) }
    val latestProgress by androidx.compose.runtime.rememberUpdatedState(progress)
    Box(
        modifier = modifier
            .onSizeChanged { widthPx = it.width.toFloat() }
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (widthPx > 0f) onProgressChange((offset.x / widthPx).coerceIn(0f, 1f))
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    if (widthPx > 0f) onProgressChange((change.position.x / widthPx).coerceIn(0f, 1f))
                }
            }
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val trackHeight = 5.dp.toPx()
            val top = (size.height - trackHeight) / 2f
            val radius = CornerRadius(trackHeight / 2f, trackHeight / 2f)
            drawRoundRect(
                color = Color(0x63FFFFFF),
                topLeft = Offset(0f, top),
                size = Size(size.width, trackHeight),
                cornerRadius = radius
            )
            val filled = size.width * latestProgress.coerceIn(0f, 1f)
            if (filled > 0f) {
                drawRoundRect(
                    color = Color.White,
                    topLeft = Offset(0f, top),
                    size = Size(filled, trackHeight),
                    cornerRadius = radius
                )
            }
        }
    }
}

private fun formatDuration(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}