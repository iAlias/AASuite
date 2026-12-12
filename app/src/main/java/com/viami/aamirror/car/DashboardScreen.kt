package com.viami.aamirror.car

import androidx.car.app.CarContext
import com.viami.aamirror.R
import com.viami.aamirror.browser.DashboardDisplay
import com.viami.aamirror.vehicle.VehicleMonitor

/** The instrument cluster. Its first button shows all the dashboards there are. */
class DashboardScreen(carContext: CarContext) : ModeScreen(carContext, Mode.DASHBOARD) {

    override fun buttons() = listOf(
        action(R.drawable.ic_style) { DashboardDisplay.run("window.gallery&&gallery()") },
        action(R.drawable.ic_trip_reset) { VehicleMonitor.resetTrip() },
    )
}
