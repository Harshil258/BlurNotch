package com.blur.notch.notificationbar.ui.island.compact

import com.blur.notch.notificationbar.R
import com.blur.notch.notificationbar.ui.components.UriArtwork
import com.blur.notch.notificationbar.ui.island.model.CompactMusicModel
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion

/**
 * layout_floating_small_real.xml relSmallMusicLayout (dynamicFunction 8):
 * album art CardView match_parent (5sdp corner, transparent tint) with
 * CENTER_CROP art, plus og_main_02_music_wave Lottie 25x20sdp, padding 1sdp,
 * marginStart 3sdp / marginEnd 5sdp, alignParentEnd, lightblue #36c8f5 filter.
 */
@Composable
fun CompactMusicPill(
    model: CompactMusicModel,
    modifier: Modifier = Modifier
) {
    val composition by rememberLottieComposition(LottieCompositionSpec.RawRes(R.raw.notch_music_wave))
    val visible = LocalLifecycleOwner.current.lifecycle.currentStateAsState().value.isAtLeast(Lifecycle.State.STARTED)
    val animate = model.isPlaying && visible && !LocalReducedMotion.current
    Box(modifier = modifier.fillMaxWidth().fillMaxHeight()) {
        UriArtwork(
            uri = model.albumArtUri,
            fallbackRes = R.drawable.music_default_art,
            contentDescription = null,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(5.dp)),
            contentScale = ContentScale.Crop
        )
        LottieAnimation(
            composition = composition,
            iterations = LottieConstants.IterateForever,
            isPlaying = animate,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(start = 3.dp, end = 5.dp)
                .width(25.dp)
                .height(20.dp)
                .padding(1.dp)
                .graphicsLayer { colorFilter = ColorFilter.tint(Color(0xFF36C8F5)) }
        )
    }
}