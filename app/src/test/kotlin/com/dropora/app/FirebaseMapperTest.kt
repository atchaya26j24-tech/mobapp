package com.dropora.app

import com.dropora.app.data.AppSettings
import com.dropora.app.data.DropHub
import com.dropora.app.data.DropItem
import com.dropora.app.data.EmergencyContact
import com.dropora.app.data.FirebaseCollections
import com.dropora.app.data.FirebaseMapper
import com.dropora.app.data.FirebaseSyncState
import com.dropora.app.data.FirebaseSyncStatus
import com.dropora.app.data.MaterialAllocation
import com.dropora.app.data.ReliefRequest
import com.dropora.app.data.ReliefResource
import com.dropora.app.data.RouteOptimizer
import com.dropora.app.data.RouteStop
import com.dropora.app.data.SampleData
import com.dropora.app.data.UserRole
import com.dropora.app.data.VolunteerProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FirebaseMapperTest {

    @Test
    fun roundTripDropItemPreservesNestedTrackingEvents() {
        val original = SampleData.initialDrops().first()
        val map = FirebaseMapper.toMap(original)
        val decoded = FirebaseMapper.fromMap<DropItem>(map)

        assertNotNull(decoded)
        assertEquals(original.id, decoded?.id)
        assertEquals(original.trackingCode, decoded?.trackingCode)
        assertEquals(original.status, decoded?.status)
        assertEquals(original.fareUsd, decoded?.fareUsd ?: 0.0, 0.001)
        assertEquals(original.events.size, decoded?.events?.size)
        assertEquals(original.events.first().title, decoded?.events?.first()?.title)
    }

    @Test
    fun roundTripAllReliefAndRouteModels() {
        val hub = SampleData.hubs.first()
        assertEquals(hub, FirebaseMapper.fromMap<DropHub>(FirebaseMapper.toMap(hub)))

        val request = SampleData.initialReliefRequests().first()
        assertEquals(request, FirebaseMapper.fromMap<ReliefRequest>(FirebaseMapper.toMap(request)))

        val resource = SampleData.initialReliefResources.first()
        assertEquals(resource, FirebaseMapper.fromMap<ReliefResource>(FirebaseMapper.toMap(resource)))

        val volunteer = SampleData.initialVolunteers.first()
        assertEquals(volunteer, FirebaseMapper.fromMap<VolunteerProfile>(FirebaseMapper.toMap(volunteer)))

        val allocation = SampleData.initialAllocations().first()
        val decodedAlc = FirebaseMapper.fromMap<MaterialAllocation>(FirebaseMapper.toMap(allocation))
        assertEquals(allocation, decodedAlc)
        assertEquals(allocation.status, decodedAlc?.status)

        val stop = RouteOptimizer.defaultRouteStops().first()
        assertEquals(stop, FirebaseMapper.fromMap<RouteStop>(FirebaseMapper.toMap(stop)))

        val contact = EmergencyContact(
            id = "c-1",
            name = "Priya",
            number = "+91 98400 00001",
            category = "Family",
            description = "Personal emergency contact",
            isPersonal = true
        )
        assertEquals(contact, FirebaseMapper.fromMap<EmergencyContact>(FirebaseMapper.toMap(contact)))
    }

    @Test
    fun settingsProfileMapOmitsLocalPasswordHash() {
        val settings = AppSettings(
            userName = "Atchaya",
            userEmail = "atchaya@dropora.app",
            role = UserRole.ADMIN,
            passwordHash = "secret-sha256-hash"
        )
        val profileMap = FirebaseMapper.settingsToProfileMap(settings)

        assertFalse(profileMap.containsKey("passwordHash"))
        assertEquals("ADMIN", profileMap["role"])

        val restored = FirebaseMapper.profileMapToSettings(
            map = profileMap + ("city" to "Coimbatore"),
            fallback = settings
        )
        assertEquals("Coimbatore", restored.city)
        assertEquals("secret-sha256-hash", restored.passwordHash)
    }

    @Test
    fun collectionsAndSyncStateReflectAllNineFeatures() {
        assertEquals(9, FirebaseCollections.ALL_PRIMARY.size)
        assertTrue(FirebaseCollections.ALL_PRIMARY.contains(FirebaseCollections.DROPS))
        assertTrue(FirebaseCollections.ALL_PRIMARY.contains(FirebaseCollections.RELIEF_REQUESTS))
        assertTrue(FirebaseCollections.ALL_PRIMARY.contains(FirebaseCollections.ROUTE_STOPS))
        assertTrue(FirebaseCollections.ALL_PRIMARY.contains(FirebaseCollections.EMERGENCY_CONTACTS))

        val localState = FirebaseSyncState()
        assertEquals(FirebaseSyncStatus.NOT_CONFIGURED, localState.status)
        assertTrue(localState.statusDetail.contains("google-services.json"))

        val syncedState = FirebaseSyncState(
            status = FirebaseSyncStatus.SYNCED,
            isConfigured = true,
            isAuthenticated = true,
            userId = "uid-123",
            syncedCollectionsCount = 9
        )
        assertEquals("9/9 collections synced in real time", syncedState.statusDetail)
        assertNull(syncedState.lastError)
    }
}
