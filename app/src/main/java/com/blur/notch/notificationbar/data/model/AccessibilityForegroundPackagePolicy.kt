package com.blur.notch.notificationbar.data.model

/** Prefer the package reported by the active accessibility root over an event's possibly stale package. */
object AccessibilityForegroundPackagePolicy {
    fun resolve(eventPackage: String?, activeRootPackage: String?): String? =
        activeRootPackage?.trim()?.takeIf(String::isNotEmpty)
            ?: eventPackage?.trim()?.takeIf(String::isNotEmpty)
}
