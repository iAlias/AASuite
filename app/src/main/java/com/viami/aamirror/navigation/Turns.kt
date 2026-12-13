package com.viami.aamirror.navigation

import androidx.car.app.model.CarIcon
import androidx.car.app.model.DateTimeWithZone
import androidx.car.app.model.Distance
import androidx.car.app.navigation.model.Maneuver
import androidx.car.app.navigation.model.RoutingInfo
import androidx.car.app.navigation.model.Step
import androidx.car.app.navigation.model.TravelEstimate
import androidx.core.graphics.drawable.IconCompat
import com.google.android.libraries.mapsplatform.turnbyturn.model.NavInfo
import com.google.android.libraries.mapsplatform.turnbyturn.model.NavState
import java.time.ZonedDateTime
import com.google.android.libraries.mapsplatform.turnbyturn.model.Maneuver as Turn

/** The navigator's next turn in the words of Android Auto, which draws it above the map. */
object Turns {

    fun routing(info: NavInfo?): RoutingInfo? {
        info ?: return null
        if (info.navState == NavState.REROUTING) return RoutingInfo.Builder().setLoading(true).build()
        val step = info.currentStep ?: return null
        val exit = step.roundaboutTurnNumber?.takeIf { it > 0 }
        // Android Auto refuses a numbered roundabout without its number.
        val type = when (val type = type(step.maneuver)) {
            Maneuver.TYPE_ROUNDABOUT_ENTER_AND_EXIT_CW ->
                if (exit == null) Maneuver.TYPE_ROUNDABOUT_ENTER_CW else type
            Maneuver.TYPE_ROUNDABOUT_ENTER_AND_EXIT_CCW ->
                if (exit == null) Maneuver.TYPE_ROUNDABOUT_ENTER_CCW else type
            else -> type
        }
        val maneuver = Maneuver.Builder(type).apply {
            if (type == Maneuver.TYPE_ROUNDABOUT_ENTER_AND_EXIT_CW ||
                type == Maneuver.TYPE_ROUNDABOUT_ENTER_AND_EXIT_CCW
            ) exit?.let(::setRoundaboutExitNumber)
            step.maneuverBitmap?.let { setIcon(CarIcon.Builder(IconCompat.createWithBitmap(it)).build()) }
        }.build()
        val car = Step.Builder(step.fullInstructionText.orEmpty())
            .setManeuver(maneuver)
            .apply { step.fullRoadName?.let(::setRoad) }
            .build()
        return RoutingInfo.Builder()
            .setCurrentStep(car, distance(info.distanceToCurrentStepMeters ?: 0))
            .build()
    }

    fun estimate(info: NavInfo?): TravelEstimate? {
        val seconds = info?.timeToFinalDestinationSeconds ?: return null
        val meters = info.distanceToFinalDestinationMeters ?: return null
        val arrival = DateTimeWithZone.create(ZonedDateTime.now().plusSeconds(seconds.toLong()))
        return TravelEstimate.Builder(distance(meters), arrival)
            .setRemainingTimeSeconds(seconds.toLong())
            .build()
    }

    /** Metres rounded as a driver reads them, kilometres past one. */
    private fun distance(meters: Int): Distance = when {
        meters >= 10_000 -> Distance.create(Math.round(meters / 1000.0).toDouble(), Distance.UNIT_KILOMETERS)
        meters >= 1_000 -> Distance.create(Math.round(meters / 100.0) / 10.0, Distance.UNIT_KILOMETERS_P1)
        else -> Distance.create(Math.round(meters / 10.0) * 10.0, Distance.UNIT_METERS)
    }

    /** Straight on to U-turn, clockwise on the odd numbers and the other way on the even. */
    private val ROUNDABOUT_TURNS = Turn.ROUNDABOUT_STRAIGHT_CLOCKWISE..Turn.ROUNDABOUT_U_TURN_COUNTERCLOCKWISE

