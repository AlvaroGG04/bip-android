package com.alvarogg.bip.feature.nearby.component

import com.alvarogg.bip.core.model.Coordinates
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AreaSearchTest {

    private val cibeles = Coordinates(latitude = 40.420268, longitude = -3.692139)
    private val retiro = Coordinates(latitude = 40.4153, longitude = -3.6845)
    private val nextStreet = Coordinates(latitude = 40.4212, longitude = -3.692139)

    @Test
    fun `offered when the map moved away from the last search`() {
        assertTrue(shouldOfferAreaSearch(cameraCenter = retiro, searchCenter = cibeles, zoom = 16f))
    }

    @Test
    fun `not offered for a small move`() {
        assertFalse(shouldOfferAreaSearch(cameraCenter = nextStreet, searchCenter = cibeles, zoom = 16f))
    }

    @Test
    fun `not offered when zoomed out too far for the radius`() {
        assertFalse(shouldOfferAreaSearch(cameraCenter = retiro, searchCenter = cibeles, zoom = 13.9f))
    }
}
