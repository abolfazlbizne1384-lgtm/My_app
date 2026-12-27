package com.example.activityjournal

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        createChannel(context)
        val prefs = context.getSharedPreferences("reminder", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("enabled", false)) return
        val pending = prefs.getInt("pending_count", -1)
        val body = when {
            pending == 0 -> "آفرین؛ همه فعالیت‌های امروز ثبت شده‌اند."
            pending > 0 -> "$pending فعالیت هنوز برای امروز ثبت نشده."
            else -> "اگر فرصتی داشتی، فعالیت‌های امروزت رو ثبت کن."
        }
        val openAppIntent = Intent(context, MainActivity::class.java)
        val contentIntent = PendingIntent.getActivity(
            context, 4103, openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, REMINDER_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(contentIntent)
            .setContentTitle("ژورنال فعالیت‌ها")
            .setContentText(body)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setOngoing(true)
            .setAutoCancel(false)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(4102, notification)
        } catch (_: SecurityException) { }
        ReminderScheduler.schedule(context, prefs.getInt("hour", 21), prefs.getInt("minute", 0))
    }

    companion object {
        const val REMINDER_CHANNEL_ID = "daily_activity_reminder"
        const val STATUS_CHANNEL_ID = "activity_journal_progress_v2"

        fun createChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.createNotificationChannel(
                    NotificationChannel(REMINDER_CHANNEL_ID, "یادآوری فعالیت‌ها", NotificationManager.IMPORTANCE_DEFAULT)
                )
                manager.createNotificationChannel(
                    NotificationChannel(STATUS_CHANNEL_ID, "وضعیت ژورنال", NotificationManager.IMPORTANCE_LOW)
                )
            }
        }

        fun updateProgressNotification(context: Context) {
            createChannel(context)
            val prefs = context.getSharedPreferences("reminder", Context.MODE_PRIVATE)
            val done = prefs.getInt("progress_done", 0)
            val total = prefs.getInt("progress_total", 0)
            val percent = prefs.getInt("progress_percent", 0)
            val pendingNames = prefs.getString("pending_names", "").orEmpty()
            val openIntent = Intent(context, MainActivity::class.java)
            val contentIntent = PendingIntent.getActivity(context, 4105, openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
            val detail = if (pendingNames.isBlank()) "همه فعالیت‌های امروز انجام شده‌اند" else "باقی‌مانده: $pendingNames"
            val notification = NotificationCompat.Builder(context, STATUS_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_progress)
                .setContentTitle("پیشرفت امروز · $percent٪")
                .setContentText("$done از $total فعالیت انجام شده")
                .setStyle(NotificationCompat.InboxStyle().setBigContentTitle("پیشرفت امروز · $percent٪").setSummaryText("$done از $total فعالیت انجام شده").also { style ->
                    if (pendingNames.isNotBlank()) pendingNames.split("،").take(6).forEach { style.addLine("باقی‌مانده: ${it.trim()}") }
                    else style.addLine("همه فعالیت‌های امروز انجام شده‌اند")
                })
                .setProgress(100, percent, false)
                .setContentIntent(contentIntent)
                .setCategory(NotificationCompat.CATEGORY_PROGRESS)
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setOngoing(true)
                .setAutoCancel(false)
                .setOnlyAlertOnce(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build()
            try { NotificationManagerCompat.from(context).notify(4101, notification) }
            catch (_: SecurityException) { }
        }

        fun updateStatusNotification(context: Context, pending: Int) {
            createChannel(context)
            val openAppIntent = Intent(context, MainActivity::class.java)
            val contentIntent = PendingIntent.getActivity(
                context, 4104, openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val text = if (pending == 0) "همه فعالیت‌های امروز ثبت شده‌اند"
                       else "$pending فعالیت برای امروز باقی مانده"
            val notification = NotificationCompat.Builder(context, STATUS_CHANNEL_ID)
                .setSmallIcon(android.R.drawable.ic_menu_today)
                .setContentTitle("ژورنال فعالیت‌ها")
                .setContentText(text)
                .setContentIntent(contentIntent)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build()
            try {
                NotificationManagerCompat.from(context).notify(4101, notification)
            } catch (_: SecurityException) { }
        }
    }
}