package org.foss.materialworlds

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import org.foss.materialworlds.data.ConfigRepository
import org.foss.materialworlds.service.MaterialWorldsWallpaperService
import org.foss.materialworlds.service.StaticWallpaperController
import org.foss.materialworlds.ui.MainScreen
import org.foss.materialworlds.ui.theme.MaterialWorldsTheme

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val repository = ConfigRepository.getInstance(applicationContext)
        StaticWallpaperController.syncSchedule(applicationContext, repository.current())

        setContent {
            MaterialWorldsTheme {
                MainScreen(
                    repository = repository,
                    onLaunchLiveWallpaperPicker = ::openLiveWallpaperPicker
                )
            }
        }
    }

    private fun openLiveWallpaperPicker() {
        val component = ComponentName(this, MaterialWorldsWallpaperService::class.java)
        val directIntent = Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER).apply {
            putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, component)
        }
        val chooserFallback = Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)

        runCatching {
            startActivity(directIntent)
        }.recoverCatching {
            startActivity(chooserFallback)
        }.onFailure {
            Toast.makeText(
                this,
                "Tu ROM no incluye selector de Live Wallpapers; usa el Modo Estático Automático.",
                Toast.LENGTH_LONG
            ).show()
        }
    }
}
