package com.viami.aamirror.car

import androidx.car.app.CarContext
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.coroutineScope
import com.viami.aamirror.R
import com.viami.aamirror.browser.DashboardDisplay
import com.viami.aamirror.navigation.Navigation
import com.viami.aamirror.navigation.Turns
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/** The navigator: where to go, and the next turn above the map. */
class MapScreen(carContext: CarContext) : ModeScreen(carContext, Mode.MAP) {

    private var paired = false

    override fun onCreate(owner: LifecycleOwner) {
        super.onCreate(owner)
        // The dashboard is why the map is here: it comes along, the first time.
        Mode.DASHBOARD.prepare(carContext)
        owner.lifecycle.coroutineScope.launch {
            combine(Navigation.guiding, Navigation.turns) { _, _ -> }.collect { invalidate() }
        }
    }

    override fun onStart(owner: LifecycleOwner) {
        super.onStart(owner)
        if (paired) return
        paired = true
        if (Stage.second == null) Stage.pair(Mode.DASHBOARD)
        invalidate()
    }

    override fun buttons() = listOfNotNull(
        action(R.drawable.ic_place) { screenManager.push(PlacesScreen(carContext)) },
        if (Stage.second == Mode.DASHBOARD) action(R.drawable.ic_style) { DashboardDisplay.run("window.gallery&&gallery()") } else null,
        if (Navigation.guiding.value) action(R.drawable.ic_close) { Navigation.stop() } else null,
    )

    override fun routing() = Turns.routing(Navigation.turns.value)

    override fun estimate() = Turns.estimate(Navigation.turns.value)
}
