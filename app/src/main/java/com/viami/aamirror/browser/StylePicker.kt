package com.viami.aamirror.browser

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import com.viami.aamirror.vehicle.VehicleMonitor

/** What the page with all the dashboards calls when one is chosen, in the car or on the phone. */
class StylePicker(private val context: Context) {

    /** Called by the page, on a thread of the WebView's. */
    @JavascriptInterface
    fun pick(name: String) {
        Handler(Looper.getMainLooper()).post { VehicleMonitor.pickStyle(context, name) }
    }
}
