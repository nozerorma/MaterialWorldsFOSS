package org.foss.materialworlds.render

import android.graphics.Color
import androidx.core.graphics.ColorUtils
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

object ColorMath {

    private val hsl1 = ThreadLocal.withInitial { FloatArray(3) }
    private val hsl2 = ThreadLocal.withInitial { FloatArray(3) }

    fun lerpColor(c1: Int, c2: Int, t: Float): Int {
        val clamped = t.coerceIn(0f, 1f)
        return ColorUtils.blendARGB(c1, c2, clamped)
    }

    fun withAlpha(color: Int, alphaFraction: Float): Int {
        val a = (alphaFraction.coerceIn(0f, 1f) * 255f).toInt()
        return ColorUtils.setAlphaComponent(color, a)
    }

    fun adjustSaturation(color: Int, factor: Float): Int {
        if (abs(factor - 1f) < 0.01f) return color
        val hsl = hsl1.get() ?: FloatArray(3)
        ColorUtils.colorToHSL(color, hsl)
        hsl[1] = (hsl[1] * factor).coerceIn(0f, 1f)
        val alpha = Color.alpha(color)
        return ColorUtils.setAlphaComponent(ColorUtils.HSLToColor(hsl), alpha)
    }

    fun shiftLightness(color: Int, delta: Float): Int {
        val hsl = hsl1.get() ?: FloatArray(3)
        ColorUtils.colorToHSL(color, hsl)
        hsl[2] = (hsl[2] + delta).coerceIn(0f, 1f)
        val alpha = Color.alpha(color)
        return ColorUtils.setAlphaComponent(ColorUtils.HSLToColor(hsl), alpha)
    }

    fun harmonizeHue(baseColor: Int, targetSeed: Int, strength: Float): Int {
        if (strength <= 0.001f) return baseColor
        val baseHsl = hsl1.get() ?: FloatArray(3)
        val seedHsl = hsl2.get() ?: FloatArray(3)
        ColorUtils.colorToHSL(baseColor, baseHsl)
        ColorUtils.colorToHSL(targetSeed, seedHsl)

        var diff = seedHsl[0] - baseHsl[0]
        if (diff > 180f) diff -= 360f
        if (diff < -180f) diff += 360f

        baseHsl[0] = (baseHsl[0] + diff * strength.coerceIn(0f, 1f) + 360f) % 360f
        baseHsl[1] = min(1f, max(baseHsl[1], seedHsl[1] * 0.55f * strength + baseHsl[1] * (1f - 0.3f * strength)))
        val alpha = Color.alpha(baseColor)
        return ColorUtils.setAlphaComponent(ColorUtils.HSLToColor(baseHsl), alpha)
    }

    fun shadeSurface(
        baseColor: Int,
        ambient: Float,
        lightTint: Int,
        shadowTint: Int,
        tintStrength: Float = 0.24f,
        facetLightBias: Float = 0f
    ): Int {
        val adjusted = if (facetLightBias != 0f) {
            shiftLightness(baseColor, facetLightBias)
        } else {
            baseColor
        }
        val sunTinted = lerpColor(adjusted, lightTint, tintStrength * ambient)
        return lerpColor(shadowTint, sunTinted, ambient.coerceIn(0.24f, 1f))
    }
}
