package com.dragon.launcher

import android.app.Activity
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class DragonGameCentreActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("dragon_game_centre", MODE_PRIVATE) }
    private val kidsPrefs by lazy { getSharedPreferences("dragon_kids", MODE_PRIVATE) }

    private data class Game(val label: String, val packageName: String)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        render()
    }

    private fun installedGames(): List<Game> {
        val pm = packageManager
        val leanback = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        val standard = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val kidsMode = DragonProfiles.active(this).isKidsProfile || kidsPrefs.getBoolean("enabled", false)
        val allowed = kidsPrefs.getStringSet("allowed_apps", emptySet()) ?: emptySet()
        return (pm.queryIntentActivities(leanback, 0) + pm.queryIntentActivities(standard, 0))
            .distinctBy { it.activityInfo.packageName }
            .filter { info ->
                val pkg = info.activityInfo.packageName
                if (pkg == packageName || (kidsMode && !allowed.contains(pkg))) return@filter false
                val appInfo = info.activityInfo.applicationInfo
                val isGame = Build.VERSION.SDK_INT >= 26 &&
                    appInfo.category == ApplicationInfo.CATEGORY_GAME
                isGame
            }
            .map { Game(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
            .sortedBy { it.label.lowercase() }
    }

    private fun render() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(36, 24, 36, 24)
            setBackgroundColor(0xFF080D19.toInt())
        }
        val title = TextView(this).apply {
            text = "DRAGON GAME CENTRE"
            textSize = 27f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, 8)
        }
        root.addView(title)
        root.addView(TextView(this).apply {
            text = "Your Fire TV games in one place. Select a game to launch it, or add it to your favourites."
            textSize = 14f
            setTextColor(0xFFB9C6D8.toInt())
            setPadding(0, 0, 0, 18)
        })
        val games = installedGames()
        val favourites = prefs.getStringSet("favourites", emptySet()) ?: emptySet()
        val favGames = games.filter { favourites.contains(it.packageName) }
        if (favGames.isNotEmpty()) {
            section(root, "FAVOURITE GAMES")
            favGames.forEach { addGameRow(root, it, true) }
        }
        section(root, "INSTALLED GAMES")
        if (games.isEmpty()) {
            root.addView(TextView(this).apply {
                text = "No games were detected. Install a game that is listed by Android as a game, then reopen Dragon Game Centre."
                textSize = 16f
                setTextColor(0xFFE0E6F0.toInt())
                setPadding(0, 12, 0, 24)
            })
        } else {
            games.forEach { addGameRow(root, it, favourites.contains(it.packageName)) }
        }
        root.addView(Button(this).apply {
            text = "REFRESH GAME LIBRARY"
            isFocusable = true
            setOnClickListener { render() }
        })
        root.addView(Button(this).apply {
            text = "BACK TO DRAGON HOME"
            isFocusable = true
            setOnClickListener { finish() }
        })
        val scroll = ScrollView(this).apply { isFillViewport = true; addView(root) }
        setContentView(scroll)
    }

    private fun section(root: LinearLayout, label: String) {
        root.addView(TextView(this).apply {
            text = label
            textSize = 16f
            setTextColor(0xFF42B7D8.toInt())
            setPadding(0, 14, 0, 8)
        })
    }

    private fun addGameRow(root: LinearLayout, game: Game, favourite: Boolean) {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 5, 0, 5)
        }
        row.addView(TextView(this).apply {
            text = game.label
            textSize = 17f
            setTextColor(0xFFFFFFFF.toInt())
            isFocusable = false
        }, LinearLayout.LayoutParams(0, 58, 1f))
        row.addView(Button(this).apply {
            text = "PLAY"
            isFocusable = true
            setOnClickListener { DragonAppSecurity.launch(this@DragonGameCentreActivity, game.packageName) }
        })
        row.addView(Button(this).apply {
            text = if (favourite) "★" else "☆"
            contentDescription = if (favourite) "Remove favourite" else "Add favourite"
            isFocusable = true
            setOnClickListener {
                val updated = (prefs.getStringSet("favourites", emptySet()) ?: emptySet()).toMutableSet()
                if (!updated.add(game.packageName)) updated.remove(game.packageName)
                prefs.edit().putStringSet("favourites", updated).apply()
                render()
            }
        })
        root.addView(row)
    }
}
