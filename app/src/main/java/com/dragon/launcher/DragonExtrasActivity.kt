package com.dragon.launcher

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.ComponentActivity
import org.json.JSONArray
import org.json.JSONObject
import java.text.DateFormat
import java.util.Date

private fun extrasButton(parent: LinearLayout, label: String, action: () -> Unit) {
    parent.addView(Button(parent.context).apply {
        text = label; isFocusable = true; isFocusableInTouchMode = true
        setOnClickListener { action() }
    }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 7 })
}
private fun extrasSection(parent: LinearLayout, label: String) {
    parent.addView(TextView(parent.context).apply {
        text = label; textSize = 18f; setTextColor(0xFF42B7D8.toInt()); setPadding(0, 18, 0, 7)
    })
}

class DragonExtrasActivity : ComponentActivity() {
    private lateinit var content: LinearLayout
    private val featurePrefs by lazy { getSharedPreferences("dragon_features", MODE_PRIVATE) }
    private val profile by lazy { DragonProfiles.active(this) }
    private val backupRequest = 8301
    private val restoreRequest = 8302
    private val wallpaperRequest = 8303
    private val startupVideoRequest = 8304

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(30, 20, 30, 20); setBackgroundColor(0xFF080D19.toInt()) }
        root.addView(TextView(this).apply { text = "DRAGON STUDIO"; textSize = 29f; setTextColor(-1); setTypeface(null, android.graphics.Typeface.BOLD) })
        root.addView(TextView(this).apply { text = "Entertainment, personalisation and launcher tools"; textSize = 14f; setTextColor(0xFFBFC9D8.toInt()); setPadding(0, 5, 0, 14) })
        val scroll = ScrollView(this)
        content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content); root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root); render()
    }

    private fun render() {
        content.removeAllViews()
        extrasSection(content, "ENTERTAINMENT")
        extrasButton(content, "DRAGON TV GUIDE") { startActivity(Intent(this, TvActivity::class.java)) }
        extrasButton(content, "UNIVERSAL WATCHLIST  •  ADD / MANAGE TITLES") { startActivity(Intent(this, DragonWatchlistActivity::class.java)) }
        extrasButton(content, "RECENTLY OPENED APPS") { startActivity(Intent(this, DragonRecentAppsActivity::class.java)) }

        extrasSection(content, "PERSONALISATION")
        extrasButton(content, "WALLPAPER STUDIO") { wallpaperStudio() }
        extrasButton(content, "THEME MARKETPLACE") { themeMarketplace() }
        extrasButton(content, "PROFILE THEMES  •  ${profile.name.uppercase()}") { profileThemes() }
        extrasButton(content, "CUSTOM HOME LAYOUT") { homeLayout() }
        extrasButton(content, "CUSTOM SCREENSAVER SETTINGS") { screensaverSettings() }
        extrasButton(content, "STARTUP ANIMATION: " + if (featurePrefs.getBoolean("startup_animation", true)) "ON" else "OFF") {
            val enabled = !featurePrefs.getBoolean("startup_animation", true)
            featurePrefs.edit().putBoolean("startup_animation", enabled).apply()
            Toast.makeText(this, "Startup animation " + if (enabled) "enabled" else "disabled", Toast.LENGTH_SHORT).show()
            render()
        }
        extrasButton(content, "CHOOSE CUSTOM STARTUP VIDEO") { chooseStartupVideo() }
        extrasButton(content, "PREVIEW STARTUP VIDEO") {
            if (featurePrefs.getString("custom_startup_video_uri", null).isNullOrBlank()) {
                Toast.makeText(this, "Choose a video first.", Toast.LENGTH_SHORT).show()
            } else startActivity(Intent(this, DragonStartupActivity::class.java).putExtra("preview_only", true))
        }
        extrasButton(content, "CLEAR CUSTOM STARTUP VIDEO") {
            featurePrefs.edit().remove("custom_startup_video_uri").apply()
            Toast.makeText(this, "Custom startup video cleared.", Toast.LENGTH_SHORT).show()
        }

        extrasSection(content, "VOICE & FAMILY")
        extrasButton(content, "DRAGON VOICE ASSISTANT") { startActivity(Intent(this, DragonFeatureCenterActivity::class.java)) }
        extrasButton(content, "KIDS ACTIVITY REPORT") { showKidsReport() }
        extrasButton(content, "KIDS MODE SETTINGS") { startActivity(Intent(this, KidsModeActivity::class.java)) }
        extrasButton(content, "KIDS SAFE SEARCH") { startActivity(Intent(this, KidsSafeSearchActivity::class.java)) }
        extrasButton(content, "FAMILY CALENDAR") { startActivity(Intent(this, DragonFamilyCalendarActivity::class.java)) }
        extrasButton(content, "PARENT DASHBOARD") { startActivity(Intent(this, DragonParentDashboardActivity::class.java)) }

        extrasSection(content, "GAMING")
        extrasButton(content, "DRAGON CONTROLLER MANAGER") { startActivity(Intent(this, DragonControllerManagerActivity::class.java)) }

        extrasSection(content, "DEVICE & APP MANAGEMENT")
        extrasButton(content, "DEVICE MONITOR") { startActivity(Intent(this, DragonControlCentreActivity::class.java)) }
        extrasButton(content, "DRAGON APK MANAGER") { startActivity(Intent(this, FileManagerActivity::class.java)) }

        extrasSection(content, "BACKUP")
        extrasButton(content, "EXPORT DRAGON BACKUP") { createBackup() }
        extrasButton(content, "RESTORE DRAGON BACKUP") { restoreBackup() }
        extrasSection(content, "SCREENSAVER")
        extrasButton(content, "PREVIEW DRAGON SCREENSAVER") { startActivity(Intent(this, DragonScreensaverActivity::class.java)) }
        extrasButton(content, "BACK TO DRAGON HOME") { finish() }
    }

    private fun chooseStartupVideo() {
        val pick = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "video/*"
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        startActivityForResult(pick, startupVideoRequest)
    }

    private fun wallpaperStudio() {
        val choices = arrayOf("Dragon Blue", "Crimson", "Purple Nebula", "Midnight")
        AlertDialog.Builder(this).setTitle("Wallpaper Studio").setItems(choices) { _, which ->
            val keys = arrayOf("blue", "red", "purple", "midnight")
            featurePrefs.edit().putString("theme", keys[which]).apply()
            Toast.makeText(this, "Wallpaper colour saved. Return to Dragon Home to see it.", Toast.LENGTH_LONG).show()
        }.setNeutralButton("CHOOSE PHOTO") { _, _ ->
            val pick = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE); type = "image/*"
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
            }
            startActivityForResult(pick, wallpaperRequest)
        }.setNegativeButton("CANCEL", null).show()
    }

    private fun themeMarketplace() {
        val names = arrayOf("Midnight Dragon", "Ocean Glass", "Crimson Flame", "Purple Galaxy")
        val keys = arrayOf("midnight", "blue", "red", "purple")
        AlertDialog.Builder(this).setTitle("Dragon Theme Marketplace")
            .setMessage("Choose from the built-in theme collection. Online community uploads are not connected yet.")
            .setItems(names) { _, which ->
                featurePrefs.edit().putString("theme", keys[which]).apply()
                Toast.makeText(this, names[which] + " installed from the built-in collection.", Toast.LENGTH_LONG).show()
            }.setNegativeButton("CLOSE", null).show()
    }

    private fun profileThemes() {
        val names = arrayOf("Use global theme", "Midnight", "Ocean Blue", "Dragon Red", "Purple Night")
        val keys = arrayOf("", "midnight", "blue", "red", "purple")
        AlertDialog.Builder(this).setTitle("Theme for " + profile.name).setItems(names) { _, which ->
            getSharedPreferences("dragon_profile_themes", MODE_PRIVATE).edit().putString(profile.id, keys[which]).apply()
            Toast.makeText(this, "Profile theme saved. Reopen Dragon Home to apply.", Toast.LENGTH_LONG).show()
        }.setNegativeButton("CANCEL", null).show()
    }

    private fun homeLayout() {
        val prefs = getSharedPreferences("dragon_home_layout", MODE_PRIVATE)
        val keys = arrayOf("show_banner", "show_recent", "show_apps")
        val labels = arrayOf("Featured banner", "Recently opened row", "Your apps row")
        val checked = BooleanArray(keys.size) { prefs.getBoolean(keys[it], true) }
        AlertDialog.Builder(this).setTitle("Choose home screen sections")
            .setMultiChoiceItems(labels, checked) { _, which, value -> checked[which] = value }
            .setNegativeButton("CANCEL", null).setPositiveButton("SAVE") { _, _ ->
                val edit = prefs.edit()
                keys.forEachIndexed { index, key -> edit.putBoolean(key, checked[index]) }
                edit.apply()
                Toast.makeText(this, "Home layout saved. Return to Dragon Home.", Toast.LENGTH_LONG).show()
            }.show()
    }

    private fun screensaverSettings() {
        val choices = arrayOf("Digital clock", "Clock and full date")
        AlertDialog.Builder(this).setTitle("Screensaver style").setItems(choices) { _, which ->
            featurePrefs.edit().putBoolean("screensaver_show_date", which == 1).apply()
            Toast.makeText(this, "Screensaver preference saved.", Toast.LENGTH_SHORT).show()
        }.setNegativeButton("CANCEL", null).show()
    }

    private fun showKidsReport() {
        val prefs = getSharedPreferences("dragon_kids_activity", MODE_PRIVATE)
        val entries = try { JSONArray(prefs.getString("events", "[]") ?: "[]") } catch (_: Exception) { JSONArray() }
        val lines = (0 until entries.length()).map { index ->
            val item = entries.optJSONObject(index) ?: JSONObject()
            val whenText = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(item.optLong("time")))
            "$whenText  •  ${item.optString("app", "App")}"
        }.asReversed()
        AlertDialog.Builder(this).setTitle("Kids Activity Report")
            .setMessage(if (lines.isEmpty()) "No app launches recorded yet. Dragon records launches made through its own app tiles while Kids Mode is active." else lines.take(50).joinToString("\n"))
            .setPositiveButton("OK", null)
            .setNeutralButton("CLEAR REPORT") { _, _ -> prefs.edit().putString("events", "[]").apply() }.show()
    }

    private fun createBackup() {
        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE); type = "application/json"
            putExtra(Intent.EXTRA_TITLE, "dragon-launcher-backup.json")
        }
        startActivityForResult(intent, backupRequest)
    }
    private fun restoreBackup() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply { addCategory(Intent.CATEGORY_OPENABLE); type = "application/json"; addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION) }
        startActivityForResult(intent, restoreRequest)
    }

    private fun backupJson(): String {
        val names = listOf("dragon_setup", "dragon_features", "dragon_kids", "dragon_profiles",
            "dragon_profile_themes", "dragon_home_layout", "dragon_recent_apps", "dragon_watchlist_${profile.id}", "dragon_continue_watching_${profile.id}",
            "dragon_kids_activity", "remote_button_mappings")
        val root = JSONObject().put("format", "dragon-launcher-backup").put("version", 1)
        val data = JSONObject()
        names.forEach { name ->
            val values = JSONObject()
            getSharedPreferences(name, MODE_PRIVATE).all.forEach { (key, value) ->
                when (value) {
                    is String -> values.put(key, value)
                    is Boolean -> values.put(key, value)
                    is Int -> values.put(key, value)
                    is Long -> values.put(key, value)
                    is Float -> values.put(key, value.toDouble())
                    is Set<*> -> values.put(key, JSONArray(value.filterIsInstance<String>()))
                }
            }
            data.put(name, values)
        }
        root.put("preferences", data)
        return root.toString(2)
    }

    private fun restoreJson(uri: Uri) {
        val raw = contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            ?: throw IllegalStateException("The selected file could not be read.")
        val root = JSONObject(raw)
        require(root.optString("format") == "dragon-launcher-backup") { "This is not a Dragon Launcher backup." }
        val data = root.getJSONObject("preferences")
        val iterator = data.keys()
        while (iterator.hasNext()) {
            val name = iterator.next()
            val values = data.optJSONObject(name) ?: continue
            val edit = getSharedPreferences(name, MODE_PRIVATE).edit().clear()
            val keys = values.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                when (val value = values.get(key)) {
                    is String -> edit.putString(key, value)
                    is Boolean -> edit.putBoolean(key, value)
                    is Int -> edit.putInt(key, value)
                    is Long -> edit.putLong(key, value)
                    is Double -> edit.putFloat(key, value.toFloat())
                    is JSONArray -> edit.putStringSet(key, (0 until value.length()).map { value.optString(it) }.toSet())
                }
            }
            edit.apply()
        }
        Toast.makeText(this, "Backup restored. Restart Dragon Launcher to refresh all screens.", Toast.LENGTH_LONG).show()
    }

    @Deprecated("Deprecated in Android API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        try {
            when (requestCode) {
                backupRequest -> contentResolver.openOutputStream(uri)?.bufferedWriter()?.use { it.write(backupJson()) }
                restoreRequest -> restoreJson(uri)
                wallpaperRequest -> {
                    contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    featurePrefs.edit().putString("custom_wallpaper_uri", uri.toString()).apply()
                    Toast.makeText(this, "Photo saved as your Dragon wallpaper selection.", Toast.LENGTH_LONG).show()
                }
                startupVideoRequest -> {
                    contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    featurePrefs.edit().putString("custom_startup_video_uri", uri.toString()).apply()
                    Toast.makeText(this, "Custom startup video saved. It will play when Dragon starts.", Toast.LENGTH_LONG).show()
                    render()
                }
            }
        } catch (error: Exception) {
            Toast.makeText(this, error.message ?: "Could not complete that action.", Toast.LENGTH_LONG).show()
        }
    }
}

