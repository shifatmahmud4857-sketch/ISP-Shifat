package com.example.data

import android.content.Context
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

object ReportExporter {
    private const val PAGE_WIDTH = 595 // A4 width in pt
    private const val PAGE_HEIGHT = 842 // A4 height in pt
    private const val MARGIN_H = 28f
    private const val FOOTER_LINE = "Developer By Shifat Mahmud  |  Banskhali, Chittagong, Bangladesh  |  Contact: 01859214857"

    private fun reportsDir(context: Context): File =
        File(context.cacheDir, "reports").apply { if (!exists()) mkdirs() }

    suspend fun exportBillsPdf(
        context: Context,
        title: String,
        periodLabel: String,
        bills: List<BillRecordEntity>,
        fileNamePrefix: String,
        targetUri: Uri? = null,
        expenses: List<ExpenseEntity> = emptyList()
    ): Result<File?> = withContext(Dispatchers.IO) {
        runCatching {
            val totalMinor = bills.sumOf { it.amountMinor }
            val totalExpenseMinor = expenses.sumOf { it.amountMinor }
            val netMinor = totalMinor - totalExpenseMinor
            val handedMinor = bills.filter { it.isHandedOver }.sumOf { it.amountMinor }
            val pendingMinor = totalMinor - handedMinor

            val summaryItems = if (expenses.isNotEmpty()) {
                listOf(
                    "Collection" to DateUtils.formatMoneyPdf(totalMinor),
                    "Expense" to DateUtils.formatMoneyPdf(totalExpenseMinor),
                    "Net Balance" to DateUtils.formatMoneyPdf(netMinor),
                    "Handed / Pending" to "${DateUtils.formatMoneyPdf(handedMinor)} / ${DateUtils.formatMoneyPdf(pendingMinor)}"
                )
            } else {
                val uniqueCustomers = bills.map { it.customerId.uppercase() }.distinct().size
                listOf(
                    "Customers / Bills" to "$uniqueCustomers / ${bills.size}",
                    "Total Collection" to DateUtils.formatMoneyPdf(totalMinor),
                    "Office Handed Over" to DateUtils.formatMoneyPdf(handedMinor),
                    "Remaining Pending" to DateUtils.formatMoneyPdf(pendingMinor)
                )
            }
            val headers = listOf("ID", "Customer / Desc", "Address / Cat", "Date", "Paid", "Amount", "Status")
            val weights = listOf(0.9f, 1.7f, 1.6f, 1.0f, 0.7f, 1.0f, 1.0f)
            val rows = mutableListOf<List<String>>()
            bills.sortedWith(compareBy({ it.collectionDateEpochDay }, { it.customerId })).forEach { bill ->
                rows.add(
                    listOf(
                        bill.customerId + if (bill.isDuplicate) "*" else "",
                        bill.customerName,
                        bill.address,
                        DateUtils.formatDateIso(bill.collectionDateEpochDay),
                        if (bill.previousPaymentPaid) "Yes" else "No",
                        DateUtils.formatMoneyPdf(bill.amountMinor),
                        if (bill.isHandedOver) "Handed" else "Pending"
                    )
                )
            }
            expenses.sortedWith(compareBy({ it.expenseDateEpochDay }, { it.id })).forEach { exp ->
                rows.add(
                    listOf(
                        "EXP",
                        exp.description.ifBlank { exp.category },
                        exp.category,
                        DateUtils.formatDateIso(exp.expenseDateEpochDay),
                        "-",
                        "-${DateUtils.formatMoneyPdf(exp.amountMinor)}",
                        "Expense"
                    )
                )
            }
            writePdfDocument(
                context = context,
                title = title,
                subtitle = periodLabel,
                summaryItems = summaryItems,
                headers = headers,
                weights = weights,
                rows = rows,
                fileNamePrefix = fileNamePrefix,
                targetUri = targetUri
            )
        }
    }

