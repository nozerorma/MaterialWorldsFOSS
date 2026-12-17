package org.foss.materialworlds.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import org.foss.materialworlds.data.MonetSystemColors
import org.foss.materialworlds.model.WallpaperConfig
import org.foss.materialworlds.model.WeatherSnapshot
import org.foss.materialworlds.render.SceneRenderer

@Composable
fun WorldPreviewCanvas(
    config: WallpaperConfig,
    monet: MonetSystemColors,
    weatherSnapshot: WeatherSnapshot = WeatherSnapshot(),
    animated: Boolean,
    overrideHour: Float? = null,
    modifier: Modifier = Modifier
) {
    var timeSec by remember { mutableFloatStateOf(3.2f) }
    val lifecycleOwner = LocalLifecycleOwner.current

    LaunchedEffect(animated, lifecycleOwner) {
        if (!animated) {
            timeSec = 3.2f
            return@LaunchedEffect
        }
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var startNanos = 0L
            while (true) {
                withFrameNanos { frameNanos ->
                    if (startNanos == 0L) startNanos = frameNanos
                    timeSec = ((frameNanos - startNanos) / 1_000_000_000f) + 3.2f
                }
            }
        }
    }

    Canvas(modifier = modifier.clipToBounds()) {
        val w = size.width.toInt()
        val h = size.height.toInt()
        if (w > 0 && h > 0) {
            drawIntoCanvas { composeCanvas ->
                SceneRenderer.render(
                    canvas = composeCanvas.nativeCanvas,
                    width = w,
                    height = h,
                    config = config,
                    monet = monet,
                    weatherSnapshot = weatherSnapshot,
                    timeSec = timeSec,
                    xOffsetFraction = 0.5f,
                    overrideHour = overrideHour
                )
            }
        }
    }
}
