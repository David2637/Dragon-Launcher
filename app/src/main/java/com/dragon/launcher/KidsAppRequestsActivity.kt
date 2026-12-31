package com.dragon.launcher

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

class KidsAppRequestsActivity : ComponentActivity() {
    private val kids by lazy { getSharedPreferences("dragon_kids", MODE_PRIVATE) }
    private val requestPrefs by lazy { getSharedPreferences("dragon_kids_requests", MODE_PRIVATE) }
    private lateinit var list: LinearLayout
    private val apps by lazy {
        val pm = packageManager
        val leanback = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        (pm.queryIntentActivities(leanback, 0) + pm.queryIntentActivities(launcher, 0))
            .distinctBy { it.activityInfo.packageName }
            .filter { it.activityInfo.packageName != packageName }
            .map { it.loadLabel(pm).toString() to it.activityInfo.packageName }
            .distinctBy { it.second }
            .sortedBy { it.first.lowercase(Locale.getDefault()) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent.getBooleanExtra("parent_mode", false)) verifyParent { showParentRequests() }
        else showKidsRequests()
    }

    private fun verifyParent(onSuccess: () -> Unit) {
        val pin = kids.getString("pin", null)
        if (pin.isNullOrBlank()) {
            Toast.makeText(this, "Set a parent PIN in Kids Mode first.", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        val input = android.widget.EditText(this).apply {
            hint = "Parent PIN"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
            setSingleLine(true)
        }
        AlertDialog.Builder(this).setTitle("Parent verification").setView(input)
            .setCancelable(false).setNegativeButton("CANCEL") { _, _ -> finish() }
            .setPositiveButton("CONTINUE") { _, _ ->
                if (input.text.toString() == pin) onSuccess()
                else { Toast.makeText(this, "Incorrect parent PIN.", Toast.LENGTH_SHORT).show(); finish() }
            }.show()
    }

    private fun baseScreen(title: String, subtitle: String): LinearLayout {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 20, 28, 20)
            setBackgroundColor(0xFF080D19.toInt())
        }
        root.addView(TextView(this).apply { text = title; textSize = 27f; setTextColor(-1) })
        root.addView(TextView(this).apply {
            text = subtitle; textSize = 14f; setTextColor(0xFFBFC9D8.toInt()); setPadding(0, 6, 0, 14)
        })
        val scroll = android.widget.ScrollView(this)
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        addButton(root, "BACK") { finish() }
        return root
    }

    private fun showKidsRequests() {
        val root = baseScreen("REQUEST AN APP", "Choose an installed app you'd like your parent to allow. Your request won't unlock it automatically.")
        val pending = requestItems().filter { it.optString("status") == "pending" }.map { it.optString("package") }.toSet()
        val allowed = kids.getStringSet("allowed_apps", emptySet()).orEmpty()
        if (apps.isEmpty()) list.addView(message("No installed apps were found."))
        apps.forEach { (label, pkg) ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(6, 6, 6, 6) }
            row.addView(TextView(this).apply {
                text = label; textSize = 17f; setTextColor(-1)
            }, LinearLayout.LayoutParams(0, -2, 1f))
            val button = Button(this).apply {
                isFocusable = true
                text = when { allowed.contains(pkg) -> "ALLOWED"; pending.contains(pkg) -> "PENDING"; else -> "REQUEST" }
                isEnabled = !allowed.contains(pkg) && !pending.contains(pkg)
                setOnClickListener { submitRequest(label, pkg); showKidsRequests() }
            }
            row.addView(button)
            list.addView(row)
        }
        setContentView(root)
    }

    private fun submitRequest(label: String, pkg: String) {
        val requests = loadRequests()
        if (requestItems().any { it.optString("package") == pkg && it.optString("status") == "pending" }) return
        requests.put(JSONObject().put("label", label).put("package", pkg)
            .put("requested_at", System.currentTimeMillis()).put("status", "pending"))
        saveRequests(requests)
        Toast.makeText(this, "App request sent to your parent.", Toast.LENGTH_SHORT).show()
    }

    private fun showParentRequests() {
        val root = baseScreen("KIDS APP REQUESTS", "Review requests from the Kids profile. Approving adds the app to the Kids Mode allowed-app list.")
        renderParentRequests()
        setContentView(root)
    }

    private fun renderParentRequests() {
        list.removeAllViews()
        val requests = loadRequests()
        val pending = (0 until requests.length()).map { requests.getJSONObject(it) }
            .filter { it.optString("status") == "pending" }
        if (pending.isEmpty()) {
            list.addView(message("No pending app requests."))
            return
        }
        pending.forEach { request ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(8, 10, 8, 10) }
            row.addView(TextView(this).apply {
                text = request.optString("label", "Unknown app")
                textSize = 19f; setTextColor(-1)
            })
            row.addView(TextView(this).apply {
                text = "Requested " + android.text.format.DateFormat.format("dd MMM yyyy, HH:mm", request.optLong("requested_at"))
                textSize = 12f; setTextColor(0xFF9AA8BA.toInt())
            })
            val actions = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            actions.addView(Button(this).apply {
                text = "APPROVE"; isFocusable = true
                setOnClickListener { approve(request.optString("package")); renderParentRequests() }
            })
            actions.addView(Button(this).apply {
                text = "DECLINE"; isFocusable = true
                setOnClickListener { decline(request.optString("package")); renderParentRequests() }
            })
            row.addView(actions)
            list.addView(row)
        }
    }

    private fun approve(pkg: String) {
        if (pkg.isBlank()) return
        val allowed = kids.getStringSet("allowed_apps", emptySet())?.toMutableSet() ?: mutableSetOf()
        allowed.add(pkg)
        kids.edit().putStringSet("allowed_apps", allowed).apply()
        updateRequest(pkg, "approved")
        Toast.makeText(this, "App approved for Kids Mode.", Toast.LENGTH_SHORT).show()
    }

    private fun decline(pkg: String) {
        updateRequest(pkg, "declined")
        Toast.makeText(this, "App request declined.", Toast.LENGTH_SHORT).show()
    }

    private fun updateRequest(pkg: String, status: String) {
        val old = loadRequests()
        val next = JSONArray()
        for (i in 0 until old.length()) {
            val item = old.getJSONObject(i)
            if (item.optString("package") == pkg && item.optString("status") == "pending") item.put("status", status)
            next.put(item)
        }
        saveRequests(next)
    }

    private fun requestItems(): List<JSONObject> {
        val array = loadRequests()
        return (0 until array.length()).mapNotNull { index ->
            try { array.getJSONObject(index) } catch (_: Exception) { null }
        }
    }

    private fun loadRequests(): JSONArray = try {
        JSONArray(requestPrefs.getString("requests", "[]") ?: "[]")
    } catch (_: Exception) { JSONArray() }

    private fun saveRequests(requests: JSONArray) {
        requestPrefs.edit().putString("requests", requests.toString()).apply()
    }

    private fun message(value: String) = TextView(this).apply {
        text = value; textSize = 16f; setTextColor(0xFFBFC9D8.toInt()); setPadding(8, 18, 8, 18)
    }

    private fun addButton(parent: LinearLayout, label: String, action: () -> Unit) {
        parent.addView(Button(this).apply { text = label; isFocusable = true; setOnClickListener { action() } },
            LinearLayout.LayoutParams(-1, -2))
    }
}
