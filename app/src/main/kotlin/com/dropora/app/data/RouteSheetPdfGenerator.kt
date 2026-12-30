package com.dropora.app.data

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Locale

data class RouteSheetPdfData(
    val sheetId: String,
    val generatedLabel: String,
    val courierName: String,
    val vehicle: String,
    val stops: List<RouteStop>,
    val allocations: List<MaterialAllocation>,
    val loadedAllocationIds: Set<String>,
    val notes: String,
    val signedBy: String
)

/**
 * Renders branded A4 PDF delivery route sheets using Android's [PdfDocument] API
 * and supports saving to Downloads (`MediaStore`) or sharing via `FileProvider`.
 */
object RouteSheetPdfGenerator {
    private const val PAGE_WIDTH = 595 // A4 points
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 32f

    // Brand colors matching Blue, White & Orange design system (ARGB ints for JVM test safety)
    private const val COLOR_DEEP_NAVY = 0xFF0B1F4B.toInt()
    private const val COLOR_ROYAL_BLUE = 0xFF1D4ED8.toInt()
    private const val COLOR_SUNSET_ORANGE = 0xFFF97316.toInt()
    private const val COLOR_EMERALD = 0xFF059669.toInt()
    private const val COLOR_SOFT_BG = 0xFFF5F8FC.toInt()
    private const val COLOR_BORDER = 0xFFCBD5E8.toInt()
    private const val COLOR_TEXT_DARK = 0xFF0F1D3A.toInt()
    private const val COLOR_TEXT_MUTED = 0xFF52627E.toInt()
    private const val COLOR_ICE_BLUE = 0xFFDBEAFE.toInt()

    fun buildPdfFileName(sheetId: String): String {
        val safeId = sheetId.trim().replace(Regex("[^A-Za-z0-9_-]"), "_")
        return "Dropora_RouteSheet_${safeId.ifEmpty { "sheet" }}.pdf"
    }

    fun estimatePageCount(stopCount: Int, allocationCount: Int): Int {
        val rows = stopCount + allocationCount
        return when {
            rows <= 12 -> 1
            rows <= 30 -> 2
            else -> 3
        }
    }

