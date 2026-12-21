package com.example.data

import android.net.Uri
import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import java.io.File

class BillRepository(
    private val database: BillDatabase,
    val prefs: BillPreferences,
    val backupManager: BackupManager
) {
    private val billDao = database.billDao()
    private val auditDao = database.auditLogDao()

    val allBillsFlow: Flow<List<BillRecordEntity>> = billDao.observeAllBills()
    val allAuditLogsFlow: Flow<List<AuditLogEntity>> = auditDao.observeAllLogs()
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
        amountMinor: Long,
        collectionDateEpochDay: Long,
        isDuplicate: Boolean
    ): Result<Long> = runCatching {
        val normalizedId = BillConstants.normalizeCustomerId(rawCustomerId)
        require(normalizedId.length > BillConstants.CUSTOMER_ID_PREFIX.length) { "Customer ID is required." }
        require(customerName.isNotBlank()) { "Customer name is required." }
        require(address.isNotBlank()) { "Address is required." }
        require(amountMinor > 0L) { "Amount must be greater than zero." }
        val ym = DateUtils.epochDayToYearMonth(collectionDateEpochDay)
        val yr = DateUtils.epochDayToYear(collectionDateEpochDay)
        billDao.insertBill(
            BillRecordEntity(
                customerId = normalizedId,
                customerName = customerName.trim(),
                address = address.trim(),
                amountMinor = amountMinor,
                collectionDateEpochDay = collectionDateEpochDay,
                yearMonth = ym,
                year = yr,
                createdAtMillis = System.currentTimeMillis(),
                isDuplicate = isDuplicate
            )
        )
    }

    suspend fun updateBillWithAudit(
        existing: BillRecordEntity,
        rawCustomerId: String,
        customerName: String,
        address: String,
        amountMinor: Long,
        collectionDateEpochDay: Long
    ): Result<Unit> = runCatching {
        val normalizedId = BillConstants.normalizeCustomerId(rawCustomerId)
        require(normalizedId.length > BillConstants.CUSTOMER_ID_PREFIX.length) { "Customer ID is required." }
        require(customerName.isNotBlank()) { "Customer name is required." }
        require(address.isNotBlank()) { "Address is required." }
        require(amountMinor > 0L) { "Amount must be greater than zero." }
        val ym = DateUtils.epochDayToYearMonth(collectionDateEpochDay)
        val yr = DateUtils.epochDayToYear(collectionDateEpochDay)

        database.withTransaction {
            billDao.updateBill(
                existing.copy(
                    customerId = normalizedId,
                    customerName = customerName.trim(),
                    address = address.trim(),
                    amountMinor = amountMinor,
                    collectionDateEpochDay = collectionDateEpochDay,
                    yearMonth = ym,
                    year = yr
                )
            )
            auditDao.insertLog(
                AuditLogEntity(
                    billRecordId = existing.id,
                    actionType = "EDIT",
                    oldCustomerId = existing.customerId,
                    oldCustomerName = existing.customerName,
                    oldAddress = existing.address,
                    oldAmountMinor = existing.amountMinor,
                    oldDateEpochDay = existing.collectionDateEpochDay,
                    newCustomerId = normalizedId,
                    newCustomerName = customerName.trim(),
                    newAddress = address.trim(),
                    newAmountMinor = amountMinor,
                    newDateEpochDay = collectionDateEpochDay,
                    changedAtMillis = System.currentTimeMillis()
                )
            )
        }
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
                    oldAmountMinor = bill.amountMinor,
                    oldDateEpochDay = bill.collectionDateEpochDay,
                    changedAtMillis = System.currentTimeMillis()
                )
            )
            billDao.deleteBill(bill)
        }
    }

    suspend fun setHandoverStatus(billId: Long, handedOver: Boolean): Result<Unit> = runCatching {
        billDao.updateHandoverStatus(
            id = billId,
            handedOver = handedOver,
            timestamp = if (handedOver) System.currentTimeMillis() else 0L
        )
    }

    suspend fun exportBackupToUri(uri: Uri): Result<Int> = runCatching {
        val bills = billDao.getAllBillsOnce()
        val logs = auditDao.getAllLogsOnce()
        val now = System.currentTimeMillis()
        backupManager.writeToUri(uri, BillBackupPayload(exportedAtMillis = now, bills = bills, auditLogs = logs)).getOrThrow()
        prefs.setLastBackupMillis(now)
        bills.size
    }

    suspend fun createShareableBackup(): Result<File> = runCatching {
        val bills = billDao.getAllBillsOnce()
        val logs = auditDao.getAllLogsOnce()
        val now = System.currentTimeMillis()
        val file = backupManager.createShareableFile(
            BillBackupPayload(exportedAtMillis = now, bills = bills, auditLogs = logs)
        ).getOrThrow()
        prefs.setLastBackupMillis(now)
        file
    }

    suspend fun restoreFromUri(uri: Uri): Result<Int> = runCatching {
        val payload = backupManager.readFromUri(uri).getOrThrow()
        database.withTransaction {
            billDao.deleteAll()
            auditDao.deleteAll()
            if (payload.bills.isNotEmpty()) {
                val sanitized = payload.bills.map {
                    it.copy(
                        id = 0,
                        customerId = BillConstants.normalizeCustomerId(it.customerId),
                        yearMonth = DateUtils.epochDayToYearMonth(it.collectionDateEpochDay),
                        year = DateUtils.epochDayToYear(it.collectionDateEpochDay)
                    )
                }
                billDao.insertAll(sanitized)
            }
            if (payload.auditLogs.isNotEmpty()) {
                auditDao.insertAll(payload.auditLogs.map { it.copy(id = 0) })
            }
        }
        prefs.setLastBackupMillis(System.currentTimeMillis())
        payload.bills.size
    }
}
