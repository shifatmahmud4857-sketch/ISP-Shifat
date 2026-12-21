package com.example.notifications

import android.content.Context
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.data.BillDatabase
import com.example.data.BillPreferences
import com.example.data.BillReminderEntity
import com.example.data.DateUtils
import java.util.concurrent.TimeUnit

object ReminderScheduler {
    private const val TAG_REMINDER = "bill_collect_reminder"

    private fun uniqueWorkName(customerId: String): String =
        "bill_reminder_${customerId.trim().uppercase()}"

    fun scheduleReminder(context: Context, reminder: BillReminderEntity) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        val name = uniqueWorkName(reminder.customerId)
        if (!reminder.isActive) {
            workManager.cancelUniqueWork(name)
            return
        }

        val now = System.currentTimeMillis()
        val delayMillis = reminder.scheduledTriggerMillis - now
        // Skip scheduling if trigger time already passed by more than 24h
        if (delayMillis < -86_400_000L) {
            workManager.cancelUniqueWork(name)
            return
        }

        val safeDelay = delayMillis.coerceAtLeast(15_000L)
        val data = Data.Builder()
            .putString(ReminderWorker.KEY_CUSTOMER_ID, reminder.customerId)
            .putLong(ReminderWorker.KEY_TRIGGER_MILLIS, reminder.scheduledTriggerMillis)
            .build()

        val request = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(safeDelay, TimeUnit.MILLISECONDS)
            .setInputData(data)
            .addTag(TAG_REMINDER)
            .build()

        // ExistingWorkPolicy.REPLACE strictly prevents duplicate reminders for the same customer
        workManager.enqueueUniqueWork(name, ExistingWorkPolicy.REPLACE, request)
    }

    fun cancelReminder(context: Context, customerId: String) {
        WorkManager.getInstance(context.applicationContext)
            .cancelUniqueWork(uniqueWorkName(customerId))
    }

    fun cancelAllReminders(context: Context) {
        WorkManager.getInstance(context.applicationContext)
            .cancelAllWorkByTag(TAG_REMINDER)
    }

    suspend fun rescheduleAllActiveReminders(context: Context) {
        val appContext = context.applicationContext
        val prefs = BillPreferences(appContext).getOnce()
        val reminderDao = BillDatabase.getInstance(appContext).billReminderDao()

        if (!prefs.remindersEnabled) {
            cancelAllReminders(appContext)
            return
        }

        val allReminders = reminderDao.getAllRemindersOnce()
        allReminders.forEach { r ->
            val updatedTrigger = DateUtils.triggerMillisForDayAndTime(
                r.reminderEpochDay,
                prefs.reminderHour,
                prefs.reminderMinute
            )
            val refreshed = r.copy(
                scheduledTriggerMillis = updatedTrigger,
                updatedAtMillis = System.currentTimeMillis()
            )
            reminderDao.upsertReminder(refreshed)
            scheduleReminder(appContext, refreshed)
        }
    }
}
