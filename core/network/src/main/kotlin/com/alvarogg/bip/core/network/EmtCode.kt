package com.alvarogg.bip.core.network

/**
 * Values of the `code` field of EMT responses. EMT reports the outcome in this field: the HTTP
 * status alone is not reliable (a rejected login answers code "84" with HTTP 403 or 405).
 * The meaning of a code depends on the endpoint: "01" means one thing on login and another on
 * data endpoints.
 *
 * Codes seen on the live API on 2026-12-11 are marked as such.
 */
object EmtCode {

    /** Operation succeeded. A first login answers it with a new token (documented, seen live). */
    const val OK = "00"

    /**
     * Login while the app already has a token: EMT answers with that same token and renews its
     * lifetime ("Token extend into control-cache"). A successful login too (seen live).
     */
    const val TOKEN_EXTENDED = "01"

    /**
     * Data endpoints: nothing matched. Stops around a point with no stop in the radius answers
     * it with HTTP 200, "NO data found" and no `data` field at all (seen live).
     */
    const val NO_DATA = "01"

    /**
     * Something was not found. Seen live with two meanings, told apart by the HTTP status:
     * - HTTP 401: the access token is not in EMT's cache ("Error, token not found in cache").
     * - HTTP 200: the stop does not exist or is disabled ("Bus Stop disabled or not exists").
     */
    const val NOT_FOUND = "80"
}
