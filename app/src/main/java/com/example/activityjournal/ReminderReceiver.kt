package com.example.activityjournal

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.app.PendingIntent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        createChannel(context)
        val prefs = context.getSharedPreferences("reminder", Context.MODE_PRIVATE)
        if (!prefs.getBoolean("enabled", false)) return

        val openAppIntent = Intent(context, MainActivity::class.java)
        val contentIntent = PendingIntent.getActivity(
            context, 4103, openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentIntent(contentIntent)
            .setContentTitle("ژورنال فعالیت‌ها")
            .setContentText("اگر فرصتی داشتی، فعالیت‌های امروزت رو ثبت کن.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(4102, notification)
        } catch (_: SecurityException) { }

        ReminderScheduler.schedule(
            context,
            prefs.getInt("hour", 21),
            prefs.getInt("minute", 0)
        )
    }

    companion object {
        const val CHANNEL_ID = "daily_activity_reminder"
        fun createChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                manager.createNotificationChannel(
                    NotificationChannel(CHANNEL_ID, "یادآوری فعالیت‌ها", NotificationManager.IMPORTANCE_DEFAULT)
                )
            }
        }
    }
}
