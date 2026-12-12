package com.viami.aamirror.core

/**
 * The car's real consumption, from the road covered while its fuel level
 * drops. Only as fine as the gauge, hence the long wait for a first result.
 */
class TankMeter(var km: Float = 0f, var percent: Float = 0f) {

    private var last: Float? = null

    /** [stepKm] more kilometres, and the fuel level after them. */
    fun add(stepKm: Float, level: Float) {
        val drop = (last ?: level) - level
        last = level
        km += stepKm
        // Fuel sloshing about goes up as much as down, and adds up to nothing.
        if (drop > -REFUEL) percent += drop
        if (percent > ENOUGH) {
            // Old driving counts less and less.
            km /= 2
            percent /= 2
        }
    }

    fun kmPerLitre(tankLitres: Float): Float? {
        if (percent < MIN_PERCENT) return null
        return (km / (percent / 100f * tankLitres)).takeIf { it in PLAUSIBLE }
    }

    companion object {
        /** A level going up this much at once is a visit to the pump. */
        private const val REFUEL = 5f
        private const val MIN_PERCENT = 20f
        private const val ENOUGH = 200f

        /** Outside this the tank size or the gauge must be wrong. */
        val PLAUSIBLE = 4f..50f
    }
}
