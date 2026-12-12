package com.viami.aamirror.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.viami.aamirror.R
import com.viami.aamirror.vehicle.CarDatum
import com.viami.aamirror.vehicle.VehicleMonitor
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** What this car really tells Android Auto, live. */
class CarDataScreen(carContext: CarContext) : Screen(carContext), DefaultLifecycleObserver {

    init {
        lifecycle.addObserver(this)
    }

    override fun onCreate(owner: LifecycleOwner) {
        DashboardPane.askAccess(carContext)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (isActive) {
                    delay(REFRESH_MS)
                    invalidate()
                }
            }
        }
    }

    override fun onStart(owner: LifecycleOwner) = VehicleMonitor.watchMotion(true)

    override fun onStop(owner: LifecycleOwner) = VehicleMonitor.watchMotion(false)

    override fun onGetTemplate(): Template {
        val list = ItemList.Builder()
        // Android Auto shows six rows at most while driving.
        for (data in rows) {
            val row = Row.Builder()
                .setTitle(data.joinToString(" / ") { carContext.getString(it.label) })
            for (datum in data) {
                row.addText(
                    VehicleMonitor.shared[datum] ?: carContext.getString(R.string.datum_missing)
                )
            }
            list.addItem(row.build())
        }
        return ListTemplate.Builder()
            .setSingleList(list.build())
            .setTitle(carContext.getString(R.string.car_data))
            .setHeaderAction(Action.BACK)
            .build()
    }

    private companion object {
        const val REFRESH_MS = 2_000L

        val rows = listOf(
            listOf(CarDatum.MODEL),
            listOf(CarDatum.SPEED),
            listOf(CarDatum.FUEL),
            listOf(CarDatum.ODOMETER),
            listOf(CarDatum.POSITION, CarDatum.COMPASS),
            listOf(CarDatum.ACCELEROMETER, CarDatum.GYROSCOPE),
        )
    }
}
