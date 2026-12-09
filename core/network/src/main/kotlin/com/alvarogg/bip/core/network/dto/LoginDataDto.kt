package com.alvarogg.bip.core.network.dto

import kotlinx.serialization.Serializable

/** The part of a login response (`data[0]`) the app needs. */
@Serializable
data class LoginDataDto(
    val accessToken: String? = null,
    /** Seconds until the token expires; EMT extends it on every call. */
    val tokenSecExpiration: Long? = null,
)
