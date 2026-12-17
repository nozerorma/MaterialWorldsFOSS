package org.foss.materialworlds.render.worlds

import android.graphics.Canvas
import org.foss.materialworlds.model.WallpaperConfig
import org.foss.materialworlds.render.AtmosphereState

interface IslandWorldDrawer {
    fun draw(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        unit: Float,
        atmo: AtmosphereState,
        config: WallpaperConfig,
        timeSec: Float
    )
}
