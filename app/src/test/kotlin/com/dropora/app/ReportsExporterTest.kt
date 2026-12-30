package com.dropora.app

import com.dropora.app.data.DropStatus
import com.dropora.app.data.ReportsExporter
import com.dropora.app.data.SampleData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReportsExporterTest {

    @Test
    fun computeMetrics_calculatesCountsRevenueAndSuccessRate() {
        val drops = SampleData.initialDrops(1_700_000_000_000L)
        val relief = SampleData.initialReliefRequests(1_700_000_000_000L)
        val allocations = SampleData.initialAllocations(1_700_000_000_000L)

        val metrics = ReportsExporter.computeMetrics(drops, relief, allocations)

        assertEquals(drops.size, metrics.totalDrops)
        assertEquals(drops.count { it.status == DropStatus.DELIVERED }, metrics.deliveredCount)
        assertTrue(metrics.totalRevenue > 0.0)
        assertTrue(metrics.successRatePct in 0..100)
        assertEquals(allocations.sumOf { it.quantity }, metrics.totalUnitsAllocated)
        assertEquals(relief.sumOf { it.peopleAffected }, metrics.totalPeopleServed)
    }

    @Test
    fun generateCsvReport_includesHeaderAndAllTypes() {
        val csv = ReportsExporter.generateCsvReport(
            drops = SampleData.initialDrops(1_700_000_000_000L),
            reliefRequests = SampleData.initialReliefRequests(1_700_000_000_000L),
            allocations = SampleData.initialAllocations(1_700_000_000_000L)
        )

        assertTrue(csv.startsWith("Type,Code,Title/Category"))
        assertTrue(csv.contains("PARCEL,"))
        assertTrue(csv.contains("RELIEF,"))
        assertTrue(csv.contains("ALLOCATION,"))
    }

    @Test
    fun buildCsvFileName_andSummaryText_formatProperly() {
        assertEquals("Dropora_Report_RPT-20261230.csv", ReportsExporter.buildCsvFileName("RPT-20261230"))
        val metrics = ReportsExporter.computeMetrics(emptyList(), emptyList(), emptyList())
        val text = ReportsExporter.generateSummaryText("RPT-20261230", metrics)
        assertTrue(text.contains("RPT-20261230"))
        assertTrue(text.contains("Success Rate: 0%"))
    }
}
