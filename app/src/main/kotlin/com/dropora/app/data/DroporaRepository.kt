package com.dropora.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.UUID

/**
 * Offline-first central repository managing all 9 Dropora feature domains using
 * `StateFlow`, `SharedPreferences` JSON persistence, and optional real-time Firebase sync.
 */
class DroporaRepository(
    context: Context,
    val firebaseService: FirebaseService = FirebaseService(context)
) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    val syncState: StateFlow<FirebaseSyncState> = firebaseService.syncState

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = false
        encodeDefaults = true
    }

    private val _drops = MutableStateFlow(loadDrops())
    val drops: StateFlow<List<DropItem>> = _drops.asStateFlow()

    private val _settings = MutableStateFlow(loadSettings())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    private val _hubs = MutableStateFlow(loadHubs())
    val hubs: StateFlow<List<DropHub>> = _hubs.asStateFlow()

    private val _reliefRequests = MutableStateFlow(loadReliefRequests())
    val reliefRequests: StateFlow<List<ReliefRequest>> = _reliefRequests.asStateFlow()

    private val _reliefResources = MutableStateFlow(loadReliefResources())
    val reliefResources: StateFlow<List<ReliefResource>> = _reliefResources.asStateFlow()

    private val _volunteers = MutableStateFlow(loadVolunteers())
    val volunteers: StateFlow<List<VolunteerProfile>> = _volunteers.asStateFlow()

    private val _allocations = MutableStateFlow(loadAllocations())
    val allocations: StateFlow<List<MaterialAllocation>> = _allocations.asStateFlow()

    private val _routeStops = MutableStateFlow(loadRouteStops())
    val routeStops: StateFlow<List<RouteStop>> = _routeStops.asStateFlow()

    private val _personalContacts = MutableStateFlow(loadPersonalContacts())
    val personalContacts: StateFlow<List<EmergencyContact>> = _personalContacts.asStateFlow()

    val volunteerRoster: List<String>
        get() = _volunteers.value.map { it.name }

    init {
        if (firebaseService.isConfigured && firebaseService.currentUserId() != null) {
            attachRealtimeSync()
        }
    }

    fun attachRealtimeSync() {
        if (!firebaseService.isConfigured || firebaseService.currentUserId() == null) return
        firebaseService.startRealtimeListeners(
            fallbackSettings = { _settings.value },
            callbacks = FirebaseSyncCallbacks(
                onProfile = { remote ->
                    val merged = remote.copy(passwordHash = _settings.value.passwordHash)
                    _settings.value = merged
                    persistSettings(merged)
                },
                onDrops = { items ->
                    _drops.value = items
                    persistDrops(items)
                },
                onHubs = { items ->
                    _hubs.value = items
                    persistHubs(items)
                },
                onReliefRequests = { items ->
                    _reliefRequests.value = items
                    persistReliefRequests(items)
                },
                onReliefResources = { items ->
                    _reliefResources.value = items
                    persistReliefResources(items)
                },
                onVolunteers = { items ->
                    _volunteers.value = items
                    persistVolunteers(items)
                },
                onAllocations = { items ->
                    _allocations.value = items
                    persistAllocations(items)
                },
                onRouteStops = { items ->
                    _routeStops.value = items
                    persistRouteStops(items)
                },
                onPersonalContacts = { items ->
                    _personalContacts.value = items
                    persistPersonalContacts(items)
                }
            )
        )
    }

    fun syncAllToCloud(onResult: (Result<Unit>) -> Unit = {}) {
        firebaseService.pushFullSnapshot(
            settings = _settings.value,
            drops = _drops.value,
            hubs = _hubs.value,
            reliefRequests = _reliefRequests.value,
            reliefResources = _reliefResources.value,
            volunteers = _volunteers.value,
            allocations = _allocations.value,
            routeStops = _routeStops.value,
            personalContacts = _personalContacts.value,
            onResult = { result ->
                if (result.isSuccess) {
                    attachRealtimeSync()
                }
                onResult(result)
            }
        )
    }

    fun recordReportExport(format: String, recordCount: Int) {
        firebaseService.logReportExport(
            format = format,
            recordCount = recordCount,
            userName = _settings.value.userName
        )
    }

    private fun pushRouteStopOrder(stops: List<RouteStop>) {
        if (!firebaseService.isConfigured || firebaseService.currentUserId() == null) return
        stops.forEachIndexed { index, stop ->
            firebaseService.upsertDocument(
                FirebaseCollections.ROUTE_STOPS,
                stop.id,
                FirebaseMapper.toMap(stop) + ("orderIndex" to index)
            )
        }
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
        val now = System.currentTimeMillis()
        val breakdown = FareCalculator.calculate(size, weightKg, speed, isFragile, isInsured)
        val newDrop = DropItem(
            id = UUID.randomUUID().toString(),
            trackingCode = generateUniqueTrackingCode(),
            title = title.trim(),
            senderName = senderName.trim(),
            recipientName = recipientName.trim(),
            recipientPhone = recipientPhone.trim(),
            pickupAddress = pickupAddress.trim(),
            dropAddress = dropAddress.trim(),
            size = size,
            weightKg = weightKg,
            speed = speed,
            isFragile = isFragile,
            isInsured = isInsured,
            notes = notes.trim(),
            fareUsd = breakdown.total,
            status = DropStatus.PLACED,
            etaText = FareCalculator.etaForSpeed(speed),
            createdAtMillis = now,
            events = listOf(
                FareCalculator.eventTemplateForStatus(
                    status = DropStatus.PLACED,
                    pickupAddress = pickupAddress,
                    dropAddress = dropAddress,
                    timestampLabel = FareCalculator.formatTimestamp(now)
                )
            )
        )
        val updated = listOf(newDrop) + _drops.value
        _drops.value = updated
        persistDrops(updated)
        firebaseService.upsertDocument(FirebaseCollections.DROPS, newDrop.id, FirebaseMapper.toMap(newDrop))
        firebaseService.logEvent("drop_created", mapOf("speed" to speed.name, "size" to size.name))
        return newDrop
    }

    fun advanceStatus(dropId: String): DropItem? {
        var result: DropItem? = null
        val updated = _drops.value.map { item ->
            if (item.id == dropId) {
                val next = item.status.nextStatus()
                if (next != null) {
                    val event = FareCalculator.eventTemplateForStatus(
                        status = next,
                        pickupAddress = item.pickupAddress,
                        dropAddress = item.dropAddress
                    )
                    val newEta = when (next) {
                        DropStatus.DELIVERED -> "Delivered"
                        DropStatus.OUT_FOR_DELIVERY -> "Arriving Today · ~25 mins"
                        DropStatus.IN_TRANSIT -> "In Transit · On Schedule"
                        DropStatus.PICKED_UP -> item.etaText
                        else -> item.etaText
                    }
                    val modified = item.copy(
                        status = next,
                        etaText = newEta,
                        events = listOf(event) + item.events
                    )
                    result = modified
                    modified
                } else {
                    result = item
                    item
                }
            } else {
                item
            }
        }
        _drops.value = updated
        persistDrops(updated)
        result?.let {
            firebaseService.upsertDocument(FirebaseCollections.DROPS, it.id, FirebaseMapper.toMap(it))
            firebaseService.logEvent("drop_status_advanced", mapOf("status" to it.status.name))
        }
        return result
    }

    fun cancelDrop(dropId: String): Boolean {
        var cancelled = false
        val updated = _drops.value.map { item ->
            if (item.id == dropId && item.status.isActive) {
                cancelled = true
                val event = FareCalculator.eventTemplateForStatus(
                    status = DropStatus.CANCELLED,
                    pickupAddress = item.pickupAddress,
                    dropAddress = item.dropAddress
                )
                item.copy(
                    status = DropStatus.CANCELLED,
                    etaText = "Cancelled",
                    events = listOf(event) + item.events
                )
            } else {
                item
            }
        }
        if (cancelled) {
            _drops.value = updated
            persistDrops(updated)
            updated.firstOrNull { it.id == dropId }?.let {
                firebaseService.upsertDocument(FirebaseCollections.DROPS, it.id, FirebaseMapper.toMap(it))
                firebaseService.logEvent("drop_cancelled")
            }
        }
        return cancelled
    }

    fun deleteDrop(dropId: String) {
        val updated = _drops.value.filterNot { it.id == dropId }
        _drops.value = updated
        persistDrops(updated)
        firebaseService.deleteDocument(FirebaseCollections.DROPS, dropId)
    }

    fun assignVolunteer(dropId: String, volunteerName: String?) {
        val updated = _drops.value.map { item ->
            if (item.id == dropId) {
                item.copy(assignedVolunteer = volunteerName)
            } else {
                item
            }
        }
        _drops.value = updated
        persistDrops(updated)
        updated.firstOrNull { it.id == dropId }?.let {
            firebaseService.upsertDocument(FirebaseCollections.DROPS, it.id, FirebaseMapper.toMap(it))
        }
    }

    fun toggleHubOpen(hubId: String) {
        val updated = _hubs.value.map { hub ->
            if (hub.id == hubId) hub.copy(isOpenNow = !hub.isOpenNow) else hub
        }
        _hubs.value = updated
        persistHubs(updated)
        updated.firstOrNull { it.id == hubId }?.let {
            firebaseService.upsertDocument(FirebaseCollections.HUBS, it.id, FirebaseMapper.toMap(it))
        }
    }

    fun adjustHubLockers(hubId: String, delta: Int) {
        val updated = _hubs.value.map { hub ->
            if (hub.id == hubId) {
                val nextCount = (hub.availableLockers + delta).coerceIn(0, hub.totalLockers)
                hub.copy(availableLockers = nextCount)
            } else {
                hub
            }
        }
        _hubs.value = updated
        persistHubs(updated)
        updated.firstOrNull { it.id == hubId }?.let {
            firebaseService.upsertDocument(FirebaseCollections.HUBS, it.id, FirebaseMapper.toMap(it))
        }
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
        val existing = _reliefRequests.value.map { it.requestCode }.toSet()
        var code = FareCalculator.generateReliefCode()
        while (code in existing) {
            code = FareCalculator.generateReliefCode()
        }
        val created = ReliefRequest(
            id = UUID.randomUUID().toString(),
            requestCode = code,
            requesterName = requesterName.trim(),
            contactPhone = contactPhone.trim(),
            location = location.trim(),
            category = category,
            urgency = urgency,
            peopleAffected = peopleAffected.coerceAtLeast(1),
            itemsNeeded = itemsNeeded.trim(),
            notes = notes.trim(),
            status = ReliefStatus.SUBMITTED,
            assignedVolunteer = null,
            createdAtMillis = System.currentTimeMillis()
        )
        val updated = listOf(created) + _reliefRequests.value
        _reliefRequests.value = updated
        persistReliefRequests(updated)
        firebaseService.upsertDocument(FirebaseCollections.RELIEF_REQUESTS, created.id, FirebaseMapper.toMap(created))
        firebaseService.logEvent("relief_request_submitted", mapOf("category" to category.name, "urgency" to urgency.name))
        return created
    }

    fun advanceReliefStatus(requestId: String): ReliefRequest? {
        var result: ReliefRequest? = null
        val updated = _reliefRequests.value.map { req ->
            if (req.id == requestId) {
                val next = req.status.nextStatus()
                if (next != null) {
                    val modified = req.copy(status = next)
                    result = modified
                    modified
                } else {
                    result = req
                    req
                }
            } else {
                req
            }
        }
        _reliefRequests.value = updated
        persistReliefRequests(updated)
        result?.let {
            firebaseService.upsertDocument(FirebaseCollections.RELIEF_REQUESTS, it.id, FirebaseMapper.toMap(it))
        }
        return result
    }

    fun assignReliefVolunteer(requestId: String, volunteerName: String?) {
        val updated = _reliefRequests.value.map { req ->
            if (req.id == requestId) {
                val nextStatus = if (volunteerName != null && req.status == ReliefStatus.SUBMITTED) {
                    ReliefStatus.ASSIGNED
                } else {
                    req.status
                }
                req.copy(assignedVolunteer = volunteerName, status = nextStatus)
            } else {
                req
            }
        }
        _reliefRequests.value = updated
        persistReliefRequests(updated)
        updated.firstOrNull { it.id == requestId }?.let {
            firebaseService.upsertDocument(FirebaseCollections.RELIEF_REQUESTS, it.id, FirebaseMapper.toMap(it))
        }
    }

    fun deleteReliefRequest(requestId: String) {
        val updated = _reliefRequests.value.filterNot { it.id == requestId }
        _reliefRequests.value = updated
        persistReliefRequests(updated)
        firebaseService.deleteDocument(FirebaseCollections.RELIEF_REQUESTS, requestId)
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
        val safeMax = maxCapacity.coerceAtLeast(quantity.coerceAtLeast(1))
        val safeThreshold = reorderThreshold.coerceIn(1, safeMax)
        val sku = "RES-${category.name.take(3)}-${(_reliefResources.value.size + 1).toString().padStart(2, '0')}"
        val created = ReliefResource(
            id = UUID.randomUUID().toString(),
            sku = sku,
            name = name.trim(),
            category = category,
            quantity = quantity.coerceIn(0, safeMax),
            unit = unit.trim().ifEmpty { "units" },
            reorderThreshold = safeThreshold,
            maxCapacity = safeMax,
            hubName = hubName.trim().ifEmpty { "T. Nagar Hub" },
            lastUpdatedLabel = "Just now"
        )
        val updated = listOf(created) + _reliefResources.value
        _reliefResources.value = updated
        persistReliefResources(updated)
        firebaseService.upsertDocument(FirebaseCollections.RELIEF_RESOURCES, created.id, FirebaseMapper.toMap(created))
        return created
    }

    fun adjustResourceQuantity(resourceId: String, delta: Int) {
        val updated = _reliefResources.value.map { res ->
            if (res.id == resourceId) {
                val nextQty = (res.quantity + delta).coerceIn(0, res.maxCapacity)
                res.copy(
                    quantity = nextQty,
                    lastUpdatedLabel = "Updated just now"
                )
            } else {
                res
            }
        }
        _reliefResources.value = updated
        persistReliefResources(updated)
        updated.firstOrNull { it.id == resourceId }?.let {
            firebaseService.upsertDocument(FirebaseCollections.RELIEF_RESOURCES, it.id, FirebaseMapper.toMap(it))
        }
    }

    fun deleteReliefResource(resourceId: String) {
        val updated = _reliefResources.value.filterNot { it.id == resourceId }
        _reliefResources.value = updated
        persistReliefResources(updated)
        firebaseService.deleteDocument(FirebaseCollections.RELIEF_RESOURCES, resourceId)
    }

    fun addVolunteer(
        name: String,
        phone: String,
        email: String,
        zone: String,
        vehicle: String
    ): VolunteerProfile {
        val created = VolunteerProfile(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            phone = phone.trim().ifEmpty { "Not provided" },
            email = email.trim().ifEmpty { "${name.trim().lowercase().replace(" ", ".")}@dropora.app" },
            zone = zone.trim().ifEmpty { "Central Chennai" },
            vehicle = vehicle.trim().ifEmpty { "EV Scooter" },
            status = VolunteerStatus.ACTIVE,
            rating = 5.0,
            completedDrops = 0,
            isVerified = false
        )
        val updated = listOf(created) + _volunteers.value
        _volunteers.value = updated
        persistVolunteers(updated)
        firebaseService.upsertDocument(FirebaseCollections.VOLUNTEERS, created.id, FirebaseMapper.toMap(created))
        return created
    }

    fun updateVolunteerStatus(volunteerId: String, status: VolunteerStatus) {
        val updated = _volunteers.value.map { vol ->
            if (vol.id == volunteerId) vol.copy(status = status) else vol
        }
        _volunteers.value = updated
        persistVolunteers(updated)
        updated.firstOrNull { it.id == volunteerId }?.let {
            firebaseService.upsertDocument(FirebaseCollections.VOLUNTEERS, it.id, FirebaseMapper.toMap(it))
        }
    }

    fun toggleVolunteerVerified(volunteerId: String) {
        val updated = _volunteers.value.map { vol ->
            if (vol.id == volunteerId) vol.copy(isVerified = !vol.isVerified) else vol
        }
        _volunteers.value = updated
        persistVolunteers(updated)
        updated.firstOrNull { it.id == volunteerId }?.let {
            firebaseService.upsertDocument(FirebaseCollections.VOLUNTEERS, it.id, FirebaseMapper.toMap(it))
        }
    }

    fun deleteVolunteer(volunteerId: String) {
        val updated = _volunteers.value.filterNot { it.id == volunteerId }
        _volunteers.value = updated
        persistVolunteers(updated)
        firebaseService.deleteDocument(FirebaseCollections.VOLUNTEERS, volunteerId)
    }

    fun allocateMaterial(
        requestId: String,
        resourceId: String,
        quantity: Int,
        volunteerName: String?
    ): Result<MaterialAllocation> {
        val request = _reliefRequests.value.firstOrNull { it.id == requestId }
            ?: return Result.failure(IllegalArgumentException("Relief request not found"))
        val resource = _reliefResources.value.firstOrNull { it.id == resourceId }
            ?: return Result.failure(IllegalArgumentException("Resource not found"))
        if (quantity <= 0) {
            return Result.failure(IllegalArgumentException("Quantity must be greater than zero"))
        }
        if (quantity > resource.quantity) {
            return Result.failure(
                IllegalArgumentException("Only ${resource.quantity} ${resource.unit} available in stock")
            )
        }

        // 1. Deduct stock from inventory
        val updatedResources = _reliefResources.value.map { res ->
            if (res.id == resourceId) {
                res.copy(
                    quantity = (res.quantity - quantity).coerceAtLeast(0),
                    lastUpdatedLabel = "Allocated just now"
                )
            } else {
                res
            }
        }
        _reliefResources.value = updatedResources
        persistReliefResources(updatedResources)

        // 2. Link volunteer & advance request status if still Submitted/Reviewed
        val updatedRequests = _reliefRequests.value.map { req ->
            if (req.id == requestId) {
                val nextStatus = if (req.status == ReliefStatus.SUBMITTED || req.status == ReliefStatus.REVIEWED) {
                    ReliefStatus.ASSIGNED
                } else {
                    req.status
                }
                req.copy(
                    status = nextStatus,
                    assignedVolunteer = volunteerName ?: req.assignedVolunteer
                )
            } else {
                req
            }
        }
        _reliefRequests.value = updatedRequests
        persistReliefRequests(updatedRequests)

        // 3. Create allocation record
        val existingCodes = _allocations.value.map { it.allocationCode }.toSet()
        var code = FareCalculator.generateAllocationCode()
        while (code in existingCodes) {
            code = FareCalculator.generateAllocationCode()
        }
        val created = MaterialAllocation(
            id = UUID.randomUUID().toString(),
            allocationCode = code,
            requestId = request.id,
            requestCode = request.requestCode,
            requesterName = request.requesterName,
            resourceId = resource.id,
            resourceName = resource.name,
            category = resource.category,
            quantity = quantity,
            unit = resource.unit,
            hubName = resource.hubName,
            assignedVolunteer = volunteerName,
            status = AllocationStatus.ALLOCATED,
            allocatedAtMillis = System.currentTimeMillis()
        )
        val updatedAllocations = listOf(created) + _allocations.value
        _allocations.value = updatedAllocations
        persistAllocations(updatedAllocations)
        updatedResources.firstOrNull { it.id == resourceId }?.let {
            firebaseService.upsertDocument(FirebaseCollections.RELIEF_RESOURCES, it.id, FirebaseMapper.toMap(it))
        }
        updatedRequests.firstOrNull { it.id == requestId }?.let {
            firebaseService.upsertDocument(FirebaseCollections.RELIEF_REQUESTS, it.id, FirebaseMapper.toMap(it))
        }
        firebaseService.upsertDocument(FirebaseCollections.ALLOCATIONS, created.id, FirebaseMapper.toMap(created))
        firebaseService.logEvent("material_allocated", mapOf("category" to resource.category.name))
        return Result.success(created)
    }

    fun advanceAllocationStatus(allocationId: String): MaterialAllocation? {
        var result: MaterialAllocation? = null
        val updated = _allocations.value.map { alc ->
            if (alc.id == allocationId) {
                val next = alc.status.nextStatus()
                if (next != null) {
                    val modified = alc.copy(status = next)
                    result = modified
                    modified
                } else {
                    result = alc
                    alc
                }
            } else {
                alc
            }
        }
        _allocations.value = updated
        persistAllocations(updated)
        result?.let {
            firebaseService.upsertDocument(FirebaseCollections.ALLOCATIONS, it.id, FirebaseMapper.toMap(it))
        }
        return result
    }

    /**
     * Deletes an allocation. If it has not yet been dispatched/delivered, restores stock.
     */
    fun deleteAllocation(allocationId: String): Boolean {
        val target = _allocations.value.firstOrNull { it.id == allocationId } ?: return false
        var refunded = false
        if (target.status == AllocationStatus.ALLOCATED) {
            val updatedResources = _reliefResources.value.map { res ->
                if (res.id == target.resourceId) {
                    refunded = true
                    res.copy(
                        quantity = (res.quantity + target.quantity).coerceAtMost(res.maxCapacity),
                        lastUpdatedLabel = "Restored just now"
                    )
                } else {
                    res
                }
            }
            _reliefResources.value = updatedResources
            persistReliefResources(updatedResources)
            if (refunded) {
                updatedResources.firstOrNull { it.id == target.resourceId }?.let {
                    firebaseService.upsertDocument(FirebaseCollections.RELIEF_RESOURCES, it.id, FirebaseMapper.toMap(it))
                }
            }
        }
        val updatedAllocations = _allocations.value.filterNot { it.id == allocationId }
        _allocations.value = updatedAllocations
        persistAllocations(updatedAllocations)
        firebaseService.deleteDocument(FirebaseCollections.ALLOCATIONS, allocationId)
        return refunded
    }

    fun addRouteStop(
        label: String,
        address: String,
        latitude: Double,
        longitude: Double,
        stopType: StopType
    ): RouteStop {
        val stop = RouteStop(
            id = UUID.randomUUID().toString(),
            label = label.trim(),
            address = address.trim(),
            latitude = latitude,
            longitude = longitude,
            stopType = stopType,
            isCompleted = false
        )
        val updated = _routeStops.value + stop
        _routeStops.value = updated
        persistRouteStops(updated)
        pushRouteStopOrder(updated)
        return stop
    }

    fun removeRouteStop(stopId: String) {
        val updated = _routeStops.value.filterNot { it.id == stopId }
        _routeStops.value = updated
        persistRouteStops(updated)
        firebaseService.deleteDocument(FirebaseCollections.ROUTE_STOPS, stopId)
        pushRouteStopOrder(updated)
    }

    fun moveRouteStop(stopId: String, direction: Int) {
        val current = _routeStops.value.toMutableList()
        val index = current.indexOfFirst { it.id == stopId }
        if (index == -1) return
        val targetIndex = (index + direction).coerceIn(0, current.lastIndex)
        if (targetIndex == index) return
        val item = current.removeAt(index)
        current.add(targetIndex, item)
        _routeStops.value = current
        persistRouteStops(current)
        pushRouteStopOrder(current)
    }

    fun toggleRouteStopCompleted(stopId: String) {
        val updated = _routeStops.value.map { stop ->
            if (stop.id == stopId) stop.copy(isCompleted = !stop.isCompleted) else stop
        }
        _routeStops.value = updated
        persistRouteStops(updated)
        pushRouteStopOrder(updated)
    }

    /**
     * Optimizes the current route using nearest-neighbor ordering and returns km saved.
     */
    fun optimizeRouteStops(): Double {
        val before = RouteOptimizer.calculateSummary(_routeStops.value).totalDistanceKm
        val optimized = RouteOptimizer.optimizeOrder(_routeStops.value, keepOriginFixed = true)
        val after = RouteOptimizer.calculateSummary(optimized).totalDistanceKm
        _routeStops.value = optimized
        persistRouteStops(optimized)
        pushRouteStopOrder(optimized)
        return (before - after).coerceAtLeast(0.0)
    }

    fun addPersonalContact(name: String, number: String, relationship: String): EmergencyContact {
        val created = EmergencyContact(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            number = number.trim(),
            category = relationship.trim().ifEmpty { "Family" },
            description = "Personal emergency contact",
            isPersonal = true
        )
        val updated = listOf(created) + _personalContacts.value
        _personalContacts.value = updated
        persistPersonalContacts(updated)
        firebaseService.upsertUserSubDocument(
            FirebaseCollections.EMERGENCY_CONTACTS,
            created.id,
            FirebaseMapper.toMap(created)
        )
        return created
    }

    fun deletePersonalContact(contactId: String) {
        val updated = _personalContacts.value.filterNot { it.id == contactId }
        _personalContacts.value = updated
        persistPersonalContacts(updated)
        firebaseService.deleteUserSubDocument(FirebaseCollections.EMERGENCY_CONTACTS, contactId)
    }

    fun findByTrackingCode(code: String): DropItem? {
        val normalized = code.trim().uppercase()
        if (normalized.isEmpty()) return null
        return _drops.value.firstOrNull {
            it.trackingCode.equals(normalized, ignoreCase = true) ||
                it.trackingCode.endsWith(normalized, ignoreCase = true)
        }
    }

    fun updateSettings(settings: AppSettings) {
        _settings.value = settings
        persistSettings(settings)
        firebaseService.upsertProfile(settings)
    }

    fun resetSampleData() {
        val seeded = SampleData.initialDrops()
        _drops.value = seeded
        persistDrops(seeded)
        _hubs.value = SampleData.hubs
        persistHubs(SampleData.hubs)
        val seededRelief = SampleData.initialReliefRequests()
        _reliefRequests.value = seededRelief
        persistReliefRequests(seededRelief)
        _reliefResources.value = SampleData.initialReliefResources
        persistReliefResources(SampleData.initialReliefResources)
        _volunteers.value = SampleData.initialVolunteers
        persistVolunteers(SampleData.initialVolunteers)
        val seededAllocations = SampleData.initialAllocations()
        _allocations.value = seededAllocations
        persistAllocations(seededAllocations)
        val seededStops = RouteOptimizer.defaultRouteStops()
        _routeStops.value = seededStops
        persistRouteStops(seededStops)
        if (firebaseService.isConfigured && firebaseService.currentUserId() != null) {
            syncAllToCloud()
        }
    }

    private fun generateUniqueTrackingCode(): String {
        val existing = _drops.value.map { it.trackingCode }.toSet()
        var candidate = FareCalculator.generateTrackingCode()
        while (candidate in existing) {
            candidate = FareCalculator.generateTrackingCode()
        }
        return candidate
    }

    private fun loadDrops(): List<DropItem> {
        val raw = prefs.getString(KEY_DROPS, null)
        if (raw.isNullOrBlank()) {
            val seeded = SampleData.initialDrops()
            persistDrops(seeded)
            return seeded
        }
        return runCatching { json.decodeFromString<List<DropItem>>(raw) }
            .getOrElse { SampleData.initialDrops() }
    }

    private fun persistDrops(drops: List<DropItem>) {
        runCatching {
            val encoded = json.encodeToString(drops)
            prefs.edit { putString(KEY_DROPS, encoded) }
        }
    }

    private fun loadSettings(): AppSettings {
        val raw = prefs.getString(KEY_SETTINGS, null) ?: return AppSettings()
        return runCatching { json.decodeFromString<AppSettings>(raw) }
            .getOrElse { AppSettings() }
    }

    private fun persistSettings(settings: AppSettings) {
        runCatching {
            val encoded = json.encodeToString(settings)
            prefs.edit { putString(KEY_SETTINGS, encoded) }
        }
    }

    private fun loadHubs(): List<DropHub> {
        val raw = prefs.getString(KEY_HUBS, null) ?: return SampleData.hubs
        return runCatching { json.decodeFromString<List<DropHub>>(raw) }
            .getOrElse { SampleData.hubs }
    }

    private fun persistHubs(hubs: List<DropHub>) {
        runCatching {
            val encoded = json.encodeToString(hubs)
            prefs.edit { putString(KEY_HUBS, encoded) }
        }
    }

    private fun loadReliefRequests(): List<ReliefRequest> {
        val raw = prefs.getString(KEY_RELIEF, null)
        if (raw.isNullOrBlank()) {
            val seeded = SampleData.initialReliefRequests()
            persistReliefRequests(seeded)
            return seeded
        }
        return runCatching { json.decodeFromString<List<ReliefRequest>>(raw) }
            .getOrElse { SampleData.initialReliefRequests() }
    }

    private fun persistReliefRequests(requests: List<ReliefRequest>) {
        runCatching {
            val encoded = json.encodeToString(requests)
            prefs.edit { putString(KEY_RELIEF, encoded) }
        }
    }

    private fun loadReliefResources(): List<ReliefResource> {
        val raw = prefs.getString(KEY_RESOURCES, null)
        if (raw.isNullOrBlank()) {
            val seeded = SampleData.initialReliefResources
            persistReliefResources(seeded)
            return seeded
        }
        return runCatching { json.decodeFromString<List<ReliefResource>>(raw) }
            .getOrElse { SampleData.initialReliefResources }
    }

    private fun persistReliefResources(resources: List<ReliefResource>) {
        runCatching {
            val encoded = json.encodeToString(resources)
            prefs.edit { putString(KEY_RESOURCES, encoded) }
        }
    }

    private fun loadVolunteers(): List<VolunteerProfile> {
        val raw = prefs.getString(KEY_VOLUNTEERS, null)
        if (raw.isNullOrBlank()) {
            val seeded = SampleData.initialVolunteers
            persistVolunteers(seeded)
            return seeded
        }
        return runCatching { json.decodeFromString<List<VolunteerProfile>>(raw) }
            .getOrElse { SampleData.initialVolunteers }
    }

    private fun persistVolunteers(volunteers: List<VolunteerProfile>) {
        runCatching {
            val encoded = json.encodeToString(volunteers)
            prefs.edit { putString(KEY_VOLUNTEERS, encoded) }
        }
    }

    private fun loadAllocations(): List<MaterialAllocation> {
        val raw = prefs.getString(KEY_ALLOCATIONS, null)
        if (raw.isNullOrBlank()) {
            val seeded = SampleData.initialAllocations()
            persistAllocations(seeded)
            return seeded
        }
        return runCatching { json.decodeFromString<List<MaterialAllocation>>(raw) }
            .getOrElse { SampleData.initialAllocations() }
    }

    private fun persistAllocations(allocations: List<MaterialAllocation>) {
        runCatching {
            val encoded = json.encodeToString(allocations)
            prefs.edit { putString(KEY_ALLOCATIONS, encoded) }
        }
    }

    private fun loadRouteStops(): List<RouteStop> {
        val raw = prefs.getString(KEY_ROUTE_STOPS, null)
        if (raw.isNullOrBlank()) {
            val seeded = RouteOptimizer.defaultRouteStops()
            persistRouteStops(seeded)
            return seeded
        }
        return runCatching { json.decodeFromString<List<RouteStop>>(raw) }
            .getOrElse { RouteOptimizer.defaultRouteStops() }
    }

    private fun persistRouteStops(stops: List<RouteStop>) {
        runCatching {
            val encoded = json.encodeToString(stops)
            prefs.edit { putString(KEY_ROUTE_STOPS, encoded) }
        }
    }

    private fun loadPersonalContacts(): List<EmergencyContact> {
        val raw = prefs.getString(KEY_PERSONAL_CONTACTS, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<EmergencyContact>>(raw) }
            .getOrElse { emptyList() }
    }

    private fun persistPersonalContacts(contacts: List<EmergencyContact>) {
        runCatching {
            val encoded = json.encodeToString(contacts)
            prefs.edit { putString(KEY_PERSONAL_CONTACTS, encoded) }
        }
    }

    companion object {
        private const val PREFS_NAME = "dropora_prefs"
        private const val KEY_DROPS = "drops_json"
        private const val KEY_SETTINGS = "settings_json"
        private const val KEY_HUBS = "hubs_json"
        private const val KEY_RELIEF = "relief_requests_json"
        private const val KEY_RESOURCES = "relief_resources_json"
        private const val KEY_VOLUNTEERS = "volunteers_json"
        private const val KEY_ALLOCATIONS = "material_allocations_json"
        private const val KEY_ROUTE_STOPS = "route_stops_json"
        private const val KEY_PERSONAL_CONTACTS = "personal_contacts_json"
    }
}
