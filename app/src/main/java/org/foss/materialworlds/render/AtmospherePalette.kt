package org.foss.materialworlds.render

import org.foss.materialworlds.data.MonetSystemColors
import org.foss.materialworlds.model.PalettePreset
import org.foss.materialworlds.model.SolarTimes
import org.foss.materialworlds.model.WallpaperConfig
import org.foss.materialworlds.model.WeatherCondition
import org.foss.materialworlds.model.WorldId
import kotlin.math.cos

data class AtmosphereState(
    val hour: Float,
    val skyTop: Int,
    val skyMid: Int,
    val skyBottom: Int,
    val horizonGlow: Int,
    val orbColor: Int,
    val isMoon: Boolean,
    val orbProgress: Float,
    val ambientLight: Float,
    val nightFactor: Float,
    val sunsetFactor: Float,
    val lightTint: Int,
    val shadowTint: Int,
    val cloudColor: Int,
    val cloudShadow: Int,
    val accentColor: Int,
    val secondaryAccent: Int,
    val tertiaryAccent: Int,
    val islandMonetMix: Float,
    val waterMonetMix: Float,
    val particleMonetMix: Float,
    val effectiveCloudDensityBoost: Float,
    val weatherVisibilityFactor: Float
) {
    fun tintIsland(baseColor: Int, weight: Float = 1f): Int {
        val strength = (islandMonetMix * weight).coerceIn(0f, 0.85f)
        return if (strength > 0.01f) ColorMath.harmonizeHue(baseColor, accentColor, strength) else baseColor
    }

    fun tintWater(baseColor: Int): Int {
        return if (waterMonetMix > 0.01f) {
            ColorMath.harmonizeHue(baseColor, secondaryAccent, waterMonetMix)
        } else {
            baseColor
        }
    }

    fun tintParticle(baseColor: Int): Int {
        return if (particleMonetMix > 0.01f) {
            val vivid = ColorMath.adjustSaturation(tertiaryAccent, 1.30f)
            ColorMath.harmonizeHue(baseColor, vivid, particleMonetMix)
        } else {
            baseColor
        }
    }
}

object AtmospherePalette {

    private data class SkyKeyframe(
        val hour: Float,
        val top: Int,
        val mid: Int,
        val bottom: Int,
        val lightTint: Int,
        val shadowTint: Int,
        val cloud: Int,
        val ambient: Float,
        val night: Float,
        val sunset: Float
    )

    private fun buildKeyframes(solarTimes: SolarTimes): List<SkyKeyframe> {
        val sunrise = solarTimes.sunriseHour.coerceIn(2.5f, 10.5f)
        val sunset = solarTimes.sunsetHour.coerceIn(13.5f, 22.5f)
        val noon = (sunrise + sunset) * 0.5f
        val preDawn = (sunrise - 1.15f).coerceAtLeast(0.5f)
        val morning = sunrise + (noon - sunrise) * 0.40f
        val lateAfternoon = sunset - (sunset - noon) * 0.35f
        val twilight = (sunset + 1.25f).coerceAtMost(23.5f)

        return listOf(
            SkyKeyframe(0f, 0xFF070D1C.toInt(), 0xFF101D38.toInt(), 0xFF1A2D50.toInt(), 0xFF6B8FD4.toInt(), 0xFF0A1122.toInt(), 0xFF1D2E4E.toInt(), 0.34f, 1.0f, 0.0f),
            SkyKeyframe(preDawn, 0xFF121C3A.toInt(), 0xFF28355E.toInt(), 0xFF56476E.toInt(), 0xFFB088B8.toInt(), 0xFF141B34.toInt(), 0xFF47466D.toInt(), 0.45f, 0.72f, 0.35f),
            SkyKeyframe(sunrise, 0xFF354F80.toInt(), 0xFF886B94.toInt(), 0xFFF59B7C.toInt(), 0xFFFFB68E.toInt(), 0xFF2E3559.toInt(), 0xFFFFCFB8.toInt(), 0.74f, 0.14f, 0.92f),
            SkyKeyframe(morning, 0xFF2485D6.toInt(), 0xFF53B2F2.toInt(), 0xFFA5E1FA.toInt(), 0xFFFFF6E0.toInt(), 0xFF24456B.toInt(), 0xFFF7FCFF.toInt(), 0.94f, 0.0f, 0.10f),
            SkyKeyframe(noon, 0xFF166AC4.toInt(), 0xFF399AE8.toInt(), 0xFF8CD2F8.toInt(), 0xFFFFFFFF.toInt(), 0xFF1F3F66.toInt(), 0xFFFFFFFF.toInt(), 1.0f, 0.0f, 0.0f),
            SkyKeyframe(lateAfternoon, 0xFF2465B3.toInt(), 0xFF5B8EC9.toInt(), 0xFFF2BE8D.toInt(), 0xFFFFDCA8.toInt(), 0xFF2A3D61.toInt(), 0xFFFFF1DF.toInt(), 0.89f, 0.0f, 0.42f),
            SkyKeyframe(sunset, 0xFF282D66.toInt(), 0xFF8D4775.toInt(), 0xFFF77F58.toInt(), 0xFFFF9166.toInt(), 0xFF241E48.toInt(), 0xFFFFB291.toInt(), 0.70f, 0.22f, 1.0f),
            SkyKeyframe(twilight, 0xFF101836.toInt(), 0xFF2B2859.toInt(), 0xFF6B3E6E.toInt(), 0xFFA270B5.toInt(), 0xFF10132C.toInt(), 0xFF473766.toInt(), 0.46f, 0.78f, 0.45f),
            SkyKeyframe(24.0f, 0xFF070D1C.toInt(), 0xFF101D38.toInt(), 0xFF1A2D50.toInt(), 0xFF6B8FD4.toInt(), 0xFF0A1122.toInt(), 0xFF1D2E4E.toInt(), 0.34f, 1.0f, 0.0f)
        )
    }

