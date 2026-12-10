package com.blur.notch.notificationbar.ui.platform

import android.content.Context
import android.graphics.Point
import android.os.Build
import android.view.View
import android.view.WindowInsets
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import com.blur.notch.notificationbar.data.model.IslandCutout
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences

/** The whole display as the overlay sees it (maximum window metrics), so app and island agree on the camera. */
data class DisplayGeometry(
    val widthPx: Int,
    val heightPx: Int,
    val density: Float,
    val cutouts: List<IslandCutout>,
    val statusBarBottomPx: Int,
) {
    val key: String get() = AuroraPreferences.displayKey(widthPx, heightPx)
    val widthDp: Float get() = widthPx / density
}

@Composable
fun rememberDisplayGeometry(): DisplayGeometry {
    val context = LocalContext.current
    val view = LocalView.current
    val configuration = LocalConfiguration.current
    return remember(configuration, view) { readDisplayGeometry(context, view) }
}

private fun readDisplayGeometry(context: Context, view: View): DisplayGeometry {
    val density = context.resources.displayMetrics.density
    val wm = context.getSystemService(WindowManager::class.java)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        val metrics = wm.maximumWindowMetrics
        val insets = metrics.windowInsets
        return DisplayGeometry(
            metrics.bounds.width(), metrics.bounds.height(), density,
            insets.displayCutout?.boundingRects.orEmpty().map { IslandCutout(it.left, it.top, it.right, it.bottom) },
            insets.getInsetsIgnoringVisibility(WindowInsets.Type.statusBars()).top,
        )
    }
    val size = Point().also {
        @Suppress("DEPRECATION")
        wm.defaultDisplay.getRealSize(it)
    }
    val root = view.rootWindowInsets
    val cutouts = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        root?.displayCutout?.boundingRects.orEmpty().map { IslandCutout(it.left, it.top, it.right, it.bottom) }
    } else emptyList()
    @Suppress("DEPRECATION")
    return DisplayGeometry(size.x, size.y, density, cutouts, root?.stableInsetTop ?: 0)
}
