package com.blur.notch.notificationbar.ui.components

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import com.blur.notch.notificationbar.ui.motion.AppMotion

/** Shared native-service / playground visibility transitions (never slicing the pill with expandVertically). */
fun islandVisibilityEnter(reduced: Boolean, motion: IslandMotionSettings? = null): EnterTransition = when {
    motion?.enabled == false -> EnterTransition.None
    reduced -> fadeIn(tween(150))
    else -> scaleIn(
        initialScale = 0.84f,
        transformOrigin = AppMotion.TopCenterTransform,
        animationSpec = motion?.spec() ?: IslandMorphSpec.grow
    ) + fadeIn(tween(motion?.effectiveDuration ?: 550, easing = FastOutSlowInEasing)) // T1 alpha 550
}

fun islandVisibilityExit(reduced: Boolean, motion: IslandMotionSettings? = null): ExitTransition = when {
    motion?.enabled == false -> ExitTransition.None
    reduced -> fadeOut(tween(150))
    else -> scaleOut(
        targetScale = 0.86f,
        transformOrigin = AppMotion.TopCenterTransform,
        animationSpec = motion?.spec() ?: IslandMorphSpec.collapse
    ) + fadeOut(tween(motion?.effectiveDuration ?: 50, easing = FastOutSlowInEasing)) // T8 alpha 50
}
