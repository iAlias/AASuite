package com.viami.aamirror.navigation

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.view.View
import androidx.core.content.ContextCompat
import com.viami.aamirror.R
import com.viami.aamirror.browser.MapDisplay
import com.viami.aamirror.car.MirrorCarAppService
import com.viami.aamirror.car.Mode
import com.viami.aamirror.car.Pane
import com.viami.aamirror.car.Stage
import com.viami.aamirror.vehicle.VehicleMonitor
import org.json.JSONArray
import org.json.JSONObject

/** The map: a page of the app's own like the dashboard, told where the car is. */
object MapPane : Pane by MapDisplay {
    private const val REFRESH_MS = 500L

    private val clock = Handler(Looper.getMainLooper())
    private lateinit var app: Context

    /** A steady beat rather than a listener, as for the dashboard: the page may still be loading. */
    private val beat = object : Runnable {
        override fun run() {
            VehicleMonitor.mapOpen = Stage.isVisible
            if (Stage.isVisible) {
                MapDisplay.run("window.show?show(${state()}):-1") { drawn ->
                    // Not there yet, or without this route: also after the page started over.
                    if (drawn != "-1" && drawn != "${Navigation.routeId}") draw()
                }
            }
            clock.postDelayed(this, REFRESH_MS)
        }
    }

    override fun open(context: Context): View {
        app = context.applicationContext
        clock.post(beat)
        return MapDisplay.open(context)
    }

    override fun close() {
        clock.removeCallbacks(beat)
        VehicleMonitor.mapOpen = false
        // Nobody would see where to turn.
        Navigation.stop()
        MapDisplay.close()
    }

    private fun draw() {
        val points = Navigation.route?.points.orEmpty()
            .joinToString(",", "[", "]") { (latitude, longitude) -> "[$longitude,$latitude]" }
        MapDisplay.run("draw(${Navigation.routeId},$points)")
    }

    private fun state(): JSONObject {
        val fix = VehicleMonitor.fix.value
        val now = VehicleMonitor.state.value
        return JSONObject()
            .put("latitude", fix?.latitude)
            .put("longitude", fix?.longitude)
            .put("bearing", now.bearing ?: now.heading)
            .put("kmh", now.kmh)
            .put("dark", Navigation.isDark)
            .put("notice", notice(fix != null)?.let(app::getString))
            .put("inset", JSONArray(Stage.margins(Mode.MAP)))
    }

    /** Why the car is not on the map; the map itself shows anyway. */
    private fun notice(located: Boolean): Int? = when {
        located -> null
        ContextCompat.checkSelfPermission(app, Manifest.permission.ACCESS_FINE_LOCATION) !=
            PackageManager.PERMISSION_GRANTED -> R.string.nav_location
        !MirrorCarAppService.holdsLocation -> R.string.dashboard_open_phone
        else -> R.string.nav_waiting_position
    }
}
