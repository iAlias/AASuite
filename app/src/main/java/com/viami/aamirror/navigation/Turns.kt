package com.viami.aamirror.navigation

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import androidx.car.app.model.CarIcon
import androidx.car.app.model.DateTimeWithZone
import androidx.car.app.model.Distance
import androidx.car.app.navigation.model.Maneuver
import androidx.car.app.navigation.model.RoutingInfo
import androidx.car.app.navigation.model.Step
import androidx.car.app.navigation.model.TravelEstimate
import androidx.core.graphics.drawable.IconCompat
import com.viami.aamirror.core.RouteStep
import com.viami.aamirror.core.TurnWords
import java.time.ZonedDateTime

/** The next turn in the words of Android Auto, which draws it above the map. */
object Turns {

    fun routing(now: Guidance?): RoutingInfo? {
        now ?: return null
        val step = now.step ?: return RoutingInfo.Builder().setLoading(true).build()
        val type = type(step)
        val maneuver = Maneuver.Builder(type).apply {
            if (type == Maneuver.TYPE_ROUNDABOUT_ENTER_AND_EXIT_CCW) setRoundaboutExitNumber(step.exit!!)
            setIcon(CarIcon.Builder(IconCompat.createWithBitmap(picture(step))).build())
        }.build()
        val car = Step.Builder(TurnWords.of(step))
            .setManeuver(maneuver)
            .apply { if (step.road.isNotEmpty()) setRoad(step.road) }
            .build()
        return RoutingInfo.Builder().setCurrentStep(car, distance(now.toStep)).build()
    }

    fun estimate(now: Guidance?): TravelEstimate? {
        if (now?.step == null) return null
        val arrival = DateTimeWithZone.create(ZonedDateTime.now().plusSeconds(now.seconds.toLong()))
        return TravelEstimate.Builder(distance(now.metres), arrival)
            .setRemainingTimeSeconds(now.seconds.toLong())
            .build()
    }

    /** Metres rounded as a driver reads them, kilometres past one. */
    internal fun distance(metres: Double): Distance = when {
        metres >= 9_950 -> Distance.create(Math.round(metres / 1000).toDouble(), Distance.UNIT_KILOMETERS)
        metres >= 995 -> Distance.create(Math.round(metres / 100) / 10.0, Distance.UNIT_KILOMETERS_P1)
        else -> Distance.create(Math.round(metres / 10) * 10.0, Distance.UNIT_METERS)
    }

    /** For the car's own displays; Android Auto shows the picture. */
    internal fun type(step: RouteStep): Int {
        val left = step.modifier.endsWith("left")
        val right = step.modifier.endsWith("right")
        fun side(onLeft: Int, onRight: Int, neither: Int) =
            if (left) onLeft else if (right) onRight else neither
        return when (step.type) {
            "arrive" -> side(
                Maneuver.TYPE_DESTINATION_LEFT, Maneuver.TYPE_DESTINATION_RIGHT, Maneuver.TYPE_DESTINATION,
            )
            // ponytail: drives on the right; a country on the left would need the other way round.
            "roundabout", "rotary" ->
                if (step.exit == null) Maneuver.TYPE_ROUNDABOUT_ENTER_CCW
                else Maneuver.TYPE_ROUNDABOUT_ENTER_AND_EXIT_CCW
            "fork" -> side(Maneuver.TYPE_FORK_LEFT, Maneuver.TYPE_FORK_RIGHT, Maneuver.TYPE_STRAIGHT)
            "merge" -> side(
                Maneuver.TYPE_MERGE_LEFT, Maneuver.TYPE_MERGE_RIGHT, Maneuver.TYPE_MERGE_SIDE_UNSPECIFIED,
            )
            "on ramp" -> side(
                Maneuver.TYPE_ON_RAMP_NORMAL_LEFT, Maneuver.TYPE_ON_RAMP_NORMAL_RIGHT, Maneuver.TYPE_STRAIGHT,
            )
            "off ramp" -> side(
                Maneuver.TYPE_OFF_RAMP_NORMAL_LEFT, Maneuver.TYPE_OFF_RAMP_NORMAL_RIGHT, Maneuver.TYPE_STRAIGHT,
            )
            else -> when (step.modifier) {
                "uturn" -> Maneuver.TYPE_U_TURN_LEFT
                "sharp left" -> Maneuver.TYPE_TURN_SHARP_LEFT
                "sharp right" -> Maneuver.TYPE_TURN_SHARP_RIGHT
                "slight left" -> Maneuver.TYPE_TURN_SLIGHT_LEFT
                "slight right" -> Maneuver.TYPE_TURN_SLIGHT_RIGHT
                else -> side(
                    Maneuver.TYPE_TURN_NORMAL_LEFT, Maneuver.TYPE_TURN_NORMAL_RIGHT, Maneuver.TYPE_STRAIGHT,
                )
            }
        }
    }

    private val ANGLES = mapOf(
        "slight right" to 45f, "right" to 90f, "sharp right" to 135f, "uturn" to -170f,
        "slight left" to -45f, "left" to -90f, "sharp left" to -135f,
    )

    /** The same one is asked for every second. */
    private var pictured: Pair<RouteStep, Bitmap>? = null

    /** A stem and an arrow the way to go; a ring in the middle for a roundabout, a dot to arrive. */
    private fun picture(step: RouteStep): Bitmap {
        pictured?.let { (of, bitmap) -> if (of === step) return bitmap }
        val bitmap = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 14f
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        if (step.type == "arrive") {
            canvas.drawCircle(64f, 64f, 36f, line)
            canvas.drawCircle(64f, 64f, 8f, line)
        } else {
            val ring = if (step.type == "roundabout" || step.type == "rotary") 20f else 0f
            canvas.drawLine(64f, 120f, 64f, 64f + ring, line)
            if (ring > 0) canvas.drawCircle(64f, 64f, ring, line)
            canvas.rotate(ANGLES[step.modifier] ?: 0f, 64f, 64f)
            canvas.drawPath(Path().apply {
                moveTo(64f, 64f - ring)
                lineTo(64f, 14f)
                moveTo(44f, 34f)
                lineTo(64f, 14f)
                lineTo(84f, 34f)
            }, line)
        }
        pictured = step to bitmap
        return bitmap
    }
}
