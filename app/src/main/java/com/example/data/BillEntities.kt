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

/**
 * Exact-precision bill record stored in local SQLite via Room.
 * [amountMinor] stores amount in poisha (1 BDT = 100 minor units) so
 * addition and subtraction are 100% mathematically exact with zero floating-point drift.
 */
@Entity(
    tableName = "bill_records",
    indices = [
        Index("collectionDateEpochDay"),
        Index("yearMonth"),
        Index("customerId")
    ]
)
data class BillRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: String,
    val customerName: String,
    val amountMinor: Long,
    val collectionDateEpochDay: Long,
    val yearMonth: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

data class DailyTotalItem(
    val epochDay: Long,
    val totalMinor: Long,
    val billCount: Int,
    val uniqueCustomerCount: Int
)

data class MonthlyDayRow(
    val dayOfMonth: Int,
    val epochDay: Long,
    val totalMinor: Long,
    val billCount: Int
)

data class MonthlyReport(
    val yearMonth: String,
    val days: List<MonthlyDayRow>,
    val totalMinor: Long,
    val totalBills: Int
)

data class DashboardState(
    val todayEpochDay: Long,
    val currentYearMonth: String,
    val todayTotalMinor: Long,
    val todayBillCount: Int,
    val monthTotalMinor: Long,
    val monthBillCount: Int,
    val currentMonthReport: MonthlyReport
)
