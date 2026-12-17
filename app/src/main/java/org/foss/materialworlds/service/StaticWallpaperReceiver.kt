package org.foss.materialworlds.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.foss.materialworlds.data.ConfigRepository
import org.foss.materialworlds.data.WeatherRepository

class StaticWallpaperReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val repo = ConfigRepository.getInstance(context)
        val cfg = repo.current()
        if (!cfg.staticAutoEnabled) return

        // Ensure alarm stays scheduled across reboots or app upgrades
        StaticWallpaperController.syncSchedule(context, cfg)

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                withTimeoutOrNull(6_000L) {
                    WeatherRepository.refreshIfStale(context)
                }
                StaticWallpaperController.applyStaticNow(context)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
