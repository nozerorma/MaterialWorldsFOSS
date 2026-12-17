package org.foss.materialworlds.render.worlds

import android.graphics.Canvas
import android.graphics.Paint
import org.foss.materialworlds.model.WallpaperConfig
import org.foss.materialworlds.render.AtmosphereState
import org.foss.materialworlds.render.ColorMath
import org.foss.materialworlds.render.DrawingPrimitives
import kotlin.math.sin

object AlpinePeaksWorld : IslandWorldDrawer {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    override fun draw(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        unit: Float,
        atmo: AtmosphereState,
        config: WallpaperConfig,
        timeSec: Float
    ) {
        val granite = atmo.tintIsland(0xFF546E7A.toInt(), 0.45f)
        val meadow = atmo.tintIsland(0xFF43A047.toInt(), 0.85f)
        val pineTeal = atmo.tintIsland(0xFF1E6B52.toInt(), 0.85f)
        val streamBlue = atmo.tintWater(0xFF29B6F6.toInt())

        // Satellite alpine crags
        val bob = sin(timeSec * 1.3f + 0.7f) * unit * 0.026f
        DrawingPrimitives.drawSatelliteRock(canvas, cx - unit * 1.15f, cy + unit * 0.14f + bob, unit * 0.16f, granite, meadow, atmo)
        DrawingPrimitives.drawSatelliteRock(canvas, cx + unit * 1.13f, cy - unit * 0.05f - bob, unit * 0.13f, granite, 0xFFF5FAFF.toInt(), atmo)

        // Main faceted granite spire & alpine meadow plateau
        DrawingPrimitives.drawFacetedSpireBase(canvas, cx, cy, unit * 0.96f, unit * 1.18f, granite, atmo)
        DrawingPrimitives.drawTerrainPlateau(canvas, cx, cy, unit * 0.96f, unit * 0.29f, unit * 0.09f, meadow, atmo)

        // Secondary smaller peak (back right)
        drawMountainPeak(
            canvas = canvas,
            peakX = cx + unit * 0.30f,
            baseY = cy + unit * 0.01f,
            halfW = unit * 0.44f,
            height = unit * 0.60f,
            rockColor = granite,
            atmo = atmo
        )

        // Primary tall iconic Material twin-faceted peak (center-left)
        drawMountainPeak(
            canvas = canvas,
            peakX = cx - unit * 0.12f,
            baseY = cy + unit * 0.05f,
            halfW = unit * 0.58f,
            height = unit * 0.84f,
            rockColor = granite,
            atmo = atmo
        )

        // Signature low-hanging flat paper cloud threading across the mountain saddle!
        val drift = sin(timeSec * 0.65f) * unit * 0.08f
        DrawingPrimitives.drawFlatCloudShape(
            canvas = canvas,
            cx = cx + unit * 0.18f + drift,
            cy = cy - unit * 0.38f,
            width = unit * 0.56f,
            height = unit * 0.15f,
            mainColor = ColorMath.withAlpha(atmo.cloudColor, 0.88f),
            shadowColor = ColorMath.withAlpha(atmo.cloudShadow, 0.72f)
        )

        // Meltwater stream winding from saddle to front cliff waterfall
        val streamColor = ColorMath.shadeSurface(streamBlue, atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.2f, +0.06f)
        DrawingPrimitives.drawQuad(
            canvas,
            cx + unit * 0.06f, cy + unit * 0.02f,
            cx + unit * 0.15f, cy + unit * 0.03f,
            cx + unit * 0.20f, cy + unit * 0.22f,
            cx + unit * 0.09f, cy + unit * 0.23f,
            streamColor
        )
        val fallBaseY = cy + unit * 0.22f
        val fallH = unit * 0.63f
        paint.color = streamColor
        canvas.drawRect(cx + unit * 0.10f, fallBaseY, cx + unit * 0.19f, fallBaseY + fallH * 0.45f, paint)
        paint.color = ColorMath.withAlpha(streamColor, 0.60f)
        canvas.drawRect(cx + unit * 0.105f, fallBaseY + fallH * 0.45f, cx + unit * 0.185f, fallBaseY + fallH * 0.78f, paint)
        paint.color = ColorMath.withAlpha(streamColor, 0.22f)
        canvas.drawRect(cx + unit * 0.11f, fallBaseY + fallH * 0.78f, cx + unit * 0.18f, fallBaseY + fallH, paint)

        // Foothill alpine pine ring
        DrawingPrimitives.drawLayeredPine(canvas, cx - unit * 0.62f, cy + unit * 0.02f, unit * 0.42f, unit * 0.25f, pineTeal, atmo)
        DrawingPrimitives.drawLayeredPine(canvas, cx - unit * 0.44f, cy + unit * 0.08f, unit * 0.38f, unit * 0.22f, pineTeal, atmo)
        DrawingPrimitives.drawLayeredPine(canvas, cx + unit * 0.56f, cy + unit * 0.04f, unit * 0.44f, unit * 0.26f, pineTeal, atmo)
        DrawingPrimitives.drawLayeredPine(canvas, cx + unit * 0.38f, cy + unit * 0.10f, unit * 0.34f, unit * 0.20f, pineTeal, atmo)

        // Subtle alpine starlight / firefly glints at night
        if (config.particlesEnabled && atmo.nightFactor > 0.2f) {
            val glintColor = atmo.tintParticle(0xFFB3E5FC.toInt())
            for (i in 0 until 6) {
                val gx = cx - unit * 0.5f + ((i * 0.38f) % 1.0f) * unit
                val gy = cy - unit * (0.20f + (i % 3) * 0.22f) + sin(timeSec * 1.5f + i) * unit * 0.03f
                val blink = 0.45f + 0.55f * sin(timeSec * 2.2f + i * 1.9f)
                DrawingPrimitives.drawGlowingPoint(canvas, gx, gy, unit * 0.015f, glintColor, atmo.nightFactor * blink)
            }
        }
    }

