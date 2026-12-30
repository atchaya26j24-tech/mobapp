package com.dropora.app.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dropora.app.R
import com.dropora.app.data.DropHub
import com.dropora.app.data.LocationHelper
import com.dropora.app.data.RouteOptimizer
import com.dropora.app.data.RouteStop
import com.dropora.app.data.StopType
import com.dropora.app.ui.components.EmptyStateView
import com.dropora.app.ui.theme.CobaltBlue
import com.dropora.app.ui.theme.DeepNavy
import com.dropora.app.ui.theme.RoyalBlue
import com.dropora.app.ui.theme.StatusDelivered
import com.dropora.app.ui.theme.SunsetOrange
import com.dropora.app.ui.viewmodel.DroporaUiState
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import java.util.Locale

private fun stopTypeColor(type: StopType): Color = when (type) {
    StopType.PICKUP -> RoyalBlue
    StopType.HUB -> CobaltBlue
    StopType.RELIEF_DROP -> SunsetOrange
    StopType.PARCEL_DROP -> StatusDelivered
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoutePlannerScreen(
    uiState: DroporaUiState,
    onBack: () -> Unit,
    onAddStop: (label: String, address: String, lat: Double, lng: Double, type: StopType) -> Unit,
    onRemoveStop: (String) -> Unit,
    onMoveStop: (stopId: String, direction: Int) -> Unit,
    onToggleCompleted: (String) -> Unit,
    onOptimizeRoute: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenRouteSheet: () -> Unit = {}
) {
    val context = LocalContext.current
    val mapsApiKey = stringResource(id = R.string.google_maps_key)
    val hasMapsKey = mapsApiKey.isNotBlank() && !mapsApiKey.contains("YOUR_", ignoreCase = true)

    val stops = uiState.routeStops
    val summary = remember(stops) { RouteOptimizer.calculateSummary(stops) }
    val completedCount = stops.count { it.isCompleted }
    val completionFraction = if (stops.isNotEmpty()) completedCount.toFloat() / stops.size else 0f
    var showAddDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Multi-Stop Route Planner",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "${stops.size} stops · ${String.format(Locale.US, "%.1f km", summary.totalDistanceKm)} · ~${summary.estimatedMinutes} min",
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
                    TextButton(onClick = onOpenRouteSheet) {
                        Text(
                            text = "Route Sheet",
                            style = MaterialTheme.typography.labelLarge,
                            color = SunsetOrange,
                            fontWeight = FontWeight.Bold
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = SunsetOrange,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Add stop")
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Summary Hero Banner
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
                                Brush.linearGradient(
                                    colors = listOf(DeepNavy, RoyalBlue, CobaltBlue)
                                )
                            )
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            RouteHeroStat("Stops", stops.size.toString())
                            RouteHeroStat(
                                "Distance",
                                String.format(Locale.US, "%.1f km", summary.totalDistanceKm)
                            )
                            RouteHeroStat("Est. Time", "${summary.estimatedMinutes} min")
                            RouteHeroStat("Done", "$completedCount/${stops.size}")
                        }
                        LinearProgressIndicator(
                            progress = { completionFraction },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(50)),
                            color = SunsetOrange,
                            trackColor = Color.White.copy(alpha = 0.24f),
                            strokeCap = StrokeCap.Round
                        )
                    }
                }
            }

            // Route Preview Map (GoogleMap when API key set, crisp Vector Route Preview otherwise)
            if (stops.isNotEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                            .clip(RoundedCornerShape(20.dp))
                    ) {
                        if (hasMapsKey) {
                            val first = stops.first()
                            val cameraState = rememberCameraPositionState {
                                position = CameraPosition.fromLatLngZoom(
                                    LatLng(first.latitude, first.longitude),
                                    11.8f
                                )
                            }
                            GoogleMap(
                                modifier = Modifier.fillMaxSize(),
                                cameraPositionState = cameraState,
                                uiSettings = MapUiSettings(
                                    zoomControlsEnabled = false,
                                    myLocationButtonEnabled = false
                                )
                            ) {
                                stops.forEachIndexed { idx, stop ->
                                    val markerState = remember(stop.id, stop.latitude, stop.longitude) {
                                        MarkerState(LatLng(stop.latitude, stop.longitude))
                                    }
                                    Marker(
                                        state = markerState,
                                        title = "${idx + 1}. ${stop.label}",
                                        snippet = stop.stopType.label,
                                        icon = BitmapDescriptorFactory.defaultMarker(
                                            when {
                                                stop.isCompleted -> BitmapDescriptorFactory.HUE_GREEN
                                                idx == 0 -> BitmapDescriptorFactory.HUE_AZURE
                                                idx == stops.lastIndex -> BitmapDescriptorFactory.HUE_ORANGE
                                                else -> BitmapDescriptorFactory.HUE_BLUE
                                            }
                                        )
                                    )
                                }
                                if (stops.size > 1) {
                                    Polyline(
                                        points = stops.map { LatLng(it.latitude, it.longitude) },
                                        color = SunsetOrange,
                                        width = 8f
                                    )
                                }
                            }
                        } else {
                            VectorRoutePreview(stops = stops)
                        }
                    }
                }
            }

            // Action Buttons Row (Optimize + Navigate All)
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onOptimizeRoute,
                        enabled = stops.size > 2,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.5f))
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoFixHigh,
                            contentDescription = null,
                            tint = RoyalBlue,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Optimize", color = RoyalBlue, fontWeight = FontWeight.Bold)
                    }
                    Button(
                        onClick = { RouteOptimizer.openMultiStopInGoogleMaps(context, stops) },
                        enabled = stops.size >= 2,
                        modifier = Modifier
                            .weight(1.2f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SunsetOrange,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Directions,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Navigate All", fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Stops Header
            item {
                Text(
                    text = "Planned Stop Sequence",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (stops.isEmpty()) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(22.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        EmptyStateView(
                            icon = Icons.Rounded.Route,
                            title = "No stops planned",
                            subtitle = "Add pickup points, Dropora hubs, or relief drop locations.",
                            actionLabel = "Add First Stop",
                            onAction = { showAddDialog = true }
                        )
                    }
                }
            } else {
                itemsIndexed(stops, key = { _, stop -> stop.id }) { index, stop ->
                    val legKm = if (index > 0) summary.legsDistanceKm.getOrNull(index - 1) else null
                    RouteStopCard(
                        index = index,
                        totalStops = stops.size,
                        stop = stop,
                        legFromPreviousKm = legKm,
                        onMoveUp = { onMoveStop(stop.id, -1) },
                        onMoveDown = { onMoveStop(stop.id, 1) },
                        onToggleComplete = { onToggleCompleted(stop.id) },
                        onRemove = { onRemoveStop(stop.id) }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddRouteStopDialog(
            hubs = uiState.hubs,
            onDismiss = { showAddDialog = false },
            onAddStop = { label, address, lat, lng, type ->
                onAddStop(label, address, lat, lng, type)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun RouteHeroStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium,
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
private fun VectorRoutePreview(stops: List<RouteStop>) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(listOf(DeepNavy, Color(0xFF143475), RoyalBlue))
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val step = 40.dp.toPx()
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

            val minLat = (stops.minOf { it.latitude }) - 0.015
            val maxLat = (stops.maxOf { it.latitude }) + 0.015
            val minLng = (stops.minOf { it.longitude }) - 0.015
            val maxLng = (stops.maxOf { it.longitude }) + 0.015

            val points = stops.map { stop ->
                val nx = ((stop.longitude - minLng) / (maxLng - minLng).coerceAtLeast(0.01)).coerceIn(0.12, 0.88).toFloat()
                val ny = (1.0 - (stop.latitude - minLat) / (maxLat - minLat).coerceAtLeast(0.01)).coerceIn(0.20, 0.80).toFloat()
                Offset(nx * w, ny * h)
            }

            for (i in 0 until points.lastIndex) {
                drawLine(
                    color = SunsetOrange,
                    start = points[i],
                    end = points[i + 1],
                    strokeWidth = 3.5.dp.toPx(),
                    cap = StrokeCap.Round,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                )
            }

            points.forEachIndexed { idx, pt ->
                val isDone = stops[idx].isCompleted
                val col = when {
                    isDone -> StatusDelivered
                    idx == 0 -> CobaltBlue
                    idx == points.lastIndex -> SunsetOrange
                    else -> Color.White
                }
                drawCircle(color = col, radius = 10.dp.toPx(), center = pt)
                drawCircle(color = DeepNavy, radius = 4.dp.toPx(), center = pt)
            }
        }
        Surface(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(10.dp),
            shape = RoundedCornerShape(50),
            color = Color.Black.copy(alpha = 0.42f)
        ) {
            Text(
                text = "Route Path Preview",
                style = MaterialTheme.typography.labelSmall,
                color = Color.White,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
            )
        }
    }
}

@Composable
private fun RouteStopCard(
    index: Int,
    totalStops: Int,
    stop: RouteStop,
    legFromPreviousKm: Double?,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onToggleComplete: () -> Unit,
    onRemove: () -> Unit
) {
    val typeCol = stopTypeColor(stop.stopType)
    val badgeCol = when {
        stop.isCompleted -> StatusDelivered
        index == 0 -> RoyalBlue
        index == totalStops - 1 -> SunsetOrange
        else -> CobaltBlue
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (stop.isCompleted) StatusDelivered.copy(alpha = 0.4f)
            else MaterialTheme.colorScheme.outlineVariant
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(badgeCol),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = (index + 1).toString(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = Color.White
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stop.label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        textDecoration = if (stop.isCompleted) TextDecoration.LineThrough else null,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stop.address,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onToggleComplete, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = if (stop.isCompleted) Icons.Rounded.CheckCircle
                        else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = "Mark completed",
                        tint = if (stop.isCompleted) StatusDelivered else MaterialTheme.colorScheme.outline
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = typeCol.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = stop.stopType.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = typeCol,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    if (legFromPreviousKm != null) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "+${String.format(Locale.US, "%.1f km", legFromPreviousKm)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    } else {
                        Text(
                            text = "Origin",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoyalBlue,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onMoveUp,
                        enabled = index > 0,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up", modifier = Modifier.size(18.dp))
                    }
                    IconButton(
                        onClick = onMoveDown,
                        enabled = index < totalStops - 1,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down", modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onRemove, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.Rounded.DeleteOutline,
                            contentDescription = "Remove stop",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AddRouteStopDialog(
    hubs: List<DropHub>,
    onDismiss: () -> Unit,
    onAddStop: (label: String, address: String, lat: Double, lng: Double, type: StopType) -> Unit
) {
    var label by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(StopType.RELIEF_DROP) }
    var lat by remember { mutableDoubleStateOf(LocationHelper.DEFAULT_LAT + 0.015) }
    var lng by remember { mutableDoubleStateOf(LocationHelper.DEFAULT_LNG + 0.010) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Route Stop") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Quick pick a Dropora Hub:", style = MaterialTheme.typography.labelSmall)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(hubs, key = { it.id }) { hub ->
                        FilterChip(
                            selected = label == hub.name,
                            onClick = {
                                label = hub.name
                                address = hub.address
                                lat = hub.latitude
                                lng = hub.longitude
                                selectedType = StopType.HUB
                                error = null
                            },
                            label = { Text(hub.name.substringAfter("·").trim()) },
                            shape = RoundedCornerShape(50)
                        )
                    }
                }
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it; error = null },
                    label = { Text("Stop Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it; error = null },
                    label = { Text("Address / Landmark") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(StopType.entries) { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text(type.label) },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SunsetOrange,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                if (error != null) {
                    Text(
                        text = error.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (label.isBlank() || address.isBlank()) {
                        error = "Enter stop name and address"
                    } else {
                        onAddStop(label, address, lat, lng, selectedType)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = SunsetOrange,
                    contentColor = Color.White
                )
            ) {
                Text("Add Stop")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
