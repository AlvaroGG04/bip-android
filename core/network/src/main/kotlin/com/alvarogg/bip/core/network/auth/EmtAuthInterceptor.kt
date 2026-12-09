package com.alvarogg.bip.core.network.auth

import com.alvarogg.bip.core.network.EmtCode
import com.alvarogg.bip.core.network.EmtJson
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import javax.inject.Inject

/**
 * Adds the EMT `accessToken` header and renews the token when EMT rejects it.
 *
 * EMT reports a bad token in the JSON body (code "80"), not with HTTP 401, which is why this is
 * an interceptor and not an OkHttp `Authenticator` (those only run on 401/407).
 */
class EmtAuthInterceptor @Inject constructor(
    private val sessionManager: EmtSessionManager,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val token = sessionManager.validToken()
        val response = chain.proceed(chain.request().withToken(token))
        if (response.emtCode() != EmtCode.TOKEN_NOT_FOUND) return response

        response.close()
        val freshToken = sessionManager.refreshToken(rejected = token)
        // Retry once only: a second "80" goes back to the caller, which reports it as unauthorized.
        return chain.proceed(chain.request().withToken(freshToken))
    }

    private fun Request.withToken(token: String): Request =
        newBuilder().header(ACCESS_TOKEN_HEADER, token).build()

    /** Reads `code` without consuming the body; null when the body is not an EMT envelope. */
    private fun Response.emtCode(): String? = try {
        val element = EmtJson.parseToJsonElement(peekBody(PEEK_LIMIT_BYTES).string())
        (element as? JsonObject)?.get("code")?.jsonPrimitive?.contentOrNull
    } catch (e: IllegalArgumentException) {
        // Not JSON, or cut at the peek limit. A "token not found" answer is always small.
        null
    }

    internal companion object {
        const val ACCESS_TOKEN_HEADER = "accessToken"
        const val PEEK_LIMIT_BYTES = 64L * 1024
    }
}
