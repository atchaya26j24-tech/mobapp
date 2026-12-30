package com.dropora.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.dropora.app.data.AllocationStatus
import com.dropora.app.data.AppSettings
import com.dropora.app.data.DeliverySpeed
import com.dropora.app.data.DropFilter
import com.dropora.app.data.DropHub
import com.dropora.app.data.DropItem
import com.dropora.app.data.DropSort
import com.dropora.app.data.DropStatus
import com.dropora.app.data.DroporaRepository
import com.dropora.app.data.EmergencyContact
import com.dropora.app.data.FirebaseSyncState
import com.dropora.app.data.MaterialAllocation
import com.dropora.app.data.PackageSize
import com.dropora.app.data.ReliefCategory
import com.dropora.app.data.ReliefRequest
import com.dropora.app.data.ReliefResource
import com.dropora.app.data.ReliefUrgency
import com.dropora.app.data.RouteStop
import com.dropora.app.data.StockLevel
import com.dropora.app.data.StopType
import com.dropora.app.data.ThemeMode
import com.dropora.app.data.UserRole
import com.dropora.app.data.VolunteerProfile
import com.dropora.app.data.VolunteerStatus
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CreateDropPrefill(
    val pickupAddress: String? = null,
    val dropAddress: String? = null
)

data class DroporaUiState(
    val drops: List<DropItem> = emptyList(),
    val hubs: List<DropHub> = emptyList(),
    val reliefRequests: List<ReliefRequest> = emptyList(),
    val reliefResources: List<ReliefResource> = emptyList(),
    val volunteers: List<VolunteerProfile> = emptyList(),
    val volunteerRoster: List<String> = emptyList(),
    val allocations: List<MaterialAllocation> = emptyList(),
    val routeStops: List<RouteStop> = emptyList(),
    val personalContacts: List<EmergencyContact> = emptyList(),
    val settings: AppSettings = AppSettings(),
    val firebaseSyncState: FirebaseSyncState = FirebaseSyncState(),
    val searchQuery: String = "",
    val selectedFilter: DropFilter = DropFilter.ALL,
    val selectedSort: DropSort = DropSort.NEWEST,
    val prefill: CreateDropPrefill = CreateDropPrefill()
) {
    val activeDrops: List<DropItem>
        get() = drops.filter { it.status.isActive }

    val primaryActiveDrop: DropItem?
        get() = activeDrops.maxByOrNull { it.status.progress }

    val deliveredCount: Int
        get() = drops.count { it.status == DropStatus.DELIVERED }

    val inTransitCount: Int
        get() = drops.count { it.status == DropStatus.IN_TRANSIT || it.status == DropStatus.OUT_FOR_DELIVERY }

    val totalSpent: Double
        get() = drops.filter { it.status != DropStatus.CANCELLED }.sumOf { it.fareUsd }

    val unassignedActiveDrops: List<DropItem>
        get() = drops.filter { it.status.isActive && it.assignedVolunteer == null }

    val myVolunteerDrops: List<DropItem>
        get() = drops.filter {
            it.assignedVolunteer.equals(settings.userName, ignoreCase = true)
        }

    val openHubsCount: Int
        get() = hubs.count { it.isOpenNow }

    val openReliefRequestsCount: Int
        get() = reliefRequests.count { it.status.isOpen }

    val lowStockResourcesCount: Int
        get() = reliefResources.count { it.stockLevel != StockLevel.HEALTHY }

    val totalResourceUnits: Int
        get() = reliefResources.sumOf { it.quantity }

    val totalAllocatedUnits: Int
        get() = allocations.sumOf { it.quantity }

    val activeAllocationsCount: Int
        get() = allocations.count { it.status != AllocationStatus.DELIVERED }

    val filteredDrops: List<DropItem>
        get() {
            val query = searchQuery.trim()
            val byFilter = drops.filter { drop ->
                when (selectedFilter) {
                    DropFilter.ALL -> true
                    DropFilter.ACTIVE -> drop.status.isActive
                    DropFilter.IN_TRANSIT ->
                        drop.status == DropStatus.IN_TRANSIT || drop.status == DropStatus.OUT_FOR_DELIVERY
                    DropFilter.DELIVERED -> drop.status == DropStatus.DELIVERED
                    DropFilter.CANCELLED -> drop.status == DropStatus.CANCELLED
                }
            }
            val bySearch = if (query.isEmpty()) {
                byFilter
            } else {
                byFilter.filter { drop ->
                    drop.title.contains(query, ignoreCase = true) ||
                        drop.trackingCode.contains(query, ignoreCase = true) ||
                        drop.recipientName.contains(query, ignoreCase = true) ||
                        drop.dropAddress.contains(query, ignoreCase = true) ||
                        drop.pickupAddress.contains(query, ignoreCase = true)
                }
            }
            return when (selectedSort) {
                DropSort.NEWEST -> bySearch.sortedByDescending { it.createdAtMillis }
                DropSort.HIGHEST_FARE -> bySearch.sortedByDescending { it.fareUsd }
                DropSort.STATUS -> bySearch.sortedByDescending { it.status.stepIndex }
            }
        }
}

