package org.foss.materialworlds.render.worlds

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import org.foss.materialworlds.model.WallpaperConfig
import org.foss.materialworlds.render.AtmosphereState
import org.foss.materialworlds.render.ColorMath
import org.foss.materialworlds.render.DrawingPrimitives
import kotlin.math.sin

object SakuraShrineWorld : IslandWorldDrawer {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val bridgePath = Path()

    override fun draw(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        unit: Float,
        atmo: AtmosphereState,
        config: WallpaperConfig,
        timeSec: Float
    ) {
        val warmStone = atmo.tintIsland(0xFF6D5F6E.toInt(), 0.45f)
        val mossGrass = atmo.tintIsland(0xFF66BB6A.toInt(), 0.80f)
        val sakuraPink = atmo.tintIsland(0xFFF48FB1.toInt(), 0.90f)
        val sakuraDeep = atmo.tintIsland(0xFFEC407A.toInt(), 0.90f)

        // Secondary floating shrine rock on the right connected by arched bridge
        val satX = cx + unit * 1.16f
        val satY = cy + unit * 0.06f + sin(timeSec * 1.3f) * unit * 0.022f
        DrawingPrimitives.drawSatelliteRock(canvas, satX, satY, unit * 0.25f, warmStone, mossGrass, atmo)

        // Main island spire & mossy spring plateau
        DrawingPrimitives.drawFacetedSpireBase(canvas, cx, cy, unit * 0.92f, unit * 1.14f, warmStone, atmo)
        DrawingPrimitives.drawTerrainPlateau(canvas, cx, cy, unit * 0.92f, unit * 0.28f, unit * 0.09f, mossGrass, atmo)

        // Arched vermilion bridge linking main island to right satellite island
        val vermilion = ColorMath.shadeSurface(0xFFD84315.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.22f, +0.04f)
        stroke.color = vermilion
        stroke.strokeWidth = unit * 0.032f
        bridgePath.reset()
        bridgePath.moveTo(cx + unit * 0.84f, cy - unit * 0.01f)
        bridgePath.quadTo((cx + unit * 0.84f + satX - unit * 0.20f) * 0.5f, cy - unit * 0.16f, satX - unit * 0.18f, satY - unit * 0.03f)
        canvas.drawPath(bridgePath, stroke)

        // Stone stepping path toward Torii gate
        val stoneStep = ColorMath.shadeSurface(0xFFB0BEC5.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint)
        paint.color = stoneStep
        for (step in 0..3) {
            val sy = cy + unit * (0.16f - step * 0.055f)
            val sx = cx + unit * (0.04f + step * 0.02f)
            canvas.drawOval(sx - unit * 0.06f, sy - unit * 0.018f, sx + unit * 0.06f, sy + unit * 0.018f, paint)
        }

        // Blossoming Sakura tree on left
        val treeX = cx - unit * 0.36f
        val treeBaseY = cy - unit * 0.04f
        val trunkColor = ColorMath.shadeSurface(0xFF4E342E.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint)
        stroke.color = trunkColor
        stroke.strokeWidth = unit * 0.055f
        canvas.drawLine(treeX, treeBaseY, treeX - unit * 0.04f, treeBaseY - unit * 0.36f, stroke)
        stroke.strokeWidth = unit * 0.035f
        canvas.drawLine(treeX - unit * 0.03f, treeBaseY - unit * 0.24f, treeX + unit * 0.16f, treeBaseY - unit * 0.42f, stroke)
        canvas.drawLine(treeX - unit * 0.03f, treeBaseY - unit * 0.28f, treeX - unit * 0.20f, treeBaseY - unit * 0.44f, stroke)

        // Geometric Material blossom canopy clusters
        val canopyLit = ColorMath.shadeSurface(sakuraPink, atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.24f, +0.06f)
        val canopyMid = ColorMath.shadeSurface(sakuraPink, atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.20f, -0.02f)
        val canopyShade = ColorMath.shadeSurface(sakuraDeep, atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.18f, -0.06f)

        paint.color = canopyShade
        canvas.drawCircle(treeX + unit * 0.16f, treeBaseY - unit * 0.44f, unit * 0.18f, paint)
        paint.color = canopyMid
        canvas.drawCircle(treeX - unit * 0.20f, treeBaseY - unit * 0.45f, unit * 0.19f, paint)
        paint.color = canopyLit
        canvas.drawCircle(treeX - unit * 0.03f, treeBaseY - unit * 0.54f, unit * 0.23f, paint)

        // Iconic Minimalist Torii Gate centerpiece
        val toriiX = cx + unit * 0.18f
        val toriiY = cy - unit * 0.04f
        val toriiW = unit * 0.40f
        val toriiH = unit * 0.48f
        val pillarW = unit * 0.042f
        val toriiShade = ColorMath.shadeSurface(0xFFB71C1C.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.18f, -0.08f)

        paint.color = vermilion
        // Left & right pillars
        canvas.drawRect(toriiX - toriiW * 0.36f - pillarW * 0.5f, toriiY - toriiH, toriiX - toriiW * 0.36f + pillarW * 0.5f, toriiY, paint)
        paint.color = toriiShade
        canvas.drawRect(toriiX + toriiW * 0.36f - pillarW * 0.5f, toriiY - toriiH, toriiX + toriiW * 0.36f + pillarW * 0.5f, toriiY, paint)

        // Lower tie beam (Nuki)
        paint.color = vermilion
        canvas.drawRect(toriiX - toriiW * 0.46f, toriiY - toriiH * 0.76f, toriiX + toriiW * 0.46f, toriiY - toriiH * 0.69f, paint)

        // Curved upper lintel (Kasagi)
        DrawingPrimitives.drawQuad(
            canvas,
            toriiX - toriiW * 0.56f, toriiY - toriiH * 0.98f,
            toriiX + toriiW * 0.56f, toriiY - toriiH * 0.98f,
            toriiX + toriiW * 0.48f, toriiY - toriiH * 0.89f,
            toriiX - toriiW * 0.48f, toriiY - toriiH * 0.89f,
            vermilion
        )

        // Stone Lantern (Tōrō) on satellite rock that glows at night!
        val lanternGlow = (atmo.nightFactor + atmo.sunsetFactor * 0.6f).coerceIn(0f, 1f)
        paint.color = stoneStep
        canvas.drawRect(satX - unit * 0.025f, satY - unit * 0.14f, satX + unit * 0.025f, satY - unit * 0.02f, paint)
        DrawingPrimitives.drawTriangle(canvas, satX - unit * 0.07f, satY - unit * 0.18f, satX, satY - unit * 0.24f, satX + unit * 0.07f, satY - unit * 0.18f, stoneStep)
        paint.color = ColorMath.lerpColor(0xFF546E7A.toInt(), 0xFFFFD54F.toInt(), lanternGlow)
        canvas.drawRect(satX - unit * 0.032f, satY - unit * 0.18f, satX + unit * 0.032f, satY - unit * 0.135f, paint)
        if (lanternGlow > 0.2f) {
            DrawingPrimitives.drawGlowingPoint(canvas, satX, satY - unit * 0.16f, unit * 0.025f, 0xFFFFCA28.toInt(), lanternGlow * 0.85f)
        }

        // Drifting Sakura cherry blossom petals
        if (config.particlesEnabled) {
            paint.color = ColorMath.withAlpha(atmo.tintParticle(0xFFFFC1E3.toInt()), 0.85f)
            for (i in 0 until 11) {
                val p = ((timeSec * 0.18f + i * 0.11f) % 1f)
                val px = treeX - unit * 0.2f + p * unit * 1.55f
                val py = treeBaseY - unit * 0.52f + p * unit * 0.65f + sin(p * 8f + i) * unit * 0.06f
                canvas.save()
                canvas.rotate(p * 260f + i * 35f, px, py)
                canvas.drawOval(px - unit * 0.022f, py - unit * 0.011f, px + unit * 0.022f, py + unit * 0.011f, paint)
                canvas.restore()
            }
        }
    }
}
