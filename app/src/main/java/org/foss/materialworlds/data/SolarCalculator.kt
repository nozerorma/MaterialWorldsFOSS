package org.foss.materialworlds.data

import org.foss.materialworlds.model.SolarTimes
import org.foss.materialworlds.model.WallpaperConfig
import org.foss.materialworlds.model.WeatherSnapshot
import java.util.Calendar
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

object SolarCalculator {

    private const val ZENITH_DEG = 90.833

    fun compute(
        latitude: Double,
        longitude: Double,
        calendar: Calendar = Calendar.getInstance()
    ): SolarTimes {
        if (latitude.isNaN() || longitude.isNaN()) return SolarTimes()

        val dayOfYear = calendar.get(Calendar.DAY_OF_YEAR)
        val daysInYear = calendar.getActualMaximum(Calendar.DAY_OF_YEAR).coerceAtLeast(365)
        val gamma = (2.0 * Math.PI / daysInYear) * (dayOfYear - 1.0)

        val eqTime = 229.18 * (
            0.000075 +
                0.001868 * cos(gamma) -
                0.032077 * sin(gamma) -
                0.014615 * cos(2.0 * gamma) -
                0.040849 * sin(2.0 * gamma)
            )

        val decl = 0.006918 -
            0.399912 * cos(gamma) +
            0.070257 * sin(gamma) -
            0.006758 * cos(2.0 * gamma) +
            0.000907 * sin(2.0 * gamma) -
            0.002697 * cos(3.0 * gamma) +
            0.001480 * sin(3.0 * gamma)

        val latRad = Math.toRadians(latitude.coerceIn(-89.9, 89.9))
        val zenithRad = Math.toRadians(ZENITH_DEG)
        val cosHa = ((cos(zenithRad) / (cos(latRad) * cos(decl))) - tan(latRad) * tan(decl))
            .coerceIn(-1.0, 1.0)
        val haDeg = Math.toDegrees(acos(cosHa))

        val tzOffsetHours =
            (calendar.get(Calendar.ZONE_OFFSET) + calendar.get(Calendar.DST_OFFSET)) / 3_600_000.0
        val solarNoonMin = 720.0 - 4.0 * longitude - eqTime + tzOffsetHours * 60.0

        val sunriseHour = ((solarNoonMin - 4.0 * haDeg) / 60.0).toFloat().coerceIn(2.5f, 10.5f)
        val sunsetHour = ((solarNoonMin + 4.0 * haDeg) / 60.0).toFloat().coerceIn(13.5f, 22.5f)

        return SolarTimes(sunriseHour = sunriseHour, sunsetHour = sunsetHour)
    }

    fun resolveEffectiveSolarTimes(
        config: WallpaperConfig,
        snapshot: WeatherSnapshot,
        calendar: Calendar = Calendar.getInstance()
    ): SolarTimes {
        if (!config.realSolarHoursEnabled || !config.hasLocation) {
            return SolarTimes(sunriseHour = 6.5f, sunsetHour = 18.5f)
        }
        val today = calendar.get(Calendar.DAY_OF_YEAR)
        val sr = snapshot.sunriseHour
        val ss = snapshot.sunsetHour
        if (sr != null && ss != null && snapshot.dayOfYear == today) {
            return SolarTimes(
                sunriseHour = sr.coerceIn(2.5f, 10.5f),
                sunsetHour = ss.coerceIn(13.5f, 22.5f)
            )
        }
        return compute(config.locationLat, config.locationLon, calendar)
    }
}
