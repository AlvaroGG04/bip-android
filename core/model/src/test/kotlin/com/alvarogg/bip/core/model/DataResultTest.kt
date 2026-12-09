package com.alvarogg.bip.core.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class DataResultTest {

    @Test
    fun `map transforms the data of a success`() {
        val result = DataResult.Success(2).map { it * 10 }

        assertEquals(DataResult.Success(20), result)
    }

    @Test
    fun `map keeps an error untouched`() {
        val error = DataResult.Error(DataError.NETWORK)

        val result = (error as DataResult<Int>).map { it * 10 }

        assertSame(error, result)
    }

    @Test
    fun `onSuccess runs only for a success`() {
        var received: String? = null

        DataResult.Error(DataError.SERVER).onSuccess { received = "called" }
        assertNull(received)

        DataResult.Success("data").onSuccess { received = it }
        assertEquals("data", received)
    }

    @Test
    fun `onError runs only for an error`() {
        var received: DataError? = null

        DataResult.Success(1).onError { received = it }
        assertNull(received)

        DataResult.Error(DataError.UNAUTHORIZED).onError { received = it }
        assertEquals(DataError.UNAUTHORIZED, received)
    }
}
