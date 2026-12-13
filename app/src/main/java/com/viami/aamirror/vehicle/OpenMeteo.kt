package com.viami.aamirror.vehicle

import android.os.SystemClock
import android.util.Log
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.Executors

/** What it is like outside; [sky] is a code of the World Meteorological Organization. */
data class Weather(val celsius: Float, val sky: Int) {
    /** Cold enough for ice on bridges and in the shade: cars too warn from here. */
    val ice: Boolean get() = celsius <= 3f
}

/**
 * The weather where the car is, from open-meteo.com: free, without an account.
 * It gets the position to within a kilometre, and nothing about who asks.
 */
object OpenMeteo {

    private const val TAG = "OpenMeteo"
    private const val EVERY_MS = 10 * 60_000L
    private const val RETRY_MS = 60_000L
    private const val TIMEOUT_MS = 10_000

    /** In an hour a car is somewhere else. */
    private const val STALE_MS = 60 * 60_000L

    private val worker by lazy { Executors.newSingleThreadExecutor() }

    @Volatile
    private var latest: Weather? = null

    @Volatile
    private var latestMs = 0L

    @Volatile
    private var nextMs = 0L

    val weather: Weather?
        get() = latest.takeIf { SystemClock.elapsedRealtime() - latestMs < STALE_MS }

    /** May be called at any time: asks only when the last answer has grown old. */
    fun refresh(latitude: Double, longitude: Double) {
        if (SystemClock.elapsedRealtime() < nextMs) return
        nextMs = SystemClock.elapsedRealtime() + RETRY_MS
        worker.execute {
            try {
                latest = ask(address(latitude, longitude))
                latestMs = SystemClock.elapsedRealtime()
                nextMs = latestMs + EVERY_MS
            } catch (e: IOException) {
                Log.w(TAG, "no weather", e)
            } catch (e: JSONException) {
                Log.w(TAG, "no weather", e)
            }
        }
    }

    internal fun address(latitude: Double, longitude: Double): String =
        // Not in the phone's language: Italian would write 45,46.
        "https://api.open-meteo.com/v1/forecast?latitude=%.2f&longitude=%.2f".format(
            Locale.ROOT, latitude, longitude
        ) + "&current=temperature_2m,weather_code"

    private fun ask(address: String): Weather {
        val connection = URL(address).openConnection() as HttpURLConnection
        connection.connectTimeout = TIMEOUT_MS
        connection.readTimeout = TIMEOUT_MS
        // Android's own would tell the phone's model.
        connection.setRequestProperty("User-Agent", "AASuite")
        try {
            val answer = connection.inputStream.bufferedReader().use { it.readText() }
            val now = JSONObject(answer).getJSONObject("current")
            return Weather(now.getDouble("temperature_2m").toFloat(), now.getInt("weather_code"))
        } finally {
            connection.disconnect()
        }
    }
}
