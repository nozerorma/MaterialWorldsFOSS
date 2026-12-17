package org.foss.materialworlds.render

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import org.foss.materialworlds.model.WallpaperConfig
import org.foss.materialworlds.model.WeatherCondition
import kotlin.math.min
import kotlin.math.sin

object WeatherRenderer {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val boltPath = Path()

    fun drawBackgroundWeather(
        canvas: Canvas,
        vp: ViewportMetrics,
        atmo: AtmosphereState,
        condition: WeatherCondition,
        intensity: Float,
        windKmh: Float,
        config: WallpaperConfig,
        timeSec: Float
    ) {
        val strength = intensity.coerceIn(0.25f, 1.45f)
        when (condition) {
            WeatherCondition.FOG -> drawFogBands(canvas, vp, atmo, config, timeSec, strength, foreground = false)
            WeatherCondition.THUNDERSTORM -> drawThunderFlashAndBolt(canvas, vp, atmo, config, timeSec, strength)
            else -> Unit
        }
    }

    fun drawForegroundWeather(
        canvas: Canvas,
        vp: ViewportMetrics,
        atmo: AtmosphereState,
        condition: WeatherCondition,
        intensity: Float,
        windKmh: Float,
        config: WallpaperConfig,
        timeSec: Float
    ) {
        val strength = intensity.coerceIn(0.25f, 1.45f)
        when (condition) {
            WeatherCondition.DRIZZLE -> drawRain(canvas, vp, atmo, config, timeSec, windKmh, strength * 0.48f, heavy = false)
            WeatherCondition.RAIN -> drawRain(canvas, vp, atmo, config, timeSec, windKmh, strength, heavy = true)
            WeatherCondition.THUNDERSTORM -> drawRain(canvas, vp, atmo, config, timeSec, windKmh + 14f, strength * 1.18f, heavy = true)
            WeatherCondition.SNOW -> drawSnow(canvas, vp, atmo, config, timeSec, windKmh, strength)
            WeatherCondition.FOG -> drawFogBands(canvas, vp, atmo, config, timeSec, strength * 0.85f, foreground = true)
            else -> Unit
        }
    }

