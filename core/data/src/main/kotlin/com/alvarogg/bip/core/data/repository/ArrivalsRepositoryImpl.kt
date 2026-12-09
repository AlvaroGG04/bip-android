package com.alvarogg.bip.core.data.repository

import com.alvarogg.bip.core.data.mapper.arrivalsRequest
import com.alvarogg.bip.core.data.mapper.toStopArrivals
import com.alvarogg.bip.core.domain.repository.ArrivalsRepository
import com.alvarogg.bip.core.model.DataError
import com.alvarogg.bip.core.model.DataResult
import com.alvarogg.bip.core.model.StopArrivals
import com.alvarogg.bip.core.network.EmtCode
import com.alvarogg.bip.core.network.api.EmtApi
import com.alvarogg.bip.core.network.auth.EmtAuthException
import com.alvarogg.bip.core.network.dto.ArrivalsDataDto
import com.alvarogg.bip.core.network.dto.EmtResponseDto
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.IOException
import java.time.Clock
import java.time.LocalDate
import java.util.Locale
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

/** Arrivals from EMT MobilityLabs. Decides by EMT's `code` field, never by the HTTP status. */
internal class ArrivalsRepositoryImpl @Inject constructor(
    private val api: EmtApi,
    private val clock: Clock,
) : ArrivalsRepository {

    override suspend fun getStopArrivals(stopId: String): DataResult<StopArrivals> = try {
        val request = arrivalsRequest(date = LocalDate.now(clock), locale = Locale.getDefault())
        api.getArrivals(stopId, request).toResult()
    } catch (e: CancellationException) {
        throw e
    } catch (e: EmtAuthException) {
        DataResult.Error(DataError.UNAUTHORIZED, e)
    } catch (e: IOException) {
        DataResult.Error(DataError.NETWORK, e)
    } catch (e: HttpException) {
        // PENDING: if EMT sends code "80" with a non-2xx status, Retrofit throws here before the
        // code is read, so this returns SERVER instead of UNAUTHORIZED. The interceptor still
        // renews the token on that "80" (it reads the body whatever the status). Verify which
        // HTTP status EMT uses with code "80" against the live API.
        DataResult.Error(DataError.SERVER, e)
    } catch (e: SerializationException) {
        DataResult.Error(DataError.SERVER, e)
    } catch (e: Exception) {
        DataResult.Error(DataError.UNKNOWN, e)
    }

    private fun EmtResponseDto<ArrivalsDataDto>.toResult(): DataResult<StopArrivals> = when (code) {
        EmtCode.OK -> data.firstOrNull()?.toStopArrivals()
            ?.let { DataResult.Success(it) }
            // ASSUMPTION (unverified): EMT answers an unknown stop with "00" and no stop details.
            // Confirm against the live API once the MobilityLabs app is approved.
            ?: DataResult.Error(DataError.NOT_FOUND)
        // The interceptor already renewed the token once and EMT still rejects it.
        EmtCode.TOKEN_NOT_FOUND -> DataResult.Error(DataError.UNAUTHORIZED)
        else -> DataResult.Error(DataError.SERVER, IllegalStateException("Unexpected EMT code $code"))
    }
}
