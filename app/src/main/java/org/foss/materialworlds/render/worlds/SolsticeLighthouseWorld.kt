package org.foss.materialworlds.render.worlds

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import org.foss.materialworlds.model.WallpaperConfig
import org.foss.materialworlds.render.AtmosphereState
import org.foss.materialworlds.render.ColorMath
import org.foss.materialworlds.render.DrawingPrimitives
import kotlin.math.cos
import kotlin.math.sin

object SolsticeLighthouseWorld : IslandWorldDrawer {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val beamPath = Path()

    override fun draw(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        unit: Float,
        atmo: AtmosphereState,
        config: WallpaperConfig,
        timeSec: Float
    ) {
        val coastalRock = atmo.tintIsland(0xFF607D8B.toInt(), 0.45f)
        val coveSea = atmo.tintWater(0xFF00ACC1.toInt())
        val cliffGrass = atmo.tintIsland(0xFF43A047.toInt(), 0.85f)

        // Main spire & turquoise floating sea-cove plateau
        DrawingPrimitives.drawFacetedSpireBase(canvas, cx, cy, unit * 0.96f, unit * 1.15f, coastalRock, atmo)
        DrawingPrimitives.drawTerrainPlateau(canvas, cx, cy, unit * 0.96f, unit * 0.29f, unit * 0.09f, coveSea, atmo)

        // Elevated grassy cliff headland on left half of plateau
        val cliffX = cx - unit * 0.28f
        val cliffY = cy - unit * 0.11f
        DrawingPrimitives.drawFacetedSpireBase(canvas, cliffX, cliffY + unit * 0.08f, unit * 0.50f, unit * 0.22f, coastalRock, atmo)
        DrawingPrimitives.drawTerrainPlateau(canvas, cliffX, cliffY, unit * 0.52f, unit * 0.18f, unit * 0.08f, cliffGrass, atmo)

        // Minimalist sailboat floating gently on the right cove water
        val boatBob = sin(timeSec * 2.0f) * unit * 0.015f
        val boatX = cx + unit * 0.36f
        val boatY = cy + unit * 0.03f + boatBob
        val hullColor = ColorMath.shadeSurface(0xFF5D4037.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint)
        val sailLit = ColorMath.shadeSurface(0xFFFFFBF0.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.25f, +0.05f)
        val sailShade = ColorMath.shadeSurface(0xFFE0E0E0.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.20f, -0.06f)

        DrawingPrimitives.drawQuad(
            canvas,
            boatX - unit * 0.13f, boatY - unit * 0.03f,
            boatX + unit * 0.13f, boatY - unit * 0.03f,
            boatX + unit * 0.08f, boatY + unit * 0.03f,
            boatX - unit * 0.08f, boatY + unit * 0.03f,
            hullColor
        )
        DrawingPrimitives.drawTriangle(canvas, boatX - unit * 0.10f, boatY - unit * 0.04f, boatX, boatY - unit * 0.25f, boatX, boatY - unit * 0.04f, sailLit)
        DrawingPrimitives.drawTriangle(canvas, boatX + unit * 0.01f, boatY - unit * 0.04f, boatX + unit * 0.01f, boatY - unit * 0.21f, boatX + unit * 0.10f, boatY - unit * 0.04f, sailShade)

        // Minimalist striped lighthouse tower on the cliff
        val lhX = cliffX - unit * 0.04f
        val lhBaseY = cliffY - unit * 0.02f
        val lhH = unit * 0.72f
        val baseHalfW = unit * 0.13f
        val topHalfW = unit * 0.085f

        val whiteLit = ColorMath.shadeSurface(0xFFFAFAFA.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.22f, +0.04f)
        val whiteShade = ColorMath.shadeSurface(0xFFCFD8DC.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.16f, -0.08f)
        val redLit = ColorMath.shadeSurface(0xFFE53935.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.22f, +0.04f)
        val redShade = ColorMath.shadeSurface(0xFFB71C1C.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.16f, -0.08f)

        // 4 alternating tapered stripes
        for (band in 0..3) {
            val t0 = band / 4f
            val t1 = (band + 1) / 4f
            val y0 = lhBaseY - lhH * t0
            val y1 = lhBaseY - lhH * t1
            val w0 = baseHalfW + (topHalfW - baseHalfW) * t0
            val w1 = baseHalfW + (topHalfW - baseHalfW) * t1
            val isRed = band % 2 == 1

            DrawingPrimitives.drawQuad(canvas, lhX - w0, y0, lhX - w1, y1, lhX, y1, lhX, y0, if (isRed) redLit else whiteLit)
            DrawingPrimitives.drawQuad(canvas, lhX, y0, lhX, y1, lhX + w1, y1, lhX + w0, y0, if (isRed) redShade else whiteShade)
        }

        // Gallery deck & lantern room
        val lanternY = lhBaseY - lhH
        paint.color = ColorMath.shadeSurface(0xFF37474F.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint)
        canvas.drawRect(lhX - topHalfW * 1.28f, lanternY - unit * 0.03f, lhX + topHalfW * 1.28f, lanternY, paint)

        val beaconStrength = (atmo.nightFactor + atmo.sunsetFactor * 0.7f).coerceIn(0f, 1f)
        val glassColor = ColorMath.lerpColor(0xFFB0BEC5.toInt(), 0xFFFFF176.toInt(), beaconStrength)
        paint.color = glassColor
        val lampTopY = lanternY - unit * 0.13f
        canvas.drawRect(lhX - topHalfW * 0.85f, lampTopY, lhX + topHalfW * 0.85f, lanternY - unit * 0.03f, paint)

        // Conical red cap
        DrawingPrimitives.drawTriangle(canvas, lhX - topHalfW * 1.2f, lampTopY, lhX, lampTopY - unit * 0.10f, lhX, lampTopY, redLit)
        DrawingPrimitives.drawTriangle(canvas, lhX, lampTopY, lhX, lampTopY - unit * 0.10f, lhX + topHalfW * 1.2f, lampTopY, redShade)

        // Rotating volumetric lighthouse light beam at dusk/night!
        if (beaconStrength > 0.12f) {
            val lampCenterY = (lampTopY + lanternY) * 0.5f
            val sweep = cos(timeSec * 0.75f) // -1..+1 horizontal sweep
            val beamLen = unit * 1.85f * (0.45f + 0.55f * kotlin.math.abs(sweep))
            val dir = if (sweep >= 0f) 1f else -1f
            val endX = lhX + dir * beamLen
            val spreadY = unit * 0.28f

            val beamTint = atmo.tintParticle(0xFFFFF59D.toInt())
            // Two layered translucent cones (zero LinearGradient/Path allocations per frame)
            paint.color = ColorMath.withAlpha(beamTint, 0.22f * beaconStrength)
            beamPath.reset()
            beamPath.moveTo(lhX, lampCenterY)
            beamPath.lineTo(endX, lampCenterY - spreadY)
            beamPath.lineTo(endX, lampCenterY + spreadY * 0.65f)
            beamPath.close()
            canvas.drawPath(beamPath, paint)

            val midX = lhX + dir * (beamLen * 0.55f)
            paint.color = ColorMath.withAlpha(beamTint, 0.34f * beaconStrength)
            beamPath.reset()
            beamPath.moveTo(lhX, lampCenterY)
            beamPath.lineTo(midX, lampCenterY - spreadY * 0.55f)
            beamPath.lineTo(midX, lampCenterY + spreadY * 0.36f)
            beamPath.close()
            canvas.drawPath(beamPath, paint)

            DrawingPrimitives.drawGlowingPoint(canvas, lhX, lampCenterY, unit * 0.04f, 0xFFFFF59D.toInt(), beaconStrength)
        }
    }
}
