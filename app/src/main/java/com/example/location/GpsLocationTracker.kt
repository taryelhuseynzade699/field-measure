package com.example.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Looper
import androidx.core.content.ContextCompat
import com.example.domain.GeoPoint
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

sealed interface GpsSignalState {
    data object PermissionRequired : GpsSignalState
    data object ProviderDisabled : GpsSignalState
    data object WaitingForFix : GpsSignalState
    data class Fix(val point: GeoPoint) : GpsSignalState
}

class GpsLocationTracker(private val context: Context) {

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    fun isLocationEnabled(): Boolean {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return false
        return manager.isProviderEnabled(LocationManager.GPS_PROVIDER) ||
            manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
    }

    @SuppressLint("MissingPermission")
    fun observeLocationUpdates(): Flow<GpsSignalState> = callbackFlow {
        if (!hasLocationPermission()) {
            trySend(GpsSignalState.PermissionRequired)
            close()
            return@callbackFlow
        }

        if (!isLocationEnabled()) {
            trySend(GpsSignalState.ProviderDisabled)
            close()
            return@callbackFlow
        }

        trySend(GpsSignalState.WaitingForFix)

        val fusedClient = LocationServices.getFusedLocationProviderClient(context)
        val request = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 1500L)
            .setMinUpdateIntervalMillis(750L)
            .setMinUpdateDistanceMeters(0.5f)
            .build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                trySend(
                    GpsSignalState.Fix(
                        GeoPoint(
                            latitude = loc.latitude,
                            longitude = loc.longitude,
                            accuracyMeters = loc.accuracy,
                            timestamp = System.currentTimeMillis(),
                        ),
                    ),
                )
            }
        }

        val currentToken = CancellationTokenSource()
        fusedClient.lastLocation.addOnSuccessListener { lastLoc ->
            if (lastLoc != null) {
                trySend(
                    GpsSignalState.Fix(
                        GeoPoint(
                            latitude = lastLoc.latitude,
                            longitude = lastLoc.longitude,
                            accuracyMeters = lastLoc.accuracy,
                            timestamp = System.currentTimeMillis(),
                        ),
                    ),
                )
            } else {
                runCatching {
                    fusedClient.getCurrentLocation(
                        Priority.PRIORITY_HIGH_ACCURACY,
                        currentToken.token,
                    ).addOnSuccessListener { freshLoc ->
                        if (freshLoc != null) {
                            trySend(
                                GpsSignalState.Fix(
                                    GeoPoint(
                                        latitude = freshLoc.latitude,
                                        longitude = freshLoc.longitude,
                                        accuracyMeters = freshLoc.accuracy,
                                        timestamp = System.currentTimeMillis(),
                                    ),
                                ),
                            )
                        }
                    }
                }
            }
        }

        runCatching {
            fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        }.onFailure {
            trySend(GpsSignalState.ProviderDisabled)
        }

        awaitClose {
            currentToken.cancel()
            fusedClient.removeLocationUpdates(callback)
        }
    }
}
