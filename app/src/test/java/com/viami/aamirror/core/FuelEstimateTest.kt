package com.viami.aamirror.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FuelEstimateTest {

    /** l/h after a few seconds at a steady speed, for a car doing 15 km/l. */
    private fun steady(kmh: Float, average: Float = 15f): Float {
        val estimate = FuelEstimate()
        return List(10) { estimate.litresPerHour(kmh, average) }.last()
    }

    @Test
    fun `a mixed drive comes out at the average the driver wrote`() {
        for (average in listOf(8f, 15f, 24f)) {
            val estimate = FuelEstimate()
            val drive = FuelEstimate.mixedDrive()
            val litres = drive.map { estimate.litresPerHour(it, average) }.sum() / 3600
            assertEquals(average, drive.sum() / 3600 / litres, 0.01f)
        }
    }

    @Test
    fun `figures a driver would believe`() {
        val at90 = 90f / steady(90f)
        val at130 = 130f / steady(130f)
        assertTrue("90 km/h: $at90", at90 in 17f..22f)
        assertTrue("130 km/h: $at130", at130 in 11f..14.5f)
    }

    @Test
    fun `speeding up costs, slowing down and standing are free`() {
        val estimate = FuelEstimate()
        for (kmh in 40..60 step 5) estimate.litresPerHour(kmh.toFloat(), 15f)
        assertTrue(estimate.litresPerHour(65f, 15f) > 3 * steady(65f))
        for (kmh in 60 downTo 30 step 8) estimate.litresPerHour(kmh.toFloat(), 15f)
        assertEquals(0f, estimate.litresPerHour(20f, 15f), 0f)
        assertEquals(0f, steady(0f), 0f)
    }

    @Test
    fun `climbing costs, and coming back down does not give it all back`() {
        fun at(slope: Float): Float {
            val estimate = FuelEstimate()
            return List(10) { estimate.litresPerHour(60f, 15f, slope) }.last()
        }
        assertTrue("5% climb: ${60 / at(0.05f)} km/l", 60 / at(0.05f) in 5f..9f)
        assertEquals(0f, at(-0.05f), 0f)
        assertTrue(at(0.05f) + at(-0.05f) > 2 * at(0f))
    }

    @Test
    fun `economy has no value standing still and a top while coasting`() {
        assertNull(FuelEstimate.kmPerLitre(0f, 0f))
        assertEquals(30f, FuelEstimate.kmPerLitre(50f, 0f)!!, 0f)
        assertEquals(20f, FuelEstimate.kmPerLitre(100f, 5f)!!, 0.001f)
    }
}
