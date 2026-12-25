package com.blur.notch.notificationbar.data.notification

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.Icon
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.collection.LruCache
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

/**
 * Extracts, downscales and caches notification artwork off the main looper: memory LRU + bounded disk cache,
 * stale results dropped by generation, pictures of blocked (SECRET / OTP / financial) sources never written.
 */
class NotificationArtworkRepository(
    private val context: Context,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
    private val mainDispatcher: CoroutineDispatcher = try {
        val dispatcher = Dispatchers.Main
        dispatcher.isDispatchNeeded(kotlin.coroutines.EmptyCoroutineContext)
        dispatcher
    } catch (_: Throwable) {
        Dispatchers.Default
    }
) {
    companion object {
        const val MAX_IMAGE_DIMENSION = 512
        const val CACHE_DIR_NAME = "notification_artwork"
        const val MAX_DISK_FILES = 40
        const val PRUNE_INTERVAL_MILLIS = 5 * 60 * 1000L
        private const val AVATAR = "avatar"
        private const val PICTURE = "picture"
        private const val TRACKER = "tracker"
        private const val EXTRA_PROGRESS_TRACKER_ICON = "android.progressTrackerIcon"
    }

    private val repositoryJob = SupervisorJob()
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private val repositoryScope = CoroutineScope(ioDispatcher.limitedParallelism(2) + repositoryJob)

    // "<sourceHash>_<postTime>_<slot>" -> file path; postTime in the key so a repost with a new sender/picture refreshes.
    private val memoryCache = LruCache<String, String>(64)

    private val activeGenerations = ConcurrentHashMap<String, Long>()
    private val generationSequence = AtomicLong(0L)
    private val activeJobs = ConcurrentHashMap<String, Job>()

    @Volatile
    private var lastPruneTimestamp = 0L

    // Falls back to the previous post's avatar so an update does not flash an empty avatar until the async decode lands.
    fun getCachedAvatarPath(notificationId: String, postTime: Long): String? = cachedOrPrevious(notificationId, postTime, AVATAR)

    /** Android 16 ProgressStyle tracker icon; decoded with the rest of the artwork, read on the next post. */
    fun getCachedTrackerPath(notificationId: String, postTime: Long): String? = cachedOrPrevious(notificationId, postTime, TRACKER)

    private fun cachedOrPrevious(notificationId: String, postTime: Long, slot: String): String? =
        memoryCache.get(entryName(notificationId, postTime, slot)) ?: run {
            val prefix = sourceHash(notificationId) + "_"
            memoryCache.snapshot().entries.firstOrNull { it.key.startsWith(prefix) && it.key.endsWith("_$slot") }?.value
        }

    /** A repost that still carries a picture keeps the previous one until the new decode lands, so the card does not shrink and grow back. */
    fun getCachedPicturePath(notificationId: String, postTime: Long, extras: Bundle, blockPicture: Boolean): String? =
        if (blockPicture || !carriesPicture(extras)) null else cachedOrPrevious(notificationId, postTime, PICTURE)

    private fun carriesPicture(extras: Bundle): Boolean = runCatching {
        extras.containsKey(android.app.Notification.EXTRA_PICTURE) || extras.containsKey("android.pictureIcon") ||
            lastMessage(extras)?.let(::messageImageUri) != null
    }.getOrDefault(false)

    /** Invokes [onArtworkReady] on Main only while this generation is still current for [notificationId]. */
    fun processArtworkAsync(
        notificationId: String,
        postTime: Long,
        extras: Bundle,
        blockPicture: Boolean,
        onArtworkReady: (avatarPath: String?, picturePath: String?) -> Unit
    ) {
        val generation = generationSequence.incrementAndGet()
        activeGenerations[notificationId] = generation
        activeJobs.remove(notificationId)?.cancel()

        val job = repositoryScope.launch {
            val (avatarPath, picturePath) = processArtworkInternal(notificationId, postTime, extras, blockPicture)
            if (activeGenerations[notificationId] != generation) return@launch
            if (avatarPath != null || picturePath != null) {
                withContext(mainDispatcher) {
                    if (activeGenerations[notificationId] == generation) onArtworkReady(avatarPath, picturePath)
                }
            }
        }
        activeJobs[notificationId] = job
    }

    fun cancel(notificationId: String) {
        activeGenerations.remove(notificationId)
        activeJobs.remove(notificationId)?.cancel()
    }

    fun removeCachedArtwork(notificationId: String) {
        cancel(notificationId)
        val prefix = sourceHash(notificationId) + "_"
        memoryCache.snapshot().keys.filter { it.startsWith(prefix) }.forEach { memoryCache.remove(it) }
        repositoryScope.launch { deleteFiles(prefix, keep = emptySet()) }
    }

    private suspend fun processArtworkInternal(
        notificationId: String,
        postTime: Long,
        extras: Bundle,
        blockPicture: Boolean
    ): Pair<String?, String?> = withContext(ioDispatcher) {
        // A repost without its own avatar keeps the previous one (the posted item may already reference it).
        val avatarPath = cachedOrSave(entryName(notificationId, postTime, AVATAR)) { extractAvatarBitmap(extras) }
            ?: getCachedAvatarPath(notificationId, postTime)
        val picturePath = if (blockPicture) null else cachedOrSave(entryName(notificationId, postTime, PICTURE)) {
            extractPictureBitmap(extras)
        }
        val trackerPath = if (!extras.containsKey(EXTRA_PROGRESS_TRACKER_ICON)) null else
            cachedOrSave(entryName(notificationId, postTime, TRACKER), png = true) { readIconExtra(extras, EXTRA_PROGRESS_TRACKER_ICON) }
                ?: getCachedTrackerPath(notificationId, postTime)
        // Older reposts of this source are superseded; keep only the current set.
        val prefix = sourceHash(notificationId) + "_"
        val current = setOfNotNull(avatarPath, picturePath, trackerPath).mapTo(mutableSetOf()) { File(it).name }
        memoryCache.snapshot().filter { (key, path) -> key.startsWith(prefix) && File(path).name !in current }
            .keys.forEach { memoryCache.remove(it) }
        deleteFiles(prefix, keep = current)
        maybePruneDiskCache()
        Pair(avatarPath, picturePath)
    }

    private inline fun cachedOrSave(entry: String, png: Boolean = false, extract: () -> Bitmap?): String? {
        memoryCache.get(entry)?.let { return it }
        val bitmap = runCatching { extract() }.getOrNull() ?: return null
        return saveBitmapBounded(bitmap, if (png) "$entry.png" else "$entry.jpg")?.also { memoryCache.put(entry, it) }
    }

    private fun extractAvatarBitmap(extras: Bundle): Bitmap? =
        readIconExtra(extras, android.app.Notification.EXTRA_LARGE_ICON)
            ?: readBitmapExtra(extras, android.app.Notification.EXTRA_LARGE_ICON)
            ?: readIconExtra(extras, android.app.Notification.EXTRA_LARGE_ICON_BIG)
            ?: readBitmapExtra(extras, android.app.Notification.EXTRA_LARGE_ICON_BIG)
            ?: extractMessagingSenderIcon(extras)

    private fun extractPictureBitmap(extras: Bundle): Bitmap? =
        readBitmapExtra(extras, android.app.Notification.EXTRA_PICTURE)
            ?: (if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                readIconExtra(extras, android.app.Notification.EXTRA_PICTURE_ICON)
            } else null)
            ?: lastMessage(extras)?.let(::messageImageUri)?.let(::decodeUri)

    // EXTRA_MESSAGING_PERSON is the device user; the avatar belongs to the last message's sender.
    private fun extractMessagingSenderIcon(extras: Bundle): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return null
        @Suppress("DEPRECATION")
        val person = lastMessage(extras)?.getParcelable<android.app.Person>("sender_person")
        return person?.icon?.let(::iconBitmap)
    }

    private fun lastMessage(extras: Bundle): Bundle? = runCatching {
        @Suppress("DEPRECATION")
        extras.getParcelableArray(android.app.Notification.EXTRA_MESSAGES)?.filterIsInstance<Bundle>()?.lastOrNull()
    }.getOrNull()

    @Suppress("DEPRECATION")
    private fun readBitmapExtra(extras: Bundle, key: String): Bitmap? =
        (runCatching { extras.get(key) }.getOrNull() as? Bitmap)?.scaleDownIfNeeded()

    @Suppress("DEPRECATION")
    private fun readIconExtra(extras: Bundle, key: String): Bitmap? =
        (runCatching { extras.get(key) }.getOrNull() as? Icon)?.let(::iconBitmap)

    private fun iconBitmap(icon: Icon): Bitmap? = runCatching {
        val uri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P &&
            (icon.type == Icon.TYPE_URI || icon.type == Icon.TYPE_URI_ADAPTIVE_BITMAP)
        ) icon.uri else null
        if (uri != null) decodeUri(uri) else icon.loadDrawable(context)?.toBoundedBitmap()
    }.getOrNull()

    /** Decodes straight to <= MAX_IMAGE_DIMENSION instead of loading the full-size image. */
    private fun decodeUri(uri: Uri): Bitmap? = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
                val maxDim = maxOf(info.size.width, info.size.height)
                if (maxDim > MAX_IMAGE_DIMENSION) {
                    val ratio = MAX_IMAGE_DIMENSION.toFloat() / maxDim
                    decoder.setTargetSize(
                        (info.size.width * ratio).toInt().coerceAtLeast(1),
                        (info.size.height * ratio).toInt().coerceAtLeast(1)
                    )
                }
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_IMAGE_DIMENSION) sample *= 2
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
                ?.scaleDownIfNeeded()
        }
    }.getOrNull()

    private fun Drawable.toBoundedBitmap(): Bitmap {
        if (this is BitmapDrawable && this.bitmap != null) return this.bitmap.scaleDownIfNeeded()
        val w = intrinsicWidth.coerceIn(1, MAX_IMAGE_DIMENSION)
        val h = intrinsicHeight.coerceIn(1, MAX_IMAGE_DIMENSION)
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        setBounds(0, 0, canvas.width, canvas.height)
        draw(canvas)
        return bitmap
    }

    private fun Bitmap.scaleDownIfNeeded(): Bitmap {
        val maxDim = maxOf(width, height)
        if (maxDim <= MAX_IMAGE_DIMENSION) return this
        val ratio = MAX_IMAGE_DIMENSION.toFloat() / maxDim
        return Bitmap.createScaledBitmap(
            this,
            (width * ratio).toInt().coerceAtLeast(1),
            (height * ratio).toInt().coerceAtLeast(1),
            true
        )
    }

    private fun saveBitmapBounded(bitmap: Bitmap, filename: String): String? {
        val dir = File(context.cacheDir, CACHE_DIR_NAME).apply { mkdirs() }
        val file = File(dir, filename)
        return runCatching {
            val format = if (filename.endsWith(".png")) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
            FileOutputStream(file).use { out -> bitmap.scaleDownIfNeeded().compress(format, 85, out) }
            file.absolutePath
        }.getOrNull()
    }

    private fun deleteFiles(prefix: String, keep: Set<String>) {
        runCatching {
            File(context.cacheDir, CACHE_DIR_NAME).listFiles()
                ?.filter { it.name.startsWith(prefix) && it.name !in keep }
                ?.forEach { it.delete() }
        }
    }

    private fun maybePruneDiskCache() {
        val now = System.currentTimeMillis()
        if (now - lastPruneTimestamp < PRUNE_INTERVAL_MILLIS) return
        lastPruneTimestamp = now
        runCatching {
            val files = File(context.cacheDir, CACHE_DIR_NAME).listFiles() ?: return@runCatching
            if (files.size <= MAX_DISK_FILES) return@runCatching
            val live = memoryCache.snapshot().values.mapTo(mutableSetOf()) { File(it).name }
            files.filter { it.name !in live }
                .sortedByDescending { it.lastModified() }
                .drop((MAX_DISK_FILES - live.size).coerceAtLeast(0))
                .forEach { it.delete() }
        }
    }

    private fun entryName(notificationId: String, postTime: Long, slot: String) = "${sourceHash(notificationId)}_${postTime}_$slot"

    private fun sourceHash(notificationId: String): String =
        MessageDigest.getInstance("SHA-1").digest(notificationId.toByteArray()).joinToString("") { "%02x".format(it) }
}

// MessagingStyle image message: bundle "uri" with an image MIME "type".
internal fun messageImageUri(message: Bundle): Uri? {
    val type = message.getString("type").orEmpty()
    if (!type.startsWith("image/")) return null
    @Suppress("DEPRECATION")
    return message.getParcelable("uri") as? Uri
}
