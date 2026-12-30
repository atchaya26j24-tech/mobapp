package com.dropora.app.data

import kotlin.math.roundToInt

data class LiveTelemetry(
    val currentLat: Double,
    val currentLng: Double,
    val remainingKm: Double,
    val etaMinutes: Int,
    val speedKmh: Int,
    val suggestedStatus: DropStatus
)

/**
 * Computes interpolated courier GPS positions, remaining Haversine distance, ETA,
 * and suggested delivery milestones for the live tracking screen.
 */
object LiveTrackingEngine {
    const val DEFAULT_ORIGIN_LAT = 13.0418
    const val DEFAULT_ORIGIN_LNG = 80.2341
    const val DEFAULT_DEST_LAT = 13.0067
    const val DEFAULT_DEST_LNG = 80.2565

    fun interpolateLatLng(
        startLat: Double,
        startLng: Double,
        endLat: Double,
        endLng: Double,
        fraction: Float
    ): Pair<Double, Double> {
        val f = fraction.coerceIn(0f, 1f).toDouble()
        val lat = startLat + (endLat - startLat) * f
        val lng = startLng + (endLng - startLng) * f
        return lat to lng
    }

    fun milestoneForProgress(progress: Float): DropStatus = when {
        progress >= 0.99f -> DropStatus.DELIVERED
        progress >= 0.72f -> DropStatus.OUT_FOR_DELIVERY
        progress >= 0.42f -> DropStatus.IN_TRANSIT
        progress >= 0.18f -> DropStatus.PICKED_UP
        else -> DropStatus.PLACED
    }

    fun computeTelemetry(
        startLat: Double,
        startLng: Double,
        endLat: Double,
        endLng: Double,
        progress: Float,
        cruiseSpeedKmh: Double = 28.0
    ): LiveTelemetry {
        val clamped = progress.coerceIn(0f, 1f)
        val (lat, lng) = interpolateLatLng(startLat, startLng, endLat, endLng, clamped)
        val remainingKm = LocationHelper.haversineDistanceKm(lat, lng, endLat, endLng)
        val roundedRemaining = (remainingKm * 10.0).roundToInt() / 10.0
        val etaMinutes = if (clamped >= 0.99f) {
            0
        } else {
            ((remainingKm / cruiseSpeedKmh) * 60.0).roundToInt().coerceAtLeast(1)
        }
        val activeSpeed = if (clamped >= 0.99f) 0 else cruiseSpeedKmh.roundToInt()
        return LiveTelemetry(
            currentLat = lat,
            currentLng = lng,
            remainingKm = roundedRemaining,
            etaMinutes = etaMinutes,
            speedKmh = activeSpeed,
            suggestedStatus = milestoneForProgress(clamped)
        )
    }

    /**
     * Resolves approximate coordinates for a parcel address by matching known hubs or falling back.
     */
    fun resolveCoordinatesForAddress(address: String, hubs: List<DropHub>, fallbackLat: Double, fallbackLng: Double): Pair<Double, Double> {
        val lower = address.lowercase()
        val matched = hubs.firstOrNull { hub ->
            val key = hub.name.substringAfter("·").trim().lowercase()
            lower.contains(key) || lower.contains(hub.neighborhood.lowercase())
        }
        return if (matched != null) {
            matched.latitude to matched.longitude
        } else {
            fallbackLat to fallbackLng
        }
    }
}
