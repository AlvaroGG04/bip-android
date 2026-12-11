package com.alvarogg.bip.core.data.location

import com.alvarogg.bip.core.data.location.DeviceLocationRepository.Companion.BALANCED_TIMEOUT_MILLIS
import com.alvarogg.bip.core.data.location.DeviceLocationRepository.Companion.HIGH_TIMEOUT_MILLIS
import com.alvarogg.bip.core.model.Coordinates
import com.alvarogg.bip.core.model.LocationResult
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.coroutines.cancellation.CancellationException

@OptIn(ExperimentalCoroutinesApi::class) // runCurrent
class DeviceLocationRepositoryTest {

    private val cibeles = Coordinates(latitude = 40.420268, longitude = -3.692139)
    private val puertaDelSol = Coordinates(latitude = 40.416775, longitude = -3.703790)
    private val mountainView = Coordinates(latitude = 37.421998, longitude = -122.084)

    private val source = FakeLocationSource()
    private val repository = DeviceLocationRepository(source)

    @Test
    fun `a balanced fix is used right away`() = runTest {
        source.balanced = { Fix(cibeles, ageMillis = 0) }

        assertEquals(LocationResult.Found(cibeles, isApproximate = false), repository.getCurrentLocation())
        assertEquals(listOf(BALANCED_STEP), source.calls)
    }

    @Test
    fun `without a balanced fix, a last fix 90 seconds old is used and GPS stays off`() = runTest {
        source.last = { Fix(puertaDelSol, ageMillis = 90_000) }

        assertEquals(LocationResult.Found(puertaDelSol, isApproximate = false), repository.getCurrentLocation())
        assertEquals(listOf(BALANCED_STEP, LAST_STEP), source.calls)
    }

    @Test
    fun `a last fix three minutes old is ignored and GPS is used with the precise permission`() = runTest {
        source.last = { Fix(puertaDelSol, ageMillis = 180_000) }
        source.high = { Fix(cibeles, ageMillis = 0) }

        assertEquals(LocationResult.Found(cibeles, isApproximate = false), repository.getCurrentLocation())
        assertEquals(listOf(BALANCED_STEP, LAST_STEP, HIGH_STEP), source.calls)
    }

    @Test
    fun `the emulator case - a last fix in Mountain View from hours ago is never used`() = runTest {
        source.last = { Fix(mountainView, ageMillis = 7 * 60 * 60 * 1000L) }
        source.high = { Fix(cibeles, ageMillis = 0) }

        assertEquals(LocationResult.Found(cibeles, isApproximate = false), repository.getCurrentLocation())
    }

    @Test
    fun `a last fix counts as recent up to just under two minutes`() = runTest {
        source.last = { Fix(puertaDelSol, ageMillis = 119_999) }
        assertEquals(LocationResult.Found(puertaDelSol, isApproximate = false), repository.getCurrentLocation())

        source.last = { Fix(puertaDelSol, ageMillis = 120_000) }
        assertEquals(LocationResult.Unavailable, repository.getCurrentLocation())
    }

    @Test
    fun `a last fix with a negative age is not trusted`() = runTest {
        // A fix "from the future" can only come from a clock problem: treat it as unknown age.
        source.last = { Fix(puertaDelSol, ageMillis = -1) }
        source.high = { Fix(cibeles, ageMillis = 0) }
        assertEquals(LocationResult.Found(cibeles, isApproximate = false), repository.getCurrentLocation())

        source.high = { null }
        assertEquals(LocationResult.Unavailable, repository.getCurrentLocation())
    }

    @Test
    fun `with the approximate permission GPS is not tried`() = runTest {
        source.permission = LocationPermission.APPROXIMATE
        source.last = { Fix(puertaDelSol, ageMillis = 180_000) }
        source.high = { Fix(cibeles, ageMillis = 0) }

        assertEquals(LocationResult.Unavailable, repository.getCurrentLocation())
        assertEquals(listOf(BALANCED_STEP, LAST_STEP), source.calls)
    }

