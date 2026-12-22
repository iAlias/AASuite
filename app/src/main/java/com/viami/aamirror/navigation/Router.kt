package com.viami.aamirror.navigation

import com.viami.aamirror.BuildConfig
import com.viami.aamirror.core.Place
import com.viami.aamirror.core.Route
import org.json.JSONException
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

/**
 * The way to a place, from the OpenStreetMap association's own server: free
 * and without an account, for light use. It asks for an honest name and at
 * most one question a second.
 */
object Router {
    private const val SERVER = "https://routing.openstreetmap.de/routed-car/route/v1/driving/"
    private const val TIMEOUT_MS = 15_000

    /** Off the main thread. Null when there is no road; throws [IOException] without an answer. */
    fun ask(latitude: Double, longitude: Double, bearing: Float?, to: Place): Route? {
        val route = bearing?.let { get(address(latitude, longitude, it, to)) }
        if (route != null) return route
        // No road that way close by, as in a car park: any direction will do.
        if (bearing != null) Thread.sleep(1_000)
        return get(address(latitude, longitude, null, to))
    }

    internal fun address(latitude: Double, longitude: Double, bearing: Float?, to: Place): String {
        val way = bearing?.let { "&bearings=${(it.toInt() % 360 + 360) % 360},60;" }.orEmpty()
        // Not in the phone's language: Italian would write 45,46.
        return SERVER + "%.6f,%.6f;%.6f,%.6f".format(
            Locale.ROOT, longitude, latitude, to.longitude, to.latitude
        ) + "?overview=full&geometries=geojson&steps=true$way"
    }

    private fun get(address: String): Route? {
        val connection = URL(address).openConnection() as HttpURLConnection
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        connection.setRequestProperty("User-Agent", "AASuite/${BuildConfig.VERSION_NAME}")
        try {
            // "No road" comes as a 400, with the reason in the answer.
            val ok = connection.responseCode
            if (ok != 200 && ok != 400) throw IOException("routing server: $ok")
            val body = if (ok == 200) connection.inputStream else connection.errorStream
            return Route.parse(body.bufferedReader().use { it.readText() })
        } catch (e: JSONException) {
            throw IOException("routing server: not a route", e)
        } finally {
            connection.disconnect()
        }
    }
}
