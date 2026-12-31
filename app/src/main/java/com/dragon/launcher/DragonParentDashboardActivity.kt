package com.dragon.launcher

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import org.json.JSONArray
import java.text.DateFormat
import java.util.Date

class DragonParentDashboardActivity : ComponentActivity() {
    private val kids by lazy { getSharedPreferences("dragon_kids", MODE_PRIVATE) }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        verifyParent { showDashboard() }
    }

    private fun verifyParent(onSuccess: () -> Unit) {
        val saved = kids.getString("pin", null)
        if (saved.isNullOrBlank()) {
            Toast.makeText(this, "Set a parent PIN in Kids Mode before opening Parent Dashboard.", Toast.LENGTH_LONG).show()
            finish(); return
        }
        val input = EditText(this).apply {
            hint = "Parent PIN"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
            setSingleLine(true)
        }
        AlertDialog.Builder(this).setTitle("Parent verification").setMessage("Enter your parent PIN to open the dashboard.")
            .setView(input).setCancelable(false).setNegativeButton("CANCEL") { _, _ -> finish() }
            .setPositiveButton("CONTINUE") { _, _ ->
                if (input.text.toString() == saved) onSuccess()
                else { Toast.makeText(this, "Incorrect parent PIN.", Toast.LENGTH_SHORT).show(); finish() }
            }.show()
    }

    private fun showDashboard() {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(28, 20, 28, 20); setBackgroundColor(0xFF080D19.toInt()) }
        root.addView(TextView(this).apply { text = "DRAGON PARENT DASHBOARD"; textSize = 27f; setTextColor(-1) })
        val enabled = DragonProfiles.active(this).isKidsProfile || kids.getBoolean("enabled", false)
        val allowed = kids.getStringSet("allowed_apps", emptySet())?.size ?: 0
        val events = try { JSONArray(getSharedPreferences("dragon_kids_activity", MODE_PRIVATE).getString("events", "[]") ?: "[]") } catch (_: Exception) { JSONArray() }
        val calendar = try { JSONArray(getSharedPreferences("dragon_family_calendar", MODE_PRIVATE).getString("events", "[]") ?: "[]") } catch (_: Exception) { JSONArray() }
        val today = DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date())
        val todayEvents = (0 until calendar.length()).count { DateFormat.getDateInstance(DateFormat.MEDIUM).format(Date(calendar.optJSONObject(it)?.optLong("when") ?: 0L)) == today }
        root.addView(TextView(this).apply {
            text = "KIDS MODE: " + if (enabled) "ON" else "OFF" +
                "\nAllowed apps: $allowed" +
                "\nRecorded Dragon app launches: ${events.length()}" +
                "\nFamily calendar events today: $todayEvents"
            textSize = 17f; setTextColor(0xFFBFC9D8.toInt()); setPadding(0, 14, 0, 14)
        })
        dashboardButton(root, "KIDS MODE SETTINGS") { startActivity(Intent(this, KidsModeActivity::class.java)) }
        dashboardButton(root, "KIDS TIME LIMITS & BEDTIME") { startActivity(Intent(this, KidsTimeLimitsActivity::class.java)) }
        dashboardButton(root, "KIDS ACTIVITY REPORT") { showActivityReport(events) }
        dashboardButton(root, "MANAGE FAMILY CALENDAR") { startActivity(Intent(this, DragonFamilyCalendarActivity::class.java)) }
        dashboardButton(root, "REVIEW KIDS APP REQUESTS") { startActivity(Intent(this, KidsAppRequestsActivity::class.java).putExtra("parent_mode", true)) }
        dashboardButton(root, "KIDS SAFE SEARCH") { startActivity(Intent(this, KidsSafeSearchActivity::class.java)) }
        dashboardButton(root, "BACK") { finish() }
        setContentView(root)
    }

    private fun dashboardButton(parent: LinearLayout, label: String, action: () -> Unit) {
        parent.addView(Button(this).apply { text = label; isFocusable = true; setOnClickListener { action() } },
            LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 7 })
    }

    private fun showActivityReport(events: JSONArray) {
        val lines = (0 until events.length()).map { index ->
            val item = events.optJSONObject(index)
            val time = item?.optLong("time") ?: 0L
            DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(time)) + " • " + (item?.optString("app") ?: "App")
        }.asReversed()
        AlertDialog.Builder(this).setTitle("Kids Activity Report")
            .setMessage(if (lines.isEmpty()) "No app launches recorded yet. Only apps opened through Dragon while Kids Mode is active are included." else lines.take(50).joinToString("\n"))
            .setPositiveButton("CLOSE", null).setNeutralButton("CLEAR") { _, _ ->
                getSharedPreferences("dragon_kids_activity", MODE_PRIVATE).edit().putString("events", "[]").apply()
            }.show()
    }
}