    @Test
    fun `a fix found with the approximate permission is flagged as approximate`() = runTest {
        source.permission = LocationPermission.APPROXIMATE
        source.balanced = { Fix(cibeles, ageMillis = 0) }

        assertEquals(LocationResult.Found(cibeles, isApproximate = true), repository.getCurrentLocation())
    }

    @Test
    fun `nothing found in any step is Unavailable`() = runTest {
        assertEquals(LocationResult.Unavailable, repository.getCurrentLocation())
        assertEquals(listOf(BALANCED_STEP, LAST_STEP, HIGH_STEP), source.calls)
    }

    @Test
    fun `without the permission it asks for no fix`() = runTest {
        source.permission = LocationPermission.NONE

        assertEquals(LocationResult.PermissionDenied, repository.getCurrentLocation())
        assertEquals(emptyList<String>(), source.calls)
    }

    @Test
    fun `with location turned off it asks for no fix`() = runTest {
        source.enabled = false

        assertEquals(LocationResult.Disabled, repository.getCurrentLocation())
        assertEquals(emptyList<String>(), source.calls)
    }

    @Test
    fun `a permission revoked during the fallback is PermissionDenied`() = runTest {
        source.last = { throw SecurityException("location permission revoked") }
        assertEquals(LocationResult.PermissionDenied, repository.getCurrentLocation())

        source.last = { null }
        source.high = { throw SecurityException("location permission revoked") }
        assertEquals(LocationResult.PermissionDenied, repository.getCurrentLocation())
    }

    @Test
    fun `a failing step falls through to the next one, and failures never escape`() = runTest {
        // Stands for the ApiException Play services throws when it is missing or failing.
        source.balanced = { throw IllegalStateException("Play services unavailable") }
        source.last = { Fix(puertaDelSol, ageMillis = 1_000) }
        assertEquals(LocationResult.Found(puertaDelSol, isApproximate = false), repository.getCurrentLocation())

        source.last = { throw IllegalStateException("Play services unavailable") }
        source.high = { throw IllegalStateException("Play services unavailable") }
        assertEquals(LocationResult.Unavailable, repository.getCurrentLocation())
    }

    @Test
    fun `cancelling the caller while waiting cancels the location request`() = runTest {
        var requestCancelled = false
        source.balanced = {
            try {
                awaitCancellation()
            } finally {
                requestCancelled = true
            }
        }
        var result: LocationResult? = null

        val caller = launch { result = repository.getCurrentLocation() }
        runCurrent()
        caller.cancel()
        runCurrent()

        assertTrue(requestCancelled)
        assertTrue(caller.isCancelled)
        assertNull(result)
        assertEquals(listOf(BALANCED_STEP), source.calls) // no fallback after a cancellation
    }

    @Test
    fun `a location task cancelled on its own counts as a failed step`() = runTest {
        source.balanced = { throw CancellationException("location task cancelled") }
        source.last = { Fix(puertaDelSol, ageMillis = 1_000) }

        assertEquals(LocationResult.Found(puertaDelSol, isApproximate = false), repository.getCurrentLocation())
    }

    private class FakeLocationSource : DeviceLocationSource {
        var permission = LocationPermission.PRECISE
        var enabled = true
        var balanced: suspend () -> Fix? = { null }
        var last: suspend () -> Fix? = { null }
        var high: suspend () -> Fix? = { null }
        val calls = mutableListOf<String>()

        override fun permission() = permission

        override fun isLocationEnabled() = enabled

        override suspend fun currentFix(accuracy: LocationAccuracy, timeoutMillis: Long): Fix? {
            calls += "$accuracy/$timeoutMillis"
            return when (accuracy) {
                LocationAccuracy.BALANCED -> balanced()
                LocationAccuracy.HIGH -> high()
            }
        }

        override suspend fun lastFix(): Fix? {
            calls += LAST_STEP
            return last()
        }
    }

    private companion object {
        const val BALANCED_STEP = "BALANCED/$BALANCED_TIMEOUT_MILLIS"
        const val HIGH_STEP = "HIGH/$HIGH_TIMEOUT_MILLIS"
        const val LAST_STEP = "last"
    }
}
