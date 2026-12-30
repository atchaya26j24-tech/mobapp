package com.dropora.app

import com.dropora.app.data.RouteOptimizer
import com.dropora.app.data.RouteSheetFormatter
import com.dropora.app.data.SampleData
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteSheetFormatterTest {

    @Test
    fun generateSheetId_startsWithShtPrefix() {
        val sheetId = RouteSheetFormatter.generateSheetId(1_700_000_000_000L)
        assertTrue("Expected SHT-YYYYMMDD format, got $sheetId", sheetId.matches(Regex("^SHT-\\d{8}$")))
    }

    @Test
    fun generateManifestText_includesCourierCargoStopsAndSignature() {
        val stops = RouteOptimizer.defaultRouteStops()
        val allocations = SampleData.initialAllocations(1_700_000_000_000L)
        val manifest = RouteSheetFormatter.generateManifestText(
            sheetId = "SHT-20261230",
            courierName = "Priya S.",
            vehicle = "EV Scooter",
            stops = stops,
            allocations = allocations,
            loadedAllocationIds = setOf(allocations.first().id),
            notes = "Keep water cans secure",
            signedBy = "Atchaya Govind"
        )

        assertTrue(manifest.contains("DROPORA SMART RELIEF DELIVERY ROUTE SHEET"))
        assertTrue(manifest.contains("SHT-20261230"))
        assertTrue(manifest.contains("Priya S. (EV Scooter)"))
        assertTrue(manifest.contains("[LOADED]"))
        assertTrue(manifest.contains("Keep water cans secure"))
        assertTrue(manifest.contains("Signed / Verified by: Atchaya Govind"))
    }
}
