package com.alvarogg.bip.core.network.auth

import com.alvarogg.bip.core.network.FIXTURE_TOKEN
import com.alvarogg.bip.core.network.JSON_MEDIA_TYPE
import com.alvarogg.bip.core.network.api.EmtAuthApi
import com.alvarogg.bip.core.network.auth.EmtAuthException.Reason
import com.alvarogg.bip.core.network.readFixture
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import retrofit2.Call
import retrofit2.Response
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TestTimeSource

class EmtSessionManagerTest {

    private val authApi: EmtAuthApi = mockk()
    private val timeSource = TestTimeSource()
    private val credentials = EmtCredentials(clientId = CLIENT_ID, passKey = PASS_KEY)
    private val sessionManager = EmtSessionManager(authApi, credentials, timeSource)

    @Test
    fun `logs in on first use with the app credentials`() {
        stubLogins(Response.success(readFixture("login_success.json").asBody()))

        assertEquals(FIXTURE_TOKEN, sessionManager.validToken())
        verify(exactly = 1) { authApi.login(CLIENT_ID, PASS_KEY) }
    }

    @Test
    fun `reuses the token while it is not about to expire`() {
        stubLogins(loginOk("token-1", lifetimeSeconds = 984))

        sessionManager.validToken()
        timeSource += 900.seconds

        assertEquals("token-1", sessionManager.validToken())
        verify(exactly = 1) { authApi.login(any(), any()) }
    }

    @Test
    fun `logs in again within the last minute before expiry`() {
        stubLogins(loginOk("token-1", lifetimeSeconds = 984), loginOk("token-2", lifetimeSeconds = 984))

        sessionManager.validToken()
        timeSource += 925.seconds // 984 s lifetime minus the 60 s margin has passed

        assertEquals("token-2", sessionManager.validToken())
    }

    @Test
    fun `without a lifetime the token is kept until EMT rejects it`() {
        stubLogins(loginOk("token-1", lifetimeSeconds = null))

        sessionManager.validToken()
        timeSource += 100_000.seconds

        assertEquals("token-1", sessionManager.validToken())
    }

    @Test
    fun `a repeated login - code 01, token extended - is a success`() {
        stubLogins(Response.success(readFixture("login_token_extended.json").asBody()))

        assertEquals(FIXTURE_TOKEN, sessionManager.validToken())
    }

    @Test
    fun `keeps the token for the 24 hours EMT gives it, minus the margin`() {
        stubLogins(Response.success(readFixture("login_success.json").asBody()), loginOk("token-2"))

        sessionManager.validToken()
        timeSource += 86_339.seconds
        assertEquals(FIXTURE_TOKEN, sessionManager.validToken())

        timeSource += 2.seconds // 86 400 s lifetime minus the 60 s margin has passed
        assertEquals("token-2", sessionManager.validToken())
    }

    @Test
    fun `refreshToken logs in again when the rejected token is the current one`() {
        stubLogins(loginOk("token-1"), loginOk("token-2"))

        sessionManager.validToken()

        assertEquals("token-2", sessionManager.refreshToken(rejected = "token-1"))
        verify(exactly = 2) { authApi.login(any(), any()) }
    }

    @Test
    fun `refreshToken reuses a token that another request already renewed`() {
        stubLogins(loginOk("token-1"), loginOk("token-2"))

        sessionManager.validToken()
        sessionManager.refreshToken(rejected = "token-1")

        // A request that was still using token-1 reports it late: token-2 is already in place.
        assertEquals("token-2", sessionManager.refreshToken(rejected = "token-1"))
        verify(exactly = 2) { authApi.login(any(), any()) }
    }

    @Test
    fun `concurrent refreshes of the same rejected token log in only once`() {
        stubLogins(loginOk("token-1"), loginOk("token-2"), loginOk("token-3"))
        sessionManager.validToken()
        val start = CountDownLatch(1)
        val pool = Executors.newFixedThreadPool(4)

        val futures = List(4) { pool.submit<String> { start.await(); sessionManager.refreshToken(rejected = "token-1") } }
        start.countDown()
        val tokens = futures.map { it.get(5, TimeUnit.SECONDS) }
        pool.shutdown()

        assertEquals(List(4) { "token-2" }, tokens)
        verify(exactly = 2) { authApi.login(any(), any()) } // initial login + one refresh
    }

    @Test
    fun `login rejected by EMT (code 84 with HTTP 403) throws REJECTED`() {
        stubLogins(Response.error(403, readFixture("login_rejected.json").asBody()))

        val error = assertThrows(EmtAuthException::class.java) { sessionManager.validToken() }

        assertEquals(Reason.REJECTED, error.reason)
        assertEquals("84", error.emtCode)
    }

    @Test
    fun `success code without an access token throws REJECTED`() {
        stubLogins(Response.success("""{"code": "00", "data": []}""".asBody()))

        val error = assertThrows(EmtAuthException::class.java) { sessionManager.validToken() }

        assertEquals(Reason.REJECTED, error.reason)
    }

    @Test
    fun `unreadable login answer throws UNEXPECTED_RESPONSE`() {
        stubLogins(Response.error(502, "<html>Bad gateway</html>".asBody()))

        val error = assertThrows(EmtAuthException::class.java) { sessionManager.validToken() }

        assertEquals(Reason.UNEXPECTED_RESPONSE, error.reason)
    }

    @Test
    fun `missing credentials fail without calling EMT`() {
        val withoutCredentials = EmtSessionManager(authApi, EmtCredentials(clientId = "", passKey = ""), timeSource)

        val error = assertThrows(EmtAuthException::class.java) { withoutCredentials.validToken() }

        assertEquals(Reason.MISSING_CREDENTIALS, error.reason)
        verify(exactly = 0) { authApi.login(any(), any()) }
    }

    /** Each login returns the next response, as a fresh Retrofit call would. */
    private fun stubLogins(vararg responses: Response<ResponseBody>) {
        val calls = responses.map { response ->
            mockk<Call<ResponseBody>> { every { execute() } returns response }
        }
        every { authApi.login(any(), any()) } returnsMany calls
    }

    private fun loginOk(token: String, lifetimeSeconds: Long? = 984, code: String = "00"): Response<ResponseBody> {
        val lifetime = lifetimeSeconds?.let { """, "tokenSecExpiration": $it""" }.orEmpty()
        return Response.success("""{"code": "$code", "data": [{"accessToken": "$token"$lifetime}]}""".asBody())
    }

    private fun String.asBody(): ResponseBody = toResponseBody(JSON_MEDIA_TYPE)

    private companion object {
        const val CLIENT_ID = "test-client-id"
        const val PASS_KEY = "test-pass-key"
    }
}
