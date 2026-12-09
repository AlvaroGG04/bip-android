package com.alvarogg.bip.core.network.auth

/** EMT app credentials from BuildConfig. Empty when local.properties has none (e.g. on CI). */
class EmtCredentials(
    val clientId: String,
    val passKey: String,
) {
    val isConfigured: Boolean
        get() = clientId.isNotBlank() && passKey.isNotBlank()

    /** Never prints the secrets, so they cannot leak into a log by accident. */
    override fun toString(): String = "EmtCredentials(clientId=****, passKey=****, configured=$isConfigured)"
}
