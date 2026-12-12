package com.viami.aamirror.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PaneLayoutTest {

    private val screen = FitRect(0, 0, 800, 480)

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
    fun `survives a key it does not know`() {
        assertEquals(PaneLayout.HALVES, PaneLayout.fromKey("sottosopra"))
        assertEquals(PaneLayout.CORNER_LEFT, PaneLayout.fromKey(PaneLayout.CORNER_LEFT.key))
    }
}
