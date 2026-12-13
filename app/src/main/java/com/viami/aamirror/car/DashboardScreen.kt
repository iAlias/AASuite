package com.viami.aamirror.car

import androidx.car.app.CarContext
import com.viami.aamirror.R
import com.viami.aamirror.navigation.Navigation
import com.viami.aamirror.browser.DashboardDisplay
import com.viami.aamirror.vehicle.VehicleMonitor

/** The instrument cluster. Its first button shows all the dashboards there are. */
class DashboardScreen(carContext: CarContext) : ModeScreen(carContext, Mode.DASHBOARD) {

    override fun buttons() = listOf(
        action(R.drawable.ic_style) { DashboardDisplay.run("window.gallery&&gallery()") },
        action(R.drawable.ic_trip_reset) { VehicleMonitor.resetTrip() },
    ) + listOfNotNull(
        // The map takes the front, and the dashboard goes along next to it.
        if (Navigation.available(carContext)) action(R.drawable.ic_map) {
            screenManager.push(MapScreen(carContext))
            screenManager.remove(this)
        } else null,
    )
}
