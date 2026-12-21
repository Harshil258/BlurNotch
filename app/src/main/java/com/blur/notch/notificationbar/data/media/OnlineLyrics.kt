package com.blur.notch.notificationbar.data.media

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** One timed lyric line: start in ms from the song start. */
data class LrcLine(val atMs: Long, val text: String)

/** D-141: LRC text ("[mm:ss.xx] words", several stamps per line allowed, tags like [ar:] ignored). Pure. */
object LrcParser {
    private val stamp = Regex("""\[(\d{1,3}):(\d{2})(?:[.:](\d{1,3}))?]""")

    fun parse(lrc: String?): List<LrcLine> {
        if (lrc.isNullOrBlank()) return emptyList()
        return lrc.lineSequence().flatMap { raw ->
            val stamps = stamp.findAll(raw).toList()
            val text = raw.replace(stamp, "").trim()
            stamps.map { m ->
                val (min, sec, frac) = m.destructured
                LrcLine(min.toLong() * 60_000 + sec.toLong() * 1_000 + (frac.padEnd(3, '0').take(3).toLongOrNull() ?: 0L), text)
            }
        }.sortedBy { it.atMs }.toList()
    }

    /** The line playing at [positionMs]; null before the first line or in an instrumental (blank) gap. */
    fun lineAt(lines: List<LrcLine>, positionMs: Long): String? =
        lines.lastOrNull { it.atMs <= positionMs }?.text?.takeIf { it.isNotBlank() }
}

/**
 * D-141 (P2-3): opt-in synced lyrics from lrclib.net (Pro, `online_lyrics` default OFF). Sends only the song title,
 * artist and length; called on track change from the expanded music card, never on the main thread. Results (incl.
 * "no lyrics") are cached per track for the process; network errors are not cached so the next track change retries.
 */
object OnlineLyrics {
    private const val MAX_CACHED = 40
    private val json = Json { ignoreUnknownKeys = true }
    private val cache = object : LinkedHashMap<String, List<LrcLine>>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<LrcLine>>?) = size > MAX_CACHED
    }

    fun url(artist: String, title: String, durationMs: Long): String {
        fun enc(s: String) = URLEncoder.encode(s.trim(), "UTF-8")
        val duration = if (durationMs > 0) "&duration=${durationMs / 1000}" else ""
        return "https://lrclib.net/api/get?artist_name=${enc(artist)}&track_name=${enc(title)}$duration"
    }

    suspend fun lyrics(artist: String, title: String, durationMs: Long): List<LrcLine> {
        if (title.isBlank() || artist.isBlank()) return emptyList()
        val key = "${artist.trim().lowercase()}\u0000${title.trim().lowercase()}"
        synchronized(cache) { cache[key] }?.let { return it }
        val fetched = withContext(Dispatchers.IO) { runCatching { fetch(url(artist, title, durationMs)) }.getOrNull() }
            ?: return emptyList()
        return LrcParser.parse(fetched.ifEmpty { null }).also { synchronized(cache) { cache[key] = it } }
    }

    /** Synced LRC text; "" when lrclib has none (404 or plain lyrics only); throws on network failure. */
    private fun fetch(endpoint: String): String {
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 5_000
            readTimeout = 5_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "BlurNotch lyrics (https://lrclib.net)")
        }
        try {
            if (connection.responseCode == HttpURLConnection.HTTP_NOT_FOUND) return ""
            if (connection.responseCode !in 200..299) error("lrclib HTTP ${connection.responseCode}")
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            return json.parseToJsonElement(body).jsonObject["syncedLyrics"]?.jsonPrimitive?.contentOrNull.orEmpty()
        } finally {
            connection.disconnect()
        }
    }
}
