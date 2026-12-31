package com.dragon.launcher

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.webkit.SafeBrowsingResponse
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import android.graphics.Color
import android.view.inputmethod.EditorInfo
import android.view.KeyEvent

class KidsSafeSearchActivity : ComponentActivity() {
    private lateinit var browser: WebView
    private lateinit var search: EditText

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(18, 14, 18, 14)
            setBackgroundColor(0xFF080D19.toInt())
        }
        root.addView(TextView(this).apply {
            text = "DRAGON KIDS SAFE SEARCH"
            textSize = 25f; setTextColor(Color.WHITE)
        })
        root.addView(TextView(this).apply {
            text = "Google SafeSearch is switched on for searches opened here. It cannot guarantee that every page or link is suitable."
            textSize = 13f; setTextColor(0xFFBFC9D8.toInt()); setPadding(0, 6, 0, 10)
        })
        val controls = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        search = EditText(this).apply {
            hint = "Search the web safely"; setSingleLine(true)
            imeOptions = EditorInfo.IME_ACTION_SEARCH
            setTextColor(Color.WHITE); setHintTextColor(0xFF9AA8BA.toInt())
            setOnEditorActionListener { _, action, event ->
                if (action == EditorInfo.IME_ACTION_SEARCH || (event?.keyCode == KeyEvent.KEYCODE_ENTER)) { runSearch(); true } else false
            }
        }
        controls.addView(search, LinearLayout.LayoutParams(0, 56, 1f))
        controls.addView(Button(this).apply { text = "SEARCH"; isFocusable = true; setOnClickListener { runSearch() } })
        root.addView(controls)
        browser = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            if (android.os.Build.VERSION.SDK_INT >= 26) settings.safeBrowsingEnabled = true
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun onSafeBrowsingHit(view: WebView, request: android.webkit.WebResourceRequest, threatType: Int, callback: SafeBrowsingResponse) {
                    callback.backToSafety(true)
                    Toast.makeText(this@KidsSafeSearchActivity, "Dragon blocked a page flagged by Safe Browsing.", Toast.LENGTH_LONG).show()
                }
            }
        }
        root.addView(browser, LinearLayout.LayoutParams(-1, 0, 1f))
        val footer = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        footer.addView(Button(this).apply { text = "BACK"; setOnClickListener { if (browser.canGoBack()) browser.goBack() else finish() } })
        footer.addView(Button(this).apply { text = "HOME"; setOnClickListener { browser.loadUrl("https://www.google.com/?safe=active") } })
        root.addView(footer)
        setContentView(root)
        browser.loadUrl("https://www.google.com/?safe=active")
    }

    private fun runSearch() {
        val term = search.text.toString().trim()
        if (term.isEmpty()) { Toast.makeText(this, "Type something to search for.", Toast.LENGTH_SHORT).show(); return }
        browser.loadUrl("https://www.google.com/search?safe=active&q=" + android.net.Uri.encode(term))
    }

    override fun onDestroy() {
        if (::browser.isInitialized) browser.destroy()
        super.onDestroy()
    }
}
