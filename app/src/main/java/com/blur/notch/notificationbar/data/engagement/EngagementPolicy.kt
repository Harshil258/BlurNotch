package com.blur.notch.notificationbar.data.engagement

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

data class IslandNudge(
    val id: String,
    val title: String,
    val body: String,
    val button: String,
    val dest: String,
    val type: String = "tip"
) {
    val isSales: Boolean get() = type in EngagementPolicy.SALES_TYPES
}

@Serializable
data class NudgeRule(
    val id: String,
    val condition: String,
    val dest: String = "home",
    val title: String = "",
    val body: String = "",
    val button: String = "",
    val minDays: Int = 1,
    val cooldownDays: Int = 7,
    val enabled: Boolean = true
)

@Serializable
data class EngagementConfig(
    val enabled: Boolean = true,
    val dailyCap: Int = 1,
    val weeklyCap: Int = 3,
    val quietStartHour: Int = 21,
    val quietEndHour: Int = 9,
    /** D-86 safe default: keep all nudges notification-only unless owner enables island tips. */
    val islandTipsEnabled: Boolean = false,
    val rules: List<NudgeRule> = DEFAULT_RULES
)

/**
 * Default local rules adapted for BlurNotch.
 * The source's `reward` rule is intentionally dropped because D-142 retired the all-Pro rewarded pass.
 * `popups` is omitted pending Q4.
 */
val DEFAULT_RULES = listOf(
    NudgeRule("setup", "setup_pending", "home", minDays = 1, cooldownDays = 3),
    NudgeRule("controls", "not_visited", "quick_control", minDays = 3, cooldownDays = 7),
    NudgeRule("back", "inactive", "home", minDays = 3, cooldownDays = 5),
    NudgeRule("plans", "offer", "premium", minDays = 14, cooldownDays = 14)
)

data class UserFacts(
    val daysInstalled: Int,
    val daysSinceOpen: Int,
    val setupDone: Boolean,
    val isPro: Boolean,
    val visited: Set<String>,
    val entitlementResolved: Boolean = true
)

data class Shown(val id: String, val at: Long)

/** Pure policy governing caps, quiet hours, cooldowns, campaigns, and FCM topic membership. */
object EngagementPolicy {
    const val DAY = 86_400_000L
    const val HARD_DAILY_CAP = 2
    const val HARD_WEEKLY_CAP = 5
    const val MAX_SHOWS_PER_RULE = 3
    const val INACTIVE_DAYS = 3
    const val KEEP_HISTORY = 60 * DAY

    val DESTINATIONS = setOf(
        "home",
        "premium",
        "quick_control",
        "call_settings",
        "sound_settings",
        "music_settings",
        "notification_settings",
        "style_studio",
        "feedback"
    )

    val SALES_TYPES = setOf("offer", "reward")

    private val jsonParser = Json { ignoreUnknownKeys = true }

    fun parse(json: String): EngagementConfig =
        if (json.isBlank()) EngagementConfig()
        else runCatching { jsonParser.decodeFromString<EngagementConfig>(json) }
            .getOrElse { EngagementConfig(enabled = false) }

    /** Quiet from at latest 22:00 until at earliest 08:00; Remote Config can only widen it. */
    fun isQuiet(hour: Int, config: EngagementConfig): Boolean =
        hour >= config.quietStartHour.coerceIn(17, 22) || hour < config.quietEndHour.coerceIn(8, 12)

    fun allowed(
        config: EngagementConfig,
        userOn: Boolean,
        hour: Int,
        now: Long,
        history: List<Shown>
    ): Boolean =
        userOn && config.enabled && !isQuiet(hour, config) &&
            history.count { now - it.at < DAY } < config.dailyCap.coerceIn(0, HARD_DAILY_CAP) &&
            history.count { now - it.at < 7 * DAY } < config.weeklyCap.coerceIn(0, HARD_WEEKLY_CAP)

    private fun matches(rule: NudgeRule, f: UserFacts): Boolean = when (rule.condition) {
        "setup_pending" -> !f.setupDone
        "not_visited" -> f.setupDone && rule.dest !in f.visited
        "inactive" -> f.daysSinceOpen >= INACTIVE_DAYS
        "offer" -> !f.isPro && f.setupDone
        else -> false
    }

    fun nextRule(
        config: EngagementConfig,
        facts: UserFacts,
        now: Long,
        history: List<Shown>
    ): NudgeRule? =
        config.rules.firstOrNull { rule ->
            val past = history.filter { it.id == rule.id }
            rule.enabled &&
                facts.daysInstalled >= rule.minDays.coerceAtLeast(1) &&
                matches(rule, facts) &&
                past.size < MAX_SHOWS_PER_RULE &&
                past.none { now - it.at < rule.cooldownDays.coerceAtLeast(1) * DAY }
        }

    fun campaign(data: Map<String, String>, isPro: Boolean, history: List<Shown>): IslandNudge? {
        val id = data["nx_id"]?.trim()?.take(40)?.takeIf { it.isNotBlank() } ?: return null
        val type = data["type"]?.trim()?.lowercase()?.takeIf { it in setOf("tip", "news", "offer", "reward") } ?: "tip"
        val title = data["title"]?.trim()?.take(40).orEmpty()
        val body = data["body"]?.trim()?.take(90).orEmpty()
        if (title.isEmpty() || body.isEmpty()) return null
        if (isPro && type in SALES_TYPES) return null
        if (history.any { it.id == id }) return null
        return IslandNudge(
            id = id,
            title = title,
            body = body,
            button = data["button"]?.trim()?.take(18).orEmpty(),
            dest = destination(data["dest"]),
            type = type
        )
    }

    fun destination(dest: String?): String = dest?.takeIf { it in DESTINATIONS } ?: "home"

    fun topics(
        facts: UserFacts,
        userOn: Boolean,
        debug: Boolean,
        currentTopics: Set<String> = emptySet()
    ): Set<String> {
        if (!userOn) return emptySet()
        return buildSet {
            add("nx_all")
            if (facts.entitlementResolved) {
                add(if (facts.isPro) "nx_pro" else "nx_free")
            } else {
                // Keep existing tier topic until entitlement resolves so membership never flaps.
                if ("nx_pro" in currentTopics) add("nx_pro")
                else if ("nx_free" in currentTopics) add("nx_free")
            }
            if (!facts.setupDone) add("nx_setup_pending")
            if (facts.daysSinceOpen >= INACTIVE_DAYS) add("nx_inactive")
            if (debug) add("nx_test")
        }
    }
}
