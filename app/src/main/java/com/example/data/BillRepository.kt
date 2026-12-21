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

    val allBillsFlow: Flow<List<BillRecordEntity>> = billDao.observeAllBills()
    val prefsFlow: Flow<BillPrefs> = prefs.prefsFlow

    suspend fun addBill(
        customerId: String,
        customerName: String,
        amountMinor: Long,
        collectionDateEpochDay: Long
    ): Result<Long> = runCatching {
        require(customerId.isNotBlank()) { "Customer ID is required." }
        require(customerName.isNotBlank()) { "Customer name is required." }
        require(amountMinor > 0L) { "Amount must be greater than zero." }
        val ym = DateUtils.epochDayToYearMonth(collectionDateEpochDay)
        billDao.insertBill(
            BillRecordEntity(
                customerId = customerId.trim(),
                customerName = customerName.trim(),
                amountMinor = amountMinor,
                collectionDateEpochDay = collectionDateEpochDay,
                yearMonth = ym
            )
        )
    }

    suspend fun updateBill(
        existing: BillRecordEntity,
        customerId: String,
        customerName: String,
        amountMinor: Long,
        collectionDateEpochDay: Long
    ): Result<Unit> = runCatching {
        require(customerId.isNotBlank()) { "Customer ID is required." }
        require(customerName.isNotBlank()) { "Customer name is required." }
        require(amountMinor > 0L) { "Amount must be greater than zero." }
        val ym = DateUtils.epochDayToYearMonth(collectionDateEpochDay)
        billDao.updateBill(
            existing.copy(
                customerId = customerId.trim(),
                customerName = customerName.trim(),
                amountMinor = amountMinor,
                collectionDateEpochDay = collectionDateEpochDay,
                yearMonth = ym
            )
        )
    }

    suspend fun deleteBill(bill: BillRecordEntity): Result<Unit> = runCatching {
        billDao.deleteBill(bill)
    }

    suspend fun exportBackupToUri(uri: Uri): Result<Int> = runCatching {
        val bills = billDao.getAllBillsOnce()
        val now = System.currentTimeMillis()
        backupManager.writeToUri(uri, BillBackupPayload(exportedAtMillis = now, bills = bills)).getOrThrow()
        prefs.setLastBackupMillis(now)
        bills.size
    }

    suspend fun createShareableBackup(): Result<File> = runCatching {
        val bills = billDao.getAllBillsOnce()
        val now = System.currentTimeMillis()
        val file = backupManager.createShareableFile(BillBackupPayload(exportedAtMillis = now, bills = bills)).getOrThrow()
        prefs.setLastBackupMillis(now)
        file
    }

    suspend fun restoreFromUri(uri: Uri): Result<Int> = runCatching {
        val payload = backupManager.readFromUri(uri).getOrThrow()
        database.withTransaction {
            billDao.deleteAll()
            if (payload.bills.isNotEmpty()) {
                val sanitized = payload.bills.map {
                    it.copy(
                        id = 0,
                        yearMonth = DateUtils.epochDayToYearMonth(it.collectionDateEpochDay)
                    )
                }
                billDao.insertAll(sanitized)
            }
        }
        prefs.setLastBackupMillis(System.currentTimeMillis())
        payload.bills.size
    }
}
