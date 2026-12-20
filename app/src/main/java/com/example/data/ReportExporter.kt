package com.example.data

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

data class GeneratedReportData(
    val title: String,
    val subtitle: String,
    val headers: List<String>,
    val columnWeights: List<Float>,
    val rows: List<List<String>>,
    val summaryItems: List<Pair<String, String>>
)

object ReportExporter {

    private const val PAGE_WIDTH = 595 // A4 points
    private const val PAGE_HEIGHT = 842
    private const val MARGIN_H = 32f
    private const val FOOTER_LINE_1 = "Developer By Shifat Mahmud"
    private const val FOOTER_LINE_2 = "Banskhali, Chittagong, Bangladesh"

    private fun reportsDir(context: Context): File =
        File(context.cacheDir, "reports").apply { if (!exists()) mkdirs() }

    suspend fun exportToPdf(
        context: Context,
        businessName: String,
        report: GeneratedReportData,
        fileNamePrefix: String,
        targetUri: Uri? = null
    ): Result<File?> = withContext(Dispatchers.IO) {
        runCatching {
            val document = PdfDocument()
            val contentWidth = PAGE_WIDTH - (MARGIN_H * 2)

            val bgHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0B1F3A") }
            val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2563EB") }
            val whiteTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 17f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val whiteSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD5E1")
                textSize = 10f
            }
            val cardBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F1F5F9") }
            val cardStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#CBD5E1")
                style = Paint.Style.STROKE
                strokeWidth = 0.8f
            }
            val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#475569")
                textSize = 8.5f
            }
            val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0B1F3A")
                textSize = 11.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val headerRowBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#132E54") }
            val headerTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 8.5f
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val zebraBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F8FAFC") }
            val cellTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0F172A")
                textSize = 8.2f
            }
            val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#E2E8F0")
                strokeWidth = 0.6f
            }
            val footerLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#0B1F3A")
                textSize = 8.5f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            }
            val footerSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#475569")
                textSize = 7.8f
                textAlign = Paint.Align.CENTER
            }

            val totalWeight = report.columnWeights.sum().coerceAtLeast(1f)
            val colWidths = report.columnWeights.map { (it / totalWeight) * contentWidth }

            fun drawHeader(canvas: android.graphics.Canvas, pageNum: Int): Float {
                canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 74f, bgHeaderPaint)
                canvas.drawRect(0f, 70f, PAGE_WIDTH.toFloat(), 74f, accentPaint)
                canvas.drawText(businessName.ifBlank { "ISP Billing Manager" }, MARGIN_H, 30f, whiteTitlePaint)
                canvas.drawText("${report.title}  •  ${report.subtitle}", MARGIN_H, 49f, whiteSubPaint)
                val pageText = "Page $pageNum"
                val pw = whiteSubPaint.measureText(pageText)
                canvas.drawText(pageText, PAGE_WIDTH - MARGIN_H - pw, 30f, whiteSubPaint)
                val genText = DateUtils.formatDate(DateUtils.todayEpochDay(), AppLanguage.EN)
                val gw = whiteSubPaint.measureText(genText)
                canvas.drawText(genText, PAGE_WIDTH - MARGIN_H - gw, 49f, whiteSubPaint)
                return 90f
            }

            fun drawFooter(canvas: android.graphics.Canvas) {
                val fy = PAGE_HEIGHT - 44f
                canvas.drawLine(MARGIN_H, fy, PAGE_WIDTH - MARGIN_H, fy, dividerPaint)
                canvas.drawText(FOOTER_LINE_1, PAGE_WIDTH / 2f, fy + 14f, footerLinePaint)
                canvas.drawText(FOOTER_LINE_2, PAGE_WIDTH / 2f, fy + 26f, footerSubPaint)
            }

            fun drawTableHeader(canvas: android.graphics.Canvas, y: Float): Float {
                canvas.drawRect(MARGIN_H, y, MARGIN_H + contentWidth, y + 22f, headerRowBgPaint)
                var x = MARGIN_H
                report.headers.forEachIndexed { idx, header ->
                    canvas.drawText(truncateText(header, colWidths[idx] - 8f, headerTextPaint), x + 4f, y + 14f, headerTextPaint)
                    x += colWidths[idx]
                }
                return y + 22f
            }

            var pageNum = 1
            var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
            var canvas = page.canvas
            var y = drawHeader(canvas, pageNum)

            // Summary KPI boxes on page 1
            if (report.summaryItems.isNotEmpty()) {
                val cols = report.summaryItems.size.coerceAtMost(4)
                val gap = 8f
                val cardW = (contentWidth - gap * (cols - 1)) / cols
                report.summaryItems.take(4).forEachIndexed { idx, (label, value) ->
                    val left = MARGIN_H + idx * (cardW + gap)
                    val rect = RectF(left, y, left + cardW, y + 44f)
                    canvas.drawRoundRect(rect, 6f, 6f, cardBgPaint)
                    canvas.drawRoundRect(rect, 6f, 6f, cardStrokePaint)
                    canvas.drawText(truncateText(label, cardW - 12f, labelPaint), left + 7f, y + 16f, labelPaint)
                    canvas.drawText(truncateText(value, cardW - 12f, valuePaint), left + 7f, y + 34f, valuePaint)
                }
                y += 58f
            }

            y = drawTableHeader(canvas, y)
            val maxY = PAGE_HEIGHT - 58f
            val rowH = 19f

            if (report.rows.isEmpty()) {
                canvas.drawText("No records found for this report.", MARGIN_H + 8f, y + 16f, cellTextPaint)
            } else {
                report.rows.forEachIndexed { rIdx, row ->
                    if (y + rowH > maxY) {
                        drawFooter(canvas)
                        document.finishPage(page)
                        pageNum++
                        page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
                        canvas = page.canvas
                        y = drawHeader(canvas, pageNum)
                        y = drawTableHeader(canvas, y)
                    }
                    if (rIdx % 2 == 1) {
                        canvas.drawRect(MARGIN_H, y, MARGIN_H + contentWidth, y + rowH, zebraBgPaint)
                    }
                    var x = MARGIN_H
                    row.forEachIndexed { cIdx, cell ->
                        if (cIdx < colWidths.size) {
                            canvas.drawText(truncateText(cell, colWidths[cIdx] - 8f, cellTextPaint), x + 4f, y + 12.5f, cellTextPaint)
                            x += colWidths[cIdx]
                        }
                    }
                    y += rowH
                    canvas.drawLine(MARGIN_H, y, MARGIN_H + contentWidth, y, dividerPaint)
                }
            }

            drawFooter(canvas)
            document.finishPage(page)

            if (targetUri != null) {
                context.contentResolver.openOutputStream(targetUri)?.use { out ->
                    document.writeTo(out)
                    out.flush()
                } ?: error("Cannot write PDF to selected location.")
                document.close()
                null
            } else {
                val outFile = File(reportsDir(context), "${fileNamePrefix}_${System.currentTimeMillis()}.pdf")
                FileOutputStream(outFile).use { document.writeTo(it) }
                document.close()
                outFile
            }
        }
    }

    suspend fun exportToExcelCsv(
        context: Context,
        businessName: String,
        report: GeneratedReportData,
        fileNamePrefix: String,
        targetUri: Uri? = null
    ): Result<File?> = withContext(Dispatchers.IO) {
        runCatching {
            val sb = StringBuilder()
            // UTF-8 BOM so Microsoft Excel properly renders Bangla & Taka symbol
            sb.append('\uFEFF')
            sb.append(csvEscape(businessName.ifBlank { "ISP Billing Manager" })).append('\n')
            sb.append(csvEscape(report.title)).append(',').append(csvEscape(report.subtitle)).append('\n')
            if (report.summaryItems.isNotEmpty()) {
                sb.append('\n')
                sb.append(report.summaryItems.joinToString(",") { csvEscape(it.first) }).append('\n')
                sb.append(report.summaryItems.joinToString(",") { csvEscape(it.second) }).append('\n')
            }
            sb.append('\n')
            sb.append(report.headers.joinToString(",") { csvEscape(it) }).append('\n')
            report.rows.forEach { row ->
                sb.append(row.joinToString(",") { csvEscape(it) }).append('\n')
            }
            sb.append('\n')
            sb.append(csvEscape(FOOTER_LINE_1)).append(',').append(csvEscape(FOOTER_LINE_2)).append('\n')

            val bytes = sb.toString().toByteArray(Charsets.UTF_8)
            if (targetUri != null) {
                context.contentResolver.openOutputStream(targetUri)?.use { out ->
                    out.write(bytes)
                    out.flush()
                } ?: error("Cannot write Excel CSV to selected location.")
                null
            } else {
                val outFile = File(reportsDir(context), "${fileNamePrefix}_${System.currentTimeMillis()}.csv")
                outFile.writeBytes(bytes)
                outFile
            }
        }
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    private fun csvEscape(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    private fun truncateText(text: String, maxWidth: Float, paint: Paint): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end.coerceAtLeast(1)) + "…"
    }
}
