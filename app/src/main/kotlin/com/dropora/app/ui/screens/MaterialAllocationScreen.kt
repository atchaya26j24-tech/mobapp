package com.dropora.app.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.dropora.app.data.AllocationStatus
import com.dropora.app.data.MaterialAllocation
import com.dropora.app.data.UserRole
import com.dropora.app.ui.components.EmptyStateView
import com.dropora.app.ui.theme.CobaltBlue
import com.dropora.app.ui.theme.RoyalBlue
import com.dropora.app.ui.theme.StatusDelivered
import com.dropora.app.ui.theme.SunsetOrange
import com.dropora.app.ui.viewmodel.DroporaUiState

private fun allocationColor(status: AllocationStatus): Color = when (status) {
    AllocationStatus.ALLOCATED -> RoyalBlue
    AllocationStatus.DISPATCHED -> SunsetOrange
    AllocationStatus.DELIVERED -> StatusDelivered
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MaterialAllocationScreen(
    uiState: DroporaUiState,
    onBack: () -> Unit,
    onAllocate: (requestId: String, resourceId: String, quantity: Int, volunteerName: String?) -> Result<MaterialAllocation>,
    onAdvanceStatus: (String) -> Unit,
    onDeleteAllocation: (String) -> Unit,
    modifier: Modifier = Modifier,
    onOpenRouteSheet: () -> Unit = {}
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedStatus by rememberSaveable { mutableStateOf<AllocationStatus?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<MaterialAllocation?>(null) }

    val canEdit = uiState.settings.role == UserRole.ADMIN || uiState.settings.role == UserRole.VOLUNTEER
    val all = uiState.allocations
    val deliveredCount = all.count { it.status == AllocationStatus.DELIVERED }
    val dispatchedCount = all.count { it.status == AllocationStatus.DISPATCHED }

    val filtered = all.filter { alc ->
        val matchesStatus = selectedStatus == null || alc.status == selectedStatus
        val matchesQuery = searchQuery.isBlank() ||
            alc.allocationCode.contains(searchQuery, ignoreCase = true) ||
            alc.resourceName.contains(searchQuery, ignoreCase = true) ||
            alc.requestCode.contains(searchQuery, ignoreCase = true) ||
            alc.requesterName.contains(searchQuery, ignoreCase = true) ||
            (alc.assignedVolunteer?.contains(searchQuery, ignoreCase = true) == true)
        matchesStatus && matchesQuery
    }.sortedByDescending { it.allocatedAtMillis }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Material Allocation",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "Assign inventory stock to relief requests",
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
                            text = "Sheet",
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
            if (canEdit) {
                FloatingActionButton(
                    onClick = { showCreateDialog = true },
                    containerColor = SunsetOrange,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Allocate material")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // KPI Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AllocationKpi("Records", all.size.toString(), RoyalBlue, Modifier.weight(1f))
                AllocationKpi("Units", uiState.totalAllocatedUnits.toString(), CobaltBlue, Modifier.weight(1f))
                AllocationKpi("Transit", dispatchedCount.toString(), SunsetOrange, Modifier.weight(1f))
                AllocationKpi("Delivered", deliveredCount.toString(), StatusDelivered, Modifier.weight(1f))
            }

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                placeholder = { Text("Search code, resource, request, or courier") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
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

            // Status Filter Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedStatus == null,
                        onClick = { selectedStatus = null },
                        label = { Text("All") },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RoyalBlue,
                            selectedLabelColor = Color.White
                        )
                    )
                }
                items(AllocationStatus.entries) { status ->
                    FilterChip(
                        selected = selectedStatus == status,
                        onClick = {
                            selectedStatus = if (selectedStatus == status) null else status
                        },
                        label = { Text(status.label) },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = allocationColor(status),
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            // Allocation List
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 92.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (filtered.isEmpty()) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(22.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            EmptyStateView(
                                icon = Icons.Rounded.Inventory2,
                                title = "No allocations yet",
                                subtitle = "Allocate relief inventory directly to open community requests.",
                                actionLabel = if (canEdit) "New Allocation" else null,
                                onAction = if (canEdit) ({ showCreateDialog = true }) else null
                            )
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { alc ->
                        AllocationCard(
                            allocation = alc,
                            canEdit = canEdit,
                            onAdvance = { onAdvanceStatus(alc.id) },
                            onDeleteClick = { deleteTarget = alc }
                        )
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        NewAllocationDialog(
            uiState = uiState,
            onDismiss = { showCreateDialog = false },
            onConfirm = { reqId, resId, qty, vol ->
                val result = onAllocate(reqId, resId, qty, vol)
                if (result.isSuccess) {
                    showCreateDialog = false
                }
                result.exceptionOrNull()?.message
            }
        )
    }

    val removing = deleteTarget
    if (removing != null) {
        val willRefund = removing.status == AllocationStatus.ALLOCATED
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Remove ${removing.allocationCode}?") },
            text = {
                Text(
                    if (willRefund) {
                        "This allocation has not been dispatched yet. Removing it will restore ${removing.quantity} ${removing.unit} back to ${removing.resourceName}."
                    } else {
                        "Remove this ${removing.status.label.lowercase()} allocation record from history?"
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteAllocation(removing.id)
                        deleteTarget = null
                    }
                ) {
                    Text(
                        text = if (willRefund) "Remove & Restore Stock" else "Remove",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun AllocationKpi(
    label: String,
    value: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = color
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun AllocationCard(
    allocation: MaterialAllocation,
    canEdit: Boolean,
    onAdvance: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val accent = allocationColor(allocation.status)
    val nextStatus = allocation.status.nextStatus()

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
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = reliefCategoryIcon(allocation.category),
                            contentDescription = allocation.category.label,
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = allocation.resourceName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${allocation.allocationCode} → ${allocation.requestCode}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "${allocation.quantity} ${allocation.unit}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = SunsetOrange,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
                if (canEdit) {
                    IconButton(onClick = onDeleteClick, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete allocation",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Linked requester, hub & volunteer metadata
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Person, contentDescription = null, tint = RoyalBlue, modifier = Modifier.size(15.dp))
                    Text(allocation.requesterName, style = MaterialTheme.typography.bodySmall)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.Storefront, contentDescription = null, tint = SunsetOrange, modifier = Modifier.size(14.dp))
                    Text(
                        allocation.hubName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(Icons.Rounded.LocalShipping, contentDescription = null, tint = accent, modifier = Modifier.size(15.dp))
                Text(
                    text = "Courier: ${allocation.assignedVolunteer ?: "Unassigned"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 3-Step Allocation Progress Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                val steps = AllocationStatus.entries
                val currentIdx = steps.indexOf(allocation.status)
                steps.forEachIndexed { idx, step ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(
                                when {
                                    step == AllocationStatus.DELIVERED && idx <= currentIdx -> StatusDelivered
                                    idx == currentIdx -> SunsetOrange
                                    idx < currentIdx -> RoyalBlue
                                    else -> MaterialTheme.colorScheme.surfaceVariant
                                }
                            )
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = accent.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = allocation.status.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                if (canEdit && nextStatus != null) {
                    HorizontalDivider(modifier = Modifier.width(0.dp))
                    Button(
                        onClick = onAdvance,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SunsetOrange,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.Rounded.FastForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Mark ${nextStatus.label}", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun NewAllocationDialog(
    uiState: DroporaUiState,
    onDismiss: () -> Unit,
    onConfirm: (requestId: String, resourceId: String, quantity: Int, volunteerName: String?) -> String?
) {
    val requests = uiState.reliefRequests
    val resources = uiState.reliefResources.filter { it.quantity > 0 }
    val volunteers = uiState.volunteerRoster

    var selectedRequestId by remember { mutableStateOf(requests.firstOrNull { it.status.isOpen }?.id ?: requests.firstOrNull()?.id.orEmpty()) }
    var selectedResourceId by remember { mutableStateOf(resources.firstOrNull()?.id.orEmpty()) }
    var quantity by remember { mutableIntStateOf(5) }
    var selectedVolunteer by remember { mutableStateOf(volunteers.firstOrNull()) }
    var error by remember { mutableStateOf<String?>(null) }

    val selectedResource = resources.firstOrNull { it.id == selectedResourceId }
    val maxAvailable = selectedResource?.quantity ?: 0
    val clampedQty = quantity.coerceIn(1, maxAvailable.coerceAtLeast(1))
    val remainingPreview = (maxAvailable - clampedQty).coerceAtLeast(0)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Allocate Relief Material") },
        text = {
            if (requests.isEmpty() || resources.isEmpty()) {
                Text(
                    text = if (requests.isEmpty()) "No relief requests available to allocate."
                    else "No in-stock resources available. Restock inventory first.",
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("1. Target Request", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(requests) { req ->
                            FilterChip(
                                selected = selectedRequestId == req.id,
                                onClick = { selectedRequestId = req.id; error = null },
                                label = { Text("${req.requestCode} (${req.category.label})") },
                                shape = RoundedCornerShape(50),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoyalBlue,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    Text("2. Select Resource", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(resources) { res ->
                            FilterChip(
                                selected = selectedResourceId == res.id,
                                onClick = {
                                    selectedResourceId = res.id
                                    if (quantity > res.quantity) quantity = res.quantity.coerceAtLeast(1)
                                    error = null
                                },
                                label = { Text("${res.name.substringBefore("(").trim()} (${res.quantity})") },
                                shape = RoundedCornerShape(50),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SunsetOrange,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }

                    Text("3. Quantity to Allocate", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = { if (quantity > 1) quantity -= 1; error = null },
                            enabled = clampedQty > 1
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease")
                        }
                        OutlinedTextField(
                            value = clampedQty.toString(),
                            onValueChange = { raw ->
                                quantity = raw.filter(Char::isDigit).toIntOrNull() ?: 1
                                error = null
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.width(88.dp)
                        )
                        IconButton(
                            onClick = { if (quantity < maxAvailable) quantity += 1; error = null },
                            enabled = clampedQty < maxAvailable
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase")
                        }
                    }
                    if (selectedResource != null) {
                        Text(
                            text = "Remaining after allocation: $remainingPreview ${selectedResource.unit}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (remainingPreview <= selectedResource.reorderThreshold) SunsetOrange
                            else StatusDelivered
                        )
                    }

                    Text("4. Assign Volunteer", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(volunteers) { vol ->
                            FilterChip(
                                selected = selectedVolunteer == vol,
                                onClick = { selectedVolunteer = vol },
                                label = { Text(vol) },
                                shape = RoundedCornerShape(50)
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
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val err = onConfirm(selectedRequestId, selectedResourceId, clampedQty, selectedVolunteer)
                    error = err
                },
                enabled = requests.isNotEmpty() && resources.isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = SunsetOrange,
                    contentColor = Color.White
                )
            ) {
                Text("Allocate Stock")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
