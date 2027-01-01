package ir.behnamghafari.mysite

import android.app.Activity
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.PackageInstaller
import android.graphics.Color
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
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
import org.json.JSONObject
import java.io.File
import java.io.FileInputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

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
        window.decorView.systemUiVisibility = android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
            android.view.View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        if (!prefs.getBoolean("configured", false) && BuildConfig.DEFAULT_SITE_URL.isNotBlank()) {
            selectedIcon = BuildConfig.DEFAULT_ICON_ID
            prefs.edit()
                .putString("app_title", BuildConfig.DEFAULT_APP_NAME)
                .putString("url", BuildConfig.DEFAULT_SITE_URL)
                .putString("icon", selectedIcon)
                .putBoolean("configured", true)
                .apply()
        }
        selectedIcon = prefs.getString("icon", BuildConfig.DEFAULT_ICON_ID) ?: BuildConfig.DEFAULT_ICON_ID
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

        val buildStatus = TextView(this).apply {
            text = "با تأیید، APK اختصاصی با نام، آدرس و آیکون انتخابی ساخته می‌شود."
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(Color.DKGRAY)
        }
        layout.addView(buildStatus, params())

        val buildButton = Button(this).apply {
            text = "تأیید و ساخت برنامه"
            isAllCaps = false
            setOnClickListener {
                val title = appName.text.toString().trim()
                val address = url.text.toString().trim()
                if (title.isBlank()) {
                    appName.error = "نام برنامه را وارد کن"
                    return@setOnClickListener
                }
                if (!address.matches(Regex("^https://[^\\s]+$"))) {
                    url.error = "آدرس معتبر HTTPS وارد کن"
                    return@setOnClickListener
                }
                requestCustomBuild(title, address, selectedIcon, buildStatus, this)
            }
        }
        layout.addView(buildButton, params())
        setContentView(scroll)
    }


    private fun requestCustomBuild(
        name: String,
        siteUrl: String,
        iconId: String,
        statusView: TextView,
        buildButton: Button
    ) {
        val apiBase = BuildConfig.BUILDER_API_URL.trimEnd('/')
        if (apiBase.isBlank()) {
            Toast.makeText(this, "سرویس ساخت هنوز راه‌اندازی نشده است.", Toast.LENGTH_LONG).show()
            return
        }
        buildButton.isEnabled = false
        statusView.text = "در حال ارسال درخواست ساخت..."
        Thread {
            try {
                val payload = JSONObject()
                    .put("name", name)
                    .put("url", siteUrl)
                    .put("icon", iconId)
                val create = URL("$apiBase/api/build").openConnection() as HttpURLConnection
                create.requestMethod = "POST"
                create.connectTimeout = 20000
                create.readTimeout = 30000
                create.doOutput = true
                create.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                create.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
                val createCode = create.responseCode
                val createStream = if (createCode in 200..299) create.inputStream else create.errorStream
                val createJson = createStream.bufferedReader().use { JSONObject(it.readText()) }
                create.disconnect()
                if (createCode !in 200..299) {
                    throw IOException(createJson.optString("error", "ارسال درخواست ناموفق بود."))
                }
                val buildId = createJson.getString("buildId")
                var downloadUrl: String? = null

                for (attempt in 1..120) {
                    Thread.sleep(5000)
                    val poll = URL("$apiBase/api/build/$buildId").openConnection() as HttpURLConnection
                    poll.connectTimeout = 15000
                    poll.readTimeout = 20000
                    val pollCode = poll.responseCode
                    val pollStream = if (pollCode in 200..299) poll.inputStream else poll.errorStream
                    val pollJson = pollStream.bufferedReader().use { JSONObject(it.readText()) }
                    poll.disconnect()
                    if (pollCode !in 200..299) {
                        throw IOException(pollJson.optString("error", "بررسی وضعیت ساخت ناموفق بود."))
                    }
                    if (pollJson.optString("status") == "failed") {
                        throw IOException(pollJson.optString("error", "ساخت APK ناموفق بود."))
                    }
                    if (pollJson.optString("status") == "complete") {
                        downloadUrl = pollJson.optString("downloadUrl").takeIf { it.isNotBlank() }
                        break
                    }
                    runOnUiThread { statusView.text = "در حال ساخت APK... ($attempt از ۱۲۰)" }
                }

                val finalUrl = downloadUrl ?: throw IOException("ساخت APK بیش از حد طول کشید.")
                runOnUiThread { statusView.text = "ساخت تمام شد؛ در حال دریافت فایل..." }
                val apkFile = File(cacheDir, "custom-$buildId.apk")
                URL(finalUrl).openStream().use { input ->
                    apkFile.outputStream().use { output -> input.copyTo(output) }
                }
                if (apkFile.length() < 100_000) throw IOException("فایل APK دریافتی معتبر نیست.")
                runOnUiThread { statusView.text = "APK آماده شد؛ پنجره نصب اندروید باز می‌شود." }
                installApk(apkFile)
            } catch (error: Exception) {
                runOnUiThread {
                    val message = error.message ?: "خطای نامشخص"
                    statusView.text = "ساخت ناموفق بود: $message"
                    Toast.makeText(this, "ساخت برنامه ناموفق بود.", Toast.LENGTH_LONG).show()
                }
            } finally {
                runOnUiThread { buildButton.isEnabled = true }
            }
        }.start()
    }

    private fun installApk(apkFile: File) {
        val installer = packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        val sessionId = installer.createSession(params)
        installer.openSession(sessionId).use { session ->
            FileInputStream(apkFile).use { input ->
                session.openWrite("base.apk", 0, apkFile.length()).use { output ->
                    input.copyTo(output)
                    session.fsync(output)
                }
            }
            val callback = Intent("ir.behnamghafari.mysite.INSTALL_STATUS").setPackage(packageName)
            val pending = PendingIntent.getBroadcast(
                this,
                sessionId,
                callback,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            session.commit(pending.intentSender)
        }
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
        val toolbar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(12, 4, 12, 4)
        }
        toolbar.addView(TextView(this).apply {
            text = prefs.getString("app_title", "وب‌ساز")
            textSize = 18f
            setTextColor(Color.BLACK)
            gravity = Gravity.CENTER_VERTICAL
        }, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
        root.addView(toolbar, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ))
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
            text = prefs.getString("app_title", "وب‌ساز")
            textSize = 24f
            gravity = Gravity.CENTER
            setTextColor(Color.BLACK)
        }, params())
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
        if (current?.canGoBack() == true) current.goBack() else super.onBackPressed()
    }
}
