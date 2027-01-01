package ir.behnamghafari.mysite

import android.app.Activity
import android.app.AlertDialog
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ShortcutInfo
import android.content.pm.ShortcutManager
import android.graphics.Color
import android.graphics.drawable.Icon
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.os.Build
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.EditText
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private val prefs by lazy { getSharedPreferences("site_config", Context.MODE_PRIVATE) }
    private var webView: WebView? = null
    private var selectedIcon = "general"

    private data class IconOption(val id: String, val title: String, val alias: String, val drawable: Int)

    private val iconOptions by lazy {
        listOf(
            IconOption("general", "عمومی", "LauncherGeneral", R.drawable.ic_general),
            IconOption("shop", "فروشگاه", "LauncherShop", R.drawable.ic_shop),
            IconOption("cafe", "کافه و رستوران", "LauncherCafe", R.drawable.ic_cafe),
            IconOption("fashion", "پوشاک", "LauncherFashion", R.drawable.ic_fashion),
            IconOption("beauty", "زیبایی", "LauncherBeauty", R.drawable.ic_beauty),
            IconOption("medical", "پزشکی", "LauncherMedical", R.drawable.ic_medical),
            IconOption("home", "املاک و خانه", "LauncherHome", R.drawable.ic_home),
            IconOption("education", "آموزش", "LauncherEducation", R.drawable.ic_education),
            IconOption("auto", "خودرو", "LauncherAuto", R.drawable.ic_auto),
            IconOption("business", "شرکت و خدمات", "LauncherBusiness", R.drawable.ic_business),
            IconOption("tech", "فناوری", "LauncherTech", R.drawable.ic_tech),
            IconOption("travel", "سفر و گردشگری", "LauncherTravel", R.drawable.ic_travel),
            IconOption("sports", "ورزش", "LauncherSports", R.drawable.ic_sports)
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        window.statusBarColor = Color.WHITE
        window.navigationBarColor = Color.WHITE
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility =
            android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
                android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        selectedIcon = prefs.getString("icon", "general") ?: "general"
        applyLauncherIcon(selectedIcon)
        if (prefs.getBoolean("configured", false)) openSite() else setup()
    }

    private fun setup() {
        val scroll = ScrollView(this)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(28, 28, 28, 28)
            setBackgroundColor(Color.WHITE)
        }
        scroll.addView(layout)
        layout.addView(TextView(this).apply {
            text = "وب‌ساز"
            textSize = 28f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(25, 45, 80))
        }, params())
        layout.addView(TextView(this).apply {
            text = "نام و آدرس سایت خودت را وارد کن"
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(Color.DKGRAY)
        }, params())

        val appName = EditText(this).apply {
            hint = "نام کسب‌وکار یا برنامه"
            setSingleLine(true)
            setText(prefs.getString("app_title", ""))
        }
        layout.addView(appName, params())
        val url = EditText(this).apply {
            hint = "آدرس سایت (https://example.com)"
            inputType = android.text.InputType.TYPE_CLASS_TEXT or android.text.InputType.TYPE_TEXT_VARIATION_URI
            setSingleLine(true)
            setText(prefs.getString("url", ""))
        }
        layout.addView(url, params())
        layout.addView(TextView(this).apply {
            text = "آیکون متناسب با کسب‌وکارت را انتخاب کن"
            textSize = 17f
            gravity = Gravity.CENTER
            setTextColor(Color.DKGRAY)
        }, params())

        selectedIcon = prefs.getString("icon", "general") ?: "general"
        val grid = GridLayout(this).apply { columnCount = 2 }
        iconOptions.forEach { option ->
            val button = Button(this).apply {
                text = if (selectedIcon == option.id) "✓  " + option.title else option.title
                setCompoundDrawablesWithIntrinsicBounds(option.drawable, 0, 0, 0)
                isAllCaps = false
                setOnClickListener {
                    selectedIcon = option.id
                    for (i in 0 until grid.childCount) {
                        val child = grid.getChildAt(i) as Button
                        val item = iconOptions[i]
                        child.text = if (item.id == selectedIcon) "✓  " + item.title else item.title
                    }
                }
            }
            val lp = GridLayout.LayoutParams().apply {
                width = 0
                height = ViewGroup.LayoutParams.WRAP_CONTENT
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(4, 4, 4, 4)
            }
            grid.addView(button, lp)
        }
        layout.addView(grid, params())

        layout.addView(Button(this).apply {
            text = "ذخیره و ورود به سایت"
            setOnClickListener {
                val title = appName.text.toString().trim()
                val rawAddress = url.text.toString().trim()
                if (title.isBlank()) {
                    appName.error = "نام برنامه را وارد کن"
                    return@setOnClickListener
                }
                if (rawAddress.isBlank() || rawAddress.any { it.isWhitespace() }) {
                    url.error = "آدرس سایت را درست وارد کن"
                    return@setOnClickListener
                }
                val address = when {
                    rawAddress.startsWith("https://", ignoreCase = true) -> rawAddress
                    rawAddress.startsWith("http://", ignoreCase = true) -> rawAddress
                    else -> "https://$rawAddress"
                }
                val parsedAddress = android.net.Uri.parse(address)
                if (parsedAddress.host.isNullOrBlank()) {
                    url.error = "آدرس سایت معتبر نیست"
                    return@setOnClickListener
                }
                prefs.edit()
                    .putString("app_title", title)
                    .putString("url", address)
                    .putString("icon", selectedIcon)
                    .putBoolean("configured", true)
                    .apply()
                applyLauncherIcon(selectedIcon)
                createHomeScreenShortcut(title, selectedIcon)
                openSite()
            }
        }, params())
        layout.addView(Button(this).apply {
            text = "پاک کردن تنظیمات و شروع دوباره"
            setOnClickListener {
                prefs.edit().clear().apply()
                selectedIcon = "general"
                applyLauncherIcon(selectedIcon)
                setup()
            }
        }, params())
        setContentView(scroll)
    }

    private fun applyLauncherIcon(iconId: String) {
        val chosen = iconOptions.firstOrNull { it.id == iconId } ?: iconOptions.first()
        val flags = PackageManager.DONT_KILL_APP
        packageManager.setComponentEnabledSetting(
            ComponentName(this, packageName + "." + chosen.alias),
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            flags
        )
        iconOptions.filter { it.id != chosen.id }.forEach { option ->
            packageManager.setComponentEnabledSetting(
                ComponentName(this, packageName + "." + option.alias),
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                flags
            )
        }
    }

    private fun createHomeScreenShortcut(title: String, iconId: String) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val manager = getSystemService(ShortcutManager::class.java) ?: return
        if (!manager.isRequestPinShortcutSupported) {
            Toast.makeText(this, "این لانچر از افزودن میانبر پشتیبانی نمی‌کند", Toast.LENGTH_LONG).show()
            return
        }

        val option = iconOptions.firstOrNull { it.id == iconId } ?: iconOptions.first()
        val shortcut = ShortcutInfo.Builder(this, "customer_site_shortcut")
            .setShortLabel(title.take(10))
            .setLongLabel(title)
            .setIcon(Icon.createWithResource(this, option.drawable))
            .setIntent(
                Intent(this, MainActivity::class.java).apply {
                    action = Intent.ACTION_MAIN
                    addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                }
            )
            .build()

        val accepted = manager.requestPinShortcut(shortcut, null)
        if (accepted) {
            Toast.makeText(this, "درخواست افزودن میانبر ارسال شد؛ در صورت نمایش، آن را تأیید کن", Toast.LENGTH_LONG).show()
        } else {
            Toast.makeText(this, "امکان افزودن میانبر فراهم نشد", Toast.LENGTH_LONG).show()
        }
    }

    private fun openSite() {
        if (!online()) {
            offline()
            return
        }
        val address = prefs.getString("url", "").orEmpty()
        if (address.isBlank()) {
            setup()
            return
        }
        webView?.stopLoading()
        webView?.destroy()
        webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.loadsImagesAutomatically = true
            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
            webChromeClient = WebChromeClient()
            webViewClient = object : WebViewClient() {
                override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                    if (request.isForMainFrame) offline()
                }
            }
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
        }
        root.addView(webView!!, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        setContentView(root)
        webView?.loadUrl(address)
    }

    private fun offline() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(24, 24, 24, 24)
            setBackgroundColor(Color.WHITE)
        }
        layout.addView(TextView(this).apply {
            text = "اتصال اینترنت برقرار نیست"
            textSize = 18f
            gravity = Gravity.CENTER
            setTextColor(Color.DKGRAY)
        }, params())
        layout.addView(Button(this).apply {
            text = "تلاش مجدد"
            setOnClickListener {
                if (online()) openSite()
                else Toast.makeText(this@MainActivity, "اینترنت در دسترس نیست", Toast.LENGTH_SHORT).show()
            }
        }, params())
        setContentView(layout)
    }

    private fun online(): Boolean {
        val cm = getSystemService(CONNECTIVITY_SERVICE) as ConnectivityManager
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun params() = LinearLayout.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
    ).apply { bottomMargin = 14 }

    override fun onDestroy() {
        webView?.apply {
            stopLoading()
            destroy()
        }
        webView = null
        super.onDestroy()
    }

    @Deprecated("Deprecated in Android")
    override fun onBackPressed() {
        val current = webView
        if (current?.canGoBack() == true) {
            current.goBack()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("خروج از برنامه")
            .setMessage("آیا می‌خواهی از برنامه خارج شوی؟")
            .setNegativeButton("انصراف", null)
            .setPositiveButton("خروج") { _, _ -> finish() }
            .show()
    }
}
