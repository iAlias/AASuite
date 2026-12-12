package com.viami.aamirror.car

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.View
import androidx.car.app.CarContext
import androidx.core.content.ContextCompat
import com.viami.aamirror.R
import com.viami.aamirror.browser.DashboardDisplay
import com.viami.aamirror.vehicle.VehicleMonitor
import com.viami.aamirror.vehicle.VehicleState
import org.json.JSONArray
import org.json.JSONObject

/** The instrument cluster: a page of the app's own, fed with [VehicleMonitor]'s data. */
object DashboardPane : Pane by DashboardDisplay {

    private const val REFRESH_MS = 200L
    private const val HINT_MS = 20_000L

    private val clock = Handler(Looper.getMainLooper())
    private lateinit var app: Context
    private var openedMs = 0L

    /**
     * A steady beat rather than a listener: the page may still be loading,
     * and simply picks up at the next one.
     */
    private val beat = object : Runnable {
        override fun run() {
            VehicleMonitor.dashboardOpen = Stage.isVisible
            if (Stage.isVisible) {
                DashboardDisplay.run(
                    "window.show&&show(${readings(VehicleMonitor.state.value)})"
                )
            }
            clock.postDelayed(this, REFRESH_MS)
        }
    }

    override fun open(context: Context): View {
        app = context.applicationContext
        openedMs = SystemClock.elapsedRealtime()
        clock.post(beat)
        return DashboardDisplay.open(context)
    }

    override fun close() {
        clock.removeCallbacks(beat)
        VehicleMonitor.dashboardOpen = false
        DashboardDisplay.close()
    }

    /** Starts with what is already granted, then again with the rest. */
    fun askAccess(carContext: CarContext) {
        VehicleMonitor.start(carContext)
        carContext.requestPermissions(VehicleMonitor.permissions) { granted, _ ->
            if (granted.isNotEmpty()) VehicleMonitor.start(carContext)
        }
    }

    private fun readings(state: VehicleState): JSONObject {
        val config = VehicleMonitor.config
        val trip = state.trip
        val average = trip.kmPerLitre ?: state.usualKmPerLitre
        return JSONObject()
            .put("style", config.style)
            .put("kmh", state.kmh)
            .put("kmPerLitre", state.kmPerLitre)
            .put("litresPerHour", state.litresPerHour)
            .put("average", average)
            .put("euroPerKm", config.euroPerLitre / average)
            .put("euroPerKmNow", state.kmPerLitre?.let { config.euroPerLitre / it })
            .put("tripKm", trip.km)
            .put("tripLitres", trip.litres)
            .put("tripEuro", trip.litres * config.euroPerLitre)
            .put("euroPerLitre", config.euroPerLitre)
            .put("tripMinutes", trip.movingMs / 60_000)
            .put("averageKmh", trip.averageKmh)
            .put("maxKmh", trip.maxKmh)
            .put("fuel", state.fuelPercent)
            .put("fuelLow", state.fuelLow)
            .put("rangeKm", state.rangeKm)
            .put("fillEuro", state.fuelPercent
                ?.let { (100 - it) / 100 * config.tankLitres * config.euroPerLitre })
            .put("odometerKm", state.odometerKm)
            .put("altitude", state.altitude)
            .put("slope", state.slope)
            .put("bearing", state.bearing ?: state.heading)
            .put("notice", notice(state)?.let(app::getString))
            .put("inset", JSONArray(Stage.margins(Mode.DASHBOARD)))
    }

    /** What is missing and who can give it, if anything. */
    private fun notice(state: VehicleState): Int? {
        val gpsAllowed = ContextCompat.checkSelfPermission(
            app, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return when {
            state.kmh == null && !gpsAllowed -> R.string.dashboard_needs_permission
            state.kmh == null && !MirrorCarAppService.holdsLocation ->
                R.string.dashboard_open_phone
            state.kmh == null -> R.string.dashboard_waiting_speed
            // Worth saying, not worth covering the road with.
            state.usualIsGuess && SystemClock.elapsedRealtime() - openedMs < HINT_MS ->
                R.string.dashboard_guessed_average
            else -> null
        }
    }
}
