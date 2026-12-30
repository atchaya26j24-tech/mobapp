package com.dropora.app.data

import kotlinx.serialization.Serializable

/**
 * Lifecycle stage for a parcel delivery inside Dropora.
 *
 * @property label Full human-readable status title shown on tracking timelines.
 * @property shortLabel Compact label suited for status pills and badges.
 * @property stepIndex Ordered 0-based milestone index (`-1` when cancelled).
 * @property progress Normalized visual progress ratio in `[0f, 1f]`.
 */
@Serializable
enum class DropStatus(
    val label: String,
    val shortLabel: String,
    val stepIndex: Int,
    val progress: Float
) {
    PLACED(label = "Order Placed", shortLabel = "Placed", stepIndex = 0, progress = 0.16f),
    PICKED_UP(label = "Picked Up", shortLabel = "Picked Up", stepIndex = 1, progress = 0.36f),
    IN_TRANSIT(label = "In Transit", shortLabel = "In Transit", stepIndex = 2, progress = 0.62f),
    OUT_FOR_DELIVERY(label = "Out for Delivery", shortLabel = "Out for Delivery", stepIndex = 3, progress = 0.84f),
    DELIVERED(label = "Delivered", shortLabel = "Delivered", stepIndex = 4, progress = 1.0f),
    CANCELLED(label = "Cancelled", shortLabel = "Cancelled", stepIndex = -1, progress = 0.0f);

    val isActive: Boolean
        get() = this != DELIVERED && this != CANCELLED

    fun nextStatus(): DropStatus? = when (this) {
        PLACED -> PICKED_UP
        PICKED_UP -> IN_TRANSIT
        IN_TRANSIT -> OUT_FOR_DELIVERY
        OUT_FOR_DELIVERY -> DELIVERED
        DELIVERED, CANCELLED -> null
    }
}

@Serializable
enum class PackageSize(
    val label: String,
    val dimensionHint: String,
    val maxWeightKg: Float,
    val baseFee: Double
) {
    SMALL("Small", "Fits in mailbox · up to 2 kg", 2f, 4.99),
    MEDIUM("Medium", "Shoebox size · up to 8 kg", 8f, 8.99),
    LARGE("Large", "Cabin crate · up to 20 kg", 20f, 15.99),
    XL("Extra Large", "Oversized box · up to 35 kg", 35f, 24.99)
}

@Serializable
enum class DeliverySpeed(
    val label: String,
    val etaLabel: String,
    val description: String,
    val multiplier: Double
) {
    ECO("Eco Drop", "3–5 days", "Lowest carbon route", 0.85),
    STANDARD("Standard", "1–2 days", "Reliable door-to-door", 1.0),
    EXPRESS("Express", "Same day", "Priority courier dispatch", 1.65)
}

@Serializable
enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

@Serializable
enum class UserRole(
    val label: String,
    val badgeLabel: String,
    val description: String
) {
    USER("Sender", "SENDER", "Book parcels & track deliveries"),
    VOLUNTEER("Volunteer", "VOLUNTEER", "Claim pickups & complete drops"),
    ADMIN("Admin", "ADMIN", "Manage orders, hubs & volunteers")
}

@Serializable
data class TrackingEvent(
    val status: DropStatus,
    val title: String,
    val description: String,
    val location: String,
    val timestampLabel: String
)

@Serializable
data class DropItem(
    val id: String,
    val trackingCode: String,
    val title: String,
    val senderName: String,
    val recipientName: String,
    val recipientPhone: String,
    val pickupAddress: String,
    val dropAddress: String,
    val size: PackageSize,
    val weightKg: Float,
    val speed: DeliverySpeed,
    val isFragile: Boolean,
    val isInsured: Boolean,
    val notes: String = "",
    val fareUsd: Double,
    val status: DropStatus,
    val etaText: String,
    val createdAtMillis: Long,
    val events: List<TrackingEvent>,
    val assignedVolunteer: String? = null
)

@Serializable
data class DropHub(
    val id: String,
    val name: String,
    val neighborhood: String,
    val address: String,
    val distanceKm: Double,
    val hours: String,
    val availableLockers: Int,
    val totalLockers: Int,
    val services: List<String>,
    val isOpenNow: Boolean,
    val latitude: Double = 13.0418,
    val longitude: Double = 80.2341
)

