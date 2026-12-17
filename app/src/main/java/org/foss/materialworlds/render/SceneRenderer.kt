package org.foss.materialworlds.render

import android.graphics.Bitmap
import android.graphics.Canvas
import org.foss.materialworlds.data.MonetSystemColors
import org.foss.materialworlds.data.SolarCalculator
import org.foss.materialworlds.model.WallpaperConfig
import org.foss.materialworlds.model.WeatherCondition
import org.foss.materialworlds.model.WeatherMode
import org.foss.materialworlds.model.WeatherSnapshot
import org.foss.materialworlds.model.WorldId
import org.foss.materialworlds.render.worlds.AlpinePeaksWorld
import org.foss.materialworlds.render.worlds.ArcticFjordWorld
import org.foss.materialworlds.render.worlds.AutumnMillWorld
import org.foss.materialworlds.render.worlds.DesertOasisWorld
import org.foss.materialworlds.render.worlds.IslandWorldDrawer
import org.foss.materialworlds.render.worlds.MonetMonolithWorld
import org.foss.materialworlds.render.worlds.PineHavenWorld
import org.foss.materialworlds.render.worlds.RedCanyonWorld
import org.foss.materialworlds.render.worlds.SakuraShrineWorld
import org.foss.materialworlds.render.worlds.SkylineCitadelWorld
import org.foss.materialworlds.render.worlds.SolsticeLighthouseWorld
import org.foss.materialworlds.render.worlds.TropicalAtollWorld
import org.foss.materialworlds.render.worlds.VolcanicPeakWorld
import java.util.Calendar
import kotlin.math.max
import kotlin.math.sin

object SceneRenderer {

    private val drawers: Map<WorldId, IslandWorldDrawer> = mapOf(
        WorldId.PINE_HAVEN to PineHavenWorld,
        WorldId.ALPINE_PEAKS to AlpinePeaksWorld,
        WorldId.TROPICAL_ATOLL to TropicalAtollWorld,
        WorldId.RED_CANYON to RedCanyonWorld,
        WorldId.SKYLINE_CITADEL to SkylineCitadelWorld,
        WorldId.VOLCANIC_PEAK to VolcanicPeakWorld,
        WorldId.ARCTIC_FJORD to ArcticFjordWorld,
        WorldId.SOLSTICE_LIGHTHOUSE to SolsticeLighthouseWorld,
        WorldId.SAKURA_SHRINE to SakuraShrineWorld,
        WorldId.DESERT_OASIS to DesertOasisWorld,
        WorldId.MONET_MONOLITH to MonetMonolithWorld,
        WorldId.AUTUMN_MILL to AutumnMillWorld
    )

    fun resolveActiveWorld(config: WallpaperConfig): WorldId {
        if (!config.rotateWorldsDaily) return config.worldId
        val dayOfYear = Calendar.getInstance().get(Calendar.DAY_OF_YEAR)
        val all = WorldId.entries
        return all[dayOfYear % all.size]
    }

    fun resolveCurrentHour(config: WallpaperConfig, overrideHour: Float? = null): Float {
        if (overrideHour != null) return overrideHour
        config.timeMode.fixedHour?.let { return it }
        val cal = Calendar.getInstance()
        val h = cal.get(Calendar.HOUR_OF_DAY)
        val m = cal.get(Calendar.MINUTE)
        val s = cal.get(Calendar.SECOND)
        return h + (m / 60f) + (s / 3600f)
    }

    fun resolveActiveWeather(config: WallpaperConfig, snapshot: WeatherSnapshot): WeatherCondition {
        return when (config.weatherMode) {
            WeatherMode.OFF -> WeatherCondition.CLEAR
            WeatherMode.REAL_AUTO -> snapshot.condition
            else -> config.weatherMode.fixedCondition ?: WeatherCondition.CLEAR
        }
    }

