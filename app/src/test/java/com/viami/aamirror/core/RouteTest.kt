package com.viami.aamirror.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RouteTest {

    /** About 1112 m north, then about 779 m east at Italy's latitude. */
    private val route = Route.parse(
        """{"code":"Ok","routes":[{"geometry":{"coordinates":[[9.0,45.0],[9.0,45.01],[9.01,45.01]]},"legs":[{"steps":[
          {"distance":1112,"duration":100,"name":"Via A","maneuver":{"type":"depart","modifier":"right"}},
          {"distance":786,"duration":60,"name":"Via B","maneuver":{"type":"turn","modifier":"right"}},
          {"distance":0,"duration":0,"name":"","ref":"SP1","maneuver":{"type":"arrive"}}]}]}]}"""
    )!!

    @Test
    fun `follows the car and tells what is next`() {
        val here = route.locate(45.005, 9.0001, 0.0)
        assertEquals(556.0, here.along, 2.0)
        assertEquals(8.0, here.off, 1.0)
        assertEquals("Via B", route.next(here.along)!!.road)
        assertEquals("arrive", route.next(1_200.0)!!.type)
        assertEquals(110.0, route.secondsLeft(here.along), 1.0)
        assertEquals(0.0, route.secondsLeft(route.length), 0.1)
    }

    @Test
    fun `another road is far from the line`() {
        assertTrue(route.locate(45.005, 9.002, 500.0).off > Route.FAR)
    }

    @Test
    fun `a road driven twice counts from where the car was`() {
        val loop = Route(listOf(45.0 to 9.0, 45.03 to 9.0, 45.0 to 9.0), emptyList())
        assertEquals(1_112.0, loop.locate(45.01, 9.0, 1_000.0).along, 2.0)
        assertEquals(loop.length - 1_112, loop.locate(45.01, 9.0, loop.length - 1_200).along, 2.0)
    }

    @Test
    fun `after a long tunnel it finds the car further on`() {
        val long = Route(listOf(45.0 to 9.0, 45.2 to 9.0), emptyList())
        assertEquals(11_120.0, long.locate(45.1, 9.0, 100.0).along, 5.0)
    }

    @Test
    fun `no road is no route`() {
        assertNull(Route.parse("""{"code":"NoRoute","message":"Impossible route"}"""))
    }

    @Test
    fun `speaks in time for the speed`() {
        val turn = route.steps[1]
        assertEquals("Svolta a destra in Via B", TurnWords.of(turn))
        assertEquals("Tra 300 metri, svolta a destra in Via B", TurnWords.spoken(turn, 310.0, 2))
        assertEquals("Tra un chilometro, svolta a destra in Via B", TurnWords.spoken(turn, 1_100.0, 1))
        assertEquals("Alla rotonda prendi la seconda uscita", TurnWords.of(RouteStep(0.0, "roundabout", "right", 2, "", 0.0)))
        assertEquals(0, TurnWords.stage(400.0, 50f))
        assertEquals(2, TurnWords.stage(190.0, 50f))
        assertEquals(3, TurnWords.stage(150.0, 110f))
        assertEquals(1, TurnWords.stage(1_400.0, 110f))
    }
}
