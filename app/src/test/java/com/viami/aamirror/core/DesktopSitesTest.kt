package com.viami.aamirror.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DesktopSitesTest {

    private val sites = setOf("netflix.com")

    @Test
    fun `matches the site and its subdomains only`() {
        assertTrue(DesktopSites.wants("https://www.netflix.com/browse", sites))
        assertTrue(DesktopSites.wants("https://netflix.com", sites))
        assertFalse(DesktopSites.wants("https://notnetflix.com", sites))
        assertFalse(DesktopSites.wants("https://example.com/?u=netflix.com", sites))
        assertFalse(DesktopSites.wants("not a url", sites))
    }

    @Test
    fun `toggling switches a site on and back off`() {
        val on = DesktopSites.toggled("https://www.example.com/page", sites)
        assertEquals(setOf("netflix.com", "example.com"), on)
        assertEquals(sites, DesktopSites.toggled("https://m.example.com/", on))
        assertEquals(sites, DesktopSites.toggled("about:blank", sites))
    }
}
