package com.viami.aamirror.vehicle

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.location.Location
import android.location.LocationManager
import android.location.altitude.AltitudeConverter
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.car.app.CarContext
import androidx.car.app.hardware.CarHardwareManager
import androidx.car.app.hardware.common.CarValue
import androidx.car.app.hardware.common.OnCarDataAvailableListener
import androidx.car.app.hardware.info.Accelerometer
import androidx.car.app.hardware.info.CarHardwareLocation
import androidx.car.app.hardware.info.CarInfo
import androidx.car.app.hardware.info.CarSensors
import androidx.car.app.hardware.info.Compass
import androidx.car.app.hardware.info.EnergyLevel
import androidx.car.app.hardware.info.Gyroscope
import androidx.car.app.hardware.info.Mileage
import androidx.car.app.hardware.info.Model
import androidx.car.app.hardware.info.Speed
import androidx.core.content.ContextCompat
import androidx.core.location.LocationListenerCompat
import com.viami.aamirror.R
import com.viami.aamirror.car.MirrorCarAppService
import com.viami.aamirror.core.FuelEstimate
import com.viami.aamirror.core.OdometerCheck
import com.viami.aamirror.core.Slope
import com.viami.aamirror.core.TankMeter
import com.viami.aamirror.core.Trip
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import java.io.IOException
import java.util.concurrent.Executors

/** What a car may share with Android Auto; each one shares what it likes. */
enum class CarDatum(val label: Int) {
    MODEL(R.string.datum_model),
    SPEED(R.string.datum_speed),
    FUEL(R.string.datum_fuel),
    ODOMETER(R.string.datum_odometer),
    POSITION(R.string.datum_position),
    COMPASS(R.string.datum_compass),
    ACCELEROMETER(R.string.datum_accelerometer),
    GYROSCOPE(R.string.datum_gyroscope),
}

/** Everything known about the car right now; null is "nobody tells". */
data class VehicleState(
    val carKmh: Float? = null,
    val gpsKmh: Float? = null,
    val fuelPercent: Float? = null,
    val rangeKm: Float? = null,
    /** The car's own reserve light. */
    val fuelLow: Boolean? = null,
    val odometerKm: Float? = null,
    val altitude: Float? = null,
    /** The way the car is going, and the way it points by its compass. */
    val bearing: Float? = null,
    val heading: Float? = null,
    /** Rise over run: 0.05 is a 5% climb. */
    val slope: Float? = null,
    val litresPerHour: Float? = null,
    /** What the car usually does, and whether that is only a guess. */
    val usualKmPerLitre: Float = VehicleMonitor.GUESS_KM_PER_LITRE,
    val usualIsGuess: Boolean = true,
    val trip: Trip = Trip(),
) {
    /** The car's own figure first: it is the one its speedometer shows. */
    val kmh: Float? get() = carKmh ?: gpsKmh

    val kmPerLitre: Float?
        get() = kmh?.let { v -> litresPerHour?.let { FuelEstimate.kmPerLitre(v, it) } }
}

/**
 * Gathers the car's data and adds up the trip. Android Auto gives speed, fuel,
 * odometer and position, if the car shares them; the phone's GPS stands in
 * for the position and the speed. Consumption is worked out from the speed
 * and the slope, see [FuelEstimate]. Runs until the Android Auto session
 * ends, so the trip adds up with any mode on screen.
 */
object VehicleMonitor {

    private const val TAG = "VehicleMonitor"
    private const val CAR_SPEED = "com.google.android.gms.permission.CAR_SPEED"
    private const val CAR_FUEL = "com.google.android.gms.permission.CAR_FUEL"
    private const val CAR_MILEAGE = "com.google.android.gms.permission.CAR_MILEAGE"

    /** An ordinary car, until told better. */
    const val GUESS_KM_PER_LITRE = 15f

    private const val TICK_MS = 1000L
    private const val SAVE_EVERY = 10

    /** A position older than this says nothing about the speed. */
    private const val GPS_FRESH_MS = 4_000L

    /** Slower than this it is the GPS wandering about, not the car. */
    private const val GPS_STILL_KMH = 2f
    private const val BEARING_KMH = 6f

