package com.dilip.btlab

import org.junit.Assert.assertEquals
import org.junit.Test

class UtilsTest {
    @Test fun hexFormatting() {
        assertEquals("48 49 FF", byteArrayOf(0x48, 0x49, 0xFF.toByte()).toHex())
    }

    @Test fun printableReplacesControlBytes() {
        assertEquals("hi.", byteArrayOf(0x68, 0x69, 0x00).toPrintable())
    }

    @Test fun scoStateNames() {
        assertEquals("AUDIO_CONNECTED (SCO up)", scoStateName(12))
    }
}
