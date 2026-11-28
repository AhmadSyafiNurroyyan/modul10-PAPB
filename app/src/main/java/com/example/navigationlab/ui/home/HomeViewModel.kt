package com.example.navigationlab.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.navigationlab.data.preferences.UserPreferencesRepository
import com.example.navigationlab.data.repository.StudentRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class HomeViewModel(
    private val repository: StudentRepository,
    private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(HomeUiState(isLoading = true))
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    init {
        viewModelScope.launch {
            val initialQuery = try {
                preferencesRepository.lastSearchQuery.first()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                ""
            }
            _searchQuery.value = initialQuery

            loadData(initialQuery)

            observeSearch()
            observeSaveQuery()
        }
    }

    @OptIn(FlowPreview::class)
    private fun observeSearch() {
        viewModelScope.launch {
            searchQuery
                .drop(1)
                .debounce(500)
                .distinctUntilChanged()
                .collectLatest { query ->
                    loadData(query)
                }
        }
    }

    @OptIn(FlowPreview::class)
    private fun observeSaveQuery() {
        viewModelScope.launch {
            searchQuery
                .drop(1)
                .debounce(500)
                .distinctUntilChanged()
                .collectLatest { value ->
                    try {
                        preferencesRepository.saveLastSearchQuery(value)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                    }
                }
        }
    }

    fun retry() {
        val query = searchQuery.value
        viewModelScope.launch { loadData(query) }
    }

    fun refresh() {
        val query = searchQuery.value
        viewModelScope.launch { loadData(query) }
    }

    private suspend fun loadData(query: String) {
        _uiState.value = _uiState.value.copy(isLoading = true, errorMsg = null)

        try {
            val data = if (query.isBlank()) {
                repository.getStudents()
            } else {
                repository.searchStudents(query)
            }
            _uiState.value = _uiState.value.copy(
                students = data,
                isLoading = false,
                isEmpty = data.isEmpty()
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _uiState.value = HomeUiState(errorMsg = e.message ?: "Request Gagal")
        }
    }

    companion object {
        fun factory(
            repository: StudentRepository,
            preferencesRepository: UserPreferencesRepository,
        ): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return HomeViewModel(repository, preferencesRepository) as T
                }
            }
    }
}
