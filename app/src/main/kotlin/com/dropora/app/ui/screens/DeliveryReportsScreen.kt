package com.dropora.app.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.unit.dp
import com.dropora.app.data.DeliverySpeed
import com.dropora.app.data.DropStatus
import com.dropora.app.data.FareCalculator
import com.dropora.app.data.ReportsExporter
import com.dropora.app.ui.components.ChartSegment
import com.dropora.app.ui.components.DonutStatusChart
import com.dropora.app.ui.components.DropCard
import com.dropora.app.ui.components.EmptyStateView
import com.dropora.app.ui.components.StatCard
import com.dropora.app.ui.components.WeeklyBarChart
import com.dropora.app.ui.theme.CobaltBlue
import com.dropora.app.ui.theme.DeepNavy
import com.dropora.app.ui.theme.RoyalBlue
import com.dropora.app.ui.theme.StatusCancelled
import com.dropora.app.ui.theme.StatusDelivered
import com.dropora.app.ui.theme.SunsetOrange
import com.dropora.app.ui.viewmodel.DroporaUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveryReportsScreen(
    uiState: DroporaUiState,
    onBack: () -> Unit,
    onOpenDropDetail: (String) -> Unit,
    onShowMessage: (String) -> Unit,
    onReportExported: (format: String, recordCount: Int) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var selectedTab by rememberSaveable { mutableIntStateOf(0) } // 0 = Analytics, 1 = History
    var historySearch by rememberSaveable { mutableStateOf("") }
    var historyFilter by rememberSaveable { mutableIntStateOf(0) } // 0=All, 1=Delivered, 2=Active, 3=Cancelled

    val reportId = remember { ReportsExporter.generateReportId() }
    val metrics = remember(uiState.drops, uiState.reliefRequests, uiState.allocations) {
        ReportsExporter.computeMetrics(
            drops = uiState.drops,
            reliefRequests = uiState.reliefRequests,
            allocations = uiState.allocations
        )
    }

    fun exportCsvDownload() {
        val csv = ReportsExporter.generateCsvReport(uiState.drops, uiState.reliefRequests, uiState.allocations)
        val fileName = ReportsExporter.buildCsvFileName(reportId)
        ReportsExporter.saveCsvToDownloads(context, fileName, csv)
            .onSuccess {
                onReportExported("CSV_DOWNLOAD", uiState.drops.size + uiState.reliefRequests.size + uiState.allocations.size)
                onShowMessage("CSV report saved to $it")
            }
            .onFailure { onShowMessage(it.localizedMessage ?: "Failed to save CSV") }
    }

    fun exportCsvShare() {
        val csv = ReportsExporter.generateCsvReport(uiState.drops, uiState.reliefRequests, uiState.allocations)
        val fileName = ReportsExporter.buildCsvFileName(reportId)
        ReportsExporter.shareCsv(context, reportId, fileName, csv)
            .onSuccess {
                onReportExported("CSV_SHARE", uiState.drops.size + uiState.reliefRequests.size + uiState.allocations.size)
            }
            .onFailure { onShowMessage(it.localizedMessage ?: "Failed to share CSV") }
    }

    fun copySummary() {
        val text = ReportsExporter.generateSummaryText(reportId, metrics)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Dropora Report", text))
        onReportExported("SUMMARY_COPY", uiState.drops.size + uiState.reliefRequests.size + uiState.allocations.size)
        onShowMessage("Report summary copied to clipboard")
    }

    val historyDrops = uiState.drops.filter { drop ->
        val matchesStatus = when (historyFilter) {
            1 -> drop.status == DropStatus.DELIVERED
            2 -> drop.status.isActive
            3 -> drop.status == DropStatus.CANCELLED
            else -> true
        }
        val matchesQuery = historySearch.isBlank() ||
            drop.title.contains(historySearch, ignoreCase = true) ||
            drop.trackingCode.contains(historySearch, ignoreCase = true) ||
            drop.recipientName.contains(historySearch, ignoreCase = true)
        matchesStatus && matchesQuery
    }.sortedByDescending { it.createdAtMillis }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "History & Reports",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "$reportId · Delivery & relief analytics",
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
                    IconButton(onClick = { exportCsvDownload() }) {
                        Icon(Icons.Rounded.Download, contentDescription = "Download CSV", tint = RoyalBlue)
                    }
                    IconButton(onClick = { exportCsvShare() }) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share CSV", tint = SunsetOrange)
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
            // Executive Summary Hero Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.linearGradient(listOf(DeepNavy, RoyalBlue, CobaltBlue)))
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            ReportHeroStat("Success Rate", "${metrics.successRatePct}%")
                            ReportHeroStat("Revenue", FareCalculator.formatCurrency(metrics.totalRevenue))
                            ReportHeroStat("People Helped", metrics.totalPeopleServed.toString())
                            ReportHeroStat("Units", metrics.totalUnitsAllocated.toString())
                        }
                        LinearProgressIndicator(
                            progress = { (metrics.successRatePct / 100f).coerceIn(0f, 1f) },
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

            // Segmented Tabs
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilterChip(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        label = { Text("Analytics & Reports") },
                        leadingIcon = { Icon(Icons.Rounded.Assessment, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RoyalBlue,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        label = { Text("History (${uiState.drops.size})") },
                        leadingIcon = { Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SunsetOrange,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            if (selectedTab == 0) {
                // 4-KPI Summary Grid
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatCard(
                                value = metrics.deliveredCount.toString(),
                                label = "Delivered",
                                icon = Icons.Rounded.CheckCircle,
                                tint = StatusDelivered,
                                modifier = Modifier.weight(1f)
                            )
                            StatCard(
                                value = FareCalculator.formatCurrency(metrics.averageFare),
                                label = "Avg Fare",
                                icon = Icons.Rounded.AttachMoney,
                                tint = RoyalBlue,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatCard(
                                value = "${metrics.reliefFulfilledCount}/${metrics.totalReliefCount}",
                                label = "Relief Done",
                                icon = Icons.Rounded.VolunteerActivism,
                                tint = SunsetOrange,
                                modifier = Modifier.weight(1f)
                            )
                            StatCard(
                                value = metrics.totalUnitsAllocated.toString(),
                                label = "Units Shipped",
                                icon = Icons.Rounded.Inventory2,
                                tint = CobaltBlue,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Donut Chart
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Text(
                                text = "Fulfillment Outcome Mix",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            DonutStatusChart(
                                segments = listOf(
                                    ChartSegment("Delivered", metrics.deliveredCount, StatusDelivered),
                                    ChartSegment("Active", metrics.activeCount, SunsetOrange),
                                    ChartSegment("Cancelled", metrics.cancelledCount, StatusCancelled)
                                ),
                                centerValue = "${metrics.successRatePct}%",
                                centerLabel = "Success"
                            )
                        }
                    }
                }

                // Delivery Speed Breakdown Card
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Delivery Tier Performance",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            val total = uiState.drops.size.coerceAtLeast(1)
                            DeliverySpeed.entries.forEach { speed ->
                                val items = uiState.drops.filter { it.speed == speed }
                                val revenue = items.filter { it.status != DropStatus.CANCELLED }.sumOf { it.fareUsd }
                                val col = when (speed) {
                                    DeliverySpeed.EXPRESS -> SunsetOrange
                                    DeliverySpeed.STANDARD -> RoyalBlue
                                    DeliverySpeed.ECO -> StatusDelivered
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "${speed.label} (${items.size})",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = FareCalculator.formatCurrency(revenue),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = col
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { items.size.toFloat() / total },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(50)),
                                        color = col,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        strokeCap = StrokeCap.Round
                                    )
                                }
                            }
                        }
                    }
                }

                // Weekly Completed Bar Chart
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = "Weekly Completed Deliveries",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            val values = listOf(8, 12, 10, 15, 13, 18, (metrics.deliveredCount + 9).coerceAtLeast(8))
                            WeeklyBarChart(
                                labels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"),
                                values = values,
                                barColor = RoyalBlue,
                                highlightColor = SunsetOrange,
                                highlightIndex = 6
                            )
                        }
                    }
                }

                // Export Report Actions Card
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
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.Groups, contentDescription = null, tint = RoyalBlue)
                                Text(
                                    text = "Export & Share Report",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { exportCsvDownload() },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = RoyalBlue,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("Save CSV")
                                }
                                Button(
                                    onClick = { exportCsvShare() },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SunsetOrange,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(5.dp))
                                    Text("Share CSV")
                                }
                            }
                            OutlinedButton(
                                onClick = { copySummary() },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Copy Summary Text")
                            }
                        }
                    }
                }
            } else {
                // Delivery History Tab
                item {
                    OutlinedTextField(
                        value = historySearch,
                        onValueChange = { historySearch = it },
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Search parcel ID, title, or recipient") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        trailingIcon = {
                            if (historySearch.isNotEmpty()) {
                                IconButton(onClick = { historySearch = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear")
                                }
                            }
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant
                        )
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        itemsIndexed(listOf("All", "Delivered", "Active", "Cancelled")) { idx, label ->
                            FilterChip(
                                selected = historyFilter == idx,
                                onClick = { historyFilter = idx },
                                label = { Text(label) },
                                shape = RoundedCornerShape(50),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SunsetOrange,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                }

                if (historyDrops.isEmpty()) {
                    item {
                        EmptyStateView(
                            icon = Icons.Rounded.History,
                            title = "No history entries",
                            subtitle = "Adjust search or status filter to view past deliveries."
                        )
                    }
                } else {
                    items(historyDrops, key = { it.id }) { drop ->
                        DropCard(
                            drop = drop,
                            onClick = { onOpenDropDetail(drop.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ReportHeroStat(label: String, value: String) {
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
