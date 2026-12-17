package org.foss.materialworlds.render.worlds

import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import org.foss.materialworlds.model.PalettePreset
import org.foss.materialworlds.model.WallpaperConfig
import org.foss.materialworlds.render.AtmosphereState
import org.foss.materialworlds.render.ColorMath
import org.foss.materialworlds.render.DrawingPrimitives
import kotlin.math.sin

object PineHavenWorld : IslandWorldDrawer {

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
        val rockColor = atmo.tintIsland(0xFF546E7A.toInt(), 0.55f)
        val grassColor = atmo.tintIsland(0xFF2ECC71.toInt(), 1.0f)
        val hillColor = atmo.tintIsland(0xFF27AE60.toInt(), 1.0f)
        val pineDark = atmo.tintIsland(0xFF1B7943.toInt(), 1.0f)
        val pineBright = atmo.tintIsland(0xFF259B56.toInt(), 1.0f)

        // Orbiting mini satellite islands
        val satBob1 = sin(timeSec * 1.5f + 1.1f) * unit * 0.03f
        val satBob2 = sin(timeSec * 1.3f + 3.4f) * unit * 0.035f
        DrawingPrimitives.drawSatelliteRock(
            canvas, cx - unit * 1.18f, cy + unit * 0.22f + satBob1,
            unit * 0.17f, rockColor, grassColor, atmo
        )
        DrawingPrimitives.drawSatelliteRock(
            canvas, cx + unit * 1.14f, cy - unit * 0.14f + satBob2,
            unit * 0.13f, rockColor, grassColor, atmo
        )

        // Main faceted spire & grass plateau
        DrawingPrimitives.drawFacetedSpireBase(
            canvas = canvas,
            cx = cx,
            topY = cy,
            halfWidth = unit * 0.96f,
            depthHeight = unit * 1.18f,
            rockBaseColor = rockColor,
            atmo = atmo
        )
        DrawingPrimitives.drawTerrainPlateau(
            canvas = canvas,
            cx = cx,
            topY = cy,
            halfWidth = unit * 0.96f,
            plateauDepth = unit * 0.30f,
            thickness = unit * 0.09f,
            topColor = grassColor,
            atmo = atmo
        )

        // Upper back grassy hill terrace
        DrawingPrimitives.drawTerrainPlateau(
            canvas = canvas,
            cx = cx - unit * 0.18f,
            topY = cy - unit * 0.13f,
            halfWidth = unit * 0.52f,
            plateauDepth = unit * 0.16f,
            thickness = unit * 0.07f,
            topColor = hillColor,
            atmo = atmo
        )

        // Stream on plateau + waterfall cascading off front-left cliff edge
        val waterTop = ColorMath.shadeSurface(atmo.tintWater(0xFF29B6F6.toInt()), atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.2f, +0.08f)
        val waterDeep = ColorMath.shadeSurface(atmo.tintWater(0xFF0288D1.toInt()), atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.2f, -0.04f)
        val fallX = cx - unit * 0.34f
        val fallTopY = cy + unit * 0.17f
        val fallHeight = unit * 0.82f

        DrawingPrimitives.drawQuad(
            canvas,
            cx - unit * 0.14f, cy - unit * 0.03f,
            cx - unit * 0.02f, cy - unit * 0.01f,
            fallX + unit * 0.09f, fallTopY,
            fallX - unit * 0.06f, fallTopY - unit * 0.02f,
            waterTop
        )

