package com.dragon.launcher

import android.app.AlertDialog
import android.os.Bundle
import android.content.Intent
import android.view.Gravity
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class DragonProfile(val id: String, val name: String, val isKidsProfile: Boolean = false)

object DragonProfiles {
    private const val PREFS = "dragon_profiles"
    private const val KEY_LIST = "profiles"
    private const val KEY_ACTIVE = "active_profile"

    fun all(context: android.content.Context): MutableList<DragonProfile> {
        val prefs = context.getSharedPreferences(PREFS, 0)
        val result = mutableListOf<DragonProfile>()
        try {
            val array = JSONArray(prefs.getString(KEY_LIST, "[]") ?: "[]")
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val id = obj.optString("id")
                val name = obj.optString("name")
                if (id.isNotBlank() && name.isNotBlank()) result.add(DragonProfile(id, name, obj.optBoolean("kids", false)))
            }
        } catch (_: Exception) { }
        if (result.isEmpty()) {
            result.add(DragonProfile("default", "Main Profile"))
            save(context, result)
        }
        return result
    }

    fun active(context: android.content.Context): DragonProfile {
        val profiles = all(context)
        val activeId = context.getSharedPreferences(PREFS, 0).getString(KEY_ACTIVE, null)
        return profiles.firstOrNull { it.id == activeId } ?: profiles.first().also { setActive(context, it.id) }
    }

    fun setActive(context: android.content.Context, id: String) {
        context.getSharedPreferences(PREFS, 0).edit().putString(KEY_ACTIVE, id).apply()
    }

    fun save(context: android.content.Context, profiles: List<DragonProfile>) {
        val array = JSONArray()
        profiles.forEach { array.put(JSONObject().put("id", it.id).put("name", it.name).put("kids", it.isKidsProfile)) }
        context.getSharedPreferences(PREFS, 0).edit().putString(KEY_LIST, array.toString()).apply()
    }

    fun newProfile(name: String, kids: Boolean = false) = DragonProfile(UUID.randomUUID().toString(), name, kids)
}

