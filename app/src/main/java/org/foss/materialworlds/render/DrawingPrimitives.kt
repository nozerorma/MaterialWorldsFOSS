package org.foss.materialworlds.render

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import org.foss.materialworlds.model.AuroraMode
import org.foss.materialworlds.model.AuroraPalette
import org.foss.materialworlds.model.WallpaperConfig
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

object DrawingPrimitives {

    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val reusablePath = Path()
    private val reusableRect = RectF()
    private val moonOuterPath = Path()
    private val moonCutPath = Path()

    // Cached sky & horizon shaders (re-created only when dimensions or quantized colors change)
    private var cachedSkyShader: LinearGradient? = null
    private var cachedSkyKey: String = ""

    private var cachedHorizonShader: RadialGradient? = null
    private var cachedHorizonKey: String = ""

    private val cachedAuroraShaders = arrayOfNulls<LinearGradient>(3)
    private val cachedAuroraKeys = arrayOf("", "", "")

    private val skyStopPositions = floatArrayOf(0f, 0.56f, 1f)
    private val glowStopPositions = floatArrayOf(0f, 1f)
    private val auroraStopPositions = floatArrayOf(0f, 0.28f, 0.68f, 1f)

    fun drawSky(canvas: Canvas, vp: ViewportMetrics, atmo: AtmosphereState) {
        val skyKey = "${vp.height.toInt()}|${atmo.skyTop}|${atmo.skyMid}|${atmo.skyBottom}"
        if (cachedSkyShader == null || cachedSkyKey != skyKey) {
            cachedSkyKey = skyKey
            cachedSkyShader = LinearGradient(
                0f, 0f, 0f, vp.height,
                intArrayOf(atmo.skyTop, atmo.skyMid, atmo.skyBottom),
                skyStopPositions,
                Shader.TileMode.CLAMP
            )
        }
        fillPaint.shader = cachedSkyShader
        canvas.drawRect(0f, 0f, vp.width, vp.height, fillPaint)
        fillPaint.shader = null

        val glowRadius = vp.islandUnit * 2.45f
        val sunsetBucket = (atmo.sunsetFactor * 20f).roundToInt()
        val horizonKey = "${vp.islandCenterX.toInt()}|${vp.horizonGlowY.toInt()}|${glowRadius.toInt()}|${atmo.horizonGlow}|$sunsetBucket"
        if (cachedHorizonShader == null || cachedHorizonKey != horizonKey) {
            cachedHorizonKey = horizonKey
            cachedHorizonShader = RadialGradient(
                vp.islandCenterX,
                vp.horizonGlowY,
                glowRadius.coerceAtLeast(1f),
                intArrayOf(
                    ColorMath.withAlpha(atmo.horizonGlow, 0.32f + 0.24f * atmo.sunsetFactor),
                    ColorMath.withAlpha(atmo.horizonGlow, 0f)
                ),
                glowStopPositions,
                Shader.TileMode.CLAMP
            )
        }
        fillPaint.shader = cachedHorizonShader
        canvas.drawCircle(vp.islandCenterX, vp.horizonGlowY, glowRadius, fillPaint)
        fillPaint.shader = null
    }

