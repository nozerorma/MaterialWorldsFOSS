package org.foss.materialworlds.render.worlds

import android.graphics.Canvas
import android.graphics.Paint
import org.foss.materialworlds.model.WallpaperConfig
import org.foss.materialworlds.render.AtmosphereState
import org.foss.materialworlds.render.ColorMath
import org.foss.materialworlds.render.DrawingPrimitives
import kotlin.math.sin

object SkylineCitadelWorld : IslandWorldDrawer {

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
        val slateBase = atmo.tintIsland(0xFF455A64.toInt(), 0.55f)
        val plazaDeck = atmo.tintIsland(0xFF607D8B.toInt(), 0.50f)
        val parkGreen = atmo.tintIsland(0xFF26A69A.toInt(), 0.75f)

        // Floating transit drone / mini-plaza satellite pods
        val bob = sin(timeSec * 1.5f) * unit * 0.025f
        DrawingPrimitives.drawSatelliteRock(canvas, cx - unit * 1.14f, cy + unit * 0.08f + bob, unit * 0.14f, slateBase, parkGreen, atmo)
        DrawingPrimitives.drawSatelliteRock(canvas, cx + unit * 1.14f, cy - unit * 0.04f - bob, unit * 0.13f, slateBase, plazaDeck, atmo)

        // Faceted architectural base & plaza plateau
        DrawingPrimitives.drawFacetedSpireBase(canvas, cx, cy, unit * 0.96f, unit * 1.16f, slateBase, atmo)
        DrawingPrimitives.drawTerrainPlateau(canvas, cx, cy, unit * 0.96f, unit * 0.28f, unit * 0.09f, plazaDeck, atmo)

        // Green park strip in foreground of the skyline
        DrawingPrimitives.drawQuad(
            canvas,
            cx - unit * 0.55f, cy + unit * 0.07f,
            cx + unit * 0.52f, cy + unit * 0.05f,
            cx + unit * 0.30f, cy + unit * 0.19f,
            cx - unit * 0.32f, cy + unit * 0.19f,
            ColorMath.shadeSurface(parkGreen, atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.22f, +0.04f)
        )

        val windowGlow = (atmo.nightFactor + atmo.sunsetFactor * 0.65f).coerceIn(0f, 1f)
        val warmWindow = if (config.monetGlowsAndParticles) {
            ColorMath.lerpColor(0xFFFFE082.toInt(), ColorMath.shiftLightness(atmo.accentColor, 0.24f), 0.50f)
        } else {
            0xFFFFE082.toInt()
        }
        val altWindow = ColorMath.shiftLightness(atmo.secondaryAccent, 0.24f)

        // Back-row towers
        drawIsometricTower(canvas, cx - unit * 0.36f, cy - unit * 0.02f, unit * 0.22f, unit * 0.54f, 0xFF78909C.toInt(), warmWindow, windowGlow, 3, atmo)
        drawIsometricTower(canvas, cx + unit * 0.34f, cy - unit * 0.01f, unit * 0.24f, unit * 0.60f, 0xFF78909C.toInt(), altWindow, windowGlow, 7, atmo)

        // Centerpiece tall stepped spire skyscraper
        drawIsometricTower(canvas, cx - unit * 0.02f, cy + unit * 0.03f, unit * 0.28f, unit * 0.82f, 0xFF90A4AE.toInt(), warmWindow, windowGlow, 11, atmo)
        // Upper setback crown + antenna spire
        val spireTopY = cy + unit * 0.03f - unit * 0.82f
        drawIsometricTower(canvas, cx - unit * 0.02f, spireTopY + unit * 0.02f, unit * 0.16f, unit * 0.16f, 0xFFB0BEC5.toInt(), altWindow, windowGlow, 19, atmo)

        val antennaBaseY = spireTopY - unit * 0.14f
        val antennaTipY = antennaBaseY - unit * 0.18f
        paint.color = ColorMath.shadeSurface(0xFFCFD8DC.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint)
        canvas.drawRect(cx - unit * 0.02f - unit * 0.008f, antennaTipY, cx - unit * 0.02f + unit * 0.008f, antennaBaseY, paint)

        // Blinking aviation beacon on top of spire!
        val beaconBlink = 0.45f + 0.55f * sin(timeSec * 3.4f)
        val beaconColor = atmo.tintParticle(0xFFFF5252.toInt())
        DrawingPrimitives.drawGlowingPoint(
            canvas, cx - unit * 0.02f, antennaTipY, unit * 0.018f, beaconColor, (0.4f + 0.6f * windowGlow) * beaconBlink
        )

        // Mid-height flanking buildings
        drawIsometricTower(canvas, cx - unit * 0.56f, cy + unit * 0.04f, unit * 0.18f, unit * 0.34f, 0xFF607D8B.toInt(), altWindow, windowGlow, 23, atmo)
        drawIsometricTower(canvas, cx + unit * 0.56f, cy + unit * 0.05f, unit * 0.18f, unit * 0.38f, 0xFF546E7A.toInt(), warmWindow, windowGlow, 29, atmo)
    }

    private fun drawIsometricTower(
        canvas: Canvas,
        x: Float,
        baseY: Float,
        width: Float,
        height: Float,
        wallBase: Int,
        litWindowColor: Int,
        windowGlow: Float,
        seed: Int,
        atmo: AtmosphereState
    ) {
        val hw = width * 0.5f
        val skew = width * 0.16f
        val topY = baseY - height

        val leftWall = ColorMath.shadeSurface(wallBase, atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.24f, +0.07f)
        val rightWall = ColorMath.shadeSurface(wallBase, atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.16f, -0.10f)
        val roofCap = ColorMath.shadeSurface(wallBase, atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.26f, +0.13f)

        // Left sunlit wall, right shaded wall, diamond flat roof
        DrawingPrimitives.drawQuad(canvas, x - hw, baseY - skew, x - hw, topY - skew, x, topY, x, baseY, leftWall)
        DrawingPrimitives.drawQuad(canvas, x, baseY, x, topY, x + hw, topY - skew, x + hw, baseY - skew, rightWall)
        DrawingPrimitives.drawQuad(canvas, x - hw, topY - skew, x, topY - skew * 2f, x + hw, topY - skew, x, topY, roofCap)

        // Micro-grid architectural windows on left & right facades
        val rows = (height / (width * 0.22f)).toInt().coerceIn(2, 8)
        val darkPane = ColorMath.shiftLightness(rightWall, -0.10f)
        for (r in 0 until rows) {
            val wy = topY + height * ((r + 0.8f) / (rows + 0.8f))
            for (c in 0..1) {
                val isLit = ((r * 7 + c * 13 + seed) % 5) != 0
                val paneColor = if (isLit && windowGlow > 0.15f) {
                    ColorMath.lerpColor(darkPane, litWindowColor, windowGlow)
                } else {
                    darkPane
                }
                paint.color = paneColor
                val wxLeft = x - hw * (0.76f - c * 0.42f)
                val wyLeft = wy - skew * (0.76f - c * 0.42f)
                canvas.drawRect(wxLeft, wyLeft, wxLeft + hw * 0.20f, wyLeft + width * 0.08f, paint)
            }
        }
    }
}
