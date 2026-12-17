package org.foss.materialworlds.render.worlds

import android.graphics.Canvas
import android.graphics.Paint
import org.foss.materialworlds.model.WallpaperConfig
import org.foss.materialworlds.render.AtmosphereState
import org.foss.materialworlds.render.ColorMath
import org.foss.materialworlds.render.DrawingPrimitives
import kotlin.math.sin

object DesertOasisWorld : IslandWorldDrawer {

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
        val terracotta = atmo.tintIsland(0xFFBF6B4B.toInt(), 0.60f)
        val desertSand = atmo.tintIsland(0xFFF4C572.toInt(), 0.65f)

        // Orbiting sandstone mesa shard
        val bob = sin(timeSec * 1.25f + 0.8f) * unit * 0.025f
        DrawingPrimitives.drawSatelliteRock(canvas, cx - unit * 1.15f, cy + unit * 0.15f + bob, unit * 0.16f, terracotta, desertSand, atmo)

        // Terracotta faceted spire & golden sand plateau
        DrawingPrimitives.drawFacetedSpireBase(canvas, cx, cy, unit * 0.97f, unit * 1.12f, terracotta, atmo)
        DrawingPrimitives.drawTerrainPlateau(canvas, cx, cy, unit * 0.97f, unit * 0.29f, unit * 0.09f, desertSand, atmo)

        // Turquoise oasis lagoon on front-right sand terrace
        val oasisWater = ColorMath.shadeSurface(atmo.tintWater(0xFF00BFA5.toInt()), atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.20f, +0.06f)
        DrawingPrimitives.drawQuad(
            canvas,
            cx + unit * 0.06f, cy + unit * 0.06f,
            cx + unit * 0.44f, cy + unit * 0.01f,
            cx + unit * 0.58f, cy + unit * 0.11f,
            cx + unit * 0.18f, cy + unit * 0.18f,
            oasisWater
        )

        // Twin crisp geometric pyramids on left & back-center
        drawPyramid(canvas, cx - unit * 0.22f, cy - unit * 0.01f, unit * 0.62f, unit * 0.56f, atmo)
        drawPyramid(canvas, cx + unit * 0.18f, cy - unit * 0.08f, unit * 0.40f, unit * 0.36f, atmo)

        // Stylized minimalist palm trees by the oasis
        drawPalmTree(canvas, cx + unit * 0.50f, cy + unit * 0.04f, unit * 0.40f, +1f, atmo, timeSec)
        drawPalmTree(canvas, cx + unit * 0.04f, cy + unit * 0.12f, unit * 0.32f, -1f, atmo, timeSec)

        // Shimmering golden desert stardust motes
        if (config.particlesEnabled) {
            for (i in 0 until 8) {
                val p = ((timeSec * 0.16f + i * 0.17f) % 1f)
                val dx = cx - unit * 0.7f + ((i * 0.33f) % 1.4f) * unit
                val dy = cy - unit * (0.12f + p * 0.55f)
                DrawingPrimitives.drawGlowingPoint(
                    canvas, dx, dy, unit * 0.013f, atmo.tintParticle(0xFFFFE082.toInt()), (1f - p) * 0.65f
                )
            }
        }
    }

    private fun drawPyramid(
        canvas: Canvas,
        cx: Float,
        baseY: Float,
        width: Float,
        height: Float,
        atmo: AtmosphereState
    ) {
        val litFace = ColorMath.shadeSurface(0xFFFFD54F.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.26f, +0.06f)
        val shadeFace = ColorMath.shadeSurface(0xFFD68910.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.18f, -0.10f)
        val apexX = cx - width * 0.03f
        val apexY = baseY - height
        val frontRidgeX = cx + width * 0.04f
        val frontRidgeY = baseY + width * 0.14f

        DrawingPrimitives.drawTriangle(canvas, cx - width * 0.52f, baseY, apexX, apexY, frontRidgeX, frontRidgeY, litFace)
        DrawingPrimitives.drawTriangle(canvas, frontRidgeX, frontRidgeY, apexX, apexY, cx + width * 0.50f, baseY - width * 0.03f, shadeFace)

        // Golden capstone tip catching twilight/moonlight
        val capGlow = ColorMath.lerpColor(litFace, 0xFFFFF8E1.toInt(), 0.55f)
        val capRatio = 0.22f
        DrawingPrimitives.drawTriangle(
            canvas,
            apexX + (cx - width * 0.52f - apexX) * capRatio, apexY + (baseY - apexY) * capRatio,
            apexX, apexY,
            apexX + (frontRidgeX - apexX) * capRatio, apexY + (frontRidgeY - apexY) * capRatio,
            capGlow
        )
    }

    private fun drawPalmTree(
        canvas: Canvas,
        baseX: Float,
        baseY: Float,
        height: Float,
        leanDir: Float,
        atmo: AtmosphereState,
        timeSec: Float
    ) {
        val sway = sin(timeSec * 1.4f + leanDir) * height * 0.03f
        val topX = baseX + leanDir * height * 0.18f + sway
        val topY = baseY - height

        stroke.color = ColorMath.shadeSurface(0xFF6D4C41.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint)
        stroke.strokeWidth = height * 0.085f
        canvas.drawLine(baseX, baseY, topX, topY, stroke)

        val frondLit = ColorMath.shadeSurface(0xFF2E7D32.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.22f, +0.06f)
        val frondShade = ColorMath.shadeSurface(0xFF1B5E20.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.18f, -0.06f)
        val r = height * 0.34f

        DrawingPrimitives.drawTriangle(canvas, topX, topY, topX - r * 0.65f, topY - r * 0.15f, topX - r, topY + r * 0.32f, frondLit)
        DrawingPrimitives.drawTriangle(canvas, topX, topY, topX - r * 0.35f, topY - r * 0.38f, topX - r * 0.78f, topY - r * 0.05f, frondLit)
        DrawingPrimitives.drawTriangle(canvas, topX, topY, topX + r * 0.65f, topY - r * 0.15f, topX + r, topY + r * 0.32f, frondShade)
        DrawingPrimitives.drawTriangle(canvas, topX, topY, topX + r * 0.35f, topY - r * 0.38f, topX + r * 0.78f, topY - r * 0.05f, frondShade)
        paint.color = frondLit
        canvas.drawCircle(topX, topY, height * 0.05f, paint)
    }
}