    fun drawStarfield(
        canvas: Canvas,
        vp: ViewportMetrics,
        atmo: AtmosphereState,
        config: WallpaperConfig,
        timeSec: Float,
        parallaxX: Float
    ) {
        val visibility = (((atmo.nightFactor - 0.12f) / 0.88f) * atmo.weatherVisibilityFactor).coerceIn(0f, 1f)
        if (visibility <= 0.01f || config.starDensity <= 0.02f) return

        val w = vp.width
        val minDim = min(vp.width, vp.height)
        val count = (115 * config.starDensity).toInt().coerceAtLeast(10)
        val starBaseColor = if (config.monetGlowsAndParticles) {
            ColorMath.lerpColor(0xFFF5F8FF.toInt(), ColorMath.shiftLightness(atmo.secondaryAccent, 0.22f), 0.38f)
        } else {
            0xFFF5F8FF.toInt()
        }

        for (i in 0 until count) {
            val hx = ((i * 0.6180339887f) % 1f)
            val hy = (((i * 0.3819660112f) + (i * i * 0.00173f)) % 1f)
            val x = ((hx * w * 1.12f - w * 0.06f + parallaxX * 0.18f) % w + w) % w
            val y = hy * vp.skyStarLimitY

            val twinkle = 0.55f + 0.45f * sin(timeSec * (1.1f + (i % 7) * 0.27f) + i * 1.9f)
            val radius = (1.1f + (i % 4) * 0.55f) * (minDim / 1080f).coerceAtLeast(0.70f)
            val alpha = visibility * twinkle * (0.45f + (i % 3) * 0.25f)

            val tint = if (config.monetGlowsAndParticles && i % 5 == 0) {
                atmo.tintParticle(0xFFE0F7FA.toInt())
            } else {
                starBaseColor
            }
            fillPaint.color = ColorMath.withAlpha(tint, alpha)
            canvas.drawCircle(x, y, radius, fillPaint)

            if (i % 16 == 0 && alpha > 0.45f) {
                strokePaint.color = ColorMath.withAlpha(tint, alpha * 0.72f)
                strokePaint.strokeWidth = radius * 0.7f
                val arm = radius * 3.1f
                canvas.drawLine(x - arm, y, x + arm, y, strokePaint)
                canvas.drawLine(x, y - arm, x, y + arm, strokePaint)
            }
        }

        // Tapered shooting star using 2 translucent segments (zero shader allocations)
        if (timeSec > 0.01f && visibility > 0.50f) {
            val cycle = timeSec % 10.5f
            if (cycle < 0.85f) {
                val p = cycle / 0.85f
                val seedIdx = (timeSec / 10.5f).toInt()
                val startX = w * (0.2f + ((seedIdx * 0.37f) % 0.6f))
                val startY = vp.skyStarLimitY * (0.10f + ((seedIdx * 0.23f) % 0.22f))
                val dx = -minDim * 0.30f
                val dy = minDim * 0.16f
                val headX = startX + dx * p
                val headY = startY + dy * p
                val midP = (p - 0.10f).coerceAtLeast(0f)
                val midX = startX + dx * midP
                val midY = startY + dy * midP
                val tailP = (p - 0.24f).coerceAtLeast(0f)
                val tailX = startX + dx * tailP
                val tailY = startY + dy * tailP

                val meteorColor = if (config.monetGlowsAndParticles) {
                    ColorMath.shiftLightness(atmo.accentColor, 0.25f)
                } else {
                    0xFFFFFFFF.toInt()
                }
                val baseW = (2.4f * (minDim / 1080f)).coerceAtLeast(1.4f)
                val fade = visibility * (1f - p * 0.55f)

                strokePaint.color = ColorMath.withAlpha(meteorColor, fade * 0.32f)
                strokePaint.strokeWidth = baseW * 0.7f
                canvas.drawLine(tailX, tailY, midX, midY, strokePaint)

                strokePaint.color = ColorMath.withAlpha(meteorColor, fade * 0.92f)
                strokePaint.strokeWidth = baseW
                canvas.drawLine(midX, midY, headX, headY, strokePaint)
            }
        }
    }

