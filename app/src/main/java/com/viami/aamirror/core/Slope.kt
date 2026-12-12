package com.viami.aamirror.core

/**
 * How steep the road is, from the height gained along the last [stretch]
 * metres. Heights are rough (GPS) or drift with the wind (air pressure), so
 * the line through all the points counts, not the difference of two.
 */
class Slope(private val stretch: Float) {

    private class Point(val along: Float, val height: Float)

    private val points = ArrayDeque<Point>()
    private var along = 0f

    /**
     * [metres] further on the road is at [height]. Returns the rise over the
     * run, 0.05 for a 5% climb, or null until the stretch is long enough.
     */
    fun add(metres: Float, height: Float): Float? {
        // Standing still, the height wanders and the road does not.
        if (metres > 0f || points.isEmpty()) {
            along += metres
            points.addLast(Point(along, height))
            while (points.size > 2 && points[1].along <= along - stretch) points.removeFirst()
        }
        if (along - points.first().along < stretch) return null
        val middle = points.map { it.along }.average()
        val level = points.map { it.height }.average()
        val run = points.sumOf { (it.along - middle) * (it.along - middle) }
        val rise = points.sumOf { (it.along - middle) * (it.height - level) }
        return (rise / run).toFloat().coerceIn(-STEEPEST, STEEPEST)
    }

    /** The road in between is unknown. */
    fun forget() {
        points.clear()
        along = 0f
    }

    private companion object {
        /** Beyond this it is the sensor, not the road. */
        const val STEEPEST = 0.15f
    }
}
