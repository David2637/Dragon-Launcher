package com.dragon.launcher

import android.app.AlertDialog
import android.content.Intent
import android.graphics.BitmapFactory
import android.widget.EditText
import android.widget.Toast
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.KeyEvent as AndroidKeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!getSharedPreferences("dragon_setup", MODE_PRIVATE).getBoolean("completed", false)) {
            startActivity(Intent(this, SetupActivity::class.java))
            finish()
            return
        }
        if (!intent.getBooleanExtra("skip_startup_animation", false) &&
            getSharedPreferences("dragon_features", MODE_PRIVATE).getBoolean("startup_animation", true)) {
            startActivity(Intent(this, DragonStartupActivity::class.java))
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        if (!isFinishing && getSharedPreferences("dragon_setup", MODE_PRIVATE).getBoolean("completed", false)) {
            setContent { DragonHome() }
        }
    }
}

data class LaunchableApp(val label: String, val packageName: String)

@Composable
fun DragonHome() {
    val context = LocalContext.current
    val kidsPrefs = remember { context.getSharedPreferences("dragon_kids", 0) }
    val kidsModeEnabled = remember { DragonProfiles.active(context).isKidsProfile || kidsPrefs.getBoolean("enabled", false) }
    val kidsAllowedApps = remember { kidsPrefs.getStringSet("allowed_apps", emptySet())?.toSet() ?: emptySet() }
    val activeProfile = remember { DragonProfiles.active(context) }
    val profileTheme = remember { context.getSharedPreferences("dragon_profile_themes", 0).getString(activeProfile.id, "") ?: "" }
    val selectedTheme = remember { if (profileTheme.isNotBlank()) profileTheme else context.getSharedPreferences("dragon_features", 0).getString("theme", "midnight") ?: "midnight" }
    val homeLayoutPrefs = remember { context.getSharedPreferences("dragon_home_layout", 0) }
    val customWallpaper = remember {
        val saved = context.getSharedPreferences("dragon_features", 0).getString("custom_wallpaper_uri", null)
        try {
            if (saved.isNullOrBlank()) null else context.contentResolver.openInputStream(Uri.parse(saved))?.use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
        } catch (_: Exception) { null }
    }
    val homeNight = when (selectedTheme) {
        "red" -> Color(0xFF19090D)
        "blue" -> Color(0xFF071725)
        "purple" -> Color(0xFF140D20)
        else -> Color(0xFF080D19)
    }
    val homePanel = when (selectedTheme) {
        "red" -> Color(0xFF38202A)
        "blue" -> Color(0xFF12334A)
        "purple" -> Color(0xFF30203F)
        else -> Color(0xFF182338)
    }
    val homeAccent = when (selectedTheme) {
        "red" -> Color(0xFFFF5964)
        "blue" -> Color(0xFF42B7D8)
        "purple" -> Color(0xFFC18BFF)
        else -> Color(0xFF42B7D8)
    }
    val prefs = remember { context.getSharedPreferences("remote_button_mappings", 0) }
    val mappings = remember {
        mutableStateMapOf<String, Int>().apply {
            listOf("HOME", "DRAGON TV", "MOVIEBOX PRO").forEach { action ->
                val stored = prefs.getInt(action, -1)
                if (stored >= 0) put(action, stored)
            }
        }
    }
    var settingsOpen by remember { mutableStateOf(false) }
    var captureAction by remember { mutableStateOf<String?>(null) }
    var recentPackages by remember {
        mutableStateOf(context.getSharedPreferences("dragon_recent_apps", 0).getString("packages", "")?.split("|")?.filter { it.isNotBlank() } ?: emptyList())
    }
    val apps = remember {
        val pm = context.packageManager
        val tvIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        val standardIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        (pm.queryIntentActivities(tvIntent, 0) + pm.queryIntentActivities(standardIntent, 0))
            .distinctBy { it.activityInfo.packageName }
            .filter { it.activityInfo.packageName != context.packageName && (!kidsModeEnabled || kidsAllowedApps.contains(it.activityInfo.packageName)) }
            .map { LaunchableApp(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
            .sortedBy { it.label.lowercase() }
    }

    val recentApps = recentPackages.mapNotNull { packageName -> apps.firstOrNull { it.packageName == packageName } }

    fun rememberRecentApp(packageName: String) {
        val updated = (listOf(packageName) + recentPackages.filterNot { it == packageName }).take(8)
        recentPackages = updated
        context.getSharedPreferences("dragon_recent_apps", 0).edit().putString("packages", updated.joinToString("|")).apply()
    }

    fun openDefaultLauncherSettings() {
        val settingsIntent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            if (settingsIntent.resolveActivity(context.packageManager) != null) {
                context.startActivity(settingsIntent)
            } else {
                context.startActivity(Intent.createChooser(homeIntent, "Enable Dragon Home Override"))
            }
        } catch (_: Exception) {
            try {
                context.startActivity(Intent.createChooser(homeIntent, "Choose your default launcher"))
            } catch (_: Exception) {
                settingsOpen = true
            }
        }
    }

    fun openAction(action: String) {
        when (action) {
            "HOME" -> settingsOpen = false
            "DRAGON TV" -> context.startActivity(Intent(context, TvActivity::class.java))
            "MOVIEBOX PRO" -> {
                val installed = apps.firstOrNull { it.label.contains("MovieBox", ignoreCase = true) }
                val launchIntent = installed?.let { context.packageManager.getLaunchIntentForPackage(it.packageName) }
                if (launchIntent != null) {
                    rememberRecentApp(installed!!.packageName)
                    context.startActivity(launchIntent)
                } else context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.movieboxpro.app/apk")))
            }
        }
    }

    MaterialTheme {
        Surface(Modifier.fillMaxSize(), color = homeNight) {
            Column(
                Modifier.fillMaxSize().padding(horizontal = 42.dp, vertical = 28.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("DRAGON", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
                    Text("  TV", color = homeAccent, fontSize = 25.sp, fontWeight = FontWeight.Light)
                    Spacer(Modifier.weight(1f))
                    if (kidsModeEnabled) {
                        Button(onClick = { context.startActivity(Intent(context, KidsAppRequestsActivity::class.java)) }) { Text("REQUEST APP", fontSize = 13.sp) }
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = { context.startActivity(Intent(context, KidsSafeSearchActivity::class.java)) }) { Text("SAFE SEARCH", fontSize = 13.sp) }
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = { context.startActivity(Intent(context, DragonFamilyCalendarActivity::class.java)) }) { Text("FAMILY CALENDAR", fontSize = 13.sp) }
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = { context.startActivity(Intent(context, KidsModeActivity::class.java)) }) { Text("PARENT CONTROLS", fontSize = 13.sp) }
                    } else {
                        Button(onClick = { settingsOpen = !settingsOpen; captureAction = null }) {
                            Text(if (settingsOpen) "BACK TO HOME" else "REMOTE SETTINGS", fontSize = 13.sp)
                        }
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = { context.startActivity(Intent(context, ProfileManagerActivity::class.java)) }) { Text("PROFILES", fontSize = 13.sp) }
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = { context.startActivity(Intent(context, TvActivity::class.java)) }) { Text("DRAGON TV", fontSize = 13.sp) }
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = { openAction("MOVIEBOX PRO") }) { Text("MOVIEBOX PRO", fontSize = 13.sp) }
                    }
                }

                if (!kidsModeEnabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(onClick = { context.startActivity(Intent(context, BrowserActivity::class.java)) }) { Text("INTERNET BROWSER") }
                        Button(onClick = { context.startActivity(Intent(context, FileManagerActivity::class.java)) }) { Text("FILE MANAGER / APKs") }
                        Button(onClick = { context.startActivity(Intent(context, AppStoreActivity::class.java)) }) { Text("DRAGON APP STORE") }
                        Button(onClick = { context.startActivity(Intent(context, ContinueWatchingActivity::class.java)) }) { Text("CONTINUE WATCHING") }
                        Button(onClick = { context.startActivity(Intent(context, DragonFeatureCenterActivity::class.java)) }) { Text("DRAGON FEATURES") }
                        Button(onClick = { context.startActivity(Intent(context, DragonExtrasActivity::class.java)) }) { Text("DRAGON STUDIO") }
                        Button(onClick = { context.startActivity(Intent(context, DragonControlCentreActivity::class.java)) }) { Text("CONTROL CENTRE") }
                        Button(onClick = { context.startActivity(Intent(context, KidsModeActivity::class.java)) }) { Text("KIDS MODE") }
                        Button(onClick = { context.startActivity(Intent(context, DragonGameCentreActivity::class.java)) }) { Text("GAME CENTRE") }
                    }
                }

                if (settingsOpen) {
                    Spacer(Modifier.height(24.dp))
                    Text("FIRE TV REMOTE SETTINGS", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text("Choose an action, then press the remote button you want to assign to it.", color = Color.LightGray, fontSize = 15.sp)
                    Spacer(Modifier.height(14.dp))
                    Text("DEFAULT LAUNCHER", color = homeAccent, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("Enable “Dragon Launcher Home Override” in Accessibility settings. This uses the same accessibility-based approach used by third-party Fire TV launchers: when Amazon Home appears, Dragon Launcher opens over it. Fire OS versions differ, and some may block or reset the service.", color = Color.LightGray, fontSize = 13.sp)
                    Spacer(Modifier.height(8.dp))
                    Button(onClick = { openDefaultLauncherSettings() }) { Text("OPEN ACCESSIBILITY SETTINGS") }
                    Spacer(Modifier.height(18.dp))
                    listOf("HOME", "DRAGON TV", "MOVIEBOX PRO").forEach { action ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(action, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                                Text(mappings[action]?.let { "Assigned: ${AndroidKeyEvent.keyCodeToString(it)}" } ?: "Not assigned",
                                    color = Color.LightGray, fontSize = 12.sp)
                            }
                            Button(onClick = { captureAction = action }) {
                                Text(if (captureAction == action) "PRESS A BUTTON…" else "ASSIGN BUTTON")
                            }
                            Spacer(Modifier.width(8.dp))
                            Button(onClick = {
                                mappings.remove(action)
                                prefs.edit().remove(action).apply()
                                if (captureAction == action) captureAction = null
                            }) { Text("CLEAR") }
                        }
                    }
                    if (captureAction != null) {
                        Spacer(Modifier.height(12.dp))
                        Text("Waiting for a remote button for ${captureAction}. Press Back to cancel.", color = homeAccent, fontSize = 14.sp)
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Mappings work only while Dragon Launcher is open or in the foreground. Fire OS does not allow ordinary apps to remap every dedicated shortcut or system button globally.", color = Color.Gray, fontSize = 12.sp)
                } else {
                    Spacer(Modifier.height(24.dp))
                    if (homeLayoutPrefs.getBoolean("show_banner", true)) {
                        Box(Modifier.fillMaxWidth().weight(0.9f).clip(RoundedCornerShape(22.dp))
                            .background(Brush.linearGradient(listOf(Color(0xFF173B59), Color(0xFF182338), Color(0xFF3A2146))))
                            .padding(30.dp), contentAlignment = Alignment.BottomStart) {
                            if (customWallpaper != null) {
                                Image(bitmap = customWallpaper, contentDescription = "Dragon custom wallpaper",
                                    modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                            }
                            Column {
                                Text("YOUR ENTERTAINMENT, YOUR WAY", color = homeAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(8.dp))
                                Text("Welcome to Dragon", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                                Text("Your apps and entertainment in one place.", color = Color.LightGray, fontSize = 16.sp)
                            }
                        }
                        Spacer(Modifier.height(20.dp))
                    }
                    Text("WELCOME, ${activeProfile.name.uppercase()}", color = homeAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    if (recentApps.isNotEmpty() && homeLayoutPrefs.getBoolean("show_recent", true)) {
                        Text("RECENTLY OPENED", color = homeAccent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 6.dp)) {
                            items(recentApps, key = { "recent-${it.packageName}" }) { app ->
                                AppTile(app, homePanel, homeAccent) {
                                    rememberRecentApp(app.packageName)
                                    DragonAppSecurity.launch(context, app.packageName)
                                }
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                    }
                    if (homeLayoutPrefs.getBoolean("show_apps", true)) {
                        Text("YOUR APPS", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        if (apps.isEmpty()) Text("No launchable apps were found.", color = Color.LightGray)
                        else LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
                            items(apps, key = { it.packageName }) { app ->
                                AppTile(app, homePanel, homeAccent) {
                                    rememberRecentApp(app.packageName)
                                    DragonAppSecurity.launch(context, app.packageName)
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    Text("Use the Fire TV remote to move between apps and press Select to open.", color = Color.Gray, fontSize = 12.sp)
                    Text("MovieBox Pro opens if installed, or its official APK page otherwise.", color = Color.LightGray, fontSize = 11.sp)
                }
            }
        }
    }
}

@Composable
private fun AppTile(app: LaunchableApp, panel: Color, accent: Color, onClick: () -> Unit) {
    val focused = remember { mutableStateOf(false) }
    Box(Modifier.width(150.dp).height(92.dp).clip(RoundedCornerShape(14.dp))
        .background(if (focused.value) accent else panel)
        .onFocusChanged { focused.value = it.isFocused }
        .clickable(onClick = onClick)
        .focusable()
        .padding(12.dp), contentAlignment = Alignment.Center) {
        Text(app.label, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}
