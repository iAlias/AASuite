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
import com.viami.aamirror.vehicle.OpenMeteo
import com.viami.aamirror.vehicle.VehicleMonitor
import com.viami.aamirror.vehicle.VehicleState
import org.json.JSONArray
import org.json.JSONObject

/** The instrument cluster: a page of the app's own, fed with [VehicleMonitor]'s data. */
object DashboardPane : Pane by DashboardDisplay {

    /** Only the list of the dashboards has anything to scroll. */
    override val scrolls: Boolean get() = Stage.choosing

    private const val REFRESH_MS = 200L
    private const val HINT_MS = 20_000L

    private val clock = Handler(Looper.getMainLooper())
    private lateinit var app: Context
    private var openedMs = 0L

    /** When it got cold enough for ice; 0 while it is not. */
    private var iceMs = 0L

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

    /** In a corner, a card that hides little of the map below. */
    override fun aspect(context: Context) = 2.6f

    override fun open(context: Context): View {
        app = context.applicationContext
        openedMs = SystemClock.elapsedRealtime()
        clock.post(beat)
        return DashboardDisplay.open(context)
    }

    override fun close() {
        clock.removeCallbacks(beat)
        VehicleMonitor.dashboardOpen = false
        Stage.choosing = false
        DashboardDisplay.close()
    }

    /** Starts with what is already granted, then again with the rest. */
    fun askAccess(carContext: CarContext) {
        VehicleMonitor.start(carContext)
        // Asking puts AA Suite in front on the phone, over an app that may be
        // mirrored next to the dashboard, even when there is nothing to ask.
        val missing = VehicleMonitor.missingPermissions(carContext)
        if (missing.isEmpty()) return
        carContext.requestPermissions(missing) { granted, _ ->
            if (granted.isNotEmpty()) VehicleMonitor.start(carContext)
        }
    }

    private fun readings(state: VehicleState): JSONObject {
        val config = VehicleMonitor.config
        val trip = state.trip
        val average = trip.kmPerLitre ?: state.usualKmPerLitre
        val weather = OpenMeteo.weather.takeIf { config.weather }
        return JSONObject()
            .put("style", config.style)
            .put("interior", config.interior)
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
            .put("celsius", weather?.celsius)
            .put("sky", weather?.sky)
            .put("ice", weather?.ice)
            .put("notice", notice(state, weather?.ice == true)?.let(app::getString))
            .put("over", Stage.fromTheSeat)
            .put("inset", JSONArray(Stage.margins(Mode.DASHBOARD)))
    }

    /** A danger that has just begun, or what is missing and who can give it. */
    private fun notice(state: VehicleState, ice: Boolean): Int? {
        val now = SystemClock.elapsedRealtime()
        if (!ice) iceMs = 0 else if (iceMs == 0L) iceMs = now
        val gpsAllowed = ContextCompat.checkSelfPermission(
            app, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return when {
            ice && now - iceMs < HINT_MS -> R.string.dashboard_ice
            state.kmh == null && !gpsAllowed -> R.string.dashboard_needs_permission
            state.kmh == null && !MirrorCarAppService.holdsLocation ->
                R.string.dashboard_open_phone
            state.kmh == null -> R.string.dashboard_waiting_speed
            // Worth saying, not worth covering the road with.
            state.usualIsGuess && now - openedMs < HINT_MS ->
                R.string.dashboard_guessed_average
            else -> null
        }
    }
}
