package com.dropora.app.data

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.encodeToJsonElement
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.serializer

/**
 * Firestore collection paths covering every Dropora feature.
 */
object FirebaseCollections {
    const val USERS = "users"
    const val DROPS = "drops"
    const val HUBS = "hubs"
    const val RELIEF_REQUESTS = "relief_requests"
    const val RELIEF_RESOURCES = "relief_resources"
    const val VOLUNTEERS = "volunteers"
    const val ALLOCATIONS = "allocations"
    const val ROUTE_STOPS = "route_stops"
    const val EMERGENCY_CONTACTS = "emergency_contacts" // sub-collection under users/{uid}
    const val REPORTS_LOGS = "reports_logs"

    val ALL_PRIMARY: List<String> = listOf(
        USERS,
        DROPS,
        HUBS,
        RELIEF_REQUESTS,
        RELIEF_RESOURCES,
        VOLUNTEERS,
        ALLOCATIONS,
        ROUTE_STOPS,
        EMERGENCY_CONTACTS
    )
}

enum class FirebaseSyncStatus(val label: String) {
    NOT_CONFIGURED("Local Mode"),
    OFFLINE("Offline"),
    CONNECTING("Connecting"),
    SYNCED("Cloud Synced"),
    ERROR("Sync Error")
}

data class FirebaseSyncState(
    val status: FirebaseSyncStatus = FirebaseSyncStatus.NOT_CONFIGURED,
    val isConfigured: Boolean = false,
    val isAuthenticated: Boolean = false,
    val userId: String? = null,
    val lastSyncedAtMillis: Long? = null,
    val lastError: String? = null,
    val syncedCollectionsCount: Int = 0,
    val totalCollectionsCount: Int = FirebaseCollections.ALL_PRIMARY.size
) {
    val statusDetail: String
        get() = when (status) {
            FirebaseSyncStatus.NOT_CONFIGURED ->
                "Add app/google-services.json to enable live Firebase Auth & Firestore sync"
            FirebaseSyncStatus.OFFLINE ->
                "Using cached local data. Changes sync once reconnected."
            FirebaseSyncStatus.CONNECTING ->
                "Connecting to Cloud Firestore..."
            FirebaseSyncStatus.SYNCED ->
                "$syncedCollectionsCount/$totalCollectionsCount collections synced in real time"
            FirebaseSyncStatus.ERROR ->
                lastError?.takeIf { it.isNotBlank() } ?: "Unable to reach Firebase right now"
        }
}

/**
 * Pure-Kotlin mapper converting Dropora @Serializable models to/from Firestore-compatible
 * Map<String, Any?> documents without requiring Android or Firebase runtime classes.
 */
object FirebaseMapper {

    val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = false
    }

    inline fun <reified T> toMap(value: T): Map<String, Any?> {
        val element = json.encodeToJsonElement(serializer<T>(), value)
        return when (element) {
            is JsonObject -> element.toPlainMap()
            else -> emptyMap()
        }
    }

    inline fun <reified T> fromMap(map: Map<String, Any?>): T? {
        return runCatching {
            val element = mapToJsonElement(map)
            json.decodeFromJsonElement(serializer<T>(), element)
        }.getOrNull()
    }

    /**
     * Converts AppSettings to a Firestore profile document while intentionally omitting
     * the local passwordHash (Firebase Auth manages credentials on the server).
     */
    fun settingsToProfileMap(settings: AppSettings): Map<String, Any?> {
        val raw = toMap(settings).toMutableMap()
        raw.remove("passwordHash")
        return raw
    }

    fun profileMapToSettings(map: Map<String, Any?>, fallback: AppSettings): AppSettings {
        val merged = toMap(fallback).toMutableMap()
        map.forEach { (key, value) ->
            if (key != "passwordHash" && value != null) {
                merged[key] = value
            }
        }
        return fromMap<AppSettings>(merged) ?: fallback
    }

    fun JsonObject.toPlainMap(): Map<String, Any?> {
        return entries.associate { (key, element) -> key to jsonElementToPlainValue(element) }
    }

    fun jsonElementToPlainValue(element: JsonElement): Any? = when (element) {
        is JsonNull -> null
        is JsonPrimitive -> when {
            element.isString -> element.content
            element.booleanOrNull != null -> element.booleanOrNull
            element.longOrNull != null -> element.longOrNull
            element.doubleOrNull != null -> element.doubleOrNull
            else -> element.content
        }
        is JsonArray -> element.map { jsonElementToPlainValue(it) }
        is JsonObject -> element.toPlainMap()
    }

    @Suppress("UNCHECKED_CAST")
    fun mapToJsonElement(value: Any?): JsonElement = when (value) {
        null -> JsonNull
        is Boolean -> JsonPrimitive(value)
        is Number -> JsonPrimitive(value)
        is String -> JsonPrimitive(value)
        is Map<*, *> -> JsonObject(
            value.entries
                .filter { it.key is String }
                .associate { (k, v) -> (k as String) to mapToJsonElement(v) }
        )
        is Iterable<*> -> JsonArray(value.map { mapToJsonElement(it) })
        else -> JsonPrimitive(value.toString())
    }
}
