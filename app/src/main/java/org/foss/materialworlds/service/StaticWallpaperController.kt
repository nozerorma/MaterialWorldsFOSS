package org.foss.materialworlds.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.app.WallpaperManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.os.Environment
import android.os.SystemClock
import android.provider.MediaStore
import android.view.WindowManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.foss.materialworlds.data.ConfigRepository
import org.foss.materialworlds.model.ExportAspect
import org.foss.materialworlds.model.StaticTarget
import org.foss.materialworlds.model.WallpaperConfig
import org.foss.materialworlds.render.SceneRenderer
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.min
import kotlin.math.roundToInt

object StaticWallpaperController {

    const val ACTION_UPDATE_STATIC = "org.foss.materialworlds.ACTION_UPDATE_STATIC_WALLPAPER"
    private const val REQUEST_CODE_ALARM = 4201

    suspend fun applyStaticNow(
        context: Context,
        overrideHour: Float? = null
    ): Result<Unit> = withContext(Dispatchers.Default) {
        runCatching {
            val appCtx = context.applicationContext
            val repo = ConfigRepository.getInstance(appCtx)
            val cfg = repo.current()
            val (w, h) = resolveNativeScreenResolution(appCtx)

            val bitmap = SceneRenderer.renderToBitmap(
                width = w,
                height = h,
                config = cfg,
                monet = repo.resolveMonetPalette(),
                weatherSnapshot = repo.currentWeatherSnapshot(),
                overrideHour = overrideHour
            )

            val wm = WallpaperManager.getInstance(appCtx)
            val flags = when (cfg.staticTarget) {
                StaticTarget.HOME -> WallpaperManager.FLAG_SYSTEM
                StaticTarget.LOCK -> WallpaperManager.FLAG_LOCK
                StaticTarget.BOTH -> WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
            }
            wm.setBitmap(bitmap, null, true, flags)
            bitmap.recycle()
        }
    }

    suspend fun exportHighResPng(
        context: Context,
        overrideHour: Float? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val appCtx = context.applicationContext
            val repo = ConfigRepository.getInstance(appCtx)
            val cfg = repo.current()

            val (exportW, exportH) = when (cfg.exportAspect) {
                ExportAspect.NATIVE_SCREEN -> {
                    val (nw, nh) = resolveNativeScreenResolution(appCtx)
                    val shortEdge = min(nw, nh).coerceAtLeast(1)
                    // Supersample small screens (e.g. 720x720 1:1) cleanly while preserving exact aspect ratio
                    if (shortEdge < 1440) {
                        val scale = 1440f / shortEdge
                        (nw * scale).roundToInt() to (nh * scale).roundToInt()
                    } else {
                        nw to nh
                    }
                }
                else -> cfg.exportAspect.widthPx to cfg.exportAspect.heightPx
            }

            val bitmap = SceneRenderer.renderToBitmap(
                width = exportW,
                height = exportH,
                config = cfg,
                monet = repo.resolveMonetPalette(),
                weatherSnapshot = repo.currentWeatherSnapshot(),
                overrideHour = overrideHour
            )

            val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
            val filename = "MaterialWorlds_${cfg.worldId.name.lowercase()}_${exportW}x${exportH}_$stamp.png"

            val resolver = appCtx.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/MaterialWorlds"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }

            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("No se pudo crear el archivo en MediaStore")

            resolver.openOutputStream(uri)?.use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            } ?: error("No se pudo abrir el flujo de escritura")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val done = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                resolver.update(uri, done, null, null)
            }

            bitmap.recycle()
            "Pictures/MaterialWorlds/$filename"
        }
    }

    fun syncSchedule(context: Context, config: WallpaperConfig) {
        val appCtx = context.applicationContext
        val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(appCtx, StaticWallpaperReceiver::class.java).apply {
            action = ACTION_UPDATE_STATIC
        }
        val pendingIntent = PendingIntent.getBroadcast(
            appCtx,
            REQUEST_CODE_ALARM,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!config.staticAutoEnabled) {
            alarmManager.cancel(pendingIntent)
            return
        }

        val intervalMs = config.staticIntervalMinutes.coerceAtLeast(15) * 60_000L
        alarmManager.setInexactRepeating(
            AlarmManager.ELAPSED_REALTIME,
            SystemClock.elapsedRealtime() + intervalMs,
            intervalMs,
            pendingIntent
        )
    }

    /**
     * Preserves the exact native pixel dimensions & aspect ratio of any display
     * (e.g., 720x720 1:1 square, 1080x1620 3:2, 1080x1920 16:9, 1440x3200 20:9 slab, tablets).
     */
    private fun resolveNativeScreenResolution(context: Context): Pair<Int, Int> {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val bounds = wm.maximumWindowMetrics.bounds
            bounds.width().coerceAtLeast(320) to bounds.height().coerceAtLeast(320)
        } else {
            val dm = context.resources.displayMetrics
            dm.widthPixels.coerceAtLeast(320) to dm.heightPixels.coerceAtLeast(320)
        }
    }
}
