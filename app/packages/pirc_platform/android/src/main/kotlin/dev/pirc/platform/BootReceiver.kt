package dev.pirc.platform

import dev.pirc.app.BuildConfig

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

// Starts the push service again after a reboot, once the app has a topic.
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val prefs = context.getSharedPreferences("dev.pirc.push", Context.MODE_PRIVATE)
        if (BuildConfig.PIRC_NTFY_BASE_URL.isBlank() || prefs.getString("topic", null) == null) return
        try {
            ContextCompat.startForegroundService(context, Intent(context, PircPushService::class.java))
        } catch (_: Exception) {
            // Background start refused; the app starts it when opened.
        }
    }
}
