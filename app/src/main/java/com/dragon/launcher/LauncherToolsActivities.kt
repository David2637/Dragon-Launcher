package com.dragon.launcher

import android.app.Activity
import android.app.DownloadManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.DocumentsContract
import android.view.Gravity
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.WebChromeClient
import android.webkit.DownloadListener
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity

private fun tvButton(label: String, action: () -> Unit): Button =
    Button(DragonToolsContext.activity).apply { text = label; isFocusable = true; setOnClickListener { action() } }

private object DragonToolsContext { lateinit var activity: Activity }

class BrowserActivity : ComponentActivity() {
    private lateinit var browser: WebView
    private lateinit var address: EditText

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        DragonToolsContext.activity = this
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(20, 12, 20, 8); setBackgroundColor(0xFF080D19.toInt()) }
        val bar = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        address = EditText(this).apply {
            hint = "Enter website or search"
            setSingleLine(true)
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFFBBBBBB.toInt())
            setSelectAllOnFocus(true)
            setText("https://www.google.com")
        }
        bar.addView(address, LinearLayout.LayoutParams(0, 58, 1f))
        bar.addView(Button(this).apply { text = "GO"; setOnClickListener { loadAddress() } })
        bar.addView(Button(this).apply { text = "BACK"; setOnClickListener { if (browser.canGoBack()) browser.goBack() } })
        bar.addView(Button(this).apply { text = "HOME"; setOnClickListener { browser.loadUrl("https://www.google.com") } })
        bar.addView(Button(this).apply { text = "DOWNLOADS"; setOnClickListener { openDownloads() } })
        root.addView(bar)
        browser = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadsImagesAutomatically = true
            settings.useWideViewPort = true
            settings.loadWithOverviewMode = true
            webChromeClient = WebChromeClient()
            setDownloadListener(DownloadListener { url, userAgent, contentDisposition, mimeType, _ ->
                queueDownload(url, userAgent, contentDisposition, mimeType)
            })
            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView, url: String) { address.setText(url) }
            }
        }
        root.addView(browser, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))
        setContentView(root)
        browser.loadUrl("https://www.google.com")
    }

    private fun queueDownload(url: String, userAgent: String?, contentDisposition: String?, mimeType: String?) {
        try {
            val filename = URLUtil.guessFileName(url, contentDisposition, mimeType)
                .replace(Regex("[^A-Za-z0-9._() -]"), "_")
                .take(120)
                .ifBlank { "download" }
            val request = DownloadManager.Request(Uri.parse(url)).apply {
                setTitle(filename)
                setDescription("Downloading with Dragon Browser")
                setMimeType(mimeType ?: "application/octet-stream")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, filename)
                setAllowedOverMetered(true)
                setAllowedOverRoaming(false)
                val cookies = CookieManager.getInstance().getCookie(url)
                if (!cookies.isNullOrBlank()) addRequestHeader("Cookie", cookies)
                if (!userAgent.isNullOrBlank()) addRequestHeader("User-Agent", userAgent)
                addRequestHeader("Accept", "*/*")
            }
            val manager = getSystemService(DOWNLOAD_SERVICE) as DownloadManager
            manager.enqueue(request)
            Toast.makeText(this, "Download started: $filename", Toast.LENGTH_LONG).show()
        } catch (_: Exception) {
            Toast.makeText(this, "Could not start this download.", Toast.LENGTH_LONG).show()
        }
    }

    private fun openDownloads() {
        try {
            startActivity(Intent(DownloadManager.ACTION_VIEW_DOWNLOADS))
        } catch (_: Exception) {
            Toast.makeText(this, "Open the Fire TV Downloads folder to find saved files.", Toast.LENGTH_LONG).show()
        }
    }

    private fun loadAddress() {
        var value = address.text.toString().trim()
        if (value.isEmpty()) return
        if (!value.contains("://")) {
            value = if (value.contains(".") && !value.contains(" ")) "https://$value"
                    else "https://www.google.com/search?q=" + Uri.encode(value)
        }
        browser.loadUrl(value)
    }

    override fun onDestroy() {
        if (::browser.isInitialized) browser.destroy()
        super.onDestroy()
    }
}

class FileManagerActivity : ComponentActivity() {
    private lateinit var status: TextView
    private val openApk = 4102

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 28, 48, 28)
            setBackgroundColor(0xFF080D19.toInt())
        }
        root.addView(TextView(this).apply {
            text = "DRAGON FILE MANAGER"
            textSize = 28f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
        })
        root.addView(TextView(this).apply {
            text = "Browse files on your Fire TV and choose an APK to install. Android will ask you to confirm installation."
            textSize = 17f
            setTextColor(0xFFCCCCCC.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 20, 0, 20)
        })
        root.addView(Button(this).apply {
            text = "BROWSE FILES / INSTALL APK"
            isFocusable = true
            setOnClickListener {
                val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "*/*"
                    putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("application/vnd.android.package-archive", "application/octet-stream"))
                }
                startActivityForResult(intent, openApk)
            }
        })
        status = TextView(this).apply {
            text = "Select an APK file. For other file types, use the Fire TV file browser."
            textSize = 14f
            setTextColor(0xFF42B7D8.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 0)
        }
        root.addView(status)
        setContentView(root)
    }

    @Deprecated("Deprecated in Android API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != openApk || resultCode != RESULT_OK) return
        val uri = data?.data ?: return
        status.text = "Opening APK installer…"
        val install = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/vnd.android.package-archive")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            startActivity(install)
        } catch (_: Exception) {
            status.text = "No package installer is available on this device."
            Toast.makeText(this, "Could not open the APK installer", Toast.LENGTH_LONG).show()
        }
    }
}

class AppStoreActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(48, 24, 48, 24)
            setBackgroundColor(0xFF080D19.toInt())
        }
        root.addView(TextView(this).apply {
            text = "DRAGON APP STORE"
            textSize = 30f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
        })
        root.addView(TextView(this).apply {
            text = "Search Google Play for apps. If Google Play is available, its official listing opens there. Fire TV devices without Google Play can use the web listing, but Play Store installation may not be supported."
            textSize = 16f
            setTextColor(0xFFCCCCCC.toInt())
            gravity = Gravity.CENTER
            setPadding(0, 18, 0, 18)
        })
        val search = EditText(this).apply {
            hint = "Search apps"
            setSingleLine(true)
            textSize = 18f
            setTextColor(0xFFFFFFFF.toInt())
            setHintTextColor(0xFFBBBBBB.toInt())
            isFocusable = true
        }
        root.addView(search, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, 60))
        root.addView(Button(this).apply {
            text = "SEARCH GOOGLE PLAY"
            isFocusable = true
            setOnClickListener { openPlaySearch(search.text.toString()) }
        })
        listOf("YouTube", "Netflix", "Spotify", "Disney+", "Google Chrome").forEach { app ->
            root.addView(Button(this).apply {
                text = "Find $app"
                isFocusable = true
                setOnClickListener { openPlaySearch(app) }
            })
        }
        setContentView(root)
    }

    private fun openPlaySearch(query: String) {
        val term = query.trim()
        if (term.isEmpty()) return
        val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://search?q=" + Uri.encode(term)))
        val web = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/search?q=" + Uri.encode(term) + "&c=apps"))
        try {
            startActivity(market)
        } catch (_: Exception) {
            startActivity(web)
        }
    }
}
