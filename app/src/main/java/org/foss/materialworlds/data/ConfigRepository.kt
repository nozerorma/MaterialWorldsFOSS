package org.foss.materialworlds.data

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.foss.materialworlds.model.AuroraMode
import org.foss.materialworlds.model.AuroraPalette
import org.foss.materialworlds.model.ExportAspect
import org.foss.materialworlds.model.FpsLimit
import org.foss.materialworlds.model.PalettePreset
import org.foss.materialworlds.model.StaticTarget
import org.foss.materialworlds.model.TimeMode
import org.foss.materialworlds.model.WallpaperConfig
import org.foss.materialworlds.model.WeatherCondition
import org.foss.materialworlds.model.WeatherMode
import org.foss.materialworlds.model.WeatherSnapshot
import org.foss.materialworlds.model.WorldId
import org.foss.materialworlds.render.ColorMath

data class MonetSystemColors(
    val primary: Int,
    val secondary: Int,
    val tertiary: Int
)

class ConfigRepository private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _config = MutableStateFlow(readFromPrefs())
    val config: StateFlow<WallpaperConfig> = _config.asStateFlow()

    private val _weatherSnapshot = MutableStateFlow(readWeatherFromPrefs())
    val weatherSnapshot: StateFlow<WeatherSnapshot> = _weatherSnapshot.asStateFlow()

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        _config.value = readFromPrefs()
        _weatherSnapshot.value = readWeatherFromPrefs()
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun current(): WallpaperConfig = readFromPrefs()

    fun currentWeatherSnapshot(): WeatherSnapshot = readWeatherFromPrefs()

    fun update(transform: (WallpaperConfig) -> WallpaperConfig) {
        val updated = transform(_config.value)
        saveToPrefs(updated)
        _config.value = updated
    }

    fun saveWeatherSnapshot(snapshot: WeatherSnapshot) {
        prefs.edit()
            .putString("wx_condition", snapshot.condition.name)
            .putFloat("wx_temp", snapshot.temperatureC ?: Float.NaN)
            .putInt("wx_clouds", snapshot.cloudCoverPct)
            .putFloat("wx_wind", snapshot.windSpeedKmh)
            .putFloat("wx_sunrise", snapshot.sunriseHour ?: Float.NaN)
            .putFloat("wx_sunset", snapshot.sunsetHour ?: Float.NaN)
            .putLong("wx_fetchedMs", snapshot.fetchedAtMs)
            .putInt("wx_dayOfYear", snapshot.dayOfYear)
            .apply()
        _weatherSnapshot.value = snapshot
    }

    fun resolveMonetPalette(): MonetSystemColors {
        val fallbackSeed = _config.value.customSeedArgb
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return runCatching {
                val p = ContextCompat.getColor(appContext, android.R.color.system_accent1_400)
                val s = ContextCompat.getColor(appContext, android.R.color.system_accent2_400)
                val t = ContextCompat.getColor(appContext, android.R.color.system_accent3_400)
                MonetSystemColors(primary = p, secondary = s, tertiary = t)
            }.getOrElse {
                deriveFromSeed(fallbackSeed)
            }
        }
        return deriveFromSeed(fallbackSeed)
    }

    fun resolveMonetAccentPrimary(): Int = resolveMonetPalette().primary

    fun resolveMonetAccentTertiary(): Int = resolveMonetPalette().tertiary

    private fun deriveFromSeed(seed: Int): MonetSystemColors {
        val secondary = ColorMath.harmonizeHue(0xFF4DD0E1.toInt(), seed, 0.65f)
        val tertiary = ColorMath.harmonizeHue(0xFFB388FF.toInt(), seed, 0.45f)
        return MonetSystemColors(primary = seed, secondary = secondary, tertiary = tertiary)
    }

    private fun readFromPrefs(): WallpaperConfig {
        val default = WallpaperConfig()
        val nanBits = Double.NaN.toRawBits()
        return WallpaperConfig(
            worldId = enumOrDefault(prefs.getString("worldId", null), default.worldId),
            rotateWorldsDaily = prefs.getBoolean("rotateWorldsDaily", default.rotateWorldsDaily),
            timeMode = enumOrDefault(prefs.getString("timeMode", null), default.timeMode),
            palettePreset = enumOrDefault(prefs.getString("palettePreset", null), default.palettePreset),
            monetInfluence = prefs.getFloat("monetInfluence", default.monetInfluence),
            monetAuroraSync = prefs.getBoolean("monetAuroraSync", default.monetAuroraSync),
            monetGlowsAndParticles = prefs.getBoolean("monetGlowsAndParticles", default.monetGlowsAndParticles),
            monetCloudsAndWater = prefs.getBoolean("monetCloudsAndWater", default.monetCloudsAndWater),
            monetIslandAccents = prefs.getBoolean("monetIslandAccents", default.monetIslandAccents),
            customSeedArgb = prefs.getInt("customSeedArgb", default.customSeedArgb),
            amoledNight = prefs.getBoolean("amoledNight", default.amoledNight),
            skySaturation = prefs.getFloat("skySaturation", default.skySaturation),
            auroraMode = enumOrDefault(prefs.getString("auroraMode", null), default.auroraMode),
            auroraPalette = enumOrDefault(prefs.getString("auroraPalette", null), default.auroraPalette),
            auroraIntensity = prefs.getFloat("auroraIntensity", default.auroraIntensity),
            auroraSpeed = prefs.getFloat("auroraSpeed", default.auroraSpeed),
            cloudDensity = prefs.getFloat("cloudDensity", default.cloudDensity),
            starDensity = prefs.getFloat("starDensity", default.starDensity),
            particlesEnabled = prefs.getBoolean("particlesEnabled", default.particlesEnabled),
            parallaxEnabled = prefs.getBoolean("parallaxEnabled", default.parallaxEnabled),
            islandScale = prefs.getFloat("islandScale", default.islandScale),
            islandVerticalBias = prefs.getFloat("islandVerticalBias", default.islandVerticalBias),
            fpsLimit = enumOrDefault(prefs.getString("fpsLimit", null), default.fpsLimit),
            staticAutoEnabled = prefs.getBoolean("staticAutoEnabled", default.staticAutoEnabled),
            staticIntervalMinutes = prefs.getInt("staticIntervalMinutes", default.staticIntervalMinutes),
            staticTarget = enumOrDefault(prefs.getString("staticTarget", null), default.staticTarget),
            exportAspect = enumOrDefault(prefs.getString("exportAspect", null), default.exportAspect),
            realSolarHoursEnabled = prefs.getBoolean("realSolarHoursEnabled", default.realSolarHoursEnabled),
            weatherMode = enumOrDefault(prefs.getString("weatherMode", null), default.weatherMode),
            weatherIntensity = prefs.getFloat("weatherIntensity", default.weatherIntensity),
            locationName = prefs.getString("locationName", default.locationName) ?: default.locationName,
            locationLat = Double.fromBits(prefs.getLong("locationLatBits", nanBits)),
            locationLon = Double.fromBits(prefs.getLong("locationLonBits", nanBits))
        )
    }

    private fun saveToPrefs(cfg: WallpaperConfig) {
        prefs.edit()
            .putString("worldId", cfg.worldId.name)
            .putBoolean("rotateWorldsDaily", cfg.rotateWorldsDaily)
            .putString("timeMode", cfg.timeMode.name)
            .putString("palettePreset", cfg.palettePreset.name)
            .putFloat("monetInfluence", cfg.monetInfluence)
            .putBoolean("monetAuroraSync", cfg.monetAuroraSync)
            .putBoolean("monetGlowsAndParticles", cfg.monetGlowsAndParticles)
            .putBoolean("monetCloudsAndWater", cfg.monetCloudsAndWater)
            .putBoolean("monetIslandAccents", cfg.monetIslandAccents)
            .putInt("customSeedArgb", cfg.customSeedArgb)
            .putBoolean("amoledNight", cfg.amoledNight)
            .putFloat("skySaturation", cfg.skySaturation)
            .putString("auroraMode", cfg.auroraMode.name)
            .putString("auroraPalette", cfg.auroraPalette.name)
            .putFloat("auroraIntensity", cfg.auroraIntensity)
            .putFloat("auroraSpeed", cfg.auroraSpeed)
            .putFloat("cloudDensity", cfg.cloudDensity)
            .putFloat("starDensity", cfg.starDensity)
            .putBoolean("particlesEnabled", cfg.particlesEnabled)
            .putBoolean("parallaxEnabled", cfg.parallaxEnabled)
            .putFloat("islandScale", cfg.islandScale)
            .putFloat("islandVerticalBias", cfg.islandVerticalBias)
            .putString("fpsLimit", cfg.fpsLimit.name)
            .putBoolean("staticAutoEnabled", cfg.staticAutoEnabled)
            .putInt("staticIntervalMinutes", cfg.staticIntervalMinutes)
            .putString("staticTarget", cfg.staticTarget.name)
            .putString("exportAspect", cfg.exportAspect.name)
            .putBoolean("realSolarHoursEnabled", cfg.realSolarHoursEnabled)
            .putString("weatherMode", cfg.weatherMode.name)
            .putFloat("weatherIntensity", cfg.weatherIntensity)
            .putString("locationName", cfg.locationName)
            .putLong("locationLatBits", cfg.locationLat.toRawBits())
            .putLong("locationLonBits", cfg.locationLon.toRawBits())
            .apply()
    }

    private fun readWeatherFromPrefs(): WeatherSnapshot {
        val tempRaw = prefs.getFloat("wx_temp", Float.NaN)
        val sunriseRaw = prefs.getFloat("wx_sunrise", Float.NaN)
        val sunsetRaw = prefs.getFloat("wx_sunset", Float.NaN)
        return WeatherSnapshot(
            condition = enumOrDefault(prefs.getString("wx_condition", null), WeatherCondition.CLEAR),
            temperatureC = if (tempRaw.isNaN()) null else tempRaw,
            cloudCoverPct = prefs.getInt("wx_clouds", 0),
            windSpeedKmh = prefs.getFloat("wx_wind", 0f),
            sunriseHour = if (sunriseRaw.isNaN()) null else sunriseRaw,
            sunsetHour = if (sunsetRaw.isNaN()) null else sunsetRaw,
            fetchedAtMs = prefs.getLong("wx_fetchedMs", 0L),
            dayOfYear = prefs.getInt("wx_dayOfYear", -1)
        )
    }

    companion object {
        private const val PREFS_NAME = "material_worlds_prefs"

        @Volatile
        private var instance: ConfigRepository? = null

        fun getInstance(context: Context): ConfigRepository {
            return instance ?: synchronized(this) {
                instance ?: ConfigRepository(context).also { instance = it }
            }
        }

        private inline fun <reified T : Enum<T>> enumOrDefault(name: String?, fallback: T): T {
            if (name == null) return fallback
            return runCatching { enumValueOf<T>(name) }.getOrDefault(fallback)
        }
    }
}
