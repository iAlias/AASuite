package com.viami.aamirror.navigation

import android.annotation.SuppressLint
import android.content.Context
import android.view.View
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.libraries.navigation.NavigationViewForAuto
import com.viami.aamirror.car.Pane

/** Google's map on the car screen, with the route and the car on it. Main thread only. */
object MapPane : Pane {
    private var view: NavigationViewForAuto? = null
    private var map: GoogleMap? = null

    override fun open(context: Context): View {
        Navigation.start(context)
        return NavigationViewForAuto(context).also {
            // Added to a window already made: it does not get the lifecycle by itself.
            it.onCreate(null)
            it.onStart()
            it.onResume()
            it.getMapAsync { ready ->
                map = ready
                follow()
            }
            view = it
        }
    }

    override fun resize(width: Int, height: Int, whole: Boolean) = Unit

    override fun close() {
        // Nobody would see where to turn.
        Navigation.stop()
        view?.run {
            onPause()
            onStop()
            onDestroy()
        }
        view = null
        map = null
    }

    /** Dragging lets the map go; a tap brings the car back in the middle. */
    override fun tap(x: Float, y: Float) = follow()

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
