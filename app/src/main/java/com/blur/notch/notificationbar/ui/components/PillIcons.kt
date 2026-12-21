package com.blur.notch.notificationbar.ui.components

import com.blur.notch.notificationbar.ui.icons.FigmaExactGlyphCatalog
import com.blur.notch.notificationbar.ui.icons.IslandIcon
import com.blur.notch.notificationbar.ui.icons.IslandVector
import com.blur.notch.notificationbar.ui.icons.IslandVectorCatalog
import com.blur.notch.notificationbar.ui.icons.drawIslandVector
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The app's semantic symbol set.
 *
 * Every glyph resolves to real vector geometry harvested from the system 17
 * Blur notch notification bar Figma exports (`design/reference/`), or — where the reference
 * sheets have no equivalent — to a symbol authored on the same 24pt grid with
 * matching optical weight. Source SVGs live in `design/icons/`; the Compose
 * path data is generated into [IslandVectorCatalog] by
 * `python3 tools/extract_icons.py`.
 */
enum class PillGlyph {
    // Blur notch notification bar / brand
    Notch,

    // Media
    Music,
    Play,
    Pause,
    Backward,
    Forward,
    SkipBack15,
    SkipForward15,
    Shuffle,
    Repeat,
    RepeatOne,
    AudioRoute,
    Speaker,
    Mute,
    Earbuds,
    Equalizer,
    Waveform,
    WaveformRecording,

    // Calls
    Phone,
    EndCall,
    Microphone,
    VideoCallVideo,
    SharedSession,
    SharedSessionScreen,
    Info,
    Chat,
    Close,

    // Status / live activities
    Bell,
    BellSlash,
    Battery,
    Charging,
    Timer,
    Stopwatch,
    Record,
    Stop,
    Lock,
    Unlock,
    Link,
    Moon,
    Car,
    FaceCheck,
    Satellite,
    NearbyShare,
    Shortcut,
    Undo,
    Check,
    Location,
    Archive,
    Trash,
    ThumbsUp,
    ThumbsDown,

    // System / navigation
    Airplane,
    ScreenMirroring,
    Laptop,
    PersonalHotspot,
    Cellular,
    TransitTrain,
    NavigationLeft,
    NavigationRight,
    NavigationStraight,
    Maps,
    ChevronLeft,
    ChevronRight,
    Controls,
    Settings,
    Power,
    Shield,
    Wifi,
    Bluetooth,
    Torch,
    Rotate,
    Expand,
    Reset,
    SunMin,
    SunMax,
    History,
    Star,
    Sparkles,
    Crown,
    Heart,
    Palette,
    Camera,
    Search,
    Globe,
}

