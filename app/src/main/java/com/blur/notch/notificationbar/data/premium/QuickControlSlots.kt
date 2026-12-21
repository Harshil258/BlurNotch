package com.blur.notch.notificationbar.data.premium

import com.blur.notch.notificationbar.data.model.ActionIslandConfig

/**
 * D-142 (M-17): Quick Controls are free with the first [FREE_SLOTS] system controls and pinned apps;
 * more slots are Pro. Extra choices stay stored, so they come back the moment Pro is active.
 * Storage always holds the full list: apply [limit] only where the island runs or a preview draws it,
 * and start every edit from the stored list (see [toggle]) so a free user's edit never drops extras.
 */
object QuickControlSlots {
    const val FREE_SLOTS = 4

    fun <T> usable(items: List<T>, pro: Boolean): List<T> = if (pro) items else items.take(FREE_SLOTS)

    fun canAdd(currentCount: Int, pro: Boolean): Boolean = pro || currentCount < FREE_SLOTS

    /** True for a stored item past the free slots while Pro is off: kept, but shown locked. */
    fun isLocked(index: Int, pro: Boolean): Boolean = !pro && index >= FREE_SLOTS

    /** What the island may run with: the stored config cut to the free slots for free users. */
    fun limit(config: ActionIslandConfig, pro: Boolean): ActionIslandConfig =
        if (pro) config else config.copy(systemTiles = usable(config.systemTiles, false), apps = usable(config.apps, false))

    /** Adds or removes [item] in the full stored list; every other stored item, extras included, stays. */
    fun <T> toggle(stored: List<T>, item: T): List<T> = if (item in stored) stored - item else stored + item
}
