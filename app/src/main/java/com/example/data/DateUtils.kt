package com.example.data

import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.abs

/**
 * API-level 24 compatible date utilities using epoch days (UTC midnight normalized).
 */
object DateUtils {
    private const val MS_PER_DAY = 86_400_000L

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
            set(
                utc.get(Calendar.YEAR),
                utc.get(Calendar.MONTH),
                utc.get(Calendar.DAY_OF_MONTH)
            )
        }.timeInMillis
    }

    fun epochDayToYmd(epochDay: Long): Triple<Int, Int, Int> {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDay * MS_PER_DAY
        }
        return Triple(
            utc.get(Calendar.YEAR),
            utc.get(Calendar.MONTH) + 1,
            utc.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun ymdToEpochDay(year: Int, month1Based: Int, day: Int): Long {
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            val maxDay = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                clear()
                set(year, month1Based - 1, 1)
            }.getActualMaximum(Calendar.DAY_OF_MONTH)
            set(year, month1Based - 1, day.coerceIn(1, maxDay))
        }
        return utc.timeInMillis / MS_PER_DAY
    }

    fun currentYearMonth(): String {
        val cal = Calendar.getInstance()
        return String.format(Locale.US, "%04d-%02d", cal.get(Calendar.YEAR), cal.get(Calendar.MONTH) + 1)
    }

    fun epochDayToYearMonth(epochDay: Long): String {
        val (y, m, _) = epochDayToYmd(epochDay)
        return String.format(Locale.US, "%04d-%02d", y, m)
    }

    fun epochDayToYear(epochDay: Long): Int {
        return epochDayToYmd(epochDay).first
    }

    fun formatDate(epochDay: Long, language: AppLanguage = AppLanguage.EN): String {
        val locale = if (language == AppLanguage.BN) Locale.forLanguageTag("bn-BD") else Locale.ENGLISH
        val sdf = SimpleDateFormat("dd MMM yyyy", locale)
        return sdf.format(Date(epochDayToMillis(epochDay)))
    }

    fun formatShortDate(epochDay: Long, language: AppLanguage = AppLanguage.EN): String {
        val locale = if (language == AppLanguage.BN) Locale.forLanguageTag("bn-BD") else Locale.ENGLISH
        val sdf = SimpleDateFormat("dd MMM", locale)
        return sdf.format(Date(epochDayToMillis(epochDay)))
    }

    fun formatDateIso(epochDay: Long): String {
        val (y, m, d) = epochDayToYmd(epochDay)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    fun formatMonthLabel(yearMonth: String, language: AppLanguage): String {
        val parts = yearMonth.split("-")
        if (parts.size != 2) return yearMonth
        val year = parts[0].toIntOrNull() ?: return yearMonth
        val month = parts[1].toIntOrNull() ?: return yearMonth
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, month - 1, 1)
        }
        val locale = if (language == AppLanguage.BN) Locale.forLanguageTag("bn-BD") else Locale.ENGLISH
        return SimpleDateFormat("MMMM yyyy", locale).format(cal.time)
    }

    fun formatTimestamp(millis: Long, language: AppLanguage): String {
        val locale = if (language == AppLanguage.BN) Locale.forLanguageTag("bn-BD") else Locale.ENGLISH
        return SimpleDateFormat("dd MMM yyyy, hh:mm a", locale).format(Date(millis))
    }

    fun nextMonthSameDay(yearMonth: String, dueDay: Int): Long {
        val parts = yearMonth.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: Calendar.getInstance().get(Calendar.YEAR)
        val m = parts.getOrNull(1)?.toIntOrNull() ?: (Calendar.getInstance().get(Calendar.MONTH) + 1)
        return ymdToEpochDay(y, m, dueDay)
    }

    fun formatCurrency(amount: Double, language: AppLanguage = AppLanguage.EN): String {
        val nf = NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = if (abs(amount - amount.toLong()) < 0.005) 0 else 2
            maximumFractionDigits = 2
        }
        val formatted = nf.format(amount)
        return "৳$formatted"
    }

    fun parseCurrencyPlain(amount: Double): String {
        return if (abs(amount - amount.toLong()) < 0.005) {
            amount.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", amount)
        }
    }

    fun computeBillingSummary(
        customer: CustomerEntity,
        allPaymentsForCustomer: List<PaymentEntity>,
        currentMonth: String = currentYearMonth(),
        todayEpochDay: Long = todayEpochDay()
    ): CustomerBillingSummary {
        val paidThisMonth = allPaymentsForCustomer
            .filter { it.billingMonth == currentMonth }
            .sumOf { it.amount }
        val totalPayable = (customer.monthlyBill + customer.previousDue).coerceAtLeast(0.0)
        val remainingDue = (totalPayable - paidThisMonth).coerceAtLeast(0.0)

        val daysUntilDue = customer.nextDueDateEpochDay - todayEpochDay
        val closingDateEpochDay = customer.nextDueDateEpochDay + customer.autoCloseGraceDays
        val daysUntilClose = closingDateEpochDay - todayEpochDay

        val status = when {
            remainingDue <= 0.0 -> BillStatus.PAID
            todayEpochDay > customer.nextDueDateEpochDay -> BillStatus.OVERDUE
            paidThisMonth > 0.0 -> BillStatus.PARTIAL
            else -> BillStatus.UNPAID
        }

        val isDueReminderActive = remainingDue > 0.0 && (
            daysUntilDue in 0..3 ||
                daysUntilClose in 0..3 ||
                status == BillStatus.OVERDUE
            )

        val lastPaymentDate = allPaymentsForCustomer.maxByOrNull { it.paymentDateEpochDay }?.paymentDateEpochDay

        return CustomerBillingSummary(
            customer = customer,
            paidThisMonth = paidThisMonth,
            totalPayable = totalPayable,
            remainingDue = remainingDue,
            status = status,
            closingDateEpochDay = closingDateEpochDay,
            daysUntilDue = daysUntilDue,
            daysUntilClose = daysUntilClose,
            isDueReminderActive = isDueReminderActive,
            lastPaymentDateEpochDay = lastPaymentDate
        )
    }

    fun computePreviousYearMonth(currentYm: String): String {
        val parts = currentYm.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: return currentYm
        val m = parts.getOrNull(1)?.toIntOrNull() ?: return currentYm
        return if (m <= 1) {
            String.format(Locale.US, "%04d-12", y - 1)
        } else {
            String.format(Locale.US, "%04d-%02d", y, m - 1)
        }
    }
}