    suspend fun exportExpensesPdf(
        context: Context,
        title: String,
        periodLabel: String,
        expenses: List<ExpenseEntity>,
        fileNamePrefix: String,
        targetUri: Uri? = null
    ): Result<File?> = withContext(Dispatchers.IO) {
        runCatching {
            val totalMinor = expenses.sumOf { it.amountMinor }
            val byCategory = expenses.groupBy { it.category }
            val topCat = byCategory.maxByOrNull { (_, list) -> list.sumOf { it.amountMinor } }?.key ?: "-"

            val summaryItems = listOf(
                "Total Entries" to expenses.size.toString(),
                "Categories Used" to byCategory.size.toString(),
                "Total Expense" to DateUtils.formatMoneyPdf(totalMinor),
                "Top Category" to topCat
            )
            val headers = listOf("#", "Category", "Description", "Date", "Time", "Amount")
            val weights = listOf(0.5f, 1.5f, 1.8f, 1.0f, 0.9f, 1.1f)
            val rows = expenses.sortedWith(compareBy({ it.expenseDateEpochDay }, { it.createdAtMillis }))
                .mapIndexed { idx, exp ->
                    listOf(
                        (idx + 1).toString(),
                        exp.category,
                        exp.description.ifBlank { exp.note.ifBlank { "-" } },
                        DateUtils.formatDateIso(exp.expenseDateEpochDay),
                        DateUtils.formatTimeOnly(exp.createdAtMillis, AppLanguage.EN),
                        DateUtils.formatMoneyPdf(exp.amountMinor)
                    )
                }
            writePdfDocument(
                context = context,
                title = title,
                subtitle = periodLabel,
                summaryItems = summaryItems,
                headers = headers,
                weights = weights,
                rows = rows,
                fileNamePrefix = fileNamePrefix,
                targetUri = targetUri
            )
        }
    }

    suspend fun exportIncomeExpenseSummaryPdf(
        context: Context,
        periodLabel: String,
        totalIncomeMinor: Long,
        totalExpenseMinor: Long,
        handedOverMinor: Long,
        pendingHandoverMinor: Long,
        categoryTotals: List<CategoryTotalItem>,
        fileNamePrefix: String,
        targetUri: Uri? = null
    ): Result<File?> = withContext(Dispatchers.IO) {
        runCatching {
            val netMinor = totalIncomeMinor - totalExpenseMinor
            val summaryItems = listOf(
                "Total Collection" to DateUtils.formatMoneyPdf(totalIncomeMinor),
                "Total Expense" to DateUtils.formatMoneyPdf(totalExpenseMinor),
                "Net Balance" to DateUtils.formatMoneyPdf(netMinor),
                "Handed / Pending" to "${DateUtils.formatMoneyPdf(handedOverMinor)} / ${DateUtils.formatMoneyPdf(pendingHandoverMinor)}"
            )
            val headers = listOf("#", "Item / Category", "Entries", "Amount")
            val weights = listOf(0.6f, 3.0f, 1.0f, 1.6f)
            val rows = mutableListOf(
                listOf("A", "Total Bill Collection (Income)", "-", DateUtils.formatMoneyPdf(totalIncomeMinor)),
                listOf("B", "Total Expenses", categoryTotals.sumOf { it.count }.toString(), DateUtils.formatMoneyPdf(totalExpenseMinor)),
                listOf("=", "Remaining Net Balance (A - B)", "-", DateUtils.formatMoneyPdf(netMinor)),
                listOf("*", "Office Handover Completed (Info)", "-", DateUtils.formatMoneyPdf(handedOverMinor)),
                listOf("*", "Office Handover Pending (Info)", "-", DateUtils.formatMoneyPdf(pendingHandoverMinor))
            )
            categoryTotals.forEachIndexed { idx, cat ->
                rows.add(listOf((idx + 1).toString(), "Expense: ${cat.category}", cat.count.toString(), DateUtils.formatMoneyPdf(cat.totalMinor)))
            }
            writePdfDocument(
                context = context,
                title = "Bill Collect - Income & Expense Summary",
                subtitle = periodLabel,
                summaryItems = summaryItems,
                headers = headers,
                weights = weights,
                rows = rows,
                fileNamePrefix = fileNamePrefix,
                targetUri = targetUri
            )
        }
    }

    suspend fun exportMonthlySummaryPdf(
        context: Context,
        report: MonthlyReport,
        fileNamePrefix: String,
        targetUri: Uri? = null,
        monthExpenseMinor: Long = 0L,
        monthExpenses: List<ExpenseEntity> = emptyList()
    ): Result<File?> = withContext(Dispatchers.IO) {
        runCatching {
            val monthLabel = DateUtils.formatMonthLabel(report.yearMonth, AppLanguage.EN)
            val resolvedExpenseMinor = if (monthExpenses.isNotEmpty()) monthExpenses.sumOf { it.amountMinor } else monthExpenseMinor
            val netMinor = report.totalMinor - resolvedExpenseMinor
            val summaryItems = listOf(
                "Collection" to DateUtils.formatMoneyPdf(report.totalMinor),
                "Expense" to DateUtils.formatMoneyPdf(resolvedExpenseMinor),
                "Net Balance" to DateUtils.formatMoneyPdf(netMinor),
                "Handed / Pending" to "${DateUtils.formatMoneyPdf(report.handedOverMinor)} / ${DateUtils.formatMoneyPdf(report.pendingMinor)}"
            )
            val headers = listOf("#", "Date / Expense", "Customers / Cat", "Bills", "Amount")
            val weights = listOf(0.6f, 2.2f, 1.3f, 0.7f, 1.6f)
            val rows = report.days.map { row ->
                listOf(
                    row.dayOfMonth.toString(),
                    DateUtils.formatDate(row.epochDay, AppLanguage.EN),
                    row.customerCount.toString(),
                    row.billCount.toString(),
                    DateUtils.formatMoneyPdf(row.totalMinor)
                )
            }.toMutableList()
            monthExpenses.sortedWith(compareBy({ it.expenseDateEpochDay }, { it.id })).forEach { exp ->
                rows.add(
                    listOf(
                        "EXP",
                        "${DateUtils.formatDateIso(exp.expenseDateEpochDay)} - ${exp.description.ifBlank { exp.category }}",
                        exp.category,
                        "1",
                        "-${DateUtils.formatMoneyPdf(exp.amountMinor)}"
                    )
                )
            }
            writePdfDocument(
                context = context,
                title = "Bill Collect - Monthly Report",
                subtitle = monthLabel,
                summaryItems = summaryItems,
                headers = headers,
                weights = weights,
                rows = rows,
                fileNamePrefix = fileNamePrefix,
                targetUri = targetUri
            )
        }
    }

