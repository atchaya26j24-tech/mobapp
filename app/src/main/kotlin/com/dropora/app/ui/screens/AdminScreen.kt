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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import com.dropora.app.ui.components.RoleBadge
import com.dropora.app.ui.components.StatCard
import com.dropora.app.ui.components.StatusBadge
import com.dropora.app.ui.components.statusColor
import com.dropora.app.ui.theme.CobaltBlue
import com.dropora.app.ui.theme.DeepNavy
import com.dropora.app.ui.theme.RoyalBlue
import com.dropora.app.ui.theme.StatusCancelled
import com.dropora.app.ui.theme.StatusDelivered
import com.dropora.app.ui.theme.SunsetOrange
import com.dropora.app.ui.viewmodel.DroporaUiState

@Composable
fun AdminScreen(
    uiState: DroporaUiState,
    onAssignVolunteer: (dropId: String, volunteerName: String?) -> Unit,
    onAdvanceStatus: (String) -> Unit,
    onToggleHubOpen: (String) -> Unit,
    onAdjustHubLockers: (hubId: String, delta: Int) -> Unit,
    onOpenDropDetail: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedSection by rememberSaveable { mutableIntStateOf(0) } // 0=Orders, 1=Hubs, 2=Overview
    var assignTarget by remember { mutableStateOf<DropItem?>(null) }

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
                        text = "Admin Console",
                        style = MaterialTheme.typography.headlineMedium
                    )
                    Text(
                        text = "Fleet, hubs & volunteer operations",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                RoleBadge(role = UserRole.ADMIN)
            }
        }

        // Operations KPI Hero Banner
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
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            color = SunsetOrange,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column {
                            Text(
                                text = "Live Network Health",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White
                            )
                            Text(
                                text = "${uiState.unassignedActiveDrops.size} unassigned · ${uiState.openHubsCount}/${uiState.hubs.size} hubs open",
                                style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFFDBEAFE)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        StatCard(
                            value = uiState.drops.size.toString(),
                            label = "Orders",
                            icon = Icons.Rounded.Inventory2,
                            tint = RoyalBlue,
                            modifier = Modifier.weight(1f)
                        )
                        StatCard(
                            value = FareCalculator.formatCurrency(uiState.totalSpent),
                            label = "Revenue",
                            icon = Icons.Rounded.AttachMoney,
                            tint = SunsetOrange,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        // Section Chips
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Orders", "Hubs", "Overview").forEachIndexed { index, label ->
                    FilterChip(
                        selected = selectedSection == index,
                        onClick = { selectedSection = index },
                        label = { Text(label) },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (index == 0) SunsetOrange else RoyalBlue,
                            selectedLabelColor = Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        when (selectedSection) {
            0 -> {
                items(uiState.drops, key = { it.id }) { drop ->
                    AdminOrderCard(
                        drop = drop,
                        onAssignClick = { assignTarget = drop },
                        onAdvance = { onAdvanceStatus(drop.id) },
                        onClick = { onOpenDropDetail(drop.id) }
                    )
                }
            }
            1 -> {
                items(uiState.hubs, key = { it.id }) { hub ->
                    AdminHubControlCard(
                        hub = hub,
                        onToggleOpen = { onToggleHubOpen(hub.id) },
                        onDecrement = { onAdjustHubLockers(hub.id, -1) },
                        onIncrement = { onAdjustHubLockers(hub.id, 1) }
                    )
                }
            }
            else -> {
                // Status Breakdown Card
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
                                text = "Shipment Status Breakdown",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            val total = uiState.drops.size.coerceAtLeast(1)
                            DropStatus.entries.forEach { status ->
                                val count = uiState.drops.count { it.status == status }
                                val fraction = count.toFloat() / total
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = status.label,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Text(
                                            text = "$count (${(fraction * 100).toInt()}%)",
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = statusColor(status)
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { fraction },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(50)),
                                        color = statusColor(status),
                                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                        strokeCap = StrokeCap.Round
                                    )
                                }
                            }
                        }
                    }
                }

                // Volunteer Roster Summary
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
                            Text(
                                text = "Active Volunteer Roster",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            uiState.volunteerRoster.forEach { volunteer ->
                                val assignedCount = uiState.drops.count {
                                    it.assignedVolunteer.equals(volunteer, ignoreCase = true) && it.status.isActive
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocalShipping,
                                            contentDescription = null,
                                            tint = SunsetOrange,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(volunteer, style = MaterialTheme.typography.bodyMedium)
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (assignedCount > 0) MaterialTheme.colorScheme.primaryContainer
                                        else MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = if (assignedCount > 0) "$assignedCount active" else "Available",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (assignedCount > 0) MaterialTheme.colorScheme.primary
                                            else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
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