    fun drawAurora(
        canvas: Canvas,
        vp: ViewportMetrics,
        atmo: AtmosphereState,
        config: WallpaperConfig,
        timeSec: Float,
        parallaxX: Float
    ) {
        val modeVisibility = when (config.auroraMode) {
            AuroraMode.OFF -> 0f
            AuroraMode.ALWAYS -> 0.82f
            AuroraMode.NIGHT_ONLY ->
                ((atmo.nightFactor - 0.08f) / 0.92f).coerceIn(0f, 1f)
        }
        val masterAlpha = (modeVisibility * config.auroraIntensity * (0.45f + 0.55f * atmo.weatherVisibilityFactor)).coerceIn(0f, 1.35f)
        if (masterAlpha <= 0.02f) return

        var (cPrimary, cSecondary, cUpper) = when (config.auroraPalette) {
            AuroraPalette.MONET_ACCENT -> Triple(
                ColorMath.adjustSaturation(ColorMath.shiftLightness(atmo.accentColor, 0.08f), 1.38f),
                ColorMath.adjustSaturation(ColorMath.shiftLightness(atmo.secondaryAccent, 0.10f), 1.35f),
                ColorMath.adjustSaturation(ColorMath.shiftLightness(atmo.tertiaryAccent, 0.06f), 1.35f)
            )
            AuroraPalette.EMERALD_CYAN -> Triple(
                0xFF1DE9B6.toInt(),
                0xFF00E5FF.toInt(),
                0xFF7C4DFF.toInt()
            )
            AuroraPalette.VIOLET_ROSE -> Triple(
                0xFFE040FB.toInt(),
                0xFF7C4DFF.toInt(),
                0xFFFF4081.toInt()
            )
            AuroraPalette.SOLAR_GOLD -> Triple(
                0xFFFFD54F.toInt(),
                0xFFFF6E40.toInt(),
                0xFFFF4081.toInt()
            )
            AuroraPalette.BOREAL_SPECTRUM -> Triple(
                0xFF00E676.toInt(),
                0xFF00B0FF.toInt(),
                0xFFD500F9.toInt()
            )
        }

        if (config.monetAuroraSync && config.auroraPalette != AuroraPalette.MONET_ACCENT) {
            val mix = (config.monetInfluence * 0.65f).coerceIn(0.25f, 0.75f)
            cPrimary = ColorMath.harmonizeHue(cPrimary, atmo.accentColor, mix)
            cSecondary = ColorMath.harmonizeHue(cSecondary, atmo.secondaryAccent, mix)
            cUpper = ColorMath.harmonizeHue(cUpper, atmo.tertiaryAccent, mix)
        }

        val w = vp.width
        val t = timeSec * config.auroraSpeed * 0.42f

        for (ribbon in 0..2) {
            val depth = 1f - ribbon * 0.22f
            val baseY = vp.auroraBaseY + ribbon * (vp.auroraCurtainHeight * 0.32f)
            val curtainHeight = vp.auroraCurtainHeight * (1f - ribbon * 0.13f)
            val ribbonColor = when (ribbon) {
                0 -> cPrimary
                1 -> cSecondary
                else -> cUpper
            }

            reusablePath.reset()
            val segments = 18
            val startX = -w * 0.14f
            val totalW = w * 1.28f
            val stepX = totalW / segments
            val waveAmp = curtainHeight * 0.18f

            for (s in 0..segments) {
                val x = startX + s * stepX + parallaxX * (0.25f + ribbon * 0.1f)
                val nx = s.toFloat() / segments
                val wave = sin(nx * 4.8f + t * (0.9f + ribbon * 0.25f) + ribbon * 1.7f) * waveAmp +
                    cos(nx * 8.2f - t * 0.65f + ribbon) * (waveAmp * 0.48f)
                val y = baseY + wave
                if (s == 0) reusablePath.moveTo(x, y) else reusablePath.lineTo(x, y)
            }

            for (s in segments downTo 0) {
                val x = startX + s * stepX + parallaxX * (0.25f + ribbon * 0.1f)
                val nx = s.toFloat() / segments
                val waveTop = sin(nx * 4.5f + t * (0.9f + ribbon * 0.25f) + ribbon * 1.7f + 0.4f) * (waveAmp * 1.2f) +
                    sin(nx * 9.5f + t * 0.8f) * (waveAmp * 0.55f)
                val y = baseY - curtainHeight + waveTop
                reusablePath.lineTo(x, y)
            }
            reusablePath.close()

            val peakAlpha = (0.35f * depth * masterAlpha).coerceIn(0f, 0.74f)
            val upperAlpha = (0.16f * depth * masterAlpha).coerceIn(0f, 0.46f)
            val peakBucket = (peakAlpha * 25f).roundToInt()
            val upperBucket = (upperAlpha * 25f).roundToInt()
            val auroraKey = "${baseY.toInt()}|${curtainHeight.toInt()}|$ribbonColor|$cUpper|$peakBucket|$upperBucket"

            if (cachedAuroraShaders[ribbon] == null || cachedAuroraKeys[ribbon] != auroraKey) {
                cachedAuroraKeys[ribbon] = auroraKey
                cachedAuroraShaders[ribbon] = LinearGradient(
                    0f, baseY + curtainHeight * 0.22f,
                    0f, baseY - curtainHeight * 1.15f,
                    intArrayOf(
                        ColorMath.withAlpha(ribbonColor, 0f),
                        ColorMath.withAlpha(ribbonColor, peakAlpha),
                        ColorMath.withAlpha(cUpper, upperAlpha),
                        ColorMath.withAlpha(cUpper, 0f)
                    ),
                    auroraStopPositions,
                    Shader.TileMode.CLAMP
                )
            }

            fillPaint.shader = cachedAuroraShaders[ribbon]
            canvas.drawPath(reusablePath, fillPaint)
            fillPaint.shader = null

            // Vertical magnetic rays rendered with 2 clean translucent lines (zero shader allocations)
            if (ribbon == 0) {
                val rayCount = 14
                val rayHighlight = ColorMath.shiftLightness(cSecondary, 0.32f)
                for (r in 0 until rayCount) {
                    val rxFrac = (r + 0.5f) / rayCount
                    val rx = w * rxFrac + sin(t + r) * (w * 0.015f) + parallaxX * 0.28f
                    val shimmer = (0.4f + 0.6f * sin(t * 1.7f + r * 1.3f)).coerceIn(0f, 1f)
                    val rayBaseY = baseY + sin(rxFrac * 4.8f + t * 0.9f) * waveAmp
                    val rayTopY = rayBaseY - curtainHeight * (0.55f + 0.35f * shimmer)
                    val rayAlpha = (0.16f * shimmer * masterAlpha).coerceIn(0f, 0.38f)

                    strokePaint.color = ColorMath.withAlpha(cPrimary, rayAlpha * 0.55f)
                    strokePaint.strokeWidth = w * 0.022f
                    canvas.drawLine(rx, rayBaseY, rx, rayTopY, strokePaint)

                    strokePaint.color = ColorMath.withAlpha(rayHighlight, rayAlpha)
                    strokePaint.strokeWidth = w * 0.008f
                    canvas.drawLine(rx, rayBaseY - curtainHeight * 0.12f, rx, rayTopY + curtainHeight * 0.10f, strokePaint)
                }
            }
        }
    }

