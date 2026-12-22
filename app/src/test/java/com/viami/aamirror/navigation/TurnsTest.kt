package com.viami.aamirror.navigation

import androidx.car.app.model.Distance
import androidx.car.app.navigation.model.Maneuver
import com.viami.aamirror.core.Place
import com.viami.aamirror.core.RouteStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.util.Locale

class TurnsTest {

    private fun type(type: String, modifier: String, exit: Int? = null) =
        Turns.type(RouteStep(0.0, type, modifier, exit, "", 0.0))

    @Test
    fun `a turn keeps its side`() {
        assertEquals(Maneuver.TYPE_TURN_NORMAL_RIGHT, type("turn", "right"))
        assertEquals(Maneuver.TYPE_TURN_SLIGHT_LEFT, type("turn", "slight left"))
        assertEquals(Maneuver.TYPE_OFF_RAMP_NORMAL_RIGHT, type("off ramp", "slight right"))
        assertEquals(Maneuver.TYPE_STRAIGHT, type("something new", ""))
    }

    @Test
    fun `a roundabout gives its exit, or just the way round without one`() {
        assertEquals(Maneuver.TYPE_ROUNDABOUT_ENTER_AND_EXIT_CCW, type("roundabout", "right", 2))
        assertEquals(Maneuver.TYPE_ROUNDABOUT_ENTER_CCW, type("roundabout", "right"))
    }

    @Test
    fun `distances read as a driver reads them`() {
        assertEquals(250.0, Turns.distance(247.0).displayDistance, 0.0)
        val km = Turns.distance(1_480.0)
        assertEquals(1.5, km.displayDistance, 0.0)
        assertEquals(Distance.UNIT_KILOMETERS_P1, km.displayUnit)
        assertEquals(12.0, Turns.distance(12_345.0).displayDistance, 0.0)
    }

    @Test
    fun `no guidance shows nothing`() {
        assertNull(Turns.routing(null))
        assertNull(Turns.estimate(null))
    }

    @Test
    fun `asks for the way with a point in any language`() {
        val before = Locale.getDefault()
        Locale.setDefault(Locale.ITALY)
        try {
            assertEquals(
                "https://routing.openstreetmap.de/routed-car/route/v1/driving/9.190000,45.464200;12.500000,41.900000" +
                    "?overview=full&geometries=geojson&steps=true&bearings=350,60;",
                Router.address(45.4642, 9.19, -10f, Place("Roma", 41.9, 12.5)),
            )
        } finally {
            Locale.setDefault(before)
        }
    }
}
