package com.viami.aamirror.browser

import android.annotation.SuppressLint
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import com.viami.aamirror.car.Stage
import com.viami.aamirror.vehicle.VehicleMonitor

/** What the page with all the dashboards calls when one is chosen, in the car or on the phone. */
class StylePicker(
    private val context: Context,
    private val onHeight: (Int) -> Unit = {},
    private val onChoosing: (Boolean) -> Unit = {},
) {
    private val main = Handler(Looper.getMainLooper())


    // Called by the page, on a thread of the WebView's.

    @JavascriptInterface
    fun pick(name: String) {
        main.post {
            VehicleMonitor.pickStyle(context, name)
            // With a car around it or without, it takes another place next to the map.
            Stage.refresh()
        }
    }

    /** Whether to see the car around the instruments. */
    @JavascriptInterface
    fun interior(wanted: Boolean) {
        main.post {
            VehicleMonitor.showInterior(context, wanted)
            Stage.refresh()
        }
    }

    /** How tall the whole list is, in the page's pixels. */
    @JavascriptInterface
    fun height(pixels: Double) {
        main.post { onHeight(pixels.toInt()) }
    }

    /** The list opens or closes. */
    @JavascriptInterface
    fun choosing(open: Boolean) {
        main.post { onChoosing(open) }
    }
}