    fun drawCelestialOrb(
        canvas: Canvas,
        vp: ViewportMetrics,
        atmo: AtmosphereState,
        parallaxX: Float
    ) {
        val margin = vp.orbHorizontalMargin
        val arcX = vp.width * (margin + (1f - 2f * margin) * atmo.orbProgress) + parallaxX * 0.32f
        val arcHeight = sin(atmo.orbProgress * Math.PI.toFloat())
        val arcY = vp.orbBaseY - vp.orbArcAmplitudeY * arcHeight
        val radius = vp.islandUnit * (if (atmo.isMoon) 0.20f else 0.24f)

        for (ring in 3 downTo 1) {
            val r = radius * (1f + ring * 0.52f)
            val a = (0.11f / ring) * (1f + 0.4f * atmo.sunsetFactor)
            fillPaint.color = ColorMath.withAlpha(atmo.orbColor, a)
            canvas.drawCircle(arcX, arcY, r, fillPaint)
        }

        if (!atmo.isMoon) {
            fillPaint.color = atmo.orbColor
            canvas.drawCircle(arcX, arcY, radius, fillPaint)
        } else {
            moonOuterPath.reset()
            moonOuterPath.addCircle(arcX, arcY, radius, Path.Direction.CW)
            moonCutPath.reset()
            moonCutPath.addCircle(arcX + radius * 0.38f, arcY - radius * 0.24f, radius * 0.86f, Path.Direction.CW)
            moonOuterPath.op(moonCutPath, Path.Op.DIFFERENCE)
            fillPaint.color = atmo.orbColor
            canvas.drawPath(moonOuterPath, fillPaint)
        }
    }