/** Maps a semantic glyph onto its generated vector definition. */
val PillGlyph.vector: IslandVector
    get() = when (this) {
        PillGlyph.Notch -> IslandVectorCatalog.Notch

        PillGlyph.Music -> IslandVectorCatalog.MusicNote
        PillGlyph.Play -> FigmaExactGlyphCatalog.Play
        PillGlyph.Pause -> FigmaExactGlyphCatalog.Pause
        PillGlyph.Backward -> FigmaExactGlyphCatalog.Backward
        PillGlyph.Forward -> FigmaExactGlyphCatalog.Forward
        PillGlyph.SkipBack15 -> FigmaExactGlyphCatalog.SkipBack15
        PillGlyph.SkipForward15 -> FigmaExactGlyphCatalog.SkipForward15
        PillGlyph.AudioRoute -> FigmaExactGlyphCatalog.AudioRoute
        PillGlyph.Speaker -> FigmaExactGlyphCatalog.Speaker
        PillGlyph.Mute -> IslandVectorCatalog.SpeakerSlash
        PillGlyph.Earbuds -> FigmaExactGlyphCatalog.Earbuds
        PillGlyph.Equalizer -> IslandVectorCatalog.Equalizer
        PillGlyph.Waveform -> FigmaExactGlyphCatalog.Waveform
        PillGlyph.WaveformRecording -> IslandVectorCatalog.WaveformRecording

        PillGlyph.Phone -> FigmaExactGlyphCatalog.Phone
        PillGlyph.EndCall -> FigmaExactGlyphCatalog.EndCall
        PillGlyph.Microphone -> FigmaExactGlyphCatalog.Microphone
        PillGlyph.VideoCallVideo -> FigmaExactGlyphCatalog.VideoCallVideo
        PillGlyph.SharedSession -> FigmaExactGlyphCatalog.SharedSession
        PillGlyph.SharedSessionScreen -> FigmaExactGlyphCatalog.SharedSessionScreen
        PillGlyph.Info -> FigmaExactGlyphCatalog.Info
        PillGlyph.Chat -> FigmaExactGlyphCatalog.Chat
        PillGlyph.Close -> FigmaExactGlyphCatalog.Close

        PillGlyph.Bell -> FigmaExactGlyphCatalog.Bell
        PillGlyph.BellSlash -> FigmaExactGlyphCatalog.BellSlash
        PillGlyph.Battery -> IslandVectorCatalog.Battery
        PillGlyph.Charging -> IslandVectorCatalog.Bolt
        PillGlyph.Timer -> IslandVectorCatalog.Timer
        PillGlyph.Stopwatch -> StopwatchVector
        PillGlyph.Record -> IslandVectorCatalog.Record
        PillGlyph.Stop -> IslandVectorCatalog.StopCircle
        PillGlyph.Lock -> FigmaExactGlyphCatalog.Lock
        PillGlyph.Unlock -> FigmaExactGlyphCatalog.Unlock
        PillGlyph.Link -> IslandVectorCatalog.Link
        PillGlyph.Moon -> FigmaExactGlyphCatalog.Moon
        PillGlyph.Car -> FigmaExactGlyphCatalog.Car
        PillGlyph.FaceCheck -> FigmaExactGlyphCatalog.FaceCheck
        PillGlyph.Satellite -> IslandVectorCatalog.Satellite
        PillGlyph.NearbyShare -> IslandVectorCatalog.Airdrop
        PillGlyph.Shortcut -> IslandVectorCatalog.Shortcut
        PillGlyph.Undo -> FigmaExactGlyphCatalog.Undo
        PillGlyph.Check -> FigmaExactGlyphCatalog.Check
        PillGlyph.Location -> IslandVectorCatalog.Location
        PillGlyph.Archive -> ArchiveVector
        PillGlyph.Trash -> TrashVector
        PillGlyph.ThumbsUp -> ThumbsUpVector
        PillGlyph.ThumbsDown -> ThumbsDownVector

        PillGlyph.Airplane -> FigmaExactGlyphCatalog.Airplane
        PillGlyph.ScreenMirroring -> FigmaExactGlyphCatalog.ScreenMirroring
        PillGlyph.Laptop -> FigmaExactGlyphCatalog.Laptop
        PillGlyph.PersonalHotspot -> FigmaExactGlyphCatalog.PersonalHotspot
        PillGlyph.Cellular -> FigmaExactGlyphCatalog.Cellular
        PillGlyph.TransitTrain -> FigmaExactGlyphCatalog.TransitTrain
        PillGlyph.NavigationLeft -> FigmaExactGlyphCatalog.NavigationLeft
        PillGlyph.NavigationRight -> FigmaExactGlyphCatalog.NavigationRight
        PillGlyph.NavigationStraight -> FigmaExactGlyphCatalog.NavigationStraight
        PillGlyph.Maps -> IslandVectorCatalog.Maps
        PillGlyph.ChevronLeft -> IslandVectorCatalog.ChevronLeft
        PillGlyph.ChevronRight -> IslandVectorCatalog.ChevronRight
        PillGlyph.Controls -> IslandVectorCatalog.Controls
        PillGlyph.Settings -> IslandVectorCatalog.Settings
        PillGlyph.Power -> IslandVectorCatalog.Power
        PillGlyph.Shield -> IslandVectorCatalog.Shield
        PillGlyph.Wifi -> IslandVectorCatalog.Wifi
        PillGlyph.Bluetooth -> IslandVectorCatalog.Bluetooth
        PillGlyph.Torch -> IslandVectorCatalog.Torch
        PillGlyph.Rotate -> IslandVectorCatalog.Rotate
        PillGlyph.Expand -> IslandVectorCatalog.Expand
        PillGlyph.Reset -> IslandVectorCatalog.Reset
        PillGlyph.SunMin -> IslandVectorCatalog.SunMin
        PillGlyph.SunMax -> IslandVectorCatalog.SunMax
        PillGlyph.History -> IslandVectorCatalog.History
        PillGlyph.Star -> IslandVectorCatalog.Star
        PillGlyph.Sparkles -> IslandVectorCatalog.Sparkles
        PillGlyph.Crown -> IslandVectorCatalog.Crown
        PillGlyph.Heart -> IslandVectorCatalog.Heart
        PillGlyph.Shuffle -> IslandVectorCatalog.Shuffle
        PillGlyph.Repeat -> IslandVectorCatalog.Repeat
        PillGlyph.RepeatOne -> IslandVectorCatalog.RepeatOne
        PillGlyph.Palette -> IslandVectorCatalog.Palette
        PillGlyph.Camera -> IslandVectorCatalog.Camera
        PillGlyph.Search -> IslandVectorCatalog.Search
        PillGlyph.Globe -> IslandVectorCatalog.Globe
    }

/**
 * Draws an system-native symbol. Geometry is vector data from the Blur notch notification bar
 * reference set, so weight and proportion stay correct at every size.
 */
@Composable
fun PillIcon(
    glyph: PillGlyph,
    tint: Color = Color.White,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier,
    alpha: Float = 1f,
) {
    IslandIcon(
        vector = glyph.vector,
        modifier = modifier,
        tint = tint,
        size = size,
        alpha = alpha,
    )
}

/** Canvas-level variant for components that already own a [DrawScope]. */
fun DrawScope.drawPillGlyph(
    glyph: PillGlyph,
    tint: Color,
    side: Float = size.minDimension,
    alpha: Float = 1f,
) {
    drawIslandVector(vector = glyph.vector, tint = tint, side = side, alpha = alpha)
}

