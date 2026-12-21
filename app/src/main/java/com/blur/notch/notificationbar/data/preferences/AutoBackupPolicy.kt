package com.blur.notch.notificationbar.data.preferences

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** D-137 scheduled backup: one file per day in the folder the user picked, newest [KEEP] kept. */
object AutoBackupPolicy {
    const val KEEP = 5
    const val PREFIX = "blur-notch-auto-"
    private const val SUFFIX = ".json"

    // Calendar-day stamp in UTC keeps names sortable and stable across zone changes.
    fun fileName(nowMillis: Long): String =
        PREFIX + SimpleDateFormat("yyyyMMdd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date(nowMillis)) + SUFFIX

    /** Our own auto files beyond the newest [keep]; the user's other files in the folder are never touched. */
    fun toDelete(names: List<String>, keep: Int = KEEP): List<String> =
        names.filter { it.startsWith(PREFIX) && it.endsWith(SUFFIX) }.sortedDescending().drop(keep)
}
