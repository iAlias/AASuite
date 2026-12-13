package com.viami.aamirror.vehicle

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import com.viami.aamirror.R
import com.viami.aamirror.browser.WebMedia
import com.viami.aamirror.browser.WebMediaService
import java.util.Locale

/**
 * The dashboard as the media card Android Auto keeps next to Google Maps:
 * the speed as the title, the trip's cost and consumption below it, a dial as
 * the picture. It "plays" until paused, or until a page plays something.
 * Main thread only.
 */
object DashboardCard {
    const val ID = "dashboard"
    private const val EVERY_MS = 2_000L
    private const val ART = 300
    private const val FULL_SCALE_KMH = 200f

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var app: Context

    var on = false
        private set

    /** Picked last in the media app: play brings it back. */
    var chosen = false
        private set

    fun start(context: Context) {
        app = context.applicationContext
        chosen = true
        if (on) return
        on = true
        if (!VehicleMonitor.isRunning) VehicleMonitor.start(app)
        WebMediaService.hold(app)
        handler.post(tick)
    }

    /** [forget] when something else was picked to play. */
    fun stop(forget: Boolean = false) {
        if (forget) chosen = false
        if (!on) return
        on = false
        handler.removeCallbacks(tick)
        // Only if the car's session has not taken it over.
        VehicleMonitor.stop(app)
        WebMedia.hideCard()
    }

    private val tick = object : Runnable {
        override fun run() {
            if (!on) return
            val state = VehicleMonitor.state.value
            WebMedia.showCard(title(state), subtitle(state), art(state.kmh))
            handler.postDelayed(this, EVERY_MS)
        }
    }

    private fun title(state: VehicleState) =
        state.kmh?.let { "${it.toInt()} km/h" } ?: app.getString(R.string.card_no_speed)

    /** What the trip cost so far, how far a litre goes, and the air outside. */
    private fun subtitle(state: VehicleState): String {
        val config = VehicleMonitor.config
        val trip = state.trip
        val kmPerLitre = trip.kmPerLitre ?: state.usualKmPerLitre
        return listOfNotNull(
            String.format(Locale.ITALY, "%.2f €", trip.litres * config.euroPerLitre),
            String.format(Locale.ITALY, "%.1f km/l", kmPerLitre),
            OpenMeteo.weather?.takeIf { config.weather }
                ?.let { String.format(Locale.ITALY, "%.0f °C", it.celsius) },
        ).joinToString("   ")
    }

    /** A small speedometer: the arc fills up to 200 km/h. */
    private fun art(kmh: Float?): Bitmap {
        val bitmap = Bitmap.createBitmap(ART, ART, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.rgb(16, 18, 22))
        val ring = RectF(36f, 36f, ART - 36f, ART - 36f)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 22f
            strokeCap = Paint.Cap.ROUND
            color = Color.rgb(52, 56, 64)
        }
        canvas.drawArc(ring, 135f, 270f, false, stroke)
        val share = ((kmh ?: 0f) / FULL_SCALE_KMH).coerceIn(0f, 1f)
        if (share > 0f) {
            stroke.color = Color.rgb(255, 176, 32)
            canvas.drawArc(ring, 135f, 270f * share, false, stroke)
        }
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create("sans-serif-condensed", Typeface.BOLD)
            textSize = 104f
        }
        canvas.drawText(kmh?.toInt()?.toString() ?: "–", ART / 2f, ART / 2f + 30f, text)
        text.apply {
            typeface = Typeface.DEFAULT
            textSize = 30f
            color = Color.rgb(170, 176, 186)
        }
        canvas.drawText("km/h", ART / 2f, ART / 2f + 82f, text)
        return bitmap
    }
}