    private fun drawFogBands(
        canvas: Canvas,
        vp: ViewportMetrics,
        atmo: AtmosphereState,
        config: WallpaperConfig,
        timeSec: Float,
        strength: Float,
        foreground: Boolean
    ) {
        val baseMist = if (config.monetCloudsAndWater) {
            ColorMath.lerpColor(0xFFCFD8DC.toInt(), atmo.cloudColor, 0.55f)
        } else {
            ColorMath.lerpColor(0xFFE0E8ED.toInt(), atmo.cloudColor, 0.42f)
        }

        val count = if (foreground) 3 else 4
        val w = vp.width
        val h = vp.height
        for (i in 0 until count) {
            val yCenter = if (foreground) {
                vp.islandCenterY + vp.islandUnit * (0.15f + i * 0.28f)
            } else {
                h * (0.24f + i * 0.13f)
            }
            val bandH = h * (if (foreground) 0.14f else 0.18f)
            val drift = sin(timeSec * (0.22f + i * 0.07f) + i * 1.7f) * w * 0.08f
            val alpha = ((if (foreground) 0.22f else 0.26f) * strength).coerceIn(0f, 0.45f)

            fillPaint.shader = LinearGradient(
                0f, yCenter - bandH,
                0f, yCenter + bandH,
                intArrayOf(
                    ColorMath.withAlpha(baseMist, 0f),
                    ColorMath.withAlpha(baseMist, alpha),
                    ColorMath.withAlpha(baseMist, 0f)
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(-w * 0.1f + drift, yCenter - bandH, w * 1.1f + drift, yCenter + bandH, fillPaint)
            fillPaint.shader = null
        }
    }

    private fun drawThunderFlashAndBolt(
        canvas: Canvas,
        vp: ViewportMetrics,
        atmo: AtmosphereState,
        config: WallpaperConfig,
        timeSec: Float,
        strength: Float
    ) {
        val cycle = timeSec % 7.5f
        val flashAlpha = when {
            cycle in 1.10f..1.24f -> (1f - (cycle - 1.10f) / 0.14f) * 0.42f
            cycle in 1.30f..1.52f -> (1f - (cycle - 1.30f) / 0.22f) * 0.58f
            else -> 0f
        } * strength.coerceAtMost(1.2f)

        if (flashAlpha <= 0.01f) return

        val boltHue = if (config.monetGlowsAndParticles) {
            ColorMath.shiftLightness(atmo.accentColor, 0.30f)
        } else {
            0xFFE1F5FE.toInt()
        }

        // Cloud sheet lightning glow
        val flashX = vp.width * (0.28f + ((timeSec / 7.5f).toInt() % 3) * 0.22f)
        val flashY = vp.auroraBaseY * 0.9f
        val glowR = vp.islandUnit * 1.9f
        fillPaint.shader = RadialGradient(
            flashX, flashY, glowR,
            intArrayOf(
                ColorMath.withAlpha(boltHue, flashAlpha * 0.72f),
                ColorMath.withAlpha(boltHue, 0f)
            ),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(flashX, flashY, glowR, fillPaint)
        fillPaint.shader = null

        // Forked geometric lightning bolt during the bright second pulse
        if (cycle in 1.30f..1.48f) {
            boltPath.reset()
            var bx = flashX
            var by = flashY * 0.45f
            boltPath.moveTo(bx, by)
            val segments = 6
            val stepY = (vp.islandCenterY - by) * 0.14f
            for (s in 1..segments) {
                val zig = if (s % 2 == 0) -1f else 1f
                bx += zig * vp.islandUnit * (0.09f + (s % 3) * 0.04f)
                by += stepY
                boltPath.lineTo(bx, by)
            }
            strokePaint.color = ColorMath.withAlpha(0xFFFFFFFF.toInt(), (flashAlpha * 1.45f).coerceIn(0f, 0.95f))
            strokePaint.strokeWidth = (vp.islandUnit * 0.018f).coerceAtLeast(2.2f)
            canvas.drawPath(boltPath, strokePaint)
        }
    }

    private fun drawRain(
        canvas: Canvas,
        vp: ViewportMetrics,
        atmo: AtmosphereState,
        config: WallpaperConfig,
        timeSec: Float,
        windKmh: Float,
        strength: Float,
        heavy: Boolean
    ) {
        val w = vp.width
        val h = vp.height
        val minDim = min(w, h)
        val dropCount = ((if (heavy) 68 else 36) * strength).toInt().coerceIn(12, 120)
        val slantRatio = (0.09f + (windKmh / 140f)).coerceIn(0.06f, 0.28f)

        val rainBase = if (config.monetGlowsAndParticles) {
            ColorMath.lerpColor(0xFFB3E5FC.toInt(), ColorMath.shiftLightness(atmo.secondaryAccent, 0.20f), 0.50f)
        } else {
            0xFFCDE9F6.toInt()
        }

        for (i in 0 until dropCount) {
            val layer = if (i % 3 == 0) 1.0f else 0.65f
            val speed = (0.68f + (i % 5) * 0.11f) * layer
            val progress = ((timeSec * speed + (i * 0.1731f)) % 1f)
            val baseX = ((i * 0.6180339f) % 1f) * (w * 1.18f) - w * 0.05f
            val y = progress * (h * 1.12f) - h * 0.06f
            val x = baseX - progress * h * slantRatio
            val len = minDim * (if (heavy) 0.042f else 0.026f) * layer
            val dx = -len * slantRatio

            strokePaint.color = ColorMath.withAlpha(rainBase, (0.28f + 0.24f * layer) * strength.coerceAtMost(1.1f))
            strokePaint.strokeWidth = (1.5f + layer * 1.1f) * (minDim / 1080f).coerceAtLeast(0.75f)
            canvas.drawLine(x, y, x + dx, y + len, strokePaint)
        }

        // Tiny splash ripples on the floating island plateau surface
        if (heavy) {
            val splashCount = 5
            for (s in 0 until splashCount) {
                val p = ((timeSec * 1.6f + s * 0.21f) % 1f)
                val sx = vp.islandCenterX + ((s - 2) * 0.30f) * vp.islandUnit
                val sy = vp.islandCenterY + (if (s % 2 == 0) -0.04f else 0.07f) * vp.islandUnit
                val r = vp.islandUnit * 0.042f * p
                strokePaint.color = ColorMath.withAlpha(rainBase, (1f - p) * 0.48f)
                strokePaint.strokeWidth = (1.4f * (minDim / 1080f)).coerceAtLeast(1f)
                canvas.drawOval(sx - r, sy - r * 0.32f, sx + r, sy + r * 0.32f, strokePaint)
            }
        }
    }

    private fun drawSnow(
        canvas: Canvas,
        vp: ViewportMetrics,
        atmo: AtmosphereState,
        config: WallpaperConfig,
        timeSec: Float,
        windKmh: Float,
        strength: Float
    ) {
        val w = vp.width
        val h = vp.height
        val minDim = min(w, h)
        val count = (52 * strength).toInt().coerceIn(16, 95)
        val flakeColor = if (config.monetGlowsAndParticles) {
            ColorMath.lerpColor(0xFFFFFFFF.toInt(), ColorMath.shiftLightness(atmo.secondaryAccent, 0.30f), 0.30f)
        } else {
            0xFFFFFFFF.toInt()
        }

        val windDrift = (windKmh / 90f).coerceIn(0f, 0.22f)
        for (i in 0 until count) {
            val depth = if (i % 3 == 0) 1.0f else 0.62f
            val speed = (0.11f + (i % 4) * 0.03f) * depth
            val p = ((timeSec * speed + i * 0.137f) % 1f)
            val baseX = ((i * 0.6180339f) % 1f) * w
            val sway = sin(timeSec * (1.2f + (i % 3) * 0.3f) + i) * (minDim * 0.025f)
            val x = ((baseX + sway - p * h * windDrift) % w + w) % w
            val y = p * h
            val r = (2.4f + (i % 3) * 1.4f) * depth * (minDim / 1080f).coerceAtLeast(0.75f)
            fillPaint.color = ColorMath.withAlpha(flakeColor, (0.45f + 0.40f * depth) * strength.coerceAtMost(1.1f))
            canvas.drawCircle(x, y, r, fillPaint)
        }
    }
}
