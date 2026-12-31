package com.blur.notch.notificationbar.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test

class ContactAvatarInitialsTest {
    @Test
    fun bareNumbersAndSymbolsFallBackToHash() {
        assertEquals("#", "+91 98765 43210".initials())
        assertEquals("#", "12345".initials())
        assertEquals("#", "   ".initials())
    }

    @Test
    fun letterNamesProduceUppercaseInitials() {
        assertEquals("AS", "Alex Smith".initials())
        assertEquals("H", "harshil".initials())
    }
}
