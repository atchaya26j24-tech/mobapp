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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Handshake
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dropora.app.data.ReliefRequest
import com.dropora.app.data.ReliefStatus
import com.dropora.app.data.ReliefUrgency
import com.dropora.app.data.UserRole
import com.dropora.app.ui.components.EmptyStateView
import com.dropora.app.ui.components.RoleBadge
import com.dropora.app.ui.theme.RoyalBlue
import com.dropora.app.ui.theme.StatusCancelled
import com.dropora.app.ui.theme.StatusDelivered
import com.dropora.app.ui.theme.SunsetOrange
import com.dropora.app.ui.viewmodel.DroporaUiState

private enum class ReliefSortOption(val label: String) {
    URGENCY("Urgency"),
    NEWEST("Newest"),
    PEOPLE("People")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReliefManagementScreen(
    uiState: DroporaUiState,
    onBack: () -> Unit,
    onCreateNew: () -> Unit,
    onAdvanceStatus: (String) -> Unit,
    onAssignVolunteer: (requestId: String, volunteerName: String?) -> Unit,
    onClaimRequest: (String) -> Unit,
    onReleaseRequest: (String) -> Unit,
    onDeleteRequest: (String) -> Unit,
    onOpenAllocations: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedStatus by rememberSaveable { mutableStateOf<ReliefStatus?>(null) }
    var highUrgencyOnly by rememberSaveable { mutableStateOf(false) }
    var sortOption by rememberSaveable { mutableStateOf(ReliefSortOption.URGENCY) }
    var sortExpanded by remember { mutableStateOf(false) }

    var assignTarget by remember { mutableStateOf<ReliefRequest?>(null) }
    var deleteTarget by remember { mutableStateOf<ReliefRequest?>(null) }

    val role = uiState.settings.role
    val allRequests = uiState.reliefRequests
    val openCount = allRequests.count { it.status.isOpen }
    val criticalCount = allRequests.count { it.status.isOpen && it.urgency == ReliefUrgency.CRITICAL }
    val assignedCount = allRequests.count { it.status == ReliefStatus.ASSIGNED }
    val fulfilledCount = allRequests.count { it.status == ReliefStatus.FULFILLED }

    val filtered = allRequests.filter { req ->
        val matchesStatus = selectedStatus == null || req.status == selectedStatus
        val matchesUrgency = !highUrgencyOnly ||
            req.urgency == ReliefUrgency.CRITICAL ||
            req.urgency == ReliefUrgency.HIGH
        val matchesSearch = searchQuery.isBlank() ||
            req.requestCode.contains(searchQuery, ignoreCase = true) ||
            req.requesterName.contains(searchQuery, ignoreCase = true) ||
            req.location.contains(searchQuery, ignoreCase = true) ||
            req.itemsNeeded.contains(searchQuery, ignoreCase = true)
        matchesStatus && matchesUrgency && matchesSearch
    }.let { list ->
        when (sortOption) {
            ReliefSortOption.URGENCY -> list.sortedWith(
                compareByDescending<ReliefRequest> { it.status.isOpen }
                    .thenByDescending { it.urgency.ordinal }
                    .thenByDescending { it.createdAtMillis }
            )
            ReliefSortOption.NEWEST -> list.sortedByDescending { it.createdAtMillis }
            ReliefSortOption.PEOPLE -> list.sortedByDescending { it.peopleAffected }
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
                            text = "Relief Management",
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text(
                            text = "${filtered.size} of ${allRequests.size} community requests",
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
                    Box {
                        TextButton(onClick = { sortExpanded = true }) {
                            Icon(
                                imageVector = Icons.Rounded.SwapVert,
                                contentDescription = "Sort",
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(sortOption.label)
                        }
                        DropdownMenu(
                            expanded = sortExpanded,
                            onDismissRequest = { sortExpanded = false }
                        ) {
                            ReliefSortOption.entries.forEach { option ->
                                DropdownMenuItem(
                                    text = { Text(option.label) },
                                    onClick = {
                                        sortOption = option
                                        sortExpanded = false
                                    }
                                )
                            }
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
                onClick = onCreateNew,
                containerColor = SunsetOrange,
                contentColor = Color.White,
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "New relief request")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Compact KPI Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReliefMiniKpi("Open", openCount.toString(), RoyalBlue, Modifier.weight(1f))
                ReliefMiniKpi("Critical", criticalCount.toString(), StatusCancelled, Modifier.weight(1f))
                ReliefMiniKpi("Assigned", assignedCount.toString(), SunsetOrange, Modifier.weight(1f))
                ReliefMiniKpi("Fulfilled", fulfilledCount.toString(), StatusDelivered, Modifier.weight(1f))
            }

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                placeholder = { Text("Search code, name, location, or supplies") },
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

            // Status & Urgency Filter Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = highUrgencyOnly,
                        onClick = { highUrgencyOnly = !highUrgencyOnly },
                        label = { Text("Urgent") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = StatusCancelled,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        )
                    )
                }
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
                items(ReliefStatus.entries) { status ->
                    FilterChip(
                        selected = selectedStatus == status,
                        onClick = {
                            selectedStatus = if (selectedStatus == status) null else status
                        },
                        label = { Text(status.label) },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SunsetOrange,
                            selectedLabelColor = Color.White
                        )
                    )
                }
            }

            // Role Indicator Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when (role) {
                        UserRole.ADMIN -> "Admin controls enabled: assign, advance & remove"
                        UserRole.VOLUNTEER -> "Volunteer mode: claim & fulfill open aid drops"
                        UserRole.USER -> "Track status of community relief requests"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                RoleBadge(role = role)
            }

