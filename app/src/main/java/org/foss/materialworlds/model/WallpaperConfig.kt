package org.foss.materialworlds.model

enum class WorldId(
    val title: String,
    val subtitle: String
) {
    PINE_HAVEN(
        title = "Bosque Esmeralda",
        subtitle = "Pinos geométricos, cabaña iluminada y cascada flotante"
    ),
    ALPINE_PEAKS(
        title = "Cumbres Alpinas",
        subtitle = "Picos gemelos nevados, nubes bajas y arroyo de montaña"
    ),
    TROPICAL_ATOLL(
        title = "Atolón Tropical",
        subtitle = "Laguna coralina turquesa, colinas suaves y palmeras"
    ),
    RED_CANYON(
        title = "Meseta Roja",
        subtitle = "Estratos de arenisca, buttes monumentales y cactus"
    ),
    SKYLINE_CITADEL(
        title = "Ciudadela Minimal",
        subtitle = "Torres geométricas Material que se iluminan de noche"
    ),
    VOLCANIC_PEAK(
        title = "Cumbre Volcánica",
        subtitle = "Aguja de basalto, caldera ardiente y ríos de lava"
    ),
    ARCTIC_FJORD(
        title = "Glaciar Ártico",
        subtitle = "Cristales polares, abetos nevados e icebergs en órbita"
    ),
    SOLSTICE_LIGHTHOUSE(
        title = "Faro del Solsticio",
        subtitle = "Acantilado costero, haz de luz nocturno y velero"
    ),
    SAKURA_SHRINE(
        title = "Santuario Sakura",
        subtitle = "Torii minimalista, cerezos en flor y farol de piedra"
    ),
    DESERT_OASIS(
        title = "Oasis Astral",
        subtitle = "Pirámides facetadas, palmeras y laguna turquesa"
    ),
    MONET_MONOLITH(
        title = "Monolito Monet",
        subtitle = "Ruinas flotantes y cristal sincronizado con tu tema"
    ),
    AUTUMN_MILL(
        title = "Molino de Otoño",
        subtitle = "Terrazas ámbar, aspas de viento y hojas doradas"
    )
}

enum class TimeMode(val label: String, val fixedHour: Float?) {
    REAL_TIME("Automático (Hora real)", null),
    DAWN("Amanecer", 6.2f),
    MORNING("Mañana", 9.5f),
    NOON("Mediodía", 13.5f),
    SUNSET("Atardecer", 18.5f),
    TWILIGHT("Crepúsculo", 20.4f),
    NIGHT("Noche", 0.5f)
}

enum class PalettePreset(val label: String, val description: String) {
    CLASSIC_MATERIAL("Material Clásico", "Paletas originales vibrantes por escena"),
    MONET_DYNAMIC("Material You (Monet)", "Armoniza toda la atmósfera con los colores dinámicos del sistema"),
    NORDIC_FROST("Nordic Frost", "Tonos árticos suaves y pizarras azuladas"),
    SYNTHWAVE("Synthwave", "Degradados neón violeta, magenta y cian"),
    SOLARIZED_WARM("Solar Ámbar", "Tonos cálidos dorados y terracota"),
    MATCHA_ZEN("Matcha Zen", "Verdes orgánicos y bruma suave"),
    CUSTOM_SEED("Color Personalizado", "Elige tu propio color semilla base")
}

enum class AuroraMode(val label: String) {
    NIGHT_ONLY("Solo de noche"),
    ALWAYS("Siempre visible"),
    OFF("Desactivada")
}

enum class AuroraPalette(val label: String) {
    MONET_ACCENT("Dinámica Monet"),
    EMERALD_CYAN("Boreal Esmeralda y Cian"),
    VIOLET_ROSE("Cósmica Violeta y Rosa"),
    SOLAR_GOLD("Tormenta Solar Dorada"),
    BOREAL_SPECTRUM("Espectro Polar Completo")
}

enum class FpsLimit(val label: String, val fps: Int) {
    ECO_15("Eco (15 FPS)", 15),
    BALANCED_30("Equilibrado (30 FPS)", 30),
    SMOOTH_60("Fluido (60 FPS)", 60)
}

enum class StaticTarget(val label: String) {
    BOTH("Inicio y Bloqueo"),
    HOME("Solo pantalla de inicio"),
    LOCK("Solo pantalla de bloqueo")
}

enum class PreviewAspect(val label: String, val ratioWh: Float?) {
    DEVICE("Tu pantalla", null),
    SQUARE_1_1("1:1", 1.0f),
    CLASSIC_3_2("3:2", 2f / 3f),
    CLASSIC_16_9("16:9", 9f / 16f),
    SLAB_20_9("20:9 Slab", 9f / 20f)
}

