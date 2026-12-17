package org.foss.materialworlds.render.worlds

import android.graphics.Canvas
import android.graphics.Paint
import org.foss.materialworlds.model.WallpaperConfig
import org.foss.materialworlds.render.AtmosphereState
import org.foss.materialworlds.render.ColorMath
import org.foss.materialworlds.render.DrawingPrimitives
import kotlin.math.sin

object AutumnMillWorld : IslandWorldDrawer {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    override fun draw(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        unit: Float,
        atmo: AtmosphereState,
        config: WallpaperConfig,
        timeSec: Float
    ) {
        val umberRock = atmo.tintIsland(0xFF6D4C41.toInt(), 0.50f)
        val harvestAmber = atmo.tintIsland(0xFFE69A28.toInt(), 0.85f)
        val crimsonLeaf = atmo.tintIsland(0xFFD84315.toInt(), 0.85f)
        val goldLeaf = atmo.tintIsland(0xFFFFB300.toInt(), 0.85f)

        // Satellite autumn rock
        val bob = sin(timeSec * 1.35f + 1.9f) * unit * 0.028f
        DrawingPrimitives.drawSatelliteRock(canvas, cx + unit * 1.15f, cy + unit * 0.16f + bob, unit * 0.16f, umberRock, harvestAmber, atmo)

        // Main spire & golden harvest terraces
        DrawingPrimitives.drawFacetedSpireBase(canvas, cx, cy, unit * 0.95f, unit * 1.15f, umberRock, atmo)
        DrawingPrimitives.drawTerrainPlateau(canvas, cx, cy, unit * 0.95f, unit * 0.29f, unit * 0.09f, harvestAmber, atmo)
        DrawingPrimitives.drawTerrainPlateau(canvas, cx + unit * 0.16f, cy - unit * 0.11f, unit * 0.48f, unit * 0.15f, unit * 0.07f, 0xFFD68910.toInt(), atmo)

        // Autumn foliage trees on left terrace
        DrawingPrimitives.drawLayeredPine(canvas, cx - unit * 0.50f, cy - unit * 0.02f, unit * 0.56f, unit * 0.34f, crimsonLeaf, atmo)
        DrawingPrimitives.drawLayeredPine(canvas, cx - unit * 0.28f, cy - unit * 0.08f, unit * 0.64f, unit * 0.38f, goldLeaf, atmo)
        DrawingPrimitives.drawLayeredPine(canvas, cx - unit * 0.68f, cy + unit * 0.05f, unit * 0.42f, unit * 0.26f, goldLeaf, atmo)

        // Minimalist Windmill on upper right terrace
        val millX = cx + unit * 0.20f
        val millBaseY = cy - unit * 0.12f
        val millH = unit * 0.56f
        val bw = unit * 0.16f
        val tw = unit * 0.11f

        val creamLit = ColorMath.shadeSurface(0xFFFFF8E1.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.22f, +0.04f)
        val creamShade = ColorMath.shadeSurface(0xFFD7CCC8.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.16f, -0.08f)
        val roofLit = ColorMath.shadeSurface(0xFF6D4C41.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.20f, +0.05f)
        val roofShade = ColorMath.shadeSurface(0xFF4E342E.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.16f, -0.08f)

        DrawingPrimitives.drawQuad(canvas, millX - bw, millBaseY, millX - tw, millBaseY - millH, millX, millBaseY - millH, millX, millBaseY, creamLit)
        DrawingPrimitives.drawQuad(canvas, millX, millBaseY, millX, millBaseY - millH, millX + tw, millBaseY - millH, millX + bw, millBaseY, creamShade)

        // Conical timber cap
        val capTopY = millBaseY - millH - unit * 0.15f
        DrawingPrimitives.drawTriangle(canvas, millX - tw * 1.18f, millBaseY - millH, millX, capTopY, millX, millBaseY - millH, roofLit)
        DrawingPrimitives.drawTriangle(canvas, millX, millBaseY - millH, millX, capTopY, millX + tw * 1.18f, millBaseY - millH, roofShade)

        // Glowing mill window at dusk/night
        val glow = (atmo.nightFactor + atmo.sunsetFactor * 0.6f).coerceIn(0f, 1f)
        paint.color = ColorMath.lerpColor(0xFF4E342E.toInt(), 0xFFFFCA28.toInt(), glow)
        canvas.drawRect(millX - unit * 0.032f, millBaseY - millH * 0.48f, millX + unit * 0.032f, millBaseY - millH * 0.34f, paint)

        // 4 Rotating Windmill Sails
        val hubX = millX
        val hubY = millBaseY - millH * 0.84f
        val angleDeg = 38f + timeSec * 22f
        val bladeLen = unit * 0.42f
        val sailFrame = ColorMath.shadeSurface(0xFF5D4037.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint)
        val sailCloth = ColorMath.shadeSurface(0xFFFFECB3.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.24f, +0.05f)

        canvas.save()
        canvas.rotate(angleDeg, hubX, hubY)
        stroke.color = sailFrame
        stroke.strokeWidth = unit * 0.022f
        paint.color = sailCloth
        for (b in 0..3) {
            canvas.save()
            canvas.rotate(b * 90f, hubX, hubY)
            canvas.drawLine(hubX, hubY, hubX, hubY - bladeLen, stroke)
            canvas.drawRect(hubX + unit * 0.014f, hubY - bladeLen * 0.94f, hubX + unit * 0.088f, hubY - bladeLen * 0.24f, paint)
            canvas.restore()
        }
        canvas.restore()

        paint.color = sailFrame
        canvas.drawCircle(hubX, hubY, unit * 0.032f, paint)

        // Drifting golden & crimson autumn leaves
        if (config.particlesEnabled) {
            for (i in 0 until 10) {
                val p = ((timeSec * 0.19f + i * 0.13f) % 1f)
                val lx = cx - unit * 0.65f + p * unit * 1.45f
                val ly = cy - unit * 0.48f + p * unit * 0.58f + sin(p * 7f + i) * unit * 0.05f
                paint.color = if (i % 2 == 0) crimsonLeaf else goldLeaf
                canvas.save()
                canvas.rotate(p * 220f + i * 40f, lx, ly)
                canvas.drawOval(lx - unit * 0.024f, ly - unit * 0.012f, lx + unit * 0.024f, ly + unit * 0.012f, paint)
                canvas.restore()
            }
        }
    }
}
