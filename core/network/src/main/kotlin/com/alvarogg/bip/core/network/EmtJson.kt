package com.alvarogg.bip.core.network

import kotlinx.serialization.json.Json

/**
 * JSON configuration for every EMT MobilityLabs call. Public so tests in other modules read EMT
 * fixtures exactly as production does.
 */
val EmtJson: Json = Json {
    // EMT responses carry many fields the app does not use (geometry, incidents...).
    ignoreUnknownKeys = true
    // A null where the DTO has a default falls back to that default instead of failing.
    coerceInputValues = true
    explicitNulls = false
    // The arrivals request needs its "Y"/"N" defaults on the wire; kotlinx skips defaults otherwise.
    encodeDefaults = true
}