class DragonWatchlistActivity : ComponentActivity() {
    private lateinit var list: LinearLayout
    private val prefs by lazy { getSharedPreferences("dragon_watchlist_${DragonProfiles.active(this).id}", MODE_PRIVATE) }
    private val entries = mutableListOf<String>()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(30, 20, 30, 20); setBackgroundColor(0xFF080D19.toInt()) }
        root.addView(TextView(this).apply { text = "UNIVERSAL WATCHLIST"; textSize = 27f; setTextColor(-1) })
        root.addView(TextView(this).apply { text = "Save films and series for the active Dragon profile. Playback progress is not automatically imported from streaming apps."; textSize = 14f; setTextColor(0xFFBFC9D8.toInt()); setPadding(0, 8, 0, 12) })
        extrasButton(root, "＋ ADD TO WATCHLIST") { addEntry() }
        val scroll = ScrollView(this); list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }; scroll.addView(list)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f)); extrasButton(root, "BACK") { finish() }
        setContentView(root); load()
    }
    private fun addEntry() {
        val input = EditText(this).apply { hint = "Film or series title"; setSingleLine(true) }
        AlertDialog.Builder(this).setTitle("Add to watchlist").setView(input).setNegativeButton("CANCEL", null)
            .setPositiveButton("ADD") { _, _ -> val title = input.text.toString().trim(); if (title.isNotEmpty()) { entries.add(title); save(); render() } }.show()
    }
    private fun load() {
        entries.clear()
        try { val array = JSONArray(prefs.getString("items", "[]")); for (i in 0 until array.length()) entries.add(array.optString(i)) } catch (_: Exception) {}
        render()
    }
    private fun save() { prefs.edit().putString("items", JSONArray(entries).toString()).apply() }
    private fun render() {
        list.removeAllViews()
        if (entries.isEmpty()) list.addView(TextView(this).apply { text = "Your watchlist is empty."; textSize = 17f; setTextColor(0xFFBFC9D8.toInt()); setPadding(10, 18, 10, 18) })
        entries.forEachIndexed { index, title ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(12, 8, 12, 8) }
            row.addView(TextView(this).apply { text = title; textSize = 18f; setTextColor(-1) }, LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(Button(this).apply { text = "REMOVE"; isFocusable = true; setOnClickListener { entries.removeAt(index); save(); render() } })
            list.addView(row)
        }
    }
}

class DragonRecentAppsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(30, 22, 30, 22); setBackgroundColor(0xFF080D19.toInt()) }
        root.addView(TextView(this).apply { text = "RECENTLY OPENED"; textSize = 28f; setTextColor(-1) })
        root.addView(TextView(this).apply { text = "Your latest apps launched through Dragon."; textSize = 14f; setTextColor(0xFFBFC9D8.toInt()); setPadding(0, 6, 0, 14) })
        val packages = getSharedPreferences("dragon_recent_apps", MODE_PRIVATE).getString("packages", "").orEmpty().split("|").filter { it.isNotBlank() }
        val pm = packageManager
        packages.forEach { packageName ->
            val label = try { pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString() } catch (_: Exception) { packageName }
            extrasButton(root, label) { DragonAppSecurity.launch(this, packageName) }
        }
        if (packages.isEmpty()) root.addView(TextView(this).apply { text = "Apps you open will appear here."; setTextColor(0xFFBFC9D8.toInt()) })
        extrasButton(root, "CLEAR RECENT APPS") { getSharedPreferences("dragon_recent_apps", MODE_PRIVATE).edit().remove("packages").apply(); recreate() }
        extrasButton(root, "BACK") { finish() }
        setContentView(root)
    }
}

object DragonActivityLog {
    fun record(context: android.content.Context, packageName: String) {
        val kids = context.getSharedPreferences("dragon_kids", 0)
        if (!kids.getBoolean("enabled", false) && !DragonProfiles.active(context).isKidsProfile) return
        val prefs = context.getSharedPreferences("dragon_kids_activity", 0)
        val old = try { JSONArray(prefs.getString("events", "[]") ?: "[]") } catch (_: Exception) { JSONArray() }
        val app = try {
            val info = context.packageManager.getApplicationInfo(packageName, 0)
            context.packageManager.getApplicationLabel(info).toString()
        } catch (_: Exception) { packageName }
        val next = JSONArray()
        for (i in (old.length() - 49).coerceAtLeast(0) until old.length()) next.put(old.getJSONObject(i))
        next.put(JSONObject().put("app", app).put("package", packageName).put("time", System.currentTimeMillis()))
        prefs.edit().putString("events", next.toString()).apply()
    }
}


