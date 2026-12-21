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

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBill(bill: BillRecordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(bills: List<BillRecordEntity>)

    @Update
    suspend fun updateBill(bill: BillRecordEntity)

    @Delete
    suspend fun deleteBill(bill: BillRecordEntity)

    @Query("DELETE FROM bill_records")
    suspend fun deleteAll()
}