    /** Close enough: the picture comes from the navigator, the type is for the car's own displays. */
    private fun type(turn: Int): Int = when (turn) {
        Turn.DEPART -> Maneuver.TYPE_DEPART
        Turn.DESTINATION -> Maneuver.TYPE_DESTINATION
        Turn.DESTINATION_LEFT -> Maneuver.TYPE_DESTINATION_LEFT
        Turn.DESTINATION_RIGHT -> Maneuver.TYPE_DESTINATION_RIGHT
        Turn.STRAIGHT -> Maneuver.TYPE_STRAIGHT
        Turn.TURN_LEFT -> Maneuver.TYPE_TURN_NORMAL_LEFT
        Turn.TURN_RIGHT -> Maneuver.TYPE_TURN_NORMAL_RIGHT
        Turn.TURN_KEEP_LEFT -> Maneuver.TYPE_KEEP_LEFT
        Turn.TURN_KEEP_RIGHT -> Maneuver.TYPE_KEEP_RIGHT
        Turn.TURN_SLIGHT_LEFT -> Maneuver.TYPE_TURN_SLIGHT_LEFT
        Turn.TURN_SLIGHT_RIGHT -> Maneuver.TYPE_TURN_SLIGHT_RIGHT
        Turn.TURN_SHARP_LEFT -> Maneuver.TYPE_TURN_SHARP_LEFT
        Turn.TURN_SHARP_RIGHT -> Maneuver.TYPE_TURN_SHARP_RIGHT
        Turn.TURN_U_TURN_CLOCKWISE -> Maneuver.TYPE_U_TURN_RIGHT
        Turn.TURN_U_TURN_COUNTERCLOCKWISE -> Maneuver.TYPE_U_TURN_LEFT
        Turn.MERGE_LEFT -> Maneuver.TYPE_MERGE_LEFT
        Turn.MERGE_RIGHT -> Maneuver.TYPE_MERGE_RIGHT
        Turn.MERGE_UNSPECIFIED -> Maneuver.TYPE_MERGE_SIDE_UNSPECIFIED
        Turn.FORK_LEFT -> Maneuver.TYPE_FORK_LEFT
        Turn.FORK_RIGHT -> Maneuver.TYPE_FORK_RIGHT
        Turn.ON_RAMP_LEFT, Turn.ON_RAMP_KEEP_LEFT -> Maneuver.TYPE_ON_RAMP_NORMAL_LEFT
        Turn.ON_RAMP_RIGHT, Turn.ON_RAMP_KEEP_RIGHT, Turn.ON_RAMP_UNSPECIFIED -> Maneuver.TYPE_ON_RAMP_NORMAL_RIGHT
        Turn.ON_RAMP_SLIGHT_LEFT -> Maneuver.TYPE_ON_RAMP_SLIGHT_LEFT
        Turn.ON_RAMP_SLIGHT_RIGHT -> Maneuver.TYPE_ON_RAMP_SLIGHT_RIGHT
        Turn.ON_RAMP_SHARP_LEFT -> Maneuver.TYPE_ON_RAMP_SHARP_LEFT
        Turn.ON_RAMP_SHARP_RIGHT -> Maneuver.TYPE_ON_RAMP_SHARP_RIGHT
        Turn.ON_RAMP_U_TURN_CLOCKWISE -> Maneuver.TYPE_ON_RAMP_U_TURN_RIGHT
        Turn.ON_RAMP_U_TURN_COUNTERCLOCKWISE -> Maneuver.TYPE_ON_RAMP_U_TURN_LEFT
        Turn.OFF_RAMP_LEFT, Turn.OFF_RAMP_KEEP_LEFT, Turn.OFF_RAMP_SHARP_LEFT,
        Turn.OFF_RAMP_U_TURN_COUNTERCLOCKWISE -> Maneuver.TYPE_OFF_RAMP_NORMAL_LEFT
        Turn.OFF_RAMP_RIGHT, Turn.OFF_RAMP_KEEP_RIGHT, Turn.OFF_RAMP_SHARP_RIGHT,
        Turn.OFF_RAMP_U_TURN_CLOCKWISE, Turn.OFF_RAMP_UNSPECIFIED -> Maneuver.TYPE_OFF_RAMP_NORMAL_RIGHT
        Turn.OFF_RAMP_SLIGHT_LEFT -> Maneuver.TYPE_OFF_RAMP_SLIGHT_LEFT
        Turn.OFF_RAMP_SLIGHT_RIGHT -> Maneuver.TYPE_OFF_RAMP_SLIGHT_RIGHT
        Turn.ROUNDABOUT_CLOCKWISE -> Maneuver.TYPE_ROUNDABOUT_ENTER_CW
        Turn.ROUNDABOUT_COUNTERCLOCKWISE -> Maneuver.TYPE_ROUNDABOUT_ENTER_CCW
        Turn.ROUNDABOUT_EXIT_CLOCKWISE -> Maneuver.TYPE_ROUNDABOUT_EXIT_CW
        Turn.ROUNDABOUT_EXIT_COUNTERCLOCKWISE -> Maneuver.TYPE_ROUNDABOUT_EXIT_CCW
        Turn.FERRY_BOAT -> Maneuver.TYPE_FERRY_BOAT
        Turn.FERRY_TRAIN -> Maneuver.TYPE_FERRY_TRAIN
        Turn.NAME_CHANGE -> Maneuver.TYPE_NAME_CHANGE
        else -> when {
            turn in ROUNDABOUT_TURNS && turn % 2 == 0 -> Maneuver.TYPE_ROUNDABOUT_ENTER_AND_EXIT_CCW
            turn in ROUNDABOUT_TURNS -> Maneuver.TYPE_ROUNDABOUT_ENTER_AND_EXIT_CW
            else -> Maneuver.TYPE_UNKNOWN
        }
    }
}
