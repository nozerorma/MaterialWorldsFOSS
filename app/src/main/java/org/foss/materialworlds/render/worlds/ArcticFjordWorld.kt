package org.foss.materialworlds.render.worlds

import android.graphics.Canvas
import android.graphics.Paint
import org.foss.materialworlds.model.WallpaperConfig
import org.foss.materialworlds.render.AtmosphereState
import org.foss.materialworlds.render.ColorMath
import org.foss.materialworlds.render.DrawingPrimitives
import kotlin.math.sin

object ArcticFjordWorld : IslandWorldDrawer {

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
        val glacierIce = atmo.tintWater(0xFF4FC3F7.toInt())
        val snowTop = 0xFFF2F8FF.toInt()
        val pineTeal = atmo.tintIsland(0xFF1F6E78.toInt(), 0.85f)

        // Orbiting floating icebergs
        val bob1 = sin(timeSec * 1.4f + 0.6f) * unit * 0.03f
        val bob2 = sin(timeSec * 1.2f + 2.5f) * unit * 0.03f
        DrawingPrimitives.drawSatelliteRock(canvas, cx - unit * 1.16f, cy + unit * 0.12f + bob1, unit * 0.18f, glacierIce, snowTop, atmo)
        DrawingPrimitives.drawSatelliteRock(canvas, cx + unit * 1.18f, cy + unit * 0.05f + bob2, unit * 0.14f, glacierIce, snowTop, atmo)

        // Crystalline glacial spire & snow plateau
        DrawingPrimitives.drawFacetedSpireBase(canvas, cx, cy, unit * 0.96f, unit * 1.25f, glacierIce, atmo)
        DrawingPrimitives.drawTerrainPlateau(canvas, cx, cy, unit * 0.96f, unit * 0.29f, unit * 0.09f, snowTop, atmo)

        // Frozen mirror pond on right front plateau reflecting aurora/sky
        val pondReflect = ColorMath.lerpColor(0xFF26C6DA.toInt(), atmo.skyMid, 0.45f)
        DrawingPrimitives.drawQuad(
            canvas,
            cx - unit * 0.05f, cy + unit * 0.04f,
            cx + unit * 0.34f, cy - unit * 0.03f,
            cx + unit * 0.52f, cy + unit * 0.08f,
            cx + unit * 0.12f, cy + unit * 0.17f,
            pondReflect
        )

        // Faceted translucent polar crystal spires on left
        drawIceCrystal(canvas, cx - unit * 0.32f, cy - unit * 0.04f, unit * 0.24f, unit * 0.78f, atmo)
        drawIceCrystal(canvas, cx - unit * 0.52f, cy + unit * 0.02f, unit * 0.17f, unit * 0.52f, atmo)
        drawIceCrystal(canvas, cx - unit * 0.12f, cy - unit * 0.08f, unit * 0.16f, unit * 0.48f, atmo)

        // Snow-tipped boreal pines on right
        DrawingPrimitives.drawLayeredPine(canvas, cx + unit * 0.36f, cy - unit * 0.10f, unit * 0.58f, unit * 0.34f, pineTeal, atmo, snowTipped = true)
        DrawingPrimitives.drawLayeredPine(canvas, cx + unit * 0.58f, cy - unit * 0.02f, unit * 0.44f, unit * 0.26f, pineTeal, atmo, snowTipped = true)
        DrawingPrimitives.drawLayeredPine(canvas, cx + unit * 0.14f, cy - unit * 0.14f, unit * 0.48f, unit * 0.28f, pineTeal, atmo, snowTipped = true)

        // Gentle falling snowflakes around the glacier
        if (config.particlesEnabled) {
            paint.color = ColorMath.withAlpha(atmo.tintParticle(0xFFFFFFFF.toInt()), 0.82f)
            for (i in 0 until 12) {
                val p = ((timeSec * 0.22f + i * 0.13f) % 1f)
                val sx = cx - unit * 0.85f + ((i * 0.29f) % 1.7f) * unit + sin(p * 5f + i) * unit * 0.05f
                val sy = cy - unit * 0.95f + p * unit * 1.45f
                canvas.drawCircle(sx, sy, unit * (0.012f + (i % 3) * 0.004f), paint)
            }
        }
    }

    private fun drawIceCrystal(
        canvas: Canvas,
        x: Float,
        baseY: Float,
        width: Float,
        height: Float,
        atmo: AtmosphereState
    ) {
        val leftColor = ColorMath.shadeSurface(0xFFB3E5FC.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.30f, +0.08f)
        val rightColor = ColorMath.shadeSurface(0xFF039BE5.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.24f, -0.05f)
        val tipY = baseY - height
        val shoulderY = baseY - height * 0.68f
        val hw = width * 0.5f

        DrawingPrimitives.drawQuad(canvas, x - hw, baseY, x - hw * 0.82f, shoulderY, x, shoulderY - height * 0.04f, x, baseY + width * 0.12f, leftColor)
        DrawingPrimitives.drawQuad(canvas, x, baseY + width * 0.12f, x, shoulderY - height * 0.04f, x + hw * 0.82f, shoulderY, x + hw, baseY, rightColor)
        DrawingPrimitives.drawTriangle(canvas, x - hw * 0.82f, shoulderY, x, tipY, x, shoulderY - height * 0.04f, ColorMath.shiftLightness(leftColor, 0.08f))
        DrawingPrimitives.drawTriangle(canvas, x, shoulderY - height * 0.04f, x, tipY, x + hw * 0.82f, shoulderY, rightColor)
    }
}
