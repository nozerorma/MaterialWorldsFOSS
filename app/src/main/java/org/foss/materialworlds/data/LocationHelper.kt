package org.foss.materialworlds.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

data class ResolvedLocation(
    val latitude: Double,
    val longitude: Double,
    val displayName: String
)

object LocationHelper {

    private const val MAX_LAST_KNOWN_AGE_MS = 2 * 60 * 60_000L

    fun hasCoarsePermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    suspend fun resolveCoarseLocation(context: Context): Result<ResolvedLocation> =
        withContext(Dispatchers.IO) {
            runCatching {
                val appCtx = context.applicationContext
                if (!hasCoarsePermission(appCtx)) {
                    error("Permiso de ubicación aproximada no concedido")
                }

                val lm = appCtx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
                val providers = listOf(
                    LocationManager.NETWORK_PROVIDER,
                    LocationManager.GPS_PROVIDER,
                    LocationManager.PASSIVE_PROVIDER
                ).filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }

                val now = System.currentTimeMillis()
                val recentBest = providers
                    .mapNotNull { p -> runCatching { lm.getLastKnownLocation(p) }.getOrNull() }
                    .filter { loc -> now - loc.time <= MAX_LAST_KNOWN_AGE_MS }
                    .maxByOrNull { it.time }

                val location = recentBest ?: requestFreshLocation(appCtx, lm, providers)
                    ?: providers
                        .mapNotNull { p -> runCatching { lm.getLastKnownLocation(p) }.getOrNull() }
                        .maxByOrNull { it.time }
                    ?: error("No se pudo obtener ubicación; activa la ubicación o usa 'Buscar ciudad'")

                val label = resolveFriendlyName(appCtx, location.latitude, location.longitude)
                ResolvedLocation(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    displayName = label
                )
            }
        }

    @SuppressLint("MissingPermission")
    private suspend fun requestFreshLocation(
        context: Context,
        lm: LocationManager,
        enabledProviders: List<String>
    ): Location? {
        val targetProvider = enabledProviders.firstOrNull {
            it == LocationManager.NETWORK_PROVIDER || it == LocationManager.GPS_PROVIDER
        } ?: return null

        return withTimeoutOrNull(8_000L) {
            suspendCancellableCoroutine { cont ->
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    val signal = CancellationSignal()
                    cont.invokeOnCancellation { signal.cancel() }
                    lm.getCurrentLocation(
                        targetProvider,
                        signal,
                        ContextCompat.getMainExecutor(context)
                    ) { loc ->
                        if (cont.isActive) cont.resume(loc)
                    }
                } else {
                    val listener = object : LocationListener {
                        override fun onLocationChanged(location: Location) {
                            lm.removeUpdates(this)
                            if (cont.isActive) cont.resume(location)
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                        override fun onProviderEnabled(provider: String) {}
                        override fun onProviderDisabled(provider: String) {}
                    }
                    cont.invokeOnCancellation { lm.removeUpdates(listener) }
                    @Suppress("DEPRECATION")
                    lm.requestSingleUpdate(targetProvider, listener, Looper.getMainLooper())
                }
            }
        }
    }

    private fun resolveFriendlyName(context: Context, lat: Double, lon: Double): String {
        val fallback = String.format(Locale.US, "%.2f°, %.2f°", lat, lon)
        if (!Geocoder.isPresent()) return fallback
        return runCatching {
            val geocoder = Geocoder(context, Locale.getDefault())
            @Suppress("DEPRECATION")
            val addresses = geocoder.getFromLocation(lat, lon, 1)
            val addr = addresses?.firstOrNull()
            addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea ?: fallback
        }.getOrDefault(fallback)
    }
}
