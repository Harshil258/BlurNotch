package com.blur.notch.notificationbar.data.preferences

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull

/**
 * D-122 (P1-3): free full-setup backup. Every setting travels except purchase, trial, ad, health and
 * first-run state, so a restore can never grant Pro or skip setup on a new phone.
 */
object SetupBackupCodec {
    const val FORMAT = "blur-notch-setup"
    const val VERSION = 1
    const val FILE_NAME = "blur-notch-backup.json"

    private val EXCLUDED_PREFIXES = listOf(
        "pro_", "trial_", "reward_", "last_ad_", "ad_", "ads_", "upsell", "paywall", "purchase", "billing",
        "consent", "analytics", "session", "recorded_transaction", "island_heartbeat", "last_observed",
        "setup_done", "welcome_popup", "onboarding_completed", "language_selection", "camera_alignment_",
    )

    fun isPortable(key: String): Boolean = EXCLUDED_PREFIXES.none { key.startsWith(it) }

    /**
     * Keeps only portable entries whose value type matches what the app reads for that key. A wrong type
     * (e.g. island_enabled as String) would make every typed read throw ClassCastException forever, so
     * mismatched and unknown keys ([expectedType] returns null) are dropped.
     */
    fun restorable(values: Map<String, Any>, expectedType: (String) -> kotlin.reflect.KClass<*>?): Map<String, Any> =
        values.filter { (key, value) ->
            val expected = expectedType(key) ?: return@filter false
            isPortable(key) && (if (expected == Set::class) value is Set<*> else expected.isInstance(value))
        }

    sealed interface Result {
        data class Ok(val values: Map<String, Any>) : Result
        data object NotABackup : Result
        data object NewerVersion : Result
    }

    fun encode(values: Map<String, Any?>, exportedAt: Long): String = buildJsonObject {
        put("format", JsonPrimitive(FORMAT))
        put("version", JsonPrimitive(VERSION))
        put("exportedAt", JsonPrimitive(exportedAt))
        put("settings", buildJsonObject {
            values.toSortedMap().forEach { (key, value) ->
                if (!isPortable(key)) return@forEach
                val typed = when (value) {
                    is Boolean -> "b" to JsonPrimitive(value)
                    is Int -> "i" to JsonPrimitive(value)
                    is Long -> "l" to JsonPrimitive(value)
                    is Float -> "f" to JsonPrimitive(value)
                    is Double -> "d" to JsonPrimitive(value)
                    is String -> "s" to JsonPrimitive(value)
                    is Set<*> -> "ss" to JsonArray(value.filterIsInstance<String>().sorted().map(::JsonPrimitive))
                    else -> return@forEach
                }
                put(key, buildJsonObject { put("t", JsonPrimitive(typed.first)); put("v", typed.second) })
            }
        })
    }.toString()

    fun decode(text: String): Result {
        val root = runCatching { Json.parseToJsonElement(text).jsonObject }.getOrNull() ?: return Result.NotABackup
        if (root["format"]?.jsonPrimitive?.contentOrNull != FORMAT) return Result.NotABackup
        val version = root["version"]?.jsonPrimitive?.intOrNull ?: return Result.NotABackup
        if (version > VERSION) return Result.NewerVersion
        val settings = root["settings"] as? JsonObject ?: return Result.NotABackup
        val out = LinkedHashMap<String, Any>()
        settings.forEach { (key, element) ->
            if (!isPortable(key)) return@forEach
            val entry = element as? JsonObject ?: return@forEach
            val v = entry["v"] ?: return@forEach
            val value: Any? = runCatching {
                when (entry["t"]?.jsonPrimitive?.contentOrNull) {
                    "b" -> v.jsonPrimitive.booleanOrNull
                    "i" -> v.jsonPrimitive.intOrNull
                    "l" -> v.jsonPrimitive.longOrNull
                    "f" -> v.jsonPrimitive.doubleOrNull?.toFloat()
                    "d" -> v.jsonPrimitive.doubleOrNull
                    "s" -> v.jsonPrimitive.contentOrNull
                    "ss" -> v.jsonArray.mapNotNull { it.jsonPrimitive.contentOrNull }.toSet()
                    else -> null
                }
            }.getOrNull()
            if (value != null) out[key] = value
        }
        return Result.Ok(out)
    }
}
