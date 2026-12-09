package com.alvarogg.bip.core.network.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmtCredentialsTest {

    @Test
    fun `is configured only when both values are present`() {
        assertTrue(EmtCredentials(clientId = "client", passKey = "key").isConfigured)
        assertFalse(EmtCredentials(clientId = "", passKey = "key").isConfigured)
        assertFalse(EmtCredentials(clientId = "client", passKey = " ").isConfigured)
    }

    @Test
    fun `toString never exposes the secrets`() {
        val text = EmtCredentials(clientId = "secret-client", passKey = "secret-key").toString()

        assertEquals("EmtCredentials(clientId=****, passKey=****, configured=true)", text)
    }
}
