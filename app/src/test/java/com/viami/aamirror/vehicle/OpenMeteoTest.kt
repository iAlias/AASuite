package com.viami.aamirror.vehicle

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class OpenMeteoTest {

    @Test
    fun `tells the position to within a kilometre, with a point in any language`() {
        val before = Locale.getDefault()
        Locale.setDefault(Locale.ITALY)
        try {
            assertEquals(
                "https://api.open-meteo.com/v1/forecast?latitude=45.46&longitude=-9.19" +
                    "&current=temperature_2m,weather_code",
                OpenMeteo.address(45.464211, -9.191383),
            )
        } finally {
            Locale.setDefault(before)
        }
    }
}
