package com.dropora.app.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import kotlinx.serialization.Serializable
import kotlin.math.roundToInt

@Serializable
enum class StopType(val label: String) {
    PICKUP("Pickup"),
    HUB("Hub"),
    RELIEF_DROP("Relief Drop"),
    PARCEL_DROP("Parcel Drop")
}

@Serializable
data class RouteStop(
    val id: String,
    val label: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val stopType: StopType = StopType.HUB,
    val isCompleted: Boolean = false
)

data class RoutePlanSummary(
    val stops: List<RouteStop>,
    val legsDistanceKm: List<Double>,
    val totalDistanceKm: Double,
    val estimatedMinutes: Int
)

object RouteOptimizer {
    private const val DEFAULT_SPEED_KMH = 26.0
    private const val STOP_BUFFER_MINUTES = 4

    /**
     * Reorders stops using a greedy nearest-neighbor heuristic to reduce total route distance.
     * The first stop (origin/pickup) remains fixed when [keepOriginFixed] is true.
     */
    fun optimizeOrder(
        stops: List<RouteStop>,
        keepOriginFixed: Boolean = true
    ): List<RouteStop> {
        if (stops.size <= 2) return stops

        val remaining = stops.toMutableList()
        val ordered = mutableListOf<RouteStop>()

        if (keepOriginFixed) {
            ordered.add(remaining.removeAt(0))
        } else {
            ordered.add(remaining.removeAt(0))
        }

        while (remaining.isNotEmpty()) {
            val current = ordered.last()
            val nearestIndex = remaining.indices.minByOrNull { idx ->
                val candidate = remaining[idx]
                LocationHelper.haversineDistanceKm(
                    current.latitude,
                    current.longitude,
                    candidate.latitude,
                    candidate.longitude
                )
            } ?: 0
            ordered.add(remaining.removeAt(nearestIndex))
        }
        return ordered
    }

    fun calculateSummary(
        stops: List<RouteStop>,
        avgSpeedKmh: Double = DEFAULT_SPEED_KMH
    ): RoutePlanSummary {
        if (stops.size <= 1) {
            return RoutePlanSummary(
                stops = stops,
                legsDistanceKm = emptyList(),
                totalDistanceKm = 0.0,
                estimatedMinutes = 0
            )
        }

        val legs = mutableListOf<Double>()
        var total = 0.0
        for (i in 0 until stops.lastIndex) {
            val a = stops[i]
            val b = stops[i + 1]
            val legKm = LocationHelper.haversineDistanceKm(a.latitude, a.longitude, b.latitude, b.longitude)
            val rounded = (legKm * 10.0).roundToInt() / 10.0
            legs.add(rounded)
            total += rounded
        }
        val roundedTotal = (total * 10.0).roundToInt() / 10.0
        val driveMinutes = ((roundedTotal / avgSpeedKmh) * 60.0).roundToInt()
        val stopBuffer = (stops.size - 1) * STOP_BUFFER_MINUTES

        return RoutePlanSummary(
            stops = stops,
            legsDistanceKm = legs,
            totalDistanceKm = roundedTotal,
            estimatedMinutes = (driveMinutes + stopBuffer).coerceAtLeast(1)
        )
    }

    fun buildGoogleMapsMultiStopUrl(stops: List<RouteStop>): String {
        if (stops.isEmpty()) return "https://www.google.com/maps"
        val origin = stops.first()
        val destination = stops.last()
        if (stops.size == 1) {
            return "https://www.google.com/maps/search/?api=1&query=${origin.latitude},${origin.longitude}"
        }
        val waypoints = stops.subList(1, stops.lastIndex)
        val waypointParam = if (waypoints.isNotEmpty()) {
            val joined = waypoints.joinToString("|") { "${it.latitude},${it.longitude}" }
            "&waypoints=$joined"
        } else {
            ""
        }
        return "https://www.google.com/maps/dir/?api=1" +
            "&origin=${origin.latitude},${origin.longitude}" +
            "&destination=${destination.latitude},${destination.longitude}" +
            waypointParam +
            "&travelmode=driving"
    }

    fun openMultiStopInGoogleMaps(context: Context, stops: List<RouteStop>) {
        if (stops.isEmpty()) return
        val uri = buildGoogleMapsMultiStopUrl(stops).toUri()
        val mapsIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.google.android.apps.maps")
        }
        val launched = runCatching { context.startActivity(mapsIntent) }.isSuccess
        if (!launched) {
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
        }
    }

    fun defaultRouteStops(): List<RouteStop> = listOf(
        RouteStop(
            id = "stop-1",
            label = "Dropora Smart Hub · T. Nagar",
            address = "12 Usman Road Plaza, T. Nagar, Chennai",
            latitude = 13.0418,
            longitude = 80.2341,
            stopType = StopType.PICKUP,
            isCompleted = true
        ),
        RouteStop(
            id = "stop-2",
            label = "Saidapet Community Shelter",
            address = "Community Shelter Hall, Saidapet, Chennai",
            latitude = 13.0213,
            longitude = 80.2231,
            stopType = StopType.RELIEF_DROP,
            isCompleted = false
        ),
        RouteStop(
            id = "stop-3",
            label = "Dropora Locker Pod · Adyar",
            address = "88 Sardar Patel Rd, Adyar, Chennai",
            latitude = 13.0067,
            longitude = 80.2565,
            stopType = StopType.HUB,
            isCompleted = false
        ),
        RouteStop(
            id = "stop-4",
            label = "Dropora Tech Park Station",
            address = "42 Lakeview Tech Park Lobby, OMR, Chennai",
            latitude = 12.9716,
            longitude = 80.2432,
            stopType = StopType.PARCEL_DROP,
            isCompleted = false
        )
    )
}
