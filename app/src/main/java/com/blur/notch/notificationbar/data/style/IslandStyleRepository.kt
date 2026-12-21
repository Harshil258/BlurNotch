package com.blur.notch.notificationbar.data.style

import android.content.Context
import com.blur.notch.notificationbar.data.analytics.StyleAnalytics
import com.blur.notch.notificationbar.data.preferences.AuroraPreferences
import com.blur.notch.notificationbar.data.preferences.darkIslandBackground
import com.blur.notch.notificationbar.data.premium.Entitlements
import com.blur.notch.notificationbar.data.premium.Feature
import com.blur.notch.notificationbar.data.premium.StyleGate
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.withContext
import java.util.TimeZone
import java.util.UUID

sealed interface ApplyResult {
    data object Applied : ApplyResult
    data class Locked(val features: Set<Feature>) : ApplyResult
}

sealed interface TrialResult {
    data class Started(val expiresAtWallMillis: Long) : TrialResult
    data object LimitReached : TrialResult
}

sealed interface SaveResult {
    data class Saved(val preset: StylePreset) : SaveResult
    data class LimitReached(val limit: Int) : SaveResult
}

@OptIn(ExperimentalCoroutinesApi::class)
class IslandStyleRepository private constructor(context: Context) {

    companion object {
        const val TRIAL_MILLIS = 60_000L
        const val TRIALS_PER_DAY = 5
        private const val USER_PRESET_ANALYTICS_ID = "user"

        @Volatile
        private var instance: IslandStyleRepository? = null

        fun getInstance(context: Context): IslandStyleRepository =
            instance ?: synchronized(this) {
                instance ?: IslandStyleRepository(context.applicationContext).also { instance = it }
            }
    }

    private val appContext = context.applicationContext
    private val prefs = AuroraPreferences(appContext)
    private val entitlements = Entitlements.getInstance(appContext)
    private val json = StyleCodec.json

    private val storedDocument: Flow<StyleDocument> = prefs.islandStyleSource
        .onStart { prefs.updateIslandStyleJson { raw, legacy -> raw ?: encode(migrate(legacy)) } }
        .map { (raw, legacy) -> decode(raw, legacy) }
        .distinctUntilChanged()

    val document: Flow<StyleDocument> = storedDocument

    val trial: Flow<StyleTrial?> = storedDocument
        .map { it.trial }
        .distinctUntilChanged()
        .transformLatest { trial ->
            val remaining = trial?.let { it.expiresAtWallMillis - System.currentTimeMillis() } ?: 0L
            if (trial == null || remaining <= 0) {
                emit(null)
            } else {
                emit(trial)
                delay(remaining)
                emit(null)
            }
        }
        .distinctUntilChanged()

    val effectiveSheet: Flow<IslandStyleSheet> = combine(storedDocument, entitlements.snapshot) { doc, snap -> doc to snap.isResolved }
        .transformLatest { (doc, resolved) ->
            val trial = doc.trial
            val remaining = trial?.let { it.expiresAtWallMillis - System.currentTimeMillis() } ?: 0L
            if (trial != null && remaining > 0) {
                emit(trial.document.sheet())
                delay(remaining)
                emit(visibleSheet(doc, resolved))
                withContext(NonCancellable) { clearTrial(trial, "reverted") }
            } else {
                emit(visibleSheet(doc, resolved))
                if (trial != null) withContext(NonCancellable) { clearTrial(trial, "reverted") }
            }
        }

    fun builtInPresets(): List<BuiltInPreset> {
        BuiltInPresets.initDynamic(appContext)
        return BuiltInPresets.all
    }

    suspend fun apply(
        global: IslandStyle,
        overrides: Map<StyleFamily, IslandStyle>,
        presetId: String? = null,
    ): ApplyResult = applyInternal(global, overrides, presetId, extraRequired = emptySet())

    suspend fun applyPreset(presetId: String): ApplyResult {
        BuiltInPresets.initDynamic(appContext)
        val builtIn = BuiltInPresets.byId(presetId)
        val preset = builtIn?.preset ?: currentDocument().userPresets.firstOrNull { it.id == presetId }
            ?: return ApplyResult.Applied
        val extra = if (builtIn?.pro == true) setOf(Feature.PRESET_PRO) else emptySet()
        val overrides = withIdleFit(preset.overrides, currentDocument().overrides[StyleFamily.IDLE])
        val result = applyInternal(preset.global, overrides, preset.id, extra)
        if (result == ApplyResult.Applied) {
            StyleAnalytics.presetApplied(
                appContext,
                analyticsId(preset.id) ?: "user",
                if (builtIn != null) "built_in" else "user",
                builtIn?.pro == true,
            )
        }
        return result
    }

