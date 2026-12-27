package com.example.activityjournal

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action
        if (action != Intent.ACTION_BOOT_COMPLETED &&
            action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        val prefs = context.getSharedPreferences("reminder", Context.MODE_PRIVATE)
        if (prefs.getBoolean("enabled", false)) {
            ReminderScheduler.schedule(
                context,
                prefs.getInt("hour", 21),
                prefs.getInt("minute", 0)
            )
        }
        val pending = prefs.getInt("pending_count", -1)
        if (pending >= 0) {
            ReminderReceiver.updateStatusNotification(context, pending)
            ReminderReceiver.updateProgressNotification(context)
        }
    }
}