    fun render(
        canvas: Canvas,
        width: Int,
        height: Int,
        config: WallpaperConfig,
        monet: MonetSystemColors,
        weatherSnapshot: WeatherSnapshot = WeatherSnapshot(),
        timeSec: Float = 0f,
        xOffsetFraction: Float = 0.5f,
        overrideHour: Float? = null
    ) {
        if (width <= 0 || height <= 0) return

        val vp = ViewportLayout.compute(
            width = width,
            height = height,
            userScale = config.islandScale,
            userVerticalBias = config.islandVerticalBias
        )

        val activeWorld = resolveActiveWorld(config)
        val hour = resolveCurrentHour(config, overrideHour)
        val solarTimes = SolarCalculator.resolveEffectiveSolarTimes(config, weatherSnapshot)
        val activeWeather = resolveActiveWeather(config, weatherSnapshot)

        val atmo = AtmospherePalette.evaluate(
            hourRaw = hour,
            worldId = activeWorld,
            config = config,
            monet = monet,
            solarTimes = solarTimes,
            weather = activeWeather
        )

        val parallaxShift = if (config.parallaxEnabled) {
            (0.5f - xOffsetFraction) * vp.parallaxMaxShift
        } else {
            0f
        }

        // 1. Adaptive sky gradient & horizon glow
        DrawingPrimitives.drawSky(canvas, vp, atmo)

        // 2. Twinkling starfield & Monet-aware shooting stars
        DrawingPrimitives.drawStarfield(canvas, vp, atmo, config, timeSec, parallaxShift)

        // 3. Adaptive multi-ribbon Aurora Borealis (with Monet sync)
        DrawingPrimitives.drawAurora(canvas, vp, atmo, config, timeSec, parallaxShift)

        // 4. Sun or Crescent Moon along real sunrise-sunset sky arc
        DrawingPrimitives.drawCelestialOrb(canvas, vp, atmo, parallaxShift)

        // 5. Distant Material paper-cut clouds (boosted by active overcast/rain/storm)
        val effectiveCloudDensity = max(config.cloudDensity, atmo.effectiveCloudDensityBoost)
        DrawingPrimitives.drawMaterialClouds(
            canvas = canvas,
            vp = vp,
            atmo = atmo,
            density = effectiveCloudDensity,
            timeSec = timeSec,
            parallaxX = parallaxShift,
            foreground = false
        )

        // 5b. Background atmospheric weather (lightning flash / deep fog)
        if (config.weatherMode != WeatherMode.OFF) {
            WeatherRenderer.drawBackgroundWeather(
                canvas = canvas,
                vp = vp,
                atmo = atmo,
                condition = activeWeather,
                intensity = config.weatherIntensity,
                windKmh = weatherSnapshot.windSpeedKmh,
                config = config,
                timeSec = timeSec
            )
        }

        // 6. Floating Island World
        val floatBobY = if (timeSec > 0f) sin(timeSec * 1.15f) * (vp.islandUnit * 0.030f) else 0f
        val cx = vp.islandCenterX + parallaxShift * 0.72f
        val cy = vp.islandCenterY + floatBobY

        val drawer = drawers[activeWorld] ?: PineHavenWorld
        drawer.draw(
            canvas = canvas,
            cx = cx,
            cy = cy,
            unit = vp.islandUnit,
            atmo = atmo,
            config = config,
            timeSec = timeSec
        )

        // 7. Foreground gentle mist clouds near lower spire
        DrawingPrimitives.drawMaterialClouds(
            canvas = canvas,
            vp = vp,
            atmo = atmo,
            density = effectiveCloudDensity * 0.65f,
            timeSec = timeSec,
            parallaxX = parallaxShift,
            foreground = true
        )

        // 8. Foreground weather precipitation & mist (rain, drizzle, snow, storm, fog)
        if (config.weatherMode != WeatherMode.OFF) {
            WeatherRenderer.drawForegroundWeather(
                canvas = canvas,
                vp = vp,
                atmo = atmo,
                condition = activeWeather,
                intensity = config.weatherIntensity,
                windKmh = weatherSnapshot.windSpeedKmh,
                config = config,
                timeSec = timeSec
            )
        }
    }

    fun renderToBitmap(
        width: Int,
        height: Int,
        config: WallpaperConfig,
        monet: MonetSystemColors,
        weatherSnapshot: WeatherSnapshot = WeatherSnapshot(),
        overrideHour: Float? = null
    ): Bitmap {
        val bmp = Bitmap.createBitmap(
            width.coerceAtLeast(64),
            height.coerceAtLeast(64),
            Bitmap.Config.ARGB_8888
        )
        val canvas = Canvas(bmp)
        render(
            canvas = canvas,
            width = bmp.width,
            height = bmp.height,
            config = config,
            monet = monet,
            weatherSnapshot = weatherSnapshot,
            timeSec = 3.2f,
            xOffsetFraction = 0.5f,
            overrideHour = overrideHour
        )
        return bmp
    }
}
