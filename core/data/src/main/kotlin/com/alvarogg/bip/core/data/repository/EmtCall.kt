package com.alvarogg.bip.core.data.repository

import com.alvarogg.bip.core.model.DataError
import com.alvarogg.bip.core.model.DataResult
import com.alvarogg.bip.core.network.auth.EmtAuthException
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.net.HttpURLConnection.HTTP_UNAUTHORIZED
import kotlin.coroutines.cancellation.CancellationException

/**
 * Runs an EMT call and turns whatever it throws into a [DataError] the UI can explain. [block]
 * decides 2xx answers by EMT's `code`; this decides the failures. Cancellation is rethrown.
 */
internal suspend fun <T> emtCall(block: suspend () -> DataResult<T>): DataResult<T> = try {
    block()
} catch (e: CancellationException) {
    throw e
} catch (e: EmtAuthException) {
    // Login failed: missing or rejected credentials, or an unreadable login answer.
    DataResult.Error(DataError.UNAUTHORIZED, e)
} catch (e: IOException) {
    DataResult.Error(DataError.NETWORK, e)
} catch (e: HttpException) {
    // EMT rejects a token with HTTP 401 (code "80"). Getting it here means the interceptor
    // already logged in again and EMT still rejects the new token.
    val error = if (e.code() == HTTP_UNAUTHORIZED) DataError.UNAUTHORIZED else DataError.SERVER
    DataResult.Error(error, e)
} catch (e: SerializationException) {
    DataResult.Error(DataError.SERVER, e)
} catch (e: Exception) {
    DataResult.Error(DataError.UNKNOWN, e)
}