    suspend fun startTrial(
        global: IslandStyle,
        overrides: Map<StyleFamily, IslandStyle>,
        presetId: String? = null,
        feature: Feature? = null,
    ): TrialResult {
        val today = localEpochDay()
        val result = mutate<TrialResult> { doc ->
            val used = if (doc.trialsDay == today) doc.trialsToday else 0
            if (used >= TRIALS_PER_DAY) return@mutate doc to TrialResult.LimitReached
            val expiresAt = System.currentTimeMillis() + TRIAL_MILLIS
            val trialDoc = StyleDocument(
                global = global.sanitize(),
                overrides = cleanOverrides(overrides),
                activePresetId = presetId,
            )
            doc.copy(
                trial = StyleTrial(trialDoc, expiresAt),
                trialsDay = today,
                trialsToday = used + 1,
            ) to TrialResult.Started(expiresAt)
        }
        if (result is TrialResult.Started) {
            StyleAnalytics.trialStarted(appContext, feature?.id ?: "preset", analyticsId(presetId))
        }
        return result
    }

    suspend fun endTrial(outcome: String) {
        currentDocument().trial?.let { clearTrial(it, outcome) }
    }

    suspend fun savePreset(name: String, global: IslandStyle, overrides: Map<StyleFamily, IslandStyle>): SaveResult {
        val limit = if (entitlements.canUse(Feature.USER_PRESETS_UNLIMITED)) StyleGate.PRO_USER_PRESETS else StyleGate.FREE_USER_PRESETS
        val result = mutate<SaveResult> { doc ->
            if (doc.userPresets.size >= limit) return@mutate doc to SaveResult.LimitReached(limit)
            val preset = StylePreset(
                id = "user-${UUID.randomUUID()}",
                name = StyleCodec.cleanName(name, "My style"),
                global = global.sanitize(),
                overrides = cleanOverrides(overrides),
            )
            doc.copy(userPresets = doc.userPresets + preset) to SaveResult.Saved(preset)
        }
        if (result is SaveResult.Saved) StyleAnalytics.presetSaved(appContext, currentDocument().userPresets.size)
        return result
    }

    suspend fun deletePreset(id: String) {
        mutate { doc ->
            doc.copy(
                userPresets = doc.userPresets.filterNot { it.id == id },
                activePresetId = doc.activePresetId.takeUnless { it == id },
            ) to Unit
        }
    }

    suspend fun resetFamily(family: StyleFamily) {
        val doc = mutate { doc -> doc.copy(overrides = doc.overrides - family, activePresetId = null).let { it to it } }
        StyleAnalytics.reset(appContext, family.name.lowercase())
        StyleAnalytics.setActivePreset(appContext, null, doc.overrides.size)
    }

    suspend fun resetAll() {
        mutate { doc ->
            doc.copy(global = IslandStyle(), overrides = withIdleFit(emptyMap(), doc.overrides[StyleFamily.IDLE]), activePresetId = null) to Unit
        }
        StyleAnalytics.reset(appContext, "all")
        StyleAnalytics.setActivePreset(appContext, null, 0)
    }

    /** D-90: camera fit of the idle pill; free, so it skips the gate. Null = automatic. */
    suspend fun setIdleFit(widthScale: Float?, pillHeightScale: Float?) {
        mutate { doc ->
            val idle = (doc.overrides[StyleFamily.IDLE] ?: IslandStyle())
                .copy(widthScale = widthScale, pillHeightScale = pillHeightScale).sanitize()
            doc.copy(overrides = if (idle.isEmpty) doc.overrides - StyleFamily.IDLE else doc.overrides + (StyleFamily.IDLE to idle)) to Unit
        }
    }

    // Presets and "Reset all" restyle the island; they never undo the camera fit.
    private fun withIdleFit(overrides: Map<StyleFamily, IslandStyle>, current: IslandStyle?): Map<StyleFamily, IslandStyle> {
        val fit = current?.let { StyleGate.cameraFit(StyleFamily.IDLE, it) }?.takeUnless { it.isEmpty } ?: return overrides
        return overrides + (StyleFamily.IDLE to fit.merge(overrides[StyleFamily.IDLE]))
    }

    private suspend fun applyInternal(
        global: IslandStyle,
        overrides: Map<StyleFamily, IslandStyle>,
        presetId: String?,
        extraRequired: Set<Feature>,
    ): ApplyResult {
        val candidate = StyleDocument(global = global.sanitize(), overrides = cleanOverrides(overrides), activePresetId = presetId)
        val required = StyleGate.required(candidate, BuiltInPresets.proIds) + extraRequired
        val locked = required.filterNot { entitlements.canUse(it) }.toSet()
        if (locked.isNotEmpty()) return ApplyResult.Locked(locked)

        var replacedTrial: StyleTrial? = null
        mutate { doc ->
            replacedTrial = doc.trial
            doc.copy(
                global = candidate.global,
                overrides = candidate.overrides,
                activePresetId = presetId,
                trial = null,
            ) to Unit
        }
        replacedTrial?.let { logTrialEnded(it, "cancelled") }
        val proFields = (required - Feature.PRESET_PRO).size
        val scope = if (presetId != null) "preset" else "global"
        StyleAnalytics.applied(appContext, scope, analyticsId(presetId), candidate.overrides.size, proFields)
        StyleAnalytics.setActivePreset(appContext, analyticsId(presetId), candidate.overrides.size)
        return ApplyResult.Applied
    }

