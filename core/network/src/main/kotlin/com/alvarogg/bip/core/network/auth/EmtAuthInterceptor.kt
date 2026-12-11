package com.alvarogg.bip.core.network.auth

import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import java.net.HttpURLConnection.HTTP_UNAUTHORIZED
import javax.inject.Inject

/**
 * Adds the EMT `accessToken` header and renews the token when EMT rejects it.
 *
 * EMT rejects a token that is not in its cache with HTTP 401 and code "80" (seen live). The HTTP
 * status is what marks a token problem: EMT also answers code "80", with HTTP 200, for a stop
 * that does not exist, and logging in again would not fix that.
 */
class EmtAuthInterceptor @Inject constructor(
    private val sessionManager: EmtSessionManager,
) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val token = sessionManager.validToken()
        val response = chain.proceed(chain.request().withToken(token))
        if (response.code != HTTP_UNAUTHORIZED) return response

        response.close()
        val freshToken = sessionManager.refreshToken(rejected = token)
        // Retry once only: a second 401 goes back to the caller, which reports it as unauthorized.
        return chain.proceed(chain.request().withToken(freshToken))
    }

    private fun Request.withToken(token: String): Request =
        newBuilder().header(ACCESS_TOKEN_HEADER, token).build()

    internal companion object {
        const val ACCESS_TOKEN_HEADER = "accessToken"
    }
}
