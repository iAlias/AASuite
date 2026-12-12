package com.viami.aamirror.core

import java.net.URI

/**
 * Sites opened in their computer version. Streaming services need it: their
 * phone version only offers to install the app.
 */
object DesktopSites {

    val DEFAULT: Set<String> = setOf(
        "netflix.com", "primevideo.com", "disneyplus.com", "dazn.com",
        "nowtv.it", "paramountplus.com", "hbomax.com", "raiplay.it", "mediaset.it",
    )

    fun wants(url: String, sites: Set<String>): Boolean {
        val host = host(url) ?: return false
        return sites.any { covers(it, host) }
    }

    /** [sites] with the one at [url] switched over. */
    fun toggled(url: String, sites: Set<String>): Set<String> {
        val host = host(url) ?: return sites
        val others = sites.filterNot { covers(it, host) }.toSet()
        return if (others.size < sites.size) others else sites + host
    }

    private fun covers(site: String, host: String) = host == site || host.endsWith(".$site")

    private fun host(url: String): String? =
        runCatching { URI(url).host }.getOrNull()
            ?.lowercase()?.removePrefix("www.")?.removePrefix("m.")
}
