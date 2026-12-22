package com.viami.aamirror.core

import kotlin.math.roundToInt

/** The navigator's sentences, and when to say them. */
object TurnWords {
    private val EXITS = listOf(
        "prima", "seconda", "terza", "quarta", "quinta", "sesta", "settima", "ottava",
    )

    fun of(step: RouteStep): String {
        val side = when {
            step.modifier.endsWith("left") -> "sinistra"
            step.modifier.endsWith("right") -> "destra"
            else -> null
        }
        val action = when (step.type) {
            "arrive" -> return "Arrivo a destinazione"
            "roundabout", "rotary" -> {
                val exit = step.exit?.let { EXITS.getOrNull(it - 1) ?: "$it" }
                if (exit == null) "Entra nella rotonda" else "Alla rotonda prendi la $exit uscita"
            }
            "off ramp" -> "Prendi l'uscita" + (side?.let { " a $it" } ?: "")
            "on ramp" -> "Prendi la rampa" + (side?.let { " a $it" } ?: "")
            "merge" -> "Immettiti"
            "fork" -> if (side == null) "Vai dritto" else "Tieni la $side"
            else -> when {
                step.modifier == "uturn" -> "Fai inversione"
                side == null -> "Vai dritto"
                step.modifier.startsWith("slight") -> "Tieni la $side"
                step.modifier.startsWith("sharp") -> "Svolta stretto a $side"
                else -> "Svolta a $side"
            }
        }
        return if (step.road.isEmpty()) action else "$action in ${step.road}"
    }

    /** 0 while there is nothing to say yet, then 1 from far, 2 closer, 3 at the turn. */
    fun stage(metres: Double, kmh: Float): Int {
        val perSecond = kmh / 3.6
        return when {
            metres <= maxOf(40.0, perSecond * 5) -> 3
            metres <= maxOf(200.0, perSecond * 15) -> 2
            kmh > 80 && metres <= 1_500 -> 1
            else -> 0
        }
    }

    fun spoken(step: RouteStep, metres: Double, stage: Int): String {
        val what = of(step)
        if (stage >= 3) return what
        val far = if (metres >= 950) {
            val km = (metres / 1000).roundToInt()
            if (km == 1) "un chilometro" else "$km chilometri"
        } else "${maxOf(1, (metres / 50).roundToInt()) * 50} metri"
        return "Tra $far, ${what.replaceFirstChar { it.lowercase() }}"
    }
}
