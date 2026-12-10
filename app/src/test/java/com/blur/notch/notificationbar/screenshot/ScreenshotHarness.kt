package com.blur.notch.notificationbar.screenshot

import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.unit.Dp

internal const val PHONE_393 = "w393dp-h852dp-xxhdpi"
internal const val PHONE_443 = "w443dp-h969dp-xxhdpi"
internal const val SHOTS = "build/outputs/roborazzi"
internal const val CANVAS = "canvas"

// DataStore and artwork load on real IO threads; the test clock only drives frames.
internal fun ComposeContentTestRule.settle(totalMs: Long = 1_800L) {
    mainClock.autoAdvance = false
    // Flush the scene switch to the recomposer first, or the next capture still draws the previous scene.
    Snapshot.sendApplyNotifications()
    waitForIdle()
    repeat(6) {
        Thread.sleep(60)
        mainClock.advanceTimeBy(totalMs / 6)
    }
    waitForIdle()
}

/** 1 px guides at [inset] from the left, right and top edges. */
internal fun Modifier.insetGuides(inset: Dp, color: Color = Color(0xFFFF2D95)): Modifier = drawWithContent {
    drawContent()
    val px = inset.toPx()
    drawLine(color, Offset(px, 0f), Offset(px, size.height), 1f)
    drawLine(color, Offset(size.width - px, 0f), Offset(size.width - px, size.height), 1f)
    drawLine(color, Offset(0f, px), Offset(size.width, px), 1f)
}
