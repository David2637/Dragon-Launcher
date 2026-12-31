package com.dragon.launcher

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity

class SetupActivity : ComponentActivity() {
    private lateinit var root: LinearLayout
    private var step = 0
    private var profileName = "Main Profile"
    private var selectedTheme = "midnight"
    private var tourSlide = 0
    private val tourHandler = Handler(Looper.getMainLooper())
    private val tourSlides = listOf(
        "YOUR ENTERTAINMENT, TOGETHER" to "Open Dragon TV and MovieBox Pro from one simple home screen.",
        "PICK UP WHERE YOU LEFT OFF" to "Keep a personal Continue Watching list for each profile.",
        "YOUR APPS, YOUR WAY" to "Browse installed apps, use the built-in browser and manage downloaded APK files.",
        "DISCOVER MORE" to "Explore Dragon App Store shortcuts and search for apps available on your device.",
        "MAKE IT YOURS" to "Use voice search where supported, choose themes, create profiles and explore Dragon Features.",
        "MADE FOR YOUR REMOTE" to "Navigate Dragon Launcher from your Fire TV remote. Some Home-button features depend on Fire OS support."
    )
    private val tourAdvance = object : Runnable {
        override fun run() {
            if (step == 1) {
                tourSlide = (tourSlide + 1) % tourSlides.size
                renderTourSlide()
                tourHandler.postDelayed(this, 4200)
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(52, 30, 52, 26)
            setBackgroundColor(0xFF080D19.toInt())
        }
        setContentView(root)
        render()
    }

    private fun render() {
        root.removeAllViews()
        root.addView(TextView(this).apply {
            text = "DRAGON"; textSize = 32f; setTextColor(0xFFFFFFFF.toInt())
            setTypeface(null, android.graphics.Typeface.BOLD)
        })
        root.addView(TextView(this).apply {
            text = "LAUNCHER SETUP  •  STEP ${step + 1} OF 5"
            textSize = 13f; setTextColor(0xFF42B7D8.toInt()); setPadding(0, 8, 0, 20)
        })
        when (step) {
            0 -> welcomePage()
            1 -> featureTourPage()
            2 -> profilePage()
            3 -> themePage()
            else -> finishPage()
        }
    }

    private fun heading(title: String, description: String) {
        root.addView(TextView(this).apply {
            text = title; textSize = 27f; setTextColor(0xFFFFFFFF.toInt())
            setTypeface(null, android.graphics.Typeface.BOLD); setPadding(0, 0, 0, 8)
        })
        root.addView(TextView(this).apply {
            text = description; textSize = 16f; setTextColor(0xFFCAD4E2.toInt())
            setPadding(0, 0, 0, 20)
        })
    }

    private fun button(label: String, action: () -> Unit) {
        root.addView(Button(this).apply {
            text = label; isFocusable = true; textSize = 15f
            setOnClickListener { action() }
        }, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 9 })
    }

    private fun welcomePage() {
        heading("Welcome to Dragon Launcher", "Let's get your Fire TV ready. This quick setup helps you choose a profile, pick a look and find the optional launcher settings.")
        button("WATCH INTRO") { step = 1; tourSlide = 0; render() }
        button("SKIP SETUP") { completeSetup() }
    }


    private fun featureTourPage() {
        heading("Discover Dragon Launcher", "Here is a quick animated tour of what you can do.")
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(26, 22, 26, 22)
            setBackgroundColor(0xFF172B45.toInt())
        }
        val title = TextView(this).apply {
            textSize = 25f
            setTextColor(0xFF42B7D8.toInt())
            setTypeface(null, android.graphics.Typeface.BOLD)
            gravity = Gravity.CENTER
        }
        val description = TextView(this).apply {
            textSize = 18f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 14, 0, 0)
        }
        panel.addView(title, LinearLayout.LayoutParams(-1, -2))
        panel.addView(description, LinearLayout.LayoutParams(-1, -2))
        root.addView(panel, LinearLayout.LayoutParams(-1, 0, 1f).apply { bottomMargin = 16 })
        val slide = tourSlides[tourSlide]
        title.text = slide.first
        description.text = slide.second
        panel.alpha = 0f
        panel.translationY = 24f
        panel.animate().alpha(1f).translationY(0f).setDuration(650).start()
        button("SKIP INTRO") { tourHandler.removeCallbacks(tourAdvance); step = 2; render() }
        button("CONTINUE TO SETUP") { tourHandler.removeCallbacks(tourAdvance); step = 2; render() }
        tourHandler.removeCallbacks(tourAdvance)
        tourHandler.postDelayed(tourAdvance, 4200)
    }

    private fun renderTourSlide() {
        if (step == 1) render()
    }

    override fun onPause() {
        tourHandler.removeCallbacks(tourAdvance)
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        if (step == 1) tourHandler.postDelayed(tourAdvance, 4200)
    }

    private fun profilePage() {
        heading("Who's watching?", "Create the first profile for your household. You can add or change profiles later.")
        val input = EditText(this).apply {
            hint = "Profile name"; setSingleLine(true); setText(profileName)
            setTextColor(0xFFFFFFFF.toInt()); setHintTextColor(0xFF9EABBD.toInt())
        }
        root.addView(input, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 18 })
        button("CONTINUE") {
            profileName = input.text.toString().trim().ifBlank { "Main Profile" }
            step = 2; render()
        }
        button("BACK") { step = 1; render() }
    }

    private fun themePage() {
        heading("Choose your Dragon look", "You can change the theme any time from Dragon Features.")
        listOf("midnight" to "MIDNIGHT", "blue" to "OCEAN BLUE", "red" to "DRAGON RED", "purple" to "PURPLE").forEach { (key, label) ->
            button((if (selectedTheme == key) "✓  " else "") + label) {
                selectedTheme = key
                render()
            }
        }
        button("CONTINUE") { step = 3; render() }
        button("BACK") { step = 2; render() }
    }

    private fun finishPage() {
        heading("One last optional setting", "Fire OS may let Dragon appear when you press Home by enabling its accessibility service. This is optional and availability varies by Fire TV model and Fire OS version.")
        button("OPEN ACCESSIBILITY SETTINGS") {
            try { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
            catch (_: Exception) { Toast.makeText(this, "Open Fire TV Settings → Accessibility manually.", Toast.LENGTH_LONG).show() }
        }
        button("FINISH SETUP") { completeSetup() }
        button("BACK") { step = 2; render() }
    }

    private fun completeSetup() {
        getSharedPreferences("dragon_setup", MODE_PRIVATE).edit().putBoolean("completed", true).apply()
        getSharedPreferences("dragon_features", MODE_PRIVATE).edit().putString("theme", selectedTheme).apply()
        val profiles = DragonProfiles.all(this)
        if (profiles.size == 1 && profiles[0].id == "default" && profiles[0].name == "Main Profile") {
            DragonProfiles.save(this, listOf(DragonProfile("default", profileName)))
        }
        DragonProfiles.setActive(this, DragonProfiles.all(this).first().id)
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }
}
