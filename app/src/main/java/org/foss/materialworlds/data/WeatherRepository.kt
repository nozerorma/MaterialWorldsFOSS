package org.foss.materialworlds.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.foss.materialworlds.model.CitySearchResult
import org.foss.materialworlds.model.WeatherCondition
import org.foss.materialworlds.model.WeatherMode
import org.foss.materialworlds.model.WeatherSnapshot
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Calendar
import java.util.Locale

object WeatherRepository {

    private const val TIMEOUT_MS = 6_000

    suspend fun searchCities(query: String): Result<List<CitySearchResult>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val trimmed = query.trim()
                if (trimmed.length < 2) return@runCatching emptyList()
                val encoded = URLEncoder.encode(trimmed, "UTF-8")
                val url = "https://geocoding-api.open-meteo.com/v1/search?name=$encoded&count=6&language=es&format=json"
                val json = httpGet(url)
                val root = JSONObject(json)
                val arr = root.optJSONArray("results") ?: return@runCatching emptyList()
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        add(
                            CitySearchResult(
                                name = obj.optString("name", ""),
                                region = obj.optString("admin1", ""),
                                country = obj.optString("country", ""),
                                latitude = obj.getDouble("latitude"),
                                longitude = obj.getDouble("longitude")
                            )
                        )
                    }
                }
            }
        }

    suspend fun fetchWeatherAndSolar(
        context: Context,
        lat: Double,
        lon: Double
    ): Result<WeatherSnapshot> = withContext(Dispatchers.IO) {
        runCatching {
            val url = String.format(
                Locale.US,
                "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f" +
                    "&current=temperature_2m,weather_code,cloud_cover,wind_speed_10m" +
                    "&daily=sunrise,sunset&timezone=auto&forecast_days=1",
                lat,
                lon
            )
            val json = httpGet(url)
            val root = JSONObject(json)
            val current = root.getJSONObject("current")
            val wmoCode = current.optInt("weather_code", 0)
            val tempC = current.optDouble("temperature_2m", Double.NaN)
            val cloudPct = current.optInt("cloud_cover", 0)
            val windKmh = current.optDouble("wind_speed_10m", 0.0).toFloat()

            val daily = root.optJSONObject("daily")
            val sunriseIso = daily?.optJSONArray("sunrise")?.optString(0)
            val sunsetIso = daily?.optJSONArray("sunset")?.optString(0)
            val offlineSolar = SolarCalculator.compute(lat, lon)

            val sunriseHour = parseIsoHour(sunriseIso) ?: offlineSolar.sunriseHour
            val sunsetHour = parseIsoHour(sunsetIso) ?: offlineSolar.sunsetHour

            val snapshot = WeatherSnapshot(
                condition = WeatherCondition.fromWmoCode(wmoCode),
                temperatureC = if (tempC.isNaN()) null else tempC.toFloat(),
                cloudCoverPct = cloudPct.coerceIn(0, 100),
                windSpeedKmh = windKmh.coerceAtLeast(0f),
                sunriseHour = sunriseHour,
                sunsetHour = sunsetHour,
                fetchedAtMs = System.currentTimeMillis(),
                dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
            )
            ConfigRepository.getInstance(context.applicationContext).saveWeatherSnapshot(snapshot)
            snapshot
        }
    }

    suspend fun refreshIfStale(
        context: Context,
        maxAgeMs: Long = 45 * 60_000L,
        force: Boolean = false
    ): Result<WeatherSnapshot?> = withContext(Dispatchers.IO) {
        val repo = ConfigRepository.getInstance(context.applicationContext)
        val cfg = repo.current()
        if (!cfg.hasLocation) return@withContext Result.success(null)
        if (!force && cfg.weatherMode != WeatherMode.REAL_AUTO && !cfg.realSolarHoursEnabled) {
            return@withContext Result.success(null)
        }

        val currentSnap = repo.currentWeatherSnapshot()
        val today = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        val ageMs = System.currentTimeMillis() - currentSnap.fetchedAtMs
        if (!force && currentSnap.fetchedAtMs > 0L && ageMs in 0 until maxAgeMs && currentSnap.dayOfYear == today) {
            return@withContext Result.success(currentSnap)
        }

        fetchWeatherAndSolar(context, cfg.locationLat, cfg.locationLon)
    }

    private fun parseIsoHour(iso: String?): Float? {
        if (iso.isNullOrBlank()) return null
        val tIndex = iso.indexOf('T')
        if (tIndex < 0 || tIndex + 5 > iso.length) return null
        val timePart = iso.substring(tIndex + 1)
        val parts = timePart.split(':')
        if (parts.size < 2) return null
        val hh = parts[0].toIntOrNull() ?: return null
        val mm = parts[1].take(2).toIntOrNull() ?: return null
        return (hh + mm / 60f).coerceIn(0f, 23.99f)
    }

    private fun httpGet(urlStr: String): String {
        val conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = TIMEOUT_MS
            readTimeout = TIMEOUT_MS
            setRequestProperty("User-Agent", "MaterialWorldsFOSS/1.2.0")
        }
        return try {
            val code = conn.responseCode
            if (code !in 200..299) {
                error("HTTP $code")
            }
            conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
