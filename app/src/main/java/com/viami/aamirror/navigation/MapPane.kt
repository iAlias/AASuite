package com.viami.aamirror.navigation

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.FrameLayout
import android.widget.TextView
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.libraries.navigation.NavigationViewForAuto
import com.viami.aamirror.car.Pane
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Google's map on the car screen, with the route and the car on it. Until the
 * navigator is there the car shows what it waits for instead of an empty map.
 * Main thread only.
 */
object MapPane : Pane {
    private var box: FrameLayout? = null
    private var message: TextView? = null
    private var view: NavigationViewForAuto? = null
    private var map: GoogleMap? = null
    private var scope: CoroutineScope? = null
    private var app: Context? = null

    override fun open(context: Context): View {
        app = context.applicationContext
        Navigation.start(context)
        val text = TextView(context).apply {
            gravity = Gravity.CENTER
            textSize = 36f
            setTextColor(Color.WHITE)
            setPadding(96, 0, 96, 0)
        }
        val frame = FrameLayout(context).apply {
            setBackgroundColor(Color.BLACK)
            addView(text, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
        }
        box = frame
        message = text
        scope = MainScope().also { it.launch { Navigation.waitingFor.collect { show(context, it) } } }
        return frame
    }

    private fun show(context: Context, waiting: Int?) {
        if (waiting != null) {
            message?.setText(waiting)
            message?.visibility = View.VISIBLE
            return
        }
        if (view != null) return
        message?.visibility = View.GONE
        NavigationViewForAuto(context).also {
            // Added to a window already made: it does not get the lifecycle by itself.
            it.onCreate(null)
            it.onStart()
            it.onResume()
            it.getMapAsync { ready ->
                map = ready
                follow()
            }
            box?.addView(it, FrameLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT))
            view = it
        }
    }

    override fun resize(width: Int, height: Int, whole: Boolean) = Unit

    override fun close() {
        scope?.cancel()
        scope = null
        // Nobody would see where to turn.
        Navigation.stop()
        view?.run {
            onPause()
            onStop()
            onDestroy()
        }
        view = null
        map = null
        box = null
        message = null
    }

    /** Dragging lets the map go; a tap brings the car back in the middle, or tries the navigator again. */
    override fun tap(x: Float, y: Float) {
        if (Navigation.isReady) follow() else app?.let(Navigation::retry)
    }

    override fun scroll(distanceX: Float, distanceY: Float) {
        map?.moveCamera(CameraUpdateFactory.scrollBy(distanceX, distanceY))
    }

    /**
     * Only with the navigator there: the map refuses, and the app goes down.
     * The navigator starts only with the position allowed, and taking that
     * back ends the app.
     */
    @SuppressLint("MissingPermission")
    fun follow() {
        if (Navigation.isReady) map?.followMyLocation(GoogleMap.CameraPerspective.TILTED)
    }
}
