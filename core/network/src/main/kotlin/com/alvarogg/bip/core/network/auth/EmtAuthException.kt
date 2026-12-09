package com.alvarogg.bip.core.network.auth

import java.io.IOException

/**
 * The EMT session could not be opened or renewed.
 *
 * It extends [IOException] on purpose: it is thrown inside an OkHttp interceptor, and OkHttp only
 * hands IOExceptions back to the caller; any other exception would crash its dispatcher thread.
 */
class EmtAuthException(
    val reason: Reason,
    /** EMT `code` of the rejected login, when there was one. */
    val emtCode: String? = null,
    cause: Throwable? = null,
) : IOException("EMT authentication failed: $reason${emtCode?.let { " (code $it)" }.orEmpty()}", cause) {

    enum class Reason {
        /** local.properties has no EMT credentials; no call was made. */
        MISSING_CREDENTIALS,

        /** EMT refused the login, e.g. code "84" while the app is pending moderation. */
        REJECTED,

        /** The login answer could not be read as an EMT envelope. */
        UNEXPECTED_RESPONSE,
    }
}
