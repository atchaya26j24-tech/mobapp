package com.dropora.app

import com.dropora.app.data.DeliverySpeed
import com.dropora.app.data.DropStatus
import com.dropora.app.data.FareCalculator
import com.dropora.app.data.PackageSize
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class FareCalculatorTest {

    @Test
    fun calculate_standardWithoutAddons_computesExpectedTotal() {
        val result = FareCalculator.calculate(
            size = PackageSize.MEDIUM,
            weightKg = 2.0f,
            speed = DeliverySpeed.STANDARD,
            isFragile = false,
            isInsured = false
        )
        assertEquals(8.99, result.baseSizeFee, 0.001)
        assertEquals(1.80, result.weightFee, 0.001)
        assertEquals(0.0, result.speedAdjustment, 0.001)
        assertEquals(10.79, result.total, 0.001)
    }

    @Test
    fun calculate_expressWithFragileAndInsurance_appliesMultiplierAndAddons() {
        val standard = FareCalculator.calculate(
            size = PackageSize.SMALL,
            weightKg = 1.0f,
            speed = DeliverySpeed.STANDARD,
            isFragile = false,
            isInsured = false
        )
        val express = FareCalculator.calculate(
            size = PackageSize.SMALL,
            weightKg = 1.0f,
            speed = DeliverySpeed.EXPRESS,
            isFragile = true,
            isInsured = true
        )
        assertTrue(express.total > standard.total)
        assertEquals(FareCalculator.FRAGILE_FEE, express.fragileFee, 0.001)
        assertEquals(FareCalculator.INSURANCE_FEE, express.insuranceFee, 0.001)
        assertTrue(express.speedAdjustment > 0.0)
    }

    @Test
    fun generateTrackingCode_matchesDroporaFormat() {
        val code = FareCalculator.generateTrackingCode(Random(42))
        assertTrue("Expected DRP-XXXXXX format, got $code", code.matches(Regex("^DRP-[A-Z2-9]{6}$")))
    }

    @Test
    fun generateReliefCode_matchesReliefFormat() {
        val code = FareCalculator.generateReliefCode(Random(7))
        assertTrue("Expected RLF-XXXXXX format, got $code", code.matches(Regex("^RLF-[A-Z2-9]{6}$")))
    }

    @Test
    fun generateAllocationCode_matchesAllocationFormat() {
        val code = FareCalculator.generateAllocationCode(Random(11))
        assertTrue("Expected ALC-XXXXXX format, got $code", code.matches(Regex("^ALC-[A-Z2-9]{6}$")))
    }

    @Test
    fun dropStatus_progressesInExpectedOrder() {
        assertEquals(DropStatus.PICKED_UP, DropStatus.PLACED.nextStatus())
        assertEquals(DropStatus.IN_TRANSIT, DropStatus.PICKED_UP.nextStatus())
        assertEquals(DropStatus.OUT_FOR_DELIVERY, DropStatus.IN_TRANSIT.nextStatus())
        assertEquals(DropStatus.DELIVERED, DropStatus.OUT_FOR_DELIVERY.nextStatus())
        assertNull(DropStatus.DELIVERED.nextStatus())
        assertNull(DropStatus.CANCELLED.nextStatus())
    }
}
