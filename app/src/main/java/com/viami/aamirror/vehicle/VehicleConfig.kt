package com.viami.aamirror.vehicle

import android.content.Context
import com.viami.aamirror.core.TankMeter

/**
 * What the dashboard must be told by hand. [kmPerLitre] is the car's usual
 * average; null leaves it to the fuel gauge. [style] is the name of the
 * dashboard chosen, as its page knows it. [weather] may be asked to [OpenMeteo].
 */
data class VehicleConfig(
    val euroPerLitre: Float = 1.75f,
    val kmPerLitre: Float? = null,
    val tankLitres: Float = 50f,
    val style: String = "Quadranti",
    val weather: Boolean = true,
) {
    fun save(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putFloat("euroPerLitre", euroPerLitre)
            .putFloat("kmPerLitre", kmPerLitre ?: 0f)
            .putFloat("tankLitres", tankLitres)
            .putString("dashboard", style)
            .putBoolean("weather", weather)
            .apply()
    }

    companion object {
        private const val PREFS = "vehicle"

        /** Anything else is a slip of the finger. */
        val PRICES = 0.3f..5f
        val TANKS = 5f..200f

        fun load(context: Context): VehicleConfig {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            val default = VehicleConfig()
            return VehicleConfig(
                euroPerLitre = prefs.getFloat("euroPerLitre", default.euroPerLitre)
                    .takeIf { it in PRICES } ?: default.euroPerLitre,
                kmPerLitre = prefs.getFloat("kmPerLitre", 0f).takeIf { it in TankMeter.PLAUSIBLE },
                tankLitres = prefs.getFloat("tankLitres", default.tankLitres)
                    .takeIf { it in TANKS } ?: default.tankLitres,
                style = prefs.getString("dashboard", null) ?: default.style,
                weather = prefs.getBoolean("weather", default.weather),
            )
        }
    }
}
