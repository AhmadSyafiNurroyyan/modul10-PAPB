package com.example.navigationlab.data.repository

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.example.navigationlab.data.location.DeviceLocation
import com.example.navigationlab.data.location.LocationAccess
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

interface LocationRepository {
    fun currentAccess(): LocationAccess

    suspend fun getCurrentLocation(): Result<DeviceLocation>
}

class DefaultLocationRepository(
    private val context: Context,
    private val client: FusedLocationProviderClient,
) : LocationRepository {
    override fun currentAccess(): LocationAccess {
        val fineGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return when {
            fineGranted -> LocationAccess.PRECISE
            coarseGranted -> LocationAccess.APPROXIMATE
            else -> LocationAccess.NONE
        }
    }

    override suspend fun getCurrentLocation(): Result<DeviceLocation> {
        return try {
            Result.success(fetchLocation())
        } catch (e: CancellationException) {
            throw e
        } catch (e: SecurityException) {
            Result.failure(IllegalStateException("Izin lokasi dicabut. Silakan berikan izin lagi."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun fetchLocation(): DeviceLocation {
        val access = currentAccess()
        check(access != LocationAccess.NONE) { "Izin lokasi belum diberikan" }

        val locationManager =
            context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        val locationEnabled =
            locationManager != null && LocationManagerCompat.isLocationEnabled(locationManager)
        check(locationEnabled) {
            "Layanan lokasi (GPS) sedang nonaktif. Aktifkan Location di pengaturan perangkat."
        }

        val priority = if (access == LocationAccess.PRECISE) {
            Priority.PRIORITY_HIGH_ACCURACY
        } else {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }

        val cts = CancellationTokenSource()
        val fresh = withTimeoutOrNull(LOCATION_TIMEOUT_MS) {
            client.getCurrentLocation(priority, cts.token).await(cts)
        }

        val location = fresh ?: client.lastLocation.await()
            ?: error("Lokasi belum tersedia. Coba lagi di area terbuka atau beberapa saat lagi.")

        return DeviceLocation(
            latitude = location.latitude,
            longitude = location.longitude,
            accuracy = if (location.hasAccuracy()) location.accuracy else null,
            access = access,
            updatedAtMillis = System.currentTimeMillis(),
            isFromCache = fresh == null,
        )
    }

    private companion object {
        const val LOCATION_TIMEOUT_MS = 15_000L
    }
}
