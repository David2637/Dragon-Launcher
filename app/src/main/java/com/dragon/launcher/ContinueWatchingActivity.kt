package com.dragon.launcher
import android.app.AlertDialog
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import org.json.JSONArray
import org.json.JSONObject

class ContinueWatchingActivity : ComponentActivity() {
    private val items = mutableListOf<WatchItem>()
    private lateinit var list: LinearLayout
    private val prefs by lazy { getSharedPreferences("dragon_continue_watching_${DragonProfiles.active(this).id}", MODE_PRIVATE) }
    data class WatchItem(val title: String, var progress: Int)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 24, 36, 24)
            setBackgroundColor(0xFF080D19.toInt())
        }
        root.addView(TextView(this).apply { text = "CONTINUE WATCHING"; textSize = 28f; setTextColor(0xFFFFFFFF.toInt()); gravity = Gravity.CENTER_VERTICAL })
        root.addView(TextView(this).apply {
            text = "Keep track of films and episodes. Add a title and update its watched percentage as you go."
            textSize = 15f; setTextColor(0xFFBFC9D8.toInt()); setPadding(0, 10, 0, 16)
        })
        root.addView(Button(this).apply { text = "＋ ADD FILM OR EPISODE"; isFocusable = true; setOnClickListener { showAddDialog() } })
        val scroll = ScrollView(this)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, 14, 0, 0) }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
        loadItems()
        renderItems()
    }
    private fun showAddDialog() {
        val input = EditText(this).apply { hint = "Film or episode title"; setSingleLine(true) }
        AlertDialog.Builder(this).setTitle("Add to Continue Watching").setView(input)
            .setNegativeButton("CANCEL", null).setPositiveButton("ADD") { _, _ ->
                val title = input.text.toString().trim()
                if (title.isNotEmpty()) { items.add(WatchItem(title, 0)); saveItems(); renderItems() }
                else Toast.makeText(this, "Enter a title first.", Toast.LENGTH_SHORT).show()
            }.show()
    }
    private fun renderItems() {
        list.removeAllViews()
        if (items.isEmpty()) {
            list.addView(TextView(this).apply { text = "Nothing here yet. Add a film or episode to get started."; textSize = 17f; setTextColor(0xFFBFC9D8.toInt()); setPadding(12, 22, 12, 22) })
            return
        }
        items.forEachIndexed { index, item ->
            val card = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(18, 14, 18, 14); setBackgroundColor(0xFF182338.toInt()) }
            card.addView(TextView(this).apply { text = item.title; textSize = 19f; setTextColor(0xFFFFFFFF.toInt()) })
            card.addView(TextView(this).apply { text = "${item.progress}% watched"; textSize = 14f; setTextColor(0xFF42B7D8.toInt()); setPadding(0, 6, 0, 8) })
            val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            actions.addView(Button(this).apply { text = "UPDATE"; isFocusable = true; setOnClickListener { showProgressDialog(index) } })
            actions.addView(Button(this).apply { text = "REMOVE"; isFocusable = true; setOnClickListener { items.removeAt(index); saveItems(); renderItems() } })
            card.addView(actions)
            list.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 12 })
        }
    }
    private fun showProgressDialog(index: Int) {
        val input = EditText(this).apply { hint = "0–100"; inputType = android.text.InputType.TYPE_CLASS_NUMBER; setText(items[index].progress.toString()); setSingleLine(true) }
        AlertDialog.Builder(this).setTitle("Update watched percentage").setMessage("Enter a number from 0 to 100.").setView(input)
            .setNegativeButton("CANCEL", null).setPositiveButton("SAVE") { _, _ ->
                val value = input.text.toString().toIntOrNull()
                if (value == null || value !in 0..100) Toast.makeText(this, "Enter a percentage from 0 to 100.", Toast.LENGTH_SHORT).show()
                else { items[index].progress = value; saveItems(); renderItems() }
            }.show()
    }
    private fun loadItems() {
        items.clear()
        try {
            val array = JSONArray(prefs.getString("items", "[]") ?: "[]")
            for (i in 0 until array.length()) { val obj = array.getJSONObject(i); items.add(WatchItem(obj.optString("title"), obj.optInt("progress", 0).coerceIn(0, 100))) }
        } catch (_: Exception) { prefs.edit().putString("items", "[]").apply() }
    }
    private fun saveItems() {
        val array = JSONArray()
        items.forEach { array.put(JSONObject().put("title", it.title).put("progress", it.progress)) }
        prefs.edit().putString("items", array.toString()).apply()
    }
}
