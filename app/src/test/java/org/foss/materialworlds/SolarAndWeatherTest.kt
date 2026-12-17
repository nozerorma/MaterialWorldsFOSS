package org.foss.materialworlds

import org.foss.materialworlds.data.MonetSystemColors
import org.foss.materialworlds.data.SolarCalculator
import org.foss.materialworlds.model.SolarTimes
import org.foss.materialworlds.model.WallpaperConfig
import org.foss.materialworlds.model.WeatherCondition
import org.foss.materialworlds.model.WorldId
import org.foss.materialworlds.render.AtmospherePalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar
import java.util.TimeZone

class SolarAndWeatherTest {

    @Test
    fun madridWinterAndSummerSolarTimesMatchAstronomy() {
        val madridTz = TimeZone.getTimeZone("Europe/Madrid")

        val dec17 = Calendar.getInstance(madridTz).apply {
            set(2026, Calendar.DECEMBER, 17, 12, 0, 0)
        }
        val winter = SolarCalculator.compute(40.4168, -3.7038, dec17)
        assertTrue("Expected winter sunrise in 7.8..9.0, got ${winter.sunriseHour}", winter.sunriseHour in 7.8f..9.0f)
        assertTrue("Expected winter sunset in 17.2..18.5, got ${winter.sunsetHour}", winter.sunsetHour in 17.2f..18.5f)

        val jun21 = Calendar.getInstance(madridTz).apply {
            set(2026, Calendar.JUNE, 21, 12, 0, 0)
        }
        val summer = SolarCalculator.compute(40.4168, -3.7038, jun21)
        assertTrue("Expected summer sunrise in 6.0..7.3, got ${summer.sunriseHour}", summer.sunriseHour in 6.0f..7.3f)
        assertTrue("Expected summer sunset in 21.0..22.3, got ${summer.sunsetHour}", summer.sunsetHour in 21.0f..22.3f)
    }

    @Test
    fun wmoCodesMapToExpectedWeatherConditions() {
        assertEquals(WeatherCondition.CLEAR, WeatherCondition.fromWmoCode(0))
        assertEquals(WeatherCondition.PARTLY_CLOUDY, WeatherCondition.fromWmoCode(2))
        assertEquals(WeatherCondition.OVERCAST, WeatherCondition.fromWmoCode(3))
        assertEquals(WeatherCondition.FOG, WeatherCondition.fromWmoCode(45))
        assertEquals(WeatherCondition.DRIZZLE, WeatherCondition.fromWmoCode(53))
        assertEquals(WeatherCondition.RAIN, WeatherCondition.fromWmoCode(65))
        assertEquals(WeatherCondition.SNOW, WeatherCondition.fromWmoCode(73))
        assertEquals(WeatherCondition.THUNDERSTORM, WeatherCondition.fromWmoCode(95))
    }

    @Test
    fun atmosphereUsesSolarTimesForDayAndNightTransition() {
        val config = WallpaperConfig()
        val monet = MonetSystemColors(0xFF26A69A.toInt(), 0xFF4DD0E1.toInt(), 0xFF7C4DFF.toInt())

        val winterSolar = SolarTimes(sunriseHour = 8.5f, sunsetHour = 17.8f)
        val summerSolar = SolarTimes(sunriseHour = 6.7f, sunsetHour = 21.8f)

        val winterEvening = AtmospherePalette.evaluate(
            hourRaw = 18.5f,
            worldId = WorldId.PINE_HAVEN,
            config = config,
            monet = monet,
            solarTimes = winterSolar
        )
        val summerEvening = AtmospherePalette.evaluate(
            hourRaw = 18.5f,
            worldId = WorldId.PINE_HAVEN,
            config = config,
            monet = monet,
            solarTimes = summerSolar
        )

        assertTrue("At 18:30 in winter, sun has already set", winterEvening.isMoon)
        assertFalse("At 18:30 in summer, sun is still up", summerEvening.isMoon)
        assertTrue(
            "Winter evening should have higher nightFactor (${winterEvening.nightFactor}) than summer (${summerEvening.nightFactor})",
            winterEvening.nightFactor > summerEvening.nightFactor
        )
    }
}
