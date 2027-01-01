package ir.behnamghafari.mysite

import android.app.Activity
import android.os.Bundle
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.view.Gravity
import android.view.ViewGroup
import android.graphics.Color

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("site_config", Context.MODE_PRIVATE) }
    private var webView: WebView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (prefs.getBoolean("configured", false)) openSite() else setup()
    }

    private fun setup() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 24, 28, 24)
            setBackgroundColor(Color.WHITE)
        }
        layout.addView(TextView(this).apply {
            text = "راه‌اندازی سایت"; textSize = 24f; gravity = Gravity.CENTER
            setTextColor(Color.BLACK)
        }, params())
        val url = EditText(this).apply {
            hint = "آدرس سایت (https://example.com)"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI
        }
        val title = EditText(this).apply { hint = "نام نمایشی برنامه" }
        layout.addView(url, params())
        layout.addView(title, params())
        layout.addView(Button(this).apply {
            text = "ذخیره و ورود"
            setOnClickListener {
                val address = url.text.toString().trim()
                val name = title.text.toString().trim()
                if (!address.startsWith("https://") || name.isBlank()) {
                    Toast.makeText(this@MainActivity, "آدرس HTTPS و نام برنامه را وارد کنید", Toast.LENGTH_LONG).show()
                } else {
                    prefs.edit().putString("url", address).putString("title", name).putBoolean("configured", true).apply()
                    openSite()
                }
            }
        }, params())
        setContentView(layout)
    }

    private fun openSite() {
        if (!online()) { offline(); return }
        webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            CookieManager.getInstance().setAcceptCookie(true)
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun onReceivedError(view: WebView, request: android.webkit.WebResourceRequest, error: android.webkit.WebResourceError) {
                    if (request.isForMainFrame) offline()
                }
            }
            loadUrl(prefs.getString("url", "https://example.com")!!)
        }
        setContentView(webView)
    }

    private fun offline() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
            setPadding(24, 24, 24, 24); setBackgroundColor(Color.WHITE)
        }
        layout.addView(TextView(this).apply {
            text = "اتصال اینترنت برقرار نیست"; textSize = 20f
            gravity = Gravity.CENTER; setTextColor(Color.DKGRAY)
        }, params())
        layout.addView(Button(this).apply {
            text = "تلاش مجدد"
            setOnClickListener { if (online()) openSite() else Toast.makeText(this@MainActivity, "اینترنت در دسترس نیست", Toast.LENGTH_SHORT).show() }
        }, params())
        setContentView(layout)
    }

    private fun online(): Boolean {
        val cm = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun params() = LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = 18 }

    @Deprecated("Deprecated in Android")
    override fun onBackPressed() {
        val current = webView
        if (current?.canGoBack() == true) current.goBack() else super.onBackPressed()
    }
}
