package org.foss.materialworlds.render.worlds

import android.graphics.Canvas
import android.graphics.Paint
import org.foss.materialworlds.model.WallpaperConfig
import org.foss.materialworlds.render.AtmosphereState
import org.foss.materialworlds.render.ColorMath
import org.foss.materialworlds.render.DrawingPrimitives
import kotlin.math.sin

object TropicalAtollWorld : IslandWorldDrawer {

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
        val coralLimestone = atmo.tintIsland(0xFF8D7B68.toInt(), 0.35f)
        val lagoonShallow = atmo.tintWater(0xFF00E5FF.toInt())
        val lagoonDeep = atmo.tintWater(0xFF00ACC1.toInt())
        val warmSand = 0xFFFFE082.toInt()
        val lushLime = atmo.tintIsland(0xFF4CAF50.toInt(), 0.85f)
        val lushEmerald = atmo.tintIsland(0xFF2E7D32.toInt(), 0.85f)

        // Satellite coral reef islet
        val bob = sin(timeSec * 1.45f + 1.2f) * unit * 0.025f
        DrawingPrimitives.drawSatelliteRock(canvas, cx + unit * 1.14f, cy + unit * 0.12f + bob, unit * 0.16f, coralLimestone, warmSand, atmo)
        DrawingPrimitives.drawSatelliteRock(canvas, cx - unit * 1.14f, cy + unit * 0.18f - bob, unit * 0.13f, coralLimestone, lushLime, atmo)

        // Reef spire & turquoise outer ring lagoon plateau
        DrawingPrimitives.drawFacetedSpireBase(canvas, cx, cy, unit * 0.98f, unit * 1.10f, coralLimestone, atmo)
        DrawingPrimitives.drawTerrainPlateau(canvas, cx, cy, unit * 0.98f, unit * 0.30f, unit * 0.09f, lagoonDeep, atmo)

        // Shimmering shallow inner reef ring
        val shallowLit = ColorMath.shadeSurface(lagoonShallow, atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.22f, +0.06f)
        paint.color = ColorMath.withAlpha(shallowLit, 0.65f)
        canvas.drawOval(cx - unit * 0.72f, cy - unit * 0.17f, cx + unit * 0.72f, cy + unit * 0.18f, paint)

        // Animated concentric lagoon water ripple ring
        val ripplePhase = (timeSec * 0.35f) % 1f
        stroke.color = ColorMath.withAlpha(0xFFE0F7FA.toInt(), (1f - ripplePhase) * 0.45f)
        stroke.strokeWidth = unit * 0.015f
        val rx = unit * (0.58f + ripplePhase * 0.24f)
        val ry = unit * (0.14f + ripplePhase * 0.06f)
        canvas.drawOval(cx - rx, cy - ry, cx + rx, cy + ry, stroke)

        // Central golden sandy beach cay inside the lagoon
        val sandColor = ColorMath.shadeSurface(warmSand, atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.22f, +0.04f)
        paint.color = sandColor
        canvas.drawOval(cx - unit * 0.54f, cy - unit * 0.14f, cx + unit * 0.54f, cy + unit * 0.13f, paint)

        // Iconic rounded layered paper-cut tropical hills on the central islet
        val hillBack = ColorMath.shadeSurface(lushEmerald, atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.18f, -0.04f)
        val hillFront = ColorMath.shadeSurface(lushLime, atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.24f, +0.05f)

        canvas.save()
        canvas.clipRect(cx - unit * 0.6f, cy - unit * 0.65f, cx + unit * 0.6f, cy + unit * 0.03f)
        paint.color = hillBack
        canvas.drawCircle(cx + unit * 0.12f, cy + unit * 0.06f, unit * 0.34f, paint)
        paint.color = hillFront
        canvas.drawCircle(cx - unit * 0.12f, cy + unit * 0.08f, unit * 0.38f, paint)
        canvas.restore()

        // Twin curved tropical palm trees arching over the lagoon
        drawTropicalPalm(canvas, cx - unit * 0.34f, cy - unit * 0.01f, unit * 0.44f, -1f, lushLime, lushEmerald, atmo, timeSec)
        drawTropicalPalm(canvas, cx + unit * 0.32f, cy - unit * 0.01f, unit * 0.38f, +1f, lushLime, lushEmerald, atmo, timeSec)

        // Bioluminescent lagoon sparkles at night!
        if (config.particlesEnabled && atmo.nightFactor > 0.2f) {
            val bioColor = atmo.tintParticle(0xFF18FFFF.toInt())
            for (i in 0 until 8) {
                val angle = i * 0.78f + timeSec * 0.4f
                val bx = cx + kotlin.math.cos(angle) * unit * 0.66f
                val by = cy + sin(angle) * unit * 0.15f
                val pulse = 0.45f + 0.55f * sin(timeSec * 2.5f + i * 1.4f)
                DrawingPrimitives.drawGlowingPoint(canvas, bx, by, unit * 0.014f, bioColor, atmo.nightFactor * pulse)
            }
        }
    }

    private fun drawTropicalPalm(
        canvas: Canvas,
        baseX: Float,
        baseY: Float,
        height: Float,
        lean: Float,
        litGreen: Int,
        darkGreen: Int,
        atmo: AtmosphereState,
        timeSec: Float
    ) {
        val sway = sin(timeSec * 1.5f + lean) * height * 0.035f
        val crownX = baseX + lean * height * 0.24f + sway
        val crownY = baseY - height

        stroke.color = ColorMath.shadeSurface(0xFF795548.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint)
        stroke.strokeWidth = height * 0.08f
        canvas.drawLine(baseX, baseY, crownX, crownY, stroke)

        val fLit = ColorMath.shadeSurface(litGreen, atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.24f, +0.06f)
        val fShade = ColorMath.shadeSurface(darkGreen, atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.18f, -0.06f)
        val r = height * 0.36f

        DrawingPrimitives.drawTriangle(canvas, crownX, crownY, crownX - r * 0.65f, crownY - r * 0.16f, crownX - r, crownY + r * 0.30f, fLit)
        DrawingPrimitives.drawTriangle(canvas, crownX, crownY, crownX - r * 0.32f, crownY - r * 0.40f, crownX - r * 0.78f, crownY - r * 0.04f, fLit)
        DrawingPrimitives.drawTriangle(canvas, crownX, crownY, crownX + r * 0.65f, crownY - r * 0.16f, crownX + r, crownY + r * 0.30f, fShade)
        DrawingPrimitives.drawTriangle(canvas, crownX, crownY, crownX + r * 0.32f, crownY - r * 0.40f, crownX + r * 0.78f, crownY - r * 0.04f, fShade)
    }
}