    private fun writePdfDocument(
        context: Context,
        title: String,
        subtitle: String,
        summaryItems: List<Pair<String, String>>,
        headers: List<String>,
        weights: List<Float>,
        rows: List<List<String>>,
        fileNamePrefix: String,
        targetUri: Uri?
    ): File? {
        val document = PdfDocument()
        val contentWidth = PAGE_WIDTH - (MARGIN_H * 2)

        val navyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0B1F3A") }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2563EB") }
        val whiteBold = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 16f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val whiteSub = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#BAE6FD")
            textSize = 9.5f
        }
        val cardBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#EFF6FF") }
        val cardStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#BFDBFE")
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#475569")
            textSize = 8f
        }
        val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B1F3A")
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val tableHeaderBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#132E54") }
        val tableHeaderTxt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 8.2f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val zebraPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#F8FAFC") }
        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 7.8f
        }
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 0.5f
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B1F3A")
            textSize = 8.2f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        val totalWeight = weights.sum().coerceAtLeast(1f)
        val colWidths = weights.map { (it / totalWeight) * contentWidth }

        fun drawHeader(canvas: android.graphics.Canvas, pageNum: Int): Float {
            canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 76f, navyPaint)
            canvas.drawRect(0f, 72f, PAGE_WIDTH.toFloat(), 76f, accentPaint)
            canvas.drawText(title, MARGIN_H, 28f, whiteBold)
            canvas.drawText("$subtitle  •  Banskhali, Chittagong, Bangladesh  •  01859214857", MARGIN_H, 48f, whiteSub)
            val rightTop = "Page $pageNum"
            canvas.drawText(rightTop, PAGE_WIDTH - MARGIN_H - whiteSub.measureText(rightTop), 28f, whiteSub)
            val genText = "Generated: ${DateUtils.formatDate(DateUtils.todayEpochDay(), AppLanguage.EN)}"
            canvas.drawText(genText, PAGE_WIDTH - MARGIN_H - whiteSub.measureText(genText), 63f, whiteSub)
            return 88f
        }

        fun drawFooter(canvas: android.graphics.Canvas) {
            val fy = PAGE_HEIGHT - 34f
            canvas.drawLine(MARGIN_H, fy, PAGE_WIDTH - MARGIN_H, fy, linePaint)
            canvas.drawText(FOOTER_LINE, PAGE_WIDTH / 2f, fy + 16f, footerPaint)
        }

        fun drawTableHeader(canvas: android.graphics.Canvas, y: Float): Float {
            canvas.drawRect(MARGIN_H, y, MARGIN_H + contentWidth, y + 21f, tableHeaderBg)
            var x = MARGIN_H
            headers.forEachIndexed { idx, h ->
                canvas.drawText(truncate(h, colWidths[idx] - 6f, tableHeaderTxt), x + 3f, y + 13.5f, tableHeaderTxt)
                x += colWidths[idx]
            }
            return y + 21f
        }

        var pageNum = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create())
        var canvas = page.canvas
        var y = drawHeader(canvas, pageNum)

        val gap = 7f
        val cardW = (contentWidth - gap * (summaryItems.size - 1)) / summaryItems.size
        summaryItems.forEachIndexed { i, (k, v) ->
            val left = MARGIN_H + i * (cardW + gap)
            canvas.drawRoundRect(RectF(left, y, left + cardW, y + 42f), 6f, 6f, cardBg)
            canvas.drawRoundRect(RectF(left, y, left + cardW, y + 42f), 6f, 6f, cardStroke)
            canvas.drawText(truncate(k, cardW - 10f, labelPaint), left + 6f, y + 15f, labelPaint)
            canvas.drawText(truncate(v, cardW - 10f, valPaint), left + 6f, y + 32f, valPaint)
        }
        y += 54f
        y = drawTableHeader(canvas, y)

        val maxY = PAGE_HEIGHT - 48f
        val rowH = 18f
        if (rows.isEmpty()) {
            canvas.drawText("No records found for this period.", MARGIN_H + 8f, y + 15f, cellPaint)
        } else {
            rows.forEachIndexed { rIdx, row ->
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
                    canvas.drawRect(MARGIN_H, y, MARGIN_H + contentWidth, y + rowH, zebraPaint)
                }
                var x = MARGIN_H
                row.forEachIndexed { cIdx, cell ->
                    if (cIdx < colWidths.size) {
                        canvas.drawText(truncate(cell, colWidths[cIdx] - 6f, cellPaint), x + 3f, y + 12f, cellPaint)
                        x += colWidths[cIdx]
                    }
                }
                y += rowH
                canvas.drawLine(MARGIN_H, y, MARGIN_H + contentWidth, y, linePaint)
            }
        }

        drawFooter(canvas)
        document.finishPage(page)

        return if (targetUri != null) {
            context.contentResolver.openOutputStream(targetUri)?.use { out ->
                document.writeTo(out)
                out.flush()
            } ?: error("Cannot write PDF to selected location.")
            document.close()
            null
        } else {
            val file = File(reportsDir(context), "${fileNamePrefix}_${System.currentTimeMillis()}.pdf")
            FileOutputStream(file).use { document.writeTo(it) }
            document.close()
            file
        }
    }

    suspend fun exportBillsCsv(
        context: Context,
        title: String,
        periodLabel: String,
        bills: List<BillRecordEntity>,
        fileNamePrefix: String,
        targetUri: Uri? = null
    ): Result<File?> = withContext(Dispatchers.IO) {
        runCatching {
            val totalMinor = bills.sumOf { it.amountMinor }
            val handedMinor = bills.filter { it.isHandedOver }.sumOf { it.amountMinor }
            val pendingMinor = totalMinor - handedMinor

            val sb = StringBuilder()
            sb.append('\uFEFF') // UTF-8 BOM for proper Bangla display in Excel
            sb.append(csv(title)).append(',').append(csv(periodLabel)).append('\n')
            sb.append(csv("Total Bills")).append(',').append(csv(bills.size.toString()))
                .append(',').append(csv("Total Collection")).append(',').append(csv(DateUtils.formatMinorPlain(totalMinor)))
                .append(',').append(csv("Handed Over")).append(',').append(csv(DateUtils.formatMinorPlain(handedMinor)))
                .append(',').append(csv("Pending")).append(',').append(csv(DateUtils.formatMinorPlain(pendingMinor)))
                .append("\n\n")
            sb.append("Customer ID,Customer Name,Address,Collection Date,Collection Time,Previous Bill,Current Bill,Previous Payment Status,Duplicate,Office Handover\n")
            bills.sortedWith(compareBy({ it.collectionDateEpochDay }, { it.customerId })).forEach { b ->
                sb.append(csv(b.customerId)).append(',')
                    .append(csv(b.customerName)).append(',')
                    .append(csv(b.address)).append(',')
                    .append(csv(DateUtils.formatDateIso(b.collectionDateEpochDay))).append(',')
                    .append(csv(DateUtils.formatTimeOnly(b.createdAtMillis, AppLanguage.EN))).append(',')
                    .append(csv(DateUtils.formatMinorPlain(b.previousAmountMinor))).append(',')
                    .append(csv(DateUtils.formatMinorPlain(b.amountMinor))).append(',')
                    .append(csv(if (b.previousPaymentPaid) "Yes" else "No")).append(',')
                    .append(csv(if (b.isDuplicate) "YES" else "NO")).append(',')
                    .append(csv(if (b.isHandedOver) "Handed Over" else "Pending")).append('\n')
            }
            sb.append('\n').append(csv(FOOTER_LINE)).append('\n')

            val bytes = sb.toString().toByteArray(Charsets.UTF_8)
            if (targetUri != null) {
                context.contentResolver.openOutputStream(targetUri)?.use { it.write(bytes); it.flush() }
                    ?: error("Cannot write CSV to selected file.")
                null
            } else {
                val file = File(reportsDir(context), "${fileNamePrefix}_${System.currentTimeMillis()}.csv")
                file.writeBytes(bytes)
                file
            }
        }
    }

    private fun csv(value: String): String = "\"${value.replace("\"", "\"\"")}\""

    private fun truncate(text: String, maxWidth: Float, paint: Paint): String {
        if (paint.measureText(text) <= maxWidth) return text
        var end = text.length
        while (end > 1 && paint.measureText(text.substring(0, end) + "…") > maxWidth) {
            end--
        }
        return text.substring(0, end.coerceAtLeast(1)) + "…"
    }
}
