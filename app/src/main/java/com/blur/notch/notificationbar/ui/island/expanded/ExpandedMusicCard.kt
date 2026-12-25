package com.blur.notch.notificationbar.ui.island.expanded

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Arrangement

import android.os.Build
import androidx.compose.ui.draw.drawWithContent
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.data.media.MusicCardPolicy
import androidx.compose.ui.graphics.asAndroidBitmap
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
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.graphics.toArgb
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
    val title = track?.title ?: stringResource(R.string.w4i_i_music)
    val artist = track?.artist ?: ""
    val artUri = track?.albumArtUri
    val totalMs = track?.durationMs ?: 0L
    val startRatio = if (totalMs > 0) (track!!.positionMs.toFloat() / totalMs).coerceIn(0f, 1f) else 0f
    var seekProgress by remember(track) { mutableFloatStateOf(startRatio) }

    val L = com.blur.notch.notificationbar.ui.island.tokens.IslandLayout
    val T = com.blur.notch.notificationbar.ui.island.tokens.IslandType
    // D-109: the scrim takes the cover's darkened colour; its alpha is computed so the artist line keeps 4.5:1 (R-19).
    val artState = com.blur.notch.notificationbar.ui.components.rememberSourceImage(artUri)
    val readyArt = (artState as? com.blur.notch.notificationbar.ui.components.IslandImageState.Ready)?.bitmap
    // Review fix 6: the 8x8 sample (and a HARDWARE bitmap copy) runs off the main thread.
    val tint by androidx.compose.runtime.produceState<Color?>(null, readyArt) {
        value = readyArt?.let { art ->
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { coverAccent(art) }
        }?.let { Color(MusicCardPolicy.cardTint(it)) }
    }
    val scrim = tint ?: Color.Black
    val blurredScrimAlpha = remember(scrim) { MusicCardPolicy.scrimAlpha(scrim.toArgb(), artAlpha = 0.35f, floor = if (tint != null) 0.55f else 0.45f) }
    val flatScrimAlpha = remember(scrim) { MusicCardPolicy.scrimAlpha(scrim.toArgb(), artAlpha = 1f, floor = if (tint != null) 0.75f else 0.72f) }
    val isRtl = androidx.compose.ui.platform.LocalLayoutDirection.current == androidx.compose.ui.unit.LayoutDirection.Rtl
    val longPressMs = androidx.compose.ui.platform.LocalViewConfiguration.current.longPressTimeoutMillis
    val swipePx = with(androidx.compose.ui.platform.LocalDensity.current) { MusicCardPolicy.SWIPE_DP.dp.toPx() }
    val latestNext by androidx.compose.runtime.rememberUpdatedState(onNext)
    val latestPrevious by androidx.compose.runtime.rememberUpdatedState(onPrevious)
    val downAt = remember { longArrayOf(0L) }
    // D-124 lyric line + P1-10 like: only for the session the card shows (demo / preview cards have none).
    val session by com.blur.notch.notificationbar.service.MediaPlaybackRegistry.snapshot.collectAsState()
    val ownSession = session?.takeIf { track != null && it.packageName == track.packageName }
    val lyric by com.blur.notch.notificationbar.service.MediaPlaybackRegistry.lyricLine.collectAsState()
    val tickerLyric = lyric?.takeIf { ownSession != null && it.isNotBlank() }
    // D-141: opt-in lrclib synced lyrics (Pro); the on-device ticker wins when the player publishes one.
    val lyricContext = androidx.compose.ui.platform.LocalContext.current
    val onlineLyricsOn by remember { com.blur.notch.notificationbar.data.preferences.AuroraPreferences(lyricContext).onlineLyrics }
        .collectAsState(initial = false)
    val onlineLyricsPro by remember {
        com.blur.notch.notificationbar.data.premium.Entitlements.getInstance(lyricContext)
            .canUseFlow(com.blur.notch.notificationbar.data.premium.Feature.ONLINE_LYRICS)
    }.collectAsState(initial = false)
    val fetchLyrics = onlineLyricsOn && onlineLyricsPro && ownSession != null
    val syncedLyrics by androidx.compose.runtime.produceState(
        emptyList<com.blur.notch.notificationbar.data.media.LrcLine>(), fetchLyrics, ownSession?.artist, ownSession?.title
    ) {
        value = emptyList()
        val s = ownSession
        if (fetchLyrics && s != null) value = com.blur.notch.notificationbar.data.media.OnlineLyrics.lyrics(s.artist, s.title, s.durationMs)
    }
    val lyricLine = tickerLyric ?: if (syncedLyrics.isEmpty()) null
        else com.blur.notch.notificationbar.data.media.LrcParser.lineAt(syncedLyrics, ownSession?.positionMs ?: 0L)
    val like = ownSession?.likeAction
    // A live stream has no length, and some players cannot seek or skip: those controls are dimmed, not dead.
    val canSeek = totalMs > 0L &&
        (ownSession == null || ownSession.supportedActions and android.media.session.PlaybackState.ACTION_SEEK_TO != 0L)
    val canPrevious = com.blur.notch.notificationbar.ui.components.canRenderIslandControl(
        com.blur.notch.notificationbar.ui.components.IslandControlAction.MusicPrevious)
    val canNext = com.blur.notch.notificationbar.ui.components.canRenderIslandControl(
        com.blur.notch.notificationbar.ui.components.IslandControlAction.MusicNext)
    // While the finger is on the bar the labels follow it; the player gets one seek, on release.
    var dragProgress by remember(canSeek) { mutableStateOf<Float?>(null) }
    val shownProgress = dragProgress ?: seekProgress
    // P1-10: music players with shuffle / repeat swap them in for the 15 s skips (podcasts keep the skips).
    val shuffleMode = ownSession?.shuffleMode
    val repeatMode = ownSession?.repeatMode
    Box(modifier = modifier.fillMaxWidth().pointerInput(Unit) {
        awaitEachGesture {
            downAt[0] = awaitFirstDown(
                requireUnconsumed = false, pass = androidx.compose.ui.input.pointer.PointerEventPass.Initial
            ).uptimeMillis
        }
    }.pointerInput(swipePx, isRtl, longPressMs) {
        // Motu parity: > 56 dp and 1.5x more horizontal than vertical; the scrubber consumes its own drags first.
        // Review fix 4: a hold before the move is the island's hold-to-slide volume gesture, so it never skips.
        var dx = 0f
        var dy = 0f
        var heldMs = -1L
        detectHorizontalDragGestures(
            onDragStart = { dx = 0f; dy = 0f; heldMs = -1L },
            onDragEnd = {
                when (MusicCardPolicy.swipe(dx, dy, swipePx, heldMs.coerceAtLeast(0L), longPressMs, isRtl)) {
                    1 -> latestNext()
                    -1 -> latestPrevious()
                }
            }
        ) { change, amount ->
            if (heldMs < 0L) heldMs = change.uptimeMillis - downAt[0]
            dx += amount
            dy += change.position.y - change.previousPosition.y
            change.consume()
        }
    }) {
        if (!artUri.isNullOrBlank()) {
            UriArtwork(
                uri = artUri,
                fallbackRes = R.drawable.music_default_art,
                contentDescription = null,
                // Modifier.blur is a no-op below API 31: dim the sharp art under a dark scrim instead.
                // R-19: the scrim alpha is computed (MusicCardPolicy.scrimAlpha) so the 60 % white artist line keeps >= 4.5:1 on a white cover.
                modifier = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
                    Modifier.matchParentSize().blur(24.dp).alpha(0.35f).drawWithContent {
                        drawContent(); drawRect(scrim.copy(alpha = blurredScrimAlpha))
                    }
                else Modifier.matchParentSize().drawWithContent {
                    drawContent(); drawRect(scrim.copy(alpha = flatScrimAlpha))
                },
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
                    // The current lyric replaces the artist line while the player publishes one (Flyme ticker).
                    if (lyricLine != null) IslandLine(lyricLine, T.subtitle.copy(color = Color.White))
                    else if (artist.isNotBlank()) IslandLine(artist, T.subtitle)
                }
                if (like != null) {
                    Spacer(Modifier.width(L.rowGap))
                    IslandRoundControl(
                        PillGlyph.Heart,
                        { com.blur.notch.notificationbar.service.MediaPlaybackRegistry.sendCustomAction(like.action) },
                        if (like.liked) stringResource(R.string.w4i_i_remove_like) else stringResource(R.string.w4i_i_like),
                        size = L.closeVisual, glyphSize = L.closeVisual * 0.5f,
                        tint = if (like.liked) com.blur.notch.notificationbar.ui.island.kit.IslandAccent.red else Color.White
                    )
                }
                if (onOpenApp != null) {
                    Spacer(Modifier.width(L.rowGap))
                    IslandRoundControl(PillGlyph.Expand, onOpenApp, stringResource(R.string.w4i_i_open_app), size = L.closeVisual, glyphSize = L.closeVisual * 0.5f)
                }
            }
            Spacer(Modifier.height(L.blockGap))
            Row(Modifier.fillMaxWidth().padding(end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                // R-18: min widths, not fixed, so "-12:34" and "1:02:33" never ellipsize; tabular digits keep the bar still.
                IslandLine(formatDuration(if (totalMs > 0) (shownProgress * totalMs).toLong() else track?.positionMs ?: 0L), T.caption.copy(fontFeatureSettings = "tnum"), Modifier.widthIn(min = 36.dp))
                MusicScrubber(
                    progress = shownProgress,
                    enabled = canSeek,
                    onDrag = { dragProgress = it },
                    onProgressChange = { seekProgress = it; onSeek(it) },
                    modifier = Modifier.weight(1f).height(20.dp).padding(horizontal = 6.dp)
                )
                IslandLine(if (totalMs > 0) "-" + formatDuration(((1f - shownProgress) * totalMs).toLong()) else "--:--",
                    T.caption.copy(textAlign = TextAlign.End, fontFeatureSettings = "tnum"), Modifier.widthIn(min = 40.dp))
            }
            Spacer(Modifier.height(L.rowGap))
            Row(
                Modifier.fillMaxWidth().height(L.touchTarget).padding(end = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (shuffleMode != null) {
                    val on = shuffleMode != MusicCardPolicy.MODE_NONE
                    TransportCell(weight = 0.2f, label = if (on) stringResource(R.string.w4i_i_shuffle_on) else stringResource(R.string.w4i_i_shuffle_off),
                        onClick = com.blur.notch.notificationbar.service.MediaPlaybackRegistry::toggleShuffle
                    ) { ModeGlyph(PillGlyph.Shuffle, on) }
                } else TransportCell(weight = 0.2f, enabled = canSeek, label = stringResource(R.string.w4i_i_back_15), onClick = {
                    val next = (seekProgress - SKIP_MS / totalMs.coerceAtLeast(1L)).coerceAtLeast(0f)
                    seekProgress = next
                    onSeek(next)
                }) { TransportGlyph(PillGlyph.SkipBack15) }
                TransportCell(weight = 0.2f, enabled = canPrevious, label = stringResource(R.string.w4i_i_previous), onClick = onPrevious) { TransportGlyph(PillGlyph.Backward) }
                TransportCell(weight = 0.2f, label = if (isPlaying) stringResource(R.string.live_pause) else stringResource(R.string.w4i_i_play), onClick = onPlayPause) {
                    TransportGlyph(if (isPlaying) PillGlyph.Pause else PillGlyph.Play)
                }
                TransportCell(weight = 0.2f, enabled = canNext, label = stringResource(R.string.w4i_i_next), onClick = onNext) { TransportGlyph(PillGlyph.Forward) }
                if (repeatMode != null) {
                    val label = when (repeatMode) {
                        MusicCardPolicy.MODE_NONE -> stringResource(R.string.w4i_i_repeat_off)
                        MusicCardPolicy.REPEAT_ONE -> stringResource(R.string.w4i_i_repeat_one)
                        else -> stringResource(R.string.w4i_i_repeat_all)
                    }
                    TransportCell(weight = 0.2f, label = label,
                        onClick = com.blur.notch.notificationbar.service.MediaPlaybackRegistry::cycleRepeat
                    ) {
                        ModeGlyph(if (repeatMode == MusicCardPolicy.REPEAT_ONE) PillGlyph.RepeatOne else PillGlyph.Repeat,
                            repeatMode != MusicCardPolicy.MODE_NONE)
                    }
                } else TransportCell(weight = 0.2f, enabled = canSeek, label = stringResource(R.string.w4i_i_forward_15), onClick = {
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

/** Shuffle / repeat: full white when on, 40 % when off (state also in the cell's label). */
@Composable
private fun ModeGlyph(glyph: PillGlyph, on: Boolean) =
    PillIcon(glyph, tint = Color.White, size = 22.dp, alpha = if (on) 1f else 0.4f)

@Composable
private fun androidx.compose.foundation.layout.RowScope.TransportCell(
    weight: Float,
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
    content: @Composable () -> Unit
) {
    Box(
        modifier = Modifier
            .weight(weight)
            .fillMaxHeight()
            .alpha(if (enabled) 1f else 0.3f)
            .clickable(enabled = enabled, role = androidx.compose.ui.semantics.Role.Button, onClickLabel = label) { onClick() }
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
    enabled: Boolean,
    onDrag: (Float?) -> Unit,
    onProgressChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    var widthPx by remember { mutableFloatStateOf(0f) }
    // The bar follows the finger; playback ticks move it again once the drag ends.
    var dragged by remember(enabled) { mutableStateOf<Float?>(null) }
    val latestProgress by androidx.compose.runtime.rememberUpdatedState(dragged ?: progress)
    val seek by androidx.compose.runtime.rememberUpdatedState(onProgressChange)
    val drag by androidx.compose.runtime.rememberUpdatedState(onDrag)
    val label = stringResource(R.string.live_playback)
    Box(
        modifier = modifier
            .semantics {
                contentDescription = label
                progressBarRangeInfo = androidx.compose.ui.semantics.ProgressBarRangeInfo(progress.coerceIn(0f, 1f), 0f..1f)
                if (enabled) setProgress { target -> seek(target.coerceIn(0f, 1f)); true }
            }
            .onSizeChanged { widthPx = it.width.toFloat() }
            .pointerInput(enabled) {
                if (enabled) detectTapGestures { offset ->
                    if (widthPx > 0f) seek((offset.x / widthPx).coerceIn(0f, 1f))
                }
            }
            .pointerInput(enabled) {
                if (enabled) detectHorizontalDragGestures(
                    onDragEnd = { dragged?.let { seek(it) }; dragged = null; drag(null) },
                    onDragCancel = { dragged = null; drag(null) }
                ) { change, _ ->
                    if (widthPx > 0f) (change.position.x / widthPx).coerceIn(0f, 1f).let { dragged = it; drag(it) }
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
    val hours = totalSeconds / 3600
    val minutes = totalSeconds / 60 % 60
    val seconds = totalSeconds % 60
    return if (hours > 0) "%d:%02d:%02d".format(hours, minutes, seconds) else "%d:%02d".format(minutes, seconds)
}

/** 8x8 sample of the cover; hardware bitmaps are copied first because software scaling cannot read them. */
private fun coverAccent(image: androidx.compose.ui.graphics.ImageBitmap): Int? = runCatching {
    val source = image.asAndroidBitmap().let {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && it.config == android.graphics.Bitmap.Config.HARDWARE)
            it.copy(android.graphics.Bitmap.Config.ARGB_8888, false) else it
    }
    val small = android.graphics.Bitmap.createScaledBitmap(source, 8, 8, true)
    IntArray(64).also { small.getPixels(it, 0, 8, 0, 0, 8, 8) }
}.getOrNull()?.let(MusicCardPolicy::pickAccent)
