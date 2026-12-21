package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        BillRecordEntity::class,
        AuditLogEntity::class,
        BillReminderEntity::class,
        ExpenseEntity::class,
        ExpenseAuditLogEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class BillDatabase : RoomDatabase() {
    abstract fun billDao(): BillDao
    abstract fun auditLogDao(): AuditLogDao
    abstract fun billReminderDao(): BillReminderDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun expenseAuditLogDao(): ExpenseAuditLogDao

    companion object {
        @Volatile
        private var INSTANCE: BillDatabase? = null

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE bill_records ADD COLUMN previousAmountMinor INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE bill_records ADD COLUMN previousPaymentPaid INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE audit_logs ADD COLUMN oldPreviousAmountMinor INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE audit_logs ADD COLUMN oldPreviousPaymentPaid INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE audit_logs ADD COLUMN oldHandedOver INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE audit_logs ADD COLUMN newPreviousAmountMinor INTEGER")
                db.execSQL("ALTER TABLE audit_logs ADD COLUMN newPreviousPaymentPaid INTEGER")
                db.execSQL("ALTER TABLE audit_logs ADD COLUMN newHandedOver INTEGER")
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

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS expenses (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        category TEXT NOT NULL,
                        description TEXT NOT NULL,
                        amountMinor INTEGER NOT NULL,
                        expenseDateEpochDay INTEGER NOT NULL,
                        yearMonth TEXT NOT NULL,
                        year INTEGER NOT NULL,
                        createdAtMillis INTEGER NOT NULL,
                        note TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_expenses_expenseDateEpochDay ON expenses(expenseDateEpochDay)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_expenses_yearMonth ON expenses(yearMonth)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_expenses_year ON expenses(year)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_expenses_category ON expenses(category)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS expense_audit_logs (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        expenseId INTEGER NOT NULL,
                        actionType TEXT NOT NULL,
                        oldCategory TEXT NOT NULL,
                        oldDescription TEXT NOT NULL,
                        oldAmountMinor INTEGER NOT NULL,
                        oldDateEpochDay INTEGER NOT NULL,
                        oldNote TEXT NOT NULL,
                        newCategory TEXT,
                        newDescription TEXT,
                        newAmountMinor INTEGER,
                        newDateEpochDay INTEGER,
                        newNote TEXT,
                        changedAtMillis INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_expense_audit_logs_expenseId ON expense_audit_logs(expenseId)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_expense_audit_logs_changedAtMillis ON expense_audit_logs(changedAtMillis)")
            }
        }

        fun getInstance(context: Context): BillDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BillDatabase::class.java,
                    "bill_collect_v2.db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
