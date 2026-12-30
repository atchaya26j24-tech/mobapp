package com.dropora.app.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dropora.app.data.DropHub
import com.dropora.app.data.DropItem
import com.dropora.app.data.DropStatus
import com.dropora.app.data.FareCalculator
import com.dropora.app.data.UserRole
import com.dropora.app.ui.components.ChartSegment
import com.dropora.app.ui.components.DonutStatusChart
import com.dropora.app.ui.components.FirebaseSyncCard
import com.dropora.app.ui.components.RoleBadge
import com.dropora.app.ui.components.StatCard
import com.dropora.app.ui.components.StatusBadge
import com.dropora.app.ui.components.WeeklyBarChart
import com.dropora.app.ui.components.statusColor
import com.dropora.app.ui.theme.CobaltBlue
import com.dropora.app.ui.theme.DeepNavy
import com.dropora.app.ui.theme.RoyalBlue
import com.dropora.app.ui.theme.StatusCancelled
import com.dropora.app.ui.theme.StatusDelivered
import com.dropora.app.ui.theme.StatusInTransit
import com.dropora.app.ui.theme.StatusOutForDelivery
import com.dropora.app.ui.theme.StatusPlaced
import com.dropora.app.ui.theme.SunsetOrange
import com.dropora.app.ui.viewmodel.DroporaUiState

