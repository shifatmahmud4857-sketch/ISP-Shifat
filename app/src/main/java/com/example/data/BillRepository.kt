package com.example.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.example.notifications.ReminderScheduler
import kotlinx.coroutines.flow.Flow
import java.io.File

class BillRepository(
    private val context: Context,
    private val database: BillDatabase,
    val prefs: BillPreferences,
    val backupManager: BackupManager
) {
    private val billDao = database.billDao()
    private val auditDao = database.auditLogDao()
    private val reminderDao = database.billReminderDao()
    private val expenseDao = database.expenseDao()
    private val expenseAuditDao = database.expenseAuditLogDao()

    val allBillsFlow: Flow<List<BillRecordEntity>> = billDao.observeAllBills()
    val allAuditLogsFlow: Flow<List<AuditLogEntity>> = auditDao.observeAllLogs()
    val activeRemindersFlow: Flow<List<BillReminderEntity>> = reminderDao.observeActiveReminders()
    val allExpensesFlow: Flow<List<ExpenseEntity>> = expenseDao.observeAllExpenses()
    val expenseAuditLogsFlow: Flow<List<ExpenseAuditLogEntity>> = expenseAuditDao.observeAllLogs()
    val prefsFlow: Flow<BillPrefs> = prefs.prefsFlow

    suspend fun findLatestCustomer(customerId: String): BillRecordEntity? {
        val normalized = BillConstants.normalizeCustomerId(customerId)
        if (normalized == BillConstants.CUSTOMER_ID_PREFIX) return null
        return billDao.findLatestByCustomerId(normalized)
    }

    suspend fun isDuplicateInMonth(customerId: String, collectionDateEpochDay: Long): Boolean {
        val normalized = BillConstants.normalizeCustomerId(customerId)
        val ym = DateUtils.epochDayToYearMonth(collectionDateEpochDay)
        return billDao.countBillsForCustomerInMonth(normalized, ym) > 0
    }

    suspend fun addBill(
        rawCustomerId: String,
        customerName: String,
        address: String,
        previousAmountMinor: Long,
        amountMinor: Long,
        previousPaymentPaid: Boolean,
        collectionDateEpochDay: Long,
        collectionTimeMillis: Long,
        isDuplicate: Boolean
    ): Result<Long> = runCatching {
        val normalizedId = BillConstants.normalizeCustomerId(rawCustomerId)
        require(normalizedId.length > BillConstants.CUSTOMER_ID_PREFIX.length) { "Customer ID is required." }
        require(customerName.isNotBlank()) { "Customer name is required." }
        require(address.isNotBlank()) { "Address is required." }
        require(amountMinor > 0L) { "Amount must be greater than zero." }
        val ym = DateUtils.epochDayToYearMonth(collectionDateEpochDay)
        val yr = DateUtils.epochDayToYear(collectionDateEpochDay)

        val insertedId = billDao.insertBill(
            BillRecordEntity(
                customerId = normalizedId,
                customerName = customerName.trim(),
                address = address.trim(),
                previousAmountMinor = previousAmountMinor.coerceAtLeast(0L),
                amountMinor = amountMinor,
                previousPaymentPaid = previousPaymentPaid,
                collectionDateEpochDay = collectionDateEpochDay,
                yearMonth = ym,
                year = yr,
                createdAtMillis = collectionTimeMillis,
                isDuplicate = isDuplicate
            )
        )
        refreshReminderForCustomer(normalizedId)
        insertedId
    }

    suspend fun updateBillWithAudit(
        existing: BillRecordEntity,
        rawCustomerId: String,
        customerName: String,
        address: String,
        previousAmountMinor: Long,
        amountMinor: Long,
        previousPaymentPaid: Boolean,
        collectionDateEpochDay: Long,
        collectionTimeMillis: Long,
        isHandedOver: Boolean
    ): Result<Unit> = runCatching {
        val normalizedId = BillConstants.normalizeCustomerId(rawCustomerId)
        require(normalizedId.length > BillConstants.CUSTOMER_ID_PREFIX.length) { "Customer ID is required." }
        require(customerName.isNotBlank()) { "Customer name is required." }
        require(address.isNotBlank()) { "Address is required." }
        require(amountMinor > 0L) { "Amount must be greater than zero." }
        val ym = DateUtils.epochDayToYearMonth(collectionDateEpochDay)
        val yr = DateUtils.epochDayToYear(collectionDateEpochDay)
        val handedOverAt = when {
            isHandedOver && !existing.isHandedOver -> System.currentTimeMillis()
            isHandedOver -> existing.handedOverAtMillis
            else -> 0L
        }

        database.withTransaction {
            billDao.updateBill(
                existing.copy(
                    customerId = normalizedId,
                    customerName = customerName.trim(),
                    address = address.trim(),
                    previousAmountMinor = previousAmountMinor.coerceAtLeast(0L),
                    amountMinor = amountMinor,
                    previousPaymentPaid = previousPaymentPaid,
                    collectionDateEpochDay = collectionDateEpochDay,
                    yearMonth = ym,
                    year = yr,
                    createdAtMillis = collectionTimeMillis,
                    isHandedOver = isHandedOver,
                    handedOverAtMillis = handedOverAt
                )
            )
            auditDao.insertLog(
                AuditLogEntity(
                    billRecordId = existing.id,
                    actionType = "EDIT",
                    oldCustomerId = existing.customerId,
                    oldCustomerName = existing.customerName,
                    oldAddress = existing.address,
                    oldPreviousAmountMinor = existing.previousAmountMinor,
                    oldAmountMinor = existing.amountMinor,
                    oldPreviousPaymentPaid = existing.previousPaymentPaid,
                    oldHandedOver = existing.isHandedOver,
                    oldDateEpochDay = existing.collectionDateEpochDay,
                    newCustomerId = normalizedId,
                    newCustomerName = customerName.trim(),
                    newAddress = address.trim(),
                    newPreviousAmountMinor = previousAmountMinor.coerceAtLeast(0L),
                    newAmountMinor = amountMinor,
                    newPreviousPaymentPaid = previousPaymentPaid,
                    newHandedOver = isHandedOver,
                    newDateEpochDay = collectionDateEpochDay,
                    changedAtMillis = System.currentTimeMillis()
                )
            )
        }

        if (!existing.customerId.equals(normalizedId, ignoreCase = true)) {
            refreshReminderForCustomer(existing.customerId)
        }
        refreshReminderForCustomer(normalizedId)
    }

    suspend fun deleteBillWithAudit(bill: BillRecordEntity): Result<Unit> = runCatching {
        database.withTransaction {
            auditDao.insertLog(
                AuditLogEntity(
                    billRecordId = bill.id,
                    actionType = "DELETE",
                    oldCustomerId = bill.customerId,
                    oldCustomerName = bill.customerName,
                    oldAddress = bill.address,
                    oldPreviousAmountMinor = bill.previousAmountMinor,
                    oldAmountMinor = bill.amountMinor,
                    oldPreviousPaymentPaid = bill.previousPaymentPaid,
                    oldHandedOver = bill.isHandedOver,
                    oldDateEpochDay = bill.collectionDateEpochDay,
                    changedAtMillis = System.currentTimeMillis()
                )
            )
            billDao.deleteBill(bill)
        }
        refreshReminderForCustomer(bill.customerId)
    }

    suspend fun setHandoverStatus(billId: Long, handedOver: Boolean): Result<Unit> = runCatching {
        billDao.updateHandoverStatus(
            id = billId,
            handedOver = handedOver,
            timestamp = if (handedOver) System.currentTimeMillis() else 0L
        )
    }

    // ---- Expense CRUD + Audit History ----

    suspend fun addExpense(
        category: String,
        description: String,
        amountMinor: Long,
        expenseDateEpochDay: Long,
        expenseTimeMillis: Long,
        note: String
    ): Result<Long> = runCatching {
        require(category.isNotBlank()) { "Category is required." }
        require(amountMinor > 0L) { "Amount must be greater than zero." }
        expenseDao.insertExpense(
            ExpenseEntity(
                category = category.trim(),
                description = description.trim(),
                amountMinor = amountMinor,
                expenseDateEpochDay = expenseDateEpochDay,
                yearMonth = DateUtils.epochDayToYearMonth(expenseDateEpochDay),
                year = DateUtils.epochDayToYear(expenseDateEpochDay),
                createdAtMillis = expenseTimeMillis,
                note = note.trim()
            )
        )
    }

    suspend fun updateExpenseWithAudit(
        existing: ExpenseEntity,
        category: String,
        description: String,
        amountMinor: Long,
        expenseDateEpochDay: Long,
        expenseTimeMillis: Long,
        note: String
    ): Result<Unit> = runCatching {
        require(category.isNotBlank()) { "Category is required." }
        require(amountMinor > 0L) { "Amount must be greater than zero." }
        database.withTransaction {
            expenseDao.updateExpense(
                existing.copy(
                    category = category.trim(),
                    description = description.trim(),
                    amountMinor = amountMinor,
                    expenseDateEpochDay = expenseDateEpochDay,
                    yearMonth = DateUtils.epochDayToYearMonth(expenseDateEpochDay),
                    year = DateUtils.epochDayToYear(expenseDateEpochDay),
                    createdAtMillis = expenseTimeMillis,
                    note = note.trim()
                )
            )
            expenseAuditDao.insertLog(
                ExpenseAuditLogEntity(
                    expenseId = existing.id,
                    actionType = "EDIT",
                    oldCategory = existing.category,
                    oldDescription = existing.description,
                    oldAmountMinor = existing.amountMinor,
                    oldDateEpochDay = existing.expenseDateEpochDay,
                    oldNote = existing.note,
                    newCategory = category.trim(),
                    newDescription = description.trim(),
                    newAmountMinor = amountMinor,
                    newDateEpochDay = expenseDateEpochDay,
                    newNote = note.trim(),
                    changedAtMillis = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun deleteExpenseWithAudit(expense: ExpenseEntity): Result<Unit> = runCatching {
        database.withTransaction {
            expenseAuditDao.insertLog(
                ExpenseAuditLogEntity(
                    expenseId = expense.id,
                    actionType = "DELETE",
                    oldCategory = expense.category,
                    oldDescription = expense.description,
                    oldAmountMinor = expense.amountMinor,
                    oldDateEpochDay = expense.expenseDateEpochDay,
                    oldNote = expense.note,
                    changedAtMillis = System.currentTimeMillis()
                )
            )
            expenseDao.deleteExpense(expense)
        }
    }

    suspend fun refreshReminderForCustomer(customerId: String) {
        val normalized = BillConstants.normalizeCustomerId(customerId)
        val latest = billDao.findLatestByCustomerId(normalized)
        if (latest == null) {
            reminderDao.deleteByCustomerId(normalized)
            ReminderScheduler.cancelReminder(context, normalized)
            return
        }

        val currentPrefs = prefs.getOnce()
        val nextColDay = DateUtils.nextCollectionEpochDay(latest.collectionDateEpochDay)
        val reminderDay = nextColDay - 1L
        val triggerMillis = DateUtils.triggerMillisForDayAndTime(
            reminderDay,
            currentPrefs.reminderHour,
            currentPrefs.reminderMinute
        )

        val entity = BillReminderEntity(
            customerId = normalized,
            customerName = latest.customerName,
            address = latest.address,
            previousAmountMinor = latest.amountMinor,
            lastCollectionEpochDay = latest.collectionDateEpochDay,
            nextCollectionEpochDay = nextColDay,
            reminderEpochDay = reminderDay,
            scheduledTriggerMillis = triggerMillis,
            isActive = true,
            updatedAtMillis = System.currentTimeMillis()
        )
        reminderDao.upsertReminder(entity)

        if (currentPrefs.remindersEnabled) {
            ReminderScheduler.scheduleReminder(context, entity)
        } else {
            ReminderScheduler.cancelReminder(context, normalized)
        }
    }

    suspend fun rescheduleAllReminders() {
        ReminderScheduler.rescheduleAllActiveReminders(context)
    }

    suspend fun exportBackupToUri(uri: Uri): Result<Int> = runCatching {
        val bills = billDao.getAllBillsOnce()
        val logs = auditDao.getAllLogsOnce()
        val reminders = reminderDao.getAllRemindersOnce()
        val expenses = expenseDao.getAllExpensesOnce()
        val expLogs = expenseAuditDao.getAllLogsOnce()
        val now = System.currentTimeMillis()
        backupManager.writeToUri(
            uri,
            BillBackupPayload(
                exportedAtMillis = now,
                bills = bills,
                auditLogs = logs,
                reminders = reminders,
                expenses = expenses,
                expenseAuditLogs = expLogs
            )
        ).getOrThrow()
        prefs.setLastBackupMillis(now)
        bills.size + expenses.size
    }

    suspend fun createShareableBackup(): Result<File> = runCatching {
        val bills = billDao.getAllBillsOnce()
        val logs = auditDao.getAllLogsOnce()
        val reminders = reminderDao.getAllRemindersOnce()
        val expenses = expenseDao.getAllExpensesOnce()
        val expLogs = expenseAuditDao.getAllLogsOnce()
        val now = System.currentTimeMillis()
        val file = backupManager.createShareableFile(
            BillBackupPayload(
                exportedAtMillis = now,
                bills = bills,
                auditLogs = logs,
                reminders = reminders,
                expenses = expenses,
                expenseAuditLogs = expLogs
            )
        ).getOrThrow()
        prefs.setLastBackupMillis(now)
        file
    }

    suspend fun restoreFromUri(uri: Uri): Result<Int> = runCatching {
        val payload = backupManager.readFromUri(uri).getOrThrow()
        val distinctCustomers = mutableSetOf<String>()
        database.withTransaction {
            billDao.deleteAll()
            auditDao.deleteAll()
            reminderDao.deleteAll()
            expenseDao.deleteAll()
            expenseAuditDao.deleteAll()
            if (payload.bills.isNotEmpty()) {
                val sanitized = payload.bills.map {
                    val normId = BillConstants.normalizeCustomerId(it.customerId)
                    distinctCustomers.add(normId)
                    it.copy(
                        id = 0,
                        customerId = normId,
                        yearMonth = DateUtils.epochDayToYearMonth(it.collectionDateEpochDay),
                        year = DateUtils.epochDayToYear(it.collectionDateEpochDay)
                    )
                }
                billDao.insertAll(sanitized)
            }
            if (payload.auditLogs.isNotEmpty()) {
                auditDao.insertAll(payload.auditLogs.map { it.copy(id = 0) })
            }
            if (payload.expenses.isNotEmpty()) {
                expenseDao.insertAll(payload.expenses.map {
                    it.copy(
                        id = 0,
                        yearMonth = DateUtils.epochDayToYearMonth(it.expenseDateEpochDay),
                        year = DateUtils.epochDayToYear(it.expenseDateEpochDay)
                    )
                })
            }
            if (payload.expenseAuditLogs.isNotEmpty()) {
                expenseAuditDao.insertAll(payload.expenseAuditLogs.map { it.copy(id = 0) })
            }
        }
        ReminderScheduler.cancelAllReminders(context)
        distinctCustomers.forEach { cid -> refreshReminderForCustomer(cid) }

        prefs.setLastBackupMillis(System.currentTimeMillis())
        payload.bills.size + payload.expenses.size
    }
}
