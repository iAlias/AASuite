package com.viami.aamirror.browser

import android.annotation.SuppressLint
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebSettings
import android.webkit.WebView
import androidx.webkit.UserAgentMetadata
import androidx.webkit.WebSettingsCompat
import androidx.webkit.WebViewFeature

/**
 * What the car browser and the sign-in page on the phone have in common, so
 * that a site sees one and the same browser and a login made on the phone
 * holds in the car.
 */
object WebSetup {

    private const val DESKTOP = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) " +
        "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/%s.0.0.0 Safari/537.36"
    private const val MOBILE = "Mozilla/5.0 (Linux; Android 10; K) " +
        "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/%s.0.0.0 Mobile Safari/537.36"

    private val webSchemes = setOf("http", "https", "about", "data", "blob")

    @SuppressLint("SetJavaScriptEnabled")
    fun configure(web: WebView) {
        with(web.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            useWideViewPort = true
            loadWithOverviewMode = true
        }
        // Logins often finish on another domain of the same company.
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true)
    }

    /**
     * Presents the WebView as the Chrome it is built on. Streaming and login
     * pages turn away a browser that calls itself part of an app, and the
     * user agent must agree with the client hints sent next to it.
     */
    fun identify(web: WebView, desktop: Boolean) {
        val version = Regex("""Chrome/(\d+)""")
            .find(WebSettings.getDefaultUserAgent(web.context))?.groupValues?.get(1) ?: return
        web.settings.userAgentString = (if (desktop) DESKTOP else MOBILE).format(version)

        if (!WebViewFeature.isFeatureSupported(WebViewFeature.USER_AGENT_METADATA)) return
        val real = WebSettingsCompat.getUserAgentMetadata(web.settings)
        val brands = real.brandVersionList.map {
            if (it.brand != "Android WebView") return@map it
            UserAgentMetadata.BrandVersion.Builder()
                .setBrand("Google Chrome")
                .setMajorVersion(it.majorVersion)
                .setFullVersion(it.fullVersion)
                .build()
        }
        val hints = UserAgentMetadata.Builder(real).setBrandVersionList(brands).setMobile(!desktop)
        if (desktop) {
            hints.setPlatform("Windows").setPlatformVersion("15.0.0")
                .setArchitecture("x86").setBitness(64).setModel("")
        } else {
            hints.setPlatform("Android").setArchitecture("").setModel("")
        }
        WebSettingsCompat.setUserAgentMetadata(web.settings, hints.build())
    }

    /** "Open in our app" links, which a WebView can only show as an error. */
    fun leavesTheWeb(url: Uri): Boolean = url.scheme?.lowercase() !in webSchemes
}
