package com.dropora.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.net.toUri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AssignmentTurnedIn
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dropora.app.data.LocationHelper
import com.dropora.app.data.RouteOptimizer
import com.dropora.app.data.RouteSheetFormatter
import com.dropora.app.data.RouteSheetPdfData
import com.dropora.app.data.RouteSheetPdfGenerator
import com.dropora.app.ui.theme.CobaltBlue
import com.dropora.app.ui.theme.DeepNavy
import com.dropora.app.ui.theme.RoyalBlue
import com.dropora.app.ui.theme.StatusDelivered
import com.dropora.app.ui.theme.SunsetOrange
import com.dropora.app.ui.viewmodel.DroporaUiState
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReliefRouteSheetScreen(
    uiState: DroporaUiState,
    onBack: () -> Unit,
    onToggleStopCompleted: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val sheetId = remember { RouteSheetFormatter.generateSheetId() }
    val generatedLabel = remember { RouteSheetFormatter.formatDateLabel() }

    val stops = uiState.routeStops
    val allocations = uiState.allocations
    val summary = remember(stops) { RouteOptimizer.calculateSummary(stops) }
    val activeVolunteer = uiState.volunteers.firstOrNull {
        it.name.equals(uiState.settings.userName, ignoreCase = true)
    } ?: uiState.volunteers.firstOrNull()
    val courierName = activeVolunteer?.name ?: uiState.settings.userName
    val vehicle = activeVolunteer?.vehicle ?: "EV Van"

    var loadedIds by remember { mutableStateOf(allocations.map { it.id }.toSet()) }
    var dispatchNotes by rememberSaveable { mutableStateOf("Handle medical & water packs upright. Confirm OTP/signature at shelters.") }
    var signedBy by rememberSaveable { mutableStateOf("") }
    var showVerifiedDialog by remember { mutableStateOf(false) }

    val completedStops = stops.count { it.isCompleted }
    val cargoChecked = allocations.count { it.id in loadedIds }
    val totalChecks = (stops.size + allocations.size).coerceAtLeast(1)
    val overallProgress = (completedStops + cargoChecked).toFloat() / totalChecks

    fun buildManifest(): String = RouteSheetFormatter.generateManifestText(
        sheetId = sheetId,
        courierName = courierName,
        vehicle = vehicle,
        stops = stops,
        allocations = allocations,
        loadedAllocationIds = loadedIds,
        notes = dispatchNotes,
        signedBy = signedBy
    )

    fun shareManifest() {
        val text = buildManifest()
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Dropora Route Sheet $sheetId")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Share Delivery Route Sheet"))
        }
    }

    fun copyManifest() {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Dropora Route Sheet", buildManifest()))
        onShowMessage("Route sheet $sheetId copied to clipboard")
    }

    fun buildPdfData() = RouteSheetPdfData(
        sheetId = sheetId,
        generatedLabel = generatedLabel,
        courierName = courierName,
        vehicle = vehicle,
        stops = stops,
        allocations = allocations,
        loadedAllocationIds = loadedIds,
        notes = dispatchNotes,
        signedBy = signedBy
    )

    fun downloadPdf() {
        val fileName = RouteSheetPdfGenerator.buildPdfFileName(sheetId)
        val result = runCatching {
            val bytes = RouteSheetPdfGenerator.generatePdfBytes(buildPdfData())
            RouteSheetPdfGenerator.saveToDownloads(context, fileName, bytes).getOrThrow()
        }
        result.onSuccess { savedPath ->
            onShowMessage("PDF saved to $savedPath")
        }.onFailure { err ->
            onShowMessage(err.localizedMessage ?: "Failed to save PDF")
        }
    }

    fun sharePdf() {
        val fileName = RouteSheetPdfGenerator.buildPdfFileName(sheetId)
        val result = runCatching {
            val bytes = RouteSheetPdfGenerator.generatePdfBytes(buildPdfData())
            RouteSheetPdfGenerator.sharePdf(context, sheetId, fileName, bytes).getOrThrow()
        }
        result.onFailure { err ->
            onShowMessage(err.localizedMessage ?: "Failed to share PDF")
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Delivery Route Sheet",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "$sheetId · Smart relief manifest",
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
                    IconButton(onClick = { copyManifest() }) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy text")
                    }
                    IconButton(onClick = { downloadPdf() }) {
                        Icon(Icons.Rounded.Download, contentDescription = "Download PDF", tint = RoyalBlue)
                    }
                    IconButton(onClick = { sharePdf() }) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share PDF", tint = SunsetOrange)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Manifest Hero Summary Card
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
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    color = SunsetOrange,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Rounded.AssignmentTurnedIn,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = sheetId,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = Color.White
                                    )
                                    Text(
                                        text = generatedLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFFDBEAFE)
                                    )
                                }
                            }
                            Surface(
                                color = Color.White.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "${(overallProgress * 100).toInt()}% ready",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFED7AA),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            SheetStat("Courier", courierName.substringBefore(" "))
                            SheetStat("Vehicle", vehicle.substringBefore(" "))
                            SheetStat("Distance", String.format(Locale.US, "%.1f km", summary.totalDistanceKm))
                            SheetStat("ETA", "${summary.estimatedMinutes}m")
                        }

                        LinearProgressIndicator(
                            progress = { overallProgress },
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

            // Quick PDF Download & Share Buttons
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { downloadPdf() },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoyalBlue,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Download PDF")
                        }
                        Button(
                            onClick = { sharePdf() },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SunsetOrange,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Rounded.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share PDF")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { copyManifest() },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Copy Text")
                        }
                        OutlinedButton(
                            onClick = { shareManifest() },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Share Text")
                        }
                    }
                }
            }

            // Cargo Load Checklist
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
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
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = RoyalBlue)
                                Text(
                                    text = "Cargo Load Checklist",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Text(
                                text = "$cargoChecked/${allocations.size} loaded",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (cargoChecked == allocations.size) StatusDelivered else SunsetOrange,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        if (allocations.isEmpty()) {
                            Text(
                                text = "No relief allocations assigned yet.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            allocations.forEachIndexed { idx, alc ->
                                val checked = alc.id in loadedIds
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            loadedIds = if (checked) loadedIds - alc.id else loadedIds + alc.id
                                        },
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = {
                                            loadedIds = if (it) loadedIds + alc.id else loadedIds - alc.id
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = StatusDelivered)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${alc.quantity} ${alc.unit} · ${alc.resourceName}",
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            textDecoration = if (checked) TextDecoration.LineThrough else null
                                        )
                                        Text(
                                            text = "${alc.allocationCode} → ${alc.requesterName} (${alc.hubName})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (idx < allocations.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                }
            }

            // Stop-by-Stop Checklist Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.LocalShipping, contentDescription = null, tint = SunsetOrange)
                        Text(
                            text = "Stop-by-Stop Delivery Sheet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = "$completedStops/${stops.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = RoyalBlue,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            itemsIndexed(stops, key = { _, stop -> stop.id }) { index, stop ->
                val legKm = if (index > 0) summary.legsDistanceKm.getOrNull(index - 1) ?: 0.0 else 0.0
                val linkedRelief = uiState.reliefRequests.firstOrNull { req ->
                    stop.label.contains(req.location.substringBefore(","), ignoreCase = true) ||
                        req.location.contains(stop.label.substringBefore(" "), ignoreCase = true)
                }
                val phone = linkedRelief?.contactPhone ?: uiState.settings.userPhone

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (stop.isCompleted) StatusDelivered.copy(alpha = 0.45f)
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
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(
                                        when {
                                            stop.isCompleted -> StatusDelivered
                                            index == 0 -> RoyalBlue
                                            index == stops.lastIndex -> SunsetOrange
                                            else -> CobaltBlue
                                        }
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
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
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            IconButton(onClick = { onToggleStopCompleted(stop.id) }) {
                                Icon(
                                    imageVector = if (stop.isCompleted) Icons.Rounded.CheckCircle
                                    else Icons.Rounded.RadioButtonUnchecked,
                                    contentDescription = "Mark stop done",
                                    tint = if (stop.isCompleted) StatusDelivered else MaterialTheme.colorScheme.outline
                                )
                            }
                        }

                        if (linkedRelief != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "${linkedRelief.requestCode} · ${linkedRelief.itemsNeeded}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (index == 0) "Origin · ${stop.stopType.label}"
                                else "+${String.format(Locale.US, "%.1f km", legKm)} · ${stop.stopType.label}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(
                                    onClick = {
                                        val dialIntent = Intent(
                                            Intent.ACTION_DIAL,
                                            "tel:${Uri.encode(phone)}".toUri()
                                        )
                                        runCatching { context.startActivity(dialIntent) }
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Call,
                                        contentDescription = "Call contact",
                                        tint = RoyalBlue,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        LocationHelper.openInGoogleMaps(
                                            context,
                                            stop.latitude,
                                            stop.longitude,
                                            stop.label
                                        )
                                    },
                                    modifier = Modifier.size(34.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Directions,
                                        contentDescription = "Navigate to stop",
                                        tint = SunsetOrange,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Dispatch Notes & Coordinator Sign-Off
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
                            text = "Dispatch Notes & Sign-Off",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedTextField(
                            value = dispatchNotes,
                            onValueChange = { dispatchNotes = it },
                            label = { Text("Delivery / Handling Instructions") },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = signedBy,
                            onValueChange = { signedBy = it },
                            label = { Text("Verified / Signed By") },
                            placeholder = { Text("Coordinator or recipient name") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Button(
                            onClick = { showVerifiedDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SunsetOrange,
                                contentColor = Color.White
                            )
                        ) {
                            Icon(Icons.Rounded.AssignmentTurnedIn, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Verify & Finalize Route Sheet",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    if (showVerifiedDialog) {
        AlertDialog(
            onDismissRequest = { showVerifiedDialog = false },
            icon = {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(CircleShape)
                        .background(StatusDelivered.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StatusDelivered, modifier = Modifier.size(32.dp))
                }
            },
            title = { Text("Route Sheet Verified!") },
            text = {
                Text(
                    text = "$sheetId verified with $completedStops/${stops.size} stops completed and $cargoChecked/${allocations.size} cargo items loaded.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showVerifiedDialog = false
                        sharePdf()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SunsetOrange,
                        contentColor = Color.White
                    )
                ) {
                    Text("Share PDF")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showVerifiedDialog = false
                        downloadPdf()
                    }
                ) {
                    Text("Download PDF")
                }
            }
        )
    }
}

@Composable
private fun SheetStat(label: String, value: String) {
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
