package com.viami.aamirror.core

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.floor

class OdometerCheckTest {

    /** Drives [km] with a speed read [error] times the truth; the odometer moves by [step]. */
    private fun drive(km: Int, error: Float, step: Float): Float {
        val check = OdometerCheck()
        var trip = 0f
        for (i in 0..km * 50) {
            val driven = i / 50f
            if (i > 0) trip += 0.02f * error
            trip += check.missing(45_210f + floor(driven / step + 0.001f) * step, trip)
        }
        return trip
    }

    @Test
    fun `a speedometer that flatters is set right`() {
        // Only what is past the last whole step, and before the first, is still off.
        assertEquals(30f, drive(30, 1.04f, 1f), 0.1f)
        assertEquals(30f, drive(30, 0.95f, 0.1f), 0.1f)
    }

    @Test
    fun `a right one is left alone`() {
        assertEquals(12f, drive(12, 1f, 1f), 0.05f)
    }

    @Test
    fun `kilometres driven without the app are not the trip's`() {
        val check = OdometerCheck()
        check.missing(100f, 0f)
        check.missing(101f, 1f)
        assertEquals(0f, check.missing(180f, 1.5f), 0f)
        assertEquals(0.2f, check.missing(182f, 3.3f), 0.001f)
    }

    @Test
    fun `a new trip starts from zero`() {
        val check = OdometerCheck()
        check.missing(100f, 40f)
        check.missing(101f, 41f)
        check.forget()
        assertEquals(0f, check.missing(102f, 0.4f), 0f)
        assertEquals(0.1f, check.missing(104f, 2.3f), 0.001f)
    }
}
