package com.viami.aamirror.navigation

import android.content.Context
import android.location.Location
import android.os.SystemClock
import android.util.Log
import androidx.car.app.CarContext
import androidx.car.app.navigation.NavigationManager
import androidx.car.app.navigation.NavigationManagerCallback
import com.viami.aamirror.R
import com.viami.aamirror.car.Stage
import com.viami.aamirror.core.Place
import com.viami.aamirror.core.Route
import com.viami.aamirror.core.RouteStep
import com.viami.aamirror.core.TurnWords
import com.viami.aamirror.vehicle.VehicleMonitor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

/** What the driver has to know now. [step] is null while a way is being looked for. */
data class Guidance(val step: RouteStep?, val toStep: Double, val metres: Double, val seconds: Double)

/**
 * The navigator: asks [Router] for the way, follows the car along it and asks
 * again when the car takes another road. Main thread only.
 */
object Navigation {
    private const val TAG = "Navigation"
    private const val RETRY_MS = 10_000L
    private const val ARRIVED = 30.0

    /** Positions off the road in a row before it counts as another road. */
    private const val STRAYS = 3

    private val scope = MainScope()
    private var car: CarContext? = null
    private var app: Context? = null
    private var following: Job? = null
    private var asking: Job? = null
    private var askedMs = 0L
    private var complained = false

    private var goal: Place? = null
    var route: Route? = null
        private set

    /** Another number for every route, 0 for none: tells the map when to draw it again. */
    var routeId = 0
        private set
    private var routes = 0

    private var along = 0.0
    private var strays = 0
    private var said: Pair<RouteStep, Int>? = null

    private val mutableGuiding = MutableStateFlow(false)
    val guiding: StateFlow<Boolean> = mutableGuiding
    private val mutableTurns = MutableStateFlow<Guidance?>(null)
    val turns: StateFlow<Guidance?> = mutableTurns

    val isDark: Boolean get() = car?.isDarkMode ?: false

    /** Once a session: Android Auto stops our guidance when another app starts its own. */
    fun attach(carContext: CarContext) {
        car = carContext
        carContext.getCarService(NavigationManager::class.java).setNavigationManagerCallback(
            object : NavigationManagerCallback {
                override fun onStopNavigation() = stop()
            },
        )
    }

    fun detach(carContext: CarContext) {
        if (car !== carContext) return
        stop()
        car = null
    }

    /** Guides to [place], as soon as it is known where the car is. */
    fun go(context: Context, place: Place) {
        app = context.applicationContext
        goal = place
        asking?.cancel()
        asking = null
        askedMs = 0
        complained = false
        forgetRoute()
        mutableTurns.value = Guidance(null, 0.0, 0.0, 0.0)
        if (!mutableGuiding.value) {
            mutableGuiding.value = true
            tellCar { it.navigationStarted() }
        }
        following?.cancel()
        following = scope.launch { VehicleMonitor.fix.collect { if (it != null) onFix(it) } }
    }

    fun stop() {
        following?.cancel()
        asking?.cancel()
        asking = null
        goal = null
        forgetRoute()
        mutableTurns.value = null
        app?.let(Voice::close)
        if (!mutableGuiding.value) return
        mutableGuiding.value = false
        tellCar { it.navigationEnded() }
    }

    private fun forgetRoute() {
        route = null
        routeId = 0
        along = 0.0
        strays = 0
        said = null
    }

    private fun onFix(fix: Location) {
        val route = route ?: return ask(fix)
        val here = route.locate(fix.latitude, fix.longitude, along)
        // A poor position is off the road by itself.
        if (here.off > maxOf(Route.FAR, fix.accuracy * 1.5)) {
            if (++strays >= STRAYS) {
                mutableTurns.value = Guidance(null, 0.0, 0.0, 0.0)
                ask(fix)
            }
            return
        }
        strays = 0
        along = here.along
        val left = route.length - along
        if (left < ARRIVED) {
            val context = app
            stop()
            // After the stop, which silences the voice.
            context?.let { Voice.say(it, it.getString(R.string.nav_arrived)) }
            Stage.toast(R.string.nav_arrived)
            return
        }
        val step = route.next(along) ?: return
        val toStep = step.at - along
        mutableTurns.value = Guidance(step, toStep, left, route.secondsLeft(along))
        speak(step, toStep, VehicleMonitor.state.value.kmh ?: 0f)
    }

    private fun speak(step: RouteStep, metres: Double, kmh: Float) {
        val stage = TurnWords.stage(metres, kmh)
        val before = said?.takeIf { it.first === step }?.second ?: 0
        if (stage <= before) return
        said = step to stage
        app?.let { Voice.say(it, TurnWords.spoken(step, metres, stage)) }
    }

    private fun ask(fix: Location) {
        val place = goal ?: return
        val now = SystemClock.elapsedRealtime()
        if (asking?.isActive == true || (askedMs != 0L && now - askedMs < RETRY_MS)) return
        askedMs = now
        // The direction means something only on the move.
        val bearing = fix.bearing.takeIf { fix.hasBearing() && fix.speed > 2 }
        asking = scope.launch {
            val found = try {
                withContext(Dispatchers.IO) { Router.ask(fix.latitude, fix.longitude, bearing, place) }
            } catch (e: IOException) {
                Log.w(TAG, "no route yet", e)
                // The next position tries again: said once, not every ten seconds.
                if (!complained) Stage.toast(R.string.nav_route_failed)
                complained = true
                return@launch
            }
            if (found == null) {
                stop()
                Stage.toast(R.string.nav_no_route)
                return@launch
            }
            forgetRoute()
            complained = false
            route = found
            routeId = ++routes
            VehicleMonitor.fix.value?.let(::onFix)
        }
    }

    private fun tellCar(call: (NavigationManager) -> Unit) {
        try {
            car?.getCarService(NavigationManager::class.java)?.let(call)
        } catch (e: RuntimeException) {
            // The session may have just ended.
            Log.w(TAG, "car not told", e)
        }
    }
}
