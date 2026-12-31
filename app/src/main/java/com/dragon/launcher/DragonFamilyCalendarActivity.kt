package com.dragon.launcher

import android.app.AlertDialog
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class DragonFamilyCalendarActivity : ComponentActivity() {
    private lateinit var list: LinearLayout
    private val prefs by lazy { getSharedPreferences("dragon_family_calendar", MODE_PRIVATE) }
    private val events = mutableListOf<JSONObject>()
    private val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.UK)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(28, 20, 28, 20); setBackgroundColor(0xFF080D19.toInt()) }
        root.addView(TextView(this).apply { text = "DRAGON FAMILY CALENDAR"; textSize = 27f; setTextColor(-1) })
        root.addView(TextView(this).apply { text = "A shared calendar stored on this device."; textSize = 14f; setTextColor(0xFFBFC9D8.toInt()); setPadding(0, 6, 0, 12) })
        calendarButton(root, "＋ ADD FAMILY EVENT") { addEvent() }
        val scroll = android.widget.ScrollView(this)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list); root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        calendarButton(root, "BACK") { finish() }
        setContentView(root)
        load()
    }

    private fun calendarButton(parent: LinearLayout, label: String, action: () -> Unit) {\n        parent.addView(Button(this).apply { text = label; isFocusable = true; setOnClickListener { action() } }, LinearLayout.LayoutParams(-1, -2))\n    }\n\n    private fun addEvent() {
        val panel = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(8, 4, 8, 4) }
        val title = EditText(this).apply { hint = "Event name"; setSingleLine(true) }
        val date = EditText(this).apply { hint = "Date and time (YYYY-MM-DD HH:mm)"; setSingleLine(true) }
        val details = EditText(this).apply { hint = "Details (optional)" }
        panel.addView(title); panel.addView(date); panel.addView(details)
        AlertDialog.Builder(this).setTitle("Add family event").setView(panel)
            .setNegativeButton("CANCEL", null).setPositiveButton("SAVE") { _, _ ->
                val name = title.text.toString().trim()
                val whenText = date.text.toString().trim()
                val parsed = try { formatter.parse(whenText)?.time } catch (_: Exception) { null }
                if (name.isBlank() || parsed == null) {
                    Toast.makeText(this, "Enter an event name and a valid date/time, e.g. 2027-01-15 16:30.", Toast.LENGTH_LONG).show()
                } else {
                    events.add(JSONObject().put("title", name).put("when", parsed).put("details", details.text.toString().trim()))
                    save(); render()
                }
            }.show()
    }

    private fun load() {
        events.clear()
        try {
            val array = JSONArray(prefs.getString("events", "[]"))
            for (i in 0 until array.length()) events.add(array.getJSONObject(i))
        } catch (_: Exception) {}
        render()
    }

    private fun save() { prefs.edit().putString("events", JSONArray(events).toString()).apply() }

    private fun render() {
        list.removeAllViews()
        val sorted = events.sortedBy { it.optLong("when") }
        if (sorted.isEmpty()) list.addView(TextView(this).apply { text = "No family events yet. Add birthdays, school dates and plans."; textSize = 16f; setTextColor(0xFFBFC9D8.toInt()); setPadding(8, 18, 8, 18) })
        sorted.forEach { item ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(8, 8, 8, 8) }
            val info = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            info.addView(TextView(this).apply { text = item.optString("title"); textSize = 18f; setTextColor(-1) })
            info.addView(TextView(this).apply {
                text = formatter.format(Date(item.optLong("when"))) + if (item.optString("details").isBlank()) "" else "\n" + item.optString("details")
                textSize = 13f; setTextColor(0xFFBFC9D8.toInt())
            })
            row.addView(info, LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(Button(this).apply { text = "DELETE"; setOnClickListener { events.remove(item); save(); render() } })
            list.addView(row)
        }
    }
}