    private fun drawMountainPeak(
        canvas: Canvas,
        peakX: Float,
        baseY: Float,
        halfW: Float,
        height: Float,
        rockColor: Int,
        atmo: AtmosphereState
    ) {
        val apexY = baseY - height
        val ridgeX = peakX + halfW * 0.05f
        val leftRock = ColorMath.shadeSurface(rockColor, atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.24f, +0.08f)
        val rightRock = ColorMath.shadeSurface(rockColor, atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.16f, -0.11f)

        DrawingPrimitives.drawTriangle(canvas, peakX - halfW, baseY, peakX, apexY, ridgeX, baseY + halfW * 0.10f, leftRock)
        DrawingPrimitives.drawTriangle(canvas, ridgeX, baseY + halfW * 0.10f, peakX, apexY, peakX + halfW, baseY - halfW * 0.04f, rightRock)

        // Jagged geometric snow cap on top 42% of peak
        val snowRatio = 0.44f
        val leftSnowX = peakX - halfW * snowRatio
        val rightSnowX = peakX + halfW * snowRatio
        val snowEdgeY = apexY + height * snowRatio
        val snowLit = ColorMath.shadeSurface(0xFFF7FBFF.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.26f, +0.05f)
        val snowShade = ColorMath.shadeSurface(0xFFCFDFF0.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.18f, -0.07f)

        DrawingPrimitives.drawQuad(
            canvas,
            leftSnowX, snowEdgeY,
            peakX, apexY,
            peakX + halfW * 0.02f, snowEdgeY + height * 0.06f,
            peakX - halfW * 0.16f, snowEdgeY - height * 0.03f,
            snowLit
        )
        DrawingPrimitives.drawQuad(
            canvas,
            peakX + halfW * 0.02f, snowEdgeY + height * 0.06f,
            peakX, apexY,
            rightSnowX, snowEdgeY - height * 0.02f,
            peakX + halfW * 0.18f, snowEdgeY + height * 0.02f,
            snowShade
        )
    }
}
