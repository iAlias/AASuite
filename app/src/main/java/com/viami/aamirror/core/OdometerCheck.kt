package com.viami.aamirror.core

/**
 * Sets the kilometres added up from the speed right by the car's odometer.
 * That one moves in steps, as long as a kilometre on some cars: it can be
 * trusted only at the moment it changes, and from one change to another.
 */
class OdometerCheck {

    private var last: Float? = null
    private var start: Float? = null
    private var tripAtStart = 0f

    /** How many kilometres [tripKm] lacks, or has too many of when negative. */
    fun missing(odometerKm: Float, tripKm: Float): Float {
        val before = last
        last = odometerKm
        if (before == null || odometerKm == before) return 0f
        val from = start
        // Driven without the app: start again from here.
        if (from == null || odometerKm - before !in 0f..MAX_STEP_KM) {
            start = odometerKm
            tripAtStart = tripKm
            return 0f
        }
        val driven = odometerKm - from
        return if (driven < MIN_KM) 0f else driven - (tripKm - tripAtStart)
    }

    /** A new trip counts from zero. */
    fun forget() {
        start = null
    }

    private companion object {
        const val MAX_STEP_KM = 5f
        const val MIN_KM = 1f
    }
}
