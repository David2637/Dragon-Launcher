package com.dragon.launcher

import android.app.Activity
import android.app.AppOpsManager
import android.app.AlertDialog
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object DragonKidsTimeLimits {
    private const val PREFS = "dragon_kids_time"
    private const val DAILY_MINUTES = "daily_minutes"
    private const val BEDTIME_START = "bedtime_start"
    private const val BEDTIME_END = "bedtime_end"

    fun usageAccessGranted(context: Context): Boolean {
        val ops = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
        val mode = if (android.os.Build.VERSION.SDK_INT >= 29) {
            ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), context.packageName)
        } else {
            @Suppress("DEPRECATION")
            ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, android.os.Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    fun todayUsageMillis(context: Context): Long {
        if (!usageAccessGranted(context)) return 0L
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0); calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0); calendar.set(Calendar.MILLISECOND, 0)
        val manager = context.getSystemService(Context.USAGE_STATS_SERVICE) as UsageStatsManager
        return try {
            manager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, calendar.timeInMillis, System.currentTimeMillis())
                ?.sumOf { it.totalTimeInForeground } ?: 0L
        } catch (_: Exception) { 0L }
    }

    fun canLaunch(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val limit = prefs.getInt(DAILY_MINUTES, 0)
        if (limit > 0 && usageAccessGranted(context) && todayUsageMillis(context) >= limit * 60_000L) {
            Toast.makeText(context, "Kids' daily screen-time limit reached.", Toast.LENGTH_LONG).show()
            return false
        }
        val start = prefs.getString(BEDTIME_START, "") ?: ""
        val end = prefs.getString(BEDTIME_END, "") ?: ""
        if (start.matches(Regex("\\d{2}:\\d{2}")) && end.matches(Regex("\\d{2}:\\d{2}")) && isBedtimeNow(start, end)) {
            Toast.makeText(context, "It's bedtime. Ask a parent for help.", Toast.LENGTH_LONG).show()
            return false
        }
        return true
    }

    private fun isBedtimeNow(start: String, end: String): Boolean {
        val format = SimpleDateFormat("HH:mm", Locale.UK)
        return try {
            val now = format.format(Date())
            val s = format.parse(start) ?: return false
            val e = format.parse(end) ?: return false
            val n = format.parse(now) ?: return false
            if (s.before(e)) !n.before(s) && n.before(e) else !n.before(s) || n.before(e)
        } catch (_: Exception) { false }
    }

    fun dailyLimit(context: Context) = context.getSharedPreferences(PREFS, 0).getInt(DAILY_MINUTES, 120)
    fun bedtime(context: Context) = context.getSharedPreferences(PREFS, 0).getString(BEDTIME_START, "20:00") to
        context.getSharedPreferences(PREFS, 0).getString(BEDTIME_END, "07:00")
}

class KidsTimeLimitsActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("dragon_kids_time", MODE_PRIVATE) }
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); render() }

    private fun render() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(34, 26, 34, 26)
            setBackgroundColor(0xFF080D19.toInt())
        }
        root.addView(TextView(this).apply {
            text = "KIDS TIME LIMITS"; textSize = 28f; setTextColor(0xFFFFFFFF.toInt())
        })
        root.addView(TextView(this).apply {
            text = "Set a daily screen-time allowance and a bedtime window. Dragon checks these rules before launching apps from its own menus."
            textSize = 15f; setTextColor(0xFFBFC9D8.toInt()); setPadding(0, 10, 0, 18)
        })
        val currentLimit = prefs.getInt("daily_minutes", 120)
        root.addView(TextView(this).apply {
            text = "DAILY ALLOWANCE (MINUTES)"; textSize = 16f; setTextColor(0xFF42B7D8.toInt())
        })
        val limitInput = EditText(this).apply {
            setText(currentLimit.toString()); hint = "e.g. 120"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER
            setTextColor(0xFFFFFFFF.toInt()); isSingleLine = true
        }
        root.addView(limitInput)
        val (defaultStart, defaultEnd) = DragonKidsTimeLimits.bedtime(this)
        root.addView(TextView(this).apply {
            text = "BEDTIME WINDOW (24-HOUR CLOCK)"; textSize = 16f
            setTextColor(0xFF42B7D8.toInt()); setPadding(0, 18, 0, 4)
        })
        val startInput = EditText(this).apply {
            setText(defaultStart ?: "20:00"); hint = "Start e.g. 20:00"
            setTextColor(0xFFFFFFFF.toInt()); isSingleLine = true
        }
        root.addView(startInput)
        val endInput = EditText(this).apply {
            setText(defaultEnd ?: "07:00"); hint = "End e.g. 07:00"
            setTextColor(0xFFFFFFFF.toInt()); isSingleLine = true
        }
        root.addView(endInput)
        root.addView(Button(this).apply {
            text = "SAVE TIME LIMITS"; isFocusable = true
            setOnClickListener {
                val minutes = limitInput.text.toString().toIntOrNull()
                val start = startInput.text.toString().trim()
                val end = endInput.text.toString().trim()
                val validTime = Regex("^([01]\\d|2[0-3]):[0-5]\\d$")
                if (minutes == null || minutes !in 1..1440 || !validTime.matches(start) || !validTime.matches(end) || start == end) {
                    Toast.makeText(this@KidsTimeLimitsActivity, "Enter 1–1440 minutes and two different valid times (HH:mm).", Toast.LENGTH_LONG).show()
                } else {
                    prefs.edit().putInt("daily_minutes", minutes).putString("bedtime_start", start)
                        .putString("bedtime_end", end).apply()
                    Toast.makeText(this@KidsTimeLimitsActivity, "Kids time limits saved.", Toast.LENGTH_SHORT).show()
                }
            }
        })
        root.addView(Button(this).apply {
            text = "ENABLE USAGE ACCESS"; isFocusable = true
            setOnClickListener {
                try { startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) }
                catch (_: Exception) { Toast.makeText(this@KidsTimeLimitsActivity, "Open Fire TV Settings > Apps > Special app access > Usage access.", Toast.LENGTH_LONG).show() }
            }
        })
        val granted = DragonKidsTimeLimits.usageAccessGranted(this)
        val usedMinutes = DragonKidsTimeLimits.todayUsageMillis(this) / 60_000L
        root.addView(TextView(this).apply {
            text = if (granted) "USAGE ACCESS: ENABLED\\nApproximate device usage today: $usedMinutes minutes" else
                "USAGE ACCESS: NOT ENABLED\\nEnable it above to read today's device usage."
            textSize = 14f; setTextColor(0xFFBFC9D8.toInt()); setPadding(0, 12, 0, 12)
        })
        root.addView(TextView(this).apply {
            text = "Important: Android/Fire OS usage access is needed for screen-time totals. The limit is checked when Dragon launches an app; it cannot forcibly close an app already running or restrict activity outside Dragon. Usage totals may include other apps on the device."
            textSize = 12f; setTextColor(0xFF9AA8BA.toInt()); setPadding(0, 8, 0, 14)
        })
        root.addView(Button(this).apply { text = "BACK"; isFocusable = true; setOnClickListener { finish() } })
        setContentView(root)
    }

    override fun onResume() { super.onResume(); if (::isCreated.isInitialized) render() }
    private val isCreated = lazy { true }
}
