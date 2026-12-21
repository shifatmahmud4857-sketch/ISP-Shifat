package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface BillDao {
    @Query("SELECT * FROM bill_records ORDER BY collectionDateEpochDay DESC, createdAtMillis DESC, id DESC")
    fun observeAllBills(): Flow<List<BillRecordEntity>>

    @Query("SELECT * FROM bill_records ORDER BY collectionDateEpochDay ASC, id ASC")
    suspend fun getAllBillsOnce(): List<BillRecordEntity>

    @Query("SELECT * FROM bill_records WHERE customerId = :customerId ORDER BY collectionDateEpochDay DESC, createdAtMillis DESC LIMIT 1")
    suspend fun findLatestByCustomerId(customerId: String): BillRecordEntity?

    @Query("SELECT COUNT(*) FROM bill_records WHERE customerId = :customerId AND yearMonth = :yearMonth")
    suspend fun countBillsForCustomerInMonth(customerId: String, yearMonth: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBill(bill: BillRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(bills: List<BillRecordEntity>)

    @Update
    suspend fun updateBill(bill: BillRecordEntity)

    @Delete
    suspend fun deleteBill(bill: BillRecordEntity)

    @Query("UPDATE bill_records SET isHandedOver = :handedOver, handedOverAtMillis = :timestamp WHERE id = :id")
    suspend fun updateHandoverStatus(id: Long, handedOver: Boolean, timestamp: Long)

    @Query("DELETE FROM bill_records")
    suspend fun deleteAll()
}

@Dao
interface AuditLogDao {
    @Query("SELECT * FROM audit_logs ORDER BY changedAtMillis DESC, id DESC")
    fun observeAllLogs(): Flow<List<AuditLogEntity>>

    @Query("SELECT * FROM audit_logs ORDER BY changedAtMillis ASC, id ASC")
    suspend fun getAllLogsOnce(): List<AuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: AuditLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<AuditLogEntity>)

    @Query("DELETE FROM audit_logs")
    suspend fun deleteAll()
}

@Dao
interface BillReminderDao {
    @Query("SELECT * FROM bill_reminders WHERE isActive = 1 ORDER BY reminderEpochDay ASC, customerId ASC")
    fun observeActiveReminders(): Flow<List<BillReminderEntity>>

    @Query("SELECT * FROM bill_reminders ORDER BY reminderEpochDay ASC, customerId ASC")
    suspend fun getAllRemindersOnce(): List<BillReminderEntity>

    @Query("SELECT * FROM bill_reminders WHERE customerId = :customerId LIMIT 1")
    suspend fun getByCustomerId(customerId: String): BillReminderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReminder(reminder: BillReminderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(reminders: List<BillReminderEntity>)

    @Query("DELETE FROM bill_reminders WHERE customerId = :customerId")
    suspend fun deleteByCustomerId(customerId: String)

    @Query("DELETE FROM bill_reminders")
    suspend fun deleteAll()
}

@Dao
interface ExpenseDao {
    @Query("SELECT * FROM expenses ORDER BY expenseDateEpochDay DESC, createdAtMillis DESC, id DESC")
    fun observeAllExpenses(): Flow<List<ExpenseEntity>>

    @Query("SELECT * FROM expenses ORDER BY expenseDateEpochDay ASC, id ASC")
    suspend fun getAllExpensesOnce(): List<ExpenseEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: ExpenseEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(expenses: List<ExpenseEntity>)

    @Update
    suspend fun updateExpense(expense: ExpenseEntity)

    @Delete
    suspend fun deleteExpense(expense: ExpenseEntity)

    @Query("DELETE FROM expenses")
    suspend fun deleteAll()
}

@Dao
interface ExpenseAuditLogDao {
    @Query("SELECT * FROM expense_audit_logs ORDER BY changedAtMillis DESC, id DESC")
    fun observeAllLogs(): Flow<List<ExpenseAuditLogEntity>>

    @Query("SELECT * FROM expense_audit_logs ORDER BY changedAtMillis ASC, id ASC")
    suspend fun getAllLogsOnce(): List<ExpenseAuditLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: ExpenseAuditLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(logs: List<ExpenseAuditLogEntity>)

    @Query("DELETE FROM expense_audit_logs")
    suspend fun deleteAll()
}
