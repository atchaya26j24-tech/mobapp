package com.dropora.app.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt
import kotlin.random.Random

data class FareBreakdown(
    val baseSizeFee: Double,
    val weightFee: Double,
    val speedAdjustment: Double,
    val fragileFee: Double,
    val insuranceFee: Double,
    val total: Double
)

/**
 * Calculates parcel fares, generates unique human-readable tracking/relief/allocation codes,
 * and builds timeline event templates for every [DropStatus] transition.
 */
object FareCalculator {
    const val WEIGHT_RATE_PER_KG = 0.90
    const val FRAGILE_FEE = 3.50
    const val INSURANCE_FEE = 4.99

    fun calculate(
        size: PackageSize,
        weightKg: Float,
        speed: DeliverySpeed,
        isFragile: Boolean,
        isInsured: Boolean
    ): FareBreakdown {
        val clampedWeight = weightKg.coerceAtLeast(0.5f)
        val base = size.baseFee
        val weightFee = (clampedWeight * WEIGHT_RATE_PER_KG).roundCents()
        val subtotal = base + weightFee
        val withSpeed = (subtotal * speed.multiplier).roundCents()
        val speedAdjustment = (withSpeed - subtotal).roundCents()
        val fragileFee = if (isFragile) FRAGILE_FEE else 0.0
        val insuranceFee = if (isInsured) INSURANCE_FEE else 0.0
        val total = (withSpeed + fragileFee + insuranceFee).roundCents()

        return FareBreakdown(
            baseSizeFee = base.roundCents(),
            weightFee = weightFee,
            speedAdjustment = speedAdjustment,
            fragileFee = fragileFee,
            insuranceFee = insuranceFee,
            total = total
        )
    }

    fun generateTrackingCode(random: Random = Random.Default): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val suffix = (1..6).map { alphabet[random.nextInt(alphabet.length)] }.joinToString("")
        return "DRP-$suffix"
    }

    fun generateReliefCode(random: Random = Random.Default): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val suffix = (1..6).map { alphabet[random.nextInt(alphabet.length)] }.joinToString("")
        return "RLF-$suffix"
    }

    fun generateAllocationCode(random: Random = Random.Default): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val suffix = (1..6).map { alphabet[random.nextInt(alphabet.length)] }.joinToString("")
        return "ALC-$suffix"
    }

    fun formatTimestamp(millis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault())
        return sdf.format(Date(millis))
    }

    fun formatCurrency(amount: Double): String {
        return "$%.2f".format(Locale.US, amount)
    }

    fun etaForSpeed(speed: DeliverySpeed): String = when (speed) {
        DeliverySpeed.EXPRESS -> "Arrives Today · ~3 hrs"
        DeliverySpeed.STANDARD -> "Est. 1–2 Business Days"
        DeliverySpeed.ECO -> "Est. 3–5 Business Days"
    }

    fun eventTemplateForStatus(
        status: DropStatus,
        pickupAddress: String,
        dropAddress: String,
        timestampLabel: String = formatTimestamp()
    ): TrackingEvent = when (status) {
        DropStatus.PLACED -> TrackingEvent(
            status = status,
            title = "Drop order confirmed",
            description = "Digital shipping label generated and courier queued.",
            location = pickupAddress.substringBefore(",").trim().ifEmpty { "Origin" },
            timestampLabel = timestampLabel
        )
        DropStatus.PICKED_UP -> TrackingEvent(
            status = status,
            title = "Parcel collected by courier",
            description = "Scanned into Dropora Express van and verified intact.",
            location = pickupAddress.substringBefore(",").trim().ifEmpty { "Origin" },
            timestampLabel = timestampLabel
        )
        DropStatus.IN_TRANSIT -> TrackingEvent(
            status = status,
            title = "Departed regional sorting hub",
            description = "Package sorted on automated line and en route to destination hub.",
            location = "Dropora Central Hub",
            timestampLabel = timestampLabel
        )
        DropStatus.OUT_FOR_DELIVERY -> TrackingEvent(
            status = status,
            title = "Out for final delivery",
            description = "Courier is approaching the recipient address with live OTP handoff.",
            location = dropAddress.substringBefore(",").trim().ifEmpty { "Destination" },
            timestampLabel = timestampLabel
        )
        DropStatus.DELIVERED -> TrackingEvent(
            status = status,
            title = "Delivered & signed",
            description = "Handed safely to recipient. Proof of drop archived.",
            location = dropAddress.substringBefore(",").trim().ifEmpty { "Destination" },
            timestampLabel = timestampLabel
        )
        DropStatus.CANCELLED -> TrackingEvent(
            status = status,
            title = "Shipment cancelled",
            description = "Drop request was cancelled before final completion.",
            location = "Dropora Dispatch",
            timestampLabel = timestampLabel
        )
    }

    private fun Double.roundCents(): Double = (this * 100.0).roundToInt() / 100.0
}
