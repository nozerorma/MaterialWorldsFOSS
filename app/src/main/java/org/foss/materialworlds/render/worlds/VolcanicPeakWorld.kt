package org.foss.materialworlds.render.worlds

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import org.foss.materialworlds.model.WallpaperConfig
import org.foss.materialworlds.render.AtmosphereState
import org.foss.materialworlds.render.ColorMath
import org.foss.materialworlds.render.DrawingPrimitives
import kotlin.math.sin

object VolcanicPeakWorld : IslandWorldDrawer {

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
        val basalt = 0xFF2E3138.toInt()
        val ashPlateau = 0xFF3E3B42.toInt()
        val lavaCore = atmo.tintParticle(0xFFFFAB00.toInt())
        val lavaEdge = atmo.tintIsland(0xFFFF3D00.toInt(), 0.70f)

        // Orbiting basalt shards
        val bob = sin(timeSec * 1.6f) * unit * 0.03f
        DrawingPrimitives.drawSatelliteRock(canvas, cx - unit * 1.15f, cy - unit * 0.08f + bob, unit * 0.15f, basalt, lavaEdge, atmo)
        DrawingPrimitives.drawSatelliteRock(canvas, cx + unit * 1.12f, cy + unit * 0.24f - bob, unit * 0.14f, basalt, null, atmo)

        // Obsidian spire & dark ash plateau
        DrawingPrimitives.drawFacetedSpireBase(canvas, cx, cy, unit * 0.95f, unit * 1.22f, basalt, atmo)
        DrawingPrimitives.drawTerrainPlateau(canvas, cx, cy, unit * 0.95f, unit * 0.28f, unit * 0.09f, ashPlateau, atmo)

        // Rising smoke puffs from crater
        val craterTopY = cy - unit * 0.68f
        for (s in 0..3) {
            val cycle = ((timeSec * 0.28f + s * 0.25f) % 1f)
            val sy = craterTopY - cycle * unit * 0.55f
            val sx = cx - unit * 0.04f + sin(cycle * 5f + s) * unit * 0.10f
            val sr = unit * (0.09f + cycle * 0.14f)
            val alpha = (1f - cycle) * 0.34f
            paint.color = ColorMath.withAlpha(0xFF90A4AE.toInt(), alpha)
            canvas.drawCircle(sx, sy, sr, paint)
        }

        // Warm caldera glow halo
        val pulse = 0.85f + 0.15f * sin(timeSec * 2.5f)
        paint.shader = RadialGradient(
            cx - unit * 0.04f, craterTopY, unit * 0.55f,
            intArrayOf(
                ColorMath.withAlpha(lavaEdge, 0.48f * pulse),
                ColorMath.withAlpha(lavaEdge, 0f)
            ),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx - unit * 0.04f, craterTopY, unit * 0.55f, paint)
        paint.shader = null

        // Main low-poly volcano cone facets
        val coneLeftX = cx - unit * 0.72f
        val coneRightX = cx + unit * 0.68f
        val coneBaseY = cy + unit * 0.06f
        val rimLeftX = cx - unit * 0.20f
        val rimRightX = cx + unit * 0.12f

        val leftSlope = ColorMath.shadeSurface(0xFF45424A.toInt(), atmo.ambientLight, lavaEdge, atmo.shadowTint, 0.22f, +0.06f)
        val midSlope = ColorMath.shadeSurface(0xFF36343B.toInt(), atmo.ambientLight, lavaEdge, atmo.shadowTint, 0.18f, -0.03f)
        val rightSlope = ColorMath.shadeSurface(0xFF252429.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.12f, -0.12f)

        DrawingPrimitives.drawQuad(canvas, coneLeftX, coneBaseY - unit * 0.06f, rimLeftX, craterTopY, cx - unit * 0.05f, craterTopY + unit * 0.04f, cx - unit * 0.18f, coneBaseY + unit * 0.06f, leftSlope)
        DrawingPrimitives.drawQuad(canvas, cx - unit * 0.18f, coneBaseY + unit * 0.06f, cx - unit * 0.05f, craterTopY + unit * 0.04f, rimRightX, craterTopY, cx + unit * 0.22f, coneBaseY + unit * 0.04f, midSlope)
        DrawingPrimitives.drawQuad(canvas, cx + unit * 0.22f, coneBaseY + unit * 0.04f, rimRightX, craterTopY, coneRightX, coneBaseY - unit * 0.05f, cx + unit * 0.45f, coneBaseY + unit * 0.02f, rightSlope)

        // Secondary sharp side crag
        DrawingPrimitives.drawTriangle(canvas, cx + unit * 0.22f, coneBaseY, cx + unit * 0.46f, cy - unit * 0.36f, cx + unit * 0.46f, coneBaseY, leftSlope)
        DrawingPrimitives.drawTriangle(canvas, cx + unit * 0.46f, coneBaseY, cx + unit * 0.46f, cy - unit * 0.36f, cx + unit * 0.74f, coneBaseY - unit * 0.03f, rightSlope)

        // Glowing crater magma rim
        DrawingPrimitives.drawQuad(
            canvas,
            rimLeftX, craterTopY,
            cx - unit * 0.04f, craterTopY - unit * 0.045f,
            rimRightX, craterTopY,
            cx - unit * 0.04f, craterTopY + unit * 0.045f,
            lavaCore
        )

        // Molten lava river pouring down slope and dripping off cliff edge
        val cliffDropX = cx + unit * 0.06f
        val cliffDropY = cy + unit * 0.24f
        DrawingPrimitives.drawQuad(
            canvas,
            cx - unit * 0.07f, craterTopY + unit * 0.03f,
            cx + unit * 0.01f, craterTopY + unit * 0.03f,
            cliffDropX + unit * 0.07f, cliffDropY,
            cliffDropX - unit * 0.06f, cliffDropY,
            ColorMath.lerpColor(lavaEdge, lavaCore, 0.55f * pulse)
        )

        paint.shader = LinearGradient(
            cliffDropX, cliffDropY, cliffDropX, cliffDropY + unit * 0.62f,
            intArrayOf(lavaCore, lavaEdge, ColorMath.withAlpha(lavaEdge, 0f)),
            floatArrayOf(0f, 0.58f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(cliffDropX - unit * 0.04f, cliffDropY, cliffDropX + unit * 0.045f, cliffDropY + unit * 0.62f, paint)
        paint.shader = null

        // Rising glowing embers
        if (config.particlesEnabled) {
            for (i in 0 until 10) {
                val p = ((timeSec * (0.35f + (i % 3) * 0.12f) + i * 0.19f) % 1f)
                val ex = cx - unit * 0.25f + ((i * 0.37f) % 0.55f) * unit + sin(p * 6f + i) * unit * 0.06f
                val ey = craterTopY - p * unit * 0.85f
                DrawingPrimitives.drawGlowingPoint(
                    canvas, ex, ey, unit * 0.015f, lavaCore, (1f - p) * 0.9f
                )
            }
        }
    }
}
