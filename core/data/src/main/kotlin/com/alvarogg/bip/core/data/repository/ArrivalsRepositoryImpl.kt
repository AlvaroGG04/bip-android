package com.alvarogg.bip.core.data.repository

import com.alvarogg.bip.core.data.mapper.arrivalsRequest
import com.alvarogg.bip.core.data.mapper.toStopArrivals
import com.alvarogg.bip.core.domain.repository.ArrivalsRepository
import com.alvarogg.bip.core.model.DataError
import com.alvarogg.bip.core.model.DataResult
import com.alvarogg.bip.core.model.StopArrivals
import com.alvarogg.bip.core.network.EmtCode
import com.alvarogg.bip.core.network.api.EmtApi
import com.alvarogg.bip.core.network.dto.ArrivalsDataDto
import com.alvarogg.bip.core.network.dto.EmtResponseDto
import java.time.Clock
import java.time.LocalDate
import java.util.Locale
import javax.inject.Inject

/**
 * Arrivals from EMT MobilityLabs. A 2xx answer is decided by EMT's `code` field. A non-2xx one is
 * decided by its HTTP status in [emtCall]: 401 is a rejected token, which EMT also marks with
 * code "80", the same code it uses with HTTP 200 for a stop that does not exist.
 */
internal class ArrivalsRepositoryImpl @Inject constructor(
    private val api: EmtApi,
    private val clock: Clock,
) : ArrivalsRepository {

    override suspend fun getStopArrivals(stopId: String): DataResult<StopArrivals> = emtCall {
        val request = arrivalsRequest(date = LocalDate.now(clock), locale = Locale.getDefault())
        api.getArrivals(stopId, request).toResult()
    }

    /** Only 2xx answers get here, so code "80" is a stop that does not exist (see [EmtCode.NOT_FOUND]). */
    private fun EmtResponseDto<ArrivalsDataDto>.toResult(): DataResult<StopArrivals> = when (code) {
        EmtCode.OK -> data.firstOrNull()?.toStopArrivals()
            ?.let { DataResult.Success(it) }
            ?: DataResult.Error(DataError.SERVER, IllegalStateException("EMT code 00 without stop details"))
        EmtCode.NOT_FOUND -> DataResult.Error(DataError.NOT_FOUND)
        else -> DataResult.Error(DataError.SERVER, IllegalStateException("Unexpected EMT code $code"))
    }
}
