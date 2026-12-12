package com.viami.aamirror.setup

import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import com.viami.aamirror.browser.WebSetup
import com.viami.aamirror.core.DesktopSites
import com.viami.aamirror.core.MirrorSettings

/**
 * A page on the phone, to sign in with a real keyboard and the password
 * manager. It shares its cookies with the car browser.
 */
class SignInActivity : ComponentActivity() {

    private var web: WebView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        SettingsStore.load(this)
        val url = intent.getStringExtra(EXTRA_URL) ?: return finish()
        val page = WebView(this).apply {
            WebSetup.configure(this)
            WebSetup.identify(this, DesktopSites.wants(url, MirrorSettings.desktopSites))
            settings.builtInZoomControls = true
            settings.displayZoomControls = false
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) =
                    WebSetup.leavesTheWeb(request.url)
            }
            loadUrl(url)
        }
        web = page
        setContentView(
            FrameLayout(this).apply {
                fitsSystemWindows = true
                addView(page)
            }
        )
        onBackPressedDispatcher.addCallback(this) {
            if (page.canGoBack()) page.goBack() else finish()
        }
    }

    override fun onPause() {
        super.onPause()
        CookieManager.getInstance().flush()
    }

    override fun onDestroy() {
        web?.destroy()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_URL = "url"
    }
}