            // Requests List
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 92.dp),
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
                                icon = Icons.Rounded.VolunteerActivism,
                                title = "No matching relief requests",
                                subtitle = "Try clearing filters or submit a new community relief request.",
                                actionLabel = "New Relief Request",
                                onAction = onCreateNew
                            )
                        }
                    }
                } else {
                    items(filtered, key = { it.id }) { req ->
                        ReliefManagementCard(
                            request = req,
                            role = role,
                            currentUserName = uiState.settings.userName,
                            onAdvance = { onAdvanceStatus(req.id) },
                            onAssignClick = { assignTarget = req },
                            onClaim = { onClaimRequest(req.id) },
                            onRelease = { onReleaseRequest(req.id) },
                            onDeleteClick = { deleteTarget = req }
                        )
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
            title = { Text("Assign ${target.requestCode}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Dispatch a volunteer for ${target.category.label} aid (${target.peopleAffected} people):",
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

    // Delete Confirmation Dialog
    val removing = deleteTarget
    if (removing != null) {
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Remove ${removing.requestCode}?") },
            text = {
                Text("Delete the ${removing.category.label} relief request for ${removing.requesterName}?")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteRequest(removing.id)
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
private fun ReliefMiniKpi(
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
private fun ReliefManagementCard(
    request: ReliefRequest,
    role: UserRole,
    currentUserName: String,
    onAdvance: () -> Unit,
    onAssignClick: () -> Unit,
    onClaim: () -> Unit,
    onRelease: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val urgencyColor = reliefUrgencyColor(request.urgency)
    val nextStatus = request.status.nextStatus()
    val assignedToMe = request.assignedVolunteer.equals(currentUserName, ignoreCase = true)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(
            width = 1.dp,
            color = if (request.urgency == ReliefUrgency.CRITICAL && request.status.isOpen) {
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
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = urgencyColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = reliefCategoryIcon(request.category),
                            contentDescription = request.category.label,
                            tint = urgencyColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${request.requestCode} · ${request.category.label}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = request.requesterName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    color = urgencyColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = request.urgency.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = urgencyColor,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
                if (role == UserRole.ADMIN || request.status == ReliefStatus.SUBMITTED) {
                    IconButton(onClick = onDeleteClick, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Delete request",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // Supplies Needed
            Text(
                text = request.itemsNeeded,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            // Contact, People & Location
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Groups,
                        contentDescription = null,
                        tint = RoyalBlue,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = "${request.peopleAffected} people",
                        style = MaterialTheme.typography.labelSmall,
                        color = RoyalBlue,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Phone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = request.contactPhone,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = SunsetOrange,
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(15.dp)
                )
                Text(
                    text = request.location,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (request.notes.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Note: ${request.notes}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }

            // 4-Step Status Stepper
            ReliefStatusStepper(currentStatus = request.status)

            // Assignment meta
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Volunteer: ${request.assignedVolunteer ?: "Unassigned"}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (request.assignedVolunteer == null) SunsetOrange
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = request.status.label,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (request.status == ReliefStatus.FULFILLED) StatusDelivered else RoyalBlue
                )
            }

            // Role-aware action buttons
            when (role) {
                UserRole.ADMIN -> {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onAssignClick,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(if (request.assignedVolunteer == null) "Assign" else "Reassign")
                        }
                        if (nextStatus != null) {
                            Button(
                                onClick = onAdvance,
                                modifier = Modifier.weight(1.1f),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SunsetOrange,
                                    contentColor = Color.White
                                )
                            ) {
                                Icon(Icons.Rounded.FastForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(nextStatus.label, maxLines = 1)
                            }
                        }
                    }
                }
                UserRole.VOLUNTEER -> {
                    if (request.status.isOpen) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (request.assignedVolunteer == null) {
                                Button(
                                    onClick = onClaim,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SunsetOrange,
                                        contentColor = Color.White
                                    )
                                ) {
                                    Icon(Icons.Rounded.Handshake, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Claim Relief Drop")
                                }
                            } else if (assignedToMe) {
                                OutlinedButton(
                                    onClick = onRelease,
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Release")
                                }
                                if (nextStatus != null) {
                                    Button(
                                        onClick = onAdvance,
                                        modifier = Modifier.weight(1.3f),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SunsetOrange,
                                            contentColor = Color.White
                                        )
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(nextStatus.label, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
                UserRole.USER -> Unit
            }
        }
    }
}

@Composable
private fun ReliefStatusStepper(currentStatus: ReliefStatus) {
    val steps = ReliefStatus.entries
    val currentIndex = steps.indexOf(currentStatus)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        steps.forEachIndexed { idx, step ->
            val active = idx <= currentIndex
            val dotColor = when {
                step == ReliefStatus.FULFILLED && active -> StatusDelivered
                idx == currentIndex -> SunsetOrange
                active -> RoyalBlue
                else -> MaterialTheme.colorScheme.surfaceVariant
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(dotColor)
            )
        }
    }
}
