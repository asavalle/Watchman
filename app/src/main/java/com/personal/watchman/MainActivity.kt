package com.personal.watchman

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.CountDownTimer
import android.os.Message
import android.view.Gravity
import android.view.View
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import java.util.Locale

class MainActivity : ComponentActivity() {

    private var sessionTimer: CountDownTimer? = null
    private var frictionTimer: CountDownTimer? = null
    private var initialHost: String? = null

    // Extract apps allowed to open login/OAuth windows from MDM
    private fun getInstantAllowPackages(): Set<String> {
        val rm = getSystemService(RESTRICTIONS_SERVICE) as android.content.RestrictionsManager
        val raw = rm.applicationRestrictions.getString("allowed_instant_packages")
            ?: "com.fpl.android,com.parkmobile.parkmobile,com.paybyphone,com.duosecurity.duomobile"
        return raw.split(",")
            .asSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    private fun getInstantAllowDomains(): Set<String> {
        val rm = getSystemService(RESTRICTIONS_SERVICE) as android.content.RestrictionsManager
        val raw = rm.applicationRestrictions.getString("allowed_instant_domains") ?: ""
        return raw.split(",")
            .asSequence()
            .map { it.trim().lowercase(Locale.ROOT) }
            .filter { it.isNotEmpty() }
            .toSet()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val uri: Uri? = intent?.data
        val host = uri?.host?.lowercase(Locale.ROOT)
        if ((uri == null) || host.isNullOrBlank()) {
            finish()
            return
        }
        initialHost = host
        val callerPackage = getCallerPackage()
        val isDomainAllowed = getInstantAllowDomains().any { domain ->
            (host == domain) || host.endsWith(".$domain")
        }

        when {
            (isDomainAllowed) || (callerPackage in getInstantAllowPackages()) -> launchLockedWebView(uri, callerPackage)
            else -> showFrictionScreen(uri, callerPackage ?: "unknown")
        }
    }



    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val uri = intent.data
        if (uri != null) {
            val scheme = uri.scheme?.lowercase(Locale.ROOT)
            if ((scheme != null) && (scheme != "http") && (scheme != "https")) {
                try {
                    val appIntent = Intent(Intent.ACTION_VIEW, uri)
                    startActivity(appIntent)
                } catch (_: Exception) {}
            }
        }
        finish()
    }

    private fun getCallerPackage(): String? {
        referrer?.host?.let { return it }
        @Suppress("DEPRECATION")
        val extraRef = intent?.getParcelableExtra<Uri>(Intent.EXTRA_REFERRER)
        return extraRef?.host ?: callingPackage
    }

    private fun showFrictionScreen(uri: Uri, sourceApp: String) {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(64, 64, 64, 64)
        }

        ViewCompat.setOnApplyWindowInsetsListener(layout) { _, insets ->
            val statusBarInsets = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            layout.setPadding(64, 64 + statusBarInsets.top, 64, 64)
            insets
        }

        val title = TextView(this).apply {
            text = getString(R.string.friction_title, uri.host ?: "", sourceApp.substringAfterLast('.'))
            textSize = 18f
            gravity = Gravity.CENTER
        }

        val countdownText = TextView(this).apply {
            textSize = 28f
            gravity = Gravity.CENTER
            setPadding(0, 48, 0, 48)
        }

        val openBtn = Button(this).apply {
            text = getString(R.string.btn_open_form)
            isEnabled = false
            setOnClickListener {
                LogStore.appendEntry(this@MainActivity, uri.host ?: "unknown", sourceApp)
                launchLockedWebView(uri, sourceApp)
            }
        }

        val cancelBtn = Button(this).apply {
            text = getString(R.string.btn_cancel_close)
            setOnClickListener { finish() }
        }

        layout.addView(title)
        layout.addView(countdownText)
        layout.addView(openBtn)
        layout.addView(cancelBtn)
        setContentView(layout)

        frictionTimer = object : CountDownTimer(60_000L, 1_000L) {
            override fun onTick(ms: Long) { countdownText.text = getString(R.string.seconds_format, ms / 1000) }
            override fun onFinish() {
                countdownText.text = getString(R.string.status_ready)
                openBtn.isEnabled = true
            }
        }.start()
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun launchLockedWebView(uri: Uri, callerPackage: String? = null) {
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(24, 16, 24, 16)
            setBackgroundColor(0xFFEEEEEE.toInt())
        }

        ViewCompat.setOnApplyWindowInsetsListener(root) { _, insets ->
            val statusBarInsets = insets.getInsets(WindowInsetsCompat.Type.statusBars())
            header.setPadding(24, 16 + statusBarInsets.top, 24, 16)
            insets
        }

