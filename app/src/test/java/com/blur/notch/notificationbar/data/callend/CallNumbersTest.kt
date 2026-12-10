package com.blur.notch.notificationbar.data.callend

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CallNumbersTest {
    @Test
    fun formattedAndPrefixedNumbersShareAKey() {
        assertEquals(CallNumbers.key("+91 98765 43210"), CallNumbers.key("098765-43210"))
    }

    @Test
    fun unknownCallerIsNotDialable() {
        assertFalse(CallNumbers.isDialable("Unknown Caller"))
        assertTrue(CallNumbers.isDialable("911"))
    }
}
