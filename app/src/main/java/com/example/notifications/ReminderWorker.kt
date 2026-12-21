package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.MainActivity
import com.example.R
import com.example.data.AppLanguage
import com.example.data.BillDatabase
import com.example.data.BillPreferences
import com.example.data.DateUtils
import com.example.data.BillReminderEntity

class ReminderWorker(
    private val appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val customerId = inputData.getString(KEY_CUSTOMER_ID) ?: return Result.success()
        val expectedTriggerMillis = inputData.getLong(KEY_TRIGGER_MILLIS, 0L)

        val prefs = BillPreferences(appContext).getOnce()
        if (!prefs.remindersEnabled) {
            return Result.success()
        }

        val reminder = BillDatabase.getInstance(appContext).billReminderDao().getByCustomerId(customerId)
            ?: return Result.success()

        // Guard against stale or replaced jobs so duplicate notifications never fire
        if (!reminder.isActive) return Result.success()
        if (expectedTriggerMillis > 0L && kotlin.math.abs(reminder.scheduledTriggerMillis - expectedTriggerMillis) > 60_000L) {
            return Result.success()
        }

        showReminderNotification(appContext, reminder)
        return Result.success()
    }

    companion object {
        const val CHANNEL_ID = "bill_collect_reminders"
        const val KEY_CUSTOMER_ID = "customer_id"
        const val KEY_TRIGGER_MILLIS = "trigger_millis"

        fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "Bill Collect Reminders",
                    NotificationManager.IMPORTANCE_HIGH
                ).apply {
                    description = "Next-month bill collection reminders (1 day before due date)"
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }

        fun hasNotificationPermission(context: Context): Boolean {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        }

        fun showReminderNotification(context: Context, reminder: BillReminderEntity) {
            if (!hasNotificationPermission(context)) return
            ensureChannel(context)

            val amountWhole = DateUtils.formatMinorPlain(reminder.previousAmountMinor)
            val nextDateStr = DateUtils.formatDate(reminder.nextCollectionEpochDay, AppLanguage.EN)
            val bodyText = buildString {
                append("Customer: ${reminder.customerName}\n")
                append("Customer ID: ${reminder.customerId}\n")
                append("Address: ${reminder.address}\n")
                append("Amount: $amountWhole Tk\n")
                append("Next Collection Date: $nextDateStr\n")
                append("আগামীকাল এই গ্রাহকের বিল আদায়ের নির্ধারিত তারিখ।")
            }

            val tapIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                reminder.customerId.hashCode(),
                tapIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("Bill Collect Reminder")
                .setContentText("Customer: ${reminder.customerName} (${reminder.customerId}) • $amountWhole Tk")
                .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .build()

            try {
                NotificationManagerCompat.from(context).notify(
                    reminder.customerId.uppercase().hashCode(),
                    notification
                )
            } catch (_: SecurityException) {
                // Permission revoked between check and notify
            }
        }
    }
}
