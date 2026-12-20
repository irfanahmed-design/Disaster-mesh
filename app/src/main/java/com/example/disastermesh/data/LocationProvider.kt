package com.example.disastermesh.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale

data class GpsFix(
    val latitude: Double,
    val longitude: Double,
    val accuracyMeters: Float,
    val provider: String,
    val timestampMs: Long
) {
    fun formattedCoords(): String =
        String.format(Locale.US, "%.5f, %.5f", latitude, longitude)
}

/**
 * Live Android LocationManager GPS provider with passive/network fallback for rapid fixes.
 */
class LocationProvider(private val context: Context) {

    private val locationManager =
        context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager

    private val _latestFix = MutableStateFlow<GpsFix?>(null)
    val latestFix: StateFlow<GpsFix?> = _latestFix.asStateFlow()

    private var listening = false

    private val listener = object : LocationListener {
        override fun onLocationChanged(location: Location) {
            acceptLocation(location)
        }

        @Deprecated("Deprecated in API 29")
        override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

        override fun onProviderEnabled(provider: String) {
            seedLastKnownLocation()
        }

        override fun onProviderDisabled(provider: String) = Unit
    }

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun isGpsEnabled(): Boolean =
        locationManager?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true ||
            locationManager?.isProviderEnabled(LocationManager.NETWORK_PROVIDER) == true

    @SuppressLint("MissingPermission")
    fun startUpdates() {
        val mgr = locationManager ?: return
        if (!hasLocationPermission()) return

        seedLastKnownLocation()
        if (listening) return

        val providers = buildList {
            if (mgr.allProviders.contains(LocationManager.GPS_PROVIDER)) {
                add(LocationManager.GPS_PROVIDER)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                mgr.allProviders.contains(LocationManager.FUSED_PROVIDER)
            ) {
                add(LocationManager.FUSED_PROVIDER)
            }
            if (mgr.allProviders.contains(LocationManager.NETWORK_PROVIDER)) {
                add(LocationManager.NETWORK_PROVIDER)
            }
        }

        providers.forEach { provider ->
            runCatching {
                mgr.requestLocationUpdates(
                    provider,
                    5_000L,
                    5f,
                    listener,
                    Looper.getMainLooper()
                )
            }
        }
        listening = true
    }

    @SuppressLint("MissingPermission")
    fun requestImmediateFix() {
        val mgr = locationManager ?: return
        if (!hasLocationPermission()) return
        seedLastKnownLocation()
        startUpdates()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
                .filter { mgr.allProviders.contains(it) && mgr.isProviderEnabled(it) }
                .forEach { provider ->
                    runCatching {
                        mgr.getCurrentLocation(provider, null, context.mainExecutor) { loc ->
                            if (loc != null) acceptLocation(loc)
                        }
                    }
                }
        }
    }

    fun stopUpdates() {
        if (!listening) return
        runCatching { locationManager?.removeUpdates(listener) }
        listening = false
    }

    @SuppressLint("MissingPermission")
    private fun seedLastKnownLocation() {
        val mgr = locationManager ?: return
        if (!hasLocationPermission()) return
        val candidates = listOfNotNull(
            runCatching { mgr.getLastKnownLocation(LocationManager.GPS_PROVIDER) }.getOrNull(),
            runCatching { mgr.getLastKnownLocation(LocationManager.NETWORK_PROVIDER) }.getOrNull()
        )
        candidates.maxByOrNull { it.time }?.let(::acceptLocation)
    }

    private fun acceptLocation(location: Location) {
        val current = _latestFix.value
        val isNewer = current == null || location.time >= current.timestampMs - 5_000L
        val isMuchMoreAccurate = current != null && location.accuracy < current.accuracyMeters * 0.7f
        if (!isNewer && !isMuchMoreAccurate) return

        _latestFix.value = GpsFix(
            latitude = location.latitude,
            longitude = location.longitude,
            accuracyMeters = location.accuracy,
            provider = location.provider ?: "gps",
            timestampMs = location.time
        )
    }
}
