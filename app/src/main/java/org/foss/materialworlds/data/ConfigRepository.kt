package org.foss.materialworlds.data

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Process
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
import org.json.JSONObject
import java.io.File

data class MonetSystemColors(
    val primary: Int,
    val secondary: Int,
    val tertiary: Int
)

class ConfigRepository private constructor(context: Context) {

    private val appContext = context.applicationContext
    private val ioLock = Any()
    private val configFile = File(appContext.filesDir, "config.json")
    private val weatherFile = File(appContext.filesDir, "weather.json")
    private val myPid = Process.myPid()

    private val _config = MutableStateFlow(loadInitialConfig())
    val config: StateFlow<WallpaperConfig> = _config.asStateFlow()

    private val _weatherSnapshot = MutableStateFlow(loadInitialWeather())
    val weatherSnapshot: StateFlow<WeatherSnapshot> = _weatherSnapshot.asStateFlow()

    private val syncReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != ACTION_DATA_CHANGED) return
            if (intent.getIntExtra(EXTRA_SOURCE_PID, -1) == myPid) return
            reloadFromDisk()
        }
    }

    init {
        ContextCompat.registerReceiver(
            appContext,
            syncReceiver,
            IntentFilter(ACTION_DATA_CHANGED),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    fun current(): WallpaperConfig = _config.value

    fun currentWeatherSnapshot(): WeatherSnapshot = _weatherSnapshot.value

    fun reloadFromDisk() {
        synchronized(ioLock) {
            if (configFile.exists()) {
                _config.value = readConfigJson()
            }
            if (weatherFile.exists()) {
                _weatherSnapshot.value = readWeatherJson()
            }
        }
    }

    fun update(transform: (WallpaperConfig) -> WallpaperConfig) {
        val updated: WallpaperConfig
        synchronized(ioLock) {
            val base = if (configFile.exists()) readConfigJson() else _config.value
            updated = transform(base)
            writeConfigJson(updated)
            _config.value = updated
        }
        notifyOtherProcesses()
    }

    fun saveWeatherSnapshot(snapshot: WeatherSnapshot) {
        synchronized(ioLock) {
            writeWeatherJson(snapshot)
            _weatherSnapshot.value = snapshot
        }
        notifyOtherProcesses()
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

    private fun notifyOtherProcesses() {
        val intent = Intent(ACTION_DATA_CHANGED).apply {
            setPackage(appContext.packageName)
            putExtra(EXTRA_SOURCE_PID, myPid)
        }
        appContext.sendBroadcast(intent)
    }

    private fun loadInitialConfig(): WallpaperConfig = synchronized(ioLock) {
        if (configFile.exists()) {
            return@synchronized readConfigJson()
        }
        val migrated = readLegacyPrefsConfig()
        writeConfigJson(migrated)
        migrated
    }

    private fun loadInitialWeather(): WeatherSnapshot = synchronized(ioLock) {
        if (weatherFile.exists()) {
            return@synchronized readWeatherJson()
        }
        val migrated = readLegacyPrefsWeather()
        if (migrated.fetchedAtMs > 0L) {
            writeWeatherJson(migrated)
        }
        migrated
    }

    private fun readConfigJson(): WallpaperConfig {
        val def = WallpaperConfig()
        return runCatching {
            val obj = JSONObject(configFile.readText())
            val lat = if (obj.has("locationLat") && !obj.isNull("locationLat")) obj.getDouble("locationLat") else Double.NaN
            val lon = if (obj.has("locationLon") && !obj.isNull("locationLon")) obj.getDouble("locationLon") else Double.NaN
            WallpaperConfig(
                worldId = enumOrDefault(obj.optString("worldId", ""), def.worldId),
                rotateWorldsDaily = obj.optBoolean("rotateWorldsDaily", def.rotateWorldsDaily),
                timeMode = enumOrDefault(obj.optString("timeMode", ""), def.timeMode),
                palettePreset = enumOrDefault(obj.optString("palettePreset", ""), def.palettePreset),
                monetInfluence = obj.optDouble("monetInfluence", def.monetInfluence.toDouble()).toFloat(),
                monetAuroraSync = obj.optBoolean("monetAuroraSync", def.monetAuroraSync),
                monetGlowsAndParticles = obj.optBoolean("monetGlowsAndParticles", def.monetGlowsAndParticles),
                monetCloudsAndWater = obj.optBoolean("monetCloudsAndWater", def.monetCloudsAndWater),
                monetIslandAccents = obj.optBoolean("monetIslandAccents", def.monetIslandAccents),
                customSeedArgb = obj.optInt("customSeedArgb", def.customSeedArgb),
                amoledNight = obj.optBoolean("amoledNight", def.amoledNight),
                skySaturation = obj.optDouble("skySaturation", def.skySaturation.toDouble()).toFloat(),
                auroraMode = enumOrDefault(obj.optString("auroraMode", ""), def.auroraMode),
                auroraPalette = enumOrDefault(obj.optString("auroraPalette", ""), def.auroraPalette),
                auroraIntensity = obj.optDouble("auroraIntensity", def.auroraIntensity.toDouble()).toFloat(),
                auroraSpeed = obj.optDouble("auroraSpeed", def.auroraSpeed.toDouble()).toFloat(),
                cloudDensity = obj.optDouble("cloudDensity", def.cloudDensity.toDouble()).toFloat(),
                starDensity = obj.optDouble("starDensity", def.starDensity.toDouble()).toFloat(),
                particlesEnabled = obj.optBoolean("particlesEnabled", def.particlesEnabled),
                parallaxEnabled = obj.optBoolean("parallaxEnabled", def.parallaxEnabled),
                islandScale = obj.optDouble("islandScale", def.islandScale.toDouble()).toFloat(),
                islandVerticalBias = obj.optDouble("islandVerticalBias", def.islandVerticalBias.toDouble()).toFloat(),
                fpsLimit = enumOrDefault(obj.optString("fpsLimit", ""), def.fpsLimit),
                staticAutoEnabled = obj.optBoolean("staticAutoEnabled", def.staticAutoEnabled),
                staticIntervalMinutes = obj.optInt("staticIntervalMinutes", def.staticIntervalMinutes),
                staticTarget = enumOrDefault(obj.optString("staticTarget", ""), def.staticTarget),
                exportAspect = enumOrDefault(obj.optString("exportAspect", ""), def.exportAspect),
                realSolarHoursEnabled = obj.optBoolean("realSolarHoursEnabled", def.realSolarHoursEnabled),
                weatherMode = enumOrDefault(obj.optString("weatherMode", ""), def.weatherMode),
                weatherIntensity = obj.optDouble("weatherIntensity", def.weatherIntensity.toDouble()).toFloat(),
                locationName = obj.optString("locationName", def.locationName),
                locationLat = lat,
                locationLon = lon
            )
        }.getOrDefault(def)
    }

    private fun writeConfigJson(cfg: WallpaperConfig) {
        val obj = JSONObject().apply {
            put("worldId", cfg.worldId.name)
            put("rotateWorldsDaily", cfg.rotateWorldsDaily)
            put("timeMode", cfg.timeMode.name)
            put("palettePreset", cfg.palettePreset.name)
            put("monetInfluence", cfg.monetInfluence.toDouble())
            put("monetAuroraSync", cfg.monetAuroraSync)
            put("monetGlowsAndParticles", cfg.monetGlowsAndParticles)
            put("monetCloudsAndWater", cfg.monetCloudsAndWater)
            put("monetIslandAccents", cfg.monetIslandAccents)
            put("customSeedArgb", cfg.customSeedArgb)
            put("amoledNight", cfg.amoledNight)
            put("skySaturation", cfg.skySaturation.toDouble())
            put("auroraMode", cfg.auroraMode.name)
            put("auroraPalette", cfg.auroraPalette.name)
            put("auroraIntensity", cfg.auroraIntensity.toDouble())
            put("auroraSpeed", cfg.auroraSpeed.toDouble())
            put("cloudDensity", cfg.cloudDensity.toDouble())
            put("starDensity", cfg.starDensity.toDouble())
            put("particlesEnabled", cfg.particlesEnabled)
            put("parallaxEnabled", cfg.parallaxEnabled)
            put("islandScale", cfg.islandScale.toDouble())
            put("islandVerticalBias", cfg.islandVerticalBias.toDouble())
            put("fpsLimit", cfg.fpsLimit.name)
            put("staticAutoEnabled", cfg.staticAutoEnabled)
            put("staticIntervalMinutes", cfg.staticIntervalMinutes)
            put("staticTarget", cfg.staticTarget.name)
            put("exportAspect", cfg.exportAspect.name)
            put("realSolarHoursEnabled", cfg.realSolarHoursEnabled)
            put("weatherMode", cfg.weatherMode.name)
            put("weatherIntensity", cfg.weatherIntensity.toDouble())
            put("locationName", cfg.locationName)
            put("locationLat", if (cfg.locationLat.isNaN()) JSONObject.NULL else cfg.locationLat)
            put("locationLon", if (cfg.locationLon.isNaN()) JSONObject.NULL else cfg.locationLon)
        }
        atomicWrite(configFile, obj.toString())
    }

    private fun readWeatherJson(): WeatherSnapshot {
        val def = WeatherSnapshot()
        return runCatching {
            val obj = JSONObject(weatherFile.readText())
            val temp = if (obj.has("temperatureC") && !obj.isNull("temperatureC")) {
                obj.getDouble("temperatureC").toFloat()
            } else null
            val sr = if (obj.has("sunriseHour") && !obj.isNull("sunriseHour")) {
                obj.getDouble("sunriseHour").toFloat()
            } else null
            val ss = if (obj.has("sunsetHour") && !obj.isNull("sunsetHour")) {
                obj.getDouble("sunsetHour").toFloat()
            } else null
            WeatherSnapshot(
                condition = enumOrDefault(obj.optString("condition", ""), def.condition),
                temperatureC = temp,
                cloudCoverPct = obj.optInt("cloudCoverPct", def.cloudCoverPct),
                windSpeedKmh = obj.optDouble("windSpeedKmh", def.windSpeedKmh.toDouble()).toFloat(),
                sunriseHour = sr,
                sunsetHour = ss,
                fetchedAtMs = obj.optLong("fetchedAtMs", def.fetchedAtMs),
                dayOfYear = obj.optInt("dayOfYear", def.dayOfYear)
            )
        }.getOrDefault(def)
    }

    private fun writeWeatherJson(snap: WeatherSnapshot) {
        val obj = JSONObject().apply {
            put("condition", snap.condition.name)
            put("temperatureC", snap.temperatureC?.toDouble() ?: JSONObject.NULL)
            put("cloudCoverPct", snap.cloudCoverPct)
            put("windSpeedKmh", snap.windSpeedKmh.toDouble())
            put("sunriseHour", snap.sunriseHour?.toDouble() ?: JSONObject.NULL)
            put("sunsetHour", snap.sunsetHour?.toDouble() ?: JSONObject.NULL)
            put("fetchedAtMs", snap.fetchedAtMs)
            put("dayOfYear", snap.dayOfYear)
        }
        atomicWrite(weatherFile, obj.toString())
    }

    private fun atomicWrite(target: File, content: String) {
        val tmp = File(target.parentFile, "${target.name}.tmp")
        tmp.writeText(content)
        if (!tmp.renameTo(target)) {
            target.writeText(content)
            tmp.delete()
        }
    }

    private fun readLegacyPrefsConfig(): WallpaperConfig {
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val default = WallpaperConfig()
        if (!prefs.contains("worldId")) return default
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

    private fun readLegacyPrefsWeather(): WeatherSnapshot {
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.contains("wx_fetchedMs")) return WeatherSnapshot()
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
        const val ACTION_DATA_CHANGED = "org.foss.materialworlds.ACTION_DATA_CHANGED"
        private const val EXTRA_SOURCE_PID = "source_pid"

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
