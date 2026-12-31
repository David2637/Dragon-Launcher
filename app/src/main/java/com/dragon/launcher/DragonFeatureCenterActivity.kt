package com.dragon.launcher

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import java.text.DateFormat
import java.util.Date
import java.util.Locale

class DragonFeatureCenterActivity : ComponentActivity() {
    private lateinit var root: LinearLayout
    private lateinit var results: LinearLayout
    private val prefs by lazy { getSharedPreferences("dragon_features", MODE_PRIVATE) }
    private val apps by lazy {
        val pm = packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        (pm.queryIntentActivities(intent, 0) + pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0))
            .distinctBy { it.activityInfo.packageName }
            .filter { it.activityInfo.packageName != packageName }
            .map { it.loadLabel(pm).toString() to it.activityInfo.packageName }
            .sortedBy { it.first.lowercase(Locale.getDefault()) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 20, 28, 20)
            setBackgroundColor(0xFF080D19.toInt())
        }
        root.addView(TextView(this).apply {
            text = "DRAGON FEATURES"; textSize = 28f; setTextColor(0xFFFFFFFF.toInt())
        })
        root.addView(TextView(this).apply {
            text = "Voice search, apps, themes, widgets and family controls"
            textSize = 14f; setTextColor(0xFFBFC9D8.toInt()); setPadding(0, 6, 0, 14)
        })
        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(content)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        results = content

        section(content, "DRAGON VOICE SEARCH")
        button(content, "🎙  SEARCH WITH YOUR VOICE") { startVoiceSearch() }
        val searchInput = EditText(this).apply {
            hint = "Search installed apps"; setSingleLine(true); textSize = 17f
        }
        content.addView(searchInput, LinearLayout.LayoutParams(-1, 58))
        button(content, "SEARCH APPS") { showAppResults(searchInput.text.toString()) }

        section(content, "THEME STORE")
        button(content, "DRAGON RED") { saveTheme("red"); Toast.makeText(this, "Dragon Red theme saved. Reopen Dragon Launcher to apply.", Toast.LENGTH_LONG).show() }
        button(content, "OCEAN BLUE") { saveTheme("blue"); Toast.makeText(this, "Ocean Blue theme saved. Reopen Dragon Launcher to apply.", Toast.LENGTH_LONG).show() }
        button(content, "PURPLE NIGHT") { saveTheme("purple"); Toast.makeText(this, "Purple Night theme saved. Reopen Dragon Launcher to apply.", Toast.LENGTH_LONG).show() }
        button(content, "MIDNIGHT") { saveTheme("midnight"); Toast.makeText(this, "Midnight theme saved. Reopen Dragon Launcher to apply.", Toast.LENGTH_LONG).show() }

        section(content, "HOME SCREEN WIDGETS")
        val clock = TextView(this).apply {
            textSize = 23f; setTextColor(0xFF42B7D8.toInt()); setPadding(12, 12, 12, 12)
            text = "Clock and date: " + DateFormat.getDateTimeInstance(DateFormat.FULL, DateFormat.SHORT).format(Date())
        }
        content.addView(clock)
        button(content, "OPEN WEATHER") {
            startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://www.google.com/search?q=weather")))
        }

        section(content, "PARENTAL CONTROLS")
        button(content, "OPEN DRAGON KIDS MODE") { startActivity(Intent(this, KidsModeActivity::class.java)) }

        button(content, "SET / CHANGE PARENTAL PIN") { setPin() }
        button(content, "CHOOSE APPS TO LOCK") { chooseLockedApps() }
        button(content, "CLEAR PARENTAL PIN AND APP LOCKS") {
            AlertDialog.Builder(this).setTitle("Clear parental controls?")
                .setMessage("This removes the PIN and all app locks on this device.")
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("CLEAR") { _, _ ->
                    prefs.edit().remove("pin").remove("locked_apps").apply()
                    Toast.makeText(this, "Parental controls cleared.", Toast.LENGTH_SHORT).show()
                }.show()
        }

        section(content, "SCREENSAVER MODE")
        button(content, "START DRAGON SCREENSAVER") {
            startActivity(Intent(this, DragonScreensaverActivity::class.java))
        }
        setContentView(root)
    }

    private fun section(parent: LinearLayout, title: String) {
        parent.addView(TextView(this).apply {
            text = title; textSize = 18f; setTextColor(0xFF42B7D8.toInt())
            setPadding(0, 18, 0, 8)
        })
    }

    private fun button(parent: LinearLayout, label: String, action: () -> Unit) {
        parent.addView(Button(this).apply {
            text = label; isFocusable = true; setOnClickListener { action() }
        }, LinearLayout.LayoutParams(-1, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = 5 })
    }

    private fun saveTheme(theme: String) {
        prefs.edit().putString("theme", theme).apply()
        finish()
    }

    private fun startVoiceSearch() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Search Dragon Launcher")
        }
        try { startActivityForResult(intent, VOICE_REQUEST) }
        catch (_: Exception) { Toast.makeText(this, "No voice recognition service is available on this device.", Toast.LENGTH_LONG).show() }
    }

    @Deprecated("Deprecated in Android API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == VOICE_REQUEST && resultCode == RESULT_OK) {
            val spoken = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            showAppResults(spoken)
        }
    }

    private fun showAppResults(query: String) {
        val term = query.trim()
        if (term.isEmpty()) {
            Toast.makeText(this, "Say or enter an app name first.", Toast.LENGTH_SHORT).show()
            return
        }
        val matches = apps.filter { it.first.contains(term, true) }
        AlertDialog.Builder(this).setTitle("Search results: $term")
            .setItems(matches.map { it.first }.toTypedArray()) { _, which ->
                DragonAppSecurity.launch(this, matches[which].second)
            }
            .setNegativeButton("CLOSE", null)
            .show()
        if (matches.isEmpty()) Toast.makeText(this, "No matching installed apps found.", Toast.LENGTH_LONG).show()
    }

    private fun setPin() {
        val input = EditText(this).apply {
            hint = "Choose a 4–8 digit PIN"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
            setSingleLine(true)
        }
        AlertDialog.Builder(this).setTitle("Parental PIN").setView(input)
            .setNegativeButton("CANCEL", null)
            .setPositiveButton("SAVE") { _, _ ->
                val pin = input.text.toString()
                if (pin.length in 4..8 && pin.all { it.isDigit() }) {
                    prefs.edit().putString("pin", pin).apply()
                    Toast.makeText(this, "PIN saved on this device.", Toast.LENGTH_SHORT).show()
                } else Toast.makeText(this, "PIN must contain 4–8 digits.", Toast.LENGTH_LONG).show()
            }.show()
    }

    private fun chooseLockedApps() {
        if (prefs.getString("pin", null).isNullOrBlank()) {
            Toast.makeText(this, "Set a parental PIN first.", Toast.LENGTH_LONG).show()
            return
        }
        val labels = apps.map { it.first }.toTypedArray()
        val packages = apps.map { it.second }
        val locked = prefs.getStringSet("locked_apps", emptySet())?.toMutableSet() ?: mutableSetOf()
        val checked = BooleanArray(packages.size) { locked.contains(packages[it]) }
        AlertDialog.Builder(this).setTitle("Select apps to lock")
            .setMultiChoiceItems(labels, checked) { _, which, isChecked ->
                if (isChecked) locked.add(packages[which]) else locked.remove(packages[which])
            }
            .setNegativeButton("CANCEL", null)
            .setPositiveButton("SAVE") { _, _ ->
                prefs.edit().putStringSet("locked_apps", locked).apply()
                Toast.makeText(this, "App lock choices saved.", Toast.LENGTH_SHORT).show()
            }.show()
    }

    companion object { private const val VOICE_REQUEST = 7412 }
}

