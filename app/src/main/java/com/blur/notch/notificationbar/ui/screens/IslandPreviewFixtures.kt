package com.blur.notch.notificationbar.ui.screens

import android.content.Context
import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.data.model.MusicTrack

/** One music sample for every in-app preview, so Island and Live draw the same production card. */
fun previewMusicTrack(context: Context, positionMs: Long = 50_000L): MusicTrack = MusicTrack(
    title = "Heat Waves",
    artist = "Glass Animals",
    durationMs = PREVIEW_MUSIC_DURATION_MS,
    positionMs = positionMs.coerceIn(0L, PREVIEW_MUSIC_DURATION_MS),
    albumArtUri = "android.resource://${context.packageName}/${R.drawable.music_album_art}"
)

const val PREVIEW_MUSIC_DURATION_MS = 241_000L

fun PlaygroundStateItem.previewDemoState(expanded: Boolean): com.blur.notch.notificationbar.ui.components.IslandDemoState =
    if (expanded && supportsExpand) expandedState else compactState