    fun evaluate(
        hourRaw: Float,
        worldId: WorldId,
        config: WallpaperConfig,
        monet: MonetSystemColors,
        solarTimes: SolarTimes = SolarTimes(),
        weather: WeatherCondition = WeatherCondition.CLEAR
    ): AtmosphereState {
        val hour = ((hourRaw % 24f) + 24f) % 24f
        val sunrise = solarTimes.sunriseHour.coerceIn(2.5f, 10.5f)
        val sunset = solarTimes.sunsetHour.coerceIn(13.5f, 22.5f)
        val keyframes = buildKeyframes(solarTimes)

        var prev = keyframes.first()
        var next = keyframes.last()
        for (i in 0 until keyframes.size - 1) {
            val a = keyframes[i]
            val b = keyframes[i + 1]
            if (hour >= a.hour && hour <= b.hour) {
                prev = a
                next = b
                break
            }
        }

        val span = (next.hour - prev.hour).coerceAtLeast(0.001f)
        val rawT = ((hour - prev.hour) / span).coerceIn(0f, 1f)
        val t = (1f - cos(rawT * Math.PI.toFloat())) * 0.5f

        var skyTop = ColorMath.lerpColor(prev.top, next.top, t)
        var skyMid = ColorMath.lerpColor(prev.mid, next.mid, t)
        var skyBottom = ColorMath.lerpColor(prev.bottom, next.bottom, t)
        var lightTint = ColorMath.lerpColor(prev.lightTint, next.lightTint, t)
        var shadowTint = ColorMath.lerpColor(prev.shadowTint, next.shadowTint, t)
        var cloud = ColorMath.lerpColor(prev.cloud, next.cloud, t)
        var ambient = prev.ambient + (next.ambient - prev.ambient) * t
        val night = prev.night + (next.night - prev.night) * t
        val sunsetFactor = prev.sunset + (next.sunset - prev.sunset) * t

        val worldHueSeed = when (worldId) {
            WorldId.VOLCANIC_PEAK -> 0xFFE65100.toInt()
            WorldId.ARCTIC_FJORD -> 0xFF4DD0E1.toInt()
            WorldId.SAKURA_SHRINE -> 0xFFF48FB1.toInt()
            WorldId.DESERT_OASIS -> 0xFFFFB74D.toInt()
            WorldId.RED_CANYON -> 0xFFE66C40.toInt()
            WorldId.TROPICAL_ATOLL -> 0xFF00BFA5.toInt()
            WorldId.SKYLINE_CITADEL -> 0xFF5C6BC0.toInt()
            WorldId.AUTUMN_MILL -> 0xFFFF8A65.toInt()
            WorldId.MONET_MONOLITH -> monet.primary
            else -> 0
        }
        if (worldHueSeed != 0 && config.palettePreset == PalettePreset.CLASSIC_MATERIAL) {
            val subtle = if (worldId == WorldId.MONET_MONOLITH) 0.42f else 0.15f
            skyMid = ColorMath.harmonizeHue(skyMid, worldHueSeed, subtle)
            skyBottom = ColorMath.harmonizeHue(skyBottom, worldHueSeed, subtle * 1.2f)
        }

        val (presetPrimary, presetSecondary, presetTertiary, skyInfluence) = when (config.palettePreset) {
            PalettePreset.CLASSIC_MATERIAL ->
                Quad(monet.primary, monet.secondary, monet.tertiary, 0f)
            PalettePreset.MONET_DYNAMIC ->
                Quad(monet.primary, monet.secondary, monet.tertiary, config.monetInfluence)
            PalettePreset.CUSTOM_SEED -> {
                val seed = config.customSeedArgb
                val sec = ColorMath.harmonizeHue(0xFF26C6DA.toInt(), seed, 0.55f)
                val ter = ColorMath.harmonizeHue(0xFF7C4DFF.toInt(), seed, 0.50f)
                Quad(seed, sec, ter, config.monetInfluence.coerceAtLeast(0.45f))
            }
            PalettePreset.NORDIC_FROST ->
                Quad(0xFF64B5F6.toInt(), 0xFF80DEEA.toInt(), 0xFF90CAF9.toInt(), 0.58f)
            PalettePreset.SYNTHWAVE ->
                Quad(0xFFD500F9.toInt(), 0xFF00E5FF.toInt(), 0xFFFF4081.toInt(), 0.68f)
            PalettePreset.SOLARIZED_WARM ->
                Quad(0xFFFF8F00.toInt(), 0xFFFF5252.toInt(), 0xFFFFCA28.toInt(), 0.55f)
            PalettePreset.MATCHA_ZEN ->
                Quad(0xFF4CAF50.toInt(), 0xFF80CBC4.toInt(), 0xFFA5D6A7.toInt(), 0.52f)
        }

        if (skyInfluence > 0.01f) {
            skyTop = ColorMath.harmonizeHue(skyTop, presetPrimary, skyInfluence * 0.75f)
            skyMid = ColorMath.harmonizeHue(skyMid, presetPrimary, skyInfluence * 0.85f)
            skyBottom = ColorMath.harmonizeHue(skyBottom, presetTertiary, skyInfluence * 0.70f)
            lightTint = ColorMath.harmonizeHue(lightTint, presetSecondary, skyInfluence * 0.45f)
            shadowTint = ColorMath.harmonizeHue(shadowTint, presetPrimary, skyInfluence * 0.65f)
        }

        val cloudInfluence = when {
            config.monetCloudsAndWater -> config.monetInfluence.coerceAtLeast(0.48f)
            skyInfluence > 0.01f -> skyInfluence * 0.35f
            else -> 0f
        }
        if (cloudInfluence > 0.01f) {
            cloud = ColorMath.harmonizeHue(cloud, presetSecondary, cloudInfluence)
        }

        skyTop = ColorMath.adjustSaturation(skyTop, config.skySaturation)
        skyMid = ColorMath.adjustSaturation(skyMid, config.skySaturation)
        skyBottom = ColorMath.adjustSaturation(skyBottom, config.skySaturation)

        // Apply atmospheric weather mood
        val (cloudBoost, starVisibilityFactor) = when (weather) {
            WeatherCondition.CLEAR -> 0f to 1.0f
            WeatherCondition.PARTLY_CLOUDY -> 0.65f to 0.72f
            WeatherCondition.OVERCAST -> {
                val slate = ColorMath.lerpColor(0xFF455A64.toInt(), 0xFF1A2332.toInt(), night)
                skyTop = ColorMath.lerpColor(skyTop, slate, 0.36f)
                skyMid = ColorMath.lerpColor(skyMid, slate, 0.30f)
                skyBottom = ColorMath.lerpColor(skyBottom, slate, 0.22f)
                cloud = ColorMath.lerpColor(cloud, 0xFF78909C.toInt(), 0.40f * (1f - night * 0.5f))
                ambient *= 0.88f
                0.88f to 0.25f
            }
            WeatherCondition.FOG -> {
                val mistTint = ColorMath.lerpColor(0xFFB0BEC5.toInt(), 0xFF263238.toInt(), night)
                skyMid = ColorMath.lerpColor(skyMid, mistTint, 0.32f)
                skyBottom = ColorMath.lerpColor(skyBottom, mistTint, 0.52f)
                cloud = ColorMath.lerpColor(cloud, mistTint, 0.45f)
                ambient *= 0.85f
                0.70f to 0.20f
            }
            WeatherCondition.DRIZZLE -> {
                val slate = ColorMath.lerpColor(0xFF3E5263.toInt(), 0xFF141E2C.toInt(), night)
                skyTop = ColorMath.lerpColor(skyTop, slate, 0.34f)
                skyMid = ColorMath.lerpColor(skyMid, slate, 0.30f)
                cloud = ColorMath.lerpColor(cloud, 0xFF607D8B.toInt(), 0.45f)
                ambient *= 0.84f
                0.85f to 0.28f
            }
            WeatherCondition.RAIN -> {
                val stormSlate = ColorMath.lerpColor(0xFF2F4152.toInt(), 0xFF101824.toInt(), night)
                skyTop = ColorMath.lerpColor(skyTop, stormSlate, 0.48f)
                skyMid = ColorMath.lerpColor(skyMid, stormSlate, 0.42f)
                skyBottom = ColorMath.lerpColor(skyBottom, stormSlate, 0.30f)
                cloud = ColorMath.lerpColor(cloud, 0xFF455A64.toInt(), 0.55f)
                ambient *= 0.78f
                0.95f to 0.15f
            }
            WeatherCondition.SNOW -> {
                val winterMist = ColorMath.lerpColor(0xFFCFD8DC.toInt(), 0xFF1E293B.toInt(), night)
                skyTop = ColorMath.lerpColor(skyTop, winterMist, 0.28f)
                skyMid = ColorMath.lerpColor(skyMid, winterMist, 0.34f)
                skyBottom = ColorMath.lerpColor(skyBottom, winterMist, 0.42f)
                ambient *= 0.90f
                0.80f to 0.30f
            }
            WeatherCondition.THUNDERSTORM -> {
                val thunderDark = ColorMath.lerpColor(0xFF1D2736.toInt(), 0xFF0A0F18.toInt(), night)
                skyTop = ColorMath.lerpColor(skyTop, thunderDark, 0.62f)
                skyMid = ColorMath.lerpColor(skyMid, thunderDark, 0.56f)
                skyBottom = ColorMath.lerpColor(skyBottom, thunderDark, 0.42f)
                cloud = ColorMath.lerpColor(cloud, 0xFF263238.toInt(), 0.68f)
                ambient *= 0.72f
                1.0f to 0.10f
            }
        }

        if (config.amoledNight && night > 0.05f) {
            val black = 0xFF000000.toInt()
            val deep = 0xFF050811.toInt()
            skyTop = ColorMath.lerpColor(skyTop, black, (night * 1.15f).coerceIn(0f, 1f))
            skyMid = ColorMath.lerpColor(skyMid, black, (night * 0.92f).coerceIn(0f, 1f))
            skyBottom = ColorMath.lerpColor(skyBottom, deep, (night * 0.78f).coerceIn(0f, 1f))
        }

        val isMoon = hour < sunrise || hour >= sunset
        val orbProgress = if (!isMoon) {
            ((hour - sunrise) / (sunset - sunrise).coerceAtLeast(1f)).coerceIn(0f, 1f)
        } else {
            val nightLen = ((24f - sunset) + sunrise).coerceAtLeast(1f)
            val elapsedNight = if (hour >= sunset) hour - sunset else (24f - sunset) + hour
            (elapsedNight / nightLen).coerceIn(0f, 1f)
        }

        var orbColor = if (isMoon) {
            0xFFF4F7FF.toInt()
        } else {
            ColorMath.lerpColor(0xFFFFF8E1.toInt(), 0xFFFF8A50.toInt(), sunsetFactor)
        }
        if (config.monetGlowsAndParticles && isMoon) {
            orbColor = ColorMath.harmonizeHue(orbColor, presetSecondary, 0.35f)
        }

        var horizonGlow = ColorMath.lerpColor(skyBottom, orbColor, 0.35f + 0.35f * sunsetFactor)
        if (config.monetGlowsAndParticles) {
            horizonGlow = ColorMath.harmonizeHue(horizonGlow, presetPrimary, config.monetInfluence * 0.55f)
        }

        val cloudShadow = ColorMath.lerpColor(cloud, shadowTint, 0.32f)

        val islandMix = when {
            config.monetIslandAccents -> config.monetInfluence.coerceAtLeast(0.45f)
            config.palettePreset == PalettePreset.MONET_DYNAMIC ||
                config.palettePreset == PalettePreset.CUSTOM_SEED -> config.monetInfluence * 0.42f
            else -> 0f
        }

        val waterMix = if (config.monetCloudsAndWater) {
            config.monetInfluence.coerceAtLeast(0.50f)
        } else {
            skyInfluence * 0.35f
        }

        val particleMix = if (config.monetGlowsAndParticles) {
            config.monetInfluence.coerceAtLeast(0.55f)
        } else {
            0f
        }

        return AtmosphereState(
            hour = hour,
            skyTop = skyTop,
            skyMid = skyMid,
            skyBottom = skyBottom,
            horizonGlow = horizonGlow,
            orbColor = orbColor,
            isMoon = isMoon,
            orbProgress = orbProgress,
            ambientLight = ambient,
            nightFactor = night,
            sunsetFactor = sunsetFactor,
            lightTint = lightTint,
            shadowTint = shadowTint,
            cloudColor = cloud,
            cloudShadow = cloudShadow,
            accentColor = presetPrimary,
            secondaryAccent = presetSecondary,
            tertiaryAccent = presetTertiary,
            islandMonetMix = islandMix,
            waterMonetMix = waterMix,
            particleMonetMix = particleMix,
            effectiveCloudDensityBoost = cloudBoost,
            weatherVisibilityFactor = starVisibilityFactor
        )
    }

    private data class Quad(
        val first: Int,
        val second: Int,
        val third: Int,
        val fourth: Float
    )
}
