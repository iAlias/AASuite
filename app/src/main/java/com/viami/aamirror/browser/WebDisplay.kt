package com.viami.aamirror.browser

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.Gravity
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import android.webkit.CookieManager
import android.webkit.PermissionRequest
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.webkit.WebViewCompat
import androidx.webkit.WebViewFeature
import com.viami.aamirror.car.Pane
import com.viami.aamirror.car.Stage
import com.viami.aamirror.core.ArrowKey
import com.viami.aamirror.core.DesktopSites
import com.viami.aamirror.core.GesturePoint
import com.viami.aamirror.core.KeyScroll
import com.viami.aamirror.core.MirrorSettings
import com.viami.aamirror.core.ScrollGesture
import com.viami.aamirror.core.UrlResolver
import com.viami.aamirror.core.WebViewport
import org.json.JSONObject

/** Smart-TV user agent so youtube.com/tv serves the leanback interface. */
const val TV_USER_AGENT =
    "Mozilla/5.0 (SMART-TV; Linux; Tizen 5.5) AppleWebKit/537.36 " +
        "(KHTML, like Gecko) Version/5.5 TV Safari/537.36"

/** The plain web browser mode. */
val BrowserDisplay: WebDisplay = WebDisplay(homeUrl = UrlResolver.HOME)

/**
 * The YouTube "TV" mode, cast target for the second phone. The TV interface
 * is built for a 1280-wide screen; the car surface is half that, so the
 * WebView zooms out until the page has that much room to lay itself out in.
 * Its leanback UI moves focus with a remote and ignores touch drags, so car
 * scrolling is turned into arrow-key presses.
 */
val YouTubeDisplay: WebDisplay = WebDisplay(
    homeUrl = "https://www.youtube.com/tv",
    userAgent = TV_USER_AGENT,
    logicalWidth = 1280,
    scrollWithKeys = true,
)

/** The instrument cluster, a page that ships with the app. */
val DashboardDisplay: WebDisplay = WebDisplay(
    homeUrl = "file:///android_asset/dashboard/index.html",
    playsMedia = false,
    seeThrough = true,
    bridge = { StylePicker(it) { open -> Stage.choosing = open } },
)

/** The map, drawn by a page that ships with the app too. */
val MapDisplay: WebDisplay = WebDisplay(
    homeUrl = "file:///android_asset/map/index.html",
    playsMedia = false,
)

/** A text field the user has just chosen on the page. */
data class TextField(val value: String, val secret: Boolean)

/**
 * A WebView as a [Pane] of the car screen. Car taps and scrolls are injected
 * into it as MotionEvents. [bridge] makes what the page knows as "car", for
 * pages of the app's own only.
 */
