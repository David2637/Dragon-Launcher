package com.dragon.launcher

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.SystemClock
import android.view.accessibility.AccessibilityEvent

/**
 * Fire TV launcher override.
 * Fire OS protects its stock Home package, so this service brings Dragon
 * Launcher to the foreground whenever the Amazon launcher window appears.
 * The user must explicitly enable this service in Accessibility settings.
 */
class HomeOverrideService : AccessibilityService() {
    private var lastLaunchAt = 0L

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val packageName = event.packageName?.toString() ?: return
        if (packageName != AMAZON_LAUNCHER && packageName != AMAZON_HOME_STARTER) return

        val now = SystemClock.elapsedRealtime()
        if (now - lastLaunchAt < LAUNCH_COOLDOWN_MS) return
        lastLaunchAt = now

        val intent = packageManager.getLaunchIntentForPackage(packageName = BuildConfig.APPLICATION_ID)
            ?: Intent(this, MainActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        startActivity(intent)
    }

    override fun onInterrupt() = Unit

    companion object {
        private const val AMAZON_LAUNCHER = "com.amazon.tv.launcher"
        private const val AMAZON_HOME_STARTER = "com.amazon.firehomestarter"
        private const val LAUNCH_COOLDOWN_MS = 1500L
    }
}
