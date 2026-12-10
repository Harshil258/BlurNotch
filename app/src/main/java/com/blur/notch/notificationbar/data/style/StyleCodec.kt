package com.blur.notch.notificationbar.data.style

import android.util.Base64
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.util.UUID
import java.util.zip.Deflater
import java.util.zip.Inflater

object StyleCodec {
    const val PREFIX = "BNSTYLE1:"
    const val MAX_BYTES = 16 * 1024
    private const val MAX_NAME = 40
    private const val BASE64_FLAGS = Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING

    internal val json = Json {
        ignoreUnknownKeys = true
        coerceInputValues = true
        explicitNulls = false
        encodeDefaults = false
    }

    fun toJson(preset: StylePreset): String = json.encodeToString(StylePreset.serializer(), preset)

    fun encode(preset: StylePreset): String = PREFIX + Base64.encodeToString(deflate(toJson(preset).toByteArray()), BASE64_FLAGS)

    fun decode(text: String): Result<StylePreset> = runCatching {
        require(text.length <= MAX_BYTES * 2) { "Style text too large" }
        val trimmed = text.trim()
        val prefixAt = trimmed.indexOf(PREFIX)
        val raw = when {
            prefixAt >= 0 -> {
                val payload = trimmed.substring(prefixAt + PREFIX.length).takeWhile { !it.isWhitespace() }
                inflate(Base64.decode(payload, BASE64_FLAGS)).decodeToString()
            }
            trimmed.startsWith("{") -> trimmed
            else -> throw IllegalArgumentException("Not a Blur Notch style")
        }
        require(raw.encodeToByteArray().size <= MAX_BYTES) { "Style text too large" }
        sanitize(json.decodeFromString(StylePreset.serializer(), raw))
    }

    internal fun sanitize(preset: StylePreset): StylePreset = StylePreset(
        id = "import-${UUID.randomUUID()}",
        name = cleanName(preset.name, "Imported style"),
        global = preset.global.sanitize(),
        overrides = preset.overrides.mapValues { it.value.sanitize() }.filterValues { !it.isEmpty },
    )

    internal fun cleanName(name: String, fallback: String): String =
        name.filterNot { it.isISOControl() }.trim().take(MAX_NAME).ifBlank { fallback }

    private fun deflate(bytes: ByteArray): ByteArray {
        val deflater = Deflater(Deflater.BEST_COMPRESSION)
        try {
            deflater.setInput(bytes)
            deflater.finish()
            val out = ByteArrayOutputStream()
            val buf = ByteArray(1024)
            while (!deflater.finished()) out.write(buf, 0, deflater.deflate(buf))
            return out.toByteArray()
        } finally {
            deflater.end()
        }
    }

    // Capped so a tiny payload cannot inflate into a huge one.
    private fun inflate(bytes: ByteArray): ByteArray {
        val inflater = Inflater()
        try {
            inflater.setInput(bytes)
            val out = ByteArrayOutputStream()
            val buf = ByteArray(1024)
            while (!inflater.finished()) {
                val n = inflater.inflate(buf)
                if (n == 0 && (inflater.needsInput() || inflater.needsDictionary())) {
                    throw IllegalArgumentException("Truncated style text")
                }
                out.write(buf, 0, n)
                require(out.size() <= MAX_BYTES) { "Style text too large" }
            }
            return out.toByteArray()
        } finally {
            inflater.end()
        }
    }
}
