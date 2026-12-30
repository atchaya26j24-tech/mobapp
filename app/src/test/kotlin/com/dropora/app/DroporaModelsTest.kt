package com.dropora.app

import com.dropora.app.data.AllocationStatus
import com.dropora.app.data.AppSettings
import com.dropora.app.data.DropItem
import com.dropora.app.data.MaterialAllocation
import com.dropora.app.data.ReliefRequest
import com.dropora.app.data.ReliefResource
import com.dropora.app.data.ReliefStatus
import com.dropora.app.data.SampleData
import com.dropora.app.data.StockLevel
import com.dropora.app.data.ThemeMode
import com.dropora.app.data.UserRole
import com.dropora.app.data.VolunteerProfile
import com.dropora.app.data.VolunteerStatus
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DroporaModelsTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun sampleDrops_roundTripSerializeCorrectly() {
        val initial = SampleData.initialDrops(nowMillis = 1_700_000_000_000L)
        val encoded = json.encodeToString(initial)
        val decoded = json.decodeFromString<List<DropItem>>(encoded)

        assertEquals(initial.size, decoded.size)
        assertEquals(initial.first().trackingCode, decoded.first().trackingCode)
        assertEquals(initial.first().events.size, decoded.first().events.size)
        assertEquals("Priya S.", decoded.first().assignedVolunteer)
    }

    @Test
    fun appSettings_roundTripSerializeCorrectly() {
        val settings = AppSettings(
            userName = "Dropora Tester",
            bio = "Shipping weekly packages",
            city = "Bengaluru",
            memberSince = "Jan 2026",
            avatarColorIndex = 2,
            role = UserRole.VOLUNTEER,
            themeMode = ThemeMode.DARK,
            notificationsEnabled = false,
            hasSeenWelcome = true,
            isLoggedIn = true,
            rememberMe = false
        )
        val encoded = json.encodeToString(settings)
        val decoded = json.decodeFromString<AppSettings>(encoded)

        assertEquals(settings, decoded)
        assertEquals(false, AppSettings().hasSeenWelcome)
        assertEquals(false, AppSettings().isLoggedIn)
        assertEquals(0, AppSettings().avatarColorIndex)
        assertEquals(UserRole.USER, AppSettings().role)
    }

    @Test
    fun userRole_containsAdminVolunteerAndUser() {
        assertEquals(3, UserRole.entries.size)
        assertTrue(UserRole.entries.contains(UserRole.ADMIN))
        assertTrue(UserRole.entries.contains(UserRole.VOLUNTEER))
        assertTrue(UserRole.entries.contains(UserRole.USER))
    }

    @Test
    fun sampleHubs_arePresentAndValid() {
        assertTrue(SampleData.hubs.isNotEmpty())
        assertTrue(SampleData.hubs.all { it.availableLockers in 0..it.totalLockers })
    }

    @Test
    fun reliefRequests_roundTripSerializeAndAdvanceStatus() {
        val initial = SampleData.initialReliefRequests(nowMillis = 1_700_000_000_000L)
        val encoded = json.encodeToString(initial)
        val decoded = json.decodeFromString<List<ReliefRequest>>(encoded)

        assertEquals(initial.size, decoded.size)
        assertEquals(initial.first().requestCode, decoded.first().requestCode)
        assertEquals(ReliefStatus.REVIEWED, ReliefStatus.SUBMITTED.nextStatus())
        assertEquals(ReliefStatus.ASSIGNED, ReliefStatus.REVIEWED.nextStatus())
        assertEquals(ReliefStatus.FULFILLED, ReliefStatus.ASSIGNED.nextStatus())
        assertEquals(null, ReliefStatus.FULFILLED.nextStatus())
    }

    @Test
    fun reliefResources_roundTripAndClassifyStockLevels() {
        val initial = SampleData.initialReliefResources
        val encoded = json.encodeToString(initial)
        val decoded = json.decodeFromString<List<ReliefResource>>(encoded)

        assertEquals(initial.size, decoded.size)
        assertEquals(StockLevel.HEALTHY, initial.first { it.quantity > it.reorderThreshold }.stockLevel)
        assertEquals(StockLevel.LOW, initial.first { it.quantity in 1..it.reorderThreshold }.stockLevel)
        assertEquals(StockLevel.OUT_OF_STOCK, initial.first { it.quantity == 0 }.stockLevel)
    }

    @Test
    fun volunteers_roundTripSerializeCorrectly() {
        val initial = SampleData.initialVolunteers
        val encoded = json.encodeToString(initial)
        val decoded = json.decodeFromString<List<VolunteerProfile>>(encoded)

        assertEquals(initial.size, decoded.size)
        assertEquals(initial.first().name, decoded.first().name)
        assertTrue(decoded.any { it.status == VolunteerStatus.ON_DELIVERY })
        assertTrue(decoded.any { it.status == VolunteerStatus.ACTIVE })
    }

    @Test
    fun allocations_roundTripAndProgressStatuses() {
        val initial = SampleData.initialAllocations(nowMillis = 1_700_000_000_000L)
        val encoded = json.encodeToString(initial)
        val decoded = json.decodeFromString<List<MaterialAllocation>>(encoded)

        assertEquals(initial.size, decoded.size)
        assertEquals(initial.first().allocationCode, decoded.first().allocationCode)
        assertEquals(AllocationStatus.DISPATCHED, AllocationStatus.ALLOCATED.nextStatus())
        assertEquals(AllocationStatus.DELIVERED, AllocationStatus.DISPATCHED.nextStatus())
        assertEquals(null, AllocationStatus.DELIVERED.nextStatus())
    }
}
