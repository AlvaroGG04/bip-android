package com.alvarogg.bip.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class CardReadingTest {

    @Test
    fun `only a 4-byte uid starting with 08 is random`() {
        val uids = mapOf(
            "08:12:34:56" to true,
            "04:12:34:56" to false,
            "08:12:34:56:78:9A:BC" to false,
        )

        uids.forEach { (uid, isRandom) ->
            assertEquals(uid, isRandom, CardReading(listOf("NfcA"), uid, historicalBytes = null).hasRandomUid)
        }
    }
}
