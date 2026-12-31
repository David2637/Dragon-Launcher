package com.dragon.launcher

import android.app.AlertDialog
import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.text.InputType
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import org.json.JSONArray
import org.json.JSONObject
import java.security.SecureRandom

class DragonDownloadCodesActivity : ComponentActivity() {
    private val kids by lazy { getSharedPreferences("dragon_kids", MODE_PRIVATE) }
    private val codes by lazy { getSharedPreferences("dragon_download_codes", MODE_PRIVATE) }
    private lateinit var list: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (intent.getBooleanExtra("parent_mode", false)) verifyParent { showParent() } else showChild()
    }

    private fun verifyParent(onSuccess: () -> Unit) {
        val saved = kids.getString("pin", null)
        if (saved.isNullOrBlank()) {
            Toast.makeText(this, "Set a parent PIN in Kids Mode first.", Toast.LENGTH_LONG).show()
            finish()
            return
        }
        val input = EditText(this).apply {
            hint = "Parent PIN"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            setSingleLine(true)
        }
        AlertDialog.Builder(this).setTitle("Parent verification").setView(input)
            .setNegativeButton("CANCEL") { _, _ -> finish() }
            .setPositiveButton("CONTINUE") { _, _ ->
                if (input.text.toString() == saved) onSuccess()
                else { Toast.makeText(this, "Incorrect parent PIN.", Toast.LENGTH_SHORT).show(); finish() }
            }.show()
    }

    private fun screen(title: String, subtitle: String): LinearLayout {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 22, 28, 22)
            setBackgroundColor(0xFF080D19.toInt())
        }
        root.addView(TextView(this).apply { text = title; textSize = 27f; setTextColor(-1) })
        root.addView(TextView(this).apply {
            text = subtitle; textSize = 14f; setTextColor(0xFFBFC9D8.toInt()); setPadding(0, 6, 0, 16)
        })
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val scroll = android.widget.ScrollView(this)
        scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(Button(this).apply { text = "BACK"; isFocusable = true; setOnClickListener { finish() } })
        return root
    }

    private fun showParent() {
        val root = screen("DRAGON DOWNLOAD CODES", "Create six-digit codes for APKs you approve. Children can use a code to start a download.")
        val add = Button(this).apply {
            text = "CREATE DOWNLOAD CODE"
            isFocusable = true
            setOnClickListener { createCode() }
        }
        list.addView(add)
        renderCodes()
        setContentView(root)
    }

    private fun renderCodes() {
        while (list.childCount > 1) list.removeViewAt(1)
        val all = loadCodes()
        for (i in 0 until all.length()) {
            val item = all.optJSONObject(i) ?: continue
            if (!item.optBoolean("active", true)) continue
            val row = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(8, 12, 8, 12) }
            row.addView(TextView(this).apply {
                text = item.optString("name") + "  •  CODE " + item.optString("code")
                textSize = 18f; setTextColor(-1)
            })
            row.addView(TextView(this).apply {
                text = item.optString("url"); textSize = 11f; setTextColor(0xFF9AA8BA.toInt())
            })
            row.addView(Button(this).apply {
                text = "REVOKE CODE"; isFocusable = true
                setOnClickListener {
                    val updated = loadCodes()
                    for (j in 0 until updated.length()) {
                        val entry = updated.optJSONObject(j) ?: continue
                        if (entry.optString("code") == item.optString("code")) entry.put("active", false)
                    }
                    saveCodes(updated)
                    renderCodes()
                }
            })
            list.addView(row)
        }
        if (all.length() == 0) list.addView(TextView(this).apply {
            text = "No download codes created yet."; setTextColor(0xFFBFC9D8.toInt()); setPadding(8, 16, 8, 16)
        })
    }

    private fun createCode() {
        val name = EditText(this).apply { hint = "App name"; setSingleLine(true) }
        val url = EditText(this).apply {
            hint = "Direct HTTPS APK download link"
            inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_URI
            setSingleLine(true)
        }
        val form = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; setPadding(20, 4, 20, 0)
            addView(name); addView(url)
        }
        AlertDialog.Builder(this).setTitle("Create approved APK code").setView(form)
            .setNegativeButton("CANCEL", null)
            .setPositiveButton("GENERATE") { _, _ ->
                val appName = name.text.toString().trim()
                val link = url.text.toString().trim()
                val parsed = runCatching { Uri.parse(link) }.getOrNull()
                if (appName.isBlank() || parsed?.scheme != "https" || parsed.host.isNullOrBlank()) {
                    Toast.makeText(this, "Enter an app name and a valid HTTPS APK link.", Toast.LENGTH_LONG).show()
                    return@setPositiveButton
                }
                val entries = loadCodes()
                var code: String
                do {
                    code = String.format("%06d", SecureRandom().nextInt(1_000_000))
                } while ((0 until entries.length()).any { entries.optJSONObject(it)?.optString("code") == code })
                entries.put(JSONObject().put("code", code).put("name", appName).put("url", link)
                    .put("active", true).put("created_at", System.currentTimeMillis()))
                saveCodes(entries)
                AlertDialog.Builder(this).setTitle("Download code created")
                    .setMessage("$appName\n\n$code\n\nGive this code to your child.")
                    .setPositiveButton("DONE", null).show()
                renderCodes()
            }.show()
    }

    private fun showChild() {
        val root = screen("DRAGON APP DOWNLOAD", "Enter the six-digit code your parent gave you. Only active parent-approved codes work.")
        val input = EditText(this).apply {
            hint = "Six-digit code"
            inputType = InputType.TYPE_CLASS_NUMBER
            setSingleLine(true)
            filters = arrayOf(android.text.InputFilter.LengthFilter(6))
            textSize = 26f
            gravity = Gravity.CENTER
        }
        list.addView(input)
        list.addView(Button(this).apply {
            text = "DOWNLOAD APP"; isFocusable = true
            setOnClickListener { downloadCode(input.text.toString()) }
        })
        setContentView(root)
    }

    private fun downloadCode(code: String) {
        if (code.length != 6 || !code.all(Char::isDigit)) {
            Toast.makeText(this, "Enter all six digits.", Toast.LENGTH_SHORT).show()
            return
        }
        val match = (0 until loadCodes().length()).mapNotNull { loadCodes().optJSONObject(it) }
            .firstOrNull { it.optString("code") == code && it.optBoolean("active", true) }
        if (match == null) {
            Toast.makeText(this, "Code not found or has been revoked.", Toast.LENGTH_LONG).show()
            return
        }
        val link = match.optString("url")
        val uri = Uri.parse(link)
        if (uri.scheme != "https" || uri.host.isNullOrBlank()) {
            Toast.makeText(this, "This download link is not valid.", Toast.LENGTH_LONG).show()
            return
        }
        try {
            val request = DownloadManager.Request(uri)
                .setTitle("Downloading " + match.optString("name"))
                .setDescription("Dragon Launcher approved app download")
                .setMimeType("application/vnd.android.package-archive")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(false)
                .setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS,
                    "Dragon-" + match.optString("name").replace(Regex("[^A-Za-z0-9._-]"), "_") + ".apk")
            val manager = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            manager.enqueue(request)
            Toast.makeText(this, "Downloading " + match.optString("name") + ". Check Downloads when it finishes.", Toast.LENGTH_LONG).show()
        } catch (error: Exception) {
            Toast.makeText(this, "Could not start download: " + (error.message ?: "unknown error"), Toast.LENGTH_LONG).show()
        }
    }

    private fun loadCodes(): JSONArray = try {
        JSONArray(codes.getString("codes", "[]") ?: "[]")
    } catch (_: Exception) { JSONArray() }

    private fun saveCodes(value: JSONArray) {
        codes.edit().putString("codes", value.toString()).apply()
    }
}
