package com.dropora.app.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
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
import com.dropora.app.data.DropItem
import com.dropora.app.data.DropStatus
import com.dropora.app.data.LiveTrackingEngine
import com.dropora.app.data.LocationHelper
import com.dropora.app.ui.components.EmptyStateView
import com.dropora.app.ui.components.StatusBadge
import com.dropora.app.ui.components.TrackingTimeline
import com.dropora.app.ui.theme.CobaltBlue
import com.dropora.app.ui.theme.DeepNavy
import com.dropora.app.ui.theme.RoyalBlue
import com.dropora.app.ui.theme.StatusDelivered
import com.dropora.app.ui.theme.SunsetOrange
import com.dropora.app.ui.viewmodel.DroporaUiState
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.delay
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveTrackingScreen(
    uiState: DroporaUiState,
    drop: DropItem?,
    onBack: () -> Unit,
    onAdvanceStatus: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val mapsApiKey = stringResource(id = R.string.google_maps_key)
    val hasMapsKey = mapsApiKey.isNotBlank() && !mapsApiKey.contains("YOUR_", ignoreCase = true)

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column {
                            Text(
                                text = "Live Tracking",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = drop?.trackingCode ?: "Dropora Courier",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (drop != null && drop.status.isActive) {
                            LivePulseBadge()
                        }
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
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        if (drop == null) {
            EmptyStateView(
                icon = Icons.Rounded.LocalShipping,
                title = "Shipment not found",
                subtitle = "Select an active parcel to start live tracking.",
                actionLabel = "Go Back",
                onAction = onBack,
                modifier = Modifier.padding(innerPadding)
            )
            return@Scaffold
        }

        val (originLat, originLng) = remember(drop.pickupAddress, uiState.hubs) {
            LiveTrackingEngine.resolveCoordinatesForAddress(
                drop.pickupAddress,
                uiState.hubs,
                LiveTrackingEngine.DEFAULT_ORIGIN_LAT,
                LiveTrackingEngine.DEFAULT_ORIGIN_LNG
            )
        }
        val (destLat, destLng) = remember(drop.dropAddress, uiState.hubs) {
            LiveTrackingEngine.resolveCoordinatesForAddress(
                drop.dropAddress,
                uiState.hubs,
                LiveTrackingEngine.DEFAULT_DEST_LAT,
                LiveTrackingEngine.DEFAULT_DEST_LNG
            )
        }

        var simulatedProgress by rememberSaveable(drop.id) {
            mutableFloatStateOf(drop.status.progress.coerceIn(0.08f, 1.0f))
        }
        var isLiveStreaming by rememberSaveable(drop.id) {
            mutableStateOf(drop.status.isActive)
        }

        // Real-time simulated courier tick loop
        LaunchedEffect(isLiveStreaming, drop.id, drop.status) {
            while (isLiveStreaming && drop.status.isActive && simulatedProgress < 1f) {
                delay(1200)
                val nextProgress = (simulatedProgress + 0.04f).coerceAtMost(1f)
                simulatedProgress = nextProgress

                // Auto-advance DropItem milestone when crossing threshold
                val suggested = LiveTrackingEngine.milestoneForProgress(nextProgress)
                if (suggested.stepIndex > drop.status.stepIndex) {
                    onAdvanceStatus(drop.id)
                }
                if (nextProgress >= 1f) {
                    isLiveStreaming = false
                }
            }
        }

        val telemetry = remember(originLat, originLng, destLat, destLng, simulatedProgress) {
            LiveTrackingEngine.computeTelemetry(
                startLat = originLat,
                startLng = originLng,
                endLat = destLat,
                endLng = destLng,
                progress = simulatedProgress
            )
        }

        val courierName = drop.assignedVolunteer ?: uiState.volunteers.firstOrNull()?.name ?: "Priya S."
        val courierPhone = uiState.volunteers.firstOrNull {
            it.name.equals(courierName, ignoreCase = true)
        }?.phone ?: uiState.settings.userPhone
        val courierVehicle = uiState.volunteers.firstOrNull {
            it.name.equals(courierName, ignoreCase = true)
        }?.vehicle ?: "EV Scooter"

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Live Map Viewport
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp)
                        .clip(RoundedCornerShape(24.dp))
                ) {
                    if (hasMapsKey) {
                        val courierLatLng = LatLng(telemetry.currentLat, telemetry.currentLng)
                        val originLatLng = LatLng(originLat, originLng)
                        val destLatLng = LatLng(destLat, destLng)
                        val cameraState = rememberCameraPositionState {
                            position = CameraPosition.fromLatLngZoom(courierLatLng, 12.8f)
                        }
                        LaunchedEffect(courierLatLng) {
                            runCatching {
                                cameraState.animate(
                                    CameraUpdateFactory.newLatLng(courierLatLng),
                                    durationMs = 600
                                )
                            }
                        }
                        val originMarkerState = remember(originLatLng) { MarkerState(originLatLng) }
                        val destMarkerState = remember(destLatLng) { MarkerState(destLatLng) }
                        val courierMarkerState = remember { MarkerState(courierLatLng) }
                        LaunchedEffect(courierLatLng) {
                            courierMarkerState.position = courierLatLng
                        }
                        GoogleMap(
                            modifier = Modifier.fillMaxSize(),
                            cameraPositionState = cameraState,
                            uiSettings = MapUiSettings(
                                zoomControlsEnabled = true,
                                myLocationButtonEnabled = false
                            )
                        ) {
                            Marker(
                                state = originMarkerState,
                                title = "Pickup",
                                snippet = drop.pickupAddress,
                                icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
                            )
                            Marker(
                                state = destMarkerState,
                                title = "Drop-off",
                                snippet = drop.dropAddress,
                                icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)
                            )
                            Marker(
                                state = courierMarkerState,
                                title = courierName,
                                snippet = "${telemetry.speedKmh} km/h · ${telemetry.etaMinutes} min ETA",
                                icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_ORANGE)
                            )
                            Polyline(
                                points = listOf(originLatLng, courierLatLng),
                                color = StatusDelivered,
                                width = 10f
                            )
                            Polyline(
                                points = listOf(courierLatLng, destLatLng),
                                color = SunsetOrange,
                                width = 8f
                            )
                        }
                    } else {
                        AnimatedVectorLiveMap(
                            progress = simulatedProgress,
                            pickupLabel = drop.pickupAddress.substringBefore(",").trim(),
                            dropLabel = drop.dropAddress.substringBefore(",").trim(),
                            isMoving = isLiveStreaming && drop.status.isActive
                        )
                    }
                }
            }

            // Telemetry KPI Strip
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.linearGradient(listOf(DeepNavy, RoyalBlue, CobaltBlue))
                            )
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TelemetryStat(
                                label = "ETA",
                                value = if (telemetry.etaMinutes == 0) "Arrived" else "${telemetry.etaMinutes} min"
                            )
                            TelemetryStat(
                                label = "Remaining",
                                value = String.format(Locale.US, "%.1f km", telemetry.remainingKm)
                            )
                            TelemetryStat(
                                label = "Speed",
                                value = "${telemetry.speedKmh} km/h"
                            )
                            TelemetryStat(
                                label = "Progress",
                                value = "${(simulatedProgress * 100).toInt()}%"
                            )
                        }

                        LinearProgressIndicator(
                            progress = { simulatedProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(50)),
                            color = if (drop.status == DropStatus.DELIVERED) StatusDelivered else SunsetOrange,
                            trackColor = Color.White.copy(alpha = 0.24f),
                            strokeCap = StrokeCap.Round
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = LocationHelper.formatCoordinates(
                                    telemetry.currentLat,
                                    telemetry.currentLng
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFFDBEAFE)
                            )
                            StatusBadge(status = drop.status)
                        }
                    }
                }
            }

            // Live Stream Controls (Pause/Resume + Manual Step Advance)
            if (drop.status.isActive) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { isLiveStreaming = !isLiveStreaming },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = if (isLiveStreaming) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (isLiveStreaming) "Pause Live" else "Resume Live")
                        }
                        Button(
                            onClick = {
                                val nextStatus = drop.status.nextStatus()
                                if (nextStatus != null) {
                                    onAdvanceStatus(drop.id)
                                    simulatedProgress = nextStatus.progress
                                    if (nextStatus == DropStatus.DELIVERED) {
                                        isLiveStreaming = false
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(1.2f)
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SunsetOrange,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Rounded.FastForward, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Next Milestone")
                        }
                    }
                }
            }

            // Courier Card with Call & Navigate
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(SunsetOrange),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalShipping,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = courierName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Speed, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(14.dp))
                                Text(
                                    text = "$courierVehicle · ${drop.speed.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                val dial = Intent(Intent.ACTION_DIAL, "tel:${Uri.encode(courierPhone)}".toUri())
                                runCatching { context.startActivity(dial) }
                            }
                        ) {
                            Icon(Icons.Rounded.Call, contentDescription = "Call courier", tint = RoyalBlue)
                        }
                        IconButton(
                            onClick = {
                                LocationHelper.openDirectionsInGoogleMaps(
                                    context,
                                    telemetry.currentLat,
                                    telemetry.currentLng,
                                    destLat,
                                    destLng
                                )
                            }
                        ) {
                            Icon(Icons.Rounded.Directions, contentDescription = "Open directions", tint = SunsetOrange)
                        }
                    }
                }
            }

            // Live Milestone Timeline
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "Live Status Timeline",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        TrackingTimeline(events = drop.events)
                    }
                }
            }
        }
    }
}

