package com.dropora.app.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

data class DeliveryReportMetrics(
    val totalDrops: Int,
    val deliveredCount: Int,
    val activeCount: Int,
    val cancelledCount: Int,
    val successRatePct: Int,
    val totalRevenue: Double,
    val averageFare: Double,
    val reliefFulfilledCount: Int,
    val totalReliefCount: Int,
    val totalUnitsAllocated: Int,
    val totalPeopleServed: Int
)

/**
 * Aggregates parcel delivery and relief operations metrics, formats RFC-4180 CSV reports,
 * and handles saving to `Downloads/Dropora` or sharing via `FileProvider`.
 */
object ReportsExporter {

    fun generateReportId(timestampMillis: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyyMMdd", Locale.US)
        return "RPT-${sdf.format(Date(timestampMillis))}"
    }

    fun buildCsvFileName(reportId: String): String {
        val safe = reportId.trim().replace(Regex("[^A-Za-z0-9_-]"), "_")
        return "Dropora_Report_${safe.ifEmpty { "summary" }}.csv"
    }

    fun computeMetrics(
        drops: List<DropItem>,
        reliefRequests: List<ReliefRequest>,
        allocations: List<MaterialAllocation>
    ): DeliveryReportMetrics {
        val delivered = drops.count { it.status == DropStatus.DELIVERED }
        val active = drops.count { it.status.isActive }
        val cancelled = drops.count { it.status == DropStatus.CANCELLED }
        val nonCancelled = drops.filter { it.status != DropStatus.CANCELLED }
        val totalRevenue = (nonCancelled.sumOf { it.fareUsd } * 100.0).roundToInt() / 100.0
        val averageFare = if (nonCancelled.isNotEmpty()) {
            ((totalRevenue / nonCancelled.size) * 100.0).roundToInt() / 100.0
        } else {
            0.0
        }
        val resolvedTotal = delivered + cancelled
        val successRate = if (resolvedTotal > 0) {
            ((delivered.toDouble() / resolvedTotal) * 100.0).roundToInt()
        } else if (drops.isNotEmpty()) {
            100
        } else {
            0
        }

        return DeliveryReportMetrics(
            totalDrops = drops.size,
            deliveredCount = delivered,
            activeCount = active,
            cancelledCount = cancelled,
            successRatePct = successRate,
            totalRevenue = totalRevenue,
            averageFare = averageFare,
            reliefFulfilledCount = reliefRequests.count { it.status == ReliefStatus.FULFILLED },
            totalReliefCount = reliefRequests.size,
            totalUnitsAllocated = allocations.sumOf { it.quantity },
            totalPeopleServed = reliefRequests.sumOf { it.peopleAffected }
        )
    }

    fun generateCsvReport(
        drops: List<DropItem>,
        reliefRequests: List<ReliefRequest>,
        allocations: List<MaterialAllocation>
    ): String {
        val sb = StringBuilder()
        sb.appendLine("Type,Code,Title/Category,Party,Status,Speed/Urgency,Amount/Qty,Volunteer")
        drops.forEach { d ->
            sb.appendLine(
                listOf(
                    "PARCEL",
                    d.trackingCode,
                    d.title,
                    d.recipientName,
                    d.status.label,
                    d.speed.label,
                    String.format(Locale.US, "%.2f", d.fareUsd),
                    d.assignedVolunteer ?: "Unassigned"
                ).joinToString(",") { escapeCsv(it) }
            )
        }
        reliefRequests.forEach { r ->
            sb.appendLine(
                listOf(
                    "RELIEF",
                    r.requestCode,
                    r.category.label,
                    r.requesterName,
                    r.status.label,
                    r.urgency.label,
                    "${r.peopleAffected} people",
                    r.assignedVolunteer ?: "Unassigned"
                ).joinToString(",") { escapeCsv(it) }
            )
        }
        allocations.forEach { a ->
            sb.appendLine(
                listOf(
                    "ALLOCATION",
                    a.allocationCode,
                    a.resourceName,
                    a.requesterName,
                    a.status.label,
                    a.category.label,
                    "${a.quantity} ${a.unit}",
                    a.assignedVolunteer ?: "Unassigned"
                ).joinToString(",") { escapeCsv(it) }
            )
        }
        return sb.toString().trimEnd()
    }

    fun generateSummaryText(
        reportId: String,
        metrics: DeliveryReportMetrics
    ): String = buildString {
        appendLine("DROPORA DELIVERY & RELIEF REPORT ($reportId)")
        appendLine("----------------------------------------")
        appendLine("Total Drops: ${metrics.totalDrops} (Delivered: ${metrics.deliveredCount}, Active: ${metrics.activeCount}, Cancelled: ${metrics.cancelledCount})")
        appendLine("Success Rate: ${metrics.successRatePct}%")
        appendLine("Total Revenue: ${FareCalculator.formatCurrency(metrics.totalRevenue)} (Avg Fare: ${FareCalculator.formatCurrency(metrics.averageFare)})")
        appendLine("Relief Requests: ${metrics.reliefFulfilledCount}/${metrics.totalReliefCount} fulfilled · ${metrics.totalPeopleServed} people reached")
        appendLine("Units Allocated: ${metrics.totalUnitsAllocated}")
    }.trimEnd()

    fun saveCsvToDownloads(context: Context, fileName: String, csvContent: String): Result<String> {
        val bytes = csvContent.toByteArray(Charsets.UTF_8)
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "text/csv")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Dropora")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create Downloads file")
                resolver.openOutputStream(uri)?.use { it.write(bytes) }
                    ?: error("Could not write CSV report")
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Downloads/Dropora/$fileName"
            } else {
                val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
                val targetDir = File(dir, "Dropora").apply { mkdirs() }
                val file = File(targetDir, fileName)
                file.writeBytes(bytes)
                file.absolutePath
            }
        }
    }

    fun shareCsv(context: Context, reportId: String, fileName: String, csvContent: String): Result<Unit> {
        return runCatching {
            val dir = File(context.cacheDir, "reports").apply { mkdirs() }
            val file = File(dir, fileName)
            file.writeText(csvContent, Charsets.UTF_8)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Dropora Report $reportId (CSV)")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share CSV Report"))
        }
    }

    private fun escapeCsv(value: String): String {
        val cleaned = value
            .replace("\r\n", " ")
            .replace("\r", " ")
            .replace("\n", " ")
            .replace("\"", "\"\"")
        return if (cleaned.contains(",") || cleaned.contains("\"")) "\"$cleaned\"" else cleaned
    }
}
