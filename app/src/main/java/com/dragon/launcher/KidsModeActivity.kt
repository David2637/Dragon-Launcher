package com.dragon.launcher

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import android.text.InputType
import java.util.Locale

class KidsModeActivity : ComponentActivity() {
    private val prefs by lazy { getSharedPreferences("dragon_kids", MODE_PRIVATE) }
    private val apps by lazy {
        val pm = packageManager
        val leanback = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        (pm.queryIntentActivities(leanback, 0) + pm.queryIntentActivities(launcher, 0))
            .distinctBy { it.activityInfo.packageName }
            .filter { it.activityInfo.packageName != packageName }
            .map { it.loadLabel(pm).toString() to it.activityInfo.packageName }
            .sortedBy { it.first.lowercase(Locale.getDefault()) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        showScreen()
    }

    private fun showScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 24, 32, 24)
            setBackgroundColor(0xFF080D19.toInt())
        }
        root.addView(TextView(this).apply {
            text = "DRAGON KIDS MODE"; textSize = 28f
            setTextColor(0xFFFFFFFF.toInt())
        })
        root.addView(TextView(this).apply {
            text = "Choose which installed apps children can open. A parent PIN is required to change or leave Kids Mode."
            textSize = 15f; setTextColor(0xFFBFC9D8.toInt()); setPadding(0, 8, 0, 14)
        })
        val isKidsProfile = DragonProfiles.active(this).isKidsProfile
        val enabled = isKidsProfile || prefs.getBoolean("enabled", false)
        root.addView(TextView(this).apply {
            text = if (enabled) "STATUS: KIDS MODE ON" else "STATUS: KIDS MODE OFF"
            textSize = 18f; setTextColor(0xFF42B7D8.toInt()); setPadding(0, 8, 0, 12)
        })
        val pinButton = Button(this).apply {
            text = if (prefs.getString("pin", null).isNullOrBlank()) "SET PARENT PIN" else "CHANGE PARENT PIN"
            isFocusable = true; setOnClickListener { setParentPin() }
        }
        root.addView(pinButton, LinearLayout.LayoutParams(-1, -2))
        val allowedButton = Button(this).apply {
            text = "CHOOSE ALLOWED APPS"
            isFocusable = true; isEnabled = !prefs.getString("pin", null).isNullOrBlank()
            setOnClickListener { chooseAllowedApps() }
        }
        root.addView(allowedButton, LinearLayout.LayoutParams(-1, -2))
        root.addView(Button(this).apply {
            text = "KIDS TIME LIMITS & BEDTIME"
            isFocusable = true
            isEnabled = !prefs.getString("pin", null).isNullOrBlank()
            setOnClickListener { verifyParentPin { startActivity(Intent(this@KidsModeActivity, KidsTimeLimitsActivity::class.java)) } }
        }, LinearLayout.LayoutParams(-1, -2))
        root.addView(Button(this).apply {
            text = if (isKidsProfile) "KIDS MODE IS INCLUDED IN THIS PROFILE" else if (enabled) "TURN KIDS MODE OFF" else "TURN KIDS MODE ON"
            isFocusable = true
            isEnabled = !isKidsProfile && !prefs.getString("pin", null).isNullOrBlank()
            setOnClickListener {
                if (enabled) verifyParentPin { prefs.edit().putBoolean("enabled", false).apply(); showScreen() }
                else if (prefs.getStringSet("allowed_apps", emptySet()).isNullOrEmpty()) Toast.makeText(this@KidsModeActivity, "Choose at least one allowed app first.", Toast.LENGTH_LONG).show()
                else verifyParentPin { prefs.edit().putBoolean("enabled", true).apply(); showScreen() }
            }
        }, LinearLayout.LayoutParams(-1, -2))
        root.addView(Button(this).apply {
            text = "KIDS APP REQUESTS"; isFocusable = true
            setOnClickListener { startActivity(Intent(this@KidsModeActivity, KidsAppRequestsActivity::class.java)) }
        }, LinearLayout.LayoutParams(-1, -2))
        root.addView(Button(this).apply {
            text = "PARENT DASHBOARD"; isFocusable = true
            setOnClickListener { startActivity(Intent(this@KidsModeActivity, DragonParentDashboardActivity::class.java)) }
        }, LinearLayout.LayoutParams(-1, -2))
        root.addView(Button(this).apply {
            text = "FAMILY CALENDAR"; isFocusable = true
            setOnClickListener { startActivity(Intent(this@KidsModeActivity, DragonFamilyCalendarActivity::class.java)) }
        }, LinearLayout.LayoutParams(-1, -2))
        root.addView(Button(this).apply {
            text = "KIDS SAFE SEARCH"; isFocusable = true
            setOnClickListener { startActivity(Intent(this@KidsModeActivity, KidsSafeSearchActivity::class.java)) }
        }, LinearLayout.LayoutParams(-1, -2))
        root.addView(Button(this).apply {
            text = "PARENT: SWITCH PROFILE"; isFocusable = true
            setOnClickListener { verifyParentPin { startActivity(Intent(this@KidsModeActivity, ProfileManagerActivity::class.java)) } }
        }, LinearLayout.LayoutParams(-1, -2))
        root.addView(TextView(this).apply {
            text = "Note: Kids Mode filters Dragon Launcher and blocks apps opened through Dragon's launch controls. Fire OS system menus, other launchers and apps opened outside Dragon may still be accessible."
            textSize = 12f; setTextColor(0xFF9AA8BA.toInt()); setPadding(0, 14, 0, 14)
        })
        root.addView(Button(this).apply { text = "BACK TO DRAGON"; isFocusable = true; setOnClickListener { finish() } })
        setContentView(root)
    }

    private fun setParentPin() {
        val input = EditText(this).apply {
            hint = "New 4–8 digit parent PIN"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            setSingleLine(true)
        }
        val existing = prefs.getString("pin", null)
        if (existing.isNullOrBlank()) {
            showPinEntry(input)
        } else verifyParentPin { showPinEntry(input) }
    }

    private fun showPinEntry(input: EditText) {
        AlertDialog.Builder(this).setTitle("Set parent PIN").setView(input)
            .setNegativeButton("CANCEL", null)
            .setPositiveButton("SAVE") { _, _ ->
                val pin = input.text.toString()
                if (pin.length in 4..8 && pin.all(Char::isDigit)) {
                    prefs.edit().putString("pin", pin).apply()
                    Toast.makeText(this, "Parent PIN saved.", Toast.LENGTH_SHORT).show()
                    showScreen()
                } else Toast.makeText(this, "PIN must be 4–8 digits.", Toast.LENGTH_LONG).show()
            }.show()
    }

    private fun verifyParentPin(onSuccess: () -> Unit) {
        val input = EditText(this).apply {
            hint = "Parent PIN"
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            setSingleLine(true)
        }
        AlertDialog.Builder(this).setTitle("Parent verification").setView(input)
            .setNegativeButton("CANCEL", null)
            .setPositiveButton("CONTINUE") { _, _ ->
                if (input.text.toString() == prefs.getString("pin", null)) onSuccess()
                else Toast.makeText(this, "Incorrect parent PIN.", Toast.LENGTH_SHORT).show()
            }.show()
    }

    private fun chooseAllowedApps() {
        verifyParentPin {
            val packages = apps.map { it.second }
            val labels = apps.map { it.first }.toTypedArray()
            val allowed = prefs.getStringSet("allowed_apps", emptySet())?.toMutableSet() ?: mutableSetOf()
            val checked = BooleanArray(packages.size) { allowed.contains(packages[it]) }
            AlertDialog.Builder(this).setTitle("Apps children can use")
                .setMultiChoiceItems(labels, checked) { _, which, selected ->
                    if (selected) allowed.add(packages[which]) else allowed.remove(packages[which])
                }
                .setNegativeButton("CANCEL", null)
                .setPositiveButton("SAVE") { _, _ ->
                    if (allowed.isEmpty()) Toast.makeText(this, "Select at least one allowed app.", Toast.LENGTH_LONG).show()
                    else {
                        prefs.edit().putStringSet("allowed_apps", allowed).apply()
                        Toast.makeText(this, "Kids Mode app list saved.", Toast.LENGTH_SHORT).show()
                    }
                }.show()
        }
    }
}