@Composable
fun AdminScreen(
    uiState: DroporaUiState,
    onAssignVolunteer: (dropId: String, volunteerName: String?) -> Unit,
    onAdvanceStatus: (String) -> Unit,
    onToggleHubOpen: (String) -> Unit,
    onAdjustHubLockers: (hubId: String, delta: Int) -> Unit,
    onAdvanceReliefStatus: (String) -> Unit = {},
    onOpenReliefManagement: () -> Unit = {},
    onOpenReliefResources: () -> Unit = {},
    onOpenVolunteerManagement: () -> Unit = {},
    onOpenAllocations: () -> Unit = {},
    onOpenReports: () -> Unit = {},
    onSyncCloud: () -> Unit = {},
    onOpenDropDetail: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSection by rememberSaveable { mutableIntStateOf(0) } // 0=Dashboard, 1=Orders, 2=Hubs
    var orderSearch by rememberSaveable { mutableStateOf("") }
    var unassignedOnly by rememberSaveable { mutableStateOf(false) }
    var assignTarget by remember { mutableStateOf<DropItem?>(null) }

    val unassignedCount = uiState.unassignedActiveDrops.size
    val totalFreeLockers = uiState.hubs.sumOf { it.availableLockers }
    val totalLockers = uiState.hubs.sumOf { it.totalLockers }.coerceAtLeast(1)

    val filteredOrders = uiState.drops.filter { drop ->
        val matchesUnassigned = !unassignedOnly || (drop.status.isActive && drop.assignedVolunteer == null)
        val matchesQuery = orderSearch.isBlank() ||
            drop.title.contains(orderSearch, ignoreCase = true) ||
            drop.trackingCode.contains(orderSearch, ignoreCase = true) ||
            drop.recipientName.contains(orderSearch, ignoreCase = true)
        matchesUnassigned && matchesQuery
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Admin Dashboard",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Live operations, fleet analytics & hub controls",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                RoleBadge(role = UserRole.ADMIN)
            }
        }

        // Executive Hero Banner
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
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
                                        imageVector = Icons.Rounded.AdminPanelSettings,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = "Network Command Center",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                Text(
                                    text = "$totalFreeLockers/$totalLockers lockers free · ${uiState.openHubsCount}/${uiState.hubs.size} hubs open",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFDBEAFE)
                                )
                            }
                        }
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                                    contentDescription = null,
                                    tint = Color(0xFFFED7AA),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "+18%",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // 2 Quick Jump Action Pills
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    unassignedOnly = true
                                    selectedSection = 1
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = if (unassignedCount > 0) SunsetOrange else Color.White.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = if (unassignedCount > 0) "$unassignedCount Unassigned →" else "All Assigned ✓",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onOpenReliefResources() },
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = if (uiState.lowStockResourcesCount > 0) "Resources (${uiState.lowStockResourcesCount} low) →"
                                else "Resources →",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                            )
                        }
                    }
                }
            }
        }

        // Section Filter Tabs
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Dashboard", "Orders (${uiState.drops.size})", "Hubs (${uiState.hubs.size})")
                    .forEachIndexed { index, label ->
                        FilterChip(
                            selected = selectedSection == index,
                            onClick = { selectedSection = index },
                            label = { Text(label, maxLines = 1) },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = if (index == 0) RoyalBlue else SunsetOrange,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.weight(1f)
                        )
                    }
            }
        }

        when (selectedSection) {
            0 -> {
                // 4-KPI Grid
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatCard(
                                value = uiState.drops.size.toString(),
                                label = "Total Orders",
                                icon = Icons.Rounded.Inventory2,
                                tint = RoyalBlue,
                                modifier = Modifier.weight(1f)
                            )
                            StatCard(
                                value = uiState.activeDrops.size.toString(),
                                label = "Active Fleet",
                                icon = Icons.Rounded.LocalShipping,
                                tint = SunsetOrange,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatCard(
                                value = "${uiState.openHubsCount}/${uiState.hubs.size}",
                                label = "Open Hubs",
                                icon = Icons.Rounded.Storefront,
                                tint = CobaltBlue,
                                modifier = Modifier.weight(1f)
                            )
                            StatCard(
                                value = FareCalculator.formatCurrency(uiState.totalSpent),
                                label = "Revenue",
                                icon = Icons.Rounded.AttachMoney,
                                tint = StatusDelivered,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Donut Chart — Live Order Distribution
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
                                text = "Live Order Distribution",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            val segments = listOf(
                                ChartSegment("Delivered", uiState.drops.count { it.status == DropStatus.DELIVERED }, StatusDelivered),
                                ChartSegment("Out for Drop", uiState.drops.count { it.status == DropStatus.OUT_FOR_DELIVERY }, StatusOutForDelivery),
                                ChartSegment("In Transit", uiState.drops.count { it.status == DropStatus.IN_TRANSIT }, StatusInTransit),
                                ChartSegment("Placed / Picked", uiState.drops.count { it.status == DropStatus.PLACED || it.status == DropStatus.PICKED_UP }, StatusPlaced),
                                ChartSegment("Cancelled", uiState.drops.count { it.status == DropStatus.CANCELLED }, StatusCancelled)
                            )
                            DonutStatusChart(
                                segments = segments,
                                centerValue = uiState.drops.size.toString(),
                                centerLabel = "Orders"
                            )
                        }
                    }
                }

                // Weekly Bar Chart — Volume Trend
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Weekly Drop Volume",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Peak day highlighted in orange",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    shape = RoundedCornerShape(50)
                                ) {
                                    Text(
                                        text = "Today: ${uiState.drops.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                            val weeklyCounts = listOf(11, 16, 14, 21, 18, 25, (uiState.drops.size + 14).coerceAtLeast(12))
                            WeeklyBarChart(
                                labels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"),
                                values = weeklyCounts,
                                barColor = RoyalBlue,
                                highlightColor = SunsetOrange,
                                highlightIndex = weeklyCounts.indices.maxByOrNull { weeklyCounts[it] } ?: 6
                            )
                        }
                    }
                }

                // Volunteer Leaderboard & Workload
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
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Volunteer Roster & Workload",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(onClick = onOpenVolunteerManagement) {
                                    Text("Manage All")
                                }
                            }
                            uiState.volunteerRoster.forEachIndexed { idx, volunteer ->
                                val activeCount = uiState.drops.count {
                                    it.assignedVolunteer.equals(volunteer, ignoreCase = true) && it.status.isActive
                                }
                                val doneCount = uiState.drops.count {
                                    it.assignedVolunteer.equals(volunteer, ignoreCase = true) && it.status == DropStatus.DELIVERED
                                }
                                val loadFraction = (activeCount.toFloat() / 3f).coerceIn(0.08f, 1f)
                                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(32.dp)
                                                    .clip(CircleShape)
                                                    .background(if (idx % 2 == 0) RoyalBlue else SunsetOrange),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    text = volunteer.first().toString(),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Column {
                                                Text(
                                                    volunteer,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    "$doneCount completed · $activeCount active",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (activeCount > 0) MaterialTheme.colorScheme.secondaryContainer
                                            else MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            Text(
                                                text = if (activeCount > 0) "On Duty" else "Ready",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = if (activeCount > 0) SunsetOrange else RoyalBlue,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                    LinearProgressIndicator(
                                        progress = { if (activeCount == 0) 0f else loadFraction },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(50)),
                                        color = if (activeCount > 0) SunsetOrange else StatusDelivered,
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        strokeCap = StrokeCap.Round
                                    )
                                }
                                if (idx < uiState.volunteerRoster.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                }
                            }
                        }
                    }
                }
                // Firebase Cloud Sync Status
                item {
                    FirebaseSyncCard(
                        syncState = uiState.firebaseSyncState,
                        onSyncNow = onSyncCloud
                    )
                }
                // Community Relief Requests Summary
                if (uiState.reliefRequests.isNotEmpty()) {
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenReports),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                            ),
                            border = BorderStroke(1.dp, SunsetOrange.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        color = SunsetOrange,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Assessment,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = "History & Reports",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "Analytics, delivery ledger & CSV export",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = "View →",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = SunsetOrange,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(onClick = onOpenAllocations),
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                            ),
                            border = BorderStroke(1.dp, RoyalBlue.copy(alpha = 0.25f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Surface(
                                        color = RoyalBlue,
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Inventory2,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }
                                    Column {
                                        Text(
                                            text = "Material Allocation",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${uiState.totalAllocatedUnits} units allocated · ${uiState.activeAllocationsCount} active",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = "Open →",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = RoyalBlue,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(22.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, SunsetOrange.copy(alpha = 0.35f))
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Relief Requests",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.secondaryContainer,
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Text(
                                                text = "${uiState.openReliefRequestsCount} open",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = SunsetOrange,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                            )
                                        }
                                        TextButton(onClick = onOpenReliefManagement) {
                                            Text("Manage All")
                                        }
                                    }
                                }
                                uiState.reliefRequests.forEachIndexed { rIdx, req ->
                                    val urgColor = reliefUrgencyColor(req.urgency)
                                    val nextStep = req.status.nextStatus()
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "${req.requestCode} · ${req.category.label}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "${req.requesterName} · ${req.peopleAffected} people",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Surface(
                                                color = urgColor.copy(alpha = 0.14f),
                                                shape = RoundedCornerShape(50)
                                            ) {
                                                Text(
                                                    text = req.urgency.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = urgColor,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = req.itemsNeeded,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Status: ${req.status.label}",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = RoyalBlue
                                            )
                                            if (nextStep != null) {
                                                TextButton(onClick = { onAdvanceReliefStatus(req.id) }) {
                                                    Text(
                                                        text = "Mark ${nextStep.label} →",
                                                        color = SunsetOrange,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (rIdx < uiState.reliefRequests.lastIndex) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // Orders Search + Unassigned Filter
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = orderSearch,
                            onValueChange = { orderSearch = it },
                            modifier = Modifier.fillMaxWidth(),
                            placeholder = { Text("Search order ID, item, or recipient") },
                            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                            trailingIcon = {
                                if (orderSearch.isNotEmpty()) {
                                    IconButton(onClick = { orderSearch = "" }) {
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
                        FilterChip(
                            selected = unassignedOnly,
                            onClick = { unassignedOnly = !unassignedOnly },
                            label = { Text("Unassigned Only ($unassignedCount)") },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SunsetOrange,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }

                items(filteredOrders, key = { it.id }) { drop ->
                    AdminOrderCard(
                        drop = drop,
                        onAssignClick = { assignTarget = drop },
                        onAdvance = { onAdvanceStatus(drop.id) },
                        onClick = { onOpenDropDetail(drop.id) }
                    )
                }
            }

            else -> {
                // Hubs Summary Card
                item {
                    val usedPct = (((totalLockers - totalFreeLockers).toFloat() / totalLockers) * 100).toInt()
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Overall Locker Capacity",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "$usedPct% occupied",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SunsetOrange
                                )
                            }
                            LinearProgressIndicator(
                                progress = { usedPct / 100f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(50)),
                                color = SunsetOrange,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                strokeCap = StrokeCap.Round
                            )
                        }
                    }
                }

                items(uiState.hubs, key = { it.id }) { hub ->
                    AdminHubControlCard(
                        hub = hub,
                        onToggleOpen = { onToggleHubOpen(hub.id) },
                        onDecrement = { onAdjustHubLockers(hub.id, -1) },
                        onIncrement = { onAdjustHubLockers(hub.id, 1) }
                    )
                }
            }
        }
    }

    // Assign Volunteer Dialog
    val target = assignTarget
    if (target != null) {
        AlertDialog(
            onDismissRequest = { assignTarget = null },
            title = { Text("Assign ${target.trackingCode}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Choose a volunteer courier for \"${target.title}\":",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    uiState.volunteerRoster.forEach { volunteer ->
                        val isCurrent = target.assignedVolunteer.equals(volunteer, ignoreCase = true)
                        OutlinedButton(
                            onClick = {
                                onAssignVolunteer(target.id, volunteer)
                                assignTarget = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                width = if (isCurrent) 1.5.dp else 1.dp,
                                color = if (isCurrent) SunsetOrange else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Text(
                                text = if (isCurrent) "$volunteer (Assigned)" else volunteer,
                                color = if (isCurrent) SunsetOrange else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                    if (target.assignedVolunteer != null) {
                        TextButton(
                            onClick = {
                                onAssignVolunteer(target.id, null)
                                assignTarget = null
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Unassign Volunteer", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { assignTarget = null }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
private fun AdminOrderCard(
    drop: DropItem,
    onAssignClick: () -> Unit,
    onAdvance: () -> Unit,
    onClick: () -> Unit
) {
    val nextStatus = drop.status.nextStatus()
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = drop.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${drop.trackingCode} · ${drop.assignedVolunteer ?: "Unassigned"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (drop.assignedVolunteer == null) SunsetOrange
                        else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusBadge(status = drop.status)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onAssignClick,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PersonAdd,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(if (drop.assignedVolunteer == null) "Assign" else "Reassign")
                }
                if (nextStatus != null) {
                    Button(
                        onClick = onAdvance,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SunsetOrange,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.FastForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(nextStatus.shortLabel, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminHubControlCard(
    hub: DropHub,
    onToggleOpen: () -> Unit,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit
) {
    val openColor = if (hub.isOpenNow) StatusDelivered else StatusCancelled
    val freeFraction = if (hub.totalLockers > 0) hub.availableLockers.toFloat() / hub.totalLockers else 0f

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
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
                    Icon(
                        imageVector = Icons.Rounded.Storefront,
                        contentDescription = null,
                        tint = openColor
                    )
                    Column {
                        Text(hub.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            text = if (hub.isOpenNow) "Open · ${hub.hours}" else "Closed by Admin",
                            style = MaterialTheme.typography.bodySmall,
                            color = openColor
                        )
                    }
                }
                Switch(checked = hub.isOpenNow, onCheckedChange = { onToggleOpen() })
            }

            LinearProgressIndicator(
                progress = { freeFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50)),
                color = if (hub.isOpenNow) RoyalBlue else StatusCancelled,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                strokeCap = StrokeCap.Round
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Available Lockers",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onDecrement, enabled = hub.availableLockers > 0) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease lockers")
                    }
                    Text(
                        text = "${hub.availableLockers}/${hub.totalLockers}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onIncrement, enabled = hub.availableLockers < hub.totalLockers) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase lockers")
                    }
                }
            }
        }
    }
}
