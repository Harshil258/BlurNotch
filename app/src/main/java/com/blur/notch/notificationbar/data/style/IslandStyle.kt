package com.blur.notch.notificationbar.data.style

import com.blur.notch.notificationbar.data.model.defaultTransientDurationMillis

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class StyleFamily { IDLE, MUSIC, CALLS, NOTIFICATIONS, POWER, CONNECTIVITY, TIMERS, LIVE, HUDS, SYSTEM }

@Serializable
enum class IslandMaterial { SOLID, TINTED, FROSTED }

@Serializable
enum class IslandTextWeight { MEDIUM, SEMIBOLD, BOLD }

/** D-135 typefaces. INTER is the reference face; the others are platform families (no font download). No serif (D-70). */
@Serializable
enum class IslandFont { INTER, SYSTEM, CONDENSED, MONO }

// Every preset settles the compact->expanded morph inside D-86 #13 (350-450 ms).
@Serializable
enum class MotionPreset { SNAPPY, SMOOTH, CALM, BOUNCY, LIQUID }

@Serializable
sealed interface IslandFill {
    @Serializable @SerialName("solid")
    data class Solid(val argb: Int) : IslandFill

    @Serializable @SerialName("gradient")
    data class Gradient(val argbs: List<Int>, val angle: Float = 0f) : IslandFill
}

@Serializable
data class IslandBorder(
    val argb: Int,
    val widthDp: Float = 1f,
    val animated: Boolean = false,
    val speed: Float = 1f,
)

/** Sparse: null means inherit (family -> global -> [IslandStyle.Defaults]). */
@Serializable
data class IslandStyle(
    val fill: IslandFill? = null,
    val material: IslandMaterial? = null,
    val opacity: Float? = null,
    val border: IslandBorder? = null,
    val borderEnabled: Boolean? = null,
    val cornerScale: Float? = null,
    val flatTop: Boolean? = null,
    val textScale: Float? = null,
    val textWeight: IslandTextWeight? = null,
    val accentArgb: Int? = null,
    val widthScale: Float? = null,
    val pillHeightScale: Float? = null,
    val motion: MotionPreset? = null,
    val motionSpeed: Float? = null,
    val previewMillis: Int? = null,
    val haptic: Boolean? = null,
    val font: IslandFont? = null,
) {
    fun merge(over: IslandStyle?): IslandStyle = if (over == null) this else IslandStyle(
        fill = over.fill ?: fill,
        material = over.material ?: material,
        opacity = over.opacity ?: opacity,
        border = over.border ?: border,
        borderEnabled = over.borderEnabled ?: borderEnabled,
        cornerScale = over.cornerScale ?: cornerScale,
        flatTop = over.flatTop ?: flatTop,
        textScale = over.textScale ?: textScale,
        textWeight = over.textWeight ?: textWeight,
        accentArgb = over.accentArgb ?: accentArgb,
        widthScale = over.widthScale ?: widthScale,
        pillHeightScale = over.pillHeightScale ?: pillHeightScale,
        motion = over.motion ?: motion,
        motionSpeed = over.motionSpeed ?: motionSpeed,
        previewMillis = over.previewMillis ?: previewMillis,
        haptic = over.haptic ?: haptic,
        font = over.font ?: font,
    )

    fun sanitize(): IslandStyle = copy(
        fill = when (val f = fill) {
            is IslandFill.Gradient -> if (f.argbs.size < 2) IslandFill.Solid(readableFill(f.argbs.firstOrNull() ?: BLACK))
            else f.copy(argbs = f.argbs.take(3).map(::readableFill), angle = f.angle.mod(360f))
            is IslandFill.Solid -> IslandFill.Solid(readableFill(f.argb))
            null -> null
        },
        opacity = opacity?.coerceIn(0.8f, 1f),
        border = border?.let { it.copy(widthDp = it.widthDp.coerceIn(0.5f, 3f), speed = it.speed.coerceIn(0.5f, 2f)) },
        cornerScale = cornerScale?.coerceIn(0.6f, 1f),
        textScale = textScale?.coerceIn(0.9f, 1.15f),
        widthScale = widthScale?.coerceIn(0.8f, 1.2f),
        pillHeightScale = pillHeightScale?.coerceIn(0.9f, 1.15f),
        motionSpeed = motionSpeed?.coerceIn(0.8f, 1.2f),
        previewMillis = previewMillis?.coerceIn(2_000, 8_000),
    )

    val isEmpty: Boolean get() = this == IslandStyle()

    companion object {
        const val BLACK = 0xFF000000.toInt()
        // Island renderers draw white text; cap fill luminance so white keeps >= 4.5:1 contrast.
        const val MAX_FILL_LUMINANCE = 0.18

        fun luminance(argb: Int): Double {
            fun ch(v: Int): Double = (v / 255.0).let { if (it <= 0.03928) it / 12.92 else Math.pow((it + 0.055) / 1.055, 2.4) }
            return 0.2126 * ch(argb shr 16 and 0xFF) + 0.7152 * ch(argb shr 8 and 0xFF) + 0.0722 * ch(argb and 0xFF)
        }

        fun readableFill(argb: Int): Int {
            if (luminance(argb) <= MAX_FILL_LUMINANCE) return argb
            var lo = 0.0
            var hi = 1.0
            repeat(12) {
                val mid = (lo + hi) / 2
                if (luminance(scaleRgb(argb, mid)) <= MAX_FILL_LUMINANCE) lo = mid else hi = mid
            }
            return scaleRgb(argb, lo)
        }

        private fun scaleRgb(argb: Int, f: Double): Int {
            fun c(shift: Int) = ((argb shr shift and 0xFF) * f).toInt().coerceIn(0, 255)
            return (argb and 0xFF000000.toInt()) or (c(16) shl 16) or (c(8) shl 8) or c(0)
        }

        val Defaults = IslandStyle(
            fill = IslandFill.Solid(BLACK),
            material = IslandMaterial.SOLID,
            opacity = 1f,
            border = IslandBorder(argb = 0x33FFFFFF, widthDp = 1f),
            borderEnabled = false,
            cornerScale = 1f,
            flatTop = false,
            textScale = 1f,
            textWeight = IslandTextWeight.MEDIUM,
            accentArgb = null,
            widthScale = 1f,
            pillHeightScale = 1f,
            motion = MotionPreset.SMOOTH,
            motionSpeed = 1f,
            previewMillis = 3_500,
            haptic = true,
            font = IslandFont.INTER,
        )
    }
}

