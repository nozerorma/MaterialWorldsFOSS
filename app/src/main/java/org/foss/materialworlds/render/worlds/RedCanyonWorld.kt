package org.foss.materialworlds.render.worlds

import android.graphics.Canvas
import android.graphics.Paint
import org.foss.materialworlds.model.WallpaperConfig
import org.foss.materialworlds.render.AtmosphereState
import org.foss.materialworlds.render.ColorMath
import org.foss.materialworlds.render.DrawingPrimitives
import kotlin.math.sin

object RedCanyonWorld : IslandWorldDrawer {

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
        val redRock = atmo.tintIsland(0xFFC85A32.toInt(), 0.65f)
        val sandstonePlateau = atmo.tintIsland(0xFFE58E54.toInt(), 0.65f)
        val cactusGreen = atmo.tintIsland(0xFF2E7D32.toInt(), 0.55f)

        // Satellite red-rock hoodoo spire
        val bob = sin(timeSec * 1.25f + 2.1f) * unit * 0.026f
        DrawingPrimitives.drawSatelliteRock(canvas, cx - unit * 1.15f, cy - unit * 0.04f + bob, unit * 0.15f, redRock, sandstonePlateau, atmo)
        DrawingPrimitives.drawSatelliteRock(canvas, cx + unit * 1.14f, cy + unit * 0.18f - bob, unit * 0.14f, redRock, sandstonePlateau, atmo)

        // Main canyon spire & red sandstone plateau
        DrawingPrimitives.drawFacetedSpireBase(canvas, cx, cy, unit * 0.96f, unit * 1.16f, redRock, atmo)
        DrawingPrimitives.drawTerrainPlateau(canvas, cx, cy, unit * 0.96f, unit * 0.28f, unit * 0.09f, sandstonePlateau, atmo)

        // Tall Monument-Valley style stepped sandstone Butte (left-center)
        drawSandstoneButte(
            canvas = canvas,
            bx = cx - unit * 0.22f,
            baseY = cy + unit * 0.03f,
            width = unit * 0.58f,
            height = unit * 0.62f,
            baseColor = redRock,
            capColor = sandstonePlateau,
            atmo = atmo
        )

        // Secondary flat-topped Mesa (right-back)
        drawSandstoneButte(
            canvas = canvas,
            bx = cx + unit * 0.34f,
            baseY = cy - unit * 0.04f,
            width = unit * 0.42f,
            height = unit * 0.42f,
            baseColor = redRock,
            capColor = sandstonePlateau,
            atmo = atmo
        )

        // Minimalist geometric Saguaro cacti silhouettes
        drawSaguaro(canvas, cx + unit * 0.12f, cy + unit * 0.14f, unit * 0.25f, cactusGreen, atmo)
        drawSaguaro(canvas, cx - unit * 0.64f, cy + unit * 0.06f, unit * 0.20f, cactusGreen, atmo)

        // Warm canyon fireflies / desert dust embers
        if (config.particlesEnabled) {
            val dustColor = atmo.tintParticle(0xFFFFCC80.toInt())
            for (i in 0 until 7) {
                val p = ((timeSec * 0.15f + i * 0.18f) % 1f)
                val dx = cx - unit * 0.65f + ((i * 0.34f) % 1.3f) * unit
                val dy = cy - unit * (0.08f + p * 0.62f)
                DrawingPrimitives.drawGlowingPoint(canvas, dx, dy, unit * 0.013f, dustColor, (1f - p) * 0.7f)
            }
        }
    }

    private fun drawSandstoneButte(
        canvas: Canvas,
        bx: Float,
        baseY: Float,
        width: Float,
        height: Float,
        baseColor: Int,
        capColor: Int,
        atmo: AtmosphereState
    ) {
        val skirtTopY = baseY - height * 0.34f
        val topY = baseY - height
        val hwBase = width * 0.52f
        val hwMid = width * 0.34f
        val hwTop = width * 0.30f

        val litSkirt = ColorMath.shadeSurface(baseColor, atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.24f, +0.07f)
        val shadeSkirt = ColorMath.shadeSurface(baseColor, atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.16f, -0.10f)
        val litCliff = ColorMath.shadeSurface(capColor, atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.26f, +0.05f)
        val shadeCliff = ColorMath.shadeSurface(baseColor, atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.16f, -0.13f)
        val mesaCap = ColorMath.shadeSurface(capColor, atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.26f, +0.10f)

        // Sloped talus skirt
        DrawingPrimitives.drawQuad(canvas, bx - hwBase, baseY, bx - hwMid, skirtTopY, bx, skirtTopY + width * 0.05f, bx, baseY + width * 0.08f, litSkirt)
        DrawingPrimitives.drawQuad(canvas, bx, baseY + width * 0.08f, bx, skirtTopY + width * 0.05f, bx + hwMid, skirtTopY, bx + hwBase, baseY, shadeSkirt)

        // Vertical stratified cliff monolith
        DrawingPrimitives.drawQuad(canvas, bx - hwMid, skirtTopY, bx - hwTop, topY, bx, topY + width * 0.04f, bx, skirtTopY + width * 0.05f, litCliff)
        DrawingPrimitives.drawQuad(canvas, bx, skirtTopY + width * 0.05f, bx, topY + width * 0.04f, bx + hwTop, topY, bx + hwMid, skirtTopY, shadeCliff)

        // Flat diamond mesa top cap
        DrawingPrimitives.drawQuad(canvas, bx - hwTop, topY, bx, topY - width * 0.05f, bx + hwTop, topY, bx, topY + width * 0.04f, mesaCap)
    }

    private fun drawSaguaro(
        canvas: Canvas,
        x: Float,
        baseY: Float,
        height: Float,
        color: Int,
        atmo: AtmosphereState
    ) {
        stroke.color = ColorMath.shadeSurface(color, atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.20f, +0.02f)
        stroke.strokeWidth = height * 0.15f
        canvas.drawLine(x, baseY, x, baseY - height, stroke)

        // Left arm
        val armW = height * 0.24f
        stroke.strokeWidth = height * 0.12f
        canvas.drawLine(x, baseY - height * 0.45f, x - armW, baseY - height * 0.45f, stroke)
        canvas.drawLine(x - armW, baseY - height * 0.45f, x - armW, baseY - height * 0.74f, stroke)

        // Right arm
        canvas.drawLine(x, baseY - height * 0.56f, x + armW * 0.9f, baseY - height * 0.56f, stroke)
        canvas.drawLine(x + armW * 0.9f, baseY - height * 0.56f, x + armW * 0.9f, baseY - height * 0.82f, stroke)
    }
}
