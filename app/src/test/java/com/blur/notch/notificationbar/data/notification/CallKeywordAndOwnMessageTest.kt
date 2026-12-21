package com.blur.notch.notificationbar.data.notification

import com.blur.notch.notificationbar.data.model.NotificationActionInfo
import com.blur.notch.notificationbar.data.model.NotificationInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CallKeywordAndOwnMessageTest {

    private fun call(vararg labels: String) = NotificationInfo(
        id = "c", packageName = "com.whatsapp", appName = "WhatsApp", title = "Ava", text = "Ongoing call",
        category = "call", actions = labels.mapIndexed { i, l -> NotificationActionInfo("a$i", l) }
    )

    @Test
    fun hangUpIsFoundInOtherLanguages() {
        assertEquals("a1", CallNotificationPolicy.ongoingActionId(call("Silenciar", "Colgar")))
        assertEquals("a0", CallNotificationPolicy.ongoingActionId(call("Auflegen")))
        assertEquals("a0", CallNotificationPolicy.ongoingActionId(call("挂断")))
        assertEquals("a1", CallNotificationPolicy.ongoingActionId(call("Mute", "End call")))
    }

    @Test
    fun hangUpNeverMatchesInsideAnotherWord() {
        assertNull(CallNotificationPolicy.ongoingActionId(call("Send")))
    }

    @Test
    fun muteIsFoundInOtherLanguages() {
        assertEquals("a0", CallNotificationPolicy.muteActionId(call("Stummschalten", "Auflegen")))
        assertEquals("a1", CallNotificationPolicy.muteActionId(call("Colgar", "Silenciar")))
        assertEquals("a0", CallNotificationPolicy.muteActionId(call("静音")))
        assertNull(CallNotificationPolicy.muteActionId(call("Hang up")))
    }

    @Test
    fun ownOutgoingMessageIsDetected() {
        assertTrue(OwnMessagePolicy.isOwnOutgoing(listOf("Ava", "Me"), selfName = "Me", isGroup = true))
        assertFalse(OwnMessagePolicy.isOwnOutgoing(listOf("Me", "Ava"), selfName = "Me"))
        assertFalse(OwnMessagePolicy.isOwnOutgoing(listOf(null), selfName = null))
        assertFalse(OwnMessagePolicy.isOwnOutgoing(emptyList(), selfName = "Me"))
    }

    // Old: empty last sender after a named one = own; name match was enough in 1:1.
    // Review fix 7: a sender-less system line or a 1:1 contact who shares the user's name is not the user's reply.
    @Test
    fun reveals_bug_systemLinesAndNamesakeContactsAreNotOwnMessages() {
        assertFalse(OwnMessagePolicy.isOwnOutgoing(listOf("Alice", null), selfName = "Me", isGroup = true))
        assertFalse(OwnMessagePolicy.isOwnOutgoing(listOf("Alex"), selfName = "Alex", isGroup = false))
        assertTrue(OwnMessagePolicy.isOwnOutgoing(listOf("Alex"), selfName = "Alex", lastSenderKey = "self", selfKey = "self"))
        assertFalse(OwnMessagePolicy.isOwnOutgoing(listOf("Alex"), selfName = "Alex", lastSenderKey = "c42", selfKey = "self", isGroup = true))
    }

    // Old: the overlay always passed isMicrophoneMute.
    // Review fix 8: VoIP mute goes to the app, so the system mic state says nothing about it.
    @Test
    fun reveals_bug_voipMuteDoesNotMirrorTheSystemMic() {
        assertNull(CallNotificationPolicy.shownMicMuted("0|com.whatsapp|1|null|1", "mute", systemMicMuted = true))
        assertEquals(true, CallNotificationPolicy.shownMicMuted("0|com.whatsapp|1|null|1", null, systemMicMuted = true))
        assertEquals(false, CallNotificationPolicy.shownMicMuted(null, null, systemMicMuted = false))
    }
}
