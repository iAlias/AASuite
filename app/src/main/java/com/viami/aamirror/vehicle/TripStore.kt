package com.viami.aamirror.vehicle

import android.content.Context
import com.viami.aamirror.core.TankMeter
import com.viami.aamirror.core.Trip

/** Keeps the trip and the fuel measurement when Android closes the app, as at a fuel stop. */
class TripStore(context: Context) {

    private val prefs = context.getSharedPreferences("trip", Context.MODE_PRIVATE)

    fun save(trip: Trip, tank: TankMeter) = prefs.edit()
        .putFloat("km", trip.km)
        .putFloat("litres", trip.litres)
        .putLong("movingMs", trip.movingMs)
        .putFloat("maxKmh", trip.maxKmh)
        .putLong("endMs", trip.endMs ?: 0)
        .putFloat("tankKm", tank.km)
        .putFloat("tankPercent", tank.percent)
        .apply()

    fun trip() = Trip(
        km = prefs.getFloat("km", 0f),
        litres = prefs.getFloat("litres", 0f),
        movingMs = prefs.getLong("movingMs", 0),
        maxKmh = prefs.getFloat("maxKmh", 0f),
        endMs = prefs.getLong("endMs", 0).takeIf { it > 0 },
    )

    /** What the car has shared so far, by the names of [CarDatum]. */
    var shared: Set<String>
        get() = prefs.getStringSet("shared", null).orEmpty()
        set(value) = prefs.edit().putStringSet("shared", value).apply()

    fun tank() = TankMeter(prefs.getFloat("tankKm", 0f), prefs.getFloat("tankPercent", 0f))
}
