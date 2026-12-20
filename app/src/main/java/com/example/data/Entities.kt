package com.example.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

enum class ConnectionStatus(val key: String) {
    ACTIVE("ACTIVE"),
    DISABLED("DISABLED");

    companion object {
        fun fromKey(key: String): ConnectionStatus =
            entries.firstOrNull { it.key == key } ?: ACTIVE
    }
}

enum class PaymentMethod(val key: String) {
    CASH("CASH"),
    BKASH("BKASH"),
    NAGAD("NAGAD"),
    BANK("BANK");

    companion object {
        fun fromKey(key: String): PaymentMethod =
            entries.firstOrNull { it.key == key } ?: CASH
    }
}

enum class BillStatus {
    PAID,
    PARTIAL,
    UNPAID,
    OVERDUE
}

enum class ReportType {
    DAILY,
    MONTHLY,
    YEARLY,
    CUSTOMER_WISE,
    DUE,
    PAYMENT
}

enum class AppLanguage(val code: String) {
    BN("bn"),
    EN("en");

    companion object {
        fun fromCode(code: String): AppLanguage =
            entries.firstOrNull { it.code == code } ?: BN
    }
}

@Entity(
    tableName = "customers",
    indices = [Index(value = ["customerCode"], unique = true)]
)
data class CustomerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerCode: String,
    val name: String,
    val mobile: String,
    val address: String,
    val monthlyBill: Double,
    val previousDue: Double = 0.0,
    val connectionDateEpochDay: Long,
    val dueDayOfMonth: Int = 10,
    val nextDueDateEpochDay: Long,
    val autoCloseGraceDays: Int = 3,
    val packageName: String,
    val connectionStatus: String = ConnectionStatus.ACTIVE.key,
    val pppoeUser: String = "",
    val notes: String = "",
    val lastPaidMonth: String = "",
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "payments",
    foreignKeys = [
        ForeignKey(
            entity = CustomerEntity::class,
            parentColumns = ["id"],
            childColumns = ["customerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("customerId"), Index("paymentDateEpochDay"), Index("billingMonth")]
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val customerId: Long,
    val customerCode: String,
    val customerName: String,
    val amount: Double,
    val paymentDateEpochDay: Long,
    val paymentTimestampMillis: Long = System.currentTimeMillis(),
    val billingMonth: String,
    val method: String = PaymentMethod.CASH.key,
    val reference: String = "",
    val note: String = ""
)

@Entity(
    tableName = "expenses",
    indices = [Index("expenseDateEpochDay")]
)
data class ExpenseEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String,
    val amount: Double,
    val expenseDateEpochDay: Long,
    val timestampMillis: Long = System.currentTimeMillis(),
    val method: String = PaymentMethod.CASH.key,
    val note: String = ""
)

data class CustomerBillingSummary(
    val customer: CustomerEntity,
    val paidThisMonth: Double,
    val totalPayable: Double,
    val remainingDue: Double,
    val status: BillStatus,
    val closingDateEpochDay: Long,
    val daysUntilDue: Long,
    val daysUntilClose: Long,
    val isDueReminderActive: Boolean,
    val lastPaymentDateEpochDay: Long?
) {
    val isActive: Boolean get() = customer.connectionStatus == ConnectionStatus.ACTIVE.key
}

data class DailySummary(
    val epochDay: Long,
    val totalCollection: Double,
    val totalExpense: Double,
    val netBalance: Double,
    val paidCustomerCount: Int,
    val unpaidCustomerCount: Int,
    val cashTotal: Double,
    val bkashTotal: Double,
    val nagadTotal: Double,
    val bankTotal: Double,
    val payments: List<PaymentEntity>,
    val expenses: List<ExpenseEntity>
)

data class DashboardMetrics(
    val totalCustomers: Int,
    val activeCustomers: Int,
    val disabledCustomers: Int,
    val todayCollection: Double,
    val thisMonthCollection: Double,
    val thisMonthExpense: Double,
    val totalDueAmount: Double,
    val todayPaidCustomers: Int,
    val unpaidCustomers: Int,
    val overdueCustomers: Int,
    val upcomingClosings: List<CustomerBillingSummary>,
    val reminderAlerts: List<CustomerBillingSummary>
)