enum class ExportAspect(val label: String, val widthPx: Int, val heightPx: Int) {
    NATIVE_SCREEN("Resolución exacta de pantalla", 0, 0),
    SQUARE_1_1("1:1 Cuadrado (1440×1440)", 1440, 1440),
    KEY_3_2("3:2 Clásico (1440×2160)", 1440, 2160),
    CLASSIC_16_9("16:9 Clásico (1440×2560)", 1440, 2560),
    SLAB_20_9("20:9 Slab WQHD+ (1440×3200)", 1440, 3200)
}

enum class WeatherCondition(val label: String) {
    CLEAR("Despejado"),
    PARTLY_CLOUDY("Parcialmente nublado"),
    OVERCAST("Nublado"),
    FOG("Niebla"),
    DRIZZLE("Llovizna"),
    RAIN("Lluvia"),
    SNOW("Nieve"),
    THUNDERSTORM("Tormenta");

    companion object {
        fun fromWmoCode(code: Int): WeatherCondition = when (code) {
            0, 1 -> CLEAR
            2 -> PARTLY_CLOUDY
            3 -> OVERCAST
            45, 48 -> FOG
            in 51..57 -> DRIZZLE
            in 61..67, in 80..82 -> RAIN
            in 71..77, 85, 86 -> SNOW
            95, 96, 99 -> THUNDERSTORM
            else -> CLEAR
        }
    }
}

enum class WeatherMode(val label: String, val fixedCondition: WeatherCondition?) {
    OFF("Desactivado", null),
    REAL_AUTO("Clima real (Auto)", null),
    CLEAR("Despejado", WeatherCondition.CLEAR),
    OVERCAST("Nublado", WeatherCondition.OVERCAST),
    FOG("Niebla", WeatherCondition.FOG),
    RAIN("Lluvia", WeatherCondition.RAIN),
    SNOW("Nieve", WeatherCondition.SNOW),
    THUNDERSTORM("Tormenta", WeatherCondition.THUNDERSTORM)
}

data class SolarTimes(
    val sunriseHour: Float = 6.5f,
    val sunsetHour: Float = 18.5f
)

data class WeatherSnapshot(
    val condition: WeatherCondition = WeatherCondition.CLEAR,
    val temperatureC: Float? = null,
    val cloudCoverPct: Int = 0,
    val windSpeedKmh: Float = 0f,
    val sunriseHour: Float? = null,
    val sunsetHour: Float? = null,
    val fetchedAtMs: Long = 0L,
    val dayOfYear: Int = -1
)

data class CitySearchResult(
    val name: String,
    val region: String,
    val country: String,
    val latitude: Double,
    val longitude: Double
)

data class WallpaperConfig(
    val worldId: WorldId = WorldId.PINE_HAVEN,
    val rotateWorldsDaily: Boolean = false,
    val timeMode: TimeMode = TimeMode.REAL_TIME,
    val palettePreset: PalettePreset = PalettePreset.CLASSIC_MATERIAL,
    val monetInfluence: Float = 0.55f,
    val monetAuroraSync: Boolean = true,
    val monetGlowsAndParticles: Boolean = true,
    val monetCloudsAndWater: Boolean = false,
    val monetIslandAccents: Boolean = false,
    val customSeedArgb: Int = 0xFF26A69A.toInt(),
    val amoledNight: Boolean = false,
    val skySaturation: Float = 1.0f,
    val auroraMode: AuroraMode = AuroraMode.NIGHT_ONLY,
    val auroraPalette: AuroraPalette = AuroraPalette.MONET_ACCENT,
    val auroraIntensity: Float = 0.85f,
    val auroraSpeed: Float = 1.0f,
    val cloudDensity: Float = 0.65f,
    val starDensity: Float = 0.75f,
    val particlesEnabled: Boolean = true,
    val parallaxEnabled: Boolean = true,
    val islandScale: Float = 1.0f,
    val islandVerticalBias: Float = 0.0f,
    val fpsLimit: FpsLimit = FpsLimit.BALANCED_30,
    val staticAutoEnabled: Boolean = false,
    val staticIntervalMinutes: Int = 60,
    val staticTarget: StaticTarget = StaticTarget.BOTH,
    val exportAspect: ExportAspect = ExportAspect.NATIVE_SCREEN,
    val realSolarHoursEnabled: Boolean = false,
    val weatherMode: WeatherMode = WeatherMode.OFF,
    val weatherIntensity: Float = 1.0f,
    val locationName: String = "",
    val locationLat: Double = Double.NaN,
    val locationLon: Double = Double.NaN
) {
    val hasLocation: Boolean
        get() = !locationLat.isNaN() && !locationLon.isNaN()
}
