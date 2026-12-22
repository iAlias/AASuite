package com.viami.aamirror.core

import org.json.JSONObject
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot

/** One instruction: what to do [at] so many metres from the start. */
data class RouteStep(
    val at: Double,
    /** OSRM's words: "turn", "fork", "roundabout"... and "slight left", "uturn"... */
    val type: String,
    val modifier: String,
    val exit: Int?,
    val road: String,
    /** Seconds from here to the next one. */
    val seconds: Double,
) {
    /** The road goes on: nothing to tell the driver. */
    val silent: Boolean
        get() = type == "depart" || type == "notification" || type == "new name" ||
            type == "exit roundabout" || type == "exit rotary" ||
            (type == "continue" && modifier == "straight")
}

/** Where a car is on a [Route]: metres from the start, and metres off the road. */
data class OnRoute(val along: Double, val off: Double)

/** The way to a place, as the routing server gave it. */
class Route(val points: List<Pair<Double, Double>>, val steps: List<RouteStep>) {

    /** Metres from the start to each point. */
    private val marks = DoubleArray(points.size).also { marks ->
        for (i in 1 until points.size) marks[i] = marks[i - 1] + metres(points[i - 1], points[i])
    }
    val length: Double get() = marks.last()

    /** The nearest bit of road close ahead of [from]; anywhere further on only if that is far. */
    fun locate(latitude: Double, longitude: Double, from: Double): OnRoute {
        val near = nearest(latitude, longitude, from - BACK, from + AHEAD)
        if (near != null && near.off < FAR) return near
        val rest = nearest(latitude, longitude, from - BACK, length)
        return listOfNotNull(near, rest).minByOrNull { it.off } ?: OnRoute(from, Double.MAX_VALUE)
    }

    private fun nearest(latitude: Double, longitude: Double, from: Double, to: Double): OnRoute? {
        var best: OnRoute? = null
        val east = METRES_PER_DEGREE * cos(latitude * PI / 180)
        for (i in 1 until points.size) {
            if (marks[i] < from || marks[i - 1] > to) continue
            val ax = (points[i - 1].second - longitude) * east
            val ay = (points[i - 1].first - latitude) * METRES_PER_DEGREE
            val bx = (points[i].second - longitude) * east
            val by = (points[i].first - latitude) * METRES_PER_DEGREE
            val square = (bx - ax) * (bx - ax) + (by - ay) * (by - ay)
            val share = if (square == 0.0) 0.0
            else (-(ax * (bx - ax) + ay * (by - ay)) / square).coerceIn(0.0, 1.0)
            val off = hypot(ax + share * (bx - ax), ay + share * (by - ay))
            if (best == null || off < best.off) {
                best = OnRoute(marks[i - 1] + share * (marks[i] - marks[i - 1]), off)
            }
        }
        return best
    }

    /** The next thing to tell the driver. */
    fun next(along: Double): RouteStep? = steps.firstOrNull { it.at > along && !it.silent }

    fun secondsLeft(along: Double): Double = steps.withIndex().sumOf { (i, step) ->
        val end = steps.getOrNull(i + 1)?.at ?: length
        when {
            step.at >= along -> step.seconds
            end <= along || end <= step.at -> 0.0
            else -> step.seconds * (end - along) / (end - step.at)
        }
    }

    companion object {
        private const val METRES_PER_DEGREE = 111_195.0
        private const val BACK = 100.0
        private const val AHEAD = 1_500.0

        /** Further than this from the line, the car is on another road. */
        const val FAR = 50.0

        private fun metres(a: Pair<Double, Double>, b: Pair<Double, Double>) = hypot(
            (b.first - a.first) * METRES_PER_DEGREE,
            (b.second - a.second) * METRES_PER_DEGREE * cos((a.first + b.first) / 2 * PI / 180),
        )

        /** Reads an OSRM answer; null when it knows no way. */
        fun parse(answer: String): Route? {
            val json = JSONObject(answer)
            if (json.optString("code") != "Ok") return null
            val route = json.getJSONArray("routes").getJSONObject(0)
            val line = route.getJSONObject("geometry").getJSONArray("coordinates")
            val points = List(line.length()) { i ->
                line.getJSONArray(i).let { it.getDouble(1) to it.getDouble(0) }
            }
            if (points.size < 2) return null
            val raw = route.getJSONArray("legs").getJSONObject(0).getJSONArray("steps")
            val total = (0 until raw.length()).sumOf { raw.getJSONObject(it).getDouble("distance") }
            // The server measures a little differently: brought to the same scale.
            val scale = if (total > 0) Route(points, emptyList()).length / total else 1.0
            var at = 0.0
            val steps = List(raw.length()) { i ->
                val step = raw.getJSONObject(i)
                val maneuver = step.getJSONObject("maneuver")
                RouteStep(
                    at = at,
                    type = maneuver.optString("type"),
                    modifier = maneuver.optString("modifier"),
                    exit = maneuver.optInt("exit").takeIf { it > 0 },
                    road = step.optString("name").ifEmpty { step.optString("ref") },
                    seconds = step.getDouble("duration"),
                ).also { at += step.getDouble("distance") * scale }
            }
            return Route(points, steps)
        }
    }
}