    fun drawMaterialClouds(
        canvas: Canvas,
        vp: ViewportMetrics,
        atmo: AtmosphereState,
        density: Float,
        timeSec: Float,
        parallaxX: Float,
        foreground: Boolean
    ) {
        if (density <= 0.03f) return
        val count = if (foreground) {
            (2 + (density * 2f).toInt())
        } else {
            (2 + (density * 5f).toInt())
        }

        val w = vp.width
        val unit = vp.islandUnit
        for (i in 0 until count) {
            val seed = if (foreground) i + 31 else i + 7
            val speed = (if (foreground) 7.0f else 4.0f) + (seed % 3) * 1.7f
            val wrapSpan = w + unit * 2.2f
            val baseOffset = ((seed * 0.39f) % 1f) * wrapSpan
            val x = ((baseOffset + timeSec * speed + parallaxX * (if (foreground) 0.85f else 0.45f)) % wrapSpan + wrapSpan) % wrapSpan - unit * 1.1f
            val y = if (foreground) {
                vp.foreCloudBaseY + (i % 3) * (unit * 0.24f)
            } else {
                vp.backCloudMinY + ((seed * 0.27f) % 1f) * vp.backCloudSpanY
            }

            val cw = unit * (if (foreground) 0.82f else 0.66f) * (0.78f + (seed % 4) * 0.15f)
            val ch = cw * 0.28f
            val alpha = if (foreground) 0.48f else (0.78f - 0.35f * atmo.nightFactor)

            drawFlatCloudShape(
                canvas = canvas,
                cx = x,
                cy = y,
                width = cw,
                height = ch,
                mainColor = ColorMath.withAlpha(atmo.cloudColor, alpha),
                shadowColor = ColorMath.withAlpha(atmo.cloudShadow, alpha * 0.85f)
            )
        }
    }

    fun drawFlatCloudShape(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        width: Float,
        height: Float,
        mainColor: Int,
        shadowColor: Int
    ) {
        reusablePath.reset()
        val left = cx - width * 0.5f
        val right = cx + width * 0.5f
        val bottom = cy + height * 0.35f
        val r = height * 0.45f

        reusableRect.set(left, bottom - r * 2f, right, bottom)
        reusablePath.addRoundRect(reusableRect, r, r, Path.Direction.CW)
        reusablePath.addCircle(cx - width * 0.14f, bottom - r * 1.55f, width * 0.17f, Path.Direction.CW)
        reusablePath.addCircle(cx + width * 0.12f, bottom - r * 1.30f, width * 0.13f, Path.Direction.CW)

        fillPaint.color = mainColor
        canvas.drawPath(reusablePath, fillPaint)

        reusableRect.set(left + r * 0.25f, bottom - r * 0.52f, right - r * 0.25f, bottom)
        fillPaint.color = shadowColor
        canvas.drawRoundRect(reusableRect, r * 0.4f, r * 0.4f, fillPaint)
    }

    fun drawFacetedSpireBase(
        canvas: Canvas,
        cx: Float,
        topY: Float,
        halfWidth: Float,
        depthHeight: Float,
        rockBaseColor: Int,
        atmo: AtmosphereState
    ) {
        // Two concentric translucent ovals beneath the floating spire (zero RadialGradient allocations)
        val shadowY = topY + depthHeight * 1.06f
        val rxOuter = halfWidth * 0.85f
        val ryOuter = rxOuter * 0.25f
        fillPaint.color = ColorMath.withAlpha(atmo.shadowTint, 0.14f)
        canvas.drawOval(cx - rxOuter, shadowY - ryOuter, cx + rxOuter, shadowY + ryOuter, fillPaint)
        fillPaint.color = ColorMath.withAlpha(atmo.shadowTint, 0.22f)
        canvas.drawOval(cx - rxOuter * 0.62f, shadowY - ryOuter * 0.62f, cx + rxOuter * 0.62f, shadowY + ryOuter * 0.62f, fillPaint)

        val x0 = cx - halfWidth
        val x1 = cx - halfWidth * 0.52f
        val x2 = cx - halfWidth * 0.06f
        val x3 = cx + halfWidth * 0.48f
        val x4 = cx + halfWidth

        val y0 = topY
        val y1 = topY + depthHeight * 0.10f
        val y2 = topY + depthHeight * 0.14f
        val y3 = topY + depthHeight * 0.09f
        val y4 = topY

        val mx1 = cx - halfWidth * 0.56f
        val my1 = topY + depthHeight * 0.46f
        val mx2 = cx - halfWidth * 0.12f
        val my2 = topY + depthHeight * 0.58f
        val mx3 = cx + halfWidth * 0.38f
        val my3 = topY + depthHeight * 0.50f

        val tipX = cx - halfWidth * 0.03f
        val tipY = topY + depthHeight

        drawTriangle(canvas, x0, y0, x1, y1, mx1, my1, shadeRock(rockBaseColor, atmo, +0.10f))
        drawTriangle(canvas, x1, y1, mx2, my2, mx1, my1, shadeRock(rockBaseColor, atmo, +0.05f))
        drawTriangle(canvas, x1, y1, x2, y2, mx2, my2, shadeRock(rockBaseColor, atmo, +0.01f))
        drawTriangle(canvas, x2, y2, x3, y3, mx2, my2, shadeRock(rockBaseColor, atmo, -0.05f))
        drawTriangle(canvas, x3, y3, mx3, my3, mx2, my2, shadeRock(rockBaseColor, atmo, -0.09f))
        drawTriangle(canvas, x3, y3, x4, y4, mx3, my3, shadeRock(rockBaseColor, atmo, -0.14f))

        drawTriangle(canvas, x0, y0, mx1, my1, tipX, tipY, shadeRock(rockBaseColor, atmo, +0.07f))
        drawTriangle(canvas, mx1, my1, mx2, my2, tipX, tipY, shadeRock(rockBaseColor, atmo, -0.02f))
        drawTriangle(canvas, mx2, my2, mx3, my3, tipX, tipY, shadeRock(rockBaseColor, atmo, -0.11f))
        drawTriangle(canvas, mx3, my3, x4, y4, tipX, tipY, shadeRock(rockBaseColor, atmo, -0.18f))
    }

