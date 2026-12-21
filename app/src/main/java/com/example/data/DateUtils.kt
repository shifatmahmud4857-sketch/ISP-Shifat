package com.example.data

import java.math.BigDecimal
import java.math.RoundingMode
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Exact currency (poisha Long) & Bangladeshi format date utilities (API 24+ safe).
 */
object DateUtils {
    private const val MS_PER_DAY = 86_400_000L

    private val banglaMonths = listOf(
        "জানুয়ারি", "ফেব্রুয়ারি", "মার্চ", "এপ্রিল", "মে", "জুন",
        "জুলাই", "আগস্ট", "সেপ্টেম্বর", "অক্টোবর", "নভেম্বর", "ডিসেম্বর"
    )

    private val englishMonths = listOf(
        "January", "February", "March", "April", "May", "June",
        "July", "August", "September", "October", "November", "December"
    )

    fun toBanglaDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            sb.append(if (ch in '0'..'9') ('০'.code + (ch - '0')).toChar() else ch)
        }
        return sb.toString()
    }

    fun formatNumber(value: Int, language: AppLanguage): String {
        val s = value.toString()
        return if (language == AppLanguage.BN) toBanglaDigits(s) else s
    }

    fun parseAmountToMinor(raw: String): Long? {
        val normalized = raw
            .trim()
            .replace(",", "")
            .map { ch -> if (ch in '০'..'৯') ('0'.code + (ch - '০')).toChar() else ch }
            .joinToString("")
        if (normalized.isBlank()) return null
        return try {
            val bd = BigDecimal(normalized)
            if (bd <= BigDecimal.ZERO) return null
            val scaled = bd.multiply(BigDecimal(100)).setScale(0, RoundingMode.HALF_UP)
            scaled.longValueExact().takeIf { it > 0L }
        } catch (_: Exception) {
            null
        }
    }

    fun formatMinorPlain(amountMinor: Long): String {
        val whole = amountMinor / 100
        val frac = kotlin.math.abs(amountMinor % 100)
        return if (frac == 0L) whole.toString() else String.format(Locale.US, "%d.%02d", whole, frac)
    }

    fun formatMoney(amountMinor: Long, language: AppLanguage, withUnit: Boolean = false): String {
        val whole = amountMinor / 100
        val frac = kotlin.math.abs(amountMinor % 100)
        val nf = NumberFormat.getNumberInstance(Locale.US)
        val wholeStr = nf.format(whole)
        val raw = if (frac == 0L) wholeStr else String.format(Locale.US, "%s.%02d", wholeStr, frac)
        val localized = if (language == AppLanguage.BN) toBanglaDigits(raw) else raw
        return if (withUnit) {
            if (language == AppLanguage.BN) "$localized টাকা" else "৳$localized"
        } else {
            "৳$localized"
        }
    }

    fun formatMoneyPdf(amountMinor: Long): String {
        val whole = amountMinor / 100
        val frac = kotlin.math.abs(amountMinor % 100)
        val nf = NumberFormat.getNumberInstance(Locale.US)
        val wholeStr = nf.format(whole)
        return if (frac == 0L) "Tk $wholeStr" else String.format(Locale.US, "Tk %s.%02d", wholeStr, frac)
    }

    fun todayEpochDay(): Long {
        val cal = Calendar.getInstance()
        return calendarToEpochDay(cal)
    }

    fun calendarToEpochDay(cal: Calendar): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
        }
        return utc.timeInMillis / MS_PER_DAY
    }

    fun epochDayToMillis(epochDay: Long): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDay * MS_PER_DAY
        }
        return Calendar.getInstance().apply {
            clear()
            set(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH), utc.get(Calendar.DAY_OF_MONTH))
        }.timeInMillis
    }

    fun epochDayToYmd(epochDay: Long): Triple<Int, Int, Int> {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDay * MS_PER_DAY
        }
        return Triple(utc.get(Calendar.YEAR), utc.get(Calendar.MONTH) + 1, utc.get(Calendar.DAY_OF_MONTH))
    }

    fun ymdToEpochDay(year: Int, month1Based: Int, day: Int): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(year, month1Based - 1, 1)
            val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
            set(year, month1Based - 1, day.coerceIn(1, maxDay))
        }
        return utc.timeInMillis / MS_PER_DAY
    }

    fun daysInMonth(yearMonth: String): Int {
        val (y, m) = parseYearMonth(yearMonth)
        return Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(y, m - 1, 1)
        }.getActualMaximum(Calendar.DAY_OF_MONTH)
    }

    fun parseYearMonth(yearMonth: String): Pair<Int, Int> {
        val parts = yearMonth.split("-")
        val now = Calendar.getInstance()
        val y = parts.getOrNull(0)?.toIntOrNull() ?: now.get(Calendar.YEAR)
        val m = parts.getOrNull(1)?.toIntOrNull()?.coerceIn(1, 12) ?: (now.get(Calendar.MONTH) + 1)
        return y to m
    }

    fun currentYearMonth(): String {
        val cal = Calendar.getInstance()
        return String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }

    fun currentYear(): Int = Calendar.getInstance().get(Calendar.YEAR)

    fun epochDayToYearMonth(epochDay: Long): String {
        val (y, m, _) = epochDayToYmd(epochDay)
        return String.format(Locale.US, "%04d-%02d", y, m)
    }

    fun epochDayToYear(epochDay: Long): Int = epochDayToYmd(epochDay).first

    fun shiftYearMonth(yearMonth: String, deltaMonths: Int): String {
        val (y, m) = parseYearMonth(yearMonth)
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(y, m - 1, 1)
            add(Calendar.MONTH, deltaMonths)
        }
        return String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }

    fun formatDayMonth(epochDay: Long, language: AppLanguage): String {
        val (_, m, d) = epochDayToYmd(epochDay)
        val dd = String.format(Locale.US, "%02d", d)
        return if (language == AppLanguage.BN) {
            "${toBanglaDigits(dd)} ${banglaMonths[m - 1]}"
        } else {
            "$dd ${englishMonths[m - 1]}"
        }
    }

    fun formatDate(epochDay: Long, language: AppLanguage): String {
        val (y, m, d) = epochDayToYmd(epochDay)
        val dd = String.format(Locale.US, "%02d", d)
        return if (language == AppLanguage.BN) {
            "${toBanglaDigits(dd)} ${banglaMonths[m - 1]} ${toBanglaDigits(y.toString())}"
        } else {
            "$dd ${englishMonths[m - 1]} $y"
        }
    }

    fun formatMonthLabel(yearMonth: String, language: AppLanguage): String {
        val (y, m) = parseYearMonth(yearMonth)
        return if (language == AppLanguage.BN) {
            "${banglaMonths[m - 1]} ${toBanglaDigits(y.toString())}"
        } else {
            "${englishMonths[m - 1]} $y"
        }
    }

    fun formatMonthNameOnly(month1Based: Int, language: AppLanguage): String {
        val idx = (month1Based - 1).coerceIn(0, 11)
        return if (language == AppLanguage.BN) banglaMonths[idx] else englishMonths[idx]
    }

    fun formatDateIso(epochDay: Long): String {
        val (y, m, d) = epochDayToYmd(epochDay)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    fun formatTimestamp(millis: Long, language: AppLanguage): String {
        val locale = if (language == AppLanguage.BN) Locale.forLanguageTag("bn-BD") else Locale.ENGLISH
        return SimpleDateFormat("dd MMM yyyy, hh:mm a", locale).format(Date(millis))
    }

    fun formatTimeOnly(millis: Long, language: AppLanguage): String {
        val locale = if (language == AppLanguage.BN) Locale.forLanguageTag("bn-BD") else Locale.ENGLISH
        return SimpleDateFormat("hh:mm a", locale).format(Date(millis))
    }

    fun buildMonthlyReport(yearMonth: String, allBills: List<BillRecordEntity>): MonthlyReport {
        val (y, m) = parseYearMonth(yearMonth)
        val numDays = daysInMonth(yearMonth)
        val monthBills = allBills.filter { it.yearMonth == yearMonth }
        val byDay = monthBills.groupBy { it.collectionDateEpochDay }

        val rows = (1..numDays).map { day ->
            val epoch = ymdToEpochDay(y, m, day)
            val dayList = byDay[epoch].orEmpty()
            MonthlyDayRow(
                dayOfMonth = day,
                epochDay = epoch,
                totalMinor = dayList.sumOf { it.amountMinor },
                billCount = dayList.size,
                customerCount = dayList.map { it.customerId.uppercase() }.distinct().size
            )
        }
        val handedOver = monthBills.filter { it.isHandedOver }.sumOf { it.amountMinor }
        val total = monthBills.sumOf { it.amountMinor }
        return MonthlyReport(
            yearMonth = yearMonth,
            days = rows,
            totalMinor = total,
            handedOverMinor = handedOver,
            pendingMinor = total - handedOver,
            totalBills = monthBills.size,
            uniqueCustomers = monthBills.map { it.customerId.uppercase() }.distinct().size
        )
    }

    fun buildOfficeHandoverSummary(epochDay: Long, allBills: List<BillRecordEntity>): OfficeHandoverSummary {
        val dayBills = allBills
            .filter { it.collectionDateEpochDay == epochDay }
            .sortedBy { it.customerId }
        val handedList = dayBills.filter { it.isHandedOver }
        val pendingList = dayBills.filter { !it.isHandedOver }
        val totalMinor = dayBills.sumOf { it.amountMinor }
        val handedMinor = handedList.sumOf { it.amountMinor }

        return OfficeHandoverSummary(
            epochDay = epochDay,
            totalBills = dayBills.size,
            handedOverBills = handedList.size,
            pendingBills = pendingList.size,
            totalMinor = totalMinor,
            handedOverMinor = handedMinor,
            pendingMinor = totalMinor - handedMinor,
            uniqueCustomers = dayBills.map { it.customerId.uppercase() }.distinct().size,
            bills = dayBills
        )
    }

    /**
     * Exact next-month same day (clamped to end of month if needed).
     * Example: 21 Dec 2026 -> 21 Jan 2027, 10 Jan 2027 -> 10 Feb 2027, 5 Mar 2027 -> 5 Apr 2027.
     */
    fun nextCollectionEpochDay(collectionEpochDay: Long): Long {
        val (y, m, d) = epochDayToYmd(collectionEpochDay)
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(y, m - 1, 1)
            add(Calendar.MONTH, 1)
            val maxDay = getActualMaximum(Calendar.DAY_OF_MONTH)
            set(Calendar.DAY_OF_MONTH, d.coerceIn(1, maxDay))
        }
        return cal.timeInMillis / MS_PER_DAY
    }

    /**
     * Always 1 day before nextCollectionEpochDay.
     * Example: 21 Dec 2026 -> next 21 Jan 2027 -> reminder 20 Jan 2027.
     */
    fun reminderEpochDay(collectionEpochDay: Long): Long =
        nextCollectionEpochDay(collectionEpochDay) - 1L

    fun triggerMillisForDayAndTime(epochDay: Long, hour24: Int, minute: Int): Long {
        val (y, m, d) = epochDayToYmd(epochDay)
        return Calendar.getInstance().apply {
            clear()
            set(y, m - 1, d, hour24.coerceIn(0, 23), minute.coerceIn(0, 59), 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    fun combineDateAndTimeMillis(epochDay: Long, hour24: Int, minute: Int): Long =
        triggerMillisForDayAndTime(epochDay, hour24, minute)

    fun extractHourMinute(millis: Long): Pair<Int, Int> {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return cal.get(Calendar.HOUR_OF_DAY) to cal.get(Calendar.MINUTE)
    }

    fun formatHourMinute(hour24: Int, minute: Int, language: AppLanguage): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour24.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
        }
        val locale = if (language == AppLanguage.BN) Locale.forLanguageTag("bn-BD") else Locale.ENGLISH
        return SimpleDateFormat("hh:mm a", locale).format(cal.time)
    }
}

