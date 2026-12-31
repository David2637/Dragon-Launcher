package com.dragon.launcher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Requests Dragon Launcher to open after Fire TV finishes booting.
 * Fire OS may restrict background activity launches; HomeOverrideService
 * provides the accessibility-based fallback when Amazon Home appears.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED &&
            intent?.action != Intent.ACTION_LOCKED_BOOT_COMPLETED) return

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }

        try {
            context.startActivity(launchIntent)
        } catch (_: Exception) {
            // Fire OS may block this background launch. The accessibility
            // Home override can open Dragon when the Amazon launcher appears.
        }
    }
}
