package com.dropora.app

import com.dropora.app.data.DropStatus
import com.dropora.app.data.LiveTrackingEngine
import com.dropora.app.data.SampleData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveTrackingEngineTest {

    @Test
    fun interpolateLatLng_returnsEndpointsAndMidpoint() {
        val start = LiveTrackingEngine.interpolateLatLng(10.0, 20.0, 20.0, 30.0, 0f)
        val mid = LiveTrackingEngine.interpolateLatLng(10.0, 20.0, 20.0, 30.0, 0.5f)
        val end = LiveTrackingEngine.interpolateLatLng(10.0, 20.0, 20.0, 30.0, 1f)

        assertEquals(10.0, start.first, 0.0001)
        assertEquals(15.0, mid.first, 0.0001)
        assertEquals(25.0, mid.second, 0.0001)
        assertEquals(20.0, end.first, 0.0001)
    }

    @Test
    fun milestoneForProgress_mapsToExpectedStatuses() {
        assertEquals(DropStatus.PLACED, LiveTrackingEngine.milestoneForProgress(0.05f))
        assertEquals(DropStatus.PICKED_UP, LiveTrackingEngine.milestoneForProgress(0.25f))
        assertEquals(DropStatus.IN_TRANSIT, LiveTrackingEngine.milestoneForProgress(0.55f))
        assertEquals(DropStatus.OUT_FOR_DELIVERY, LiveTrackingEngine.milestoneForProgress(0.80f))
        assertEquals(DropStatus.DELIVERED, LiveTrackingEngine.milestoneForProgress(1.0f))
    }

    @Test
    fun computeTelemetry_reducesRemainingDistanceAndEtaAtCompletion() {
        val mid = LiveTrackingEngine.computeTelemetry(13.0418, 80.2341, 13.0067, 80.2565, 0.5f)
        val done = LiveTrackingEngine.computeTelemetry(13.0418, 80.2341, 13.0067, 80.2565, 1.0f)

        assertTrue(mid.remainingKm > 0.0)
        assertTrue(mid.etaMinutes > 0)
        assertEquals(0, done.etaMinutes)
        assertEquals(0, done.speedKmh)
        assertEquals(DropStatus.DELIVERED, done.suggestedStatus)
    }

    @Test
    fun resolveCoordinatesForAddress_matchesKnownHub() {
        val coords = LiveTrackingEngine.resolveCoordinatesForAddress(
            address = "88 Sardar Patel Rd, Adyar, Chennai",
            hubs = SampleData.hubs,
            fallbackLat = 0.0,
            fallbackLng = 0.0
        )
        assertEquals(13.0067, coords.first, 0.0001)
        assertEquals(80.2565, coords.second, 0.0001)
    }
}
