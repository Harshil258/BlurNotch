package com.blur.notch.notificationbar.data.liveactivity

/**
 * D-120 (P1-1): an ongoing notification no family claims is live when its text keeps changing
 * (parking meters, workouts, unlisted ride apps). Filters keep system noise and weather off the island.
 */
object GenericLivePolicy {
    private val REJECT_CATEGORIES = setOf("service", "sys", "status")
    /**
     * Android categories that are live by definition (Motu's set minus the ones we already map).
     * "transport" is CATEGORY_TRANSPORT (media playback controls); MediaStyle posts are claimed earlier as music.
     */
    val LIVE_CATEGORIES = setOf("transport", "workout", "location_sharing", "progress")
    private val TEMPERATURE = Regex("""\d\s?[°℃℉]""")
    private const val IMPORTANCE_LOW = 2

    data class Input(
        val ongoing: Boolean,
        val category: String?,
        val systemApp: Boolean,
        val importance: Int,
        val texts: List<String?>,
    )

    fun isWeather(texts: List<String?>): Boolean = texts.any { it != null && TEMPERATURE.containsMatchIn(it) }

    /** [ticked] = the text changed since this key's previous post (see [TickTracker]). */
    fun isLive(input: Input, ticked: Boolean): Boolean {
        if (!input.ongoing || input.category in REJECT_CATEGORIES || input.systemApp) return false
        if (input.importance < IMPORTANCE_LOW || isWeather(input.texts)) return false
        if (input.category in LIVE_CATEGORIES) return true
        // ponytail: Motu also treats any ongoing, non-FGS, default-importance post as live; we wait for a tick
        // instead (FGS ticks are allowed), which costs one update of latency and keeps static "sync on" notices off.
        return ticked
    }

    /** Remembers each key's last text (LRU 200); a key that ticked once stays live until removed. */
    class TickTracker(private val capacity: Int = 200) {
        private val last = object : LinkedHashMap<String, String>(16, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, String>?) = size > capacity
        }
        private val ticked = HashSet<String>()

        @Synchronized
        fun observe(key: String, texts: List<String?>): Boolean {
            val fingerprint = texts.joinToString("\u0000") { it.orEmpty() }
            val previous = last.put(key, fingerprint)
            if (previous != null && previous != fingerprint) ticked += key
            ticked.retainAll(last.keys)
            return key in ticked
        }

        @Synchronized
        fun remove(key: String) {
            last.remove(key)
            ticked.remove(key)
        }
    }
}
