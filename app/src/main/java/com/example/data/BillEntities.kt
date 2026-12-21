package com.example.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class AppLanguage(val code: String) {
    BN("bn"),
    EN("en");

    companion object {
        fun fromCode(code: String): AppLanguage =
            entries.firstOrNull { it.code == code } ?: BN
    }
}

object BillConstants {
    const val CUSTOMER_ID_PREFIX = "DI-"

    val FIXED_ADDRESSES = listOf(
        "চিন্নি পুকুর",
        "মিয়ার বাজার",
        "পাইরাং",
        "বণিক পাড়া / লস্কর পাড়া",
        "নেয়াজর পাড়া",
        "চুম্মা পাড়া",
        "নোয়া পাড়া",
        "ফকিরা মুড়া / বালুর চর",
        "বাহার উল্লাহ"
    )

    val EXPENSE_CATEGORIES = listOf(
        "অফিস ভাড়া",
        "ইন্টারনেট ব্যান্ডউইথ বিল",
        "বিদ্যুৎ বিল",
        "কর্মচারীর বেতন",
        "যাতায়াত খরচ",
        "খাবার খরচ",
        "যন্ত্রপাতি কেনা",
        "রাউটার / ONU / ক্যাবল খরচ",
        "মেরামত খরচ",
        "অন্যান্য খরচ"
    )

    val FIXED_AMOUNTS = listOf(
        500, 600, 700, 800, 900, 1000, 1100, 1200, 1300, 1400, 1500
    )

    val AUTO_LOCK_PRESET_MINUTES = listOf(10, 15, 30, 60)

    const val DEVELOPER_LINE_1 = "Developer By Shifat Mahmud"
    const val DEVELOPER_LINE_2 = "Banskhali, Chittagong, Bangladesh"
    const val DEVELOPER_LINE_3 = "Contact: 01859214857"

    fun normalizeCustomerId(rawSuffixOrFull: String): String {
        val cleaned = rawSuffixOrFull.trim().uppercase()
        val suffix = when {
            cleaned.startsWith(CUSTOMER_ID_PREFIX) -> cleaned.removePrefix(CUSTOMER_ID_PREFIX)
            cleaned.startsWith("DI") && cleaned.length > 2 && cleaned[2].isDigit() -> cleaned.substring(2)
            else -> cleaned
        }.trim()
        return if (suffix.isBlank()) CUSTOMER_ID_PREFIX else "$CUSTOMER_ID_PREFIX$suffix"
    }

    fun extractCustomerSuffix(customerId: String): String {
        return customerId.trim().uppercase().removePrefix(CUSTOMER_ID_PREFIX)
    }
}

@Entity(
    tableName = "bill_records",
    indices = [
        Index("collectionDateEpochDay"),
        Index("yearMonth"),
        Index("year"),
        Index("customerId"),
        Index("address")
    ]
)
data class BillRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: String,
    val customerName: String,
    val address: String,
    val previousAmountMinor: Long = 0L,
    val amountMinor: Long, // Current Bill Amount in exact poisha (BDT * 100)
    val previousPaymentPaid: Boolean = true, // true = হ্যাঁ, false = না
    val collectionDateEpochDay: Long,
    val yearMonth: String, // YYYY-MM
    val year: Int,
    val createdAtMillis: Long = System.currentTimeMillis(), // Collection date+time millis
    val isDuplicate: Boolean = false,
    val isHandedOver: Boolean = false,
    val handedOverAtMillis: Long = 0L
)

