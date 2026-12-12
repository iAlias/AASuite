package com.viami.aamirror.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TripTest {

    private fun Trip.drive(seconds: Int, kmh: Float, litresPerHour: Float): Trip {
        val start = endMs ?: 0
        return (0..seconds).fold(this) { trip, s -> trip.on(start + s * 1000L, kmh, litresPerHour) }
    }

    @Test
    fun `adds up distance, fuel and time`() {
        val trip = Trip().drive(120, 60f, 4f).drive(30, 0f, 0f)
        assertEquals(2f, trip.km, 0.001f)
        assertEquals(8f / 60f, trip.litres, 0.001f)
        assertEquals(15f, trip.kmPerLitre!!, 0.01f)
        assertEquals("standing does not count", 120_000L, trip.movingMs)
        assertEquals(60f, trip.averageKmh!!, 0.05f)
        assertEquals(60f, trip.maxKmh, 0f)
    }

    @Test
    fun `a gap in the data is not driven at the last speed`() {
        assertEquals(0f, Trip().on(0, 100f, 5f).on(600_000, 100f, 5f).km, 0f)
        assertEquals("clock set back", 0f, Trip().on(60_000, 100f, 5f).on(0, 100f, 5f).km, 0f)
    }

    @Test
    fun `starts over after a long stop but survives a short one`() {
        val before = Trip().drive(60, 100f, 5f)
        val fuelStop = before.on(before.endMs!! + 10 * 60_000L, 0f, 0f)
        assertEquals(before.km, fuelStop.km, 0f)
        assertEquals(0f, fuelStop.on(fuelStop.endMs!! + 31 * 60_000L, 0f, 0f).km, 0f)
    }

    @Test
    fun `no average before there is something to average`() {
        val trip = Trip().drive(20, 50f, 4f)
        assertNull(trip.kmPerLitre)
        assertNull(trip.averageKmh)
    }

    @Test
    fun `a tunnel counts as road covered`() {
        val trip = Trip().drive(60, 100f, 5f).across(gapKm = 3f, gapLitres = 0.2f, gapMs = 108_000)
        assertEquals(100f / 60f + 3f, trip.km, 0.01f)
        assertEquals(100f, trip.averageKmh!!, 0.5f)
    }
}