class ProfileManagerActivity : ComponentActivity() {
    private lateinit var list: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 22, 32, 22)
            setBackgroundColor(0xFF080D19.toInt())
        }
        root.addView(TextView(this).apply {
            text = "WHO'S WATCHING?"; textSize = 28f; setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER_VERTICAL
        })
        root.addView(TextView(this).apply {
            text = "Each profile has its own Continue Watching list. Choose a profile or create one for someone else."
            textSize = 15f; setTextColor(0xFFBFC9D8.toInt()); setPadding(0, 8, 0, 16)
        })
        root.addView(Button(this).apply {
            text = "＋ ADD PROFILE"; isFocusable = true
            setOnClickListener { showNameDialog(null, false) }
        })
        root.addView(Button(this).apply { text = "＋ ADD KIDS PROFILE"; isFocusable = true; setOnClickListener { createKidsProfile() } })
        list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(0, 16, 0, 0) }
        root.addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(Button(this).apply { text = "BACK TO DRAGON"; setOnClickListener { finish() } })
        setContentView(root)
        render()
    }

    private fun render() {
        list.removeAllViews()
        val profiles = DragonProfiles.all(this)
        val active = DragonProfiles.active(this)
        profiles.forEach { item ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(14, 10, 8, 10)
                setBackgroundColor(if (item.id == active.id) 0xFF173B59.toInt() else 0xFF182338.toInt())
            }
            card.addView(TextView(this).apply {
                text = item.name + (if (item.isKidsProfile) "  • KIDS" else "") + (if (item.id == active.id) "  ✓ ACTIVE" else "")
                textSize = 18f; setTextColor(0xFFFFFFFF.toInt()); setPadding(8, 8, 8, 8)
            }, LinearLayout.LayoutParams(0, -2, 1f))
            card.addView(Button(this).apply {
                text = if (item.id == active.id) "ACTIVE" else "USE"
                isEnabled = item.id != active.id
                setOnClickListener {
                    if (active.isKidsProfile) verifyParentPin { activateProfile(item) }
                    else activateProfile(item)
                }
            })
            card.addView(Button(this).apply {
                text = "EDIT"
                setOnClickListener { showNameDialog(item, item.isKidsProfile) }
            })
            card.addView(Button(this).apply {
                text = "DELETE"
                isEnabled = profiles.size > 1
                setOnClickListener { confirmDelete(item) }
            })
            list.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = 10 })
        }
    }

    private fun showNameDialog(item: DragonProfile?, kids: Boolean) {
        val input = EditText(this).apply {
            hint = "Profile name"; setSingleLine(true)
            if (item != null) setText(item.name)
        }
        AlertDialog.Builder(this).setTitle(if (item == null) "Create profile" else "Rename profile")
            .setView(input).setNegativeButton("CANCEL", null)
            .setPositiveButton(if (item == null) "CREATE" else "SAVE") { _, _ ->
                val name = input.text.toString().trim()
                if (name.isBlank()) {
                    Toast.makeText(this, "Enter a profile name.", Toast.LENGTH_SHORT).show()
                } else {
                    val profiles = DragonProfiles.all(this)
                    if (item == null) {
                        val created = DragonProfiles.newProfile(name, kids)
                        profiles.add(created)
                        DragonProfiles.save(this, profiles)
                        DragonProfiles.setActive(this, created.id)
                    } else {
                        val index = profiles.indexOfFirst { it.id == item.id }
                        if (index >= 0) profiles[index] = item.copy(name = name, isKidsProfile = kids)
                        DragonProfiles.save(this, profiles)
                    }
                    render()
                }
            }.show()
    }

    private fun createKidsProfile() {
        val profiles = DragonProfiles.all(this)
        if (profiles.any { it.isKidsProfile }) { Toast.makeText(this, "A Kids profile already exists.", Toast.LENGTH_LONG).show(); return }
        val kids = DragonProfiles.newProfile("Kids", true)
        profiles.add(kids)
        DragonProfiles.save(this, profiles)
        DragonProfiles.setActive(this, kids.id)
        getSharedPreferences("dragon_kids", MODE_PRIVATE).edit().putBoolean("enabled", true).apply()
        startActivity(Intent(this, KidsModeActivity::class.java))
        render()
    }

    private fun activateProfile(profile: DragonProfile) {
        DragonProfiles.setActive(this, profile.id)
        getSharedPreferences("dragon_kids", MODE_PRIVATE).edit().putBoolean("enabled", profile.isKidsProfile).apply()
        Toast.makeText(this, "Switched to " + profile.name, Toast.LENGTH_SHORT).show()
        if (profile.isKidsProfile) startActivity(Intent(this, KidsModeActivity::class.java))
        render()
    }

    private fun verifyParentPin(onSuccess: () -> Unit) {
        val input = EditText(this).apply { hint = "Parent PIN"; inputType = android.text.InputType.TYPE_CLASS_NUMBER or android.text.InputType.TYPE_NUMBER_VARIATION_PASSWORD; setSingleLine(true) }
        val pin = getSharedPreferences("dragon_kids", MODE_PRIVATE).getString("pin", null)
        if (pin.isNullOrBlank()) { Toast.makeText(this, "Set a parent PIN in Kids Mode first.", Toast.LENGTH_LONG).show(); startActivity(Intent(this, KidsModeActivity::class.java)); return }
        AlertDialog.Builder(this).setTitle("Parent verification").setView(input).setNegativeButton("CANCEL", null)
            .setPositiveButton("CONTINUE") { _, _ -> if (input.text.toString() == pin) onSuccess() else Toast.makeText(this, "Incorrect parent PIN.", Toast.LENGTH_SHORT).show() }.show()
    }

    private fun confirmDelete(item: DragonProfile) {
        AlertDialog.Builder(this).setTitle("Delete ${item.name}?")
            .setMessage("This removes the profile from Dragon Launcher. Its saved Continue Watching data is not automatically deleted.")
            .setNegativeButton("CANCEL", null)
            .setPositiveButton("DELETE") { _, _ ->
                val activeId = DragonProfiles.active(this).id
                val profiles = DragonProfiles.all(this).filterNot { it.id == item.id }
                DragonProfiles.save(this, profiles)
                if (activeId == item.id) DragonProfiles.setActive(this, profiles.first().id)
                render()
            }.show()
    }
}
