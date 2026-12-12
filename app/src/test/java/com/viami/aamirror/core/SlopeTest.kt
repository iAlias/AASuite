package com.viami.aamirror.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.random.Random

class SlopeTest {

    @Test
    fun `needs a stretch of road before it tells`() {
        val slope = Slope(100f)
        for (i in 0..9) assertNull(slope.add(10f, i * 0.5f))
        assertEquals(0.05f, slope.add(10f, 5f)!!, 0.001f)
    }

    @Test
    fun `rough heights still give the slope`() {
        val noise = Random(7)
        val slope = Slope(300f)
        var last: Float? = null
        // 50 km/h up a 6% climb, with heights wrong by up to 3 m either way.
        for (i in 0..60) last = slope.add(14f, i * 14 * 0.06f + noise.nextFloat() * 6 - 3)
        assertEquals(0.06f, last!!, 0.012f)
    }

    @Test
    fun `follows the road when it turns downhill`() {
        val slope = Slope(100f)
        for (i in 0..40) slope.add(10f, i * 0.8f)
        var last: Float? = null
        for (i in 1..12) last = slope.add(10f, 32f - i * 0.8f)
        assertEquals(-0.08f, last!!, 0.005f)
    }

    @Test
    fun `standing still changes nothing`() {
        val slope = Slope(100f)
        for (i in 0..20) slope.add(10f, i * 0.4f)
        var last: Float? = null
        for (i in 0..200) last = slope.add(0f, 8f + i * 0.1f)
        assertEquals(0.04f, last!!, 0.002f)
    }

    @Test
    fun `a jump is not a wall`() {
        val slope = Slope(100f)
        for (i in 0..20) slope.add(10f, 0f)
        assertEquals(0.15f, slope.add(10f, 500f)!!, 0f)
    }
}
