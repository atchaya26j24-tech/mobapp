package com.dropora.app.data

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class GpsCoordinates(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float? = null,
    val provider: String = "Fused GPS"
)

object LocationHelper {
    const val DEFAULT_LAT = 13.0418
    const val DEFAULT_LNG = 80.2341

    fun hasLocationPermission(context: Context): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun isLocationEnabled(context: Context): Boolean {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return false
        return manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }

    @SuppressLint("MissingPermission")
    fun fetchCurrentLocation(
        context: Context,
        onSuccess: (GpsCoordinates) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!hasLocationPermission(context)) {
            onError("Location permission is required for GPS tracking")
            return
        }
        if (!isLocationEnabled(context)) {
            onError("Please turn on device GPS / Location services")
            return
        }

        val fusedClient = LocationServices.getFusedLocationProviderClient(context)
        val tokenSource = CancellationTokenSource()

        fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, tokenSource.token)
            .addOnSuccessListener { location ->
                if (location != null) {
                    onSuccess(
                        GpsCoordinates(
                            latitude = location.latitude,
                            longitude = location.longitude,
                            accuracyMeters = location.accuracy,
                            provider = location.provider ?: "Fused GPS"
                        )
                    )
                } else {
                    fusedClient.lastLocation
                        .addOnSuccessListener { last ->
                            if (last != null) {
                                onSuccess(
                                    GpsCoordinates(
                                        latitude = last.latitude,
                                        longitude = last.longitude,
                                        accuracyMeters = last.accuracy,
                                        provider = "Last Known GPS"
                                    )
                                )
                            } else {
                                onError("GPS signal unavailable — using default Chennai hub area")
                            }
                        }
                        .addOnFailureListener {
                            onError("Unable to read last known GPS location")
                        }
                }
            }
            .addOnFailureListener { err ->
                onError(err.localizedMessage ?: "Failed to fetch GPS location")
            }
    }

    /**
     * Computes great-circle distance in kilometers using the Haversine formula.
     */
    fun haversineDistanceKm(
        lat1: Double,
        lng1: Double,
        lat2: Double,
        lng2: Double
    ): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLng = Math.toRadians(lng2 - lng1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLng / 2) * sin(dLng / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return earthRadiusKm * c
    }

    fun formatCoordinates(lat: Double, lng: Double): String {
        val latDir = if (lat >= 0) "N" else "S"
        val lngDir = if (lng >= 0) "E" else "W"
        return String.format(
            Locale.US,
            "%.4f° %s, %.4f° %s",
            kotlin.math.abs(lat),
            latDir,
            kotlin.math.abs(lng),
            lngDir
        )
    }

    fun buildGoogleMapsUrl(lat: Double, lng: Double, label: String): String {
        val encodedLabel = Uri.encode(label)
        return "https://www.google.com/maps/search/?api=1&query=$lat,$lng($encodedLabel)"
    }

    fun buildDirectionsUrl(
        originLat: Double,
        originLng: Double,
        destLat: Double,
        destLng: Double
    ): String {
        return "https://www.google.com/maps/dir/?api=1&origin=$originLat,$originLng&destination=$destLat,$destLng&travelmode=driving"
    }

    fun openInGoogleMaps(context: Context, lat: Double, lng: Double, label: String) {
        val geoUri = "geo:$lat,$lng?q=$lat,$lng(${Uri.encode(label)})".toUri()
        val mapsIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            setPackage("com.google.android.apps.maps")
        }
        val launched = runCatching { context.startActivity(mapsIntent) }.isSuccess
        if (!launched) {
            val webIntent = Intent(Intent.ACTION_VIEW, buildGoogleMapsUrl(lat, lng, label).toUri())
            runCatching { context.startActivity(webIntent) }
        }
    }

    fun openDirectionsInGoogleMaps(
        context: Context,
        originLat: Double,
        originLng: Double,
        destLat: Double,
        destLng: Double
    ) {
        val webUri = buildDirectionsUrl(originLat, originLng, destLat, destLng).toUri()
        val mapsIntent = Intent(Intent.ACTION_VIEW, webUri).apply {
            setPackage("com.google.android.apps.maps")
        }
        val launched = runCatching { context.startActivity(mapsIntent) }.isSuccess
        if (!launched) {
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, webUri)) }
        }
    }
}
