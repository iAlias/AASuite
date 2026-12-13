package com.viami.aamirror.navigation

import android.content.Context
import android.location.Geocoder
import android.util.Log
import com.viami.aamirror.core.MapsLink
import com.viami.aamirror.core.Place
import com.viami.aamirror.core.SharedTextParser
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/** The last places driven to, and how to find one from what was typed or shared. */
object Places {
    private const val TAG = "Places"
    private const val PREFS = "places"
    private const val KEY = "recent"
    private const val KEPT = 5

    fun recent(context: Context): List<Place> =
        prefs(context).getString(KEY, null).orEmpty().lines().mapNotNull(Place::decode)

    fun remember(context: Context, place: Place) {
        val kept = (listOf(place) + recent(context).filter { it.name != place.name }).take(KEPT)
        prefs(context).edit().putString(KEY, kept.joinToString("\n") { it.encode() }).apply()
    }

    /** Off the main thread: it asks the network. */
    @Suppress("DEPRECATION") // the waiting form is the simple one, and this is a thread of its own
    fun look(context: Context, query: String): List<Place> = try {
        Geocoder(context, Locale.ITALY).getFromLocationName(query, KEPT).orEmpty().map {
            Place(it.getAddressLine(0) ?: query, it.latitude, it.longitude)
        }
    } catch (e: Exception) {
        Log.w(TAG, "nothing found for a search", e)
        emptyList()
    }

    /**
     * What a share from Google Maps or a written address points to, or null.
     * Off the main thread.
     */
    fun fromSharedText(context: Context, text: String): Place? {
        val url = SharedTextParser.firstUrl(text)
        if (url != null && !MapsLink.isMaps(url)) return null
        // Google Maps shares the name on the first line, then the address, then the link.
        val name = text.lineSequence().map { line -> (url?.let { line.replace(it, "") } ?: line).trim() }
            .firstOrNull { it.isNotEmpty() }
        val link = url?.let { if (MapsLink.isShort(it)) follow(it) else it }
        link?.let(MapsLink::position)?.let { (latitude, longitude) ->
            return Place(name ?: MapsLink.query(link) ?: text.trim(), latitude, longitude)
        }
        val query = link?.let(MapsLink::query) ?: name ?: return null
        return look(context, query).firstOrNull()?.let { if (name != null) it.copy(name = name) else it }
    }

    /** Where a short link leads: the first answer says it, nothing has to be loaded. */
    private fun follow(url: String): String? = try {
        (URL(url).openConnection() as HttpURLConnection).run {
            instanceFollowRedirects = false
            connectTimeout = 5_000
            readTimeout = 5_000
            setRequestProperty("User-Agent", "AASuite")
            getHeaderField("Location").also { disconnect() }
        }
    } catch (e: Exception) {
        Log.w(TAG, "short link not followed", e)
        null
    }

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
