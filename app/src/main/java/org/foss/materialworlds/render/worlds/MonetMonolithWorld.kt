package org.foss.materialworlds.render.worlds

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import org.foss.materialworlds.model.WallpaperConfig
import org.foss.materialworlds.render.AtmosphereState
import org.foss.materialworlds.render.ColorMath
import org.foss.materialworlds.render.DrawingPrimitives
import kotlin.math.cos
import kotlin.math.sin

object MonetMonolithWorld : IslandWorldDrawer {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }

    override fun draw(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        unit: Float,
        atmo: AtmosphereState,
        config: WallpaperConfig,
        timeSec: Float
    ) {
        val primary = ColorMath.adjustSaturation(atmo.accentColor, 1.25f)
        val secondary = ColorMath.adjustSaturation(atmo.secondaryAccent, 1.25f)
        val ruinStone = ColorMath.harmonizeHue(0xFF37474F.toInt(), primary, 0.45f)
        val terraceColor = ColorMath.harmonizeHue(0xFF455A64.toInt(), secondary, 0.55f)

        // 3 levitating crystal shards orbiting the island
        for (s in 0..2) {
            val angle = timeSec * 0.55f + s * 2.09f
            val sx = cx + cos(angle) * unit * 1.15f
            val sy = cy - unit * 0.16f + sin(angle * 1.5f) * unit * 0.16f
            DrawingPrimitives.drawSatelliteRock(canvas, sx, sy, unit * 0.12f, primary, secondary, atmo)
        }

        // Ancient harmonized spire & stepped ruin sanctuary
        DrawingPrimitives.drawFacetedSpireBase(canvas, cx, cy, unit * 0.94f, unit * 1.20f, ruinStone, atmo)
        DrawingPrimitives.drawTerrainPlateau(canvas, cx, cy, unit * 0.94f, unit * 0.28f, unit * 0.09f, terraceColor, atmo)
        DrawingPrimitives.drawTerrainPlateau(canvas, cx, cy - unit * 0.10f, unit * 0.54f, unit * 0.16f, unit * 0.07f, ColorMath.shiftLightness(terraceColor, 0.06f), atmo)

        // Broken minimalist ruin pillars flanking the monolith
        val pillarLit = ColorMath.shadeSurface(0xFFCFD8DC.toInt(), atmo.ambientLight, primary, atmo.shadowTint, 0.28f, +0.04f)
        val pillarShade = ColorMath.shadeSurface(0xFF90A4AE.toInt(), atmo.ambientLight, primary, atmo.shadowTint, 0.20f, -0.08f)
        val pillarOffsets = floatArrayOf(-0.46f, -0.26f, 0.28f, 0.48f)
        val pillarHeights = floatArrayOf(0.32f, 0.22f, 0.26f, 0.36f)
        for (i in pillarOffsets.indices) {
            val px = cx + unit * pillarOffsets[i]
            val py = cy - unit * 0.08f
            val ph = unit * pillarHeights[i]
            val pw = unit * 0.048f
            paint.color = pillarLit
            canvas.drawRect(px - pw, py - ph, px, py, paint)
            paint.color = pillarShade
            canvas.drawRect(px, py - ph, px + pw, py, paint)
        }

        // Levitating Monet Crystal Monolith centerpiece
        val hoverY = cy - unit * 0.54f + sin(timeSec * 1.8f) * unit * 0.045f
        val monoHalfW = unit * 0.20f
        val monoHalfH = unit * 0.36f

        // Radial Monet energy aura behind monolith
        val auraRadius = unit * 0.62f
        paint.shader = RadialGradient(
            cx, hoverY, auraRadius,
            intArrayOf(
                ColorMath.withAlpha(primary, 0.50f),
                ColorMath.withAlpha(secondary, 0.18f),
                ColorMath.withAlpha(secondary, 0f)
            ),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(cx, hoverY, auraRadius, paint)
        paint.shader = null

        // Tilted orbital energy ring
        ringPaint.color = ColorMath.withAlpha(ColorMath.shiftLightness(secondary, 0.22f), 0.65f)
        ringPaint.strokeWidth = unit * 0.018f
        canvas.save()
        canvas.rotate(-14f, cx, hoverY)
        canvas.drawOval(cx - unit * 0.46f, hoverY - unit * 0.10f, cx + unit * 0.46f, hoverY + unit * 0.10f, ringPaint)
        canvas.restore()

        // 4 crisp diamond crystal facets
        val topLeft = ColorMath.shiftLightness(primary, +0.20f)
        val topRight = ColorMath.shiftLightness(primary, +0.02f)
        val botLeft = ColorMath.shiftLightness(secondary, +0.05f)
        val botRight = ColorMath.shiftLightness(secondary, -0.14f)

        DrawingPrimitives.drawTriangle(canvas, cx - monoHalfW, hoverY, cx, hoverY - monoHalfH, cx, hoverY + unit * 0.03f, topLeft)
        DrawingPrimitives.drawTriangle(canvas, cx, hoverY + unit * 0.03f, cx, hoverY - monoHalfH, cx + monoHalfW, hoverY, topRight)
        DrawingPrimitives.drawTriangle(canvas, cx - monoHalfW, hoverY, cx, hoverY + unit * 0.03f, cx, hoverY + monoHalfH, botLeft)
        DrawingPrimitives.drawTriangle(canvas, cx, hoverY + unit * 0.03f, cx + monoHalfW, hoverY, cx, hoverY + monoHalfH, botRight)

        // Ascending Monet energy motes
        if (config.particlesEnabled) {
            for (i in 0 until 9) {
                val p = ((timeSec * 0.26f + i * 0.14f) % 1f)
                val mx = cx + sin(p * 6f + i * 1.7f) * unit * 0.36f
                val my = cy - unit * 0.12f - p * unit * 0.92f
                DrawingPrimitives.drawGlowingPoint(
                    canvas, mx, my, unit * 0.016f, topLeft, (1f - p) * 0.85f
                )
            }
        }
    }
}
