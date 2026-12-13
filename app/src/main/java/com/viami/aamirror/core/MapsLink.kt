package com.viami.aamirror.core

import java.net.URLDecoder

/** Where a Google Maps link points, as far as the link itself says. */
object MapsLink {
    private val MAPS = Regex(
        """^https?://(maps\.app\.goo\.gl|goo\.gl/maps|maps\.google\.[a-z.]+|(www\.)?google\.[a-z.]+/maps)""",
    )
    private const val NUMBER = """(-?\d{1,3}\.\d+)"""

    /** The place's own pin first, then a point in the address, then the middle of the view. */
    private val POSITIONS = listOf(
        Regex("""!3d$NUMBER!4d$NUMBER"""),
        Regex("""[?&](?:q|ll|daddr|destination|query)=$NUMBER,\s*$NUMBER"""),
        Regex("""@$NUMBER,$NUMBER"""),
    )

    fun isMaps(url: String) = MAPS.containsMatchIn(url)

    /** A short link has to be followed before it says anything. */
    fun isShort(url: String) = url.contains("goo.gl/")

    fun position(url: String): Pair<Double, Double>? {
        val plain = decode(url)
        for (pattern in POSITIONS) {
            val match = pattern.find(plain) ?: continue
            return match.groupValues[1].toDouble() to match.groupValues[2].toDouble()
        }
        return null
    }

    /** The name or the address in the link, to look for when it holds no position. */
    fun query(url: String): String? {
        val asked = Regex("""[?&](?:q|query|daddr|destination)=([^&]+)""").find(url)
            ?: Regex("""/maps/(?:place|search|dir/[^/]*)/([^/@?]+)""").find(url)
        return asked?.groupValues?.get(1)?.let(::decode)?.trim()?.takeIf { it.isNotEmpty() }
    }

    private fun decode(text: String): String = URLDecoder.decode(text, "UTF-8")
}
