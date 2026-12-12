package com.viami.aamirror.core

/**
 * The fuel a car burns, worked out from the way it moves: rolling, pushing
 * the air aside, speeding up and climbing all take energy, and the engine
 * wastes a fixed amount on top. The figures are an ordinary family car's;
 * scaling the result to the average this very car is known to do makes it
 * its own.
 */
class FuelEstimate {

    /** The last few seconds, in m/s: a single reading is too rough to tell acceleration. */
    private val speeds = ArrayDeque<Float>()

    /**
     * Fuel in l/h. To be called once a second. [slope] is the rise over the
     * run of the road, 0 also when nobody can tell.
     */
    fun litresPerHour(kmh: Float, averageKmPerLitre: Float, slope: Float = 0f): Float =
        unscaled(kmh, slope) * UNSCALED_AVERAGE / averageKmPerLitre

    /** The speed was lost for a while: what came before says nothing about now. */
    fun forget() = speeds.clear()

    private fun unscaled(kmh: Float, slope: Float = 0f): Float {
        speeds.addLast(kmh / 3.6f)
        if (speeds.size > WINDOW) speeds.removeFirst()
        // Standing still counts as engine off: cars stop it at traffic lights,
        // and the average the result is scaled to already pays for the rest.
        if (kmh < MOVING_KMH) return 0f
        val speed = speeds.average().toFloat()
        val acceleration = (speeds.last() - speeds.first()) / (speeds.size - 1).coerceAtLeast(1)
        val force = ROLLING + DRAG * speed * speed + MASS * acceleration + WEIGHT * slope
        val power = force * speed
        // Slowing down, or downhill, the injectors are shut.
        if (power <= 0f) return 0f
        return (power / EFFICIENCY + LOSSES) / WATTS_PER_LITRE_PER_HOUR
    }

    companion object {
        /** Top of the scale: what a car reads while coasting. */
        const val MAX_KM_PER_LITRE = 30f

        /** Below this the car counts as standing still. */
        const val MOVING_KMH = 3f

        private const val WINDOW = 5
        private const val MASS = 1500f // kg, with some for the wheels' own spin
        private const val WEIGHT = 13_700f // N, of 1400 kg
        private const val ROLLING = 147f // N
        private const val DRAG = 0.43f // N per (m/s)²
        private const val EFFICIENCY = 0.36f
        private const val LOSSES = 8000f // W of fuel
        private const val WATTS_PER_LITRE_PER_HOUR = 8900f

        /** A bit of everything: town, country road, motorway. Target km/h, seconds to it, seconds at it. */
        private val MIXED_DRIVE = List(4) {
            listOf(Triple(50, 9, 25), Triple(0, 8, 15))
        }.flatten() + listOf(
            Triple(80, 14, 120), Triple(30, 10, 10), Triple(80, 10, 120),
            Triple(120, 14, 180), Triple(0, 25, 5),
        )

        /** The mixed drive's speed, second by second. */
        internal fun mixedDrive(): List<Float> {
            var from = 0f
            return MIXED_DRIVE.flatMap { (target, ramp, hold) ->
                val start = from
                from = target.toFloat()
                List(ramp) { start + (target - start) * (it + 1) / ramp } + List(hold) { from }
            }
        }

        private val UNSCALED_AVERAGE: Float by lazy {
            val drive = mixedDrive()
            val estimate = FuelEstimate()
            drive.sum() / drive.map { estimate.unscaled(it) }.sum()
        }

        /** Instant economy, or null when standing still. */
        fun kmPerLitre(kmh: Float, litresPerHour: Float): Float? = when {
            kmh < MOVING_KMH -> null
            litresPerHour * MAX_KM_PER_LITRE <= kmh -> MAX_KM_PER_LITRE
            else -> kmh / litresPerHour
        }
    }
}
