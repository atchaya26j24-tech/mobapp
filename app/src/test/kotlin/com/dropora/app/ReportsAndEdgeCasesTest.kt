package com.dropora.app

import com.dropora.app.data.DeliverySpeed
import com.dropora.app.data.DropFilter
import com.dropora.app.data.DropItem
import com.dropora.app.data.DropSort
import com.dropora.app.data.DropStatus
import com.dropora.app.data.LiveTrackingEngine
import com.dropora.app.data.PackageSize
import com.dropora.app.data.ReportsExporter
import com.dropora.app.data.RouteOptimizer
import com.dropora.app.data.RouteStop
import com.dropora.app.data.SampleData
import com.dropora.app.data.StopType
import com.dropora.app.ui.viewmodel.DroporaUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportsAndEdgeCasesTest {

    @Test
    fun reportsExporterHandlesEmptyAndAllActiveLists() {
        val empty = ReportsExporter.computeMetrics(emptyList(), emptyList(), emptyList())
        assertEquals(0, empty.totalDrops)
        assertEquals(0, empty.successRatePct)
        assertEquals(0.0, empty.totalRevenue, 0.001)
        assertEquals(0.0, empty.averageFare, 0.001)

        val activeOnly = listOf(
            DropItem(
                id = "d-1",
                trackingCode = "DRP-AAA111",
                title = "Books, \"Fragile\"\r\nSet",
                senderName = "A",
                recipientName = "B",
                recipientPhone = "123",
                pickupAddress = "X",
                dropAddress = "Y",
                size = PackageSize.SMALL,
                weightKg = 1f,
                speed = DeliverySpeed.EXPRESS,
                isFragile = true,
                isInsured = false,
                fareUsd = 12.50,
                status = DropStatus.IN_TRANSIT,
                etaText = "Today",
                createdAtMillis = 100L,
                events = emptyList()
            )
        )
        val activeMetrics = ReportsExporter.computeMetrics(activeOnly, emptyList(), emptyList())
        assertEquals(100, activeMetrics.successRatePct)
        assertEquals(12.50, activeMetrics.totalRevenue, 0.001)

        val csv = ReportsExporter.generateCsvReport(activeOnly, emptyList(), emptyList())
        val lines = csv.lines()
        assertEquals(2, lines.size) // CRLF in title must not split CSV row
        assertTrue(lines[1].contains("\"Books, \"\"Fragile\"\" Set\""))
    }

    @Test
    fun uiStateFiltersSortsAndExcludesCancelledFromSpend() {
        val sample = SampleData.initialDrops()
        val state = DroporaUiState(
            drops = sample,
            hubs = SampleData.hubs,
            reliefResources = SampleData.initialReliefResources,
            selectedFilter = DropFilter.DELIVERED,
            selectedSort = DropSort.HIGHEST_FARE
        )

        val expectedSpend = sample.filter { it.status != DropStatus.CANCELLED }.sumOf { it.fareUsd }
        assertEquals(expectedSpend, state.totalSpent, 0.001)
        assertTrue(state.filteredDrops.all { it.status == DropStatus.DELIVERED })

        val sortedByFare = state.copy(selectedFilter = DropFilter.ALL).filteredDrops
        for (i in 0 until sortedByFare.lastIndex) {
            assertTrue(sortedByFare[i].fareUsd >= sortedByFare[i + 1].fareUsd)
        }
    }

    @Test
    fun liveTrackingClampsProgressAndHandlesDeliveredState() {
        val start = LiveTrackingEngine.computeTelemetry(13.0, 80.2, 13.1, 80.3, -0.5f)
        assertEquals(13.0, start.currentLat, 0.0001)
        assertEquals(DropStatus.PLACED, start.suggestedStatus)

        val done = LiveTrackingEngine.computeTelemetry(13.0, 80.2, 13.1, 80.3, 1.5f)
        assertEquals(13.1, done.currentLat, 0.0001)
        assertEquals(0, done.etaMinutes)
        assertEquals(0, done.speedKmh)
        assertEquals(DropStatus.DELIVERED, done.suggestedStatus)
    }

    @Test
    fun routeOptimizerHandlesSmallListsAndPreservesOrigin() {
        assertTrue(RouteOptimizer.optimizeOrder(emptyList()).isEmpty())

        val single = listOf(RouteStop("1", "Hub A", "Addr A", 13.04, 80.23, StopType.PICKUP))
        assertEquals(single, RouteOptimizer.optimizeOrder(single))
        assertEquals(0.0, RouteOptimizer.calculateSummary(single).totalDistanceKm, 0.001)

        val stops = RouteOptimizer.defaultRouteStops()
        val optimized = RouteOptimizer.optimizeOrder(stops, keepOriginFixed = true)
        assertEquals(stops.first().id, optimized.first().id)
        assertEquals(stops.size, optimized.size)
    }
}
