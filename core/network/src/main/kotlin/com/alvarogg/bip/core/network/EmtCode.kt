package com.alvarogg.bip.core.network

/**
 * Values of the `code` field of EMT responses. EMT reports the outcome in this field, not in the
 * HTTP status: errors arrive as HTTP 200, 403 or 405 alike.
 */
object EmtCode {

    /** Operation succeeded (documented). */
    const val OK = "00"

    /**
     * Assumed to be a successful login as well (e.g. an existing session).
     * PENDING: confirm against the live API once the MobilityLabs app is approved.
     */
    const val LOGIN_OK_ASSUMED = "01"

    /** The access token is not valid ("Token not found", documented on the whoami endpoint). */
    const val TOKEN_NOT_FOUND = "80"
}
