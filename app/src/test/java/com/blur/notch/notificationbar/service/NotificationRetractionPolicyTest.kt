package com.blur.notch.notificationbar.service

import android.service.notification.NotificationListenerService
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationRetractionPolicyTest {
    @Test
    fun appRetractedFreshAlertStaysReadable() {
        // Pixel 6 Pro: AiMess cancelled "hello" 0.9 s after posting it.
        assertEquals(2100L, NotificationRetractionPolicy.removalDelayMs(10_000L, 10_900L, true, 350L, 3000L))
    }

    @Test
    fun oldAlertsAndUserDismissalsUseTheNormalDebounce() {
        assertEquals(350L, NotificationRetractionPolicy.removalDelayMs(10_000L, 23_000L, true, 350L, 3000L))
        assertEquals(350L, NotificationRetractionPolicy.removalDelayMs(10_000L, 10_900L, false, 350L, 3000L))
        assertEquals(350L, NotificationRetractionPolicy.removalDelayMs(null, 10_900L, true, 350L, 3000L))
    }

    @Test
    fun onlyAppCancelsCountAsRetraction() {
        assertTrue(NotificationRetractionPolicy.isSourceRetraction(NotificationListenerService.REASON_APP_CANCEL))
        assertFalse(NotificationRetractionPolicy.isSourceRetraction(NotificationListenerService.REASON_CANCEL))
        assertFalse(NotificationRetractionPolicy.isSourceRetraction(NotificationListenerService.REASON_CLICK))
        assertFalse(NotificationRetractionPolicy.isSourceRetraction(0))
    }
}
