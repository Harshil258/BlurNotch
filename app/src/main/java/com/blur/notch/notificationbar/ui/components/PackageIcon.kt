package com.blur.notch.notificationbar.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp

/** Isolated debug fixtures may supply original reference artwork; production defaults to PackageManager. */
val LocalIslandFixtureIcons = staticCompositionLocalOf<Map<String, Int>> { emptyMap() }

@Composable
fun PackageIcon(
    packageName: String?,
    modifier: Modifier = Modifier,
    contentDescription: String? = "App icon"
) {
    LocalIslandFixtureIcons.current[packageName]?.let { resource ->
        Image(painterResource(resource), contentDescription = contentDescription,
            modifier = modifier, contentScale = ContentScale.Crop)
        return
    }
    val state = rememberIslandImage(packageName?.let { "pkg:$it" }) { context ->
        packageName?.let { IslandBitmapLoader.decodePackageIcon(context, it) }
    }
    IslandImage(state, contentDescription, modifier) {
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.linearGradient(listOf(Color(0xFF667EEA), Color(0xFF764BA2)))
            ),
            contentAlignment = Alignment.Center
        ) {
            PillIcon(glyph = PillGlyph.Bell, tint = Color.White, size = 13.dp)
        }
    }
}
