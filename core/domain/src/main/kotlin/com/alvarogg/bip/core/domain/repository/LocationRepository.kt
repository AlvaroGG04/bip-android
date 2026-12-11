package com.alvarogg.bip.core.domain.repository

import com.alvarogg.bip.core.model.LocationResult

/**
 * Where the user is. Asking for the permission is the UI's job: this only reads the position,
 * and answers [LocationResult.PermissionDenied] instead of failing when it is missing.
 */
interface LocationRepository {

    /** A fresh or recent position of the device; never throws. */
    suspend fun getCurrentLocation(): LocationResult
}
