package org.foss.materialworlds.service

import android.app.WallpaperColors
import android.graphics.Color
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import org.foss.materialworlds.data.ConfigRepository
import org.foss.materialworlds.data.SolarCalculator
import org.foss.materialworlds.data.WeatherRepository
import org.foss.materialworlds.model.WallpaperConfig
import org.foss.materialworlds.model.WeatherSnapshot
import org.foss.materialworlds.render.AtmospherePalette
import org.foss.materialworlds.render.SceneRenderer

class MaterialWorldsWallpaperService : WallpaperService() {

    override fun onCreateEngine(): Engine = MaterialWorldsEngine()

    inner class MaterialWorldsEngine : Engine() {

        private val repo by lazy { ConfigRepository.getInstance(applicationContext) }
        private val handler = Handler(Looper.getMainLooper())
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

        private var currentConfig: WallpaperConfig = WallpaperConfig()
        private var currentWeatherSnapshot: WeatherSnapshot = WeatherSnapshot()
        private var surfaceWidth: Int = 0
        private var surfaceHeight: Int = 0
        private var isVisible: Boolean = false
        private var xOffsetFraction: Float = 0.5f
        private val startElapsedMs: Long = SystemClock.elapsedRealtime()
        private var lastColorsNotifyMs: Long = 0L

        private val drawRunnable = object : Runnable {
            override fun run() {
                handler.removeCallbacks(this)
                if (!isVisible) return
                drawFrame()
                val frameDelayMs = (1000L / currentConfig.fpsLimit.fps.coerceAtLeast(1))
                handler.postDelayed(this, frameDelayMs)
            }
        }

        override fun onCreate(surfaceHolder: SurfaceHolder?) {
            super.onCreate(surfaceHolder)
            setTouchEventsEnabled(false)
            currentConfig = repo.current()
            currentWeatherSnapshot = repo.currentWeatherSnapshot()

            scope.launch {
                repo.config.collectLatest { updated ->
                    val worldOrPaletteChanged =
                        updated.worldId != currentConfig.worldId ||
                            updated.palettePreset != currentConfig.palettePreset ||
                            updated.timeMode != currentConfig.timeMode ||
                            updated.weatherMode != currentConfig.weatherMode ||
                            updated.realSolarHoursEnabled != currentConfig.realSolarHoursEnabled
                    currentConfig = updated
                    if (isVisible) {
                        scheduleNextFrame(immediate = true)
                    }
                    if (worldOrPaletteChanged && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                        notifyColorsChanged()
                    }
                }
            }

            scope.launch {
                repo.weatherSnapshot.collectLatest { updatedSnap ->
                    currentWeatherSnapshot = updatedSnap
                    if (isVisible) {
                        scheduleNextFrame(immediate = true)
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                        notifyColorsChanged()
                    }
                }
            }
        }

        override fun onVisibilityChanged(visible: Boolean) {
            this.isVisible = visible
            if (visible) {
                scheduleNextFrame(immediate = true)
                scope.launch(Dispatchers.IO) {
                    WeatherRepository.refreshIfStale(applicationContext)
                }
            } else {
                handler.removeCallbacks(drawRunnable)
            }
        }

        override fun onSurfaceChanged(
            holder: SurfaceHolder,
            format: Int,
            width: Int,
            height: Int
        ) {
            super.onSurfaceChanged(holder, format, width, height)
            surfaceWidth = width
            surfaceHeight = height
            if (isVisible) {
                drawFrame()
            }
        }

        override fun onSurfaceDestroyed(holder: SurfaceHolder) {
            super.onSurfaceDestroyed(holder)
            isVisible = false
            handler.removeCallbacks(drawRunnable)
        }

        override fun onOffsetsChanged(
            xOffset: Float,
            yOffset: Float,
            xOffsetStep: Float,
            yOffsetStep: Float,
            xPixelOffset: Int,
            yPixelOffset: Int
        ) {
            xOffsetFraction = xOffset.coerceIn(0f, 1f)
            if (isVisible && currentConfig.parallaxEnabled) {
                drawFrame()
            }
        }

        override fun onComputeColors(): WallpaperColors? {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                val cfg = currentConfig
                val snap = currentWeatherSnapshot
                val activeWorld = SceneRenderer.resolveActiveWorld(cfg)
                val hour = SceneRenderer.resolveCurrentHour(cfg)
                val solarTimes = SolarCalculator.resolveEffectiveSolarTimes(cfg, snap)
                val weather = SceneRenderer.resolveActiveWeather(cfg, snap)
                val atmo = AtmospherePalette.evaluate(
                    hourRaw = hour,
                    worldId = activeWorld,
                    config = cfg,
                    monet = repo.resolveMonetPalette(),
                    solarTimes = solarTimes,
                    weather = weather
                )
                return WallpaperColors(
                    Color.valueOf(atmo.skyMid),
                    Color.valueOf(atmo.skyBottom),
                    Color.valueOf(atmo.accentColor)
                )
            }
            return super.onComputeColors()
        }

        override fun onDestroy() {
            isVisible = false
            handler.removeCallbacks(drawRunnable)
            scope.cancel()
            super.onDestroy()
        }

        private fun scheduleNextFrame(immediate: Boolean) {
            handler.removeCallbacks(drawRunnable)
            if (!isVisible) return
            if (immediate) {
                handler.post(drawRunnable)
            } else {
                val delay = 1000L / currentConfig.fpsLimit.fps.coerceAtLeast(1)
                handler.postDelayed(drawRunnable, delay)
            }
        }

        private fun drawFrame() {
            val holder = surfaceHolder ?: return
            if (surfaceWidth <= 0 || surfaceHeight <= 0) return

            val elapsedSec = (SystemClock.elapsedRealtime() - startElapsedMs) / 1000f
            var canvas: android.graphics.Canvas? = null
            try {
                canvas = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    holder.lockHardwareCanvas()
                } else {
                    holder.lockCanvas()
                }
                if (canvas != null) {
                    SceneRenderer.render(
                        canvas = canvas,
                        width = surfaceWidth,
                        height = surfaceHeight,
                        config = currentConfig,
                        monet = repo.resolveMonetPalette(),
                        weatherSnapshot = currentWeatherSnapshot,
                        timeSec = elapsedSec,
                        xOffsetFraction = xOffsetFraction
                    )
                }
            } catch (_: Throwable) {
                // Surface may transiently invalidate during screen transitions
            } finally {
                if (canvas != null) {
                    runCatching { holder.unlockCanvasAndPost(canvas) }
                }
            }

            val now = SystemClock.elapsedRealtime()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1 && now - lastColorsNotifyMs > 15 * 60_000L) {
                lastColorsNotifyMs = now
                notifyColorsChanged()
            }
        }
    }
}
