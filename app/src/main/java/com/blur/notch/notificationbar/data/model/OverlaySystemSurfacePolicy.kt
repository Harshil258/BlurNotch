package com.blur.notch.notificationbar.data.model

/** Uses public accessibility window metadata, not private shade APIs or view IDs. */
object OverlaySystemSurfacePolicy {
    fun shouldSuppress(
        systemWindow: Boolean,
        focusedPackage: String?,
        ownOverlay: Boolean,
        appHidePackages: Set<String> = emptySet(),
        appHidePackage: String? = focusedPackage
    ): Boolean =
        !ownOverlay && (systemWindow || focusedPackage == "com.android.systemui" ||
            focusedPackage?.endsWith(".permissioncontroller") == true ||
            (appHidePackage != null && appHidePackage in appHidePackages))
}
