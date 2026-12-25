package com.blur.notch.notificationbar.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.collection.LruCache
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import com.blur.notch.notificationbar.ui.island.tokens.IslandLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.blur.notch.notificationbar.ui.motion.AppMotion
import com.blur.notch.notificationbar.ui.motion.LocalReducedMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.InputStream

/** The one island image loader: IO decode bounded to 512 px, one byte-sized LRU for artwork and app icons. */
internal object IslandBitmapLoader {
    private const val MaxPx = 512
    private const val MaxIconPx = 192
    private val uriSchemes = setOf("content", "android.resource", "file")
    private val cache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.allocationByteCount
    }

    fun cached(key: String?): Bitmap? = key?.let { cache.get(it) }

    /** A cover the player handed over as a bitmap: there is no file to decode, so the cache is its source. */
    fun keep(key: String, bitmap: Bitmap) { if (cache.get(key) == null) cache.put(key, bitmap) }

    suspend fun load(key: String, decode: () -> Bitmap?): Bitmap? = cache.get(key)
        ?: withContext(Dispatchers.IO) { runCatching { decode() }.getOrNull() }?.also { cache.put(key, it) }

    fun decodeSource(context: Context, source: String): Bitmap? {
        val uri = Uri.parse(source)
        val isUri = uri.scheme in uriSchemes
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val src = if (isUri) ImageDecoder.createSource(context.contentResolver, uri) else ImageDecoder.createSource(File(source))
            return ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val scale = scaleFor(info.size.width, info.size.height, MaxPx)
                if (scale < 1f) decoder.setTargetSize(
                    (info.size.width * scale).toInt().coerceAtLeast(1),
                    (info.size.height * scale).toInt().coerceAtLeast(1)
                )
            }
        }
        val open: () -> InputStream? = { if (isUri) context.contentResolver.openInputStream(uri) else File(source).inputStream() }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open()?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MaxPx) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        return open()?.use { BitmapFactory.decodeStream(it, null, options) }?.scaleDownIfNeeded(MaxPx)
    }

    fun decodePackageIcon(context: Context, packageName: String): Bitmap {
        val drawable = context.packageManager.getApplicationIcon(packageName)
        val w = drawable.intrinsicWidth.coerceAtLeast(1)
        val h = drawable.intrinsicHeight.coerceAtLeast(1)
        val scale = scaleFor(w, h, MaxIconPx)
        return Bitmap.createBitmap((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
            .also { bitmap ->
                val canvas = Canvas(bitmap)
                drawable.setBounds(0, 0, canvas.width, canvas.height)
                drawable.draw(canvas)
            }
    }

    private fun scaleFor(w: Int, h: Int, max: Int): Float = maxOf(w, h).let { if (it <= max) 1f else max.toFloat() / it }

    private fun Bitmap.scaleDownIfNeeded(max: Int): Bitmap {
        val scale = scaleFor(width, height, max)
        if (scale >= 1f) return this
        return Bitmap.createScaledBitmap(this, (width * scale).toInt().coerceAtLeast(1), (height * scale).toInt().coerceAtLeast(1), true)
    }
}

@Stable
internal sealed interface IslandImageState {
    data object Loading : IslandImageState
    data object Failed : IslandImageState
    class Ready(val key: String, val bitmap: ImageBitmap) : IslandImageState
}

/** Keeps the previous image visible while a new key loads, so track/sender changes never flash empty. */
@Composable
internal fun rememberIslandImage(key: String?, decode: (Context) -> Bitmap?): IslandImageState {
    val context = LocalContext.current.applicationContext
    val latestDecode = rememberUpdatedState(decode)
    val state = remember { mutableStateOf(initialImageState(key)) }
    LaunchedEffect(key) {
        val current = state.value
        if (current is IslandImageState.Ready && current.key == key) return@LaunchedEffect
        if (key.isNullOrBlank()) {
            state.value = IslandImageState.Failed
            return@LaunchedEffect
        }
        if (current !is IslandImageState.Ready) state.value = IslandImageState.Loading
        state.value = IslandBitmapLoader.load(key) { latestDecode.value(context) }
            ?.let { IslandImageState.Ready(key, it.asImageBitmap()) } ?: IslandImageState.Failed
    }
    return state.value
}

private fun initialImageState(key: String?): IslandImageState = when {
    key.isNullOrBlank() -> IslandImageState.Failed
    else -> IslandBitmapLoader.cached(key)?.let { IslandImageState.Ready(key, it.asImageBitmap()) } ?: IslandImageState.Loading
}

/** Image from a notification path or a content/file/resource URI. */
@Composable
internal fun rememberSourceImage(source: String?): IslandImageState =
    rememberIslandImage(source) { context -> source?.let { IslandBitmapLoader.decodeSource(context, it) } }

/** Fixed-size slot: blank while loading, crossfade in (none under reduced motion), [fallback] only on failure. */
@Composable
internal fun IslandImage(
    state: IslandImageState,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    readyModifier: Modifier = Modifier,
    fallback: @Composable () -> Unit = {},
) {
    val spec: FiniteAnimationSpec<Float> = if (LocalReducedMotion.current) snap() else tween(AppMotion.DurationFast)
    Crossfade(state, modifier, animationSpec = spec, label = "island_image") { s ->
        when (s) {
            is IslandImageState.Ready -> Image(s.bitmap, contentDescription, Modifier.fillMaxSize().then(readyModifier), contentScale = contentScale)
            IslandImageState.Failed -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { fallback() }
            // R-37: loading shows the raised surface and the fallback (app icon), never a blank hole.
            IslandImageState.Loading -> Box(Modifier.fillMaxSize().background(IslandLayout.surfaceRaised), contentAlignment = Alignment.Center) { fallback() }
        }
    }
}

@Composable
fun NotificationArtwork(
    imagePath: String?,
    packageName: String?,
    modifier: Modifier = Modifier,
    contentDescription: String = "Notification artwork"
) {
    IslandImage(
        state = rememberSourceImage(imagePath),
        contentDescription = contentDescription,
        modifier = modifier,
        readyModifier = Modifier.testTag("notification_artwork_loaded"),
        fallback = { PackageIcon(packageName, Modifier.fillMaxSize(), contentDescription) }
    )
}
