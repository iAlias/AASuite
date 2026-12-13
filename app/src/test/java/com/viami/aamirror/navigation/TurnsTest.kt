package com.viami.aamirror.navigation

import androidx.car.app.model.Distance
import androidx.car.app.navigation.model.Maneuver
import com.google.android.libraries.mapsplatform.turnbyturn.model.NavInfo
import com.google.android.libraries.mapsplatform.turnbyturn.model.NavState
import com.google.android.libraries.mapsplatform.turnbyturn.model.StepInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import com.google.android.libraries.mapsplatform.turnbyturn.model.Maneuver as Turn

class TurnsTest {

    private fun info(turn: Int, exit: Int? = null, meters: Int = 250) = NavInfo.builder()
        .setNavState(NavState.ENROUTE)
        .setCurrentStep(
            StepInfo.builder()
                .setManeuver(turn)
                .setRoundaboutTurnNumber(exit)
                .setFullInstructionText("Svolta a destra in Via Roma")
                .setFullRoadName("Via Roma")
                .build()
        )
        .setDistanceToCurrentStepMeters(meters)
        .setTimeToFinalDestinationSeconds(600)
        .setDistanceToFinalDestinationMeters(12_345)
        .build()

    private fun maneuver(info: NavInfo) = Turns.routing(info)!!.currentStep!!.maneuver!!

    @Test
    fun `a plain turn keeps its side`() {
        assertEquals(Maneuver.TYPE_TURN_NORMAL_RIGHT, maneuver(info(Turn.TURN_RIGHT)).type)
        assertEquals(Maneuver.TYPE_U_TURN_LEFT, maneuver(info(Turn.TURN_U_TURN_COUNTERCLOCKWISE)).type)
    }

    @Test
    fun `a roundabout gives its exit, or just the way round without one`() {
        val second = maneuver(info(Turn.ROUNDABOUT_RIGHT_COUNTERCLOCKWISE, exit = 2))
        assertEquals(Maneuver.TYPE_ROUNDABOUT_ENTER_AND_EXIT_CCW, second.type)
        assertEquals(2, second.roundaboutExitNumber)
        assertEquals(Maneuver.TYPE_ROUNDABOUT_ENTER_AND_EXIT_CW, maneuver(info(Turn.ROUNDABOUT_STRAIGHT_CLOCKWISE, 1)).type)
        assertEquals(Maneuver.TYPE_ROUNDABOUT_ENTER_CW, maneuver(info(Turn.ROUNDABOUT_LEFT_CLOCKWISE)).type)
    }

    @Test
    fun `distances read as a driver reads them`() {
        assertEquals(250.0, Turns.routing(info(Turn.STRAIGHT, meters = 247))!!.currentDistance!!.displayDistance, 0.0)
        val km = Turns.routing(info(Turn.STRAIGHT, meters = 1_480))!!.currentDistance!!
        assertEquals(1.5, km.displayDistance, 0.0)
        assertEquals(Distance.UNIT_KILOMETERS_P1, km.displayUnit)
        val left = Turns.estimate(info(Turn.STRAIGHT))!!
        assertEquals(12.0, left.remainingDistance!!.displayDistance, 0.0)
        assertEquals(600L, left.remainingTimeSeconds)
    }

    @Test
    fun `rerouting shows the wait, and no step shows nothing`() {
        val rerouting = NavInfo.builder().setNavState(NavState.REROUTING).build()
        assertTrue(Turns.routing(rerouting)!!.isLoading)
        assertNull(Turns.routing(NavInfo.builder().setNavState(NavState.STOPPED).build()))
        assertNull(Turns.routing(null))
    }
}
