package com.blur.notch.notificationbar.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource

@Composable
fun UriArtwork(
    uri: String?,
    @DrawableRes fallbackRes: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    IslandImage(rememberSourceImage(uri), contentDescription, modifier, contentScale) {
        Image(painterResource(fallbackRes), contentDescription, Modifier.fillMaxSize(), contentScale = contentScale)
    }
}
