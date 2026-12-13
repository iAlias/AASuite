package com.viami.aamirror.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MapsLinkTest {

    @Test
    fun `knows a Google Maps link from any other`() {
        assertTrue(MapsLink.isMaps("https://maps.app.goo.gl/AbCd123"))
        assertTrue(MapsLink.isMaps("https://www.google.it/maps/place/Colosseo/@41.89,12.49,17z"))
        assertTrue(MapsLink.isMaps("https://maps.google.com/?q=45.46,9.19"))
        assertFalse(MapsLink.isMaps("https://it.wikipedia.org/wiki/Google_Maps"))
        assertFalse(MapsLink.isMaps("https://youtu.be/aqz-KE-bpKQ"))
    }

    @Test
    fun `takes the pin of the place rather than the middle of the view`() {
        val url = "https://www.google.com/maps/place/Colosseo/@41.8902102,12.4922309,17z/" +
            "data=!3m1!4b1!4m6!3m5!1s0x0:0x0!8m2!3d41.8902102!4d12.4922309"
        assertEquals(41.8902102 to 12.4922309, MapsLink.position(url))
        assertEquals("Colosseo", MapsLink.query(url))
    }

    @Test
    fun `reads a point written in the address`() {
        assertEquals(45.4642 to 9.19, MapsLink.position("https://maps.google.com/?q=45.4642,9.19"))
        assertEquals(-33.86 to 151.2, MapsLink.position("https://www.google.com/maps/@-33.86,151.2,15z"))
    }

    @Test
    fun `without a position it offers what to look for`() {
        val url = "https://www.google.com/maps/search/?api=1&query=Piazza+del+Duomo%2C+Milano"
        assertNull(MapsLink.position(url))
        assertEquals("Piazza del Duomo, Milano", MapsLink.query(url))
        assertNull(MapsLink.query("https://maps.app.goo.gl/AbCd123"))
    }

    @Test
    fun `a place survives being written down and read back`() {
        val place = Place("Passo dello Stelvio; SS38", 46.5287, 10.4533)
        assertEquals(place, Place.decode(place.encode()))
        assertNull(Place.decode("non è un posto"))
    }
}