class WebDisplay(
    private val homeUrl: String,
    private val userAgent: String? = null,
    private val logicalWidth: Int? = null,
    private val scrollWithKeys: Boolean = false,
    private val playsMedia: Boolean = true,
    private val seeThrough: Boolean = false,
    private val bridge: ((Context) -> Any)? = null,
) : Pane {

    private val mainHandler = Handler(Looper.getMainLooper())

    /** Stays while the page inside may come and go. */
    private var box: FrameLayout? = null
    private var webView: WebView? = null
    private var width = 0
    private var height = 0
    private var whole = true

    /** A video the page shows full screen, on top of itself. */
    private var fullscreen: View? = null

    /** Told when a tap puts the cursor in a text field. */
    var onTextField: ((TextField) -> Unit)? = null

    /** Outlives the page, which comes back where it was. */
    var currentUrl: String = homeUrl
        private set

    /** State of the drag the car scroll events are being folded into. */
    private var gestureActive = false
    private var fingerPoint = GesturePoint(0f, 0f)
    private var gestureDownTime = 0L
    private val liftFinger = Runnable { finishGesture() }

    /** Folds car scroll events into arrow keys when [scrollWithKeys] is set. */
    private val keyScroll = KeyScroll()
    private val resetKeyScroll = Runnable { keyScroll.reset() }

    val isOpen: Boolean get() = webView != null

    override fun open(context: Context): View =
        FrameLayout(context).also {
            box = it
            openPage(it)
        }

    @SuppressLint("JavascriptInterface")
    private fun openPage(box: FrameLayout) {
        val web = WebView(box.context).apply {
            WebSetup.configure(this)
            // What is behind shows wherever the page paints nothing.
            if (seeThrough) setBackgroundColor(Color.TRANSPARENT)
            webViewClient = PageClient()
            webChromeClient = PlayerClient(box)
            if (logicalWidth != null) {
                // Zoom out so the page lays itself out for a wide screen while
                // still being drawn on a small one; 0 leaves it to the page.
                val percent = WebViewport.initialScalePercent(
                    resources.displayMetrics.widthPixels, logicalWidth
                )
                setInitialScale(if (percent == 100) 0 else percent)
            }
            if (bridge != null) {
                addJavascriptInterface(bridge.invoke(context.applicationContext), "car")
            }
        }
        box.addView(web)
        webView = web
        addPageScripts(web)
        load(web, currentUrl)
        if (playsMedia) WebMedia.follow(web, first = this === YouTubeDisplay)
    }

    /**
     * With part of the screen only, a page made for a TV stays 16:9 and
     * leaves the rest black: its video would be no bigger anyway. It is still
     * laid out for the width of the screen and then drawn smaller, because
     * the zoom of an open page does not change reliably.
     */
    override fun resize(width: Int, height: Int, whole: Boolean) {
        this.width = width
        this.height = height
        this.whole = whole
        val web = webView ?: return
        if (logicalWidth == null || whole) {
            place(web, width, height, 1f)
        } else {
            val pageWidth = web.resources.displayMetrics.widthPixels
            val pageHeight = pageWidth * 9 / 16
            val scale = minOf(width.toFloat() / pageWidth, height.toFloat() / pageHeight)
            place(web, pageWidth, pageHeight, scale)
        }
    }

    private fun place(web: WebView, width: Int, height: Int, scale: Float) {
        web.layoutParams = FrameLayout.LayoutParams(width, height, Gravity.CENTER)
        web.scaleX = scale
        web.scaleY = scale
    }

    override fun close() {
        closePage()
        box = null
    }

    private fun closePage() {
        cancelGesture()
        val web = webView ?: return
        WebMedia.unfollow(web)
        box?.removeAllViews()
        web.destroy()
        webView = null
        fullscreen = null
    }

    private fun load(web: WebView, url: String) {
        if (userAgent != null) {
            web.settings.userAgentString = userAgent
        } else {
            WebSetup.identify(web, DesktopSites.wants(url, MirrorSettings.desktopSites))
        }
        web.loadUrl(url)
    }

    private inner class PageClient : WebViewClient() {
        override fun onPageFinished(view: WebView, url: String) {
            currentUrl = url
            applyVideoFit(view)
            // Logins must survive Android ending the process.
            CookieManager.getInstance().flush()
        }

        /** A page of the app's own may show others of its kind, as the gallery does. */
        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) =
            WebSetup.leavesTheWeb(request.url) && request.url.scheme != Uri.parse(homeUrl).scheme

        /** Android ends the page's process when memory runs out; unhandled, ours goes too. */
        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
            Log.w(TAG, "page process gone, crashed=${detail.didCrash()}")
            // A page that brings its own process down would do it again, forever.
            if (detail.didCrash()) currentUrl = homeUrl
            closePage()
            box?.let(::openPage)
            resize(width, height, whole)
            return true
        }
    }

    private inner class PlayerClient(private val root: FrameLayout) : WebChromeClient() {
        private var callback: CustomViewCallback? = null

        override fun onShowCustomView(view: View, callback: CustomViewCallback) {
            this.callback = callback
            fullscreen = view
            root.addView(view)
        }

        override fun onHideCustomView() {
            root.removeView(fullscreen)
            fullscreen = null
            callback?.onCustomViewHidden()
            callback = null
        }

        /** Streaming services need the device's DRM id; nothing else is granted. */
        override fun onPermissionRequest(request: PermissionRequest) {
            val drm = request.resources
                .filter { it == PermissionRequest.RESOURCE_PROTECTED_MEDIA_ID }
            if (drm.isEmpty()) request.deny() else request.grant(drm.toTypedArray())
        }
    }

    fun loadUrl(url: String) {
        currentUrl = url
        mainHandler.post { webView?.let { load(it, url) } }
    }

    /** Runs [js] in the page, if it is open; [reply] gets what it comes to. */
    fun run(js: String, reply: ((String) -> Unit)? = null) {
        mainHandler.post { webView?.evaluateJavascript(js, reply) }
    }

    /** Fills in the text field the last tap chose. */
    fun typeText(text: String) {
        mainHandler.post {
            val web = webView ?: return@post
            web.evaluateJavascript(textField(web, "type", JSONObject.quote(text)), null)
        }
    }

    /**
     * Back for both kinds of page. An ordinary site is walked back through
     * the history; a TV app keeps its own routing and leaves the history
     * empty, so it gets the remote's back key as a keyboard event injected
     * into the page — a native key event would need the WebView to hold the
     * focus, which it does not inside a Presentation.
     */
    fun goBack() {
        mainHandler.post {
            val web = webView ?: return@post
            if (fullscreen != null) {
                web.evaluateJavascript("document.exitFullscreen()", null)
                return@post
            }
            if (web.canGoBack()) {
                web.goBack()
                return@post
            }
            web.evaluateJavascript(BACK_KEY_JS, null)
        }
    }

    fun goHome() = loadUrl(homeUrl)

    fun reload() {
        mainHandler.post { webView?.reload() }
    }

    /** Re-applies the fill/fit choice to a page that is already loaded. */
    fun refreshVideoFit() {
        mainHandler.post { webView?.let { applyVideoFit(it) } }
    }

    override fun tap(x: Float, y: Float) {
        val target = box ?: return
        finishGesture()
        lookForTextField(x / target.width, y / target.height)
        val downTime = SystemClock.uptimeMillis()
        dispatch(target, MotionEvent.ACTION_DOWN, GesturePoint(x, y), downTime)
        dispatch(target, MotionEvent.ACTION_UP, GesturePoint(x, y), downTime)
    }

    /** Asks the page where the cursor is before and after a tap at ([x], [y]), 0 to 1. */
    private fun lookForTextField(x: Float, y: Float) {
        val web = webView ?: return
        if (onTextField == null) return
        web.evaluateJavascript(textField(web, "before", "null"), null)
        mainHandler.postDelayed({
            if (web !== webView) return@postDelayed
            web.evaluateJavascript(textField(web, "after", "[$x,$y]")) { reply ->
                if (reply == "null") return@evaluateJavascript
                val field = JSONObject(reply)
                onTextField?.invoke(
                    TextField(field.getString("value"), field.getBoolean("secret"))
                )
            }
        }, FOCUS_MS)
    }

    private fun textField(web: WebView, action: String, argument: String) =
        "${script(web.context, "text-field.js")}('$action', $argument)"

    /**
     * The host reports scrolling as a stream of small distances. Replaying
     * each one with WebView.scrollBy only moves the root document, which
     * modern pages never scroll; folding them into one real drag lets the
     * page scroll whichever container is under the finger.
     */
    override fun scroll(distanceX: Float, distanceY: Float) {
        if (scrollWithKeys) {
            pressArrowKeys(distanceX, distanceY)
            return
        }
        val target = box ?: return
        if (!gestureActive) beginGesture(target)
        val step = ScrollGesture.advance(
            fingerPoint, distanceX, distanceY, target.width, target.height
        )
        fingerPoint = step.point
        dispatch(target, MotionEvent.ACTION_MOVE, fingerPoint, gestureDownTime)
        mainHandler.removeCallbacks(liftFinger)
        if (step.restart) {
            // The finger reached an edge: lift it so the next event
            // starts a fresh drag from the centre.
            finishGesture()
        } else {
            mainHandler.postDelayed(liftFinger, GESTURE_IDLE_MS)
        }
    }

    private fun pressArrowKeys(distanceX: Float, distanceY: Float) {
        val web = webView ?: return
        mainHandler.removeCallbacks(resetKeyScroll)
        mainHandler.postDelayed(resetKeyScroll, GESTURE_IDLE_MS)
        val keys = keyScroll.advance(distanceX, distanceY)
        if (keys.isNotEmpty()) web.evaluateJavascript(arrowKeysJs(keys), null)
    }

    private fun beginGesture(target: View) {
        gestureDownTime = SystemClock.uptimeMillis()
        fingerPoint = ScrollGesture.origin(target.width, target.height)
        dispatch(target, MotionEvent.ACTION_DOWN, fingerPoint, gestureDownTime)
        gestureActive = true
    }

    private fun finishGesture() {
        if (!gestureActive) return
        gestureActive = false
        mainHandler.removeCallbacks(liftFinger)
        val target = box ?: return
        dispatch(target, MotionEvent.ACTION_UP, fingerPoint, gestureDownTime)
    }

    private fun cancelGesture() {
        mainHandler.removeCallbacks(liftFinger)
        gestureActive = false
        mainHandler.removeCallbacks(resetKeyScroll)
        keyScroll.reset()
    }

    private fun dispatch(target: View, action: Int, point: GesturePoint, downTime: Long) {
        val event = MotionEvent.obtain(
            downTime, SystemClock.uptimeMillis(), action, point.x, point.y, 0
        ).apply { source = InputDevice.SOURCE_TOUCHSCREEN }
        target.dispatchTouchEvent(event)
        event.recycle()
    }

    /**
     * These have to be in place before the page's own scripts run, which
     * injecting them from a WebViewClient callback cannot guarantee.
     */
    private fun addPageScripts(web: WebView) {
        if (!WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            Log.w(TAG, "no page scripts: Android System WebView is out of date")
            return
        }
        WebViewCompat.addDocumentStartJavaScript(
            web, script(web.context, "youtube-adblock.js"), setOf("https://*.youtube.com")
        )
        if (playsMedia) {
            WebViewCompat.addDocumentStartJavaScript(
                web, script(web.context, "media-session.js"), setOf("*")
            )
        }
    }

    /**
     * The car display is wider than 16:9, so a video letterboxes by default.
     * With "fill screen" on it is cropped to cover the display instead.
     */
    private fun applyVideoFit(view: WebView) {
        val css = if (MirrorSettings.fillScreen) {
            "video{object-fit:cover!important;width:100%!important;height:100%!important;}"
        } else {
            "video{object-fit:contain!important;}"
        }
        val js = "(function(){var s=document.getElementById('$FIT_STYLE_ID');" +
            "if(!s){s=document.createElement('style');s.id='$FIT_STYLE_ID';" +
            "document.head.appendChild(s);}s.textContent=\"$css\";})();"
        view.evaluateJavascript(js, null)
    }

    companion object {
        private const val TAG = "WebDisplay"
        private const val FIT_STYLE_ID = "aa-video-fit"

        /** Time a page gets to move the cursor after a tap. */
        private const val FOCUS_MS = 300L

        /**
         * The back key as the TV platforms report it: 27 is Escape (what a
         * browser-hosted leanback UI listens for), 461 is webOS and 10009 is
         * Tizen. Returns the route before and after, so the log says whether
         * the page actually moved.
         */
        private val BACK_KEY_JS = """
            (function () {
              var before = location.hash;
              [27, 461, 10009].forEach(function (code) {
                ['keydown', 'keyup'].forEach(function (type) {
                  var e = new KeyboardEvent(type, {
                    bubbles: true, cancelable: true, key: 'Escape', code: 'Escape'
                  });
                  Object.defineProperty(e, 'keyCode', { get: function () { return code; } });
                  Object.defineProperty(e, 'which', { get: function () { return code; } });
                  document.dispatchEvent(e);
                });
              });
              return before + ' -> ' + location.hash;
            })();
        """.trimIndent()

        /**
         * Arrow-key presses dispatched to the focused element, so they reach
         * the page's own key handlers the way a remote's d-pad would.
         */
        private fun arrowKeysJs(keys: List<ArrowKey>): String {
            val list = keys.joinToString(",") { "['${it.key}',${it.keyCode}]" }
            return "(function(){var t=document.activeElement||document.body;" +
                "[$list].forEach(function(k){['keydown','keyup'].forEach(function(type){" +
                "var e=new KeyboardEvent(type,{bubbles:true,cancelable:true,key:k[0],code:k[0]});" +
                "Object.defineProperty(e,'keyCode',{get:function(){return k[1];}});" +
                "Object.defineProperty(e,'which',{get:function(){return k[1];}});" +
                "t.dispatchEvent(e);});});})();"
        }

        /** How long after the last scroll event the finger lifts. */
        private const val GESTURE_IDLE_MS = 140L
    }
}
