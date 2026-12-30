package com.dropora.app

import com.dropora.app.data.RouteOptimizer
import com.dropora.app.data.RouteStop
import com.dropora.app.data.StopType
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteOptimizerTest {

    @Test
    fun optimizeOrder_keepsOriginFixedAndReducesOrMatchesDistance() {
        // Deliberately zig-zagged route across Chennai
        val unoptimized = listOf(
            RouteStop("1", "T. Nagar", "A", 13.0418, 80.2341, StopType.PICKUP),
            RouteStop("2", "OMR Far South", "B", 12.9716, 80.2432, StopType.PARCEL_DROP),
            RouteStop("3", "Saidapet Nearby", "C", 13.0213, 80.2231, StopType.RELIEF_DROP),
            RouteStop("4", "Adyar Mid", "D", 13.0067, 80.2565, StopType.HUB)
        )
        val beforeKm = RouteOptimizer.calculateSummary(unoptimized).totalDistanceKm
        val optimized = RouteOptimizer.optimizeOrder(unoptimized, keepOriginFixed = true)
        val afterKm = RouteOptimizer.calculateSummary(optimized).totalDistanceKm

        assertEquals("1", optimized.first().id)
        assertEquals(unoptimized.size, optimized.size)
        assertTrue("Expected optimized ($afterKm) <= original ($beforeKm)", afterKm <= beforeKm)
    }

    @Test
    fun calculateSummary_computesLegsAndPositiveMinutes() {
        val stops = RouteOptimizer.defaultRouteStops()
        val summary = RouteOptimizer.calculateSummary(stops)

        assertEquals(stops.size - 1, summary.legsDistanceKm.size)
        assertTrue(summary.totalDistanceKm > 0.0)
        assertTrue(summary.estimatedMinutes > 0)
    }

    @Test
    fun buildGoogleMapsMultiStopUrl_includesOriginDestinationAndWaypoints() {
        val stops = RouteOptimizer.defaultRouteStops()
        val url = RouteOptimizer.buildGoogleMapsMultiStopUrl(stops)

        assertTrue(url.contains("origin="))
        assertTrue(url.contains("destination="))
        assertTrue(url.contains("waypoints="))
        assertTrue(url.contains("travelmode=driving"))
    }

    @Test
    fun routeStops_roundTripJsonSerialization() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val initial = RouteOptimizer.defaultRouteStops()
        val encoded = json.encodeToString(initial)
        val decoded = json.decodeFromString<List<RouteStop>>(encoded)

        assertEquals(initial.size, decoded.size)
        assertEquals(initial.first().label, decoded.first().label)
    }
}
