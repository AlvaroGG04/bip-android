package com.alvarogg.bip.core.network.auth

import com.alvarogg.bip.core.network.JSON_MEDIA_TYPE
import com.alvarogg.bip.core.network.auth.EmtAuthException.Reason
import com.alvarogg.bip.core.network.readFixture
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test

class EmtAuthInterceptorTest {

    private val server = MockWebServer()
    private val sessionManager: EmtSessionManager = mockk()
    private lateinit var client: OkHttpClient

    @Before
    fun setUp() {
        server.start()
        client = OkHttpClient.Builder()
            .addInterceptor(EmtAuthInterceptor(sessionManager))
            .build()
        every { sessionManager.validToken() } returns "token-1"
        every { sessionManager.refreshToken("token-1") } returns "token-2"
    }

    @After
    fun tearDown() {
        server.close()
    }

    @Test
    fun `adds the access token header`() {
        server.enqueue(MockResponse(body = OK_BODY))

        execute(arrivalsRequest())

        assertEquals("token-1", server.takeRequest().headers["accessToken"])
        verify(exactly = 0) { sessionManager.refreshToken(any()) }
    }

    @Test
    fun `renews the token and retries once when EMT rejects it with HTTP 401`() {
        server.enqueue(MockResponse(code = 401, body = readFixture("arrivals_invalid_token.json")))
        server.enqueue(MockResponse(body = OK_BODY))

        val (status, body) = execute(arrivalsRequest())

        assertEquals(200, status)
        assertEquals(OK_BODY, body)
        val first = server.takeRequest()
        val retry = server.takeRequest()
        assertEquals("token-1", first.headers["accessToken"])
        assertEquals("token-2", retry.headers["accessToken"])
        assertEquals(REQUEST_BODY, retry.body?.utf8()) // the POST body is sent again
        verify(exactly = 1) { sessionManager.refreshToken("token-1") }
    }

    @Test
    fun `returns the second 401 instead of looping`() {
        val rejection = readFixture("arrivals_invalid_token.json")
        server.enqueue(MockResponse(code = 401, body = rejection))
        server.enqueue(MockResponse(code = 401, body = rejection))

        val (status, body) = execute(arrivalsRequest())

        assertEquals(401, status)
        assertEquals(rejection, body)
        assertEquals(2, server.requestCount)
        verify(exactly = 1) { sessionManager.refreshToken(any()) }
    }

    @Test
    fun `an unknown stop - code 80 with HTTP 200 - is not a token problem`() {
        server.enqueue(MockResponse(body = UNKNOWN_STOP_BODY))

        val (status, body) = execute(arrivalsRequest())

        assertEquals(200, status)
        assertEquals(UNKNOWN_STOP_BODY, body)
        assertEquals(1, server.requestCount)
        verify(exactly = 0) { sessionManager.refreshToken(any()) }
    }

    @Test
    fun `does not renew the token for other errors`() {
        server.enqueue(MockResponse(code = 403, body = """{"code": "84", "data": []}"""))

        execute(arrivalsRequest())

        assertEquals(1, server.requestCount)
        verify(exactly = 0) { sessionManager.refreshToken(any()) }
    }

    @Test
    fun `passes non JSON answers through untouched`() {
        server.enqueue(MockResponse(code = 502, body = "<html>Bad gateway</html>"))

        val (status, body) = execute(arrivalsRequest())

        assertEquals(502, status)
        assertEquals("<html>Bad gateway</html>", body)
        verify(exactly = 0) { sessionManager.refreshToken(any()) }
    }

    @Test
    fun `an auth failure reaches the caller as an IOException and nothing is sent`() {
        every { sessionManager.validToken() } throws EmtAuthException(Reason.MISSING_CREDENTIALS)

        assertThrows(EmtAuthException::class.java) { execute(arrivalsRequest()) }

        assertEquals(0, server.requestCount)
    }

    private fun arrivalsRequest(): Request = Request.Builder()
        .url(server.url("/v2/transport/busemtmad/stops/72/arrives/"))
        .post(REQUEST_BODY.toRequestBody(JSON_MEDIA_TYPE))
        .build()

    /** HTTP status and body of the final answer. */
    private fun execute(request: Request): Pair<Int, String> =
        client.newCall(request).execute().use { it.code to it.body.string() }

    private companion object {
        const val REQUEST_BODY = """{"cultureInfo":"ES"}"""
        const val OK_BODY = """{"code": "00", "data": []}"""

        // Live answer for stop 99999 (core/data fixture arrivals_unknown_stop.json), compacted.
        const val UNKNOWN_STOP_BODY = """{"code": "80", "description": [{"ES": "Parada no disponible actualmente o inexistente"}, {"EN": "Bus Stop disabled or not exists"}], "data": [{"Arrive": [], "StopInfo": [], "ExtraInfo": [], "Incident": {}}]}"""
    }
}
