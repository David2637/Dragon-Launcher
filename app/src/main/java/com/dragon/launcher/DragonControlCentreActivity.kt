package com.dragon.launcher

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.BatteryManager
import android.os.Build
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity

class DragonControlCentreActivity : ComponentActivity() {
    private lateinit var root: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(42, 24, 42, 24)
            setBackgroundColor(0xFF080D19.toInt())
        }
        setContentView(root)
        render()
    }

    private fun render() {
        root.removeAllViews()
        root.addView(TextView(this).apply {
            text = "DRAGON CONTROL CENTRE"
            textSize = 28f
            setTextColor(0xFFFFFFFF.toInt())
            setTypeface(null, android.graphics.Typeface.BOLD)
        })
        root.addView(TextView(this).apply {
            text = "Quick access to your Fire TV device settings"
            textSize = 15f
            setTextColor(0xFF42B7D8.toInt())
            setPadding(0, 6, 0, 16)
        })

        val battery = getSystemService(BATTERY_SERVICE) as BatteryManager
        val level = battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        val device = "${Build.MANUFACTURER} ${Build.MODEL}".trim()
        root.addView(TextView(this).apply {
            text = "$device   •   Battery: ${if (level in 0..100) "$level%" else "Not reported"}"
            textSize = 14f
            setTextColor(0xFFCAD4E2.toInt())
            setPadding(0, 0, 0, 16)
        })

        val actions = listOf(
            "WI-FI & NETWORK" to Settings.ACTION_WIFI_SETTINGS,
            "BLUETOOTH" to Settings.ACTION_BLUETOOTH_SETTINGS,
            "DISPLAY & SCREEN" to Settings.ACTION_DISPLAY_SETTINGS,
            "SOUND & AUDIO" to Settings.ACTION_SOUND_SETTINGS,
            "APPS & PERMISSIONS" to Settings.ACTION_APPLICATION_SETTINGS,
            "STORAGE" to Settings.ACTION_INTERNAL_STORAGE_SETTINGS,
            "ALL DEVICE SETTINGS" to Settings.ACTION_SETTINGS
        )
        actions.forEach { (label, action) ->
            val button = Button(this).apply {
                text = label
                isFocusable = true
                isFocusableInTouchMode = true
                textSize = 15f
                setOnClickListener { openSettings(action) }
            }
            root.addView(button, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 7 })
        }
        val appButton = Button(this).apply {
            text = "DRAGON LAUNCHER APP INFO"
            isFocusable = true
            setOnClickListener {
                openSettingsIntent(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.parse("package:$packageName")))
            }
        }
        root.addView(appButton, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 7 })
        val back = Button(this).apply {
            text = "BACK TO DRAGON"
            isFocusable = true
            setOnClickListener { finish() }
        }
        root.addView(back, LinearLayout.LayoutParams(-1, -2))
    }

    private fun openSettings(action: String) {
        openSettingsIntent(Intent(action))
    }

    private fun openSettingsIntent(intent: Intent) {
        try {
            if (intent.resolveActivity(packageManager) != null) startActivity(intent)
            else Toast.makeText(this, "This settings page is not available on this Fire TV.", Toast.LENGTH_LONG).show()
        } catch (_: Exception) {
            Toast.makeText(this, "Fire OS does not allow this settings page to open here.", Toast.LENGTH_LONG).show()
        }
    }
}
