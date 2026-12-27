package com.alvarogg.bip.feature.nfc.reader

import org.junit.Assert.assertEquals
import org.junit.Test

class HexTest {

    @Test
    fun `bytes become two upper case digits each, also the negative ones`() {
        assertEquals("04:A2:00:FF", byteArrayOf(0x04, 0xA2.toByte(), 0x00, 0xFF.toByte()).toHex())
    }
}
