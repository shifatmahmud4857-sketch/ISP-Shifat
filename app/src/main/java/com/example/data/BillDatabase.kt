package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [BillRecordEntity::class, AuditLogEntity::class, BillReminderEntity::class],
    version = 3,
    exportSchema = false
)
abstract class BillDatabase : RoomDatabase() {
    abstract fun billDao(): BillDao
    abstract fun auditLogDao(): AuditLogDao
    abstract fun billReminderDao(): BillReminderDao

    companion object {
        @Volatile
        private var INSTANCE: BillDatabase? = null

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Preserve all existing bill_records rows non-destructively
                db.execSQL("ALTER TABLE bill_records ADD COLUMN previousAmountMinor INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE bill_records ADD COLUMN previousPaymentPaid INTEGER NOT NULL DEFAULT 1")

                // Extend audit_logs with previous amount/status/handover snapshots
                db.execSQL("ALTER TABLE audit_logs ADD COLUMN oldPreviousAmountMinor INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE audit_logs ADD COLUMN oldPreviousPaymentPaid INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE audit_logs ADD COLUMN oldHandedOver INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE audit_logs ADD COLUMN newPreviousAmountMinor INTEGER")
                db.execSQL("ALTER TABLE audit_logs ADD COLUMN newPreviousPaymentPaid INTEGER")
                db.execSQL("ALTER TABLE audit_logs ADD COLUMN newHandedOver INTEGER")

                // Create bill_reminders table (unique per customerId)
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS bill_reminders (
                        customerId TEXT NOT NULL PRIMARY KEY,
                        customerName TEXT NOT NULL,
                        address TEXT NOT NULL,
                        previousAmountMinor INTEGER NOT NULL,
                        lastCollectionEpochDay INTEGER NOT NULL,
                        nextCollectionEpochDay INTEGER NOT NULL,
                        reminderEpochDay INTEGER NOT NULL,
                        scheduledTriggerMillis INTEGER NOT NULL,
                        isActive INTEGER NOT NULL,
                        updatedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_bill_reminders_reminderEpochDay ON bill_reminders(reminderEpochDay)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_bill_reminders_nextCollectionEpochDay ON bill_reminders(nextCollectionEpochDay)")
            }
        }

        fun getInstance(context: Context): BillDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BillDatabase::class.java,
                    "bill_collect_v2.db"
                )
                    .addMigrations(MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
