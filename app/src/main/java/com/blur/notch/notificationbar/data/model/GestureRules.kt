package com.blur.notch.notificationbar.data.model

import kotlinx.serialization.Serializable

/**
 * D-138 rules engine (P2-1, engine only): a rule binds one island gesture to an action when ALL its conditions hold;
 * the first matching rule wins, otherwise the gesture's normal action runs. Gesture-bound only (never fires on its
 * own: Play "acting autonomously"). Hook for the gesture dispatcher: [GestureRuleEngine.resolve]; editor:
 * `ui/screens/GestureRulesSection.kt` (D-139: first rule free, more = Pro).
 */
@Serializable
enum class RuleConditionKind { MUSIC_PLAYING, CHARGING, LOCKED, HEADPHONES, DND, LANDSCAPE, TIME_BETWEEN }

@Serializable
data class RuleCondition(
    val kind: RuleConditionKind,
    val negate: Boolean = false,
    /** TIME_BETWEEN only: minutes after local midnight; a window may wrap past midnight (22:00–07:00). */
    val fromMinute: Int = 0,
    val toMinute: Int = 0,
)

@Serializable
data class GestureRule(val gesture: String, val conditions: List<RuleCondition>, val action: String, val enabled: Boolean = true)

/** What the dispatcher knows at the moment of the gesture. */
data class RuleContext(
    val musicPlaying: Boolean = false,
    val charging: Boolean = false,
    val locked: Boolean = false,
    val headphones: Boolean = false,
    val dnd: Boolean = false,
    val landscape: Boolean = false,
    val minuteOfDay: Int = 0,
)

object GestureRuleEngine {
    fun matches(condition: RuleCondition, ctx: RuleContext): Boolean {
        val raw = when (condition.kind) {
            RuleConditionKind.MUSIC_PLAYING -> ctx.musicPlaying
            RuleConditionKind.CHARGING -> ctx.charging
            RuleConditionKind.LOCKED -> ctx.locked
            RuleConditionKind.HEADPHONES -> ctx.headphones
            RuleConditionKind.DND -> ctx.dnd
            RuleConditionKind.LANDSCAPE -> ctx.landscape
            RuleConditionKind.TIME_BETWEEN -> {
                val (from, to, now) = Triple(condition.fromMinute, condition.toMinute, ctx.minuteOfDay)
                if (from <= to) now in from until to else now >= from || now < to
            }
        }
        return raw != condition.negate
    }

    /** Island gesture name (as stored by the gesture screen) for a dispatcher source; null = not rule-bound. */
    fun gestureForSource(source: String): String? = when (source) {
        "overlay_tap" -> "SINGLE_TAP"
        "overlay_long_press" -> "LONG_PRESS"
        "overlay_swipe_left" -> "SWIPE_LEFT"
        "overlay_swipe_right" -> "SWIPE_RIGHT"
        else -> null
    }

    private val json = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }

    fun decode(raw: String?): List<GestureRule> =
        raw?.let { runCatching { json.decodeFromString(kotlinx.serialization.builtins.ListSerializer(GestureRule.serializer()), it) }.getOrNull() }.orEmpty()

    fun encode(rules: List<GestureRule>): String = json.encodeToString(kotlinx.serialization.builtins.ListSerializer(GestureRule.serializer()), rules)

    /** Minutes after midnight as 24 h "HH:mm" (the editor's summary is locale-neutral on purpose: 22:00–07:00). */
    fun clock(minute: Int): String = "%02d:%02d".format(java.util.Locale.ROOT, (minute / 60).mod(24), minute.mod(60))

    /** TIME_BETWEEN window as "22:00–07:00" (end exclusive; may wrap past midnight, see [matches]). */
    fun windowText(fromMinute: Int, toMinute: Int): String = "${clock(fromMinute)}\u2013${clock(toMinute)}"

    /** Default window when the editor turns the time condition on: a night window. */
    val DEFAULT_WINDOW = RuleCondition(RuleConditionKind.TIME_BETWEEN, fromMinute = 22 * 60, toMinute = 7 * 60)

    /** D-139: the first rule is free; more rules need Pro. */
    const val FREE_RULES = 1

    fun canAdd(count: Int, pro: Boolean): Boolean = pro || count < FREE_RULES

    /** Rules the dispatcher runs: all with Pro, else only the first [FREE_RULES] (the rest stay saved). */
    fun usable(rules: List<GestureRule>, pro: Boolean): List<GestureRule> = if (pro) rules else rules.take(FREE_RULES)

    fun resolve(rules: List<GestureRule>, gesture: String, ctx: RuleContext, fallback: String): String =
        rules.firstOrNull { it.enabled && it.gesture == gesture && it.conditions.all { c -> matches(c, ctx) } }?.action ?: fallback
}
