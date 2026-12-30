package com.dropora.app.data

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object RouteSheetFormatter {

    fun generateSheetId(timestampMillis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyyMMdd", Locale.US)
        return "SHT-${sdf.format(Date(timestampMillis))}"
    }

    fun formatDateLabel(timestampMillis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("MMM d, yyyy · h:mm a", Locale.getDefault())
        return sdf.format(Date(timestampMillis))
    }

    fun generateManifestText(
        sheetId: String,
        courierName: String,
        vehicle: String,
        stops: List<RouteStop>,
        allocations: List<MaterialAllocation>,
        loadedAllocationIds: Set<String> = emptySet(),
        notes: String = "",
        signedBy: String = "",
        timestampMillis: Long = System.currentTimeMillis()
    ): String {
        val summary = RouteOptimizer.calculateSummary(stops)
        val totalCargoUnits = allocations.sumOf { it.quantity }
        val completedStops = stops.count { it.isCompleted }

        val sb = StringBuilder()
        sb.appendLine("======================================")
        sb.appendLine("DROPORA SMART RELIEF DELIVERY ROUTE SHEET")
        sb.appendLine("Sheet ID: $sheetId")
        sb.appendLine("Generated: ${formatDateLabel(timestampMillis)}")
        sb.appendLine("======================================")
        sb.appendLine("Courier: $courierName ($vehicle)")
        sb.appendLine("Stops: $completedStops/${stops.size} completed")
        sb.appendLine("Distance: ${String.format(Locale.US, "%.1f km", summary.totalDistanceKm)} | Est. Time: ${summary.estimatedMinutes} min")
        sb.appendLine("Cargo Load: $totalCargoUnits units across ${allocations.size} allocation(s)")
        sb.appendLine()

        sb.appendLine("--- CARGO MANIFEST ---")
        if (allocations.isEmpty()) {
            sb.appendLine("No relief allocations assigned.")
        } else {
            allocations.forEachIndexed { idx, alc ->
                val mark = if (alc.id in loadedAllocationIds) "[LOADED]" else "[PENDING]"
                sb.appendLine(
                    "${idx + 1}. $mark ${alc.allocationCode}: ${alc.quantity} ${alc.unit} ${alc.resourceName} -> ${alc.requesterName} (${alc.requestCode})"
                )
            }
        }
        sb.appendLine()

        sb.appendLine("--- STOP SEQUENCE ---")
        if (stops.isEmpty()) {
            sb.appendLine("No route stops planned.")
        } else {
            stops.forEachIndexed { idx, stop ->
                val status = if (stop.isCompleted) "[DONE]" else "[OPEN]"
                val legText = if (idx == 0) {
                    "Origin"
                } else {
                    val legKm = summary.legsDistanceKm.getOrNull(idx - 1) ?: 0.0
                    "+${String.format(Locale.US, "%.1f km", legKm)}"
                }
                sb.appendLine("${idx + 1}. $status ${stop.label} (${stop.stopType.label}) [$legText]")
                sb.appendLine("   ${stop.address}")
            }
        }

        if (notes.isNotBlank()) {
            sb.appendLine()
            sb.appendLine("--- DISPATCH NOTES ---")
            sb.appendLine(notes.trim())
        }

        if (signedBy.isNotBlank()) {
            sb.appendLine()
            sb.appendLine("Signed / Verified by: ${signedBy.trim()}")
        }
        sb.appendLine("======================================")
        return sb.toString().trimEnd()
    }
}
