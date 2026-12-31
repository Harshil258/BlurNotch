package com.blur.notch.notificationbar.data.notification

import com.blur.notch.notificationbar.data.model.NotificationInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NotificationPagerSelectionPolicyWaitingTest {
    private fun note(id: String, at: Long) =
        NotificationInfo(id = id, packageName = "pkg.$id", appName = id, title = id, text = id, timestamp = at)

    @Test
    fun waitingBadgeSkipsActivitySourcesAndReadItemsAndEndsWithTheNewest() {
        val queue = listOf(note("b", 4), note("timer", 3), note("read", 2), note("a", 1))
        val badge = NotificationPagerSelectionPolicy.waitingBadge(queue, setOf("timer")) { it == "read" }
        assertEquals(listOf("a", "b"), badge?.keys)
        assertEquals("pkg.b", badge?.lastPackage)
        assertNull(NotificationPagerSelectionPolicy.waitingBadge(queue, setOf("timer")) { true })
    }
}
