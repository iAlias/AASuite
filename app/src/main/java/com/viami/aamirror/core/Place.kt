package com.viami.aamirror.core

/** Somewhere to drive to. */
data class Place(val name: String, val latitude: Double, val longitude: Double) {

    /** One line of the list of the last places. */
    fun encode() = "$latitude;$longitude;${name.replace('\n', ' ')}"

    companion object {
        fun decode(line: String): Place? {
            val parts = line.split(';', limit = 3)
            if (parts.size != 3) return null
            return Place(
                parts[2],
                parts[0].toDoubleOrNull() ?: return null,
                parts[1].toDoubleOrNull() ?: return null,
            )
        }
    }
}
