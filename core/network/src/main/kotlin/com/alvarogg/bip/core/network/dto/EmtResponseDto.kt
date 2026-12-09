package com.alvarogg.bip.core.network.dto

import com.alvarogg.bip.core.network.EmtCode
import com.alvarogg.bip.core.network.serialization.EmtLenientStringSerializer
import kotlinx.serialization.Serializable

/**
 * Envelope shared by every EMT MobilityLabs response. The outcome is in [code] (see [EmtCode]),
 * not in the HTTP status.
 */
@Serializable
data class EmtResponseDto<T>(
    @Serializable(with = EmtLenientStringSerializer::class)
    val code: String,
    val description: String? = null,
    val datetime: String? = null,
    val data: List<T> = emptyList(),
)