class DragonScreensaverActivity : ComponentActivity() {
    private val handler = android.os.Handler(android.os.Looper.getMainLooper())
    private lateinit var clock: TextView
    private val tick = object : Runnable {
        override fun run() {
            if (::clock.isInitialized) {
                val showDate = getSharedPreferences("dragon_features", MODE_PRIVATE).getBoolean("screensaver_show_date", true)
                clock.text = DateFormat.getTimeInstance(DateFormat.SHORT).format(Date()) +
                    if (showDate) "\n" + DateFormat.getDateInstance(DateFormat.FULL).format(Date()) else ""
                handler.postDelayed(this, 1000L)
            }
        }
    }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.decorView.systemUiVisibility = (android.view.View.SYSTEM_UI_FLAG_FULLSCREEN
            or android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY)
        clock = TextView(this).apply {
            textSize = 34f; gravity = Gravity.CENTER; setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xFF080D19.toInt())
            isFocusable = true
            setOnClickListener { finish() }
            setOnKeyListener { _, keyCode, event ->
                if (event.action == android.view.KeyEvent.ACTION_DOWN &&
                    keyCode != android.view.KeyEvent.KEYCODE_UNKNOWN) { finish(); true } else false
            }
        }
        setContentView(clock)
        tick.run()
    }
    override fun onDestroy() { handler.removeCallbacks(tick); super.onDestroy() }
}

object DragonAppSecurity {
    fun launch(context: android.content.Context, packageName: String) {
        val kids = context.getSharedPreferences("dragon_kids", 0)
        if ((DragonProfiles.active(context).isKidsProfile || kids.getBoolean("enabled", false)) &&
            kids.getStringSet("allowed_apps", emptySet())?.contains(packageName) != true) {
            Toast.makeText(context, "This app is not allowed in Kids Mode.", Toast.LENGTH_LONG).show()
            return
        }
        val isKidsMode = DragonProfiles.active(context).isKidsProfile || kids.getBoolean("enabled", false)
        if (isKidsMode && !DragonKidsTimeLimits.canLaunch(context)) return
        val prefs = context.getSharedPreferences("dragon_features", 0)
        val locked = prefs.getStringSet("locked_apps", emptySet())?.contains(packageName) == true
        val pin = prefs.getString("pin", null)
        val launch = {
            context.packageManager.getLaunchIntentForPackage(packageName)?.let { intent ->
                DragonActivityLog.record(context, packageName)
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(intent)
            }
        }
        if (!locked || pin.isNullOrBlank()) { launch(); return }
        val input = EditText(context).apply {
            hint = "Enter parental PIN"
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD
            setSingleLine(true)
        }
        AlertDialog.Builder(context).setTitle("App locked").setView(input)
            .setNegativeButton("CANCEL", null)
            .setPositiveButton("UNLOCK") { _, _ ->
                if (input.text.toString() == pin) launch()
                else Toast.makeText(context, "Incorrect PIN.", Toast.LENGTH_SHORT).show()
            }.show()
    }
}
