package com.example.activityjournal

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val prefs = context.getSharedPreferences("reminder", Context.MODE_PRIVATE)
        if (prefs.getBoolean("enabled", false)) {
            ReminderScheduler.schedule(
                context,
                prefs.getInt("hour", 21),
                prefs.getInt("minute", 0)
            )
        }
    }
}