    private fun visibleSheet(doc: StyleDocument, resolved: Boolean): IslandStyleSheet =
        if (resolved) StyleGate.strip(doc, entitlements::canUse, BuiltInPresets.proIds).sheet() else doc.sheet()

    private suspend fun clearTrial(trial: StyleTrial, outcome: String) {
        var cleared = false
        mutate { doc ->
            if (doc.trial == trial) {
                cleared = true
                doc.copy(trial = null) to Unit
            } else {
                doc to Unit
            }
        }
        if (cleared) logTrialEnded(trial, outcome)
    }

    private fun logTrialEnded(trial: StyleTrial, outcome: String) {
        val startedAt = trial.expiresAtWallMillis - TRIAL_MILLIS
        val seconds = ((System.currentTimeMillis() - startedAt) / 1_000).coerceIn(0, TRIAL_MILLIS / 1_000)
        StyleAnalytics.trialEnded(appContext, outcome, seconds)
    }

    private suspend fun currentDocument(): StyleDocument =
        prefs.islandStyleSource.first().let { (raw, legacy) -> decode(raw, legacy) }

    private fun localEpochDay(): Long {
        val now = System.currentTimeMillis()
        return (now + TimeZone.getDefault().getOffset(now)) / 86_400_000L
    }

    private suspend fun <T> mutate(block: (StyleDocument) -> Pair<StyleDocument, T>): T {
        var result: T? = null
        var assigned = false
        prefs.updateIslandStyleJson { raw, legacy ->
            val (next, value) = block(decode(raw, legacy))
            result = value
            assigned = true
            encode(next)
        }
        check(assigned)
        @Suppress("UNCHECKED_CAST")
        return result as T
    }

    private fun decode(raw: String?, legacy: AuroraPreferences.LegacyIslandStyle): StyleDocument {
        val doc = raw?.let { runCatching { json.decodeFromString(StyleDocument.serializer(), it) }.getOrNull() }
        return doc ?: migrate(legacy)
    }

    private fun encode(doc: StyleDocument): String = json.encodeToString(StyleDocument.serializer(), doc)

    private fun cleanOverrides(overrides: Map<StyleFamily, IslandStyle>): Map<StyleFamily, IslandStyle> =
        overrides.mapValues { it.value.sanitize() }.filterValues { !it.isEmpty }

    private fun analyticsId(presetId: String?): String? = when {
        presetId == null -> null
        BuiltInPresets.byId(presetId) != null -> presetId
        else -> USER_PRESET_ANALYTICS_ID
    }

    private fun migrate(legacy: AuroraPreferences.LegacyIslandStyle): StyleDocument {
        val defaults = IslandStyle.Defaults
        val background = legacy.backgroundArgb?.let(::darkIslandBackground)?.takeIf { it != IslandStyle.BLACK }
        val borderOn = legacy.borderEnabled == true
        val global = IslandStyle(
            fill = background?.let { IslandFill.Solid(it) },
            widthScale = legacy.widthScale?.takeIf { it != defaults.widthScale },
            flatTop = legacy.flatTop?.takeIf { it },
            borderEnabled = if (borderOn) true else null,
            border = if (borderOn) legacyBorder(legacy) else null,
            motion = legacy.animationPhysics?.let(::legacyMotion)?.takeIf { it != defaults.motion },
            haptic = legacy.haptic?.takeIf { !it },
        ).sanitize()
        return StyleDocument(global = global)
    }

    // Legacy BorderAnimationScreen styles: 0 Rainbow (white sheen), 1 Neon (cyan), 2 Glow.
    private fun legacyBorder(legacy: AuroraPreferences.LegacyIslandStyle): IslandBorder {
        val style = legacy.borderStyle ?: 0
        return IslandBorder(
            argb = when (style) {
                1 -> 0xFF00DDFF.toInt()
                2 -> 0x4DFFFFFF
                else -> 0x59FFFFFF
            },
            widthDp = legacy.borderThickness ?: 2.5f,
            animated = style == 1 || style == 2,
            speed = legacy.borderSpeed ?: 1f,
        )
    }

    // Legacy DisplaySettings segmented: 0 Liquid, 1 Bouncy, 2 Droplet.
    private fun legacyMotion(physics: Int): MotionPreset = when (physics) {
        1 -> MotionPreset.BOUNCY
        2 -> MotionPreset.SMOOTH
        else -> MotionPreset.LIQUID
    }
}