/** Native visible ink size from the original Figma SVG, without a second optical inset. */
internal fun PillGlyph.figmaInkSize(fallback: Dp = 22.dp): Dp = when (this) {
    PillGlyph.Speaker -> 30.0.dp
    PillGlyph.Microphone -> 24.0.dp
    PillGlyph.VideoCallVideo -> 27.0.dp
    PillGlyph.SharedSession -> 31.0.dp
    PillGlyph.EndCall -> 26.0.dp
    PillGlyph.Info -> 18.0.dp
    PillGlyph.Earbuds -> 32.0.dp
    PillGlyph.Forward -> 29.0.dp
    PillGlyph.Backward -> 29.0.dp
    PillGlyph.Play -> 28.0.dp
    PillGlyph.AudioRoute -> 21.0.dp
    PillGlyph.Pause -> 19.0.dp
    PillGlyph.Close -> 19.0.dp
    PillGlyph.BellSlash -> 25.0.dp
    PillGlyph.Undo -> 17.0.dp
    PillGlyph.SkipBack15 -> 27.0.dp
    PillGlyph.SkipForward15 -> 28.0.dp
    PillGlyph.Airplane -> 31.0.dp
    PillGlyph.Chat -> 16.0.dp
    PillGlyph.Bell -> 17.0.dp
    PillGlyph.Check -> 20.0.dp
    PillGlyph.Lock -> 18.0.dp
    PillGlyph.Unlock -> 18.0.dp
    PillGlyph.PersonalHotspot -> 23.0.dp
    PillGlyph.Moon -> 16.0.dp
    PillGlyph.Car -> 20.0.dp
    PillGlyph.ScreenMirroring -> 36.0.dp
    PillGlyph.Laptop -> 26.0.dp
    PillGlyph.Cellular -> 32.0.dp
    PillGlyph.TransitTrain -> 38.0.dp
    PillGlyph.Phone -> 22.0.dp
    PillGlyph.NavigationLeft -> 33.0.dp
    PillGlyph.NavigationRight -> 33.0.dp
    PillGlyph.NavigationStraight -> 34.0.dp
    PillGlyph.FaceCheck -> 20.0.dp
    PillGlyph.Waveform -> 23.0.dp
    PillGlyph.SharedSessionScreen -> 33.24300000000002.dp
    PillGlyph.SunMin -> 18.0.dp
    PillGlyph.SunMax -> 20.0.dp
    else -> fallback
}

// Authored on the 24pt grid: dial + crown + hand, same stroke weight as Timer.
private val StopwatchVector = IslandVector(
    name = "stopwatch",
    paths = listOf(
        com.blur.notch.notificationbar.ui.icons.IslandPath(d = "M5 13.5A7 7 0 1 0 19 13.5A7 7 0 1 0 5 13.5Z", stroked = true, strokeWidth = 1.8f),
        com.blur.notch.notificationbar.ui.icons.IslandPath(d = "M9.5 2.75L14.5 2.75M12 2.75L12 6.5M18 6.25L19.5 4.75", stroked = true, strokeWidth = 1.8f),
        com.blur.notch.notificationbar.ui.icons.IslandPath(d = "M12 13.5L12 9.5", stroked = true, strokeWidth = 2f),
    ),
)

private fun strokedVector(name: String, vararg d: String) = IslandVector(
    name = name,
    paths = d.map { com.blur.notch.notificationbar.ui.icons.IslandPath(d = it, stroked = true, strokeWidth = 1.8f) },
)

// Notification action glyphs, authored on the 24pt grid with the Stopwatch stroke weight.
private val ArchiveVector = strokedVector("archive",
    "M3.5 4.5H20.5V8.5H3.5Z",
    "M5 8.5V18.5A1.5 1.5 0 0 0 6.5 20H17.5A1.5 1.5 0 0 0 19 18.5V8.5",
    "M10 12.5H14")
private val TrashVector = strokedVector("trash",
    "M4 6.5H20",
    "M9.5 6.5V4.5A1 1 0 0 1 10.5 3.5H13.5A1 1 0 0 1 14.5 4.5V6.5",
    "M6 6.5L7 19A1.5 1.5 0 0 0 8.5 20.5H15.5A1.5 1.5 0 0 0 17 19L18 6.5",
    "M10 10.5V16.5M14 10.5V16.5")
private val ThumbsUpVector = strokedVector("thumbs_up",
    "M4.5 10.5H7.5V20H4.5Z",
    "M7.5 10.5L11 3.5A2 2 0 0 1 13.5 5.5L13 9.5H18.5A2 2 0 0 1 20.4 12L18.6 18.5A2 2 0 0 1 16.7 20H7.5")
private val ThumbsDownVector = strokedVector("thumbs_down",
    "M4.5 13.5H7.5V4H4.5Z",
    "M7.5 13.5L11 20.5A2 2 0 0 0 13.5 18.5L13 14.5H18.5A2 2 0 0 0 20.4 12L18.6 5.5A2 2 0 0 0 16.7 4H7.5")
