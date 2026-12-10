package com.blur.notch.notificationbar.ui.island.system

import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.ui.island.expanded.PillRecordingSavedBanner
import com.blur.notch.notificationbar.ui.island.kit.rememberFileBitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier

/** "Recording Saved" banner from the recorder's saved notification: its cached image as the thumbnail, duration when the text had one. */
@Composable
fun RecordingSavedFromInfo(info: LiveActivityInfo?, modifier: Modifier = Modifier) {
    val thumbnail by rememberFileBitmap(info?.sourceImagePath)
    PillRecordingSavedBanner(info?.primaryMetric?.toLongOrNull(), thumbnail, modifier)
}
