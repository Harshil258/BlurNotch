package com.blur.notch.notificationbar.data.liveactivity

/**
 * W3-UNLOCK: Motu's unlock choreography — a successful biometric unlock plays in 960 ms, a plain open
 * (no biometric) in 1300 ms. Reduced motion (app setting or system animations off) snaps to the end frame.
 */
object UnlockAnimationTiming {
    const val SUCCESS_MS = 960
    const val PLAIN_OPEN_MS = 1300
    /** Read time after the check lands, so the whole island stays ~1.5 s as before. */
    const val READ_MS = 540L

    fun animationMillis(reducedMotion: Boolean, biometric: Boolean = true): Int =
        if (reducedMotion) 0 else if (biometric) SUCCESS_MS else PLAIN_OPEN_MS

    /** Lottie speed that makes a clip of [clipMillis] play in [targetMillis]; 1x when the clip length is unknown. */
    fun lottieSpeed(clipMillis: Float?, targetMillis: Int = SUCCESS_MS): Float =
        if (clipMillis == null || clipMillis <= 0f || targetMillis <= 0) 1f else clipMillis / targetMillis

    /** How long the face-unlock island stays: the animation plus the read time (1500 ms, unchanged). */
    const val HOLD_MS = SUCCESS_MS + READ_MS
}