        paint.shader = LinearGradient(
            fallX, fallTopY, fallX, fallTopY + fallHeight,
            intArrayOf(
                waterTop,
                ColorMath.withAlpha(waterDeep, 0.75f),
                ColorMath.withAlpha(0xFFE1F5FE.toInt(), 0f)
            ),
            floatArrayOf(0f, 0.65f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(fallX - unit * 0.055f, fallTopY, fallX + unit * 0.075f, fallTopY + fallHeight, paint)
        paint.shader = null

        // Waterfall foam mist puffs
        val mistPulse = 0.75f + 0.25f * sin(timeSec * 3.2f)
        paint.color = ColorMath.withAlpha(0xFFE1F5FE.toInt(), 0.55f * mistPulse)
        canvas.drawCircle(fallX - unit * 0.02f, fallTopY + fallHeight * 0.65f, unit * 0.07f * mistPulse, paint)
        canvas.drawCircle(fallX + unit * 0.05f, fallTopY + fallHeight * 0.72f, unit * 0.055f, paint)

        // Layered pine forest cluster
        DrawingPrimitives.drawLayeredPine(canvas, cx - unit * 0.48f, cy - unit * 0.14f, unit * 0.58f, unit * 0.34f, pineDark, atmo)
        DrawingPrimitives.drawLayeredPine(canvas, cx - unit * 0.22f, cy - unit * 0.18f, unit * 0.72f, unit * 0.40f, pineBright, atmo)
        DrawingPrimitives.drawLayeredPine(canvas, cx + unit * 0.04f, cy - unit * 0.15f, unit * 0.52f, unit * 0.30f, pineDark, atmo)
        DrawingPrimitives.drawLayeredPine(canvas, cx - unit * 0.66f, cy - unit * 0.01f, unit * 0.44f, unit * 0.26f, pineBright, atmo)
        DrawingPrimitives.drawLayeredPine(canvas, cx + unit * 0.58f, cy - unit * 0.02f, unit * 0.48f, unit * 0.28f, pineDark, atmo)

        // Cozy minimalist A-frame cabin on right terrace
        val cabX = cx + unit * 0.30f
        val cabY = cy + unit * 0.04f
        val cabW = unit * 0.22f
        val cabH = unit * 0.24f

        val wallLeft = ColorMath.shadeSurface(0xFFD7CCC8.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.22f, +0.04f)
        val wallRight = ColorMath.shadeSurface(0xFFA1887F.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.18f, -0.10f)
        val roofLeft = ColorMath.shadeSurface(0xFFC62828.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.22f, +0.05f)
        val roofRight = ColorMath.shadeSurface(0xFF8E0000.toInt(), atmo.ambientLight, atmo.lightTint, atmo.shadowTint, 0.16f, -0.10f)

        // Cabin walls
        canvas.drawRect(cabX - cabW * 0.5f, cabY - cabH * 0.55f, cabX, cabY, paint.apply { color = wallLeft })
        canvas.drawRect(cabX, cabY - cabH * 0.55f, cabX + cabW * 0.5f, cabY, paint.apply { color = wallRight })

        // Pitched roof
        DrawingPrimitives.drawTriangle(
            canvas,
            cabX - cabW * 0.64f, cabY - cabH * 0.52f,
            cabX, cabY - cabH * 1.12f,
            cabX, cabY - cabH * 0.52f,
            roofLeft
        )
        DrawingPrimitives.drawTriangle(
            canvas,
            cabX, cabY - cabH * 0.52f,
            cabX, cabY - cabH * 1.12f,
            cabX + cabW * 0.64f, cabY - cabH * 0.52f,
            roofRight
        )

        // Cabin window (lights up warmly at sunset & night!)
        val windowGlow = (atmo.nightFactor + atmo.sunsetFactor * 0.65f).coerceIn(0f, 1f)
        val winColor = ColorMath.lerpColor(0xFF37474F.toInt(), 0xFFFFD54F.toInt(), windowGlow)
        paint.color = winColor
        val winHalf = cabW * 0.14f
        val winCy = cabY - cabH * 0.28f
        canvas.drawRect(cabX - cabW * 0.25f - winHalf, winCy - winHalf, cabX - cabW * 0.25f + winHalf, winCy + winHalf, paint)
        if (windowGlow > 0.25f) {
            DrawingPrimitives.drawGlowingPoint(canvas, cabX - cabW * 0.25f, winCy, unit * 0.025f, 0xFFFFCA28.toInt(), windowGlow * 0.7f)
        }

        // Fireflies at night
        if (config.particlesEnabled && atmo.nightFactor > 0.25f) {
            for (i in 0 until 7) {
                val angle = timeSec * (0.7f + i * 0.12f) + i * 2.1f
                val fx = cx + sin(angle) * unit * (0.25f + (i % 3) * 0.24f)
                val fy = cy - unit * (0.12f + (i % 4) * 0.14f) + sin(timeSec * 1.9f + i) * unit * 0.04f
                val blink = (0.4f + 0.6f * sin(timeSec * 2.6f + i * 1.7f)).coerceIn(0f, 1f)
                DrawingPrimitives.drawGlowingPoint(
                    canvas, fx, fy, unit * 0.016f, atmo.tintParticle(0xFFCCFF90.toInt()), atmo.nightFactor * blink
                )
            }
        }
    }
}
