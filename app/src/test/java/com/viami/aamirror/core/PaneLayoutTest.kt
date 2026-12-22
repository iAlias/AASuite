package com.viami.aamirror.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaneLayoutTest {

    @Test
    fun `the dashboard under the windscreen touches the foot of the screen and leaves the road free`() {
        assertEquals(FitRect(0, 398, 1500, 502), PaneLayout.belowWindscreen(FitRect(0, 0, 1500, 900)))
        // On a wide screen it stops before covering the map.
        assertEquals(FitRect(0, 303, 1280, 417), PaneLayout.belowWindscreen(FitRect(0, 0, 1280, 720)))
    }

    private val screen = FitRect(0, 0, 800, 480)

    @Test
    fun `the instruments alone stand below the map, never over it`() {
        val whole = FitRect(0, 0, 1280, 720)
        val (map, strip) = PaneLayout.aboveInstruments(whole, whole)
        assertEquals(FitRect(0, 0, 1280, 418), map)
        assertEquals(FitRect(0, 418, 1280, 302), strip)
        // What the car keeps at the foot comes on top of what they need.
        val (_, taller) = PaneLayout.aboveInstruments(whole, FitRect(0, 0, 1280, 640))
        assertEquals(268 + 80, taller.height)
        assertEquals(720, taller.y + taller.height)
    }

    @Test
    fun `side by side they share the width and never overlap`() {
        for (layout in listOf(PaneLayout.HALVES, PaneLayout.THIRDS)) {
            val (main, second) = layout.places(screen, screen, 1.78f)
            assertTrue(main.x + main.width < second.x)
            assertEquals(800, second.x + second.width)
            assertEquals(480, main.height)
            assertEquals(480, second.height)
        }
    }

    @Test
    fun `side by side they leave the car's bar alone`() {
        val clear = FitRect(90, 10, 1190, 700)
        val (main, second) = PaneLayout.HALVES.places(clear, clear, 1.78f)
        assertEquals(FitRect(90, 10, 593, 700), main)
        assertEquals(1280, second.x + second.width)
        assertEquals(main.height, second.height)
    }

    @Test
    fun `a corner keeps the second app's shape and clear of the car's buttons`() {
        val free = FitRect(0, 60, 700, 380)
        val (main, second) = PaneLayout.CORNER_RIGHT.places(screen, free, 16f / 9)
        assertEquals(screen, main)
        assertEquals(16f / 9, second.width.toFloat() / second.height, 0.02f)
        assertTrue(second.x + second.width <= 700 && second.y + second.height <= 440)
        assertTrue(second.width in 300..320)
    }

    @Test
    fun `a phone held upright gets a tall corner`() {
        val (_, second) = PaneLayout.CORNER_LEFT.places(screen, screen, 1080f / 2400)
        assertTrue(second.height in 320..336)
        assertTrue(second.width < second.height)
        assertEquals(8, second.x)
    }

    @Test
    fun `stacked the main one gets the top and most of the height`() {
        val clear = FitRect(90, 0, 1190, 720)
        val (main, second) = PaneLayout.STACKED.places(clear, clear, 2.6f)
        assertEquals(FitRect(90, 0, 1190, 443), main)
        assertEquals(FitRect(90, 447, 1190, 273), second)
    }

    @Test
    fun `survives a key it does not know`() {
        assertEquals(PaneLayout.HALVES, PaneLayout.fromKey("sottosopra"))
        assertEquals(PaneLayout.STACKED, PaneLayout.fromKey(null, PaneLayout.STACKED))
        assertEquals(PaneLayout.CORNER_LEFT, PaneLayout.fromKey(PaneLayout.CORNER_LEFT.key))
    }
}
