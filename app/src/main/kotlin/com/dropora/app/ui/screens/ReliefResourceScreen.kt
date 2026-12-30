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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.dropora.app.data.ReliefCategory
import com.dropora.app.data.ReliefResource
import com.dropora.app.data.StockLevel
import com.dropora.app.data.UserRole
import com.dropora.app.ui.components.EmptyStateView
import com.dropora.app.ui.theme.RoyalBlue
import com.dropora.app.ui.theme.StatusCancelled
import com.dropora.app.ui.theme.StatusDelivered
import com.dropora.app.ui.theme.SunsetOrange
import com.dropora.app.ui.viewmodel.DroporaUiState

private fun stockColor(level: StockLevel): Color = when (level) {
    StockLevel.OUT_OF_STOCK -> StatusCancelled
    StockLevel.LOW -> SunsetOrange
    StockLevel.HEALTHY -> StatusDelivered
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReliefResourceScreen(
    uiState: DroporaUiState,
    onBack: () -> Unit,
    onAdjustQuantity: (resourceId: String, delta: Int) -> Unit,
    onAddResource: (
        name: String,
        category: ReliefCategory,
        quantity: Int,
        unit: String,
        reorderThreshold: Int,
        maxCapacity: Int,
        hubName: String
    ) -> ReliefResource,
    onDeleteResource: (String) -> Unit,
    modifier: Modifier = Modifier,
    onOpenAllocations: () -> Unit = {}
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf<ReliefCategory?>(null) }
    var lowStockOnly by rememberSaveable { mutableStateOf(false) }
    var showAddDialog by remember { mutableStateOf(false) }
    var deleteTarget by remember { mutableStateOf<ReliefResource?>(null) }

    val role = uiState.settings.role
    val all = uiState.reliefResources
    val lowCount = all.count { it.stockLevel == StockLevel.LOW }
    val outCount = all.count { it.stockLevel == StockLevel.OUT_OF_STOCK }
    val alertCount = lowCount + outCount

    val filtered = all.filter { res ->
        val matchesCategory = selectedCategory == null || res.category == selectedCategory
        val matchesStock = !lowStockOnly || res.stockLevel != StockLevel.HEALTHY
        val matchesQuery = searchQuery.isBlank() ||
            res.name.contains(searchQuery, ignoreCase = true) ||
            res.sku.contains(searchQuery, ignoreCase = true) ||
            res.hubName.contains(searchQuery, ignoreCase = true)
        matchesCategory && matchesStock && matchesQuery
    }.sortedBy { it.stockLevel.ordinal } // Out of stock & low stock float to top

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "Resource Inventory",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "${uiState.totalResourceUnits} total units across ${all.size} supplies",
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
                    TextButton(onClick = onOpenAllocations) {
                        Text(
                            text = "Allocate",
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
            if (role == UserRole.ADMIN || role == UserRole.VOLUNTEER) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    containerColor = SunsetOrange,
                    contentColor = Color.White,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add resource")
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
                ResourceKpi("Supplies", all.size.toString(), RoyalBlue, Modifier.weight(1f))
                ResourceKpi("Units", uiState.totalResourceUnits.toString(), StatusDelivered, Modifier.weight(1f))
                ResourceKpi("Low", lowCount.toString(), SunsetOrange, Modifier.weight(1f))
                ResourceKpi("Out", outCount.toString(), StatusCancelled, Modifier.weight(1f))
            }

            // Low-Stock Alert Banner
            if (alertCount > 0 && !lowStockOnly) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp)
                        .clickable { lowStockOnly = true },
                    shape = RoundedCornerShape(14.dp),
                    color = StatusCancelled.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, StatusCancelled.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = StatusCancelled,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "$alertCount supply item(s) need restocking — tap to filter",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = StatusCancelled
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                placeholder = { Text("Search item name, SKU, or hub") },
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

            // Filter Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = lowStockOnly,
                        onClick = { lowStockOnly = !lowStockOnly },
                        label = { Text("Low / Out ($alertCount)") },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = StatusCancelled,
                            selectedLabelColor = Color.White
                        )
                    )
                }
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All") },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RoyalBlue,
                            selectedLabelColor = Color.White
                        )
                    )
                }
                items(ReliefCategory.entries) { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = {
                            selectedCategory = if (selectedCategory == category) null else category
                        },
                        label = { Text(category.label) },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SunsetOrange,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            // Resources List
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
                                title = "No matching resources",
                                subtitle = "Clear filters or add a new supply item to inventory.",
                                actionLabel = if (role != UserRole.USER) "Add Resource" else null,
                                onAction = if (role != UserRole.USER) ({ showAddDialog = true }) else null
                            )
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { resource ->
                        ResourceCard(
                            resource = resource,
                            canManage = role == UserRole.ADMIN || role == UserRole.VOLUNTEER,
                            canDelete = role == UserRole.ADMIN,
                            onAdjust = { delta -> onAdjustQuantity(resource.id, delta) },
                            onDeleteClick = { deleteTarget = resource }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddResourceDialog(
            hubNames = uiState.hubs.map { it.name.substringAfter("·").trim() }.distinct(),
            onDismiss = { showAddDialog = false },
            onAdd = { name, category, qty, unit, threshold, maxCap, hub ->
                onAddResource(name, category, qty, unit, threshold, maxCap, hub)
                showAddDialog = false
            }
        )
    }

    val removing = deleteTarget
    if (removing != null) {
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Remove resource?") },
            text = { Text("Delete \"${removing.name}\" (${removing.sku}) from relief inventory?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteResource(removing.id)
                        deleteTarget = null
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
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
private fun ResourceKpi(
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
private fun ResourceCard(
    resource: ReliefResource,
    canManage: Boolean,
    canDelete: Boolean,
    onAdjust: (Int) -> Unit,
    onDeleteClick: () -> Unit
) {
    val statusCol = stockColor(resource.stockLevel)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (resource.stockLevel == StockLevel.OUT_OF_STOCK) {
                StatusCancelled.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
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
                    color = statusCol.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = reliefCategoryIcon(resource.category),
                            contentDescription = resource.category.label,
                            tint = statusCol,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = resource.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${resource.sku} · ${resource.category.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = statusCol.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = resource.stockLevel.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusCol,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
                if (canDelete) {
                    IconButton(onClick = onDeleteClick, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Capacity bar & counts
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${resource.quantity} / ${resource.maxCapacity} ${resource.unit}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = statusCol
                    )
                    Text(
                        text = "Reorder at ${resource.reorderThreshold}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LinearProgressIndicator(
                    progress = { resource.fillFraction },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(50)),
                    color = statusCol,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = StrokeCap.Round
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Storefront,
                        contentDescription = null,
                        tint = RoyalBlue,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = resource.hubName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = resource.lastUpdatedLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (canManage) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = { onAdjust(-10) },
                        enabled = resource.quantity > 0,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(vertical = 6.dp)
                    ) {
                        Text("-10", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { onAdjust(-1) },
                        enabled = resource.quantity > 0,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(vertical = 6.dp)
                    ) {
                        Text("-1", style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = { onAdjust(1) },
                        enabled = resource.quantity < resource.maxCapacity,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalBlue,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(vertical = 6.dp)
                    ) {
                        Text("+1", style = MaterialTheme.typography.labelMedium)
                    }
                    Button(
                        onClick = { onAdjust(10) },
                        enabled = resource.quantity < resource.maxCapacity,
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SunsetOrange,
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(vertical = 6.dp)
                    ) {
                        Text("+10", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun AddResourceDialog(
    hubNames: List<String>,
    onDismiss: () -> Unit,
    onAdd: (
        name: String,
        category: ReliefCategory,
        quantity: Int,
        unit: String,
        reorderThreshold: Int,
        maxCapacity: Int,
        hubName: String
    ) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(ReliefCategory.FOOD) }
    var unit by remember { mutableStateOf("kits") }
    var quantityText by remember { mutableStateOf("25") }
    var maxCapText by remember { mutableStateOf("100") }
    var thresholdText by remember { mutableStateOf("20") }
    var hubName by remember { mutableStateOf(hubNames.firstOrNull() ?: "T. Nagar Hub") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Relief Resource") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; error = null },
                    label = { Text("Supply Name") },
                    placeholder = { Text("e.g. Baby Formula Packs") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ReliefCategory.entries) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.label) },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalBlue,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = quantityText,
                        onValueChange = { quantityText = it.filter(Char::isDigit) },
                        label = { Text("Qty") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = unit,
                        onValueChange = { unit = it },
                        label = { Text("Unit") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = maxCapText,
                        onValueChange = { maxCapText = it.filter(Char::isDigit) },
                        label = { Text("Max Cap") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = thresholdText,
                        onValueChange = { thresholdText = it.filter(Char::isDigit) },
                        label = { Text("Alert At") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = hubName,
                    onValueChange = { hubName = it },
                    label = { Text("Storage Hub") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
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
                    val qty = quantityText.toIntOrNull() ?: 0
                    val maxCap = maxCapText.toIntOrNull() ?: 100
                    val threshold = thresholdText.toIntOrNull() ?: 20
                    if (name.isBlank()) {
                        error = "Please enter a supply name"
                    } else {
                        onAdd(name, category, qty, unit, threshold, maxCap, hubName)
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = SunsetOrange,
                    contentColor = Color.White
                )
            ) {
                Text("Add Item")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