@Entity(
    tableName = "audit_logs",
    indices = [Index("billRecordId"), Index("changedAtMillis")]
)
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val billRecordId: Long,
    val actionType: String, // "EDIT" or "DELETE"
    val oldCustomerId: String,
    val oldCustomerName: String,
    val oldAddress: String,
    val oldPreviousAmountMinor: Long = 0L,
    val oldAmountMinor: Long,
    val oldPreviousPaymentPaid: Boolean = true,
    val oldHandedOver: Boolean = false,
    val oldDateEpochDay: Long,
    val newCustomerId: String? = null,
    val newCustomerName: String? = null,
    val newAddress: String? = null,
    val newPreviousAmountMinor: Long? = null,
    val newAmountMinor: Long? = null,
    val newPreviousPaymentPaid: Boolean? = null,
    val newHandedOver: Boolean? = null,
    val newDateEpochDay: Long? = null,
    val changedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "bill_reminders",
    indices = [Index("reminderEpochDay"), Index("nextCollectionEpochDay")]
)
data class BillReminderEntity(
    @PrimaryKey val customerId: String,
    val customerName: String,
    val address: String,
    val previousAmountMinor: Long,
    val lastCollectionEpochDay: Long,
    val nextCollectionEpochDay: Long,
    val reminderEpochDay: Long,
    val scheduledTriggerMillis: Long,
    val isActive: Boolean = true,
    val updatedAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "expenses",
    indices = [
        Index("expenseDateEpochDay"),
        Index("yearMonth"),
        Index("year"),
        Index("category")
    ]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val description: String,
    val amountMinor: Long, // Exact poisha (BDT * 100)
    val expenseDateEpochDay: Long,
    val yearMonth: String,
    val year: Int,
    val createdAtMillis: Long = System.currentTimeMillis(), // Date + time millis
    val note: String = ""
)

@Entity(
    tableName = "expense_audit_logs",
    indices = [Index("expenseId"), Index("changedAtMillis")]
)
data class ExpenseAuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val expenseId: Long,
    val actionType: String, // "EDIT" or "DELETE"
    val oldCategory: String,
    val oldDescription: String,
    val oldAmountMinor: Long,
    val oldDateEpochDay: Long,
    val oldNote: String,
    val newCategory: String? = null,
    val newDescription: String? = null,
    val newAmountMinor: Long? = null,
    val newDateEpochDay: Long? = null,
    val newNote: String? = null,
    val changedAtMillis: Long = System.currentTimeMillis()
)

data class DailyTotalItem(
    val epochDay: Long,
    val totalMinor: Long,
    val handedOverMinor: Long,
    val pendingMinor: Long,
    val billCount: Int,
    val handedOverCount: Int,
    val pendingCount: Int,
    val uniqueCustomerCount: Int
)

data class DailyExpenseTotalItem(
    val epochDay: Long,
    val totalMinor: Long,
    val count: Int,
    val expenses: List<ExpenseEntity>
)

data class CategoryTotalItem(
    val category: String,
    val totalMinor: Long,
    val count: Int
)

data class MonthlyDayRow(
    val dayOfMonth: Int,
    val epochDay: Long,
    val totalMinor: Long,
    val billCount: Int,
    val customerCount: Int
)

data class MonthlyReport(
    val yearMonth: String,
    val days: List<MonthlyDayRow>,
    val totalMinor: Long,
    val handedOverMinor: Long,
    val pendingMinor: Long,
    val totalBills: Int,
    val uniqueCustomers: Int
)

data class CustomerHistorySummary(
    val customerId: String,
    val customerName: String,
    val address: String,
    val totalBills: Int,
    val totalAmountMinor: Long,
    val lastCollectionEpochDay: Long,
    val bills: List<BillRecordEntity>
)

data class OfficeHandoverSummary(
    val epochDay: Long,
    val totalBills: Int,
    val handedOverBills: Int,
    val pendingBills: Int,
    val totalMinor: Long,
    val handedOverMinor: Long,
    val pendingMinor: Long,
    val uniqueCustomers: Int,
    val bills: List<BillRecordEntity>
)

data class DashboardState(
    val todayEpochDay: Long,
    val currentYearMonth: String,
    val todayTotalMinor: Long,
    val todayBillCount: Int,
    val todayCustomerCount: Int,
    val todayExpenseMinor: Long,
    val monthExpenseMinor: Long,
    val totalIncomeAllMinor: Long,
    val totalExpenseAllMinor: Long,
    val netBalanceAllMinor: Long,
    val todayHandedOverMinor: Long,
    val todayPendingMinor: Long,
    val totalHandedOverAllMinor: Long,
    val totalPendingAllMinor: Long,
    val totalHandedOverBillCount: Int,
    val totalPendingBillCount: Int,
    val totalCustomerCount: Int,
    val monthTotalMinor: Long,
    val monthBillCount: Int,
    val currentMonthReport: MonthlyReport,
    val upcomingReminders: List<BillReminderEntity>,
    val recentBills: List<BillRecordEntity>,
    val recentExpenses: List<ExpenseEntity>
)
