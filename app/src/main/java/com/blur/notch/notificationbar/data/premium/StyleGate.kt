package com.blur.notch.notificationbar.data.premium

import com.blur.notch.notificationbar.data.style.IslandFill
import com.blur.notch.notificationbar.data.style.IslandFont
import com.blur.notch.notificationbar.data.style.IslandMaterial
import com.blur.notch.notificationbar.data.style.IslandStyle
import com.blur.notch.notificationbar.data.style.IslandTextWeight
import com.blur.notch.notificationbar.data.style.MotionPreset
import com.blur.notch.notificationbar.data.style.StyleDocument
import com.blur.notch.notificationbar.data.style.StyleFamily

object StyleGate {
    const val FREE_USER_PRESETS = 5 // M-18 (D-142): funnel plan, was 3
    const val PRO_USER_PRESETS = 50
    val FREE_FAMILY = StyleFamily.MUSIC

    private val proMotions = setOf<MotionPreset?>(MotionPreset.BOUNCY, MotionPreset.LIQUID)
    private val proWeights = setOf<IslandTextWeight?>(IslandTextWeight.SEMIBOLD, IslandTextWeight.BOLD)

    fun required(style: IslandStyle): Set<Feature> = buildSet {
        if (style.fill is IslandFill.Gradient) add(Feature.STYLE_GRADIENT)
        if (style.material == IslandMaterial.FROSTED) add(Feature.STYLE_FROSTED)
        if (style.borderEnabled == true && style.border?.animated == true) add(Feature.STYLE_GLOW_BORDER)
        if (style.motion in proMotions) add(Feature.STYLE_MOTION_PRO)
        if (style.textWeight in proWeights) add(Feature.STYLE_TEXT_WEIGHT)
        if (style.font != null && style.font != IslandFont.INTER) add(Feature.STYLE_FONT)
    }

    // Overrides are sparse, so each is checked merged over global (e.g. global enables the border, override animates it).
    fun required(doc: StyleDocument, builtInProPresetIds: Set<String> = emptySet()): Set<Feature> = buildSet {
        addAll(required(doc.global))
        doc.overrides.forEach { (family, style) ->
            if (style.isEmpty) return@forEach
            addAll(required(doc.global.merge(style)))
            if (family != FREE_FAMILY && !isCameraFit(family, style)) add(Feature.STYLE_PER_FAMILY)
        }
        if (doc.activePresetId != null && doc.activePresetId in builtInProPresetIds) add(Feature.PRESET_PRO)
    }

    // D-90: the idle pill's width and height fit it to the camera, which is free for everyone.
    fun cameraFit(family: StyleFamily, style: IslandStyle): IslandStyle =
        if (family == StyleFamily.IDLE) IslandStyle(widthScale = style.widthScale, pillHeightScale = style.pillHeightScale) else IslandStyle()

    private fun isCameraFit(family: StyleFamily, style: IslandStyle) = family == StyleFamily.IDLE && style == cameraFit(family, style)

    fun strip(
        doc: StyleDocument,
        canUse: (Feature) -> Boolean,
        builtInProPresetIds: Set<String> = emptySet(),
    ): StyleDocument {
        val perFamily = canUse(Feature.STYLE_PER_FAMILY)
        val presetLocked = doc.activePresetId?.let { it in builtInProPresetIds } == true && !canUse(Feature.PRESET_PRO)
        return doc.copy(
            global = strip(doc.global, canUse),
            overrides = doc.overrides
                .mapValues { (family, style) -> if (perFamily || family == FREE_FAMILY) style else cameraFit(family, style) }
                .filterValues { !it.isEmpty }
                .mapValues { (_, style) -> strip(style, canUse) },
            activePresetId = if (presetLocked) null else doc.activePresetId,
        )
    }

    private fun strip(style: IslandStyle, canUse: (Feature) -> Boolean): IslandStyle {
        val fill = style.fill
        return style.copy(
            fill = if (fill is IslandFill.Gradient && !canUse(Feature.STYLE_GRADIENT)) {
                IslandFill.Solid(fill.argbs.firstOrNull() ?: IslandStyle.BLACK)
            } else fill,
            material = if (style.material == IslandMaterial.FROSTED && !canUse(Feature.STYLE_FROSTED)) {
                IslandMaterial.TINTED
            } else style.material,
            border = style.border?.let {
                if (it.animated && !canUse(Feature.STYLE_GLOW_BORDER)) it.copy(animated = false) else it
            },
            motion = if (style.motion in proMotions && !canUse(Feature.STYLE_MOTION_PRO)) MotionPreset.SMOOTH else style.motion,
            textWeight = if (style.textWeight in proWeights && !canUse(Feature.STYLE_TEXT_WEIGHT)) {
                IslandTextWeight.MEDIUM
            } else style.textWeight,
            font = if (style.font != null && style.font != IslandFont.INTER && !canUse(Feature.STYLE_FONT)) IslandFont.INTER else style.font,
        )
    }
}