class DragonStartupActivity : ComponentActivity() {
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private var previewOnly = false
    private var completed = false

    private fun finishIntro() {
        if (completed || isFinishing) return
        completed = true
        if (previewOnly) finish()
        else {
            startActivity(Intent(this, MainActivity::class.java).putExtra("skip_startup_animation", true))
            finish()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        previewOnly = intent.getBooleanExtra("preview_only", false)
        val videoUri = getSharedPreferences("dragon_features", MODE_PRIVATE)
            .getString("custom_startup_video_uri", null)
        if (!videoUri.isNullOrBlank()) {
            val video = VideoView(this)
            val skip = Button(this).apply {
                text = "SKIP INTRO"
                isFocusable = true
                setOnClickListener { video.stopPlayback(); finishIntro() }
            }
            val frame = android.widget.FrameLayout(this).apply {
                setBackgroundColor(0xFF080D19.toInt())
                addView(video, android.widget.FrameLayout.LayoutParams(-1, -1))
                addView(skip, android.widget.FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.END).apply {
                    setMargins(0, 0, 28, 24)
                })
            }
            setContentView(frame)
            video.setOnErrorListener { _, _, _ ->
                Toast.makeText(this, "Startup video could not be played. Opening Dragon Home.", Toast.LENGTH_SHORT).show()
                finishIntro()
                true
            }
            video.setOnCompletionListener { finishIntro() }
            try {
                video.setVideoURI(Uri.parse(videoUri))
                video.setOnPreparedListener { player ->
                    player.isLooping = false
                    video.start()
                }
            } catch (_: Exception) { finishIntro() }
        } else {
            val title = TextView(this).apply {
                text = "DRAGON\nLAUNCHER"
                textSize = 34f
                gravity = Gravity.CENTER
                setTextColor(-1)
                setBackgroundColor(0xFF080D19.toInt())
                alpha = 0f
            }
            setContentView(title)
            title.animate().alpha(1f).setDuration(650).start()
            handler.postDelayed({ finishIntro() }, 1500L)
        }
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
