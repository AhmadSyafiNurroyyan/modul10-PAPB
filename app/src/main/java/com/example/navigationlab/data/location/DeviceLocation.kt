package com.example.navigationlab.data.location

enum class LocationAccess(val label: String) {
    PRECISE("Precise"),
    APPROXIMATE("Approximate"),
    NONE("Tidak ada izin"),
}

data class DeviceLocation(
    val latitude: Double,
    val longitude: Double,
    val accuracy: Float? = null,
    val access: LocationAccess = LocationAccess.APPROXIMATE,
    val updatedAtMillis: Long = System.currentTimeMillis(),
    val isFromCache: Boolean = false,
)