class DroporaViewModel(
    private val repository: DroporaRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(
        DroporaUiState(
            drops = repository.drops.value,
            hubs = repository.hubs.value,
            reliefRequests = repository.reliefRequests.value,
            reliefResources = repository.reliefResources.value,
            volunteers = repository.volunteers.value,
            volunteerRoster = repository.volunteerRoster,
            allocations = repository.allocations.value,
            routeStops = repository.routeStops.value,
            personalContacts = repository.personalContacts.value,
            settings = repository.settings.value,
            firebaseSyncState = repository.syncState.value
        )
    )
    val uiState: StateFlow<DroporaUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch { repository.drops.drop(1).collect { syncFromRepository() } }
        viewModelScope.launch { repository.hubs.drop(1).collect { syncFromRepository() } }
        viewModelScope.launch { repository.reliefRequests.drop(1).collect { syncFromRepository() } }
        viewModelScope.launch { repository.reliefResources.drop(1).collect { syncFromRepository() } }
        viewModelScope.launch { repository.volunteers.drop(1).collect { syncFromRepository() } }
        viewModelScope.launch { repository.allocations.drop(1).collect { syncFromRepository() } }
        viewModelScope.launch { repository.routeStops.drop(1).collect { syncFromRepository() } }
        viewModelScope.launch { repository.personalContacts.drop(1).collect { syncFromRepository() } }
        viewModelScope.launch { repository.settings.drop(1).collect { syncFromRepository() } }
        viewModelScope.launch { repository.syncState.drop(1).collect { syncFromRepository() } }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectFilter(filter: DropFilter) {
        _uiState.update { it.copy(selectedFilter = filter) }
    }

    fun selectSort(sort: DropSort) {
        _uiState.update { it.copy(selectedSort = sort) }
    }

    fun setPrefill(pickupAddress: String? = null, dropAddress: String? = null) {
        _uiState.update {
            it.copy(
                prefill = CreateDropPrefill(
                    pickupAddress = pickupAddress,
                    dropAddress = dropAddress
                )
            )
        }
    }

    fun clearPrefill() {
        _uiState.update { it.copy(prefill = CreateDropPrefill()) }
    }

    fun createDrop(
        title: String,
        senderName: String,
        recipientName: String,
        recipientPhone: String,
        pickupAddress: String,
        dropAddress: String,
        size: PackageSize,
        weightKg: Float,
        speed: DeliverySpeed,
        isFragile: Boolean,
        isInsured: Boolean,
        notes: String
    ): DropItem {
        val created = repository.createDrop(
            title = title,
            senderName = senderName,
            recipientName = recipientName,
            recipientPhone = recipientPhone,
            pickupAddress = pickupAddress,
            dropAddress = dropAddress,
            size = size,
            weightKg = weightKg,
            speed = speed,
            isFragile = isFragile,
            isInsured = isInsured,
            notes = notes
        )
        syncFromRepository()
        clearPrefill()
        return created
    }

    fun advanceDropStatus(dropId: String): DropItem? {
        val updated = repository.advanceStatus(dropId)
        syncFromRepository()
        return updated
    }

    fun cancelDrop(dropId: String): Boolean {
        val ok = repository.cancelDrop(dropId)
        syncFromRepository()
        return ok
    }

    fun deleteDrop(dropId: String) {
        repository.deleteDrop(dropId)
        syncFromRepository()
    }

    fun findByTrackingCode(code: String): DropItem? = repository.findByTrackingCode(code)

    fun updateThemeMode(mode: ThemeMode) {
        val next = _uiState.value.settings.copy(themeMode = mode)
        repository.updateSettings(next)
        syncFromRepository()
    }

    fun toggleNotifications(enabled: Boolean) {
        val next = _uiState.value.settings.copy(notificationsEnabled = enabled)
        repository.updateSettings(next)
        syncFromRepository()
    }

    fun completeWelcome() {
        val next = _uiState.value.settings.copy(hasSeenWelcome = true)
        repository.updateSettings(next)
        syncFromRepository()
    }

    fun signIn(
        email: String,
        displayName: String? = null,
        rememberMe: Boolean = true,
        role: UserRole = _uiState.value.settings.role
    ) {
        val current = _uiState.value.settings
        val normalizedEmail = email.trim().ifEmpty { current.userEmail }
        val resolvedName = displayName?.trim()?.ifEmpty { null }
            ?: if (normalizedEmail.equals(current.userEmail, ignoreCase = true)) {
                current.userName
            } else {
                com.dropora.app.data.AuthValidator.displayNameFromEmail(normalizedEmail)
            }
        val next = current.copy(
            userName = resolvedName,
            userEmail = normalizedEmail,
            hasSeenWelcome = true,
            isLoggedIn = true,
            rememberMe = rememberMe,
            role = role
        )
        repository.updateSettings(next)
        syncFromRepository()
    }

    fun signInWithCloud(
        email: String,
        password: String,
        displayName: String? = null,
        rememberMe: Boolean = true,
        role: UserRole = _uiState.value.settings.role
    ) {
        signIn(email = email, displayName = displayName, rememberMe = rememberMe, role = role)
        if (repository.firebaseService.isConfigured && password.isNotBlank()) {
            repository.firebaseService.signInWithEmail(email, password) { res ->
                if (res.isSuccess) {
                    repository.attachRealtimeSync()
                    repository.firebaseService.upsertProfile(_uiState.value.settings)
                }
            }
        }
    }

    fun signInAsGuest(role: UserRole = UserRole.USER) {
        val current = _uiState.value.settings
        val next = current.copy(
            hasSeenWelcome = true,
            isLoggedIn = true,
            role = role
        )
        repository.updateSettings(next)
        if (repository.firebaseService.isConfigured) {
            repository.firebaseService.signInAnonymously { res ->
                if (res.isSuccess) {
                    repository.attachRealtimeSync()
                    repository.firebaseService.upsertProfile(next)
                }
            }
        }
        syncFromRepository()
    }

    fun signOut() {
        val next = _uiState.value.settings.copy(isLoggedIn = false)
        repository.updateSettings(next)
        repository.firebaseService.signOut()
        syncFromRepository()
    }

    fun syncAllToCloud(onResult: (Result<Unit>) -> Unit = {}) {
        repository.syncAllToCloud(onResult)
    }

    fun recordReportExport(format: String, recordCount: Int) {
        repository.recordReportExport(format, recordCount)
    }

    fun registerAccount(
        fullName: String,
        email: String,
        phone: String,
        password: String? = null,
        role: UserRole = UserRole.USER
    ) {
        val current = _uiState.value.settings
        val next = current.copy(
            userName = fullName.trim().ifEmpty { current.userName },
            userEmail = email.trim().ifEmpty { current.userEmail },
            userPhone = phone.trim().ifEmpty { current.userPhone },
            hasSeenWelcome = true,
            isLoggedIn = true,
            rememberMe = true,
            role = role,
            passwordHash = password?.let { com.dropora.app.data.AuthValidator.hashPassword(it) }
                ?: current.passwordHash
        )
        repository.updateSettings(next)
        if (repository.firebaseService.isConfigured && !password.isNullOrBlank()) {
            repository.firebaseService.signUpWithEmail(next.userName, next.userEmail, password) { res ->
                if (res.isSuccess) {
                    repository.syncAllToCloud()
                }
            }
        }
        syncFromRepository()
    }

    fun setRole(role: UserRole) {
        val next = _uiState.value.settings.copy(role = role)
        repository.updateSettings(next)
        syncFromRepository()
    }

    fun claimDrop(dropId: String) {
        val volunteerName = _uiState.value.settings.userName
        repository.assignVolunteer(dropId, volunteerName)
        syncFromRepository()
    }

    fun releaseDrop(dropId: String) {
        repository.assignVolunteer(dropId, null)
        syncFromRepository()
    }

    fun assignVolunteer(dropId: String, volunteerName: String?) {
        repository.assignVolunteer(dropId, volunteerName)
        syncFromRepository()
    }

    fun toggleHubOpen(hubId: String) {
        repository.toggleHubOpen(hubId)
        syncFromRepository()
    }

    fun adjustHubLockers(hubId: String, delta: Int) {
        repository.adjustHubLockers(hubId, delta)
        syncFromRepository()
    }

    fun submitReliefRequest(
        requesterName: String,
        contactPhone: String,
        location: String,
        category: ReliefCategory,
        urgency: ReliefUrgency,
        peopleAffected: Int,
        itemsNeeded: String,
        notes: String
    ): ReliefRequest {
        val created = repository.submitReliefRequest(
            requesterName = requesterName,
            contactPhone = contactPhone,
            location = location,
            category = category,
            urgency = urgency,
            peopleAffected = peopleAffected,
            itemsNeeded = itemsNeeded,
            notes = notes
        )
        syncFromRepository()
        return created
    }

    fun advanceReliefStatus(requestId: String): ReliefRequest? {
        val updated = repository.advanceReliefStatus(requestId)
        syncFromRepository()
        return updated
    }

    fun assignReliefVolunteer(requestId: String, volunteerName: String?) {
        repository.assignReliefVolunteer(requestId, volunteerName)
        syncFromRepository()
    }

    fun claimReliefRequest(requestId: String) {
        val volunteerName = _uiState.value.settings.userName
        repository.assignReliefVolunteer(requestId, volunteerName)
        syncFromRepository()
    }

    fun releaseReliefRequest(requestId: String) {
        repository.assignReliefVolunteer(requestId, null)
        syncFromRepository()
    }

    fun deleteReliefRequest(requestId: String) {
        repository.deleteReliefRequest(requestId)
        syncFromRepository()
    }

    fun addReliefResource(
        name: String,
        category: ReliefCategory,
        quantity: Int,
        unit: String,
        reorderThreshold: Int,
        maxCapacity: Int,
        hubName: String
    ): ReliefResource {
        val created = repository.addReliefResource(
            name = name,
            category = category,
            quantity = quantity,
            unit = unit,
            reorderThreshold = reorderThreshold,
            maxCapacity = maxCapacity,
            hubName = hubName
        )
        syncFromRepository()
        return created
    }

    fun adjustResourceQuantity(resourceId: String, delta: Int) {
        repository.adjustResourceQuantity(resourceId, delta)
        syncFromRepository()
    }

    fun deleteReliefResource(resourceId: String) {
        repository.deleteReliefResource(resourceId)
        syncFromRepository()
    }

    fun addVolunteer(
        name: String,
        phone: String,
        email: String,
        zone: String,
        vehicle: String
    ): VolunteerProfile {
        val created = repository.addVolunteer(name, phone, email, zone, vehicle)
        syncFromRepository()
        return created
    }

    fun updateVolunteerStatus(volunteerId: String, status: VolunteerStatus) {
        repository.updateVolunteerStatus(volunteerId, status)
        syncFromRepository()
    }

    fun toggleVolunteerVerified(volunteerId: String) {
        repository.toggleVolunteerVerified(volunteerId)
        syncFromRepository()
    }

    fun deleteVolunteer(volunteerId: String) {
        repository.deleteVolunteer(volunteerId)
        syncFromRepository()
    }

    fun allocateMaterial(
        requestId: String,
        resourceId: String,
        quantity: Int,
        volunteerName: String?
    ): Result<MaterialAllocation> {
        val result = repository.allocateMaterial(requestId, resourceId, quantity, volunteerName)
        syncFromRepository()
        return result
    }

    fun advanceAllocationStatus(allocationId: String): MaterialAllocation? {
        val updated = repository.advanceAllocationStatus(allocationId)
        syncFromRepository()
        return updated
    }

    fun deleteAllocation(allocationId: String): Boolean {
        val refunded = repository.deleteAllocation(allocationId)
        syncFromRepository()
        return refunded
    }

    fun addRouteStop(
        label: String,
        address: String,
        latitude: Double,
        longitude: Double,
        stopType: StopType
    ): RouteStop {
        val created = repository.addRouteStop(label, address, latitude, longitude, stopType)
        syncFromRepository()
        return created
    }

    fun removeRouteStop(stopId: String) {
        repository.removeRouteStop(stopId)
        syncFromRepository()
    }

    fun moveRouteStop(stopId: String, direction: Int) {
        repository.moveRouteStop(stopId, direction)
        syncFromRepository()
    }

    fun toggleRouteStopCompleted(stopId: String) {
        repository.toggleRouteStopCompleted(stopId)
        syncFromRepository()
    }

    fun optimizeRouteStops(): Double {
        val savedKm = repository.optimizeRouteStops()
        syncFromRepository()
        return savedKm
    }

    fun addPersonalContact(name: String, number: String, relationship: String): EmergencyContact {
        val created = repository.addPersonalContact(name, number, relationship)
        syncFromRepository()
        return created
    }

    fun deletePersonalContact(contactId: String) {
        repository.deletePersonalContact(contactId)
        syncFromRepository()
    }

    fun resetPassword(email: String, newPassword: String) {
        val current = _uiState.value.settings
        val normalizedEmail = email.trim().ifEmpty { current.userEmail }
        val next = current.copy(
            userEmail = normalizedEmail,
            passwordHash = com.dropora.app.data.AuthValidator.hashPassword(newPassword)
        )
        repository.updateSettings(next)
        if (repository.firebaseService.isConfigured) {
            repository.firebaseService.sendPasswordResetEmail(normalizedEmail)
        }
        syncFromRepository()
    }

    fun verifyStoredPassword(email: String, password: String): Boolean {
        val current = _uiState.value.settings
        val savedHash = current.passwordHash ?: return true
        if (!email.trim().equals(current.userEmail, ignoreCase = true)) return true
        return com.dropora.app.data.AuthValidator.hashPassword(password) == savedHash
    }

    fun updateProfile(
        userName: String,
        userEmail: String,
        userPhone: String,
        defaultPickupAddress: String,
        bio: String = _uiState.value.settings.bio,
        city: String = _uiState.value.settings.city,
        avatarColorIndex: Int = _uiState.value.settings.avatarColorIndex
    ) {
        val current = _uiState.value.settings
        val next = current.copy(
            userName = userName.trim().ifEmpty { current.userName },
            userEmail = userEmail.trim().ifEmpty { current.userEmail },
            userPhone = userPhone.trim().ifEmpty { current.userPhone },
            defaultPickupAddress = defaultPickupAddress.trim()
                .ifEmpty { current.defaultPickupAddress },
            bio = bio.trim(),
            city = city.trim().ifEmpty { current.city },
            avatarColorIndex = avatarColorIndex.coerceIn(0, 4)
        )
        repository.updateSettings(next)
        syncFromRepository()
    }

    fun resetSampleData() {
        repository.resetSampleData()
        syncFromRepository()
    }

    private fun syncFromRepository() {
        _uiState.update {
            it.copy(
                drops = repository.drops.value,
                hubs = repository.hubs.value,
                reliefRequests = repository.reliefRequests.value,
                reliefResources = repository.reliefResources.value,
                volunteers = repository.volunteers.value,
                volunteerRoster = repository.volunteerRoster,
                allocations = repository.allocations.value,
                routeStops = repository.routeStops.value,
                personalContacts = repository.personalContacts.value,
                settings = repository.settings.value,
                firebaseSyncState = repository.syncState.value
            )
        }
    }

    class Factory(private val repository: DroporaRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(DroporaViewModel::class.java)) {
                return DroporaViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
