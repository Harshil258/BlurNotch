package com.blur.notch.notificationbar.data.style

data class BuiltInPreset(val preset: StylePreset, val pro: Boolean, val seasonal: Boolean = false)

object BuiltInPresets {
    const val DEFAULT_ID = "bi_classic"

    private fun argb(v: Long): Int = v.toInt()
    private fun solid(v: Long) = IslandFill.Solid(argb(v))
    private fun gradient(vararg v: Long, angle: Float = 135f) = IslandFill.Gradient(v.map { argb(it) }, angle)

    private fun free(id: String, name: String, global: IslandStyle) =
        BuiltInPreset(StylePreset(id, name, global), pro = false)

    private fun pro(
        id: String,
        name: String,
        global: IslandStyle,
        overrides: Map<StyleFamily, IslandStyle> = emptyMap(),
        seasonal: Boolean = false,
    ) = BuiltInPreset(StylePreset(id, name, global, overrides), pro = true, seasonal = seasonal)

    /**
     * D-136 "Material You" (free, Android 12+): the wallpaper's dark accent as the fill and its light accent for
     * highlights, read when the Studio opens. The applied look is a snapshot; re-apply after a wallpaper change.
     */
    fun materialYou(darkAccent: Int, lightAccent: Int): BuiltInPreset = free(
        MATERIAL_YOU_ID, "Material You",
        IslandStyle(fill = IslandFill.Solid(darkAccent), accentArgb = lightAccent, material = IslandMaterial.TINTED, motion = MotionPreset.SMOOTH),
    )

    const val MATERIAL_YOU_ID = "bi_material_you"

    @Volatile
    private var dynamic: BuiltInPreset? = null

    fun initDynamic(context: android.content.Context) {
        if (dynamic != null || android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.S) return
        val res = context.resources
        dynamic = runCatching {
            materialYou(res.getColor(android.R.color.system_accent1_800, null), res.getColor(android.R.color.system_accent1_200, null))
        }.getOrNull()
    }

    /** Classic first, then Material You when the device has one, then the rest. */
    val all: List<BuiltInPreset> get() = dynamic?.let { listOf(base.first(), it) + base.drop(1) } ?: base

    // Lazy: the static initializer then calls no helpers (HotSwan's debug interpreter re-enters <clinit> and NPEs otherwise).
    private val base: List<BuiltInPreset> by lazy {
        listOf(
        free(DEFAULT_ID, "Classic", IslandStyle()),
        free("bi_midnight", "Midnight", IslandStyle(fill = solid(0xFF0B1226), motion = MotionPreset.SMOOTH)),
        free(
            "bi_minimal", "Minimal",
            IslandStyle(fill = solid(0xFF000000), cornerScale = 1f, motion = MotionPreset.SNAPPY, widthScale = 0.92f),
        ),
        free(
            "bi_graphite", "Graphite",
            IslandStyle(fill = solid(0xFF1C1C1F), material = IslandMaterial.TINTED, motion = MotionPreset.CALM),
        ),
        pro(
            "bi_aurora", "Aurora",
            IslandStyle(
                fill = gradient(0xFF0E6B4F, 0xFF4B2A8C),
                material = IslandMaterial.FROSTED,
                border = IslandBorder(argb = argb(0xFF7CFFCB), widthDp = 1.5f, animated = true),
                borderEnabled = true,
                motion = MotionPreset.SMOOTH,
            ),
            overrides = mapOf(
                StyleFamily.CALLS to IslandStyle(fill = solid(0xFF0F5F3A)),
                StyleFamily.MUSIC to IslandStyle(fill = gradient(0xFF3A1F78, 0xFF7A3FD1)),
            ),
        ),
        pro(
            "bi_sunset", "Sunset",
            IslandStyle(fill = gradient(0xFFB8461B, 0xFF8E1E6B), motion = MotionPreset.BOUNCY),
        ),
        pro(
            "bi_ocean", "Ocean",
            IslandStyle(
                fill = gradient(0xFF0B4F5C, 0xFF0F7C86, angle = 90f),
                material = IslandMaterial.FROSTED,
                motion = MotionPreset.LIQUID,
            ),
        ),
        pro(
            "bi_neon", "Neon",
            IslandStyle(
                fill = solid(0xFF000000),
                border = IslandBorder(argb = argb(0xFF00E5FF), widthDp = 2f, animated = true, speed = 1.2f),
                borderEnabled = true,
                motion = MotionPreset.SNAPPY,
            ),
            overrides = mapOf(
                StyleFamily.CALLS to IslandStyle(
                    border = IslandBorder(argb = argb(0xFF39FF88), widthDp = 2f, animated = true, speed = 1.2f),
                ),
                StyleFamily.MUSIC to IslandStyle(
                    border = IslandBorder(argb = argb(0xFFFF3DCB), widthDp = 2f, animated = true, speed = 1.2f),
                ),
            ),
        ),
        pro(
            "bi_glass", "Glass",
            IslandStyle(
                fill = solid(0xFF1A1D24),
                material = IslandMaterial.FROSTED,
                opacity = 0.86f,
                border = IslandBorder(argb = argb(0x59FFFFFF), widthDp = 0.5f),
                borderEnabled = true,
                motion = MotionPreset.SMOOTH,
            ),
        ),
        pro(
            "bi_mono_glow", "Mono Glow",
            IslandStyle(
                fill = solid(0xFF000000),
                borderEnabled = true,
                border = IslandBorder(argb = argb(0xCCFFFFFF), widthDp = 1f, animated = true, speed = 0.8f),
                motion = MotionPreset.SNAPPY,
            ),
        ),
        pro(
            "bi_rose", "Rose",
            IslandStyle(
                fill = gradient(0xFF8C4A55, 0xFF4A2230),
                accentArgb = argb(0xFFF2C1B6),
                motion = MotionPreset.CALM,
            ),
        ),
        pro(
            "bi_terminal", "Terminal",
            IslandStyle(
                fill = solid(0xFF050805),
                accentArgb = argb(0xFF5CFF8A),
                font = IslandFont.MONO,
                textWeight = IslandTextWeight.SEMIBOLD,
                motion = MotionPreset.SNAPPY,
            ),
        ),
        pro(
            "bi_festive", "Festive",
            IslandStyle(
                fill = gradient(0xFF8B0D1A, 0xFFB8860B),
                accentArgb = argb(0xFFFFD36B),
                motion = MotionPreset.BOUNCY,
            ),
            seasonal = true,
        ),
    )
    }

    val proIds: Set<String> by lazy { base.filter { it.pro }.mapTo(HashSet()) { it.preset.id } }

    fun byId(id: String): BuiltInPreset? = all.firstOrNull { it.preset.id == id }
}
