package com.viami.aamirror.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TankMeterTest {

    @Test
    fun `measures what the car really does`() {
        val tank = TankMeter()
        // 50 l tank at 16 km/l: 1% every 8 km.
        for (percent in 80 downTo 55) tank.add(8f, percent.toFloat())
        assertEquals(16f, tank.kmPerLitre(50f)!!, 0.7f)
    }

    @Test
    fun `a refill and a sloshing tank change nothing`() {
        val tank = TankMeter()
        for (percent in 40 downTo 25) tank.add(8f, percent.toFloat())
        tank.add(0f, 100f)
        for (percent in 99 downTo 85) {
            tank.add(4f, percent + 1.5f)
            tank.add(4f, percent.toFloat())
        }
        assertEquals(16f, tank.kmPerLitre(50f)!!, 1f)
    }

    @Test
    fun `stays silent on too little fuel or absurd results`() {
        val tank = TankMeter()
        for (percent in 80 downTo 65) tank.add(8f, percent.toFloat())
        assertNull(tank.kmPerLitre(50f))
        assertNull("a level dropping with the car standing", TankMeter(km = 1f, percent = 30f).kmPerLitre(50f))
    }
}
