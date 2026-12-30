package com.dropora.app

import com.dropora.app.data.RouteSheetPdfGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteSheetPdfGeneratorTest {

    @Test
    fun buildPdfFileName_sanitizesSheetIdAndAppendsPdf() {
        assertEquals(
            "Dropora_RouteSheet_SHT-20261230.pdf",
            RouteSheetPdfGenerator.buildPdfFileName("SHT-20261230")
        )
        assertEquals(
            "Dropora_RouteSheet_SHT_2026_12.pdf",
            RouteSheetPdfGenerator.buildPdfFileName("SHT 2026/12")
        )
    }

    @Test
    fun estimatePageCount_scalesWithRowCount() {
        assertEquals(1, RouteSheetPdfGenerator.estimatePageCount(stopCount = 4, allocationCount = 2))
        assertEquals(2, RouteSheetPdfGenerator.estimatePageCount(stopCount = 12, allocationCount = 6))
        assertTrue(RouteSheetPdfGenerator.estimatePageCount(stopCount = 25, allocationCount = 15) >= 2)
    }
}
