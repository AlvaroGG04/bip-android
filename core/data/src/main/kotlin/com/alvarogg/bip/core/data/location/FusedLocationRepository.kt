package com.alvarogg.bip.core.data.location

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.content.Context
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.alvarogg.bip.core.domain.repository.LocationRepository
import com.alvarogg.bip.core.model.Coordinates
import com.alvarogg.bip.core.model.LocationResult
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.tasks.await
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException

/**
 * Device position from the Fused Location Provider. Balanced accuracy (about a block) is plenty
 * for stops within 500 m and spares the battery; a fix up to a minute old is reused. If the
 * coroutine is cancelled (the screen closed), the location request is cancelled too.
 */
internal class FusedLocationRepository @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val client: FusedLocationProviderClient,
) : LocationRepository {

    override suspend fun getCurrentLocation(): LocationResult {
        val fine = ContextCompat.checkSelfPermission(context, ACCESS_FINE_LOCATION) == PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(context, ACCESS_COARSE_LOCATION) == PERMISSION_GRANTED
        if (!fine && !coarse) return LocationResult.PermissionDenied

        val manager = context.getSystemService(LocationManager::class.java)
        if (manager == null || !LocationManagerCompat.isLocationEnabled(manager)) return LocationResult.Disabled

        val request = CurrentLocationRequest.Builder()
            .setPriority(Priority.PRIORITY_BALANCED_POWER_ACCURACY)
            .setMaxUpdateAgeMillis(MAX_AGE_MILLIS)
            .setDurationMillis(TIMEOUT_MILLIS)
            .build()
        val cancellation = CancellationTokenSource()
        val location = try {
            client.getCurrentLocation(request, cancellation.token).await(cancellation)
        } catch (e: CancellationException) {
            throw e
        } catch (e: SecurityException) {
            // The permission was revoked between the check above and the request.
            return LocationResult.PermissionDenied
        } catch (e: Exception) {
            // e.g. Google Play services missing or out of date.
            null
        }

        return location
            ?.let { LocationResult.Found(Coordinates(it.latitude, it.longitude), isApproximate = !fine) }
            ?: LocationResult.Unavailable
    }

    private companion object {
        const val MAX_AGE_MILLIS = 60_000L
        const val TIMEOUT_MILLIS = 10_000L
    }
}
