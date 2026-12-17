package org.foss.materialworlds.render

import kotlin.math.min

/**
 * Computes aspect-ratio adaptive coordinates and scale factors so scenes frame
 * cleanly across 1:1 (Q25 / cover screens), 3:2 (KEY2), 16:9 classic, 20:9+ modern
 * slabs, 4:3 tablets, and horizontal landscape orientations without clipping.
 */
data class ViewportMetrics(
    val width: Float,
    val height: Float,
    val aspect: Float,
    val islandCenterX: Float,
    val islandCenterY: Float,
    val islandUnit: Float,
    val horizonGlowY: Float,
    val skyStarLimitY: Float,
    val auroraBaseY: Float,
    val auroraCurtainHeight: Float,
    val orbBaseY: Float,
    val orbArcAmplitudeY: Float,
    val orbHorizontalMargin: Float,
    val backCloudMinY: Float,
    val backCloudSpanY: Float,
    val foreCloudBaseY: Float,
    val parallaxMaxShift: Float
)

object ViewportLayout {

    fun compute(
        width: Int,
        height: Int,
        userScale: Float,
        userVerticalBias: Float
    ): ViewportMetrics {
        val w = width.toFloat().coerceAtLeast(1f)
        val h = height.toFloat().coerceAtLeast(1f)
        val aspect = w / h // ~0.45 on 20:9 portrait, 0.67 on 3:2, 1.0 on 1:1, 1.78 on 16:9 landscape

        // Horizontal clearance needs ~2.75 * unit (for satellite rocks & parallax);
        // Vertical clearance needs ~2.70 * unit (for upper peaks/smoke + lower spire tip + sky header).
        val maxUnitByWidth = w / 2.80f
        val maxUnitByHeight = h / 2.85f
        val baseUnit = min(maxUnitByWidth, maxUnitByHeight)

        // Slight visual presence boost on tall narrow portrait slabs vs square/landscape
        val aspectPresence = when {
            aspect < 0.60f -> 0.86f   // 20:9 - 18:9 tall slabs
            aspect < 0.80f -> 0.84f   // 16:9 & 3:2 portrait (KEY2)
            aspect <= 1.15f -> 0.78f  // 1:1 square (Q25)
            else -> 0.76f             // Landscape / tablets
        }

        val unit = baseUnit * aspectPresence * userScale.coerceIn(0.60f, 1.40f)

        // On square (1:1) and landscape screens, place plateau slightly above geometric center
        // so the deep lower rock spire doesn't touch the bottom dock while leaving sky headroom.
        val defaultCenterYFrac = when {
            aspect < 0.60f -> 0.53f
            aspect < 0.80f -> 0.52f
            aspect <= 1.15f -> 0.50f
            else -> 0.49f
        }
        val clampedCenterY = (h * (defaultCenterYFrac + userVerticalBias))
            .coerceIn(unit * 1.08f, h - unit * 1.32f)

        // Adapt upper sky features (aurora, sun/moon arc, clouds) to available headroom above island
        val headroom = clampedCenterY.coerceAtLeast(h * 0.25f)

        val auroraBaseY = (headroom * 0.44f).coerceIn(h * 0.14f, h * 0.28f)
        val auroraCurtainHeight = (headroom * 0.36f).coerceIn(h * 0.12f, h * 0.22f)

        val orbBaseY = (headroom * 0.66f).coerceIn(h * 0.22f, h * 0.40f)
        val orbArcAmplitudeY = (headroom * 0.36f).coerceIn(h * 0.11f, h * 0.21f)
        val orbHorizontalMargin = if (aspect >= 0.95f) 0.16f else 0.20f

        return ViewportMetrics(
            width = w,
            height = h,
            aspect = aspect,
            islandCenterX = w * 0.5f,
            islandCenterY = clampedCenterY,
            islandUnit = unit,
            horizonGlowY = clampedCenterY + unit * 0.38f,
            skyStarLimitY = (clampedCenterY + unit * 0.65f).coerceAtMost(h * 0.86f),
            auroraBaseY = auroraBaseY,
            auroraCurtainHeight = auroraCurtainHeight,
            orbBaseY = orbBaseY,
            orbArcAmplitudeY = orbArcAmplitudeY,
            orbHorizontalMargin = orbHorizontalMargin,
            backCloudMinY = headroom * 0.30f,
            backCloudSpanY = headroom * 0.48f,
            foreCloudBaseY = (clampedCenterY + unit * 0.36f).coerceAtMost(h * 0.82f),
            parallaxMaxShift = min(w, h) * (if (aspect >= 0.95f) 0.11f else 0.16f)
        )
    }
}