    /** Asked for on the phone's screen, from the car or from the setup. */
    val permissions =
        listOf(CAR_SPEED, CAR_FUEL, CAR_MILEAGE, Manifest.permission.ACCESS_FINE_LOCATION)

    fun missingPermissions(context: Context) = permissions.filterNot { context.holds(it) }

    private val mutableState = MutableStateFlow(VehicleState())
    val state: StateFlow<VehicleState> = mutableState

    var config = VehicleConfig()

    /** What the car is sharing, in words. */
    var shared: Map<CarDatum, String> = emptyMap()
        private set

    /** The dashboard also shows altitude and direction, which only GPS knows. */
    var dashboardOpen = false

    /** The map needs the position even when the car tells its speed. */
    var mapOpen = false

    /** Where the car is, for the map and the navigator. */
    private val mutableFix = MutableStateFlow<Location?>(null)
    val fix: StateFlow<Location?> = mutableFix

    /** What the running sources were started with. */
    private var running: List<Any>? = null
    private var context: Context? = null
    private var carInfo: CarInfo? = null
    private var carSensors: CarSensors? = null
    private var store: TripStore? = null
    private var trip = Trip()
    private var tank = TankMeter()
    private val estimate = FuelEstimate()
    private val odometer = OdometerCheck()

    private var gpsOn = false
    private var lastFix: Location?
        get() = mutableFix.value
        set(value) {
            mutableFix.value = value
        }

    /** When the car's own GPS last told the speed. */
    private var carFixMs = 0L

    /** The height by the phone's barometer: off by a lot, but finer than GPS at telling a slope. */
    private var pressureHeight: Float? = null
    private var pressureMs = 0L
    private val slopeByPressure = Slope(100f)
    private val slopeByGps = Slope(300f)
    private val altitudeWorker by lazy { Executors.newSingleThreadExecutor() }
    private var altitudes: Any? = null

    private val clock = Handler(Looper.getMainLooper())
    private var ticks = 0

    private val speedListener = OnCarDataAvailableListener<Speed> { speed ->
        val metresPerSecond =
            speed.displaySpeedMetersPerSecond.known() ?: speed.rawSpeedMetersPerSecond.known()
        val kmh = metresPerSecond?.let { it * 3.6f }
        mutableState.update { it.copy(carKmh = kmh) }
        note(CarDatum.SPEED, kmh?.let { "%.0f km/h".format(it) })
    }

    private val energyListener = OnCarDataAvailableListener<EnergyLevel> { energy ->
        val fuel = energy.fuelPercent.known()
        val range = energy.rangeRemainingMeters.known()?.let { it / 1000f }
        val low = energy.energyIsLow.known()
        mutableState.update { it.copy(fuelPercent = fuel, rangeKm = range, fuelLow = low) }
        val words = listOfNotNull(
            fuel?.let { "%.0f%%".format(it) },
            range?.let { context?.getString(R.string.datum_range, it) },
            low?.let {
                context?.getString(if (it) R.string.datum_reserve_on else R.string.datum_reserve_off)
            },
        )
        note(CarDatum.FUEL, words.joinToString().ifEmpty { null })
    }

    private val mileageListener = OnCarDataAvailableListener<Mileage> { mileage ->
        val km = mileage.odometerMeters.known()?.let { it / 1000f }
        mutableState.update { it.copy(odometerKm = km) }
        note(CarDatum.ODOMETER, km?.let { "%,.1f km".format(it) })
    }

    private val modelListener = OnCarDataAvailableListener<Model> { model ->
        val words = listOfNotNull(model.manufacturer.known(), model.name.known(), model.year.known())
        note(CarDatum.MODEL, words.joinToString(" ").ifBlank { null })
    }

    private val carLocationListener = OnCarDataAvailableListener<CarHardwareLocation> { data ->
        val fix = data.location.known()
        note(CarDatum.POSITION, fix?.let {
            context?.getString(
                if (it.hasSpeed()) R.string.datum_gps else R.string.datum_gps_no_speed
            )
        })
        // Without a speed it tells less than the phone does.
        if (fix != null && fix.hasSpeed()) {
            carFixMs = SystemClock.elapsedRealtime()
            // The car's clock is not the phone's.
            onLocation(Location(fix).apply {
                elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
            })
        }
    }

