package com.viami.aamirror.navigation

import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.os.SystemClock
import android.util.Log
import androidx.car.app.CarContext
import androidx.car.app.navigation.NavigationManager
import androidx.car.app.navigation.NavigationManagerCallback
import com.google.android.libraries.mapsplatform.turnbyturn.model.NavInfo
import com.google.android.libraries.navigation.NavigationApi
import com.google.android.libraries.navigation.NavigationUpdatesOptions
import com.google.android.libraries.navigation.Navigator
import com.google.android.libraries.navigation.Waypoint
import com.viami.aamirror.R
import com.viami.aamirror.car.Stage
import com.viami.aamirror.core.Place
import com.viami.aamirror.setup.StartRequests
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Google's navigator: one for the app, started the first time the map
 * opens. Every destination set is counted by Google, and paid for after the
 * first thousand of the month. Main thread only.
 */
object Navigation {
    private const val TAG = "Navigation"
    private const val KEY = "com.google.android.geo.API_KEY"

    private var navigator: Navigator? = null
    val isReady: Boolean get() = navigator != null
    private var starting = false
    private var waiting: Place? = null
    private var car: CarContext? = null

    private val mutableGuiding = MutableStateFlow(false)
    val guiding: StateFlow<Boolean> = mutableGuiding

    /** The next turn and what is left, about once a second while guiding. */
    val turns = MutableStateFlow<NavInfo?>(null)

    /** What the map waits for, as a message to show; null once the navigator is there. */
    val waitingFor = MutableStateFlow<Int?>(null)
    private var askedTermsAt = 0L

    /** Without a key built in, the map is not offered at all. */
    fun available(context: Context): Boolean =
        context.packageManager.getApplicationInfo(context.packageName, PackageManager.GET_META_DATA)
            .metaData?.getString(KEY).isNullOrEmpty().not()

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

    fun start(context: Context) {
        if (navigator != null || starting || !available(context)) return
        starting = true
        waitingFor.value = R.string.nav_wait
        val app = context.applicationContext as Application
        // The terms are accepted on the phone: there is no window to show them on in the car.
        NavigationApi.getNavigator(app, object : NavigationApi.NavigatorListener {
            override fun onNavigatorReady(ready: Navigator) {
                starting = false
                navigator = ready
                waitingFor.value = null
                ready.setAudioGuidance(Navigator.AudioGuidance.VOICE_ALERTS_AND_GUIDANCE)
                ready.addArrivalListener { if (it.isFinalDestination) stop() }
                ready.registerServiceForNavUpdates(
                    app.packageName,
                    TurnsService::class.java.name,
                    NavigationUpdatesOptions.builder()
                        .setNumNextStepsToPreview(1)
                        .setGeneratedStepImagesType(NavigationUpdatesOptions.GeneratedStepImagesType.BITMAP)
                        .setDisplayMetrics(app.resources.displayMetrics)
                        .build(),
                )
                MapPane.follow()
                waiting?.let { go(app, it) }
            }

            override fun onError(code: Int) {
                starting = false
                waiting = null
                Log.w(TAG, "no navigator: $code")
                // Once a minute at most: each ask brings the phone's screen to the front.
                val now = SystemClock.elapsedRealtime()
                if (code == NavigationApi.ErrorCode.TERMS_NOT_ACCEPTED && now - askedTermsAt > 60_000) {
                    askedTermsAt = now
                    StartRequests.requestNavTerms(app)
                }
                val why = when (code) {
                    NavigationApi.ErrorCode.TERMS_NOT_ACCEPTED -> R.string.nav_terms
                    NavigationApi.ErrorCode.NOT_AUTHORIZED -> R.string.nav_key
                    NavigationApi.ErrorCode.LOCATION_PERMISSION_MISSING -> R.string.nav_location
                    else -> R.string.nav_network
                }
                waitingFor.value = why
                Stage.toast(why)
            }
        })
    }

    /** The terms were just accepted on the phone: the map in the car need not be reopened. */
    fun retry(context: Context) {
        if (car != null) start(context)
    }

    /** Guides to [place], once the navigator is there. */
    fun go(context: Context, place: Place) {
        val ready = navigator ?: run {
            waiting = place
            start(context)
            return
        }
        waiting = null
        val destination = Waypoint.builder()
            .setLatLng(place.latitude, place.longitude)
            .setTitle(place.name)
            .build()
        ready.setDestination(destination).setOnResultListener { status ->
            if (status != Navigator.RouteStatus.OK) {
                Log.w(TAG, "no route: $status")
                Stage.toast(
                    if (status == Navigator.RouteStatus.NO_ROUTE_FOUND) R.string.nav_no_route
                    else R.string.nav_route_failed,
                )
                return@setOnResultListener
            }
            ready.startGuidance()
            mutableGuiding.value = true
            MapPane.follow()
            tellCar { it.navigationStarted() }
        }
    }

    fun stop() {
        navigator?.run {
            stopGuidance()
            clearDestinations()
        }
        turns.value = null
        if (!mutableGuiding.value) return
        mutableGuiding.value = false
        tellCar { it.navigationEnded() }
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