    fun drawTerrainPlateau(
        canvas: Canvas,
        cx: Float,
        topY: Float,
        halfWidth: Float,
        plateauDepth: Float,
        thickness: Float,
        topColor: Int,
        atmo: AtmosphereState
    ) {
        val leftX = cx - halfWidth * 1.03f
        val rightX = cx + halfWidth * 1.03f
        val backY = topY - plateauDepth
        val frontY = topY + plateauDepth * 0.92f

        val litTop = ColorMath.shadeSurface(topColor, atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.25f, +0.04f)
        val leftRim = ColorMath.shadeSurface(topColor, atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.20f, -0.07f)
        val rightRim = ColorMath.shadeSurface(topColor, atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.16f, -0.16f)

        drawQuad(
            canvas,
            leftX, topY,
            cx, frontY,
            cx, frontY + thickness,
            leftX + halfWidth * 0.04f, topY + thickness * 0.85f,
            leftRim
        )
        drawQuad(
            canvas,
            cx, frontY,
            rightX, topY,
            rightX - halfWidth * 0.04f, topY + thickness * 0.85f,
            cx, frontY + thickness,
            rightRim
        )

        reusablePath.reset()
        reusablePath.moveTo(leftX, topY)
        reusablePath.lineTo(cx - halfWidth * 0.42f, backY)
        reusablePath.lineTo(cx + halfWidth * 0.42f, backY)
        reusablePath.lineTo(rightX, topY)
        reusablePath.lineTo(cx + halfWidth * 0.35f, frontY * 0.45f + topY * 0.55f)
        reusablePath.lineTo(cx, frontY)
        reusablePath.lineTo(cx - halfWidth * 0.35f, frontY * 0.45f + topY * 0.55f)
        reusablePath.close()

        fillPaint.color = litTop
        canvas.drawPath(reusablePath, fillPaint)
    }

    fun drawSatelliteRock(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        size: Float,
        rockColor: Int,
        capColor: Int?,
        atmo: AtmosphereState
    ) {
        drawTriangle(
            canvas,
            cx - size, cy,
            cx, cy + size * 0.18f,
            cx - size * 0.1f, cy + size * 1.25f,
            shadeRock(rockColor, atmo, +0.06f)
        )
        drawTriangle(
            canvas,
            cx, cy + size * 0.18f,
            cx + size, cy,
            cx - size * 0.1f, cy + size * 1.25f,
            shadeRock(rockColor, atmo, -0.12f)
        )
        if (capColor != null) {
            drawQuad(
                canvas,
                cx - size * 1.04f, cy,
                cx, cy - size * 0.32f,
                cx + size * 1.04f, cy,
                cx, cy + size * 0.24f,
                ColorMath.shadeSurface(capColor, atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.22f, +0.03f)
            )
        }
    }