@Composable
private fun LivePulseBadge() {
    val transition = rememberInfiniteTransition(label = "liveDot")
    val pulse by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "liveAlpha"
    )
    Surface(
        shape = RoundedCornerShape(50),
        color = SunsetOrange.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, SunsetOrange.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(SunsetOrange.copy(alpha = pulse))
            )
            Text(
                text = "LIVE",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = SunsetOrange
            )
        }
    }
}

@Composable
private fun TelemetryStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFDBEAFE)
        )
    }
}

@Composable
private fun AnimatedVectorLiveMap(
    progress: Float,
    pickupLabel: String,
    dropLabel: String,
    isMoving: Boolean
) {
    val pulseTransition = rememberInfiniteTransition(label = "courierPulse")
    val haloRadius by pulseTransition.animateFloat(
        initialValue = 16f,
        targetValue = 36f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(listOf(DeepNavy, Color(0xFF143475), RoyalBlue)))
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val step = 42.dp.toPx()
            var x = 0f
            while (x < w) {
                drawLine(Color.White.copy(alpha = 0.08f), Offset(x, 0f), Offset(x, h))
                x += step
            }
            var y = 0f
            while (y < h) {
                drawLine(Color.White.copy(alpha = 0.08f), Offset(0f, y), Offset(w, y))
                y += step
            }

            val start = Offset(w * 0.14f, h * 0.72f)
            val end = Offset(w * 0.86f, h * 0.28f)
            val courier = Offset(
                start.x + (end.x - start.x) * progress.coerceIn(0f, 1f),
                start.y + (end.y - start.y) * progress.coerceIn(0f, 1f)
            )

            // Remaining dashed orange path
            drawLine(
                color = SunsetOrange.copy(alpha = 0.75f),
                start = courier,
                end = end,
                strokeWidth = 3.5.dp.toPx(),
                cap = StrokeCap.Round,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
            )
            // Completed solid emerald path
            drawLine(
                color = StatusDelivered,
                start = start,
                end = courier,
                strokeWidth = 4.5.dp.toPx(),
                cap = StrokeCap.Round
            )

            // Pickup marker
            drawCircle(Color.White, radius = 9.dp.toPx(), center = start)
            drawCircle(CobaltBlue, radius = 5.dp.toPx(), center = start)

            // Destination marker
            drawCircle(Color.White, radius = 10.dp.toPx(), center = end)
            drawCircle(StatusDelivered, radius = 5.5.dp.toPx(), center = end)

            // Pulsing live courier marker
            if (isMoving) {
                drawCircle(
                    color = SunsetOrange.copy(alpha = 0.28f),
                    radius = haloRadius.dp.toPx(),
                    center = courier
                )
                drawCircle(
                    color = SunsetOrange.copy(alpha = 0.55f),
                    radius = (haloRadius * 0.65f).dp.toPx(),
                    center = courier,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
            drawCircle(SunsetOrange, radius = 12.dp.toPx(), center = courier)
            drawCircle(Color.White, radius = 5.dp.toPx(), center = courier)
        }

        Surface(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(12.dp),
            shape = RoundedCornerShape(50),
            color = Color.Black.copy(alpha = 0.45f)
        ) {
            Text(
                text = "From: $pickupLabel",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }

        Surface(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp),
            shape = RoundedCornerShape(50),
            color = StatusDelivered.copy(alpha = 0.85f)
        ) {
            Text(
                text = "To: $dropLabel",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
            )
        }
    }
}
