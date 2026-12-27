package com.alvarogg.bip.core.data.location

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.content.Context
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.location.Location
import android.location.LocationManager
import android.os.SystemClock
import androidx.annotation.RequiresPermission
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.alvarogg.bip.core.model.Coordinates
import com.google.android.gms.location.CurrentLocationRequest
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/**
 * [DeviceLocationSource] backed by the Fused Location Provider. A thin adapter with no decisions:
 * [DeviceLocationRepository] checks the permission before asking for a fix.
 */
internal class FusedLocationSource @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val client: FusedLocationProviderClient,
) : DeviceLocationSource {

    override fun permission(): LocationPermission = when {
        isGranted(ACCESS_FINE_LOCATION) -> LocationPermission.PRECISE
        isGranted(ACCESS_COARSE_LOCATION) -> LocationPermission.APPROXIMATE
        else -> LocationPermission.NONE
    }

    override fun isLocationEnabled(): Boolean {
        val manager = context.getSystemService(LocationManager::class.java) ?: return false
        return LocationManagerCompat.isLocationEnabled(manager)
    }

    @OptIn(ExperimentalCoroutinesApi::class) // await(CancellationTokenSource)
    @RequiresPermission(anyOf = [ACCESS_COARSE_LOCATION, ACCESS_FINE_LOCATION])
    override suspend fun currentFix(accuracy: LocationAccuracy, timeoutMillis: Long): Fix? {
        val request = CurrentLocationRequest.Builder()
            .setPriority(
                when (accuracy) {
                    LocationAccuracy.BALANCED -> Priority.PRIORITY_BALANCED_POWER_ACCURACY
                    LocationAccuracy.HIGH -> Priority.PRIORITY_HIGH_ACCURACY
                },
            )
            .setMaxUpdateAgeMillis(MAX_UPDATE_AGE_MILLIS)
            .setDurationMillis(timeoutMillis)
            .build()
        // Cancelling the coroutine cancels this token, which stops the request in Play services.
        val cancellation = CancellationTokenSource()
        val location: Location? = client.getCurrentLocation(request, cancellation.token).await(cancellation)
        return location?.toFix()
    }

    @RequiresPermission(anyOf = [ACCESS_COARSE_LOCATION, ACCESS_FINE_LOCATION])
    override suspend fun lastFix(): Fix? {
        val location: Location? = client.lastLocation.await()
        return location?.toFix()
    }

    private fun isGranted(permission: String) =
        ContextCompat.checkSelfPermission(context, permission) == PERMISSION_GRANTED

    private fun Location.toFix() = Fix(
        coordinates = Coordinates(latitude = latitude, longitude = longitude),
        ageMillis = (SystemClock.elapsedRealtimeNanos() - elapsedRealtimeNanos) / NANOS_PER_MILLI,
    )

    private companion object {
        /** A fix up to a minute old is as good as a new one for stops within 500 m. */
        const val MAX_UPDATE_AGE_MILLIS = 60_000L
        const val NANOS_PER_MILLI = 1_000_000L
    }
}