    fun generatePdfBytes(data: RouteSheetPdfData): ByteArray {
        val doc = PdfDocument()
        val summary = RouteOptimizer.calculateSummary(data.stops)
        val totalCargo = data.allocations.sumOf { it.quantity }
        val completedStops = data.stops.count { it.isCompleted }

        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        var y = 0f

        fun drawFooter(c: Canvas, pNum: Int) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = 1f
            paint.color = COLOR_BORDER
            c.drawLine(MARGIN, PAGE_HEIGHT - 42f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 42f, paint)

            paint.style = Paint.Style.FILL
            paint.color = COLOR_TEXT_MUTED
            paint.textSize = 9f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            c.drawText("Dropora Smart Relief Logistics · ${data.sheetId}", MARGIN, PAGE_HEIGHT - 24f, paint)
            val pageText = "Page $pNum"
            val tw = paint.measureText(pageText)
            c.drawText(pageText, PAGE_WIDTH - MARGIN - tw, PAGE_HEIGHT - 24f, paint)
        }

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > PAGE_HEIGHT - 60f) {
                drawFooter(canvas, pageNumber)
                doc.finishPage(page)
                pageNumber += 1
                page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                canvas = page.canvas
                y = MARGIN
            }
        }

        // 1. Header Banner
        paint.style = Paint.Style.FILL
        paint.color = COLOR_DEEP_NAVY
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 96f, paint)
        paint.color = COLOR_SUNSET_ORANGE
        canvas.drawRect(0f, 92f, PAGE_WIDTH.toFloat(), 98f, paint)

        paint.color = Color.WHITE
        paint.textSize = 24f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("Drop", MARGIN, 44f, paint)
        val dropW = paint.measureText("Drop")
        paint.color = COLOR_SUNSET_ORANGE
        canvas.drawText("ora", MARGIN + dropW, 44f, paint)

        paint.color = COLOR_ICE_BLUE
        paint.textSize = 11f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("SMART RELIEF DELIVERY ROUTE SHEET", MARGIN, 64f, paint)

        paint.color = Color.WHITE
        paint.textSize = 13f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val idWidth = paint.measureText(data.sheetId)
        canvas.drawText(data.sheetId, PAGE_WIDTH - MARGIN - idWidth, 44f, paint)

        paint.color = COLOR_ICE_BLUE
        paint.textSize = 9.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val dateW = paint.measureText(data.generatedLabel)
        canvas.drawText(data.generatedLabel, PAGE_WIDTH - MARGIN - dateW, 64f, paint)

        y = 120f

        // 2. Dispatch Metadata Box
        val boxRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 66f)
        paint.color = COLOR_SOFT_BG
        paint.style = Paint.Style.FILL
        canvas.drawRoundRect(boxRect, 8f, 8f, paint)
        paint.color = COLOR_BORDER
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1f
        canvas.drawRoundRect(boxRect, 8f, 8f, paint)

        val colW = (PAGE_WIDTH - 2 * MARGIN) / 4f
        val metaItems = listOf(
            "COURIER" to data.courierName,
            "VEHICLE" to data.vehicle,
            "DISTANCE / ETA" to "${String.format(Locale.US, "%.1f km", summary.totalDistanceKm)} · ${summary.estimatedMinutes}m",
            "PROGRESS" to "$completedStops/${data.stops.size} stops · $totalCargo units"
        )
        metaItems.forEachIndexed { idx, (label, value) ->
            val x = MARGIN + 12f + idx * colW
            paint.style = Paint.Style.FILL
            paint.color = COLOR_TEXT_MUTED
            paint.textSize = 8f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText(label, x, y + 24f, paint)

            paint.color = COLOR_TEXT_DARK
            paint.textSize = 10.5f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText(truncateText(value, colW - 18f, paint), x, y + 44f, paint)
        }

        y += 88f

        // 3. Cargo Manifest Section
        paint.style = Paint.Style.FILL
        paint.color = COLOR_ROYAL_BLUE
        paint.textSize = 12f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("CARGO LOAD MANIFEST (${data.allocations.size} items)", MARGIN, y, paint)
        y += 10f

        paint.color = COLOR_ROYAL_BLUE
        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 20f, paint)
        paint.color = Color.WHITE
        paint.textSize = 8.5f
        canvas.drawText("CODE", MARGIN + 8f, y + 13f, paint)
        canvas.drawText("SUPPLY ITEM", MARGIN + 86f, y + 13f, paint)
        canvas.drawText("RECIPIENT", MARGIN + 290f, y + 13f, paint)
        canvas.drawText("QTY", MARGIN + 410f, y + 13f, paint)
        canvas.drawText("STATUS", MARGIN + 465f, y + 13f, paint)
        y += 20f

        if (data.allocations.isEmpty()) {
            paint.color = COLOR_TEXT_MUTED
            paint.textSize = 9.5f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            canvas.drawText("No cargo allocations attached to this sheet.", MARGIN + 8f, y + 18f, paint)
            y += 28f
        } else {
            data.allocations.forEachIndexed { idx, alc ->
                ensureSpace(26f)
                if (idx % 2 == 1) {
                    paint.color = COLOR_SOFT_BG
                    paint.style = Paint.Style.FILL
                    canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f, paint)
                }
                val isLoaded = alc.id in data.loadedAllocationIds
                paint.style = Paint.Style.FILL
                paint.textSize = 8.8f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                paint.color = COLOR_TEXT_DARK
                canvas.drawText(alc.allocationCode, MARGIN + 8f, y + 14f, paint)

                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
                canvas.drawText(truncateText(alc.resourceName, 194f, paint), MARGIN + 86f, y + 14f, paint)
                canvas.drawText(truncateText(alc.requesterName, 112f, paint), MARGIN + 290f, y + 14f, paint)
                canvas.drawText("${alc.quantity} ${alc.unit}", MARGIN + 410f, y + 14f, paint)

                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                paint.color = if (isLoaded) COLOR_EMERALD else COLOR_SUNSET_ORANGE
                canvas.drawText(if (isLoaded) "LOADED" else "PENDING", MARGIN + 465f, y + 14f, paint)

                y += 22f
                paint.style = Paint.Style.STROKE
                paint.color = COLOR_BORDER
                paint.strokeWidth = 0.5f
                canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, paint)
            }
        }

        y += 24f

        // 4. Stop-by-Stop Sequence Section
        ensureSpace(64f)
        paint.style = Paint.Style.FILL
        paint.color = COLOR_ROYAL_BLUE
        paint.textSize = 12f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("STOP-BY-STOP DELIVERY SEQUENCE (${data.stops.size} stops)", MARGIN, y, paint)
        y += 10f

        paint.color = COLOR_DEEP_NAVY
        canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 20f, paint)
        paint.color = Color.WHITE
        paint.textSize = 8.5f
        canvas.drawText("#", MARGIN + 8f, y + 13f, paint)
        canvas.drawText("STOP & ADDRESS", MARGIN + 30f, y + 13f, paint)
        canvas.drawText("TYPE", MARGIN + 318f, y + 13f, paint)
        canvas.drawText("LEG", MARGIN + 402f, y + 13f, paint)
        canvas.drawText("STATUS", MARGIN + 465f, y + 13f, paint)
        y += 20f

        data.stops.forEachIndexed { idx, stop ->
            ensureSpace(38f)
            if (idx % 2 == 1) {
                paint.color = COLOR_SOFT_BG
                paint.style = Paint.Style.FILL
                canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 34f, paint)
            }
            val legText = if (idx == 0) {
                "Origin"
            } else {
                val legKm = summary.legsDistanceKm.getOrNull(idx - 1) ?: 0.0
                "+${String.format(Locale.US, "%.1f km", legKm)}"
            }

            paint.style = Paint.Style.FILL
            paint.color = if (stop.isCompleted) COLOR_EMERALD else COLOR_ROYAL_BLUE
            canvas.drawCircle(MARGIN + 13f, y + 17f, 8f, paint)
            paint.color = Color.WHITE
            paint.textSize = 8f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            val numStr = "${idx + 1}"
            canvas.drawText(numStr, MARGIN + 13f - paint.measureText(numStr) / 2f, y + 20f, paint)

            paint.color = COLOR_TEXT_DARK
            paint.textSize = 9.5f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText(truncateText(stop.label, 278f, paint), MARGIN + 30f, y + 14f, paint)

            paint.color = COLOR_TEXT_MUTED
            paint.textSize = 8f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            canvas.drawText(truncateText(stop.address, 278f, paint), MARGIN + 30f, y + 27f, paint)

            paint.color = COLOR_TEXT_DARK
            paint.textSize = 8.5f
            canvas.drawText(stop.stopType.label, MARGIN + 318f, y + 19f, paint)
            canvas.drawText(legText, MARGIN + 402f, y + 19f, paint)

            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.color = if (stop.isCompleted) COLOR_EMERALD else COLOR_SUNSET_ORANGE
            canvas.drawText(if (stop.isCompleted) "DONE" else "OPEN", MARGIN + 465f, y + 19f, paint)

            y += 34f
            paint.style = Paint.Style.STROKE
            paint.color = COLOR_BORDER
            paint.strokeWidth = 0.5f
            canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, paint)
        }

        y += 24f

        // 5. Dispatch Notes & Signature Box
        ensureSpace(96f)
        val notesRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 84f)
        paint.color = COLOR_SOFT_BG
        paint.style = Paint.Style.FILL
        canvas.drawRoundRect(notesRect, 8f, 8f, paint)
        paint.color = COLOR_BORDER
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1f
        canvas.drawRoundRect(notesRect, 8f, 8f, paint)

        paint.style = Paint.Style.FILL
        paint.color = COLOR_ROYAL_BLUE
        paint.textSize = 9.5f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("DISPATCH NOTES", MARGIN + 12f, y + 18f, paint)

        paint.color = COLOR_TEXT_DARK
        paint.textSize = 9f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        val noteText = data.notes.ifBlank { "No special handling notes." }
        canvas.drawText(truncateText(noteText, PAGE_WIDTH - 2 * MARGIN - 24f, paint), MARGIN + 12f, y + 36f, paint)

        paint.color = COLOR_TEXT_MUTED
        paint.textSize = 8.5f
        canvas.drawText("Verified / Signed By:", MARGIN + 12f, y + 66f, paint)
        paint.color = COLOR_TEXT_DARK
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val sig = data.signedBy.ifBlank { "_______________________________" }
        canvas.drawText(sig, MARGIN + 112f, y + 66f, paint)

        drawFooter(canvas, pageNumber)
        doc.finishPage(page)

        val out = ByteArrayOutputStream()
        doc.writeTo(out)
        doc.close()
        return out.toByteArray()
    }

    fun saveToDownloads(context: Context, fileName: String, pdfBytes: ByteArray): Result<String> {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, "application/pdf")
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Dropora")
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create Downloads entry")
                resolver.openOutputStream(uri)?.use { stream ->
                    stream.write(pdfBytes)
                } ?: error("Could not open output stream")
                values.clear()
                values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Downloads/Dropora/$fileName"
            } else {
                val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS) ?: context.filesDir
                val targetDir = File(dir, "Dropora").apply { mkdirs() }
                val file = File(targetDir, fileName)
                file.writeBytes(pdfBytes)
                file.absolutePath
            }
        }
    }

    fun sharePdf(context: Context, sheetId: String, fileName: String, pdfBytes: ByteArray): Result<Unit> {
        return runCatching {
            val pdfDir = File(context.cacheDir, "pdfs").apply { mkdirs() }
            val pdfFile = File(pdfDir, fileName)
            pdfFile.writeBytes(pdfBytes)

            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                pdfFile
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "application/pdf"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Dropora Route Sheet $sheetId")
                putExtra(Intent.EXTRA_TEXT, "Attached is Dropora Delivery Route Sheet $sheetId (PDF).")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share PDF Route Sheet"))
        }
    }

    private fun truncateText(text: String, maxWidth: Float, paint: Paint): String {
        if (paint.measureText(text) <= maxWidth) return text
        var truncated = text
        while (truncated.length > 3 && paint.measureText("$truncated…") > maxWidth) {
            truncated = truncated.dropLast(1)
        }
        return "$truncated…"
    }
}
