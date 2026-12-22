package com.orubus.exsnap

import android.app.Activity
import android.graphics.Color
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.PopupMenu
import android.widget.TextView

/**
 * exsnap — Snapchat on your terms. THE WEBSITE IS THE ENDPOINT.
 *
 * The desktop web login portal (snapchat.com → "Log in to Snapchat") is the
 * door: exsnap rides it in a WebView with a desktop UA so the portal serves
 * the real web app instead of the store wall, then keeps you inside the web
 * chat (web.snapchat.com) and the Spotlight/reels surfaces.
 *
 * SCOPE, BY DESIGN AND BY CODE: snaps you received, chat, reels/Spotlight.
 * NOT a camera client — the manifest carries no capture permission and the
 * WebView denies every page-side capture request. A watching client.
 */
class MainActivity : Activity() {

    private lateinit var web: WebView
    private lateinit var banner: TextView

    /** Desktop UA — the worm lever: Snapchat's mobile browser path dead-ends
     *  at "get the app"; the desktop portal serves the login + web client. */
    private val desktopUa =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(Color.parseColor("#0F0F0F"))
        root.addView(buildTopBar(), LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        val holder = FrameLayout(this)
        web = WebView(this)
        holder.addView(web, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        root.addView(holder, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f))

        banner = TextView(this)
        banner.text = getString(R.string.offline_banner)
        banner.textSize = 12f
        banner.setTextColor(Color.parseColor("#F23F43"))
        banner.gravity = Gravity.CENTER
        banner.setPadding(0, dp(6), 0, dp(6))
        banner.visibility = View.GONE
        root.addView(banner, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))

        setContentView(root)
        configure()
        watchNetwork()
        web.loadUrl("https://www.snapchat.com/")
    }

    private fun buildTopBar(): View {
        val bar = LinearLayout(this)
        bar.orientation = LinearLayout.HORIZONTAL
        bar.gravity = Gravity.CENTER_VERTICAL
        bar.setPadding(dp(14), dp(10), dp(14), dp(10))
        bar.setBackgroundColor(Color.parseColor("#1A1A1A"))

        val mark = TextView(this)
        mark.text = getString(R.string.wordmark)
        mark.textSize = 18f
        mark.setTypeface(null, android.graphics.Typeface.BOLD)
        mark.setTextColor(Color.parseColor("#FFFC00"))
        bar.addView(mark)

        val spring = View(this)
        bar.addView(spring, LinearLayout.LayoutParams(0, 1, 1f))

        val menu = TextView(this)
        menu.text = "⋮"
        menu.textSize = 20f
        menu.setTextColor(Color.parseColor("#9A9A9A"))
        menu.setPadding(dp(12), dp(4), 0, dp(4))
        menu.setOnClickListener { v -> overflow(v) }
        bar.addView(menu)
        return bar
    }

    private fun overflow(anchor: View) {
        val menu = PopupMenu(this, anchor)
        menu.menu.add("home — login portal")
        menu.menu.add("web chat — snaps & friends")
        menu.menu.add("spotlight — reels")
        menu.menu.add("reload")
        menu.menu.add(if (Store.desktopMode(this)) "switch to mobile UA" else "desktop UA (recommended)")
        menu.menu.add("wipe session")
        menu.setOnMenuItemClickListener { item ->
            when (item.title.toString()) {
                "home — login portal" -> web.loadUrl("https://www.snapchat.com/")
                "web chat — snaps & friends" -> web.loadUrl("https://web.snapchat.com/")
                "spotlight — reels" -> web.loadUrl("https://www.snapchat.com/spotlight")
                "reload" -> web.reload()
                "desktop UA (recommended)" -> { Store.setDesktopMode(this, true); applyUa(); web.reload() }
                "switch to mobile UA" -> { Store.setDesktopMode(this, false); applyUa(); web.reload() }
                "wipe session" -> {
                    Store.wipeWebSession(this)
                    web.loadUrl("https://www.snapchat.com/")
                }
            }
            true
        }
        menu.show()
    }

    private fun applyUa() {
        web.settings.userAgentString =
            if (Store.desktopMode(this)) desktopUa
            else WebView(this).settings.userAgentString
    }

    @Suppress("SetJavaScriptEnabled")
    private fun configure() {
        val s = web.settings
        s.javaScriptEnabled = true
        s.domStorageEnabled = true
        s.databaseEnabled = true
        s.mediaPlaybackRequiresUserGesture = false
        s.loadWithOverviewMode = true
        s.useWideViewPort = true
        s.builtInZoomControls = true
        s.displayZoomControls = false
        s.setSupportMultipleWindows(false)
        applyUa()
        CookieManager.getInstance().setAcceptCookie(true)
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true)
        CookieManager.getInstance().flush()

        web.webChromeClient = object : WebChromeClient() {
            override fun onPermissionRequest(request: PermissionRequest) {
                // SCOPE WALL: nothing this app shows can capture. Every
                // page-side request (camera, mic, protected media write)
                // is denied — Snapchat web can show you snaps and reels,
                // it can never take one from this client.
                post { request.deny() }
            }
        }

        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val host = request.url.host ?: return false
                // keep Snapchat surfaces in-house; everything else hands off
                if (host.endsWith("snapchat.com") || host.endsWith("sc-cdn.net") ||
                    host.endsWith("snap-dev.net")
                ) return false
                try {
                    startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, request.url))
                } catch (_: Exception) {}
                return true
            }
        }
    }

    private fun post(f: () -> Unit) = runOnUiThread(f)

    private fun dp(v: Int): Int =
        (v * resources.displayMetrics.density + 0.5f).toInt()

    private fun online(): Boolean {
        val cm = getSystemService(ConnectivityManager::class.java) ?: return true
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun watchNetwork() {
        val cm = getSystemService(ConnectivityManager::class.java) ?: return
        try {
            cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    post { banner.visibility = View.GONE }
                }

                override fun onLost(network: Network) {
                    post { banner.visibility = if (online()) View.GONE else View.VISIBLE }
                }
            })
        } catch (_: Exception) {}
    }

    override fun onBackPressed() {
        if (web.canGoBack()) { web.goBack(); return }
        super.onBackPressed()
    }

    override fun onPause() {
        super.onPause()
        CookieManager.getInstance().flush()
    }
}