    private val compassListener = OnCarDataAvailableListener<Compass> { compass ->
        val degrees = compass.orientations.known()?.firstOrNull()?.let { (it % 360 + 360) % 360 }
        mutableState.update { it.copy(heading = degrees) }
        note(CarDatum.COMPASS, degrees?.let { "%.0f°".format(it) })
    }

    private val accelerometerListener = OnCarDataAvailableListener<Accelerometer> { data ->
        note(CarDatum.ACCELEROMETER, data.forces.known()?.joinToString("  ") { "%.1f".format(it) })
    }

    private val gyroscopeListener = OnCarDataAvailableListener<Gyroscope> { data ->
        note(CarDatum.GYROSCOPE, data.rotations.known()?.joinToString("  ") { "%.2f".format(it) })
    }

    /** The phone's position, unless the car tells its own. */
    private val locationListener = LocationListenerCompat { fix ->
        if (gpsOn && !carTellsPosition()) onLocation(fix)
    }

    private val pressureListener = object : SensorEventListener {
        override fun onSensorChanged(event: SensorEvent) {
            // The first value of some sensors is a zero: 44 km up.
            if (event.values[0] < 300f) return
            val height =
                SensorManager.getAltitude(SensorManager.PRESSURE_STANDARD_ATMOSPHERE, event.values[0])
            pressureHeight = pressureHeight?.let { it + (height - it) * 0.2f } ?: height
            pressureMs = SystemClock.elapsedRealtime()
        }

        override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) = Unit
    }

    /** Whether it adds up the trip, with or without the car's data. */
    val isRunning: Boolean get() = context != null

    /**
     * Starts whatever the permissions allow, if not running already. Without
     * the car's session, for the media card, there is only the phone's GPS.
     */
    fun start(context: Context) {
        config = VehicleConfig.load(context)
        val wanted = listOf(context, permissions.filter { context.holds(it) })
        if (wanted == running) {
            if (gpsOn) MirrorCarAppService.holdLocation()
            return
        }
        this.context?.let(::stop)
        running = wanted
        this.context = context
        val store = TripStore(context).also { store = it }
        trip = store.trip()
        tank = store.tank()
        if (context is CarContext) listenToCar(context)
        context.getSystemService(SensorManager::class.java).run {
            registerListener(
                pressureListener,
                getDefaultSensor(Sensor.TYPE_PRESSURE) ?: return@run,
                SensorManager.SENSOR_DELAY_NORMAL,
            )
        }
        clock.post(object : Runnable {
            override fun run() {
                if (running !== wanted) return
                tick(context)
                clock.postDelayed(this, TICK_MS)
            }
        })
    }

    /** [owner] is who started it: a session may end after the next one has begun. */
    fun stop(owner: Context) {
        if (owner !== context) return
        carInfo?.let { info ->
            askCar { info.removeSpeedListener(speedListener) }
            askCar { info.removeEnergyLevelListener(energyListener) }
            askCar { info.removeMileageListener(mileageListener) }
        }
        carInfo = null
        carSensors?.let { sensors ->
            askCar { sensors.removeCarHardwareLocationListener(carLocationListener) }
            askCar { sensors.removeCompassListener(compassListener) }
        }
        carSensors = null
        carFixMs = 0
        shared = emptyMap()
        owner.getSystemService(SensorManager::class.java).unregisterListener(pressureListener)
        pressureHeight = null
        watchGps(false, owner)
        MirrorCarAppService.releaseLocation()
        context = null
        running = null
        store?.save(trip, tank)
        store = null
        estimate.forget()
        odometer.forget()
        lastFix = null
        mutableState.value = VehicleState()
    }

    fun resetTrip() {
        trip = Trip()
        odometer.forget()
        store?.save(trip, tank)
        mutableState.update { it.copy(trip = trip) }
    }

    fun pickStyle(context: Context, name: String) {
        // Loaded again: the phone's form may have changed the rest.
        config = VehicleConfig.load(context).copy(style = name).also { it.save(context) }
    }

    fun showInterior(context: Context, wanted: Boolean) {
        config = VehicleConfig.load(context).copy(interior = wanted).also { it.save(context) }
    }

    /** Accelerometer and gyroscope only matter to whoever looks at them. */
    fun watchMotion(wanted: Boolean) {
        val sensors = carSensors ?: return
        val executor = ContextCompat.getMainExecutor(context ?: return)
        val rate = CarSensors.UPDATE_RATE_NORMAL
        if (wanted) {
            askCar { sensors.addAccelerometerListener(rate, executor, accelerometerListener) }
            askCar { sensors.addGyroscopeListener(rate, executor, gyroscopeListener) }
        } else {
            askCar { sensors.removeAccelerometerListener(accelerometerListener) }
            askCar { sensors.removeGyroscopeListener(gyroscopeListener) }
        }
    }

    /** Once a second: one more step of the trip. */
    private fun tick(context: Context) {
        watchGps((dashboardOpen || mapOpen || state.value.carKmh == null) && !carTellsPosition(), context)
        val fresh = lastFix?.let { it.ageMs() < GPS_FRESH_MS } == true
        // Kept until the session ends: once let go, it may not be given again.
        if (gpsOn && !fresh) MirrorCarAppService.holdLocation()
        if ((dashboardOpen || DashboardCard.on) && config.weather) {
            lastFix?.let { OpenMeteo.refresh(it.latitude, it.longitude) }
        }
        val now = state.value.let { if (fresh) it else it.copy(gpsKmh = null, bearing = null) }
        val measured = tank.kmPerLitre(config.tankLitres)
        val usual = measured ?: config.kmPerLitre ?: now.averageFromRange()
        val average = usual ?: GUESS_KM_PER_LITRE
        val kmh = now.kmh
        val slope = slope(kmh, if (fresh) lastFix else null)
        val litresPerHour = kmh?.let { estimate.litresPerHour(it, average, slope ?: 0f) }
        if (kmh == null || litresPerHour == null) {
            estimate.forget()
        } else {
            var next = trip.on(System.currentTimeMillis(), kmh, litresPerHour)
            if (next.km < trip.km) odometer.forget()
            now.odometerKm?.let {
                val missing = odometer.missing(it, next.km)
                if (missing != 0f) next = next.across(missing, missing / average, 0)
            }
            now.fuelPercent?.let { tank.add((next.km - trip.km).coerceAtLeast(0f), it) }
            trip = next
        }
        mutableState.update {
            it.copy(
                gpsKmh = now.gpsKmh,
                bearing = now.bearing,
                slope = slope,
                litresPerHour = litresPerHour,
                usualKmPerLitre = average,
                usualIsGuess = usual == null,
                trip = trip,
            )
        }
        if (++ticks % SAVE_EVERY == 0) store?.save(trip, tank)
    }

    /** One second further along the road. */
    private fun slope(kmh: Float?, fix: Location?): Float? {
        if (kmh == null) {
            slopeByPressure.forget()
            slopeByGps.forget()
            return null
        }
        val metres = if (kmh < FuelEstimate.MOVING_KMH) 0f else kmh / 3.6f
        val fresh = SystemClock.elapsedRealtime() - pressureMs < GPS_FRESH_MS
        val byPressure = pressureHeight?.takeIf { fresh }?.let { slopeByPressure.add(metres, it) }
        val byGps = fix?.takeIf(Location::hasAltitude)
            ?.let { slopeByGps.add(metres, it.altitude.toFloat()) }
        return byPressure ?: byGps
    }

    private fun carTellsPosition() =
        carFixMs != 0L && SystemClock.elapsedRealtime() - carFixMs < GPS_FRESH_MS

    private fun note(datum: CarDatum, words: String?) {
        shared = if (words == null) shared - datum else shared + (datum to words)
        val store = store ?: return
        if (words != null && datum.name !in store.shared) store.shared += datum.name
    }

    /** The car's computer knows its average too: it is behind the range it shows. */
    private fun VehicleState.averageFromRange(): Float? {
        val litres = (fuelPercent ?: return null) / 100f * config.tankLitres
        return (rangeKm ?: return null).div(litres).takeIf { it in TankMeter.PLAUSIBLE }
    }

    @SuppressLint("MissingPermission")
    private fun watchGps(wanted: Boolean, context: Context) {
        val on = wanted && context.holds(Manifest.permission.ACCESS_FINE_LOCATION)
        if (on == gpsOn) return
        gpsOn = on
        val manager = context.getSystemService(LocationManager::class.java)
        if (on && LocationManager.GPS_PROVIDER in manager.allProviders) {
            manager.requestLocationUpdates(
                LocationManager.GPS_PROVIDER, TICK_MS, 0f, locationListener, context.mainLooper
            )
        } else {
            manager.removeUpdates(locationListener)
            // Or the road driven meanwhile would count as a tunnel.
            if (!carTellsPosition()) lastFix = null
        }
    }

    private fun onLocation(fix: Location) {
        lastFix?.let { crossGap(it, fix) }
        lastFix = fix
        val kmh = if (fix.hasSpeed()) fix.speed * 3.6f else null
        mutableState.update {
            it.copy(
                gpsKmh = kmh?.let { v -> if (v < GPS_STILL_KMH) 0f else v },
                bearing = if (fix.hasBearing() && kmh != null && kmh > BEARING_KMH) fix.bearing
                else it.bearing,
            )
        }
        if (Build.VERSION.SDK_INT >= 34) {
            val phone = context?.applicationContext ?: return
            altitudeWorker.execute { readAltitude(fix, phone) }
        }
    }

    /** With no speed from the car, a tunnel is as long as the line between its ends. */
    private fun crossGap(before: Location, after: Location) {
        val ms = (after.elapsedRealtimeNanos - before.elapsedRealtimeNanos) / 1_000_000
        if (state.value.carKmh != null || ms < GPS_FRESH_MS) return
        val km = before.distanceTo(after) / 1000f
        val kmh = km / (ms / 3_600_000f)
        if (kmh in FuelEstimate.MOVING_KMH..200f) {
            trip = trip.across(km, km / state.value.usualKmPerLitre, ms)
        }
    }

    /**
     * Metres above the sea: GPS alone counts from an ideal globe, some 45 m
     * off in Italy. Older Android versions cannot tell, and show nothing.
     */
    @RequiresApi(34)
    private fun readAltitude(fix: Location, context: Context) {
        if (!fix.hasMslAltitude()) {
            val converter = altitudes as? AltitudeConverter
                ?: AltitudeConverter().also { altitudes = it }
            try {
                converter.addMslAltitudeToLocation(context, fix)
            } catch (e: IOException) {
                Log.w(TAG, "no altitude", e)
            } catch (e: IllegalArgumentException) {
                return // a position without altitude
            }
        }
        if (!fix.hasMslAltitude()) return
        val metres = fix.mslAltitudeMeters.toFloat()
        mutableState.update { if (lastFix != null) it.copy(altitude = metres) else it }
    }

    private fun listenToCar(context: CarContext) = askCar {
        val executor = ContextCompat.getMainExecutor(context)
        val rate = CarSensors.UPDATE_RATE_NORMAL
        val hardware = context.getCarService(CarHardwareManager::class.java)
        val info = hardware.carInfo.also { carInfo = it }
        askCar { info.fetchModel(executor, modelListener) }
        if (context.holds(CAR_SPEED)) askCar { info.addSpeedListener(executor, speedListener) }
        if (context.holds(CAR_FUEL)) askCar { info.addEnergyLevelListener(executor, energyListener) }
        if (context.holds(CAR_MILEAGE)) askCar { info.addMileageListener(executor, mileageListener) }
        val sensors = hardware.carSensors.also { carSensors = it }
        askCar { sensors.addCompassListener(rate, executor, compassListener) }
        if (context.holds(Manifest.permission.ACCESS_FINE_LOCATION)) {
            askCar { sensors.addCarHardwareLocationListener(rate, executor, carLocationListener) }
        }
    }

    /**
     * Android Auto may refuse any of this: older versions have no car data at
     * all, and a listener never added may not be removed. The dashboard goes on
     * with the other sources.
     */
    private fun askCar(call: () -> Unit) = try {
        call()
    } catch (e: RuntimeException) {
        Log.w(TAG, "no car data", e)
        Unit
    }

    private fun Location.ageMs() =
        (SystemClock.elapsedRealtimeNanos() - elapsedRealtimeNanos) / 1_000_000

    private fun Context.holds(permission: String) =
        ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED

    private fun <T> CarValue<T>.known(): T? = value.takeIf { status == CarValue.STATUS_SUCCESS }
}
