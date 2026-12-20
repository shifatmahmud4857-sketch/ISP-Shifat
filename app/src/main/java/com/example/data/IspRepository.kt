package com.example.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.io.File
import java.util.Locale

class IspRepository(
    private val context: Context,
    private val database: IspDatabase,
    val prefs: PreferencesManager,
    val backupManager: BackupManager
) {
    private val customerDao = database.customerDao()
    private val paymentDao = database.paymentDao()
    private val expenseDao = database.expenseDao()

    val customersFlow: Flow<List<CustomerEntity>> = customerDao.observeAllCustomers()
    val paymentsFlow: Flow<List<PaymentEntity>> = paymentDao.observeAllPayments()
    val expensesFlow: Flow<List<ExpenseEntity>> = expenseDao.observeAllExpenses()
    val settingsFlow: Flow<AppSettings> = prefs.settingsFlow

    val billingSummariesFlow: Flow<List<CustomerBillingSummary>> =
        combine(customersFlow, paymentsFlow) { customers, payments ->
            val currentYm = DateUtils.currentYearMonth()
            val today = DateUtils.todayEpochDay()
            val paymentsByCustomer = payments.groupBy { it.customerId }
            customers.map { customer ->
                DateUtils.computeBillingSummary(
                    customer = customer,
                    allPaymentsForCustomer = paymentsByCustomer[customer.id].orEmpty(),
                    currentMonth = currentYm,
                    todayEpochDay = today
                )
            }
        }

    fun observeCustomerById(id: Long): Flow<CustomerEntity?> = customerDao.observeCustomerById(id)

    fun observePaymentsForCustomer(customerId: Long): Flow<List<PaymentEntity>> =
        paymentDao.observePaymentsForCustomer(customerId)

    /**
     * Automatically rolls unpaid balances from previous month into [CustomerEntity.previousDue]
     * when a new calendar month begins, ensuring arrears carry over cleanly without duplication.
     */
    suspend fun runMonthlyRolloverIfNeeded() {
        val currentYm = DateUtils.currentYearMonth()
        val settings = prefs.getSettingsOnce()
        val lastYm = settings.lastRolloverMonth

        if (lastYm.isBlank()) {
            prefs.setLastRolloverMonth(currentYm)
            return
        }
        if (lastYm >= currentYm) return

        val allCustomers = customerDao.getAllCustomersOnce()
        val allPayments = paymentDao.getAllPaymentsOnce()
        val paymentsByCustomer = allPayments.groupBy { it.customerId }

        database.withTransaction {
            for (customer in allCustomers) {
                val paidInLastMonth = paymentsByCustomer[customer.id].orEmpty()
                    .filter { it.billingMonth == lastYm }
                    .sumOf { it.amount }
                val owedLastMonth = (customer.monthlyBill + customer.previousDue - paidInLastMonth)
                    .coerceAtLeast(0.0)
                val newDueEpoch = DateUtils.nextMonthSameDay(currentYm, customer.dueDayOfMonth)
                customerDao.updateCustomer(
                    customer.copy(
                        previousDue = owedLastMonth,
                        nextDueDateEpochDay = newDueEpoch
                    )
                )
            }
        }
        prefs.setLastRolloverMonth(currentYm)
        maybeAutoBackup()
    }

    suspend fun generateNextCustomerCode(): String {
        val existing = customerDao.getAllCustomersOnce()
        val maxNum = existing.mapNotNull { c ->
            c.customerCode.substringAfterLast("-", "").toIntOrNull()
        }.maxOrNull() ?: 1000
        return String.format(Locale.US, "ISP-%04d", maxNum + 1)
    }

    suspend fun addCustomer(customer: CustomerEntity): Result<Long> = runCatching {
        val codeTaken = customerDao.getCustomerByCode(customer.customerCode.trim()) != null
        require(!codeTaken) { "Customer ID '${customer.customerCode}' already exists." }
        val id = customerDao.insertCustomer(customer.copy(customerCode = customer.customerCode.trim()))
        maybeAutoBackup()
        id
    }

    suspend fun updateCustomer(customer: CustomerEntity): Result<Unit> = runCatching {
        val conflict = customerDao.getCustomerByCode(customer.customerCode.trim())
        require(conflict == null || conflict.id == customer.id) {
            "Customer ID '${customer.customerCode}' is already used by another customer."
        }
        customerDao.updateCustomer(customer.copy(customerCode = customer.customerCode.trim()))
        maybeAutoBackup()
    }

    suspend fun deleteCustomer(customer: CustomerEntity): Result<Unit> = runCatching {
        customerDao.deleteCustomer(customer)
        maybeAutoBackup()
    }

    suspend fun setCustomerConnectionStatus(customer: CustomerEntity, status: ConnectionStatus): Result<Unit> =
        runCatching {
            customerDao.updateCustomer(customer.copy(connectionStatus = status.key))
            maybeAutoBackup()
        }

    suspend fun recordPayment(
        customer: CustomerEntity,
        amount: Double,
        method: PaymentMethod,
        paymentDateEpochDay: Long,
        billingMonth: String = DateUtils.currentYearMonth(),
        reference: String = "",
        note: String = ""
    ): Result<Unit> = runCatching {
        require(amount > 0.0) { "Payment amount must be greater than zero." }
        database.withTransaction {
            paymentDao.insertPayment(
                PaymentEntity(
                    customerId = customer.id,
                    customerCode = customer.customerCode,
                    customerName = customer.name,
                    amount = amount,
                    paymentDateEpochDay = paymentDateEpochDay,
                    billingMonth = billingMonth,
                    method = method.key,
                    reference = reference.trim(),
                    note = note.trim()
                )
            )
            // Compute updated paid total for the billing month
            val allPayments = paymentDao.getAllPaymentsOnce()
                .filter { it.customerId == customer.id && it.billingMonth == billingMonth }
            val paidNow = allPayments.sumOf { it.amount }
            val totalDue = customer.monthlyBill + customer.previousDue
            val updatedCustomer = if (paidNow >= totalDue && totalDue > 0.0) {
                customer.copy(lastPaidMonth = billingMonth)
            } else {
                customer
            }
            customerDao.updateCustomer(updatedCustomer)
        }
        maybeAutoBackup()
    }

    suspend fun deletePayment(payment: PaymentEntity): Result<Unit> = runCatching {
        paymentDao.deletePayment(payment)
        maybeAutoBackup()
    }

    suspend fun addExpense(expense: ExpenseEntity): Result<Unit> = runCatching {
        require(expense.amount > 0.0) { "Expense amount must be greater than zero." }
        expenseDao.insertExpense(expense)
        maybeAutoBackup()
    }

    suspend fun deleteExpense(expense: ExpenseEntity): Result<Unit> = runCatching {
        expenseDao.deleteExpense(expense)
        maybeAutoBackup()
    }

    suspend fun buildBackupPayload(): BackupPayload {
        val settings = prefs.getSettingsOnce()
        return BackupPayload(
            schemaVersion = 1,
            businessName = settings.businessName,
            exportedAtMillis = System.currentTimeMillis(),
            customers = customerDao.getAllCustomersOnce(),
            payments = paymentDao.getAllPaymentsOnce(),
            expenses = expenseDao.getAllExpensesOnce()
        )
    }

    suspend fun maybeAutoBackup() {
        val settings = prefs.getSettingsOnce()
        if (!settings.autoBackupEnabled) return
        val payload = buildBackupPayload()
        backupManager.saveAutoBackup(payload).onSuccess {
            prefs.setLastBackupMillis(payload.exportedAtMillis)
        }
    }

    suspend fun runManualLocalBackup(): Result<File> {
        val payload = buildBackupPayload()
        return backupManager.saveAutoBackup(payload).onSuccess {
            prefs.setLastBackupMillis(payload.exportedAtMillis)
        }
    }

    suspend fun exportBackupToUri(uri: Uri): Result<Unit> {
        val payload = buildBackupPayload()
        return backupManager.writeToUri(uri, payload).onSuccess {
            prefs.setLastBackupMillis(payload.exportedAtMillis)
        }
    }

    suspend fun restoreFromPayload(payload: BackupPayload): Result<Unit> = runCatching {
        database.withTransaction {
            paymentDao.deleteAll()
            customerDao.deleteAll()
            expenseDao.deleteAll()
            if (payload.customers.isNotEmpty()) customerDao.insertAll(payload.customers)
            if (payload.payments.isNotEmpty()) paymentDao.insertAll(payload.payments)
            if (payload.expenses.isNotEmpty()) expenseDao.insertAll(payload.expenses)
        }
        prefs.setLastBackupMillis(System.currentTimeMillis())
    }

    suspend fun restoreFromAutoBackup(): Result<BackupPayload> {
        val loaded = backupManager.readAutoBackup()
        return loaded.mapCatching { payload ->
            restoreFromPayload(payload).getOrThrow()
            payload
        }
    }

    suspend fun restoreFromUri(uri: Uri): Result<BackupPayload> {
        val loaded = backupManager.readFromUri(uri)
        return loaded.mapCatching { payload ->
            restoreFromPayload(payload).getOrThrow()
            payload
        }
    }

    suspend fun triggerDailyRemindersIfNeeded(summaries: List<CustomerBillingSummary>) {
        val settings = prefs.getSettingsOnce()
        if (!settings.remindersEnabled) return
        val today = DateUtils.todayEpochDay()
        if (settings.lastReminderNotifiedDay == today) return
        val alerts = summaries.filter { it.isDueReminderActive }
        if (alerts.isNotEmpty()) {
            NotificationHelper.postBillingReminders(context, alerts, settings.language)
            prefs.setLastReminderNotifiedDay(today)
        }
    }

    fun computeDashboardMetrics(
        summaries: List<CustomerBillingSummary>,
        payments: List<PaymentEntity>,
        expenses: List<ExpenseEntity>
    ): DashboardMetrics {
        val today = DateUtils.todayEpochDay()
        val currentYm = DateUtils.currentYearMonth()

        val activeCount = summaries.count { it.isActive }
        val disabledCount = summaries.size - activeCount

        val todayPayments = payments.filter { it.paymentDateEpochDay == today }
        val todayCollection = todayPayments.sumOf { it.amount }
        val todayPaidCustomers = todayPayments.map { it.customerId }.distinct().size

        val monthCollection = payments
            .filter { it.billingMonth == currentYm }
            .sumOf { it.amount }
        val monthExpense = expenses
            .filter { DateUtils.epochDayToYearMonth(it.expenseDateEpochDay) == currentYm }
            .sumOf { it.amount }

        val totalDue = summaries.sumOf { it.remainingDue }
        val unpaidCount = summaries.count { it.remainingDue > 0.0 }
        val overdueCount = summaries.count { it.status == BillStatus.OVERDUE }

        val upcomingClosings = summaries
            .filter { it.isActive && it.remainingDue > 0.0 }
            .sortedBy { it.closingDateEpochDay }
            .take(5)

        val reminderAlerts = summaries
            .filter { it.isDueReminderActive }
            .sortedBy { it.closingDateEpochDay }

        return DashboardMetrics(
            totalCustomers = summaries.size,
            activeCustomers = activeCount,
            disabledCustomers = disabledCount,
            todayCollection = todayCollection,
            thisMonthCollection = monthCollection,
            thisMonthExpense = monthExpense,
            totalDueAmount = totalDue,
            todayPaidCustomers = todayPaidCustomers,
            unpaidCustomers = unpaidCount,
            overdueCustomers = overdueCount,
            upcomingClosings = upcomingClosings,
            reminderAlerts = reminderAlerts
        )
    }

    fun computeDailySummary(
        epochDay: Long,
        summaries: List<CustomerBillingSummary>,
        allPayments: List<PaymentEntity>,
        allExpenses: List<ExpenseEntity>
    ): DailySummary {
        val dayPayments = allPayments.filter { it.paymentDateEpochDay == epochDay }
        val dayExpenses = allExpenses.filter { it.expenseDateEpochDay == epochDay }
        val totalCollection = dayPayments.sumOf { it.amount }
        val totalExpense = dayExpenses.sumOf { it.amount }

        return DailySummary(
            epochDay = epochDay,
            totalCollection = totalCollection,
            totalExpense = totalExpense,
            netBalance = totalCollection - totalExpense,
            paidCustomerCount = dayPayments.map { it.customerId }.distinct().size,
            unpaidCustomerCount = summaries.count { it.remainingDue > 0.0 },
            cashTotal = dayPayments.filter { it.method == PaymentMethod.CASH.key }.sumOf { it.amount },
            bkashTotal = dayPayments.filter { it.method == PaymentMethod.BKASH.key }.sumOf { it.amount },
            nagadTotal = dayPayments.filter { it.method == PaymentMethod.NAGAD.key }.sumOf { it.amount },
            bankTotal = dayPayments.filter { it.method == PaymentMethod.BANK.key }.sumOf { it.amount },
            payments = dayPayments,
            expenses = dayExpenses
        )
    }
}
