package com.example.data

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
import com.example.MainActivity
import com.example.R

object NotificationHelper {
    private const val CHANNEL_ID = "billing_reminders"
    private const val SUMMARY_NOTIFICATION_ID = 1001

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notif_channel_billing),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = context.getString(R.string.notif_channel_billing_desc)
            }
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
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

    fun postBillingReminders(
        context: Context,
        alerts: List<CustomerBillingSummary>,
        language: AppLanguage
    ) {
        if (alerts.isEmpty() || !hasNotificationPermission(context)) return
        ensureChannel(context)

        val due3 = alerts.count { it.daysUntilClose == 3L || it.daysUntilDue == 3L }
        val due1 = alerts.count { it.daysUntilClose == 1L || it.daysUntilDue == 1L }
        val due0 = alerts.count { it.daysUntilClose == 0L || it.daysUntilDue == 0L }
        val overdue = alerts.count { it.status == BillStatus.OVERDUE }

        val title = if (language == AppLanguage.BN) {
            "বিল ও লাইন বন্ধের রিমাইন্ডার (${alerts.size} জন)"
        } else {
            "Billing & Closing Alerts (${alerts.size} customers)"
        }

        val detailParts = mutableListOf<String>()
        if (language == AppLanguage.BN) {
            if (overdue > 0) detailParts.add("বকেয়া/ওভারডিউ: $overdue")
            if (due0 > 0) detailParts.add("আজ শেষ দিন: $due0")
            if (due1 > 0) detailParts.add("১ দিন বাকি: $due1")
            if (due3 > 0) detailParts.add("৩ দিন বাকি: $due3")
        } else {
            if (overdue > 0) detailParts.add("Overdue: $overdue")
            if (due0 > 0) detailParts.add("Due today: $due0")
            if (due1 > 0) detailParts.add("1 day left: $due1")
            if (due3 > 0) detailParts.add("3 days left: $due3")
        }

        val body = if (detailParts.isNotEmpty()) {
            detailParts.joinToString(" • ")
        } else {
            alerts.take(3).joinToString(", ") { it.customer.name }
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pi = PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pi)
            .setAutoCancel(true)
            .build()

        runCatching {
            NotificationManagerCompat.from(context).notify(SUMMARY_NOTIFICATION_ID, notification)
        }
    }
}