/** Fully resolved, non-null view of one family. Built once per document change, never per frame. */
data class ResolvedIslandStyle(
    val fill: IslandFill,
    val material: IslandMaterial,
    val opacity: Float,
    val border: IslandBorder?,
    val cornerScale: Float,
    val flatTop: Boolean,
    val textScale: Float,
    val textWeight: IslandTextWeight,
    val accentArgb: Int?,
    val widthScale: Float,
    val pillHeightScale: Float,
    val motion: MotionPreset,
    val motionSpeed: Float,
    val previewMillis: Int,
    val haptic: Boolean,
    val font: IslandFont = IslandFont.INTER,
) {
    companion object {
        fun of(style: IslandStyle): ResolvedIslandStyle {
            val s = IslandStyle.Defaults.merge(style).sanitize()
            return ResolvedIslandStyle(
                fill = s.fill!!, material = s.material!!, opacity = s.opacity!!,
                border = s.border.takeIf { s.borderEnabled == true },
                cornerScale = s.cornerScale!!, flatTop = s.flatTop!!, textScale = s.textScale!!,
                textWeight = s.textWeight!!, accentArgb = s.accentArgb, widthScale = s.widthScale!!,
                pillHeightScale = s.pillHeightScale!!, motion = s.motion!!, motionSpeed = s.motionSpeed!!,
                previewMillis = s.previewMillis!!, haptic = s.haptic!!, font = s.font!!,
            )
        }
        val Default = of(IslandStyle())
    }
}

class IslandStyleSheet(private val entries: Map<StyleFamily, ResolvedIslandStyle>) {
    operator fun get(family: StyleFamily): ResolvedIslandStyle = entries[family] ?: ResolvedIslandStyle.Default

    companion object {
        val Default = IslandStyleSheet(emptyMap())

        fun resolve(global: IslandStyle, overrides: Map<StyleFamily, IslandStyle>): IslandStyleSheet =
            IslandStyleSheet(StyleFamily.entries.associateWith { ResolvedIslandStyle.of(global.merge(overrides[it])) })
    }
}

@Serializable
data class StylePreset(
    val id: String,
    val name: String,
    val global: IslandStyle,
    val overrides: Map<StyleFamily, IslandStyle> = emptyMap(),
)

@Serializable
data class StyleTrial(val document: StyleDocument, val expiresAtWallMillis: Long)

@Serializable
data class StyleDocument(
    val version: Int = CURRENT_VERSION,
    val global: IslandStyle = IslandStyle(),
    val overrides: Map<StyleFamily, IslandStyle> = emptyMap(),
    val activePresetId: String? = null,
    val userPresets: List<StylePreset> = emptyList(),
    val trial: StyleTrial? = null,
    val lockedDraft: StyleDocument? = null,
    val trialsDay: Long = 0,
    val trialsToday: Int = 0,
) {
    fun sheet(): IslandStyleSheet = IslandStyleSheet.resolve(global, overrides)

    companion object { const val CURRENT_VERSION = 1 }
}

/**
 * P1-11 "Stays for": the SYSTEM family's preview duration also sets how long transient alerts stay.
 * Only a value the user picked counts; the untouched default keeps every alert's calibrated time
 * (face unlock keeps its choreography). ponytail: HUD / ringer holds stay constants; add a HUDS slider if asked.
 */
object AlertStaysFor {
    const val DEFAULT_ALERT_MS = 2_000

    fun millis(sheet: IslandStyleSheet): Long? =
        sheet[StyleFamily.SYSTEM].previewMillis.takeIf { it != ResolvedIslandStyle.Default.previewMillis }?.toLong()

    fun durationFor(kind: com.blur.notch.notificationbar.data.model.LiveActivityKind, staysForMs: Long?): Long =
        if (staysForMs == null || kind == com.blur.notch.notificationbar.data.model.LiveActivityKind.FACE_UNLOCK) {
            kind.defaultTransientDurationMillis
        } else staysForMs
}
