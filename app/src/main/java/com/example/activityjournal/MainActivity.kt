package com.example.activityjournal

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var webView: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ReminderReceiver.createChannel(this)
        initializeReminderDefaults()
        webView = WebView(this)
        webView.settings.javaScriptEnabled = true
        webView.settings.domStorageEnabled = true
        webView.settings.allowFileAccess = true
        webView.webViewClient = WebViewClient()
        webView.webChromeClient = WebChromeClient()
        webView.addJavascriptInterface(ReminderBridge(), "AndroidBridge")
        setContentView(webView)
        webView.loadUrl("file:///android_asset/index.html")
        askNotificationPermissionIfNeeded()
    }

    private fun initializeReminderDefaults() {
        val prefs = getSharedPreferences("reminder", MODE_PRIVATE)
        if (!prefs.getBoolean("initialized", false)) {
            prefs.edit()
                .putBoolean("initialized", true)
                .putBoolean("enabled", true)
                .putInt("hour", 21)
                .putInt("minute", 0)
                .apply()
        }
        if (prefs.getBoolean("enabled", false)) {
            ReminderScheduler.schedule(this, prefs.getInt("hour", 21), prefs.getInt("minute", 0))
        }
        val pending = prefs.getInt("pending_count", -1)
        if (pending >= 0) {
            ReminderReceiver.updateStatusNotification(this, pending)
            ReminderReceiver.updateProgressNotification(this)
        }
    }

    override fun onResume() {
        super.onResume()
        if (::webView.isInitialized) {
            val prefs = getSharedPreferences("reminder", MODE_PRIVATE)
            val pending = prefs.getInt("pending_count", -1)
            if (pending >= 0) {
            ReminderReceiver.updateStatusNotification(this, pending)
            ReminderReceiver.updateProgressNotification(this)
        }
            webView.evaluateJavascript("if(window.refreshReminderStatus)window.refreshReminderStatus();", null)
        }
    }

    private fun askNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 200)
        }
    }

    inner class ReminderBridge {
        @JavascriptInterface
        fun openReminderSettings() {
            runOnUiThread { showReminderOptions() }
        }

        @JavascriptInterface
        fun getReminderStatus(): String {
            val prefs = getSharedPreferences("reminder", MODE_PRIVATE)
            if (!prefs.getBoolean("enabled", false)) return "خاموش"
            val hour = prefs.getInt("hour", 21)
            val minute = prefs.getInt("minute", 0)
            return "فعال · هر روز ساعت %02d:%02d".format(hour, minute)
        }

        @JavascriptInterface
        fun updateDailyProgress(percent: Int, done: Int, total: Int, pendingNames: String) {
            val prefs = getSharedPreferences("reminder", MODE_PRIVATE)
            prefs.edit().putInt("progress_percent", percent.coerceIn(0, 100))
                .putInt("progress_done", done.coerceAtLeast(0))
                .putInt("progress_total", total.coerceAtLeast(0))
                .putString("pending_names", pendingNames.take(500)).apply()
            runOnUiThread { ReminderReceiver.updateProgressNotification(this@MainActivity) }
        }

        @JavascriptInterface
        fun updatePendingCount(count: Int) {
            val safeCount = count.coerceAtLeast(0)
            getSharedPreferences("reminder", MODE_PRIVATE).edit()
                .putInt("pending_count", safeCount).apply()
            runOnUiThread { ReminderReceiver.updateStatusNotification(this@MainActivity, safeCount) }
        }
    }

    private fun showReminderOptions() {
        val prefs = getSharedPreferences("reminder", MODE_PRIVATE)
        val enabled = prefs.getBoolean("enabled", false)
        val hour = prefs.getInt("hour", 21)
        val minute = prefs.getInt("minute", 0)
        val options = if (enabled) arrayOf("تغییر ساعت یادآوری", "خاموش کردن یادآوری")
                      else arrayOf("فعال کردن یادآوری")
        AlertDialog.Builder(this)
            .setTitle("یادآوری روزانه")
            .setItems(options) { _, which ->
                if (enabled && which == 1) {
                    ReminderScheduler.cancel(this)
                    prefs.edit().putBoolean("enabled", false).apply()
                    Toast.makeText(this, "یادآوری خاموش شد", Toast.LENGTH_SHORT).show()
                } else {
                    TimePickerDialog(this, { _, h, m ->
                        prefs.edit().putBoolean("enabled", true).putInt("hour", h).putInt("minute", m).apply()
                        ReminderScheduler.schedule(this, h, m)
                        Toast.makeText(this, "یادآوری روزانه تنظیم شد", Toast.LENGTH_SHORT).show()
                        askNotificationPermissionIfNeeded()
                    }, hour, minute, true).show()
                }
                webView.evaluateJavascript("if(window.refreshReminderStatus)window.refreshReminderStatus();", null)
            }
            .setNegativeButton("بستن", null)
            .show()
    }

    @Deprecated("Deprecated in Android API; retained for backward compatibility")
    override fun onBackPressed() {
        if (webView.canGoBack()) webView.goBack() else super.onBackPressed()
    }
}