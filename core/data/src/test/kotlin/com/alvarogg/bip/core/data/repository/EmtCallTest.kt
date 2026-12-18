package com.alvarogg.bip.core.data.repository

import com.alvarogg.bip.core.model.DataError
import com.alvarogg.bip.core.model.DataResult
import com.alvarogg.bip.core.network.auth.EmtAuthException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.SerializationException
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Response
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException

class EmtCallTest {

    @Test
    fun `returns the block's own result when nothing is thrown`() = runTest {
        assertEquals(DataResult.Success("ok"), emtCall { DataResult.Success("ok") })
        assertEquals(DataResult.Error(DataError.NOT_FOUND), emtCall<String> { DataResult.Error(DataError.NOT_FOUND) })
    }

    @Test
    fun `maps each failure to the error the UI explains`() = runTest {
        val cases = listOf(
            EmtAuthException(EmtAuthException.Reason.REJECTED, "84") to DataError.UNAUTHORIZED,
            IOException("timeout") to DataError.NETWORK,
            HttpException(Response.error<Any>(401, "".toResponseBody())) to DataError.UNAUTHORIZED,
            HttpException(Response.error<Any>(502, "".toResponseBody())) to DataError.SERVER,
            SerializationException("unexpected JSON") to DataError.SERVER,
            IllegalStateException("bug") to DataError.UNKNOWN,
        )

        cases.forEach { (thrown, expected) ->
            val result = emtCall<String> { throw thrown }

            assertEquals("for ${thrown::class.simpleName}", DataResult.Error(expected, thrown), result)
        }
    }

    @Test
    fun `cancellation is rethrown, not turned into an error`() = runTest {
        val thrown = runCatching { emtCall<String> { throw CancellationException("screen closed") } }.exceptionOrNull()

        assertTrue(thrown is CancellationException)
    }
}
