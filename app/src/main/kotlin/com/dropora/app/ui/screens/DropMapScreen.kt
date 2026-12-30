package com.dropora.app.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dropora.app.R
import com.dropora.app.data.DropHub
import com.dropora.app.data.GpsCoordinates
import com.dropora.app.data.LocationHelper
import com.dropora.app.ui.theme.CobaltBlue
import com.dropora.app.ui.theme.DeepNavy
import com.dropora.app.ui.theme.RoyalBlue
import com.dropora.app.ui.theme.StatusCancelled
import com.dropora.app.ui.theme.StatusDelivered
import com.dropora.app.ui.theme.SunsetOrange
import com.dropora.app.ui.viewmodel.DroporaUiState
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DropMapScreen(
    uiState: DroporaUiState,
    onBack: () -> Unit,
    onUseAsPickup: (DropHub) -> Unit,
    onUseAsDrop: (DropHub) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val mapsApiKey = stringResource(id = R.string.google_maps_key)
    val hasMapsKey = mapsApiKey.isNotBlank() && !mapsApiKey.contains("YOUR_", ignoreCase = true)

    var hasPermission by remember { mutableStateOf(LocationHelper.hasLocationPermission(context)) }
    var userGps by remember {
        mutableStateOf(
            GpsCoordinates(
                latitude = LocationHelper.DEFAULT_LAT,
                longitude = LocationHelper.DEFAULT_LNG,
                provider = "Default Chennai Area"
            )
        )
    }
    var gpsStatusText by remember { mutableStateOf("Tap Locate Me for live GPS coordinates") }
    var isLocating by remember { mutableStateOf(false) }
    var selectedHub by remember { mutableStateOf(uiState.hubs.firstOrNull()) }

    fun requestGpsFix() {
        isLocating = true
        gpsStatusText = "Acquiring GPS signal..."
        LocationHelper.fetchCurrentLocation(
            context = context,
            onSuccess = { coords ->
                userGps = coords
                isLocating = false
                val accText = coords.accuracyMeters?.let { "±${it.toInt()}m" } ?: ""
                gpsStatusText = "Live ${coords.provider} $accText".trim()
            },
            onError = { message ->
                isLocating = false
                gpsStatusText = message
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasPermission = granted
        if (granted) {
            requestGpsFix()
        } else {
            gpsStatusText = "Location permission denied — showing Chennai hubs"
        }
    }

    LaunchedEffect(Unit) {
        if (hasPermission) {
            requestGpsFix()
        }
    }

    val userLatLng = LatLng(userGps.latitude, userGps.longitude)
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(userLatLng, 12.2f)
    }

    LaunchedEffect(selectedHub, userLatLng) {
        val target = selectedHub?.let { LatLng(it.latitude, it.longitude) } ?: userLatLng
        if (hasMapsKey) {
            runCatching {
                cameraPositionState.animate(
                    CameraUpdateFactory.newLatLngZoom(target, 13.0f),
                    durationMs = 550
                )
            }
        }
    }

    val activeHub = selectedHub
    val distanceKm = activeHub?.let {
        LocationHelper.haversineDistanceKm(
            userGps.latitude,
            userGps.longitude,
            it.latitude,
            it.longitude
        )
    } ?: 0.0

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Live Map & GPS",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = LocationHelper.formatCoordinates(userGps.latitude, userGps.longitude),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            if (hasPermission) {
                                requestGpsFix()
                            } else {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION
                                    )
                                )
                            }
                        }
                    ) {
                        if (isLocating) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.GpsFixed,
                                contentDescription = "Refresh GPS",
                                tint = SunsetOrange
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    if (hasPermission) {
                        requestGpsFix()
                    } else {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                },
                containerColor = RoyalBlue,
                contentColor = Color.White,
                shape = CircleShape
            ) {
                Icon(Icons.Rounded.MyLocation, contentDescription = "Locate Me")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .navigationBarsPadding()
        ) {
            // GPS Status Strip
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.25f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GpsFixed,
                        contentDescription = null,
                        tint = if (hasPermission) StatusDelivered else SunsetOrange,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = gpsStatusText,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Hub Selector Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(uiState.hubs, key = { it.id }) { hub ->
                    val selected = hub.id == selectedHub?.id
                    FilterChip(
                        selected = selected,
                        onClick = { selectedHub = hub },
                        label = { Text(hub.name.substringAfter("·").trim()) },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SunsetOrange,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            // Map Viewport — Live GoogleMap when MAPS_API_KEY configured, else interactive GPS Vector Preview
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                if (hasMapsKey) {
                    GoogleMap(
                        modifier = Modifier.fillMaxSize(),
                        cameraPositionState = cameraPositionState,
                        properties = MapProperties(isMyLocationEnabled = hasPermission),
                        uiSettings = MapUiSettings(
                            zoomControlsEnabled = true,
                            myLocationButtonEnabled = false,
                            compassEnabled = true
                        )
                    ) {
                        // Hub markers
                        uiState.hubs.forEach { hub ->
                            val isSelected = hub.id == selectedHub?.id
                            val markerState = remember(hub.id, hub.latitude, hub.longitude) {
                                MarkerState(position = LatLng(hub.latitude, hub.longitude))
                            }
                            Marker(
                                state = markerState,
                                title = hub.name,
                                snippet = "${hub.availableLockers}/${hub.totalLockers} lockers free · ${hub.hours}",
                                icon = BitmapDescriptorFactory.defaultMarker(
                                    if (isSelected) BitmapDescriptorFactory.HUE_ORANGE
                                    else BitmapDescriptorFactory.HUE_AZURE
                                ),
                                onClick = {
                                    selectedHub = hub
                                    false
                                }
                            )
                        }

                        // Route polyline from user GPS to selected hub
                        if (activeHub != null) {
                            Polyline(
                                points = listOf(
                                    userLatLng,
                                    LatLng(activeHub.latitude, activeHub.longitude)
                                ),
                                color = SunsetOrange,
                                width = 9f
                            )
                        }
                    }
                } else {
                    InteractiveGpsFallbackMap(
                        hubs = uiState.hubs,
                        userGps = userGps,
                        selectedHub = selectedHub,
                        onSelectHub = { selectedHub = it }
                    )
                }
            }

            // Selected Hub Action Card
            if (activeHub != null) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Storefront,
                                        contentDescription = null,
                                        tint = RoyalBlue,
                                        modifier = Modifier.padding(9.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = activeHub.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${String.format(Locale.US, "%.1f km", distanceKm)} from GPS · ${activeHub.availableLockers}/${activeHub.totalLockers} free",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Surface(
                                color = (if (activeHub.isOpenNow) StatusDelivered else StatusCancelled).copy(alpha = 0.14f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = if (activeHub.isOpenNow) "Open" else "Closed",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (activeHub.isOpenNow) StatusDelivered else StatusCancelled,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    LocationHelper.openInGoogleMaps(
                                        context,
                                        activeHub.latitude,
                                        activeHub.longitude,
                                        activeHub.name
                                    )
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Maps App")
                            }
                            Button(
                                onClick = {
                                    LocationHelper.openDirectionsInGoogleMaps(
                                        context,
                                        userGps.latitude,
                                        userGps.longitude,
                                        activeHub.latitude,
                                        activeHub.longitude
                                    )
                                },
                                modifier = Modifier.weight(1.2f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SunsetOrange,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(Icons.Rounded.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text("Navigate")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onUseAsPickup(activeHub) },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Set Pickup")
                            }
                            Button(
                                onClick = { onUseAsDrop(activeHub) },
                                modifier = Modifier.weight(1f),
                                enabled = activeHub.isOpenNow,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RoyalBlue,
                                    contentColor = Color.White
                                )
                            ) {
                                Text("Set Drop")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InteractiveGpsFallbackMap(
    hubs: List<DropHub>,
    userGps: GpsCoordinates,
    selectedHub: DropHub?,
    onSelectHub: (DropHub) -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(DeepNavy, Color(0xFF143475), RoyalBlue)
                )
            )
    ) {
        // Vector map grid + plotted hub pins + GPS route line
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            // Grid lines mimicking city streets
            val gridStep = 48.dp.toPx()
            var x = 0f
            while (x < w) {
                drawLine(Color.White.copy(alpha = 0.08f), Offset(x, 0f), Offset(x, h), strokeWidth = 1.dp.toPx())
                x += gridStep
            }
            var y = 0f
            while (y < h) {
                drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
                y += gridStep
            }

            // Normalize Chennai coordinates into viewport bounds
            val minLat = (hubs.minOfOrNull { it.latitude } ?: 12.95) - 0.02
            val maxLat = (hubs.maxOfOrNull { it.latitude } ?: 13.06) + 0.02
            val minLng = (hubs.minOfOrNull { it.longitude } ?: 80.20) - 0.02
            val maxLng = (hubs.maxOfOrNull { it.longitude } ?: 80.27) + 0.02

            fun project(lat: Double, lng: Double): Offset {
                val nx = ((lng - minLng) / (maxLng - minLng)).coerceIn(0.1, 0.9).toFloat()
                val ny = (1.0 - (lat - minLat) / (maxLat - minLat)).coerceIn(0.14, 0.86).toFloat()
                return Offset(nx * w, ny * h)
            }

            val userPos = project(userGps.latitude, userGps.longitude)

            // Radar accuracy ring around user GPS
            drawCircle(
                color = CobaltBlue.copy(alpha = 0.25f),
                radius = 44.dp.toPx(),
                center = userPos
            )
            drawCircle(
                color = Color(0xFF93C5FD).copy(alpha = 0.5f),
                radius = 44.dp.toPx(),
                center = userPos,
                style = Stroke(width = 1.5.dp.toPx())
            )

            // Dashed route to selected hub
            selectedHub?.let { target ->
                val targetPos = project(target.latitude, target.longitude)
                drawLine(
                    color = SunsetOrange,
                    start = userPos,
                    end = targetPos,
                    strokeWidth = 3.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 12f), 0f)
                )
            }

            // User GPS blue dot
            drawCircle(Color.White, radius = 10.dp.toPx(), center = userPos)
            drawCircle(CobaltBlue, radius = 6.5.dp.toPx(), center = userPos)

            // Hub markers
            hubs.forEach { hub ->
                val pos = project(hub.latitude, hub.longitude)
                val isSelected = hub.id == selectedHub?.id
                drawCircle(
                    color = if (isSelected) SunsetOrange else Color.White,
                    radius = if (isSelected) 13.dp.toPx() else 9.dp.toPx(),
                    center = pos
                )
                drawCircle(
                    color = if (isSelected) Color.White else RoyalBlue,
                    radius = if (isSelected) 5.dp.toPx() else 4.dp.toPx(),
                    center = pos
                )
            }
        }

        // Top info badge explaining MAPS_API_KEY configuration for live Google tiles
        Surface(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(12.dp),
            shape = RoundedCornerShape(14.dp),
            color = Color.Black.copy(alpha = 0.45f)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = SunsetOrange,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "Add MAPS_API_KEY in local.properties for live Google Maps tiles",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }
        }

        // Tap-able legend row at bottom
        LazyRow(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(hubs, key = { it.id }) { hub ->
                val isSelected = hub.id == selectedHub?.id
                Surface(
                    modifier = Modifier.clickable { onSelectHub(hub) },
                    shape = RoundedCornerShape(50),
                    color = if (isSelected) SunsetOrange else Color.White.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = hub.name.substringAfter("·").trim(),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}