    fun drawLayeredPine(
        canvas: Canvas,
        x: Float,
        baseY: Float,
        height: Float,
        width: Float,
        foliageColor: Int,
        atmo: AtmosphereState,
        snowTipped: Boolean = false
    ) {
        val trunkW = width * 0.16f
        val trunkH = height * 0.20f
        fillPaint.color = ColorMath.shadeSurface(
            0xFF5D4037.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint
        )
        canvas.drawRect(x - trunkW, baseY - trunkH, x + trunkW, baseY, fillPaint)

        val leftLit = ColorMath.shadeSurface(foliageColor, atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.25f, +0.05f)
        val rightShade = ColorMath.shadeSurface(foliageColor, atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.16f, -0.10f)

        for (tier in 0..2) {
            val tierScale = 1f - tier * 0.22f
            val tierBottom = baseY - trunkH - height * (tier * 0.22f)
            val tierTop = tierBottom - height * (0.44f - tier * 0.04f)
            val hw = width * 0.5f * tierScale

            drawTriangle(canvas, x - hw, tierBottom, x, tierTop, x, tierBottom, leftLit)
            drawTriangle(canvas, x, tierBottom, x, tierTop, x + hw, tierBottom, rightShade)

            if (snowTipped && tier >= 1) {
                val snowBottom = tierTop + (tierBottom - tierTop) * 0.38f
                val shw = hw * 0.38f
                val snowLeft = ColorMath.shadeSurface(0xFFF4FAFF.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.22f, +0.04f)
                val snowRight = ColorMath.shadeSurface(0xFFD6E8F8.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.16f, -0.06f)
                drawTriangle(canvas, x - shw, snowBottom, x, tierTop, x, snowBottom, snowLeft)
                drawTriangle(canvas, x, snowBottom, x, tierTop, x + shw, snowBottom, snowRight)
            }
        }
    }

    fun drawTriangle(
        canvas: Canvas,
        x1: Float, y1: Float,
        x2: Float, y2: Float,
        x3: Float, y3: Float,
        color: Int
    ) {
        reusablePath.reset()
        reusablePath.moveTo(x1, y1)
        reusablePath.lineTo(x2, y2)
        reusablePath.lineTo(x3, y3)
        reusablePath.close()
        fillPaint.color = color
        canvas.drawPath(reusablePath, fillPaint)
    }

    fun drawQuad(
        canvas: Canvas,
        x1: Float, y1: Float,
        x2: Float, y2: Float,
        x3: Float, y3: Float,
        x4: Float, y4: Float,
        color: Int
    ) {
        reusablePath.reset()
        reusablePath.moveTo(x1, y1)
        reusablePath.lineTo(x2, y2)
        reusablePath.lineTo(x3, y3)
        reusablePath.lineTo(x4, y4)
        reusablePath.close()
        fillPaint.color = color
        canvas.drawPath(reusablePath, fillPaint)
    }

    fun drawGlowingPoint(
        canvas: Canvas,
        x: Float,
        y: Float,
        radius: Float,
        coreColor: Int,
        alpha: Float
    ) {
        if (alpha <= 0.01f) return
        fillPaint.color = ColorMath.withAlpha(coreColor, alpha * 0.10f)
        canvas.drawCircle(x, y, radius * 3.0f, fillPaint)
        fillPaint.color = ColorMath.withAlpha(coreColor, alpha * 0.26f)
        canvas.drawCircle(x, y, radius * 1.8f, fillPaint)
        fillPaint.color = ColorMath.withAlpha(coreColor, alpha)
        canvas.drawCircle(x, y, radius, fillPaint)
    }

    private fun shadeRock(baseColor: Int, atmo: AtmosphereState, facetBias: Float): Int {
        return ColorMath.shadeSurface(
            baseColor = baseColor,
            ambient = atmo.ambientLight,
            lightTint = atmo.lightTint,
            shadowTint = atmo.shadowTint,
            tintStrength = 0.22f,
            facetLightBias = facetBias
        )
    }
}
