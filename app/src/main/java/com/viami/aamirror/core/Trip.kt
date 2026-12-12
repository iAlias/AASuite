package com.viami.aamirror.core

/** The journey so far. [endMs] is when it was last heard of, by the phone's clock. */
data class Trip(
    val km: Float = 0f,
    val litres: Float = 0f,
    val movingMs: Long = 0,
    val maxKmh: Float = 0f,
    val endMs: Long? = null,
) {
    /** Null until there is enough road to average. */
    val kmPerLitre: Float? get() = if (km >= MIN_KM && litres > 0f) km / litres else null
    val averageKmh: Float? get() = if (km >= MIN_KM) km / (movingMs / MS_PER_HOUR) else null

    /** The trip once the car has gone on at this speed until [atMs]. */
    fun on(atMs: Long, kmh: Float, litresPerHour: Float): Trip {
        val elapsed = atMs - (endMs ?: atMs)
        if (elapsed > NEW_TRIP_MS) return Trip(endMs = atMs)
        if (elapsed !in 0..MAX_GAP_MS) return copy(endMs = atMs)
        val hours = elapsed / MS_PER_HOUR
        return copy(
            km = km + kmh * hours,
            litres = litres + litresPerHour * hours,
            movingMs = movingMs + if (kmh >= FuelEstimate.MOVING_KMH) elapsed else 0,
            maxKmh = maxOf(maxKmh, kmh),
            endMs = atMs,
        )
    }

    /** Road covered out of the satellites' sight, such as in a tunnel. */
    fun across(gapKm: Float, gapLitres: Float, gapMs: Long): Trip =
        copy(km = km + gapKm, litres = litres + gapLitres, movingMs = movingMs + gapMs)

    private companion object {
        const val MS_PER_HOUR = 3_600_000f

        /** Past this the speed in between is unknown. */
        const val MAX_GAP_MS = 5_000L

        /** A stop this long ends the journey; a fuel stop does not. */
        const val NEW_TRIP_MS = 30 * 60_000L

        /** Shorter than this the averages swing too much to mean anything. */
        const val MIN_KM = 1f
    }
}
