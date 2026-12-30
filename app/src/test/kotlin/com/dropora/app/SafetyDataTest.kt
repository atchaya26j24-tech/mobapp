package com.dropora.app

import com.dropora.app.data.EmergencyContact
import com.dropora.app.data.SafetyData
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SafetyDataTest {

    @Test
    fun safetyGuides_coverAllDisasterTypesWithActionSteps() {
        assertEquals(6, SafetyData.safetyGuides.size)
        assertTrue(
            SafetyData.safetyGuides.all {
                it.beforeSteps.isNotEmpty() && it.duringSteps.isNotEmpty() && it.afterSteps.isNotEmpty()
            }
        )
    }

    @Test
    fun officialContacts_includeNationalEmergencyAndDroporaDesk() {
        assertTrue(SafetyData.officialContacts.any { it.number == "112" })
        assertTrue(SafetyData.officialContacts.any { it.name.contains("Dropora") })
        assertTrue(SafetyData.officialContacts.all { it.number.isNotBlank() })
    }

    @Test
    fun emergencyContact_roundTripJsonSerialization() {
        val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
        val contact = EmergencyContact(
            id = "p-1",
            name = "Dr. Meena",
            number = "+91 98400 99887",
            category = "Doctor",
            description = "Personal emergency contact",
            isPersonal = true
        )
        val decoded = json.decodeFromString<EmergencyContact>(json.encodeToString(contact))
        assertEquals(contact, decoded)
    }
}
