package com.alvarogg.bip.core.data.location

import com.alvarogg.bip.core.domain.repository.LocationRepository
import com.alvarogg.bip.core.model.LocationResult
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

/**
 * Finds the user in up to three steps, cheapest first:
 * 1. a balanced fix (Wi-Fi and cell towers), which most phones answer in a second or two;
 * 2. the last known fix, only if it is under two minutes old;
 * 3. a GPS fix, only with the precise permission (with the approximate one it adds nothing).
 *
 * Emulators need step 3: they simulate GPS only, so step 1 times out, and their last known fix
 * can be hours old and far away (Mountain View by default).
 *
 * Never throws: a revoked permission is [LocationResult.PermissionDenied] and any other failure
 * moves on to the next step. Cancelling the caller still cancels the request in progress.
 */
internal class DeviceLocationRepository @Inject constructor(
    private val source: DeviceLocationSource,
) : LocationRepository {

    override suspend fun getCurrentLocation(): LocationResult = try {
        locate()
    } catch (e: CancellationException) {
        throw e
    } catch (e: SecurityException) {
        // The permission was revoked while looking for the user.
        LocationResult.PermissionDenied
    } catch (e: Exception) {
        LocationResult.Unavailable
    }

    private suspend fun locate(): LocationResult {
        val permission = source.permission()
        if (permission == LocationPermission.NONE) return LocationResult.PermissionDenied
        if (!source.isLocationEnabled()) return LocationResult.Disabled

        val fix = attempt { source.currentFix(LocationAccuracy.BALANCED, BALANCED_TIMEOUT_MILLIS) }
            ?: attempt { source.lastFix() }?.takeIf { it.ageMillis in 0 until MAX_LAST_FIX_AGE_MILLIS }
            ?: if (permission == LocationPermission.PRECISE) {
                attempt { source.currentFix(LocationAccuracy.HIGH, HIGH_TIMEOUT_MILLIS) }
            } else {
                null
            }

        return fix
            ?.let { LocationResult.Found(it.coordinates, isApproximate = permission != LocationPermission.PRECISE) }
            ?: LocationResult.Unavailable
    }

    /** One step: its fix, or null when it fails. A revoked permission and a real cancellation go up. */
    private suspend fun attempt(step: suspend () -> Fix?): Fix? = try {
        step()
    } catch (e: CancellationException) {
        // Rethrows if the caller was cancelled. Otherwise only the location task was cancelled
        // on its own: a failed step, or the screen would wait for ever.
        currentCoroutineContext().ensureActive()
        null
    } catch (e: SecurityException) {
        throw e
    } catch (e: Exception) {
        // e.g. Google Play services missing or failing.
        null
    }

    internal companion object {
        const val BALANCED_TIMEOUT_MILLIS = 5_000L
        const val HIGH_TIMEOUT_MILLIS = 15_000L
        const val MAX_LAST_FIX_AGE_MILLIS = 120_000L
    }
}
