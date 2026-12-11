package com.alvarogg.bip.core.network.dto

import com.alvarogg.bip.core.network.EmtCode
import com.alvarogg.bip.core.network.serialization.EmtLenientStringSerializer
import kotlinx.serialization.Serializable

/**
 * Envelope shared by every EMT MobilityLabs response. The outcome is in [code] (see [EmtCode]).
 *
 * EMT's `description` is left out on purpose: it is sometimes a text and sometimes a list of
 * translations (`[{"ES": "..."}, {"EN": "..."}]`, seen live), and the app shows its own messages.
 */
@Serializable
data class EmtResponseDto<T>(
    @Serializable(with = EmtLenientStringSerializer::class)
    val code: String,
    val datetime: String? = null,
    val data: List<T> = emptyList(),
)