        val timerLabel = TextView(this).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            textSize = 14f
            setOnLongClickListener {
                val request = androidx.work.OneTimeWorkRequestBuilder<DailySmsWorker>().build()
                androidx.work.WorkManager.getInstance(this@MainActivity).enqueue(request)
                Toast.makeText(this@MainActivity, "Test SMS Enqueued", Toast.LENGTH_SHORT).show()
                true
            }
        }

        val closeBtn = Button(this).apply {
            text = getString(R.string.btn_done_close)
            setOnClickListener { finish() }
        }

        header.addView(timerLabel)
        header.addView(closeBtn)

        val webView = WebView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT,
            )
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_YES
            }
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            @Suppress("DEPRECATION")
            settings.databaseEnabled = true
            settings.javaScriptCanOpenWindowsAutomatically = true
            settings.setSupportMultipleWindows(true)
            settings.mediaPlaybackRequiresUserGesture = false

            // Standard Chrome Mobile User-Agent so websites/WebAuthn don't reject embedded WebView
            settings.userAgentString =
                "Mozilla/5.0 (Linux; Android 15; Pixel 10 Pro) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

            CookieManager.getInstance().setAcceptCookie(true)
            CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)

            webChromeClient = object : WebChromeClient() {
                override fun onPermissionRequest(request: PermissionRequest?) {
                    request?.grant(request.resources)
                }

                override fun onCreateWindow(
                    view: WebView?,
                    isDialog: Boolean,
                    isUserGesture: Boolean,
                    resultMsg: Message?,
                ): Boolean {
                    val popupWebView = WebView(this@MainActivity).apply {
                        webViewClient = object : WebViewClient() {
                            override fun shouldOverrideUrlLoading(v: WebView?, req: WebResourceRequest?): Boolean {
                                req?.url?.let { popupUrl ->
                                    view?.loadUrl(popupUrl.toString())
                                }
                                return true
                            }
                        }
                    }
                    val transport = resultMsg?.obj as? WebView.WebViewTransport
                    transport?.webView = popupWebView
                    resultMsg?.sendToTarget()
                    return true
                }
            }

            webViewClient = object : WebViewClient() {
                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    CookieManager.getInstance().flush()
                }
                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val target = request?.url ?: return true
                    val scheme = target.scheme?.lowercase(Locale.ROOT)
                    val targetHost = target.host?.lowercase(Locale.ROOT)

                    // 1. Handle non-http/https custom app schemes & deep links (e.g., fpl://, intent://)
                    if ((scheme != null) && (scheme != "http") && (scheme != "https")) {
                        try {
                            val intent = Intent.parseUri(target.toString(), Intent.URI_INTENT_SCHEME)
                            startActivity(intent)
                            finish()
                            return true
                        } catch (_: Exception) {
                            try {
                                val fallbackIntent = Intent(Intent.ACTION_VIEW, target)
                                startActivity(fallbackIntent)
                                finish()
                                return true
                            } catch (_: Exception) {}
                        }
                    }

                    // 2. Allow automated redirects
                    if (request.isRedirect) return false

                    // 3. Instant-Allowed Apps (e.g., FPL, Duo, ParkMobile):
                    // Allow full navigation across OAuth/login subdomains to complete authentication
                    if ((callerPackage != null) && getInstantAllowPackages().contains(callerPackage)) {
                        return false
                    }

                    // 4. Instant-Allowed Domains:
                    if (getInstantAllowDomains().any { domain -> (targetHost != null) && ((targetHost == domain) || targetHost.endsWith(".$domain")) }) {
                        return false
                    }

                    // 5. Allow user clicks on the same root domain
                    val baseDomain = initialHost?.split(".")?.takeLast(2)?.joinToString(".")
                    if ((baseDomain != null) && (targetHost != null) && targetHost.endsWith(baseDomain)) return false

                    Toast.makeText(this@MainActivity, getString(R.string.toast_external_nav_blocked), Toast.LENGTH_SHORT).show()
                    return true
                }
            }
        }

        root.addView(header)
        root.addView(webView)
        setContentView(root)
        webView.loadUrl(uri.toString())

        sessionTimer = object : CountDownTimer(180_000L, 1_000L) {
            override fun onTick(ms: Long) { timerLabel.text = getString(R.string.session_timer_format, ms / 1000) }
            override fun onFinish() {
                Toast.makeText(this@MainActivity, getString(R.string.toast_session_timed_out), Toast.LENGTH_SHORT).show()
                finish()
            }
        }.start()
    }

    override fun onDestroy() {
        frictionTimer?.cancel()
        sessionTimer?.cancel()
        super.onDestroy()
    }
}
