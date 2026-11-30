package com.grannyapp

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

fun hasLocationPermission(ctx: Context): Boolean =
    ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

class LocationAccess(val granted: Boolean, val request: () -> Unit)

@Composable
fun rememberLocationAccess(): LocationAccess {
    val ctx = LocalContext.current
    var granted by remember { mutableStateOf(hasLocationPermission(ctx)) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        granted = hasLocationPermission(ctx)
    }
    return LocationAccess(granted) {
        launcher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }
}

/** Granny's position, kept up to date while the screen is showing. */
@SuppressLint("MissingPermission")
@Composable
fun rememberLocation(enabled: Boolean): State<Location?> {
    val ctx = LocalContext.current
    val state = remember { mutableStateOf<Location?>(null) }
    DisposableEffect(enabled) {
        if (!enabled || !hasLocationPermission(ctx)) return@DisposableEffect onDispose {}
        val lm = ctx.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val listener = object : LocationListener {
            override fun onLocationChanged(location: Location) {
                val current = state.value
                // Prefer fresh fixes; ignore a coarse network fix that arrives just after a good GPS one.
                if (current == null || location.time - current.time > 20_000 || location.accuracy <= current.accuracy) {
                    state.value = location
                }
            }
            override fun onProviderEnabled(provider: String) {}
            override fun onProviderDisabled(provider: String) {}
            @Deprecated("Deprecated in Java")
            override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
        }
        val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .filter { runCatching { lm.isProviderEnabled(it) }.getOrDefault(false) }
        for (p in providers) {
            try {
                lm.getLastKnownLocation(p)?.let { last ->
                    val cur = state.value
                    if (cur == null || last.time > cur.time) state.value = last
                }
                lm.requestLocationUpdates(p, 5_000L, 10f, listener, Looper.getMainLooper())
            } catch (e: SecurityException) {
                // Permission was withdrawn; the screen will just show Longridge.
            }
        }
        onDispose { lm.removeUpdates(listener) }
    }
    return state
}
