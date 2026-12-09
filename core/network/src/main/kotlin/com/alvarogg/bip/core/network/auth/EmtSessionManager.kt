package com.alvarogg.bip.core.network.auth

import com.alvarogg.bip.core.network.EmtCode
import com.alvarogg.bip.core.network.EmtJson
import com.alvarogg.bip.core.network.api.EmtAuthApi
import com.alvarogg.bip.core.network.auth.EmtAuthException.Reason
import com.alvarogg.bip.core.network.dto.EmtResponseDto
import com.alvarogg.bip.core.network.dto.LoginDataDto
import kotlinx.serialization.SerializationException
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeMark
import kotlin.time.TimeSource

/**
 * Owns the EMT access token: logs in when there is none, before it expires, and when EMT rejects
 * it. The token lives in memory only, so the app logs in once per process.
 *
 * Every method is synchronized because callers are OkHttp threads: when several requests need a
 * new token at once, only the first one logs in and the rest reuse its token.
 */
@Singleton
class EmtSessionManager @Inject constructor(
    private val authApi: EmtAuthApi,
    private val credentials: EmtCredentials,
    private val timeSource: TimeSource,
) {
    private var session: Session? = null

    /** Current token, logging in first if there is none or it is about to expire. */
    @Synchronized
    fun validToken(): String = session?.takeUnless { it.isExpiring() }?.token ?: login()

    /**
     * Token to retry with after EMT rejected [rejected]. If another request already renewed it,
     * returns the renewed token instead of logging in again.
     */
    @Synchronized
    fun refreshToken(rejected: String): String =
        session?.takeUnless { it.token == rejected || it.isExpiring() }?.token ?: login()

    private fun login(): String {
        session = null
        if (!credentials.isConfigured) throw EmtAuthException(Reason.MISSING_CREDENTIALS)

        val response = authApi.login(credentials.clientId, credentials.passKey).execute()
        val raw = (response.body() ?: response.errorBody())?.use { it.string() }.orEmpty()
        val envelope = try {
            EmtJson.decodeFromString<EmtResponseDto<LoginDataDto>>(raw)
        } catch (e: SerializationException) {
            throw EmtAuthException(Reason.UNEXPECTED_RESPONSE, cause = e)
        }

        val data = envelope.data.firstOrNull()
        val token = data?.accessToken
        if (data == null || token.isNullOrBlank() || envelope.code !in LOGIN_SUCCESS_CODES) {
            throw EmtAuthException(Reason.REJECTED, emtCode = envelope.code)
        }

        val expiresAt = data.tokenSecExpiration
            ?.takeIf { it > 0 }
            ?.let { timeSource.markNow() + it.seconds - EXPIRY_MARGIN }
        session = Session(token, expiresAt)
        return token
    }

    /** [expiresAt] is null when EMT gave no lifetime: then only a code "80" renews the token. */
    private class Session(val token: String, val expiresAt: TimeMark?) {
        fun isExpiring(): Boolean = expiresAt?.hasPassedNow() == true
    }

    internal companion object {
        /**
         * "00" is the documented success code; "01" is assumed to be one too.
         * PENDING: confirm against the live API once the MobilityLabs app is approved.
         */
        val LOGIN_SUCCESS_CODES = setOf(EmtCode.OK, EmtCode.LOGIN_OK_ASSUMED)

        /** Log in again this long before EMT's expiry, so no request races it. */
        val EXPIRY_MARGIN = 60.seconds
    }
}
