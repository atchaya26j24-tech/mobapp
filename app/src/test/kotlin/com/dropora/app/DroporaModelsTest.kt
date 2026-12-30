package com.dropora.app

import com.dropora.app.data.AppSettings
import com.dropora.app.data.DropItem
import com.dropora.app.data.SampleData
import com.dropora.app.data.ThemeMode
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
    }

    @Test
    fun appSettings_roundTripSerializeCorrectly() {
        val settings = AppSettings(
            userName = "Dropora Tester",
            bio = "Shipping weekly packages",
            city = "Bengaluru",
            memberSince = "Jan 2026",
            avatarColorIndex = 2,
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
    }

    @Test
    fun sampleHubs_arePresentAndValid() {
        assertTrue(SampleData.hubs.isNotEmpty())
        assertTrue(SampleData.hubs.all { it.availableLockers in 0..it.totalLockers })
    }
}
