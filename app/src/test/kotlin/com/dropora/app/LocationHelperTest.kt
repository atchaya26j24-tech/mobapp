package com.dropora.app

import com.dropora.app.data.LocationHelper
import com.dropora.app.data.SampleData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocationHelperTest {

    @Test
    fun haversineDistanceKm_samePoint_isZero() {
        val distance = LocationHelper.haversineDistanceKm(13.0418, 80.2341, 13.0418, 80.2341)
        assertEquals(0.0, distance, 0.0001)
    }

    @Test
    fun haversineDistanceKm_tNagarToAdyar_isReasonable() {
        val tNagar = SampleData.hubs.first { it.id == "hub-1" }
        val adyar = SampleData.hubs.first { it.id == "hub-2" }
        val distance = LocationHelper.haversineDistanceKm(
            tNagar.latitude,
            tNagar.longitude,
            adyar.latitude,
            adyar.longitude
        )
        assertTrue("Expected ~4.6 km, got $distance", distance in 3.5..6.0)
    }

    @Test
    fun formatCoordinates_formatsWithCardinalDirections() {
        assertEquals("13.0418° N, 80.2341° E", LocationHelper.formatCoordinates(13.0418, 80.2341))
        assertEquals("33.8688° S, 151.2093° E", LocationHelper.formatCoordinates(-33.8688, 151.2093))
    }

    @Test
    fun buildDirectionsUrl_containsOriginAndDestination() {
        val url = LocationHelper.buildDirectionsUrl(13.0418, 80.2341, 13.0067, 80.2565)
        assertTrue(url.contains("origin=13.0418,80.2341"))
        assertTrue(url.contains("destination=13.0067,80.2565"))
        assertTrue(url.contains("google.com/maps/dir"))
    }
}
