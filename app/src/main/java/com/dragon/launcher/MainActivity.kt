package com.dragon.launcher

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Night = Color(0xFF080D19)
private val Panel = Color(0xFF182338)
private val Accent = Color(0xFF42B7D8)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { DragonHome() }
    }
}

data class LaunchableApp(val label: String, val packageName: String)

@Composable
fun DragonHome() {
    val context = LocalContext.current
    val apps = remember {
        val pm = context.packageManager
        val tvIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        val standardIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        (pm.queryIntentActivities(tvIntent, 0) + pm.queryIntentActivities(standardIntent, 0))
            .distinctBy { it.activityInfo.packageName }
            .filter { it.activityInfo.packageName != context.packageName }
            .map { LaunchableApp(it.loadLabel(pm).toString(), it.activityInfo.packageName) }
            .sortedBy { it.label.lowercase() }
    }
    MaterialTheme {
        Surface(Modifier.fillMaxSize(), color = Night) {
            Column(Modifier.fillMaxSize().padding(horizontal = 42.dp, vertical = 28.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("DRAGON", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black)
                    Text("  TV", color = Accent, fontSize = 25.sp, fontWeight = FontWeight.Light)
                    Spacer(Modifier.weight(1f))
                    Button(onClick = { context.startActivity(Intent(context, TvActivity::class.java)) }) { Text("OPEN DRAGON TV", fontSize = 13.sp) }
                    Spacer(Modifier.width(10.dp))
                    Button(onClick = {
                        val installed = apps.firstOrNull { it.label.contains("MovieBox", ignoreCase = true) }
                        val launchIntent = installed?.let { context.packageManager.getLaunchIntentForPackage(it.packageName) }
                        if (launchIntent != null) context.startActivity(launchIntent)
                        else context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.movieboxpro.app/apk")))
                    }) { Text("MOVIEBOX PRO", fontSize = 13.sp) }
                }
                Spacer(Modifier.height(24.dp))
                Box(Modifier.fillMaxWidth().weight(0.9f).clip(RoundedCornerShape(22.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF173B59), Color(0xFF182338), Color(0xFF3A2146))))
                    .padding(30.dp), contentAlignment = Alignment.BottomStart) {
                    Column {
                        Text("YOUR ENTERTAINMENT, YOUR WAY", color = Accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text("Welcome to Dragon", color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                        Text("Your apps and entertainment in one place.", color = Color.LightGray, fontSize = 16.sp)
                    }
                }
                Spacer(Modifier.height(20.dp))
                Text("YOUR APPS", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(10.dp))
                if (apps.isEmpty()) Text("No launchable apps were found.", color = Color.LightGray)
                else LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(vertical = 8.dp)) {
                    items(apps, key = { it.packageName }) { app ->
                        AppTile(app) {
                            context.packageManager.getLaunchIntentForPackage(app.packageName)?.let(context::startActivity)
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("Use the Fire TV remote to move between apps and press Select to open.", color = Color.Gray, fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))
                Text("MovieBox Pro: opens the installed app, or its official APK page if it is not installed. Download and install it there; it will then appear under Your Apps.", color = Color.LightGray, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun AppTile(app: LaunchableApp, onClick: () -> Unit) {
    val focused = remember { mutableStateOf(false) }
    Box(Modifier.width(150.dp).height(92.dp).clip(RoundedCornerShape(14.dp))
        .background(if (focused.value) Accent else Panel)
        .onFocusChanged { focused.value = it.isFocused }
        .clickable(onClick = onClick)
        .focusable()
        .padding(12.dp), contentAlignment = Alignment.Center) {
        Text(app.label, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
    }
}
