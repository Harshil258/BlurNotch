package com.blur.notch.notificationbar.data.notification

import com.blur.notch.notificationbar.data.model.NotificationInfo
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CallNotificationPolicyTest {

    @Test
    fun recognizesDialingCallCopy() {
        val notification = notification(title = "John", text = "Calling")

        assertTrue(CallNotificationPolicy.isCall(notification))
        assertTrue(CallNotificationPolicy.isDialing(notification))
    }

    @Test
    fun connectedCallCopyIsNotDialing() {
        val notification = notification(title = "Ongoing call", text = "02:14")

        assertTrue(CallNotificationPolicy.isCall(notification))
        assertFalse(CallNotificationPolicy.isDialing(notification))
    }

    @Test
    fun ordinaryNotificationIsIgnored() {
        val notification = notification(title = "Calling all runners", text = "New post")

        assertFalse(CallNotificationPolicy.isCall(notification))
    }

    @Test
    fun callStyleNotificationExposesAnswerAndDeclineActionIds() {
        val notification = notification(title = "Ava", text = "Incoming call")
            .copy(
                category = "general",
                template = "android.app.Notification\$CallStyle",
                actions = listOf(
                    com.blur.notch.notificationbar.data.model.NotificationActionInfo("0", "Answer"),
                    com.blur.notch.notificationbar.data.model.NotificationActionInfo("1", "Decline")
                )
            )

        assertTrue(CallNotificationPolicy.isIncoming(notification))
        assertTrue(CallNotificationPolicy.incomingActionIds(notification) == ("0" to "1"))
    }

    @Test
    fun callStyleNotificationExposesVoipHangUpAction() {
        val notification = notification(title = "Ava", text = "Call in progress")
            .copy(
                category = "general",
                template = "android.app.Notification\$CallStyle",
                actions = listOf(
                    com.blur.notch.notificationbar.data.model.NotificationActionInfo("0", "Hang up")
                )
            )

        assertTrue(CallNotificationPolicy.isOngoing(notification))
        assertTrue(CallNotificationPolicy.ongoingActionId(notification) == "0")
    }

    @Test
    fun recognisesHindiAndGujaratiCallActions() {
        val hindi = notification(title = "Riya", text = "कॉल")
            .copy(
                actions = listOf(
                    com.blur.notch.notificationbar.data.model.NotificationActionInfo("a", "जवाब दें"),
                    com.blur.notch.notificationbar.data.model.NotificationActionInfo("d", "अस्वीकार करें")
                )
            )
        assertTrue(CallNotificationPolicy.isIncoming(hindi))
        assertTrue(CallNotificationPolicy.incomingActionIds(hindi) == ("a" to "d"))

        val gujarati = notification(title = "Dev", text = "કૉલ")
            .copy(
                actions = listOf(
                    com.blur.notch.notificationbar.data.model.NotificationActionInfo("a", "જવાબ આપો"),
                    com.blur.notch.notificationbar.data.model.NotificationActionInfo("d", "નકારો")
                )
            )
        assertTrue(CallNotificationPolicy.isIncoming(gujarati))
        assertTrue(CallNotificationPolicy.incomingActionIds(gujarati) == ("a" to "d"))
    }

    @Test
    fun dismissActionDoesNotClassifyNonCallNotification() {
        val nonCall = NotificationInfo(
            id = "promo",
            packageName = "com.example.shop",
            appName = "Shop",
            title = "Sale",
            text = "Ends soon",
            category = "promo",
            actions = listOf(com.blur.notch.notificationbar.data.model.NotificationActionInfo("0", "Dismiss"))
        )
        assertFalse(CallNotificationPolicy.isCall(nonCall))
        assertFalse(CallNotificationPolicy.isIncoming(nonCall))
    }

    private fun notification(title: String, text: String) = NotificationInfo(
        id = title,
        packageName = "com.example.dialer",
        appName = "Phone",
        title = title,
        text = text,
        category = "call"
    ).let { if (title == "Calling all runners") it.copy(category = "social") else it }
}
