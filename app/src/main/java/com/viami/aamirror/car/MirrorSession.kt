package com.viami.aamirror.car

import android.content.Intent
import androidx.car.app.Screen
import androidx.car.app.ScreenManager
import androidx.car.app.Session
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.coroutineScope
import com.viami.aamirror.browser.BrowserDisplay
import com.viami.aamirror.browser.YouTubeDisplay
import com.viami.aamirror.core.UrlResolver
import com.viami.aamirror.core.YouTubeLink
import com.viami.aamirror.core.Place
import com.viami.aamirror.navigation.Navigation
import com.viami.aamirror.share.ShareInbox
import com.viami.aamirror.share.ShareServer
import com.viami.aamirror.vehicle.DashboardCard
import com.viami.aamirror.vehicle.VehicleMonitor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class MirrorSession : Session(), DefaultLifecycleObserver {

    private val shareServer = ShareServer(onUrl = ShareInbox::publish)

    init {
        lifecycle.addObserver(this)
    }

    override fun onCreate(owner: LifecycleOwner) {
        // Not at once: a link that was waiting needs the first screen to be there.
        owner.lifecycle.coroutineScope.launch(Dispatchers.Main) {
            ShareInbox.links.collect(::open)
        }
        owner.lifecycle.coroutineScope.launch(Dispatchers.Main) {
            ShareInbox.places.collect(::guide)
        }
        Navigation.attach(carContext)
        shareServer.start()
    }

    override fun onDestroy(owner: LifecycleOwner) {
        shareServer.stop()
        Navigation.detach(carContext)
        VehicleMonitor.stop(carContext)
        // The dashboard next to Google Maps goes on, with the phone's GPS only.
        if (DashboardCard.on) VehicleMonitor.start(carContext.applicationContext)
        Stage.unregister(carContext)
    }

    /** A YouTube video goes to the TV interface, everything else to the browser. */
    private fun open(url: String) {
        val video = YouTubeLink.onTv(url)
        val mode = if (video != null) Mode.YOUTUBE else Mode.BROWSER
        if (video != null) YouTubeDisplay.loadUrl(video)
        else BrowserDisplay.loadUrl(UrlResolver.resolve(url))
        // Already there, maybe next to another app: nothing has to move.
        if (Stage.isShowing(mode)) return
        val manager = carContext.getCarService(ScreenManager::class.java)
        manager.popToRoot()
        manager.push(mode.screen(carContext))
    }

    /** A place shared from the phone: the map comes to the front and guides there. */
    private fun guide(place: Place) {
        Navigation.go(carContext, place)
        if (Stage.isShowing(Mode.MAP)) return
        val manager = carContext.getCarService(ScreenManager::class.java)
        manager.popToRoot()
        manager.push(MapScreen(carContext))
    }

    /**
     * A mode still open means that the host ended the last session under it,
     * as it may do when another app or the reversing camera takes the screen.
     * The user never left that mode, so this session starts there.
     */
    override fun onCreateScreen(intent: Intent): Screen {
        Stage.register(carContext)
        // The trip adds up with any mode on screen, given the permissions.
        VehicleMonitor.start(carContext)
        val home = HomeScreen(carContext)
        val left = Stage.main?.screen?.invoke(carContext) ?: return home
        carContext.getCarService(ScreenManager::class.java).push(home)
        return left
    }
}