@Serializable
data class AppSettings(
    val userName: String = "Atchaya Govind",
    val userEmail: String = "atchaya@dropora.app",
    val userPhone: String = "+91 98400 12345",
    val defaultPickupAddress: String = "42 Lakeview Tech Park, Block B, Chennai",
    val bio: String = "Frequent sender · Smart locker member",
    val city: String = "Chennai",
    val memberSince: String = "Dec 2026",
    val avatarColorIndex: Int = 0,
    val role: UserRole = UserRole.USER,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val notificationsEnabled: Boolean = true,
    val hasSeenWelcome: Boolean = false,
    val isLoggedIn: Boolean = false,
    val rememberMe: Boolean = true,
    val passwordHash: String? = null
)

enum class DropFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    IN_TRANSIT("In Transit"),
    DELIVERED("Delivered"),
    CANCELLED("Cancelled")
}

enum class DropSort(val label: String) {
    NEWEST("Newest"),
    HIGHEST_FARE("Highest Fare"),
    STATUS("Progress")
}

@Serializable
enum class ReliefCategory(val label: String) {
    FOOD("Food"),
    WATER("Water"),
    MEDICAL("Medical"),
    SHELTER("Shelter"),
    CLOTHING("Clothing"),
    OTHER("Other")
}

@Serializable
enum class ReliefUrgency(val label: String) {
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High"),
    CRITICAL("Critical")
}

@Serializable
enum class ReliefStatus(val label: String) {
    SUBMITTED("Submitted"),
    REVIEWED("Reviewed"),
    ASSIGNED("Assigned"),
    FULFILLED("Fulfilled");

    val isOpen: Boolean
        get() = this != FULFILLED

    fun nextStatus(): ReliefStatus? = when (this) {
        SUBMITTED -> REVIEWED
        REVIEWED -> ASSIGNED
        ASSIGNED -> FULFILLED
        FULFILLED -> null
    }
}

@Serializable
data class ReliefRequest(
    val id: String,
    val requestCode: String,
    val requesterName: String,
    val contactPhone: String,
    val location: String,
    val category: ReliefCategory,
    val urgency: ReliefUrgency,
    val peopleAffected: Int,
    val itemsNeeded: String,
    val notes: String = "",
    val status: ReliefStatus = ReliefStatus.SUBMITTED,
    val assignedVolunteer: String? = null,
    val createdAtMillis: Long
)

enum class StockLevel(val label: String) {
    OUT_OF_STOCK("Out of Stock"),
    LOW("Low Stock"),
    HEALTHY("In Stock")
}

@Serializable
data class ReliefResource(
    val id: String,
    val sku: String,
    val name: String,
    val category: ReliefCategory,
    val quantity: Int,
    val unit: String,
    val reorderThreshold: Int,
    val maxCapacity: Int,
    val hubName: String,
    val lastUpdatedLabel: String
) {
    val stockLevel: StockLevel
        get() = when {
            quantity <= 0 -> StockLevel.OUT_OF_STOCK
            quantity <= reorderThreshold -> StockLevel.LOW
            else -> StockLevel.HEALTHY
        }

    val fillFraction: Float
        get() = if (maxCapacity > 0) (quantity.toFloat() / maxCapacity).coerceIn(0f, 1f) else 0f
}

@Serializable
enum class VolunteerStatus(val label: String) {
    ACTIVE("Available"),
    ON_DELIVERY("On Delivery"),
    OFF_DUTY("Off Duty")
}

@Serializable
data class VolunteerProfile(
    val id: String,
    val name: String,
    val phone: String,
    val email: String,
    val zone: String,
    val vehicle: String,
    val status: VolunteerStatus = VolunteerStatus.ACTIVE,
    val rating: Double = 4.8,
    val completedDrops: Int = 0,
    val isVerified: Boolean = true
)

@Serializable
enum class AllocationStatus(val label: String) {
    ALLOCATED("Allocated"),
    DISPATCHED("Dispatched"),
    DELIVERED("Delivered");

    fun nextStatus(): AllocationStatus? = when (this) {
        ALLOCATED -> DISPATCHED
        DISPATCHED -> DELIVERED
        DELIVERED -> null
    }
}

@Serializable
data class MaterialAllocation(
    val id: String,
    val allocationCode: String,
    val requestId: String,
    val requestCode: String,
    val requesterName: String,
    val resourceId: String,
    val resourceName: String,
    val category: ReliefCategory,
    val quantity: Int,
    val unit: String,
    val hubName: String,
    val assignedVolunteer: String? = null,
    val status: AllocationStatus = AllocationStatus.ALLOCATED,
    val allocatedAtMillis: Long
)
