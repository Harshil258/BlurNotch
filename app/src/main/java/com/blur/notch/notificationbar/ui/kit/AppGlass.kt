@file:OptIn(ExperimentalHazeApi::class)

package com.blur.notch.notificationbar.ui.kit

import android.app.ActivityManager
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion
import com.blur.notch.notificationbar.ui.theme.AppTheme
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource

/** Set by [AppScreen] around its scroll content; glass bars are siblings of that source, never inside it. */
val LocalAppHazeState = compositionLocalOf<HazeState?> { null }

private object AppGlassPolicy {
    @Volatile
    private var live: Boolean? = null

    fun liveBlur(context: android.content.Context): Boolean = live ?: run {
        val am = context.getSystemService(ActivityManager::class.java)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && am?.isLowRamDevice != true
    }.also { live = it }
}

fun Modifier.appGlassSource(state: HazeState?): Modifier = if (state == null) this else hazeSource(state)

/**
 * Glass material for surfaces that float over scrolling content (dock, scrolled top bar,
 * sticky CTA bar). Falls back to an opaque raised surface without live blur.
 */
@Composable
fun Modifier.appGlass(shape: Shape = RectangleShape, state: HazeState? = LocalAppHazeState.current): Modifier {
    val colors = AppTheme.colors
    val context = LocalContext.current
    val reduced = LocalReducedMotion.current
    val live = remember { AppGlassPolicy.liveBlur(context) } && !reduced && !LocalView.current.isInEditMode
    if (state == null || !live) return clip(shape).background(colors.surfaceElevated.copy(alpha = 0.96f), shape)
    return clip(shape).hazeEffect(
        state = state,
        style = HazeStyle(
            backgroundColor = colors.background,
            blurRadius = AppTheme.size.glassBlur,
            tint = HazeTint(colors.glassTint),
            noiseFactor = 0.04f,
            fallbackTint = HazeTint(colors.surfaceElevated.copy(alpha = 0.96f))
        )
    ) {
        inputScale = HazeInputScale.None
    }
}

/** Hairline that tops or bottoms a glass bar. */
@Composable
fun AppGlassEdge(modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .height(AppTheme.stroke.hairline)
            .background(AppTheme.colors.glassEdge)
    )
}
