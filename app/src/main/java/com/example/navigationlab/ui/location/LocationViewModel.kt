package com.example.navigationlab.ui.location

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.navigationlab.data.location.LocationAccess
import com.example.navigationlab.data.repository.LocationRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class LocationViewModel(
    private val repository: LocationRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(LocationUiState(access = repository.currentAccess()))
    val uiState: StateFlow<LocationUiState> = _uiState.asStateFlow()

    private var refreshJob: Job? = null

    fun syncPermission() {
        val access = repository.currentAccess()
        _uiState.update { state ->
            if (access == LocationAccess.NONE) {
                state.copy(access = access)
            } else {
                state.copy(access = access, permissionDenied = false, permanentlyDenied = false)
            }
        }
    }

    fun onPermissionResult(
        fineGranted: Boolean,
        coarseGranted: Boolean,
        canAskAgain: Boolean,
    ) {
        val access = when {
            fineGranted -> LocationAccess.PRECISE
            coarseGranted -> LocationAccess.APPROXIMATE
            else -> LocationAccess.NONE
        }
        if (access == LocationAccess.NONE) {
            _uiState.update {
                it.copy(
                    access = access,
                    permissionDenied = true,
                    permanentlyDenied = !canAskAgain,
                    isLoading = false,
                    errorMessage = null,
                )
            }
        } else {
            _uiState.update {
                it.copy(access = access, permissionDenied = false, permanentlyDenied = false)
            }
            refreshLocation()
        }
    }

    fun refreshLocation() {
        if (refreshJob?.isActive == true) return

        val access = repository.currentAccess()
        if (access == LocationAccess.NONE) {
            _uiState.update { it.copy(access = access, permissionDenied = true, isLoading = false) }
            return
        }

        refreshJob = viewModelScope.launch {
            _uiState.update { it.copy(access = access, isLoading = true, errorMessage = null) }
            repository.getCurrentLocation().fold(
                onSuccess = { location ->
                    _uiState.update {
                        it.copy(
                            access = location.access,
                            isLoading = false,
                            location = location,
                            errorMessage = null,
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(
                            access = repository.currentAccess(),
                            isLoading = false,
                            errorMessage = error.message ?: "Gagal mengambil lokasi",
                        )
                    }
                }
            )
        }
    }

    companion object {
        fun factory(
            repository: LocationRepository,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return LocationViewModel(repository) as T
                }
            }
    }
}
