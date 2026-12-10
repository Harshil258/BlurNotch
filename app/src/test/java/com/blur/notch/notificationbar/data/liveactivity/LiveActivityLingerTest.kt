package com.blur.notch.notificationbar.data.liveactivity

import com.blur.notch.notificationbar.data.model.LiveActivityInfo
import com.blur.notch.notificationbar.data.model.LiveActivityKind
import com.blur.notch.notificationbar.data.model.lingerMillis
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LiveActivityLingerTest {
    private fun a(kind: LiveActivityKind, progress: Float? = null, subtitle: String = "", running: Boolean = true) =
        LiveActivityInfo(id = "x", kind = kind, title = "t", subtitle = subtitle, progress = progress, isRunning = running)

    @Test fun terminalStatesLinger() {
        assertEquals(2_000L, a(LiveActivityKind.DOWNLOAD, 1f).lingerMillis())
        assertEquals(5_000L, a(LiveActivityKind.DOWNLOAD, 0.4f, "Download failed").lingerMillis())
        assertEquals(5_000L, a(LiveActivityKind.TIMER, 1f, running = false).lingerMillis())
    }

    @Test fun liveStatesDoNotLinger() {
        assertNull(a(LiveActivityKind.DOWNLOAD, 0.5f).lingerMillis())
        assertNull(a(LiveActivityKind.TIMER, 1f, running = true).lingerMillis())
        assertNull(a(LiveActivityKind.NAVIGATION).lingerMillis())
    }
}
