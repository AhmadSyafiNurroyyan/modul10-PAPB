package com.example.navigationlab.ui.location

import com.example.navigationlab.data.location.DeviceLocation
import com.example.navigationlab.data.location.LocationAccess

data class LocationUiState(
    val access: LocationAccess = LocationAccess.NONE,
    val permissionDenied: Boolean = false,
    val permanentlyDenied: Boolean = false,
    val isLoading: Boolean = false,
    val location: DeviceLocation? = null,
    val errorMessage: String? = null,
) {
    val hasPermission: Boolean get() = access != LocationAccess.NONE
}
